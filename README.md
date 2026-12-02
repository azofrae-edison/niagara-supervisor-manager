# Niagara Supervisor Manager

Niagara 4 runtime module providing a supervisor service and a component for discovering remote station histories and creating missing history imports.

| Property | Value |
|---|---|
| Status | TBD |
| Module version | 1.0 |
| Niagara Framework | 4.15.1.16 default build target |
| Java | JDK 8 |
| Gradle | Wrapper 7.6.4 |
| Vendor | EdisonNextSpain |

## 1. Overview

### Purpose and features

The `supervisormanager` module adds the `SupervisorManager` Niagara service and its `RemoteHistorySync` component. The component discovers histories on enabled stations in the configured `NiagaraNetwork` and creates imports only when no matching import exists.

- New imports receive the configured capacity, full policy, and an independent copy of the selected execution trigger.
- Manual execution and optional recurring discovery share a single-flight queue; overlapping requests are coalesced into one follow-up.
- Run summaries and station logs report outcomes. Incomplete or inconsistent discovery fails closed for the affected station.

### Scope and limitations

- The module targets Supervisor stations. JACE compatibility is not verified.
- Niagara 4.15.1.16 has local compile and automated-test evidence. Niagara 4.15.3.28 is configured but unverified.
- Remote-station discovery and scheduled data transfer have not been validated in an isolated Niagara runtime.
- The `excludedStations` and `excludedHistories` properties are retained but do not filter discovery.

## 2. Technical Requirements

### Prerequisites

| Requirement | Details |
|---|---|
| Niagara Framework | Matching local installation; 4.15.1.16 is the default target |
| Java JDK | Java 8 full JDK |
| Gradle | Checked-in wrapper, 7.6.4 |
| Build environment | Windows PowerShell for `codebuild/build.ps1` |
| Build configuration | Niagara home, JDK, Niagara user home, and signing-profile paths in `codebuild/build-config.json` |
| Station licensing | A valid `licenseChecker:CheckLicense` service authorized for `supervisorManager` is required for protected operations |
| IDE | VSCode |

The build configuration also lists Niagara 4.15.3.28; it has not been built or runtime-tested in the available validation evidence.

### Compatibility

| Niagara version | Platform | Status |
|---|---|---|
| 4.15.1.16 | Supervisor | Local compile and automated tests recorded; runtime behavior remains unverified |
| 4.15.3.28 | Supervisor | Configured; not tested |
| TBD | JACE | Not verified; the module is intended for Supervisor use |

## 3. Dependencies

The module Gradle build declares these Niagara modules:

| Dependency | Type | Purpose |
|---|---|---|
| `nre` | Niagara | Annotation processing |
| `baja` | Niagara | Framework API |
| `alarm-rt`, `driver-rt`, `fox-rt`, `ndriver-rt` | Niagara | Runtime framework APIs |
| `history-rt`, `niagaraDriver-rt`, `control-rt` | Niagara | History, Niagara network, and control APIs |
| `test-wb` | Niagara test | Module test runtime |
| ProGuard Gradle plugin `7.4.2` | Build | Minified runtime JAR |

Niagara Gradle plugin versions are selected by Niagara version in `codebuild/build-config.json`. Build scripts are the dependency source of truth.

## 4. Project Structure

```text
.
├── supervisormanager/
│   ├── niagara-module.xml
│   └── supervisormanager-rt/
│       ├── src/                 # Runtime components
│       ├── srcTest/             # Niagara module tests
│       └── supervisormanager-rt.gradle.kts
├── specs/001-sync-remote-histories/
├── codebuild/                   # PowerShell build entrypoint and configuration
├── gradle/                      # Gradle Wrapper
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

Feature behavior and validation notes: [operator contract](specs/001-sync-remote-histories/contracts/remote-history-sync.md) and [validation quickstart](specs/001-sync-remote-histories/quickstart.md). Architecture documentation: TBD.

## 5. Getting Started

From a local checkout, configure the paths for your Niagara installation, JDK 8, Niagara user home, and signing profile in `codebuild/build-config.json`. The checked-in paths are machine-specific. The build entrypoint currently uses the Windows Gradle wrapper configuration.

In Windows PowerShell at the repository root:

```powershell
.\codebuild\build.ps1 slotomatic -ModuleName supervisormanager -NiagaraVersion Niagara-4.15.1.16 -UseMachineJavaHome
.\codebuild\build.ps1 compile -ModuleName supervisormanager -NiagaraVersion Niagara-4.15.1.16 -UseMachineJavaHome
.\codebuild\build.ps1 run-tests -ModuleName supervisormanager -NiagaraVersion Niagara-4.15.1.16 -UseMachineJavaHome
```

**Build output:** `supervisormanager/supervisormanager-rt/build/libs/`.

Linux and macOS build setup is TBD; the checked-in configuration uses Windows paths and the Windows Gradle wrapper.

## 6. Deployment and Configuration

Install the correctly built and signed runtime module on a Niagara Supervisor, then add `SupervisorManager` and a `RemoteHistorySync` component in Workbench. A valid `CheckLicense` station service is required. Deployment and rollback procedures: TBD. Do not use production stations for validation without authorization.

Configure these component properties in Workbench:

| Property | Default / behavior |
|---|---|
| `importExecutionTime` | Manual trigger; governs subsequent executions of new imports |
| `capacity` | Niagara default; applies to new imports |
| `fullPolicy` | Niagara default; applies to new imports |
| `discoveryInterval` | No automatic discovery unless set to a positive duration |
| `latestRunSummary` | Displays the latest completed run outcome |
| `execute` | Action to request discovery |

Each created import is executed once immediately, regardless of trigger. Existing imports are not changed. Environment-variable configuration for the running module: TBD.

## 7. Development and Contributing

- Follow [.specify/memory/constitution.md](.specify/memory/constitution.md), Java 8 compatibility, and existing Niagara component conventions.
- Use the existing build and test workflow; do not manually edit Slot-o-Matic generated code.
- The constitution specifies `<type>/<short-description>` branches and Conventional Commits.
- `CONTRIBUTING.md` and a pull-request process: TBD.
- Do not commit credentials or signing keys.

## 8. Testing

| Test type | Framework | Command / evidence |
|---|---|---|
| Module tests | Niagara TestNG runtime | `.\codebuild\build.ps1 run-tests -ModuleName supervisormanager -NiagaraVersion Niagara-4.15.1.16 -UseMachineJavaHome` |
| Niagara integration | Isolated Supervisor and remote stations | TBD; not yet validated |
| Coverage | JaCoCo | `.\codebuild\build.ps1 check-coverage -ModuleName supervisormanager -NiagaraVersion Niagara-4.15.1.16 -UseMachineJavaHome` |

The last recorded successful test run passed 30 tests with no failures or skips. The latest attempt did not reach test execution because Windows could not replace an installed module JAR that was in use. Recorded line coverage is 47.14% overall and 57.52% for `BRemoteHistorySync`, below the constitution's 90% requirement; coverage remains a merge blocker. See the [validation quickstart](specs/001-sync-remote-histories/quickstart.md) for evidence and outstanding checks.

Test reports are generated under `build/reports/supervisormanager-rt/`; JaCoCo HTML output is under `supervisormanager/supervisormanager-rt/build/reports/jacoco/niagaraTest/html/`. CI pipeline: TBD.

## 9. Versioning and Releases

- **Module version:** `1.0`, configured in `build.gradle.kts`.
- **Versioning scheme, Git tag format, release process, and artifact repository:** TBD.
- No `CHANGELOG.md` is present.

## 10. Maintenance and Support

### Troubleshooting

| Issue | Resolution |
|---|---|
| Niagara installation or signing profile is not found | Check the selected version's paths in `codebuild/build-config.json`. |
| Tests cannot replace an installed module JAR | Close the process holding the JAR, then rerun the test command. |
| No imports are created for a station | Check the component's latest run summary and station log; incomplete or inconsistent discovery intentionally fails closed. |

### Documentation

- [Project constitution](.specify/memory/constitution.md)
- [Remote history operator contract](specs/001-sync-remote-histories/contracts/remote-history-sync.md)
- [Feature validation quickstart](specs/001-sync-remote-histories/quickstart.md)
- [Build configuration](codebuild/build-config.json)
- [Niagara developer documentation](https://docs.niagara-community.com/)

**Maintainer, support contact, and issue tracker:** TBD

---

Copyright © 2026 EdisonNextSpain. All rights reserved.
