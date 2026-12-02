# Data Model: Synchronize Remote Histories

## Configuration

| Concept | Data | Validation and lifecycle |
|---------|------|--------------------------|
| Discovery interval | Positive duration, persisted | Invalid values do not replace the previous valid value; without a valid interval no recurring discovery starts. Reinstall timer on valid change and startup; cancel on stop. |
| Import execution trigger | Operator-selected schedule compatible with an import | Must be valid before any import is created. Snapshot for a run; independently copy for each new import only after verifying Niagara ownership and copy semantics. |
| Execute action | Operator request to run discovery | Shares the single-flight coordinator with automatic runs; no separate identity or permission-enforcement step is added. |

Slot names, exact types, defaults, and persisted compatibility must be verified before implementation. The existing draft's `excludedStations` and generated `stations` slots disagree; exclusion semantics are out of scope and existing serialized data must not be casually renamed or removed.

## Station and history identity

- A configured station is a distinct device within the supervisor's Niagara network, including nested folders.
- A disabled station is not queried; its identity appears as skipped in the latest run summary. A skip alone is not a failure.
- A remote history belongs to that station and has a remote history identity. The comparison key combines both identities; identical history names on different stations are distinct.
- An existing history import associates a station and its history identity with an execution trigger. Its settings are preserved, including when duplicated.
- A new import is added only when reliable enumeration shows no match. Duplicate matches are reported; missing or uncertain identity/lookup is a failure, never permission to add.
- The inspected 4.15.1.16 extension returns JSON containing grouped histories with encoded history IDs; verify decoding, empty results and identity mapping in the target runtime. Its helper can log and skip failed rows, so an incomplete result must not be assumed complete.

## Discovery run

Conceptual states: `requested` -> `running` -> `succeeded`, `partial-failure`, or `failed`. Requests received while a run is active create one pending follow-up; further requests during that run join the same follow-up. The follow-up begins after the active run finishes, and is not reported as successfully completed before it actually finishes. Requests arriving during the follow-up are handled the same way. On stop or submission failure, pending or incomplete work must not be reported as successful.

The component displays the latest completed-run summary, including skipped disabled stations and the full/partial/failed outcome. Station/history-specific failures and pre-existing duplicates are identified in the station log without credentials. A failure at one station or history does not stop independent work.

An eligible run snapshots its configuration, checks schedule validity before creating imports, processes accessible stations, and re-checks existence immediately before adding. Coordination across all instances must prevent two feature runs creating the same import. How external concurrent station edits are made safe must be verified with Niagara; when certainty is unavailable, fail closed.
