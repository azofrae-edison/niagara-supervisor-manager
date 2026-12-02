/*
 * Copyright 2026 EdisonNextSpain. All Rights Reserved.
 */

import com.tridium.gradle.plugins.bajadoc.task.Bajadoc
import com.tridium.gradle.plugins.module.util.ModulePart.RuntimeProfile.*
import proguard.gradle.ProGuardTask
import java.util.Properties

buildscript {
  repositories {
    mavenCentral()
  }
  dependencies {
    classpath("com.guardsquare:proguard-gradle:7.4.2")
  }
}

plugins {
  // The Niagara Module plugin configures the "moduleManifest" extension and the
  // "jar" and "moduleTestJar" tasks.
  id("com.tridium.niagara-module")

  // The signing plugin configures the correct signing of modules. It requires
  // that the plugin also be applied to the root project.
  id("com.tridium.niagara-signing")

  // The bajadoc plugin configures the generation of Bajadoc for a module.
  id("com.tridium.bajadoc")

  // Configures JaCoCo for the "niagaraTest" task of this module.
  id("com.tridium.niagara-jacoco")

  // The Annotation processors plugin adds default dependencies on ":nre"
  // for the "annotationProcessor" and "moduleTestAnnotationProcessor"
  // configurations by creating a single "niagaraAnnotationProcessor"
  // configuration they extend from. This value can be overridden by explicitly
  // declaring a dependency for the "niagaraAnnotationProcessor" configuration.
  id("com.tridium.niagara-annotation-processors")

  // The niagara_home repositories convention plugin configures !bin/ext and
  // !modules as flat-file Maven repositories so that projects in this build can
  // depend on already-installed Niagara modules.
  id("com.tridium.convention.niagara-home-repositories")
}

description = "Supervisor Manager utils"

moduleManifest {
  moduleName.set("supervisormanager")
  runtimeProfile.set(rt)
}

// See documentation at module://docDeveloper/doc/build.html#dependencies for the supported
// dependency types
dependencies {
  // NRE dependencies
  nre(":nre")

  // Niagara module dependencies
  api(":baja")
  api(":alarm-rt")
  api(":driver-rt")
  api(":fox-rt")
  api(":ndriver-rt")
  api(":history-rt")
  api(":niagaraDriver-rt")
  api(":control-rt")

  // Test Niagara module dependencies
  moduleTestImplementation(":test-wb")
}

tasks.named<Bajadoc>("bajadoc") {
  // Each of the packages you wish to include in your module's API documentation must be
  // enumerated below
  includePackage("com.edisonnextspain.supervisormanager")
}

tasks.register<ProGuardTask>("proguard") {
    inputs.file(file("proguard.pro"))
    configuration(file("proguard.pro"))

    // Filter out existing signature files — they become invalid after ProGuard rewrites bytecode
    injars(
        mapOf("filter" to "!META-INF/*.SF,!META-INF/*.RSA,!META-INF/*.DSA"),
        tasks.named<Jar>("jar").flatMap { it.archiveFile }
    )

    if (System.getProperty("java.version").startsWith("1.")) {
        libraryjars("${System.getProperty("java.home")}/lib/rt.jar")
    } else {
        libraryjars(
            mapOf("jarfilter" to "!**.jar", "filter" to "!module-info.class"),
            "${System.getProperty("java.home")}/jmods/java.base.jmod"
        )
    }

    libraryjars(configurations.compileClasspath)

    verbose()

    outjars(layout.buildDirectory.file("libs/${project.name}-minified.jar"))

    // Re-sign the output jar after ProGuard finishes
    doLast {
        val outJar = layout.buildDirectory.file("libs/${project.name}-minified.jar").get().asFile
        val signingProfile = providers.gradleProperty("niagara.signing.profile")
            .orElse(project.rootProject.file("gradle.properties").readLines()
                .firstOrNull { line -> line.startsWith("niagara.signing.profile=") }
                ?.substringAfter("=") ?: "")
        val profileFile = file(signingProfile.get())
        val props = Properties()
        profileFile.inputStream().use { stream -> props.loadFromXML(stream) }
        val keystore = props.getProperty("niagara.signing.keystore")
        val storepass = props.getProperty("niagara.signing.storepass")
        val storetype = props.getProperty("niagara.signing.storetype") ?: "JKS"
        val alias = props.stringPropertyNames().toList()
            .filter { name -> name.startsWith("niagara.signing.keypass.") }
            .map { name -> name.removePrefix("niagara.signing.keypass.") }
            .first()
        val keypass = props.getProperty("niagara.signing.keypass.$alias")

        project.exec {
            commandLine(
                "jarsigner",
                "-keystore", keystore,
                "-storepass", storepass,
                "-keypass", keypass,
                "-storetype", storetype,
                "-digestalg", "SHA-256",
                "-sigalg", "SHA256withRSA",
                outJar.absolutePath,
                alias
            )
        }
        logger.lifecycle("Re-signed ${outJar.name} with alias '$alias'")
    }
}

tasks.named("niagaraTest") {
    outputs.upToDateWhen { false }
}

// Optional: wire proguard to run automatically after jar
tasks.named("jar") {
    finalizedBy("proguard")
}
