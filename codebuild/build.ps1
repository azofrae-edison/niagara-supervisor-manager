# NiagaraGatewayAPI Build Entrypoint
# Usage: .\build.ps1 <command> [options]
#
# Available commands:
#   compile           - Compile the module (JAR)
#   run-tests         - Run module tests
#   check-coverage    - Check code coverage against threshold
#   publish           - Publish compiled module to Niagara modules directory
#   clean             - Remove build artifacts
#   build-all         - Execute clean, compile, run-tests, and check-coverage
#   sign              - Sign the compiled module for release
#   slotomatic        - Generate Niagara slot classes for all module components
#
# Options:
#   -Verbose              - Enable verbose output
#   -SkipCoverageCheck    - Skip coverage validation even if enabled in config
#   -BuildEnv <env>       - Override build environment (dev|test|release)
#   -NiagaraVersion <ver> - Use specific Niagara version (e.g., 4.15.1.16, 4.16.0.0), or * for all versions
#   -ModuleName <name>    - Target a specific module by name; omit to process all modules
#   -UseMachineJavaHome - Do not override JAVA_HOME; use the machine environment variable

[CmdletBinding()]
param(
    [Parameter(Position = 0, Mandatory = $true)]
    [ValidateSet('compile', 'run-tests', 'check-coverage', 'publish', 'clean', 'build-all', 'sign', 'slotomatic')]
    [string]$Command,

    [switch]$SkipCoverageCheck,
    [string]$BuildEnv,
    [string]$NiagaraVersion,
    [string]$ModuleName,
    [switch]$UseMachineJavaHome
)

# ============================================================================
# CONFIGURATION & INITIALIZATION
# ============================================================================

$scriptRoot  = Split-Path -Parent $MyInvocation.MyCommand.Path
$projectRoot = Split-Path -Parent $scriptRoot   # repo root (parent of codebuild/)
$configPath  = Join-Path $scriptRoot "build-config.json"

$repoName = Split-Path -Leaf $projectRoot
$logDir = "C:/Users/$env:USERNAME/Niagara/build-logs/$repoName/" # Centralized log directory, scoped per repo

# Ensure log directory exists
if (-not (Test-Path $logDir)) {
    New-Item -ItemType Directory -Path $logDir | Out-Null
}

$timestamp = Get-Date -Format "yyyy-MM-dd_HH-mm-ss"
$logFile = Join-Path $logDir "${repoName}-${timestamp}-build.log"

# ============================================================================
# COLOR OUTPUT HELPER FUNCTIONS
# ============================================================================

function Write-Success {
    param([string]$Message)
    Write-Host "[OK] $Message" -ForegroundColor Green
}

function Write-Error-Custom {
    param([string]$Message)
    Write-Host "[FAIL] $Message" -ForegroundColor Red
}

function Write-Warning-Custom {
    param([string]$Message)
    Write-Host "[WARN] $Message" -ForegroundColor Yellow
}

function Write-Info {
    param([string]$Message)
    Write-Host "[INFO] $Message" -ForegroundColor Cyan
}

function Write-Header {
    param([string]$Message)
    Write-Host "`n" + ("=" * 80) -ForegroundColor Magenta
    Write-Host "  $Message" -ForegroundColor Magenta
    Write-Host ("=" * 80) + "`n" -ForegroundColor Magenta
}

# ============================================================================
# CONFIGURATION LOADING & VALIDATION
# ============================================================================

function Get-RawConfig {
    Write-Info "Loading configuration from: $configPath"

    if (-not (Test-Path $configPath)) {
        Write-Error-Custom "Configuration file not found: $configPath"
        exit 1
    }

    try {
        $rawJson = Get-Content $configPath -Raw
        # Expand %USERNAME% and other environment variable placeholders
        $rawJson = $rawJson -replace '%USERNAME%', $env:USERNAME
        $rawJson = [System.Environment]::ExpandEnvironmentVariables($rawJson)
        $rawConfig = $rawJson | ConvertFrom-Json
        Write-Success "Configuration file loaded successfully"
        return $rawConfig
    }
    catch {
        Write-Error-Custom "Failed to parse configuration file: $_"
        exit 1
    }
}

function Resolve-ModuleConfig {
    param($ModuleEntry, [string]$VersionOverride = "")

    # Determine which version to use (priority: VersionOverride > -NiagaraVersion param > module default_version)
    if (-not [string]::IsNullOrEmpty($VersionOverride)) {
        $selectedVersion = $VersionOverride
        Write-Info "Using version override: $selectedVersion"
    }
    elseif (-not [string]::IsNullOrEmpty($NiagaraVersion) -and $NiagaraVersion -ne '*') {
        $selectedVersion = $NiagaraVersion
        Write-Info "Using specified Niagara version: $selectedVersion"
    }
    else {
        $selectedVersion = $ModuleEntry.base.default_version
        Write-Info "Using default Niagara version for module '$($ModuleEntry.name)': $selectedVersion"
    }

    # Verify version exists in module config
    if (-not $ModuleEntry.versions.PSObject.Properties.Name -contains $selectedVersion) {
        Write-Error-Custom "Niagara version '$selectedVersion' not found in module '$($ModuleEntry.name)'"
        Write-Error-Custom "Available versions: $($ModuleEntry.versions.PSObject.Properties.Name -join ', ')"
        exit 1
    }

    $baseConfig    = $ModuleEntry.base
    $versionConfig = $ModuleEntry.versions.$selectedVersion

    $mergedConfig = @{
        module_name       = $ModuleEntry.name
        niagara_version   = $selectedVersion
        gradle_executable = $baseConfig.gradle_executable
        component_paths   = $baseConfig.component_paths
        coverage          = $baseConfig.coverage
        module            = $baseConfig.module
        logging           = $baseConfig.logging
        s3_bucket         = $baseConfig.s3_bucket
        paths             = $versionConfig.paths
        gradle            = $versionConfig.gradle
        publishing        = $versionConfig.publishing
    }

    # Resolve Niagara User Home according to Java selection mode
    $niagaraUserHome = if ($UseMachineJavaHome) {
        "C:\Users\$env:USERNAME\Niagara4.15\TridiumEMEA"
    }
    else {
        "C:\Users\Administrator\Niagara4.15\TridiumEMEA"
    }

    $mergedConfig.paths |
        Add-Member `
            -NotePropertyName "niagara_user_home" `
            -NotePropertyValue $niagaraUserHome `
            -Force

    Write-Success "Configuration resolved for module '$($ModuleEntry.name)' version $selectedVersion"
    return $mergedConfig
}

function Validate-Config {
    param($Config)

    Write-Info "Validating configuration..."

    # Validate required path fields
    $requiredPaths = @(
        @{name = "niagara_home"; value = $Config.paths.niagara_home },
        @{name = "signing_profile"; value = $Config.paths.signing_profile }
    )

    foreach ($pathObj in $requiredPaths) {
        if ([string]::IsNullOrEmpty($pathObj.value)) {
            Write-Error-Custom "Missing required configuration: paths.$($pathObj.name)"
            exit 1
        }
    }

    # Validate base config fields
    if ([string]::IsNullOrEmpty($Config.gradle_executable)) {
        Write-Error-Custom "Missing required configuration: gradle_executable"
        exit 1
    }

    if (-not $Config.component_paths -or $Config.component_paths.Count -eq 0) {
        Write-Error-Custom "Missing required configuration: component_paths (must be a non-empty array)"
        exit 1
    }

    # Check if niagara_home exists (warn and skip rather than hard-fail)
    if (-not (Test-Path $Config.paths.niagara_home)) {
        Write-Warning-Custom "Niagara home not found for version $($Config.niagara_version), skipping: $($Config.paths.niagara_home)"
        return $false
    }

    # Check if crucial paths exist
    $gradleExe = Join-Path $projectRoot $Config.gradle_executable
    if (-not (Test-Path $gradleExe)) {
        Write-Error-Custom "Gradle wrapper not found at: $gradleExe"
        exit 1
    }

    Write-Success "Configuration validation passed"
    return $true
}

function Display-Config-Summary {
    param($Config)

    Write-Header "Build Configuration Summary"
    Write-Info "Module Name:     $($Config.module_name)"
    Write-Info "Niagara Version: $($Config.niagara_version)"
    Write-Info "Vendor:          $($Config.module.vendor)"
    Write-Info "Module:          $($Config.module.name) v$($Config.module.version)"
    Write-Info "Build Env:       $($Config.module.build_environment)"
    Write-Info "Niagara Home:    $($Config.paths.niagara_home)"
    Write-Info "Gradle Version:  $($Config.gradle.version)"
    Write-Info "Coverage Threshold: $($Config.coverage.threshold_percentage)%"
    Write-Info "Log File:        $logFile"
    Write-Info "Modules:"
    foreach ($moduleEntry in $Config.component_paths) {
        $testLabel = if ($moduleEntry.has_tests) { "[tests]" } else { "[no tests]" }
        Write-Info "  $testLabel $($moduleEntry.path)"
    }
}

# ============================================================================
# GRADLE WRAPPER EXECUTION
# ============================================================================

function Invoke-Gradle {
    param(
        [string[]]$GradleArgs,
        [string]$Description,
        $Config,
        [Parameter(Mandatory = $true)]
        [string]$ModulePath
    )

    Write-Header $Description

    $gradleExe = Join-Path $projectRoot $Config.gradle_executable

    # Prepend version-specific Niagara bin to PATH if it exists
    $niagaraBin = Join-Path $Config.paths.niagara_home "bin"
    if (Test-Path $niagaraBin) {
        Write-Info "Adding Niagara bin to PATH: $niagaraBin"
        $env:Path = "$niagaraBin;$env:Path"
    }
    else {
        Write-Warning-Custom "Niagara bin not found, skipping PATH addition: $niagaraBin"
    }

    # Set JAVA_HOME to the version-specific JDK bundled with Niagara unless requested otherwise
    if ($UseMachineJavaHome) {
        Write-Info "Using machine JAVA_HOME: $env:JAVA_HOME"
    }
    elseif ($Config.paths.jdk_home -and (Test-Path $Config.paths.jdk_home)) {
        Write-Info "Setting JAVA_HOME to: $($Config.paths.jdk_home)"
        $env:JAVA_HOME = $Config.paths.jdk_home
    }
    elseif ($Config.paths.jdk_home) {
        Write-Warning-Custom "jdk_home not found, skipping: $($Config.paths.jdk_home)"
    }

    # Build full gradle command
    $args = @("-p", $ModulePath) + $GradleArgs

    # Pass resolved paths from config as Gradle project properties,
    # overriding any hardcoded values in gradle.properties
    if ($Config.paths.niagara_home) {
        $args += "-Pniagara_home=$($Config.paths.niagara_home)"
    }
    if ($Config.paths.niagara_user_home) {
        $args += "-Pniagara_user_home=$($Config.paths.niagara_user_home)"
    }
    if ($Config.paths.signing_profile) {
        $args += "-Pniagara.signing.profile=$($Config.paths.signing_profile)"
    }
    if ($UseMachineJavaHome) {
        if ([string]::IsNullOrWhiteSpace($env:JAVA_HOME) -or -not (Test-Path $env:JAVA_HOME)) {
            Write-Error-Custom "UseMachineJavaHome was specified, but JAVA_HOME is not set or does not exist: $env:JAVA_HOME"
            exit 1
        }

        $args += "-Porg.gradle.java.installations.paths=$env:JAVA_HOME"
    }
    elseif ($Config.paths.jdk_home) {
        $args += "-Porg.gradle.java.installations.paths=$($Config.paths.jdk_home)"
    }
    if ($Config.gradle.gradle_plugin_version) {
        # Use -D (system property) instead of -P so the value reaches pluginManagement
        # reliably, bypassing any stale values in GRADLE_USER_HOME/gradle.properties.
        $args += "-Dgradle_plugin_version=$($Config.gradle.gradle_plugin_version)"
    }
    if ($Config.gradle.settings_plugin_version) {
        $args += "-Dsettings_plugin_version=$($Config.gradle.settings_plugin_version)"
    }

    if ($Config.gradle.print_stacktrace) {
        $args += "--stacktrace"
    }

    if ($VerbosePreference -ne 'SilentlyContinue') {
        $args += "--info"
    }

    Write-Info "Executing: $gradleExe $($args -join ' ')"

    try {
        $startTime = Get-Date
        & $gradleExe $args

        if ($LASTEXITCODE -ne 0) {
            throw "Gradle execution failed with exit code $LASTEXITCODE"
        }

        $duration = (Get-Date) - $startTime
        Write-Success "Completed in $($duration.TotalSeconds) seconds"
        return $true
    }
    catch {
        Write-Error-Custom "Gradle execution failed: $_"
        throw
    }
}

# ============================================================================
# BUILD COMMANDS
# ============================================================================

function Compile {
    param($Config)

    foreach ($moduleEntry in $Config.component_paths) {
        $resolvedPath = Join-Path $projectRoot $moduleEntry.path
        if (-not (Invoke-Gradle @("jar", "proguard") -Description "Compiling: $($moduleEntry.path)" -Config $Config -ModulePath $resolvedPath)) {
            exit 1
        }
    }
}

function Build-Test-Jars {
    param($Config)

    $testModules = @($Config.component_paths | Where-Object { $_.has_tests })
    if ($testModules.Count -eq 0) {
        Write-Warning-Custom "No modules with 'has_tests: true' configured, skipping test compilation"
        return
    }

    foreach ($moduleEntry in $testModules) {
        $resolvedPath = Join-Path $projectRoot $moduleEntry.path

        Invoke-Gradle `
            -GradleArgs @("clean", "moduleTestJar") `
            -Description "Building Test JAR: $($moduleEntry.path)" `
            -Config $Config `
            -ModulePath $resolvedPath
    }
}

function Run-Tests {
    param($Config)

    $testModules = @($Config.component_paths | Where-Object { $_.has_tests })
    if ($testModules.Count -eq 0) {
        Write-Warning-Custom "No modules with 'has_tests: true' configured, skipping tests"
        return
    }

    foreach ($moduleEntry in $testModules) {
        $resolvedPath = Join-Path $projectRoot $moduleEntry.path

        Invoke-Gradle `
            -GradleArgs @("niagaraTest") `
            -Description "Running Tests: $($moduleEntry.path)" `
            -Config $Config `
            -ModulePath $resolvedPath
    }
}

function Check-Coverage {
    param($Config)

    if (-not $Config.coverage.enabled) {
        Write-Warning-Custom "Code coverage checking is disabled in configuration"
        return
    }

    Write-Header "Checking Code Coverage"

    $testModules = @($Config.component_paths | Where-Object { $_.has_tests })
    if ($testModules.Count -eq 0) {
        Write-Warning-Custom "No modules with 'has_tests: true' configured, skipping coverage"
        return
    }

    $threshold = [double]$Config.coverage.threshold_percentage

    foreach ($moduleEntry in $testModules) {
        $resolvedPath = Join-Path $projectRoot $moduleEntry.path

        Invoke-Gradle `
            -GradleArgs @("jacocoNiagaraTestReport") `
            -Description "Generating Coverage Report: $($moduleEntry.path)" `
            -Config $Config `
            -ModulePath $resolvedPath

        $reportBasePath = Join-Path $resolvedPath "build\reports\jacoco"

        $candidatePaths = @(
            (Join-Path $reportBasePath "niagaraTest\jacocoNiagaraTestReport.xml"),
            (Join-Path $reportBasePath "niagaraTest\report.xml"),
            (Join-Path $reportBasePath "jacocoNiagaraTestReport\jacocoNiagaraTestReport.xml"),
            (Join-Path $reportBasePath "jacocoNiagaraTestReport\report.xml")
        )

        $coverageReportPath = $candidatePaths |
            Where-Object { Test-Path $_ } |
            Select-Object -First 1

        if (-not $coverageReportPath -and (Test-Path $reportBasePath)) {
            $coverageReportPath = Get-ChildItem `
                -Path $reportBasePath `
                -Recurse `
                -Filter "*.xml" `
                -File `
                -ErrorAction SilentlyContinue |
                Where-Object {
                    Select-String `
                        -Path $_.FullName `
                        -Pattern '<report\b' `
                        -Quiet `
                        -ErrorAction SilentlyContinue
                } |
                Select-Object -ExpandProperty FullName -First 1
        }

        if (-not $coverageReportPath) {
            throw "JaCoCo XML report not found under: $reportBasePath"
        }

        Write-Success "[$($moduleEntry.path)] Coverage XML found at: $coverageReportPath"

        try {
            [xml]$report = Get-Content -Path $coverageReportPath -Raw

            $lineCounter = $report.report.counter |
                Where-Object { $_.type -eq "LINE" } |
                Select-Object -First 1

            if (-not $lineCounter) {
                throw "The JaCoCo report does not contain a report-level LINE counter"
            }

            $missed  = [long]$lineCounter.missed
            $covered = [long]$lineCounter.covered
            $total   = $missed + $covered

            if ($total -eq 0) {
                throw "The JaCoCo LINE counter contains zero executable lines"
            }

            $coverage = [math]::Round(($covered * 100.0) / $total, 2)

            Write-Info "[$($moduleEntry.path)] Line coverage: $coverage% ($covered/$total)"

            if ($coverage -lt $threshold) {
                throw "Coverage $coverage% is below the configured threshold of $threshold%"
            }

            Write-Success "[$($moduleEntry.path)] Coverage meets threshold of $threshold%"
        }
        catch {
            throw "Unable to validate coverage report '$coverageReportPath': $($_.Exception.Message)"
        }
    }
}

function Publish {
    param($Config)

    Write-Header "Publishing Module"

    $destinations = $Config.publishing.destination_types
    if (-not $destinations) { $destinations = @("niagara-modules", "s3") }

    foreach ($moduleEntry in $Config.component_paths) {
        $resolvedPath   = Join-Path $projectRoot $moduleEntry.path
        $buildOutputDir = Join-Path $resolvedPath "build\libs"

        if (-not (Test-Path $buildOutputDir)) {
            Write-Warning-Custom "[$($moduleEntry.path)] Build output directory not found, skipping: $buildOutputDir"
            continue
        }

        $allFiles = Get-ChildItem -Path $buildOutputDir -File -ErrorAction SilentlyContinue
        if ($allFiles.Count -eq 0) {
            Write-Warning-Custom "[$($moduleEntry.path)] No build artifacts found in: $buildOutputDir"
            continue
        }

        foreach ($dest in $destinations) {
            if ($dest -eq "niagara-modules") {
                $niagaraHome = $Config.paths.niagara_home
                $vendor      = $Config.module.vendor
                $moduleName  = $Config.module.name
                $version     = $Config.module.version

                $destDir = Join-Path $niagaraHome $Config.publishing.output_subdirectory |
                            Join-Path -ChildPath $vendor |
                            Join-Path -ChildPath $moduleName |
                            Join-Path -ChildPath $version

                if (-not (Test-Path $destDir)) {
                    Write-Info "Creating destination directory: $destDir"
                    New-Item -ItemType Directory -Path $destDir -Force | Out-Null
                }

                Write-Info "[$($moduleEntry.path)] Copying $($allFiles.Count) artifact(s) to: $destDir"
                foreach ($file in $allFiles) {
                    try {
                        Copy-Item -Path $file.FullName -Destination $destDir -Force
                        Write-Info "Copied: $($file.Name)"
                    }
                    catch {
                        Write-Error-Custom "Failed to copy $($file.Name): $_"
                        exit 1
                    }
                }
                Write-Success "[$($moduleEntry.path)] Artifacts published to Niagara modules: $destDir"
            }
            elseif ($dest -eq "s3") {
                $bucket          = $Config.s3_bucket
                $version         = $Config.module.version
                $niagaraVersion  = $Config.niagara_version
                $s3Prefix        = "s3://$bucket/NiagaraModules/$repoName/$version/$niagaraVersion/"

                Write-Info "[$($moduleEntry.path)] Uploading $($allFiles.Count) artifact(s) to: $s3Prefix"
                foreach ($file in $allFiles) {
                    Write-Info "Uploading: $($file.Name)"
                    aws s3 cp $file.FullName "$s3Prefix$($file.Name)"
                    if ($LASTEXITCODE -ne 0) {
                        Write-Error-Custom "Failed to upload: $($file.Name)"
                        exit 1
                    }
                }
                Write-Success "[$($moduleEntry.path)] Artifacts published to S3: $s3Prefix"
            }
            else {
                Write-Error-Custom "Unknown publishing destination type: $dest"
                exit 1
            }
        }
    }
}

function Clean {
    param($Config)

    foreach ($moduleEntry in $Config.component_paths) {
        $resolvedPath = Join-Path $projectRoot $moduleEntry.path
        if (-not (Invoke-Gradle @("clean") -Description "Cleaning: $($moduleEntry.path)" -Config $Config -ModulePath $resolvedPath)) {
            exit 1
        }
    }
}

function Sign {
    param($Config)

    Write-Header "Signing Module"

    $signingProfile = $Config.paths.signing_profile

    if (-not (Test-Path $signingProfile)) {
        Write-Error-Custom "Signing profile not found: $signingProfile"
        exit 1
    }

    Write-Info "Using signing profile: $signingProfile"
    Write-Info "Signing profile exists: $(Test-Path $signingProfile)"

    # The signing is managed by the Niagara plugin; we trigger the signModules task
    foreach ($moduleEntry in $Config.component_paths) {
        $resolvedPath = Join-Path $projectRoot $moduleEntry.path
        if (-not (Invoke-Gradle @("signModules") -Description "Signing: $($moduleEntry.path)" -Config $Config -ModulePath $resolvedPath)) {
            Write-Warning-Custom "[$($moduleEntry.path)] Signing task may not have produced signed artifacts. Verify with Niagara build output."
        }
    }

    Write-Success "Signing process completed"
}

function Slotomatic {
    param($Config)

    foreach ($moduleEntry in $Config.component_paths) {
        $resolvedPath = Join-Path $projectRoot $moduleEntry.path
        if (-not (Invoke-Gradle @("slotomatic") -Description "Generating slots: $($moduleEntry.path)" -Config $Config -ModulePath $resolvedPath)) {
            exit 1
        }
    }
}

function Build-All {
    param($Config)

    Write-Header "Building All (Clean -> Compile -> Run-Tests -> Check-Coverage)"

    $stopOnError = $true

    Write-Info "Step 1/5: Cleaning..."
    Clean $Config

    Write-Info "Step 2/5: Compiling..."
    Compile $Config

    Write-Info "Step 3/5: Cleaning and compiling test JAR..."
    Build-Test-Jars $Config

    Write-Info "Step 4/5: Running Niagara tests..."
    Run-Tests $Config

    Write-Info "Step 5/5: Generating and validating coverage..."
    if (-not $SkipCoverageCheck -and $Config.coverage.check_on_build) {
        Check-Coverage $Config
    }
    else {
        Write-Warning-Custom "Coverage check skipped"
    }

    Write-Header "Build Complete"
    Write-Success "All build steps completed successfully"
}

function Invoke-BuildCommand {
    param([string]$Cmd, $Config)

    switch ($Cmd) {
        "compile"        { Compile $Config }
        "run-tests"      { Run-Tests $Config }
        "check-coverage" { Check-Coverage $Config }
        "publish"        { Publish $Config }
        "clean"          { Clean $Config }
        "build-all"      { Build-All $Config }
        "sign"           { Sign $Config }
        "slotomatic"     { Slotomatic $Config }
    }
}

# ============================================================================
# MAIN EXECUTION
# ============================================================================

# Start transcript for comprehensive logging (after all functions are defined)
Start-Transcript -Path $logFile -Append | Out-Null

function Main {
    Write-Host ""
    Write-Header "NiagaraGatewayAPI Build System"
    Write-Info "Command: $Command"
    Write-Info "Timestamp: $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss')"

    $rawConfig = Get-RawConfig

    # Determine which modules to process
    if (-not [string]::IsNullOrEmpty($ModuleName)) {
        $modulesToProcess = @($rawConfig.modules | Where-Object { $_.name -eq $ModuleName })
        if ($modulesToProcess.Count -eq 0) {
            Write-Error-Custom "Module '$ModuleName' not found in configuration"
            Write-Error-Custom "Available modules: $($rawConfig.modules.name -join ', ')"
            Stop-Transcript | Out-Null
            exit 1
        }
    } else {
        $modulesToProcess = $rawConfig.modules
    }

    $failedEntries = @()

    foreach ($moduleEntry in $modulesToProcess) {
        # Determine which versions to process
        if ($NiagaraVersion -eq '*') {
            $versionsToProcess = $moduleEntry.versions.PSObject.Properties.Name
        } else {
            $versionsToProcess = @("")  # empty string = use default or -NiagaraVersion param
        }

        foreach ($ver in $versionsToProcess) {
            $versionLabel = if ($ver -ne '') { $ver } else { 'default' }
            $label = "$($moduleEntry.name) / $versionLabel"
            Write-Header "Processing: $label"

            try {
                $config = Resolve-ModuleConfig -ModuleEntry $moduleEntry -VersionOverride $ver
                $isValid = Validate-Config $config
                if (-not $isValid) {
                    Write-Warning-Custom "[$label] Skipping due to validation warning"
                    continue
                }
                Display-Config-Summary $config

                if ($BuildEnv) {
                    Write-Info "Overriding build environment to: $BuildEnv"
                    $config.module.build_environment = $BuildEnv
                }

                Invoke-BuildCommand -Cmd $Command -Config $config
                Write-Success "[$label] Command '$Command' completed"
            }
            catch {
                Write-Error-Custom "[$label] Command '$Command' failed: $_"
                $failedEntries += $label
            }
        }
    }

    if ($failedEntries.Count -gt 0) {
        Write-Error-Custom "Failed for: $($failedEntries -join ', ')"
        Stop-Transcript | Out-Null
        exit 1
    }

    Write-Header "Build Completed Successfully"
    Write-Success "Command '$Command' finished"
    Write-Info "Log file saved to: $logFile"
    Stop-Transcript | Out-Null
}

# Run main function
Main
