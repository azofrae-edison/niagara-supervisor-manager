# Validation Quickstart: Synchronize Remote Histories

Do not deploy or write to production stations. Isolated remote-station acceptance requires
explicit authorization.

## Confirmed environment

- Java 8; local machine JDK 8.0.462 was used because configured JDK 8.0.492 was unavailable.
- Niagara 4.15.1.16 is installed; Niagara 4.15.3.28 is not locally available.
- Gradle wrapper 7.6.4, as confirmed by the maintainer.
- The target project has no Git metadata.

## Build and automated tests

Run from the target project's root in Windows PowerShell:

```powershell
.\codebuild\build.ps1 slotomatic -ModuleName supervisormanager -NiagaraVersion Niagara-4.15.1.16 -UseMachineJavaHome
```

Result: **passed**, exit code 0. Slot-o-Matic generated the component and test type sections.

```powershell
.\codebuild\build.ps1 compile -ModuleName supervisormanager -NiagaraVersion Niagara-4.15.1.16 -UseMachineJavaHome
```

Result: **passed**, exit code 0. Gradle completed `jar` and `proguard`; this verifies the
4.15.1.16 compile only, not remote discovery behavior.

```powershell
.\codebuild\build.ps1 run-tests -ModuleName supervisormanager -NiagaraVersion Niagara-4.15.1.16 -UseMachineJavaHome
```

The last completed baseline run on 2026-12-01 **passed** with 30 tests, 0 failures, and
0 skips. Those tests ran
inside Niagara's local TestNG runtime and cover schedule selection/copying, import creation
and retry, station-relative import IDs and names, discovery parsing, interval validation/timer
lifecycle, request coalescing, and failure summaries. They do not connect to remote stations
or prove scheduled data transfer. The baseline run used the Gradle wrapper's `niagaraTest`
task on Windows with Niagara 4.15.1.16, Gradle 7.6.4, and JDK 8.0.462.

After adding the capacity and full-policy properties, production compilation passed. Gradle's
`compileModuleTestJava -x jar -x proguard` failed because its test classpath resolved a module
artifact without the newly generated setters. As a classpath-isolation check, all test sources
then compiled successfully with `javac -source 8 -target 8 -proc:none` against the fresh
production classes, Niagara's `nre.jar`, and installed module JARs. The latest `niagaraTest`
run did not reach execution: Gradle could not replace the installed module JAR because
Windows refused to delete it. The capacity/full-policy, manual-trigger, and immediate
initial-execution assertions are therefore not runtime-verified.
The `niagaraTest` task is configured not to be considered up-to-date so this command does
not silently skip a fresh test run.

Red-green evidence:

- The first implementation-stage run executed 7 tests and failed 6 while the action callback
  and schedule behavior were incomplete.
- A later 21-test run failed the disabled-station case: setting the station's `enabled`
  property false while its status remained OK still queried its history extension. Checking
  both `getEnabled()` and `isDisabled()` fixed the regression; the same suite then passed
  21/21.
- The final 27-test run passed after adding discovery parsing, import retry, timer lifecycle,
  queue coalescing, summaries, and trigger ownership cases.
- A direct low-level `BComponent.set` does not itself call Niagara's `IPropertyValidator`.
  The interval test therefore exercises the registered validator with `Validatable`, the
  framework's validation contract, rather than treating a raw local setter as an operator
  configuration transaction.

```powershell
.\codebuild\build.ps1 check-coverage -ModuleName supervisormanager -NiagaraVersion Niagara-4.15.1.16 -UseMachineJavaHome
```

Result: **failed**, exit code 1. JaCoCo generated a report, but measured overall line
coverage was **47.14% (181/384)** and changed-class line coverage was **57.52% (176/306)**,
both below the required 90%. Branch coverage was **39.78% (74/186)** overall and
**46.25% (74/160)** for `BRemoteHistorySync`. No exclusions have been requested or approved.
Coverage is a merge blocker.

## Current evidence and limitations

- Tests exposed and fixed a disabled-station case: `isDisabled()` alone did not reflect a
  false `enabled` property in a detached test component. The component now checks both
  `getEnabled()` and `isDisabled()`.
- A null `BTimeTrigger` Niagara property default fails during class initialization. The
  component uses Niagara's manual trigger mode as its default; manual is a valid import
  schedule and is copied onto new imports. Tests assert trigger ownership and manual schedule
  acceptance.
- Discovery invokes `BNiagaraHistoryDeviceExt.discoverHistories(Context)`, then compares its
  decoded history IDs with a raw BQL identity query. If discovery is malformed, the query is
  unavailable, or the sets differ, the station fails closed. This completeness check has not
  been exercised against a real remote station.
- Local TestNG has no running Niagara station context (`Sys.getStation()` is unavailable in
  that harness), so extension discovery itself cannot be validated there.
- No Niagara 4.15.3.28 build or runtime test has been performed.
- No isolated supervisor/remote-station acceptance test has been run or authorized.

## Required isolated runtime acceptance

After explicit authorization, use isolated stations and compare observations with the
[operator contract](contracts/remote-history-sync.md) and [specification](spec.md):

1. Configure two remote stations with three distinct histories, including one existing
   import. Choose the desired import trigger and a positive discovery interval. Expect exactly
   two new imports and no changes to the existing one. Verify each new import has the
   configured capacity and full policy, history ID `^<remote historyName>`, and component
   name `Remota_<remote historyName>` unless that name is already occupied.
2. Repeat discovery and issue overlapping manual/timed requests across component instances.
   Verify one queued follow-up, no duplicates, and no success summary before completion.
3. Give both stations a same-named history; verify each gets a separate import. Also verify
   empty stations/networks and nested archive folders.
4. Change the trigger and verify discovery cadence remains independent. Reject zero/negative
   intervals without changing the prior valid interval; restart and verify persistence.
5. Observe two consecutive automatic intervals without manual requests.
6. Make one isolated station unreachable and inject one import-creation failure. Verify
   independent work continues, summaries/logs identify affected stations/histories, and
   retry does not duplicate successful imports.
7. Disable a station via both its enabled setting and disabled status; verify it is not
   queried and is identified as skipped without making the run fail.
8. Verify each new import's execute action is invoked once immediately, including when its
   selected trigger is manual. Confirm the trigger governs subsequent executions and inspect
   the import's Niagara execution state to verify the initial transfer outcome.

## Remaining gates

- Reach at least 90% overall and changed-code line coverage, with non-regression evidence and
  branch reporting where supported. Current coverage is below threshold.
- Validate the supported 4.15.3.28 version when its installation is available.
- Complete authorized isolated-station validation, including discovery completeness,
  network traversal, actual scheduled transfer, lifecycle, concurrency, failures, and retry.
