package com.edisonnextspain.supervisormanager.history;

import com.edisonnextspain.pointprovisioner.lic.LicenseGuard;
import com.tridium.json.JSONArray;
import com.tridium.json.JSONObject;
import com.tridium.nd.BNiagaraNetwork;
import com.tridium.nd.BNiagaraStation;
import com.tridium.nd.discover.NiagaraLearnUtil;
import com.tridium.nd.history.BNiagaraHistoryDeviceExt;
import com.tridium.nd.history.BNiagaraHistoryImport;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ForkJoinPool;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.baja.collection.BITable;
import javax.baja.collection.Column;
import javax.baja.collection.ColumnList;
import javax.baja.collection.TableCursor;
import javax.baja.control.trigger.BManualTriggerMode;
import javax.baja.control.trigger.BTimeTrigger;
import javax.baja.driver.BDevice;
import javax.baja.driver.history.BHistoryImport;
import javax.baja.driver.util.BAbstractDescriptor;
import javax.baja.driver.util.BDescriptor;
import javax.baja.history.BCapacity;
import javax.baja.history.BFullPolicy;
import javax.baja.history.BHistoryId;
import javax.baja.job.BIJobService;
import javax.baja.job.BJobService;
import javax.baja.naming.BOrd;
import javax.baja.nre.annotations.NiagaraAction;
import javax.baja.nre.annotations.NiagaraProperty;
import javax.baja.nre.annotations.NiagaraType;
import javax.baja.sys.BRelTime;
import javax.baja.sys.BObject;
import javax.baja.sys.BValue;
import javax.baja.sys.BComponent;
import javax.baja.sys.Action;
import javax.baja.sys.BString;
import javax.baja.sys.Clock;
import javax.baja.sys.Context;
import javax.baja.sys.ActionInvokeException;
import javax.baja.sys.IPropertyValidator;
import javax.baja.sys.Property;
import javax.baja.sys.Sys;
import javax.baja.sys.Type;
import javax.baja.sys.Validatable;

@NiagaraType

@NiagaraProperty(name = "excludedStations", type = "BString", defaultValue = "BString.DEFAULT")
@NiagaraProperty(name = "excludedHistories", type = "BString", defaultValue = "BString.DEFAULT")
@NiagaraProperty(name = "discoveryInterval", type = "BRelTime", defaultValue = "BRelTime.DEFAULT")
@NiagaraProperty(
        name = "importExecutionTime",
        type = "BTimeTrigger",
        defaultValue = "new BTimeTrigger(BManualTriggerMode.DEFAULT)")
@NiagaraProperty(name = "capacity", type = "BCapacity", defaultValue = "BCapacity.DEFAULT")
@NiagaraProperty(name = "fullPolicy", type = "BFullPolicy", defaultValue = "BFullPolicy.DEFAULT")
@NiagaraProperty(name = "latestRunSummary", type = "BString", defaultValue = "BString.DEFAULT")
@NiagaraAction(name = "execute")

public class BRemoteHistorySync extends BComponent{
//region /*+ ------------ BEGIN BAJA AUTO GENERATED CODE ------------ +*/
//@formatter:off
/*@ $com.edisonnextspain.supervisormanager.history.BRemoteHistorySync(1438655692)1.0$ @*/
/* Generated Tue Dec 01 16:04:14 CET 2026 by Slot-o-Matic (c) Tridium, Inc. 2012-2026 */

  //region Property "excludedStations"

  /**
   * Slot for the {@code excludedStations} property.
   * @see #getExcludedStations
   * @see #setExcludedStations
   */
  public static final Property excludedStations = newProperty(0, BString.DEFAULT, null);

  /**
   * Get the {@code excludedStations} property.
   * @see #excludedStations
   */
  public String getExcludedStations() { return getString(excludedStations); }

  /**
   * Set the {@code excludedStations} property.
   * @see #excludedStations
   */
  public void setExcludedStations(String v) { setString(excludedStations, v, null); }

  //endregion Property "excludedStations"

  //region Property "excludedHistories"

  /**
   * Slot for the {@code excludedHistories} property.
   * @see #getExcludedHistories
   * @see #setExcludedHistories
   */
  public static final Property excludedHistories = newProperty(0, BString.DEFAULT, null);

  /**
   * Get the {@code excludedHistories} property.
   * @see #excludedHistories
   */
  public String getExcludedHistories() { return getString(excludedHistories); }

  /**
   * Set the {@code excludedHistories} property.
   * @see #excludedHistories
   */
  public void setExcludedHistories(String v) { setString(excludedHistories, v, null); }

  //endregion Property "excludedHistories"

  //region Property "discoveryInterval"

  /**
   * Slot for the {@code discoveryInterval} property.
   * @see #getDiscoveryInterval
   * @see #setDiscoveryInterval
   */
  public static final Property discoveryInterval = newProperty(0, BRelTime.DEFAULT, null);

  /**
   * Get the {@code discoveryInterval} property.
   * @see #discoveryInterval
   */
  public BRelTime getDiscoveryInterval() { return (BRelTime)get(discoveryInterval); }

  /**
   * Set the {@code discoveryInterval} property.
   * @see #discoveryInterval
   */
  public void setDiscoveryInterval(BRelTime v) { set(discoveryInterval, v, null); }

  //endregion Property "discoveryInterval"

  //region Property "importExecutionTime"

  /**
   * Slot for the {@code importExecutionTime} property.
   * @see #getImportExecutionTime
   * @see #setImportExecutionTime
   */
  public static final Property importExecutionTime = newProperty(0, new BTimeTrigger(BManualTriggerMode.DEFAULT), null);

  /**
   * Get the {@code importExecutionTime} property.
   * @see #importExecutionTime
   */
  public BTimeTrigger getImportExecutionTime() { return (BTimeTrigger)get(importExecutionTime); }

  /**
   * Set the {@code importExecutionTime} property.
   * @see #importExecutionTime
   */
  public void setImportExecutionTime(BTimeTrigger v) { set(importExecutionTime, v, null); }

  //endregion Property "importExecutionTime"

  //region Property "capacity"

  /**
   * Slot for the {@code capacity} property.
   * @see #getCapacity
   * @see #setCapacity
   */
  public static final Property capacity = newProperty(0, BCapacity.DEFAULT, null);

  /**
   * Get the {@code capacity} property.
   * @see #capacity
   */
  public BCapacity getCapacity() { return (BCapacity)get(capacity); }

  /**
   * Set the {@code capacity} property.
   * @see #capacity
   */
  public void setCapacity(BCapacity v) { set(capacity, v, null); }

  //endregion Property "capacity"

  //region Property "fullPolicy"

  /**
   * Slot for the {@code fullPolicy} property.
   * @see #getFullPolicy
   * @see #setFullPolicy
   */
  public static final Property fullPolicy = newProperty(0, BFullPolicy.DEFAULT, null);

  /**
   * Get the {@code fullPolicy} property.
   * @see #fullPolicy
   */
  public BFullPolicy getFullPolicy() { return (BFullPolicy)get(fullPolicy); }

  /**
   * Set the {@code fullPolicy} property.
   * @see #fullPolicy
   */
  public void setFullPolicy(BFullPolicy v) { set(fullPolicy, v, null); }

  //endregion Property "fullPolicy"

  //region Property "latestRunSummary"

  /**
   * Slot for the {@code latestRunSummary} property.
   * @see #getLatestRunSummary
   * @see #setLatestRunSummary
   */
  public static final Property latestRunSummary = newProperty(0, BString.DEFAULT, null);

  /**
   * Get the {@code latestRunSummary} property.
   * @see #latestRunSummary
   */
  public String getLatestRunSummary() { return getString(latestRunSummary); }

  /**
   * Set the {@code latestRunSummary} property.
   * @see #latestRunSummary
   */
  public void setLatestRunSummary(String v) { setString(latestRunSummary, v, null); }

  //endregion Property "latestRunSummary"

  //region Action "execute"

  /**
   * Slot for the {@code execute} action.
   * @see #execute()
   */
  public static final Action execute = newAction(0, null);

  /**
   * Invoke the {@code execute} action.
   * @see #execute
   */
  public void execute() { invoke(execute, null, null); }

  //endregion Action "execute"

  //region Type

  @Override
  public Type getType() { return TYPE; }
  public static final Type TYPE = Sys.loadType(BRemoteHistorySync.class);

  //endregion Type

//@formatter:on
//endregion /*+ ------------ END BAJA AUTO GENERATED CODE -------------- +*/

    private static final Logger LOG = Logger.getLogger(BRemoteHistorySync.class.getName());
    private static final Object RUN_LOCK = new Object();
    private static final List<BRemoteHistorySync> QUEUED_RUNS = new ArrayList<>();
    private static boolean runActive;
    private static final String HISTORY_QUERY =
            "history:|bql:select id.encodeToString, systemTags.encodeToString "
                    + "from sys.histories order by id.encodeToString asc";

    private Clock.Ticket discoveryTicket;

    @Override
    public IPropertyValidator getPropertyValidator(Property property, Context cx) {
        return discoveryInterval.equals(property)
                ? BRemoteHistorySync::validateDiscoveryInterval
                : super.getPropertyValidator(property, cx);
    }

    @Override
    public IPropertyValidator getPropertyValidator(Property[] properties, Context cx) {
        for (Property property : properties) {
            if (discoveryInterval.equals(property)) {
                return BRemoteHistorySync::validateDiscoveryInterval;
            }
        }
        return super.getPropertyValidator(properties, cx);
    }

    private static void validateDiscoveryInterval(Validatable set, Context cx) {
        BValue proposed = set.getProposedValue(discoveryInterval);
        if (!(proposed instanceof BRelTime) || ((BRelTime) proposed).getMillis() <= 0) {
            throw new IllegalArgumentException("Discovery interval must be greater than zero");
        }
    }

    @Override
    public void started() throws Exception {
        super.started();
        rescheduleDiscovery();
    }

    @Override
    public void stopped() throws Exception {
        cancelDiscovery();
        synchronized (RUN_LOCK) {
            for (int i = QUEUED_RUNS.size() - 1; i >= 0; i--) {
                if (QUEUED_RUNS.get(i) == this) {
                    QUEUED_RUNS.remove(i);
                }
            }
        }
        super.stopped();
    }

    @Override
    public void changed(Property property, Context cx) {
        super.changed(property, cx);
        if (discoveryInterval.equals(property)) {
            rescheduleDiscovery();
        }
    }

    private synchronized void rescheduleDiscovery() {
        cancelDiscovery();
        BRelTime interval = getDiscoveryInterval();
        if (!isRunning() || interval == null || interval.getMillis() <= 0) {
            return;
        }
        try {
            discoveryTicket = Clock.schedulePeriodically(this, interval, execute, null);
        } catch (RuntimeException e) {
            setLatestRunSummary("Automatic discovery scheduling failed (" + failureType(e) + ")");
            LOG.log(Level.WARNING, "Unable to schedule remote history discovery (" + failureType(e) + ")");
        }
    }

    private synchronized void cancelDiscovery() {
        if (discoveryTicket != null) {
            discoveryTicket.cancel();
            discoveryTicket = null;
        }
    }

    public void doExecute() {
        if (!isRunning()) {
            throw new IllegalStateException("Remote history discovery is available only in a running station");
        }
        LicenseGuard.getInstance().requireValidLicense();
        requestRun(this);
    }

    private static void requestRun(BRemoteHistorySync component) {
        List<BRemoteHistorySync> batch = null;
        synchronized (RUN_LOCK) {
            boolean alreadyQueued = false;
            for (BRemoteHistorySync queued : QUEUED_RUNS) {
                alreadyQueued |= queued == component;
            }
            if (!alreadyQueued) {
                QUEUED_RUNS.add(component);
            }
            if (!runActive) {
                runActive = true;
                batch = takeQueuedRuns();
            }
        }
        if (batch != null) {
            component.dispatch(batch);
        }
    }

    private static List<BRemoteHistorySync> takeQueuedRuns() {
        synchronized (RUN_LOCK) {
            if (QUEUED_RUNS.isEmpty()) {
                runActive = false;
                return null;
            }
            List<BRemoteHistorySync> batch = new ArrayList<>(QUEUED_RUNS);
            QUEUED_RUNS.clear();
            return batch;
        }
    }

    protected BIJobService getJobService() {
        return BJobService.getService();
    }

    private void dispatch(List<BRemoteHistorySync> batch) {
        while (batch != null) {
            try {
                BIJobService service = getJobService();
                if (!(service instanceof BJobService)) {
                    throw new IllegalStateException("Niagara job service has no bounded executor");
                }
                ForkJoinPool executor = ((BJobService) service).getExecutor();
                if (executor == null || executor.isShutdown()) {
                    throw new IllegalStateException("Niagara job executor is unavailable");
                }
                final List<BRemoteHistorySync> submittedBatch = batch;
                executor.execute(() -> {
                    try {
                        for (BRemoteHistorySync component : submittedBatch) {
                            if (component.isRunning()) {
                                component.runOnce();
                            }
                        }
                    } finally {
                        dispatch(takeQueuedRuns());
                    }
                });
                return;
            } catch (RuntimeException e) {
                for (BRemoteHistorySync component : batch) {
                    component.recordSubmissionFailure(e);
                }
                batch = takeQueuedRuns();
            }
        }
    }

    private void runOnce() {
        RunSummary summary = new RunSummary();
        try {
            LicenseGuard.getInstance().requireValidLicense();
        } catch (LicenseGuard.LicenseRequiredException e) {
            summary.failures++;
            logFailure("Remote history sync requires a valid license", e);
            publishSummary("Failed", summary);
            return;
        }

        BTimeTrigger trigger;
        try {
            trigger = snapshotImportExecutionTime();
        } catch (RuntimeException e) {
            summary.failures++;
            logFailure("Import schedule is missing or invalid", e);
            publishSummary("Failed", summary);
            return;
        }

        BComponent[] networks;
        try {
            networks = getNiagaraNetworks();
            if (networks.length == 0) {
                throw new IllegalStateException("No NiagaraNetwork service is configured");
            }
        } catch (Exception e) {
            summary.failures++;
            logFailure("Unable to locate NiagaraNetwork", e);
            publishSummary("Failed", summary);
            return;
        }

        for (BComponent component : networks) {
            BNiagaraNetwork network = (BNiagaraNetwork) component;
            try {
                for (BDevice device : network.getBDeviceList()) {
                    if (device instanceof BNiagaraStation) {
                        BNiagaraStation station = (BNiagaraStation) device;
                        try {
                            processStation(station, trigger, summary);
                        } catch (RuntimeException e) {
                            summary.failures++;
                            logFailure("Unable to process station " + stationName(station), e);
                        }
                    }
                }
            } catch (Exception e) {
                summary.failures++;
                logFailure("Unable to enumerate NiagaraNetwork devices", e);
            }
        }

        String outcome = summary.failures == 0
                ? "Succeeded"
                : summary.completedStations == 0 ? "Failed" : "Partial failure";
        publishSummary(outcome, summary);
    }

    protected BComponent[] getNiagaraNetworks() throws Exception {
        return Sys.getServices(BNiagaraNetwork.TYPE);
    }

    private void processStation(
            BNiagaraStation station,
            BTimeTrigger trigger,
            RunSummary summary) {
        String stationName = stationName(station);
        summary.stations++;
        if (!station.getEnabled() || station.isDisabled()) {
            summary.skippedStations.add(stationName);
            return;
        }

        BNiagaraHistoryDeviceExt extension = station.getHistories();
        if (extension == null) {
            summary.failures++;
            logFailure("History extension is unavailable for station " + stationName, null);
            return;
        }

        Set<BHistoryId> histories;
        try {
            histories = discoverCompleteHistoryIds(extension);
        } catch (Exception e) {
            summary.failures++;
            logFailure("History discovery is incomplete for station " + stationName, e);
            return;
        }
        summary.completedStations++;
        summary.histories += histories.size();

        for (BHistoryId historyId : histories) {
            try {
                List<BNiagaraHistoryImport> existing = findImports(extension, historyId);
                if (!existing.isEmpty()) {
                    summary.existingImports++;
                    if (existing.size() > 1) {
                        summary.duplicates++;
                        logFailure(
                                "Duplicate imports for station " + stationName
                                        + ", history " + historyName(historyId),
                                null);
                    }
                    continue;
                }

                BNiagaraHistoryImport created = createImportIfMissing(extension, historyId, trigger);
                if (created == null) {
                    summary.existingImports++;
                } else {
                    summary.createdImports++;
                }
            } catch (Exception e) {
                summary.failures++;
                logFailure(
                        "Unable to import station " + stationName
                                + ", history " + historyName(historyId),
                        e);
            }
        }
    }

    protected Set<BHistoryId> discoverCompleteHistoryIds(BNiagaraHistoryDeviceExt extension)
            throws Exception {
        String localStationName = getLocalStationName();
        JSONObject discovery = discoverHistories(extension);
        Set<BHistoryId> discovered = parseDiscovery(discovery, localStationName);
        Set<BHistoryId> verified = queryHistoryIds(extension, localStationName);
        if (!discovered.equals(verified)) {
            throw new IncompleteDiscoveryException();
        }
        return toStationRelativeHistoryIds(discovered);
    }

    protected String getLocalStationName() {
        return Sys.getStation().getStationName();
    }

    protected JSONObject discoverHistories(BNiagaraHistoryDeviceExt extension)
            throws Exception {
        return extension.discoverHistories(Context.NULL);
    }

    private static Set<BHistoryId> parseDiscovery(
            JSONObject result,
            String localStationName) throws Exception {
        Set<BHistoryId> ids = new LinkedHashSet<>();
        if (!result.has("h")) {
            return ids;
        }
        JSONArray groups = result.getJSONArray("h");
        for (int groupIndex = 0; groupIndex < groups.length(); groupIndex++) {
            JSONObject group = groups.getJSONObject(groupIndex);
            String deviceName = group.getString("n");
            JSONArray histories = group.getJSONArray("h");
            for (int historyIndex = 0; historyIndex < histories.length(); historyIndex++) {
                JSONObject history = histories.getJSONObject(historyIndex);
                BHistoryId id = decodeHistoryId(history.getString("i"));
                if (!deviceName.equals(id.getDeviceName())) {
                    throw new IllegalStateException("History discovery group identity mismatch");
                }
                addHistoryId(ids, id, localStationName);
            }
        }
        return ids;
    }

    protected Set<BHistoryId> queryHistoryIds(
            BNiagaraHistoryDeviceExt extension,
            String localStationName) throws Exception {
        BObject result = queryHistoryTable(extension);
        if (!(result instanceof BITable)) {
            throw new IllegalStateException("History identity query did not return a table");
        }
        BITable<?> table = (BITable<?>) result;
        ColumnList columns = table.getColumns();
        if (columns.size() < 2) {
            throw new IllegalStateException("History identity query returned an invalid schema");
        }
        Column idColumn = columns.get(0);
        Set<BHistoryId> ids = new LinkedHashSet<>();
        TableCursor<?> cursor = table.cursor();
        try {
            while (cursor.next()) {
                Object value = cursor.cell(idColumn);
                if (value == null) {
                    throw new IllegalStateException("History identity query contained an empty ID");
                }
                addHistoryId(ids, decodeHistoryId(value.toString()), localStationName);
            }
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return ids;
    }

    protected BObject queryHistoryTable(BNiagaraHistoryDeviceExt extension) throws Exception {
        return NiagaraLearnUtil.bqlDiscoverViaLocalExt(
                extension,
                BOrd.make(HISTORY_QUERY));
    }

    private static void addHistoryId(Set<BHistoryId> ids, BHistoryId id, String localStationName) {
        if (id.getDeviceName().equals(localStationName)) {
            return;
        }
        if (!ids.add(id)) {
            throw new IllegalStateException("History discovery returned a duplicate ID");
        }
    }

    private static BHistoryId decodeHistoryId(String encoded) {
        Object value = BHistoryId.DEFAULT.decodeFromString(encoded);
        if (!(value instanceof BHistoryId)) {
            throw new IllegalStateException("History discovery returned an invalid ID");
        }
        BHistoryId id = (BHistoryId) value;
        if (id.isNull() || !id.isValid() || id.getDeviceName() == null) {
            throw new IllegalStateException("History discovery returned an invalid ID");
        }
        return id;
    }

    private List<BNiagaraHistoryImport> findImports(
            BNiagaraHistoryDeviceExt extension,
            BHistoryId historyId) {
        List<BNiagaraHistoryImport> matches = new ArrayList<>();
        BHistoryId stationRelativeId = toStationRelativeHistoryId(historyId);
        for (BDescriptor descriptor : extension.getDescriptors()) {
            if (descriptor instanceof BNiagaraHistoryImport) {
                BHistoryId existingId = ((BHistoryImport) descriptor).getHistoryId();
                if (existingId != null
                        && existingId.isValid()
                        && stationRelativeId.equals(toStationRelativeHistoryId(existingId))) {
                    matches.add((BNiagaraHistoryImport) descriptor);
                }
            }
        }
        return matches;
    }

    private static BHistoryId toStationRelativeHistoryId(BHistoryId historyId) {
        return historyId.toShorthand(historyId.getDeviceName());
    }

    private static Set<BHistoryId> toStationRelativeHistoryIds(Set<BHistoryId> historyIds) {
        Set<BHistoryId> stationRelativeIds = new LinkedHashSet<>();
        for (BHistoryId id : historyIds) {
            if (!stationRelativeIds.add(toStationRelativeHistoryId(id))) {
                throw new IllegalStateException(
                        "History discovery contains duplicate station-relative IDs");
            }
        }
        return stationRelativeIds;
    }

    private BNiagaraHistoryImport createImportIfMissing(
            BNiagaraHistoryDeviceExt extension,
            BHistoryId historyId,
            BTimeTrigger trigger) throws Exception {
        BHistoryId stationRelativeId = toStationRelativeHistoryId(historyId);
        if (!findImports(extension, stationRelativeId).isEmpty()) {
            return null;
        }

        BNiagaraHistoryImport imported = new BNiagaraHistoryImport();
        imported.setHistoryId(stationRelativeId);
        imported.setExecutionTime(copyExecutionTime(trigger));
        BComponent configOverrides = new BComponent();
        configOverrides.add("capacity", getCapacity());
        configOverrides.add("fullPolicy", getFullPolicy());
        imported.setConfigOverrides(configOverrides);
        if (!imported.isParentLegal(extension)) {
            throw new IllegalStateException("History import cannot be parented to its device extension");
        }

        String name = nextImportName(extension, stationRelativeId);
        try {
            extension.add(name, imported);
        } catch (RuntimeException e) {
            if (!findImports(extension, stationRelativeId).isEmpty()) {
                return null;
            }
            throw e;
        }
        if (imported.getParent() != extension
                || !stationRelativeId.equals(imported.getHistoryId())
                || !imported.getExecutionTime().equivalent(trigger)
                || !getCapacity().equals(imported.getConfigOverrides().get("capacity"))
                || !getFullPolicy().equals(imported.getConfigOverrides().get("fullPolicy"))) {
            throw new IllegalStateException("History import was not configured as requested");
        }
        executeInitialImport(imported);
        return imported;
    }

    private static void executeInitialImport(BNiagaraHistoryImport imported)
            throws ActionInvokeException {
        imported.invoke(BAbstractDescriptor.execute, null, Context.NULL);
    }

    private static String nextImportName(
            BNiagaraHistoryDeviceExt extension,
            BHistoryId historyId) {
        String baseName = "Remota_" + historyId.getHistoryName();
        String name = baseName;
        int index = 2;
        while (extension.getSlot(name) != null) {
            name = baseName + "_" + index++;
        }
        return name;
    }

    private BTimeTrigger snapshotImportExecutionTime() {
        BTimeTrigger selected = getImportExecutionTime();
        if (selected == null || selected.getTriggerMode() == null) {
            throw new IllegalStateException("A valid import execution schedule is required");
        }
        return copyExecutionTime(selected);
    }

    private static BTimeTrigger copyExecutionTime(BTimeTrigger selected) {
        if (selected == null || selected.getTriggerMode() == null) {
            throw new IllegalStateException("A valid import execution schedule is required");
        }
        BTimeTrigger copy = (BTimeTrigger) selected.newCopy();
        if (copy == selected || !copy.equivalent(selected)) {
            throw new IllegalStateException("Unable to copy the import execution schedule");
        }
        return copy;
    }

    private void recordSubmissionFailure(RuntimeException failure) {
        setLatestRunSummary("Failed: unable to submit discovery (" + failureType(failure) + ")");
        LOG.log(
                Level.WARNING,
                "Unable to submit remote history discovery (" + failureType(failure) + ")");
    }

    private void publishSummary(String outcome, RunSummary summary) {
        if (!isRunning()) {
            return;
        }
        String message = outcome
                + ": stations=" + summary.stations
                + ", skipped=" + summary.skippedStations
                + ", discovered=" + summary.histories
                + ", created=" + summary.createdImports
                + ", existing=" + summary.existingImports
                + ", duplicates=" + summary.duplicates
                + ", failures=" + summary.failures;
        setLatestRunSummary(message);
    }

    private void logFailure(String message, Exception failure) {
        String detail = failure == null ? "" : " (" + failureType(failure) + ")";
        LOG.log(Level.WARNING, message + detail);
    }

    private static String stationName(BNiagaraStation station) {
        String name = station.getStationName();
        return name == null || name.isEmpty() ? station.getName() : name;
    }

    private static String historyName(BHistoryId historyId) {
        return historyId.getDeviceName() + "/" + historyId.getHistoryName();
    }

    private static String failureType(Throwable failure) {
        return failure == null ? "unknown error" : failure.getClass().getSimpleName();
    }

    private static final class RunSummary {
        private int stations;
        private int completedStations;
        private int histories;
        private int createdImports;
        private int existingImports;
        private int duplicates;
        private int failures;
        private final List<String> skippedStations = new ArrayList<>();
    }

    private static final class IncompleteDiscoveryException extends Exception {
        private static final long serialVersionUID = 1L;
    }

}
