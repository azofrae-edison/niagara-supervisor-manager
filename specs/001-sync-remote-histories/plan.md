# Implementation Plan: Synchronize Remote Histories

**Branch**: None; the target project has no Git repository. The setup script's `001-sync-remote-histories` value is the feature identifier, not a branch. | **Date**: 2026-12-01 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/001-sync-remote-histories/spec.md`

## Summary

Extend the existing supervisor-side component to discover enabled stations' histories using each station's Niagara history device extension, add only missing Niagara history imports, and apply an operator-selected import execution trigger. Skip disabled stations and identify them in the latest run summary. A separate persisted interval drives recurring discovery; the existing execute action also requests a run. Keep remote work off request and control threads, queue one follow-up for overlapping requests across the supervisor, show the latest completed-run summary on the component, and log failure details. Do not add a separate identity or permission-enforcement mechanism; Niagara's existing security applies. Detailed choices and unresolved integration evidence are in [research.md](research.md).

**Implementation status: In progress; not ready to merge.** The maintainer confirmed Java 8, Niagara 4.15.1.16 and 4.15.3.28, and the Gradle 7.6.4 wrapper. Slot-o-Matic and compilation pass for Niagara 4.15.1.16 using the available machine JDK 8.0.462. The local Niagara TestNG workflow executes 27 tests successfully. Overall JaCoCo coverage is 47.14%, below the mandatory 90%; station runtime behavior and Niagara 4.15.3.28 remain unvalidated. Discovery may log and skip individual rows; the implementation fails closed by comparing extension discovery with raw BQL, but that completeness check still needs isolated remote-station validation.

## Technical Context

**Language/Version**: Java 8. The maintainer-confirmed Niagara runtime matrix is 4.15.1.16 and 4.15.3.28.

**Primary Dependencies**: The runtime module declares Niagara `baja`, `alarm-rt`, `driver-rt`, `fox-rt`, `ndriver-rt`, `history-rt`, `niagaraDriver-rt`, and `control-rt`, plus the existing Niagara test/JaCoCo plugins. `history-rt` provides `BHistoryId`; `driver-rt` provides the history descriptor base types; `alarm-rt` provides types referenced by device APIs; `fox-rt` provides station connection types; `niagaraDriver-rt` provides station history extension/import types; `control-rt` provides `BTimeTrigger`.

**Storage**: Niagara station component configuration and existing per-station import descriptors; outcome storage is operational state, not a new database.

**Testing**: Niagara `test-wb`, `niagaraTest`, and JaCoCo are declared. Seven Niagara test classes execute 27 tests locally; `niagaraTest` is configured not to be considered up-to-date. JaCoCo reports 47.14% overall line coverage (181/384), below the constitution's 90% overall and changed-code gates. No isolated remote-station acceptance test has been authorized or run.

**Target Platform**: Supervisor station, with Workbench configuration. Niagara 4.15.1.16 and 4.15.3.28 are confirmed targets; only 4.15.1.16 is installed locally, so 4.15.3.28 compatibility remains unvalidated.

**Project Type**: Niagara runtime module.

**Performance Goals**: No numerical throughput target is specified. Discovery and remote I/O must not block request, clock, or control-engine threads; use bounded work and avoid per-history thread creation.

**Constraints**: Preserve component/slot serialization and existing imports; rely on Niagara's existing security without adding custom enforcement; no remote production changes or deployments without authorization. The 4.15.1.16 compile is a build result only, not proof of feature behavior or 4.15.3.28 compatibility.

**Scale/Scope**: Consider all configured stations, including nested device folders; discover histories only for enabled stations. Report disabled stations as skipped. No assumed upper bound; streaming or bounded processing where supported. Existing exclusion slots have no defined behavior in this feature.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

**Pre-research evaluation**: Proposed use of the existing runtime module, generated-slot workflow, Niagara security, and focused scope aligns with the constitution. The 4.15.1.16 compile and local TestNG suite pass. Coverage remains below threshold; the 4.15.3.28 build and remote-station behavior are unverified mandatory gates, not waivers.

**Post-design evaluation**: The proposed design does not waive any constitutional requirement. The following must be included as implementation and validation tasks; they do not prevent planning. Unmet validation requirements remain merge blockers.

1. **Discovery integration**: The requester approved Niagara's own functions, including the extension's discovery mechanism. In the inspected 4.15.1.16 implementation, the method returns JSON rather than `BINDiscoveryObject[]`; its helper logs and skips individual failed rows and filters device names matching the local station. Verify invocation, JSON/identity mapping, completeness and failure reporting during implementation and isolated runtime validation, including that filter. The `com.tridium` package is a compatibility risk; verify each supported version rather than assuming a stable API. If complete discovery or truthful failure reporting cannot be established, the feature is not ready to merge.
2. **TDD and coverage**: Enable and prove the established test and coverage workflow, verify meaningful red-green tests, at least 90% overall and changed-code line coverage, non-regression, branch reporting where supported, and approved exclusions. Missing evidence blocks merge.
3. **Runtime**: Local Niagara TestNG verifies trigger ownership, timer lifecycle, disabled-state handling, discovery parsing, and queue coalescing. Confirm authorized isolated supervisor and remote test stations, folder traversal, completeness, actual scheduled transfer, and concurrent runs with real Niagara. No remote station has been operated; no separate security mechanism is planned.
4. **Compatibility**: Keep Java 8 and the confirmed Niagara 4.15.1.16/4.15.3.28 matrix with the Gradle 7.6.4 wrapper. Validate both Niagara releases before claiming compatibility; 4.15.3.28 is not installed locally. Do not upgrade the toolchain.

## Project Structure

### Documentation (this feature)

```text
specs/001-sync-remote-histories/
├── spec.md
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
└── contracts/
    └── remote-history-sync.md
```

### Source Code (repository root)

```text
supervisormanager/
├── niagara-module.xml
├── README.md
└── supervisormanager-rt/
    ├── supervisormanager-rt.gradle.kts
    ├── src/com/edisonnextspain/supervisormanager/
    │   ├── BSupervisorManager.java
    │   └── history/BRemoteHistorySync.java
    └── srcTest/test/
codebuild/
├── build-config.json
└── build.ps1
```

**Structure Decision**: Extend the existing runtime module and its existing test source tree; use small helpers only where needed for deterministic testing or framework integration. Do not introduce a separate service or parallel build system. Adjust build/test configuration only as necessary to meet the mandatory gates.

## Implementation Sequence

1. Make the existing test/coverage workflow usable and establish its baseline, then write and run meaningful failing tests before feature production edits. Include station/history identity collisions, pre-existing duplicates, invalid schedules, interval persistence/rejection, independent scheduling, retry, partial failures, uncertain lookup, disabled-station reporting, and exactly one queued follow-up for overlapping requests across component instances.
2. Verify the extension discovery's invocation, result schema and identity, network traversal, per-station existing import enumeration including nested archive folders, legal parenting, schedule-trigger ownership/copying, and bounded execution against version-matched documentation and isolated runtime evidence as the relevant implementation and test work proceeds. Specifically investigate skipped rows and the local-station-name filter; do not report complete success if completeness cannot be established.
3. Implement a serialized supervisor-wide discovery runner and lifecycle-managed timer, plus the operator action and persisted settings. Requests during a run queue one follow-up; combine further requests during that run into it. Keep remote calls off clock/action/control threads; take a stable settings snapshot per run; fail closed if import existence cannot be established.
4. Skip disabled stations; compare actual station/history identities, re-check before creation, and create legally parented imports with independent copies of the chosen execution trigger. Show the latest completed-run summary including skipped stations on the component and log station/history failure details without changing existing imports. Verify the framework's ownership and atomicity rules before choosing exact mechanisms.
5. Regenerate Niagara slots through the project workflow; update operational documentation; run focused tests, compatible coverage checks, and authorized isolated-station acceptance tests in [quickstart.md](quickstart.md).

## Complexity Tracking

The requester explicitly approved use of Niagara's own functions, including internal Niagara APIs. This does not establish their cross-version compatibility or remove the need for runtime and coverage evidence; document the specific APIs actually used and their compatibility risks.
