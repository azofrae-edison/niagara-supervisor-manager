# Supervisor Manager

## Remote history synchronization

Add a `RemoteHistorySync` component beneath `SupervisorManager` in the Supervisor station.
The component processes enabled Niagara stations in the configured `NiagaraNetwork` and
creates imports only for histories that do not already have an import in that station's
history extension.

Configure these properties before enabling automatic discovery:

- **Import Execution Time**: Select the desired `BTimeTrigger`. Manual mode is valid and
  is honored for subsequent executions. Each newly created import is executed once
  immediately, regardless of the selected trigger; the trigger governs later executions.
  This setting does not affect discovery timing.
- **Capacity** and **Full Policy**: Configure the local history storage limit and its
  behavior when full. Defaults are unlimited capacity and the Niagara default policy.
  These settings apply to new imports only; existing imports are not changed.
- **Discovery Interval**: Set a positive duration to enable recurring discovery. This is
  independent of the import trigger. The interval is persisted and its timer is installed
  on component start, replaced when the interval changes, and cancelled on stop.

Invoke **Execute** to request a manual discovery. Manual and automatic requests share a
supervisor-wide single-flight queue; requests arriving during a run are coalesced into one
follow-up run.

New imports are added beneath each station's Niagara history extension with a station-relative
history ID (`^<historyName>`) and the name `Remota_<historyName>`; an occupied name receives
a numeric suffix. Each import gets an independent copy of the configured trigger and has its
execute action invoked once immediately. Existing imports and their settings are left unchanged.
Stations that are disabled by their enabled property or status are skipped.

The component's **Latest Run Summary** property shows the last completed outcome and counts,
including skipped stations. Station and history failures are written to the station log;
log entries identify the affected station/history where available and omit exception
messages to avoid exposing connection details.

### Limitations

- The existing `excludedStations` and `excludedHistories` properties are retained for
  serialization compatibility; their filtering semantics are not implemented.
- History discovery is compared against a raw BQL identity query. If the results disagree
  or either lookup is incomplete, no imports are created for that station during that run.
- If distinct histories on one station collapse to the same station-relative history ID,
  that station is rejected for the run rather than creating an ambiguous import.
- Niagara 4.15.1.16 compile and automated tests are available locally. Niagara 4.15.3.28,
  isolated remote-station discovery, and actual scheduled data transfer still require
  validation before claiming compatibility or operational readiness.

See [the feature validation guide](../specs/001-sync-remote-histories/quickstart.md) for
build commands and the remaining acceptance checks.
