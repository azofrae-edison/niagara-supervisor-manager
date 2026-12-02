# Feature Specification: Synchronize Remote Histories

**Feature Branch**: Not applicable (target project is not a Git repository)

**Created**: 2026-11-30

**Status**: Draft

**Input**: Automatically discover remote histories from Niagara stations configured in the Niagara network, create missing history imports, and configure their import schedule.

## Clarifications

### Session 2026-11-30

- Q: What should happen when discovery is requested while another discovery run is still active? → A: Queue one follow-up run after the current run finishes; combine additional overlapping requests into that follow-up.
- Q: Whose permissions should automatic discovery use when no operator is signed in? → A: Do not add a separate identity or permission-enforcement step; Niagara handles its existing security.
- Q: Where should operators see the result of an automatic discovery run? → A: Show the latest run summary on the component and record failure details in the station log.
- Q: How should discovery handle a station that is configured but disabled? → A: Skip disabled stations and report them as skipped in the run summary.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Import missing remote histories (Priority: P1)

As a supervisor operator, I want remote histories from configured stations to be discovered and missing imports created, so that I do not have to configure each history individually.

**Why this priority**: Discovering and creating missing imports is the core value of the feature.

**Independent Test**: Configure two accessible stations with a mixture of imported and not-yet-imported histories, select a valid import schedule, and run discovery. Check the resulting imports and the run outcome.

**Acceptance Scenarios**:

1. **Given** two accessible configured stations with three distinct remote histories and one existing import, **When** discovery runs, **Then** the two missing imports are created, each new import is executed once immediately, and the existing import is unchanged.
2. **Given** an unchanged set of stations, histories, and imports after a successful run, **When** discovery runs again, **Then** no duplicate imports are created.
3. **Given** two stations each have a history with the same name, **When** discovery runs, **Then** each station's history is considered separately and receives its own import if missing.
4. **Given** an accessible station with no remote histories, **When** discovery runs, **Then** no imports are created for that station and it is not reported as failed.
5. **Given** a valid discovery interval and import schedule are configured, **When** the discovery interval elapses, **Then** discovery runs automatically without an operator request.
6. **Given** a discovery run is active, **When** one or more manual or automatic discovery requests arrive, **Then** exactly one follow-up run is queued and starts after the active run finishes.
7. **Given** a configured station is disabled, **When** discovery runs, **Then** the station is not queried, no imports are created for it, and the run summary identifies it as skipped.

---

### User Story 2 - Select an import schedule (Priority: P1)

As a supervisor operator, I want to select the schedule used for newly created history imports, so that their data is imported at the intended times.

**Why this priority**: Created imports need a usable schedule to perform their intended function.

**Independent Test**: Select an available import schedule, discover a missing history, and verify that the created import uses that schedule.

**Acceptance Scenarios**:

1. **Given** a valid schedule has been selected, **When** an import is created, **Then** the import uses that schedule for subsequent executions and its execute action is invoked once immediately.
2. **Given** no valid schedule is selected, **When** discovery is requested, **Then** the operator is informed and no new imports are created.
3. **Given** an existing import has a different schedule, **When** discovery runs, **Then** that existing import and its schedule remain unchanged.
4. **Given** a valid discovery interval is configured, **When** the operator changes the import schedule, **Then** the discovery interval remains unchanged and newly created imports use the new import schedule.
5. **Given** a configured discovery interval, **When** an operator attempts to set it to zero or a negative duration, **Then** the invalid value is rejected and the previously valid interval remains in effect.

---

### User Story 3 - Understand and recover from failures (Priority: P2)

As a supervisor operator, I want to know when discovery or import creation fails, so that I can correct the problem and retry without creating duplicates.

**Why this priority**: Unreachable stations or failed operations must not be mistaken for successful synchronization.

**Independent Test**: Make one configured station unavailable while another is accessible, run discovery, inspect the outcome, restore access, and run it again.

**Acceptance Scenarios**:

1. **Given** one station is unavailable and another is accessible, **When** discovery runs, **Then** the accessible station is processed and the run identifies the unavailable station and reports a partial failure.
2. **Given** creation of one import fails, **When** the remaining histories are processed, **Then** the failure identifies the affected station and history, and the run is not reported as fully successful.
3. **Given** a previous run partially failed, **When** its cause is corrected and discovery runs again, **Then** missing imports can be created without duplicating successful imports.
4. **Given** an automatic run finishes with a station or history failure, **When** an operator checks the component and station log, **Then** the component shows the latest run summary and the log identifies the affected station or history and failure.

### Edge Cases

- A network with no configured stations completes with no imports created.
- Disabled stations are skipped and identified in the run summary; a skip alone does not make the run a failure.
- A discovered history that disappears before import creation is reported as a failure rather than as an import success.
- Existing duplicate imports are reported but are not removed or modified; no additional duplicate is created.
- If an import cannot be reliably checked for existence, no potentially duplicate import is created for that history and the uncertainty is reported as a failure.
- If discovery requests overlap, one follow-up run is queued and further overlapping requests are combined into it; neither run may create duplicate imports for the same remote history.
- Permissions or access failures are reported without exposing credentials or sensitive connection details.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The supervisor MUST consider every Niagara station configured in its Niagara network for each discovery run, skip disabled stations without querying them, and identify those stations as skipped in the run summary.
- **FR-002**: The system MUST discover the remote histories available from each accessible, enabled configured station.
- **FR-003**: The system MUST compare each discovered history with existing imports using both its station identity and remote history identity.
- **FR-004**: The system MUST create one import for each discovered history that has no existing import and MUST NOT create an additional import for a history already imported.
- **FR-005**: The system MUST preserve existing imports, including their schedules and other settings, during discovery.
- **FR-006**: Operators MUST be able to select from the schedules available for history imports, every newly created import MUST use the selected schedule for subsequent executions, and its execute action MUST be invoked once immediately regardless of the selected schedule.
- **FR-007**: A run without a valid selected schedule MUST report the configuration problem and MUST NOT create imports.
- **FR-008**: The system MUST support an operator-requested discovery run.
- **FR-009**: Operators MUST be able to configure a positive discovery interval, which MUST be retained across restarts and used to trigger recurring automatic discovery independently of the selected history import schedule. Zero or negative intervals MUST be rejected without replacing the previous valid interval.
- **FR-010**: A failure to access or discover one station MUST NOT prevent processing other accessible stations.
- **FR-011**: A failure to create an individual import MUST NOT prevent processing other discovered histories.
- **FR-012**: The component MUST show a summary of the latest completed run that distinguishes full success from partial or complete failure and identifies skipped disabled stations. Failure details MUST be recorded in the station log and identify affected stations and histories where applicable. A disabled station being skipped MUST NOT by itself make the run a failure.
- **FR-013**: Repeated or overlapping runs MUST NOT create duplicate imports for the same station and remote history. Requests received during an active run MUST queue one follow-up run after it finishes; additional requests received before it finishes MUST be combined into that follow-up.
- **FR-014**: If existing imports cannot be checked reliably for a history, the system MUST report the failure and MUST NOT create an import for that history during that run.
- **FR-015**: The feature MUST NOT introduce a separate authentication or authorization mechanism; Niagara's existing security remains in effect. Run outcomes MUST NOT expose credentials or sensitive connection details.

### Key Entities *(include if feature involves data)*

- **Configured station**: A station represented in the supervisor's Niagara network, identified separately from other stations.
- **Remote history**: A station's history, identified within its originating station.
- **History import**: An existing or newly created configuration linking one remote history to the supervisor and an import schedule.
- **Import schedule**: An available schedule selected by the operator to govern data imports for newly created history imports.
- **Discovery interval**: An operator-configured positive duration governing how often automatic discovery runs.
- **Discovery run outcome**: The result of processing stations and histories, including successes and identifiable failures.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: In an acceptance run with multiple accessible, enabled stations and a valid schedule, 100% of discovered histories without existing imports receive exactly one import.
- **SC-002**: In repeated and overlapping acceptance runs, zero additional imports are created for histories already imported.
- **SC-003**: In acceptance runs, 100% of newly created imports use the selected schedule for subsequent executions, receive one immediate execution invocation, and 100% of pre-existing imports retain their prior settings.
- **SC-004**: In acceptance runs with an unavailable station or a failed import, 100% of those failures are identifiable in a non-successful run outcome while accessible work continues.
- **SC-005**: An operator can select a valid schedule and request discovery without manually configuring individual history imports.
- **SC-006**: In an acceptance test, discovery runs automatically after each of two consecutive configured intervals, without an operator request, regardless of the selected import schedule.

## Assumptions

- The feature relies on Niagara's existing security and does not add a separate identity or permission-enforcement step.
- The supervisor's configured Niagara network and existing history-import scheduling choices are available to the feature.
- The selected import schedule governs subsequent data imports for newly created imports; each new import is explicitly executed once immediately. A separately configured interval governs automatic discovery.
- Existing imports are not rescheduled, deleted, or reconciled if remote histories disappear. Resolving pre-existing duplicates is outside scope.
- The existing unfinished component declares station and history exclusion properties, but their intended semantics are not established by the request; exclusion behavior is outside this specification.
- A valid discovery interval must be configured before recurring automatic discovery can begin; operator-requested discovery remains available independently.
