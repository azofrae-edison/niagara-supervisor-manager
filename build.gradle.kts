/*
 * Copyright 2026 EdisonNextSpain. All Rights Reserved.
 */

plugins {
  id("com.tridium.niagara")
  id("com.tridium.vendor")
  id("com.tridium.niagara-signing")
  id("com.tridium.convention.niagara-home-repositories")
}


vendor {
  // defaultVendor sets the "vendor" attribute on module and dist files; it's
  // what's shown in Niagara when viewing a module or dist.
  defaultVendor("EdisonNextSpain")

  // defaultModuleVersion sets the "vendorVersion" attribute on all modules
  defaultModuleVersion("1.0")
}


////////////////////////////////////////////////////////////////
// Dependencies and configurations... configuration
////////////////////////////////////////////////////////////////

subprojects {
  repositories {
    mavenCentral()
  }
}

signingServices {
  signingProfileFactory {
    allowDefaultProfile.set(false)
  }
}

niagaraSigning {
  aliases.set(listOf("edison-next"))
  signingProfileFile.set(
    layout.projectDirectory.file(
      providers.gradleProperty("niagara.signing.profile")
        .orElse("C:/SigningProfiles/Gradle_7.6.4/edison_next_profile.xml")
    )
  )
}
