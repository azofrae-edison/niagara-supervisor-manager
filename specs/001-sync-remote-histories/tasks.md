---
description: "Task list for remote history synchronization"
---

# Tasks: Synchronize Remote Histories

**Input**: Design documents in `specs/001-sync-remote-histories/`

**Prerequisites**: [plan.md](plan.md), [spec.md](spec.md), [research.md](research.md), [data-model.md](data-model.md), [operator contract](contracts/remote-history-sync.md), and [quickstart.md](quickstart.md).

**Testing**: Tests are required by the project constitution. Use Niagara's existing `srcTest`/`niagaraTest` workflow. Before each production change, run the focused test and confirm it fails for the intended behavioral reason. A build or test-setup failure is not a valid red test. No production-station writes, deployments, or restarts without explicit authorization.

**Compatibility**: Java 8; maintainer-confirmed Niagara 4.15.1.16 and 4.15.3.28; Gradle wrapper 7.6.4. The 4.15.1.16 compile baseline passed using the available machine JDK 8.0.462. The 4.15.3.28 installation was not found locally and still needs validation.

**Format**: Every task uses `- [ ] Tnnn [P?] [USn?] description`; `[P]` is used only for tasks that can proceed concurrently in separate files. Every task identifies its target file or files.

## Phase 1: Setup

**Purpose**: Keep the verified build baseline current and make the existing test and coverage workflow usable.

- [X] T001 Update `specs/001-sync-remote-histories/plan.md`, `specs/001-sync-remote-histories/research.md`, and `specs/001-sync-remote-histories/quickstart.md` to record the confirmed Java/Niagara/Gradle matrix, the successful Niagara 4.15.1.16 compile, the successful Slot-o-Matic run, and the unavailable local 4.15.3.28 installation.
- [X] T002 Configure `codebuild/build-config.json` and, only as needed, `codebuild/build.ps1` and `supervisormanager/supervisormanager-rt/supervisormanager-rt.gradle.kts` so runtime tests run, overall coverage is gated at 90%, changed-code coverage and non-regression can be evidenced, and exclusions require technical justification and maintainer approval.
- [X] T003 Run the existing compile, test, and coverage commands from `codebuild/build.ps1` and record exact commands, results, test counts, baseline coverage, and any remaining blockers in `specs/001-sync-remote-histories/quickstart.md`; skipped checks are blockers, not passes.

## Phase 2: Foundational

**Purpose**: Verify shared Niagara contracts and completeness risks before feature implementation.

- [X] T004 Verify discovery invocation/result identity, empty and grouped JSON, station and archive-folder traversal, disabled-state checks, import lookup/parenting, trigger copy ownership, generated-slot compatibility, and direct Niagara dependencies against installed version-matched artifacts; record evidence and version gaps in `specs/001-sync-remote-histories/research.md` and `supervisormanager/supervisormanager-rt/supervisormanager-rt.gradle.kts`.
- [X] T005 Determine how the selected discovery API exposes failures for skipped rows and applies its local-station-name filter; document a verified completeness strategy and remaining FR-002/FR-012 validation requirements in `specs/001-sync-remote-histories/research.md`. If complete discovery cannot be established, record the incompatibility as a blocker rather than treating partial results as success.

## Phase 3: User Story 2 - Select an import schedule (Priority: P1)

**Goal**: Let the operator choose an import execution schedule and use it only for newly created imports.

**Independent Test**: Select a valid trigger and discover a missing history; verify the new import has an independent equivalent trigger, existing imports and schedules remain unchanged, and an invalid or absent selection prevents creation.

**Ordering note**: This P1 story is scheduled before US1 production work because creating an import safely depends on its selected schedule. US1 tests can be authored independently after the foundational phase.

### Tests for User Story 2

- [X] T006 [P] [US2] Add controlled schedule-selection tests in `supervisormanager/supervisormanager-rt/srcTest/test/com/edisonnextspain/SupervisorManager/history/BRemoteHistoryScheduleTest.java` for valid and invalid selections, independent trigger ownership, preserving existing imports, and discovery-interval independence.
- [X] T007 [P] [US2] Add Niagara framework schedule tests in `supervisormanager/supervisormanager-rt/srcTest/test/com/edisonnextspain/SupervisorManager/history/BRemoteHistoryScheduleRuntimeTest.java` for trigger parenting/copy semantics and scheduled-import configuration; leave actual remote data-transfer validation to T028.
- [X] T008 [US2] Run T006-T007 through `codebuild/build.ps1 run-tests` and record the intended behavioral red results and exact command in `specs/001-sync-remote-histories/quickstart.md`.

### Implementation for User Story 2

- [X] T009 [US2] Add an operator-selectable import trigger and validation in `supervisormanager/supervisormanager-rt/src/com/edisonnextspain/supervisormanager/history/BRemoteHistorySync.java`; require a valid trigger before creation, snapshot it per run, independently copy it per new import using verified Niagara ownership semantics, and leave existing imports unchanged.
- [X] T010 [US2] Regenerate changed component slots with `codebuild/build.ps1 slotomatic` and verify the resulting persisted property/action declarations in `supervisormanager/supervisormanager-rt/src/com/edisonnextspain/supervisormanager/history/BRemoteHistorySync.java`.
- [X] T011 [US2] Rerun T006-T007 through `codebuild/build.ps1 run-tests`; record green results and any actual scheduled-import runtime limitations in `specs/001-sync-remote-histories/quickstart.md`.

## Phase 4: User Story 1 - Import missing remote histories (Priority: P1)

**Goal**: Discover enabled stations, create only missing imports, and support manual and periodic discovery without duplicates.

**Independent Test**: With a valid selected schedule, two accessible stations and three histories including one existing import, discover and create exactly two imports; repeated/overlapping runs create no duplicates, and disabled stations are reported as skipped without being queried.

### Tests for User Story 1

- [ ] T012 [P] [US1] Add controlled discovery/import tests in `supervisormanager/supervisormanager-rt/srcTest/test/com/edisonnextspain/SupervisorManager/history/BRemoteHistoryDiscoveryTest.java` for station-plus-history identity, same-named histories across stations, existing and duplicate imports, empty results, failed/uncertain existence checks, and safe retry.
- [ ] T013 [P] [US1] Add interval and lifecycle tests in `supervisormanager/supervisormanager-rt/srcTest/test/com/edisonnextspain/SupervisorManager/history/BRemoteHistoryIntervalTest.java` for positive persisted intervals, rejection of zero/negative values without replacing a valid value, timer replacement, start/stop cleanup, and two automatic intervals.
- [ ] T014 [P] [US1] Add overlapping-run tests in `supervisormanager/supervisormanager-rt/srcTest/test/com/edisonnextspain/SupervisorManager/history/BRemoteHistoryConcurrencyTest.java` for requests across component instances, exactly one queued follow-up, and no duplicate imports.
- [X] T015 [US1] Run T012-T014 through `codebuild/build.ps1 run-tests` and verify behavioral red results before changing production behavior; record exact commands and results in `specs/001-sync-remote-histories/quickstart.md`.

### Implementation for User Story 1

- [X] T016 [US1] Implement enabled-station traversal, disabled-station skips, and the verified `BNiagaraHistoryDeviceExt` discovery path in `supervisormanager/supervisormanager-rt/src/com/edisonnextspain/supervisormanager/history/BRemoteHistorySync.java`, including nested folders and incomplete-result detection.
- [X] T017 [US1] Implement station-plus-remote-history identity matching, safe existing-import enumeration, pre-creation rechecks, and legally parented imports with the US2-selected trigger in `supervisormanager/supervisormanager-rt/src/com/edisonnextspain/supervisormanager/history/BRemoteHistorySync.java`; fail closed on uncertain lookup and preserve existing imports.
- [X] T018 [US1] Implement the manual action, positive persisted discovery interval, recurring timer lifecycle, and interval validation in `supervisormanager/supervisormanager-rt/src/com/edisonnextspain/supervisormanager/history/BRemoteHistorySync.java`; keep remote I/O off clock, request, and control-engine threads.
- [X] T019 [US1] Implement bounded supervisor-wide single-flight execution in `supervisormanager/supervisormanager-rt/src/com/edisonnextspain/supervisormanager/history/BRemoteHistorySync.java`: queue one follow-up during an active run, combine additional requests into it, and do not report failed submission or incomplete work as successful.
- [X] T020 [US1] Regenerate changed Niagara slots with `codebuild/build.ps1 slotomatic` and verify persisted compatibility in `supervisormanager/supervisormanager-rt/src/com/edisonnextspain/supervisormanager/history/BRemoteHistorySync.java`; do not hand-edit generated sections.
- [X] T021 [US1] Rerun T012-T014 and the applicable T006-T007 tests through `codebuild/build.ps1 run-tests`; record green results in `specs/001-sync-remote-histories/quickstart.md`.

## Phase 5: User Story 3 - Understand and recover from failures (Priority: P2)

**Goal**: Make station/history failures visible, continue independent work, and allow safe retries.

**Independent Test**: With one inaccessible station and one accessible station, confirm accessible work completes, the component reports partial failure, the station log identifies the affected station/history, and a retry after recovery creates no duplicates.

### Tests for User Story 3

- [ ] T022 [P] [US3] Add controlled failure/retry tests in `supervisormanager/supervisormanager-rt/srcTest/test/com/edisonnextspain/SupervisorManager/history/BRemoteHistoryFailureTest.java` for station access failures, per-import creation failures, disappearing histories, duplicate/import lookup uncertainty, continued independent processing, accurate summaries, and credential-free logs.
- [ ] T023 [P] [US3] Add Niagara runtime outcome tests in `supervisormanager/supervisormanager-rt/srcTest/test/com/edisonnextspain/SupervisorManager/history/BRemoteHistoryFailureRuntimeTest.java` for component summary state and station logging when framework operations fail.
- [X] T024 [US3] Run T022-T023 through `codebuild/build.ps1 run-tests` and verify intended failure-path red results before implementing US3 reporting; record exact commands and results in `specs/001-sync-remote-histories/quickstart.md`.

### Implementation for User Story 3

- [X] T025 [US3] Implement truthful full/partial/failed latest-run summaries and station/history failure logging in `supervisormanager/supervisormanager-rt/src/com/edisonnextspain/supervisormanager/history/BRemoteHistorySync.java`; continue independent work, retain retry safety, identify duplicates/incomplete discovery, never log credentials or sensitive connection data, and rely on Niagara's existing security without adding separate authentication or authorization.
- [X] T026 [US3] Regenerate any changed Niagara slots with `codebuild/build.ps1 slotomatic`, rerun T022-T023 and affected US1/US2 tests through `codebuild/build.ps1`, and record results in `specs/001-sync-remote-histories/quickstart.md`.

## Phase 6: Polish and Cross-Cutting Validation

**Purpose**: Document operations and verify feature behavior, coverage, and compatibility.

- [X] T027 [P] Document the component's configuration, manual and automatic discovery, schedule behavior, disabled stations, summary/log locations, and limitations in `supervisormanager/README.md`.
- [ ] T028 [P] After obtaining explicit authorization for isolated test stations, run T006-T007, T012-T014, and T022-T023 against an isolated supervisor and remote stations; verify acceptance cases, discovery completeness, trigger ownership and actual scheduled data transfer, persistence, lifecycle, concurrency, failures, and retry against `specs/001-sync-remote-histories/quickstart.md`.
- [ ] T029 Run compile, relevant tests, and coverage through `codebuild/build.ps1` for every confirmed Niagara version that is available; record exact commands, exit codes, test counts, overall/changed-code line coverage, non-regression, branch reporting, and approved exclusions in `specs/001-sync-remote-histories/quickstart.md`. Overall and changed-code coverage must each meet 90%; skipped or unavailable checks remain blockers.
- [ ] T030 Verify every acceptance scenario and success criterion against implementation and evidence; record compatibility gaps, unavailable runtime/coverage checks, and unresolved risks in `specs/001-sync-remote-histories/quickstart.md` and update `specs/001-sync-remote-histories/spec.md` only when an approved requirement change is necessary.

## Dependencies and Execution Order

### Phase Dependencies

- Setup T001-T003 is sequential; T003 depends on the test/coverage configuration in T002.
- Foundation T004 follows T003; T005 follows T004 because completeness risks depend on the verified discovery contract.
- US2 T006 and T007 can run in parallel after foundation; T008 requires both. T009 follows T008, T010 follows T009, and T011 follows T010.
- US1 test authoring T012-T014 can proceed in parallel after foundation. T015 follows those tests and the configured test workflow. T016-T019 are sequential changes to the same component; T020 follows them and T021 follows T020.
- US3 T022 and T023 can run in parallel after US1/US2 behavior exists. T024 follows both. T025 follows T024; T026 follows T025.
- T027 and authorized runtime validation T028 can proceed in parallel after the feature behavior is complete. T029 follows implementation and applicable runtime validation; T030 follows T027-T029.
- All Slot-o-Matic generation tasks must be serialized with edits to `BRemoteHistorySync.java`. Missing discovery completeness, incompatible test/coverage tooling, absent runtime access, and coverage shortfalls are reported as blockers, not passes.

### User Story Dependencies

```text
Foundation -> US2 schedule configuration -> US1 discovery/import behavior -> US3 failure outcomes -> final validation
                   \________________ US1 test authoring may start after Foundation
```

US2 and US1 are both P1; US2 production work precedes US1 import creation because each new import requires the selected schedule. The MVP requires both US2 and US1. US3 adds detailed operational outcomes and retry evidence.

### Parallel Opportunities

- **US2**: T006 and T007 use separate test files and can be authored/run in parallel before T008.
- **US1**: T012, T013, and T014 use separate test files and can be authored in parallel after foundation; component production tasks T016-T019 are serialized.
- **US3**: T022 and T023 use separate test files and can be authored in parallel after US1/US2 behavior exists.
- **Polish**: T027 documentation and T028 explicitly authorized isolated runtime testing can proceed in parallel after feature implementation.

## Implementation Strategy

1. Refresh the verified baseline, configure the existing Niagara test/coverage workflow, and complete shared contract/completeness research.
2. Deliver US2 schedule selection, then verify its focused tests.
3. Deliver US1 discovery, duplicate prevention, interval/lifecycle, and single-flight behavior. Validate US1 with US2 as the smallest complete MVP.
4. Deliver US3 truthful summaries, logging, and retry behavior.
5. Document configuration and run the authorized runtime, compatibility, and coverage gates before claiming readiness.
