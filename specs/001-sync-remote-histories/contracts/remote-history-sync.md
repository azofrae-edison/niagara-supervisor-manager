# Remote History Sync Operator Contract

This describes observable behavior, not final Niagara slot names or unsupported APIs. See [data model](../data-model.md) and [research](../research.md).

## Configuration

- Select a history import execution trigger from the choices supported by the installed Niagara version. Every new import receives an independent equivalent trigger and has its execute action invoked once immediately, regardless of that trigger. The selected trigger governs subsequent executions; existing imports remain unchanged.
- Configure capacity and full policy on the component. Each newly created import receives these values as history configuration overrides; existing imports remain unchanged.
- New imports use the remote history's station-relative ID (`^<historyName>`) and Niagara component name `Remota_<historyName>`. If that component name is already occupied, a numeric suffix is added.
- Configure a positive recurring discovery interval, persisted independently of the import trigger. Zero and negative changes are rejected without replacing the prior valid interval. With no valid interval, automatic discovery does not start; manual discovery remains available.
- A missing or invalid import trigger prevents import creation and produces an explicit failed outcome.

## Requests and outcomes

- An operator can request discovery. A configured interval also requests recurring discovery while the component is running. Niagara's existing security applies; the feature adds no separate identity or permission-enforcement step.
- Each run considers configured stations, skips disabled stations without querying them, and creates missing imports only for discovered histories of enabled stations. Skipped stations appear in the component summary and do not by themselves make the run fail.
- The execute action is invoked once on each newly created import. Niagara handles that invocation asynchronously; the import's own execution state reports its result. Its configured trigger governs subsequent executions.
- The component shows the latest completed-run summary, distinguishing full success, partial failure, and failure. The station log identifies station/history failures as applicable, without credentials or sensitive connection details.
- Requests during an active run queue exactly one follow-up, combining further requests received during that run; the follow-up starts after the active run finishes. No follow-up is represented as successfully completed before it finishes. Feature runs across component instances do not create duplicates.
- A station or history failure does not stop independent processing. Failed or uncertain existence checks do not create imports. Retrying after a partial failure does not duplicate earlier successes.

## Compatibility and operational boundaries

- Preserve existing Niagara type, persisted slots, existing import settings, and schedule settings unless a separately approved migration is necessary.
- No HTTP API is introduced. Exclusions, deleting obsolete histories, changing old schedules, and duplicate repair are out of scope.
- Timer cancellation, active-work cleanup, and truthful incomplete status on component stop must be validated in a real supported Niagara runtime.
