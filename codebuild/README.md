Build system — usage
=====================

This folder contains helper scripts and configuration used by the repository build system.

Quick overview
- `build-config.json`: per-module build settings and per-Niagara-version overrides.
- `build.ps1`: PowerShell entrypoint that reads `build-config.json`, resolves the selected version, and invokes the Gradle wrapper passing resolved values as system properties.

Running the build (Windows - PowerShell)
- Open PowerShell at the repository root.
- Basic commands:
  - `.uild.ps1 compile`
  - `.uild.ps1 run-tests`
  - `.uild.ps1 build-all`
- Example: build `pointprovisioner` for a specific Niagara version:
  ```powershell
  .\codebuild\build.ps1 build-all -ModuleName pointprovisioner -NiagaraVersion "Niagara-4.15.3.28"
  ```

Running the build (Linux / macOS)
- Install PowerShell Core (`pwsh`) and run the same script with `pwsh`:
  ```bash
  pwsh ./codebuild/build.ps1 build-all -ModuleName pointprovisioner -NiagaraVersion 'Niagara-4.15.3.28'
  ```
- Important: `build-config.json` uses Windows paths and `gradle_executable` values by default (e.g. `".\\gradlew.bat"`). For Linux/macOS, update the matching module `base` entry to use POSIX paths and `gradle_executable: "./gradlew"` before running.

How `build-config.json` maps to Gradle plugin versions
- Location: `modules[] -> versions -> <Niagara-version> -> gradle` contains keys `gradle_plugin_version` and `settings_plugin_version`.
- `build.ps1` resolves the active Niagara version and then passes these values to Gradle using system properties:
  - `-Dgradle_plugin_version=<value>`
  - `-Dsettings_plugin_version=<value>`
- `build.gradle.kts` (project root) now respects these system properties during plugin resolution. Resolution order in `build.gradle.kts` is (first match wins):
  1. project properties: `NIAGARA_GRADLE_PLUGIN_VERSION` / `NIAGARA_SETTINGS_PLUGIN_VERSION` (from `gradle.properties` or `-P`)
  2. alternative project properties: `niagaraGradlePluginVersion` / `niagaraSettingsPluginVersion`
  3. system properties: `-Dgradle_plugin_version` / `-Dsettings_plugin_version`
  4. environment variables: `NIAGARA_GRADLE_PLUGIN_VERSION` / `NIAGARA_SETTINGS_PLUGIN_VERSION`
  5. fallback defaults in `build.gradle.kts`

Override examples
- Set in `gradle.properties` (recommended for persistent project-level pin):
  ```properties
  NIAGARA_GRADLE_PLUGIN_VERSION=7.6.22
  NIAGARA_SETTINGS_PLUGIN_VERSION=7.6.4
  ```
- Export an environment variable (session-scoped):
  ```bash
  export NIAGARA_GRADLE_PLUGIN_VERSION=7.6.22
  ```
- Pass directly when invoking the Gradle wrapper (build scripts do this):
  ```powershell
  # build.ps1 does: gradlew -Dgradle_plugin_version=7.6.22 -Dsettings_plugin_version=7.6.4 ...
  ```

Notes and tips
- If you add Linux targets, ensure `gradle_executable` is set to `./gradlew` and file paths use `/` separators.
- The build script already forwards other resolved paths (e.g., `niagara_home`, `niagara_user_home`, `signing_profile`) to Gradle as `-P` project properties so Gradle tasks can use them.

If you want, I can:
- Update `codebuild/build-config.json` versions to include POSIX paths and `gradle_executable: "./gradlew"` for Linux targets.
- Add a short `CONTRIBUTING.md` section with recommended practices for pinning plugin versions.
# NiagaraGatewayAPI Build System

This directory includes a PowerShell-based build entrypoint (`build.ps1`) and configuration system for compiling, testing, and publishing the NiagaraGatewayAPI module on Windows.

## Quick Start

```powershell
# Compile the module
.\build.ps1 compile

# Run tests
.\build.ps1 run-tests

# Check code coverage
.\build.ps1 check-coverage

# Publish to Niagara modules directory
.\build.ps1 publish

# Clean build artifacts
.\build.ps1 clean

# Full build pipeline
.\build.ps1 build-all

# Sign the module for release
.\build.ps1 sign
```

## Commands Reference

### `compile`
Compiles the NiagaraGatewayAPI module and generates the JAR file.

**Output**: `NiagaraGatewayAPI/NiagaraGatewayAPI-rt/build/libs/*.jar`

```powershell
.\build.ps1 compile
```

---

### `run-tests`
Runs the module test suite using Niagara's test framework.

**Prerequisites**: Module must be compiled first
**Output**: Test results in standard gradle output

```powershell
.\build.ps1 run-tests
```

---

### `check-coverage`
Generates and validates code coverage reports against the configured threshold (default: 60%).

**Prerequisites**: Tests must have been executed
**Output**: JaCoCo HTML coverage report in `NiagaraGatewayAPI/NiagaraGatewayAPI-rt/build/reports/jacoco/niagaraTest/html/`

```powershell
.\build.ps1 check-coverage
```

**Fails if** coverage is below threshold. Override with `-SkipCoverageCheck` flag.

---

### `publish`
Publishes the compiled JAR to the Niagara modules directory.

**Destination**: `{niagara_home}/modules/{vendor}/{module}/{version}/`

**Prerequisites**: Module must be compiled
**Output**: Module available in Niagara

```powershell
.\build.ps1 publish
```

---

### `clean`
Removes all build artifacts and temporary files.

```powershell
.\build.ps1 clean
```

---

### `build-all`
Executes a complete build pipeline: **clean → compile → run-tests → check-coverage**

```powershell
.\build.ps1 build-all

# Skip coverage check during full build
.\build.ps1 build-all -SkipCoverageCheck
```

---

### `sign`
Signs the compiled module using the configured signing profile for release distribution.

**Prerequisites**: Module must be compiled
**Signing Profile**: Configured in `build-config.json` (`paths.signing_profile`)

```powershell
.\build.ps1 sign
```

---

## Configuration

Configuration is stored in a single **`build-config.json`** file at the project root. The file uses a **base + versions** structure to avoid duplication:

- **`base`** section: Shared configuration across all Niagara versions (gradle_executable, coverage, module, logging)
- **`versions`** section: Version-specific configuration that overrides base settings (paths, gradle, publishing)
- **`default_version`**: Which Niagara version to use if not specified via `-NiagaraVersion` parameter

### Structure

```json
{
  "default_version": "4.15.1.16",
  "base": {
    "gradle_executable": ".\\gradlew.bat",
    "module_paths": [
      { "path": "AlarmManager\\AlarmManager-rt", "has_tests": true },
      { "path": "AlarmManager\\AlarmManager-ux", "has_tests": false },
      { "path": "AlarmManager\\AlarmManager-wb", "has_tests": false }
    ],
    "coverage": {
      "enabled": true,
      "threshold_percentage": 60,
      "report_format": "html",
      "check_on_build": true
    },
    "module": {
      "vendor": "EdisonNextSpain",
      "name": "NiagaraGatewayAPI",
      "version": "1.0",
      "build_environment": "dev"
    },
    "logging": {
      "verbose": false,
      "log_file": ".\\build-logs\\build.log",
      "timestamp_format": "yyyy-MM-dd HH:mm:ss"
    }
  },
  "versions": {
    "4.15.1.16": {
      "paths": {
        "niagara_home": "c:\\niagara\\niagara-4.15.1.16",
        "niagara_user_home": "C:\\Users\\enrique.azofra\\Niagara4.15\\TridiumEMEA",
        "signing_profile": "C:\\SigningProfiles\\Gradle_7.6.4\\edison_next_profile.xml"
      },
      "gradle": {
        "version": "7.6.4",
        "jdk_auto_detect": true,
        "timeout_minutes": 30,
        "parallel_execution": false,
        "print_stacktrace": true
      },
      "publishing": {
        "destination_type": "niagara-modules",
        "output_subdirectory": "modules",
        "preserve_build_output": true
      }
    },
    "4.16.0.0": {
      "paths": {
        "niagara_home": "c:\\niagara\\niagara-4.16.0.0",
        "niagara_user_home": "C:\\Users\\enrique.azofra\\Niagara4.16\\TridiumEMEA",
        "signing_profile": "C:\\SigningProfiles\\Gradle_7.7.0\\edison_next_profile.xml"
      },
      "gradle": {
        "version": "7.7.0",
        "jdk_auto_detect": true,
        "timeout_minutes": 30,
        "parallel_execution": false,
        "print_stacktrace": true
      },
      "publishing": {
        "destination_type": "niagara-modules",
        "output_subdirectory": "modules",
        "preserve_build_output": true
      }
    }
  }
}
```

### Key Configuration Fields

| Field | Section | Description | Default |
|-------|---------|-------------|---------|
| `default_version` | Root | Default Niagara version to use | `4.15.1.16` |
| `gradle_executable` | base | Path to gradle wrapper | `.\\gradlew.bat` |
| `module_paths` | base | Array of modules to build, each with `path` and `has_tests` | See below |
| `module_paths[].path` | base | Relative path to a module root | Module-specific |
| `module_paths[].has_tests` | base | Whether the module has a test suite (enables `run-tests` and `check-coverage`) | `false` |
| `coverage.threshold_percentage` | base | Minimum code coverage required | `60` |
| `module.build_environment` | base | Build context (dev/test/release) | `dev` |
| `paths.niagara_home` | versions[*] | Path to Niagara installation | Version-specific |
| `paths.signing_profile` | versions[*] | Path to signing certificate | Version-specific |
| `gradle.version` | versions[*] | Gradle wrapper version | Version-specific |

### Adding a New Niagara Version

To support a new Niagara version (e.g., 4.17.0.0):

1. Add a new entry to the `versions` object:

```json
"versions": {
  "4.15.1.16": { ... },
  "4.16.0.0": { ... },
  "4.17.0.0": {
    "paths": {
      "niagara_home": "c:\\niagara\\niagara-4.17.0.0",
      "niagara_user_home": "C:\\Users\\YourUser\\Niagara4.17\\TridiumEMEA",
      "signing_profile": "C:\\SigningProfiles\\Gradle_7.8.0\\edison_next_profile.xml"
    },
    "gradle": {
      "version": "7.8.0",
      "jdk_auto_detect": true,
      "timeout_minutes": 30,
      "parallel_execution": false,
      "print_stacktrace": true
    },
    "publishing": {
      "destination_type": "niagara-modules",
      "output_subdirectory": "modules",
      "preserve_build_output": true
    }
  }
}
```

2. Optionally update `default_version` to the new version:

```json
"default_version": "4.17.0.0"
```

### Customizing Configuration

Edit `build-config.json` to adjust configuration. Common scenarios:

**Change Default Niagara Version**:
```json
"default_version": "4.16.0.0"
```

**Lower Coverage Threshold**:
```json
"base": {
  "coverage": {
    "threshold_percentage": 50
  }
}
```

**Update Niagara Path for a Version**:
```json
"versions": {
  "4.15.1.16": {
    "paths": {
      "niagara_home": "d:\\custom\\niagara-4.15.1.16"
    }
  }
}
```

**Disable Coverage Checking**:
```json
"base": {
  "coverage": {
    "enabled": false
  }
}
```

**Add a New Module**:
```json
"base": {
  "module_paths": [
    { "path": "AlarmManager\\AlarmManager-rt", "has_tests": true },
    { "path": "AlarmManager\\AlarmManager-ux", "has_tests": false },
    { "path": "AlarmManager\\AlarmManager-wb", "has_tests": false },
    { "path": "AlarmManager\\AlarmManager-newmodule", "has_tests": true }
  ]
}
```

> **Note:** Only modules with `"has_tests": true` participate in `run-tests` and `check-coverage`. Modules with `"has_tests": false` are still compiled, signed, cleaned, and published.

---

## Advanced Usage

### Command-Line Options

#### `-Verbose`
Enable detailed output (passes `--info` to gradle)

```powershell
.\build.ps1 compile -Verbose
```

#### `-SkipCoverageCheck`
Skip coverage validation even if enabled in config

```powershell
.\build.ps1 build-all -SkipCoverageCheck
```

#### `-BuildEnv`
Override the build environment from config

```powershell
.\build.ps1 compile -BuildEnv release
```

**Valid values**: `dev`, `test`, `release`

#### `-NiagaraVersion`
Use a specific Niagara version from the configuration (must be defined in `versions` section of `build-config.json`)

```powershell
# Use Niagara 4.16.0.0 instead of the default version
.\build.ps1 compile -NiagaraVersion 4.16.0.0

# Combine with other options
.\build.ps1 build-all -NiagaraVersion 4.16.0.0 -Verbose
```

**Available versions**: Check the `versions` keys in `build-config.json`
**Default version**: Specified by `default_version` in `build-config.json`

---

### Logging

All builds generate timestamped logs in the `build-logs/` directory:

```
build-logs/
├── build_2026-04-14_10-30-45.log
├── build_2026-04-14_10-35-22.log
└── build_2026-04-14_11-02-18.log
```

Each log file contains:
- Full command execution details
- Gradle output
- Coverage metrics
- Error messages with stack traces (if any)

---

## Troubleshooting

### Gradle Wrapper Not Found
```
Error: Gradle wrapper not found at: .\gradlew.bat
```

**Solution**: Ensure you're running from the project root directory with the build.ps1 file.

---

### Coverage Report Not Found
```
Warning: Coverage report not found at expected location
```

**Solutions**:
1. Ensure tests have been run: `.\build.ps1 run-tests`
2. Check `NiagaraGatewayAPI/NiagaraGatewayAPI-rt/build/reports/jacoco/` exists
3. Review gradle output: `.\build.ps1 check-coverage -Verbose`

---

### Coverage Below Threshold
```
✗ Coverage 55% is below threshold of 60%
```

**Options**:
1. Increase test coverage to meet threshold
2. Adjust threshold in `build-config.json` (`coverage.threshold_percentage`)
3. Skip coverage check for this run: `.\build.ps1 build-all -SkipCoverageCheck`

---

### Signing Profile Not Found
```
✗ Signing profile not found: C:\SigningProfiles\Gradle_7.6.4\edison_next_profile.xml
```

**Solution**: Update the path in `build-config.json` under `paths.signing_profile` to match your actual signing profile location.

---

### Permission Denied (Execution Policy)

If you get a PowerShell execution policy error:

```powershell
# Temporarily allow script execution for this session
Set-ExecutionPolicy -ExecutionPolicy Bypass -Scope Process

# Then run the build
.\build.ps1 compile
```

---

## Integration with CI/CD

The build system is designed for local Windows development. For CI/CD integration:

1. Ensure the CI environment has:
   - PowerShell 5.0 or later
   - Gradle wrapper (checked into repository)
   - JDK 8 (as per Niagara requirements)
   - `build-config.json` with CI-specific paths

2. Call from CI scripts:
   ```powershell
   .\build.ps1 build-all
   ```

3. Parse logs from `build-logs/` directory for verification

---

## Gradle Integration

The build script delegates to the Gradle build system. All underlying Gradle tasks are in:

- **Root**: [build.gradle.kts](build.gradle.kts)
- **Module**: [NiagaraGatewayAPI/NiagaraGatewayAPI-rt/NiagaraGatewayAPI-rt.gradle.kts](NiagaraGatewayAPI/NiagaraGatewayAPI-rt/NiagaraGatewayAPI-rt.gradle.kts)

To directly invoke gradle tasks:

```powershell
.\gradlew.bat -p NiagaraGatewayAPI\NiagaraGatewayAPI-rt jar
```

---

## Environment Variables

The build script respects these environment variables (if set):

- `NIAGARA_HOME` — Overrides `paths.niagara_home` from config
- `GRADLE_HOME` — Java 8 toolchain path (if JDK auto-detection fails)

Example:

```powershell
$env:NIAGARA_HOME = "c:\niagara\niagara-4.16.0.0"
.\build.ps1 compile
```

---

## File Structure

```
niagara-gateway-api/
├── build.ps1                    # Main build entrypoint (THIS FILE)
├── build-config.json            # Configuration file
├── build-logs/                  # Build logs directory (auto-created)
│   └── build_2026-04-14_*.log
├── build.gradle.kts             # Root gradle config
├── gradle/                       # Gradle wrapper
├── NiagaraGatewayAPI/            # Module directory
│   ├── niagara-module.xml
│   └── NiagaraGatewayAPI-rt/
│       ├── NiagaraGatewayAPI-rt.gradle.kts
│       ├── build/                # Build output (created by gradle)
│       │   ├── libs/             # Compiled JAR files
│       │   └── reports/          # Coverage reports
│       └── src/                  # Source code
└── gradle.properties             # Local gradle properties
```

---

## See Also

- [Gradle Wrapper Documentation](https://docs.gradle.org/7.6.4/userguide/gradle_wrapper.html)
- [Niagara Module Development](https://www.tridium.com/)
- [JaCoCo Code Coverage Tool](https://www.eclemma.org/jacoco/)

---

## Questions or Issues?

Review the build logs in `build-logs/` directory for detailed execution traces. Enable verbose mode for additional diagnostics:

```powershell
.\build.ps1 <command> -Verbose
```
