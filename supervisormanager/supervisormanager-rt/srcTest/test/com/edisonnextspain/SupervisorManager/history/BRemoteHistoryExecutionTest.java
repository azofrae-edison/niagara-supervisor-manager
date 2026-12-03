package test.com.edisonnextspain.supervisormanager.history;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertTrue;

import com.edisonnextspain.pointprovisioner.lic.LicenseGuard;
import com.edisonnextspain.supervisormanager.history.BRemoteHistorySync;
import com.tridium.json.JSONArray;
import com.tridium.json.JSONObject;
import com.tridium.nd.BNiagaraNetwork;
import com.tridium.nd.BNiagaraStation;
import com.tridium.nd.history.BNiagaraHistoryDeviceExt;
import com.tridium.nd.history.BNiagaraHistoryImport;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ForkJoinPool;
import javax.baja.control.trigger.BTimeTrigger;
import javax.baja.job.BIJobService;
import javax.baja.job.BJobService;
import javax.baja.history.BHistoryId;
import javax.baja.nre.annotations.NiagaraType;
import javax.baja.status.BStatus;
import javax.baja.sys.BComponent;
import javax.baja.sys.Sys;
import javax.baja.sys.Type;
import javax.baja.test.BTestNg;
import org.testng.Assert;
import org.testng.annotations.Test;

@NiagaraType
@Test(groups = { "ci" })
public class BRemoteHistoryExecutionTest extends BTestNg {
    public void successfulRunCreatesRemoteImportAndPublishesCounts() throws Exception {
        BHistoryId historyId = BHistoryId.make("remoteDevice", "history");
        BNiagaraHistoryDeviceExt extension = new BNiagaraHistoryDeviceExt();
        TestRemoteHistorySync sync = configuredSync(extension, historyId, Collections.singleton(historyId));

        try {
            run(sync);

            assertTrue(sync.getLatestRunSummary().startsWith("Succeeded:"));
            assertTrue(sync.getLatestRunSummary().contains("stations=1"));
            assertTrue(sync.getLatestRunSummary().contains("discovered=1"));
            assertTrue(sync.getLatestRunSummary().contains("created=1"));
            assertTrue(sync.getLatestRunSummary().contains("failures=0"));
            assertEquals(extension.getDescriptors().length, 1);
            BNiagaraHistoryImport imported =
                    (BNiagaraHistoryImport) extension.get("Remota_history");
            assertNotNull(imported);
            assertEquals(imported.getHistoryId(), BHistoryId.make("^", "history"));
        } finally {
            sync.stop();
        }
    }

    public void verificationMismatchFailsClosedWithoutCreatingImports() throws Exception {
        BHistoryId discovered = BHistoryId.make("remoteDevice", "history");
        BHistoryId verified = BHistoryId.make("remoteDevice", "otherHistory");
        BNiagaraHistoryDeviceExt extension = new BNiagaraHistoryDeviceExt();
        TestRemoteHistorySync sync =
                configuredSync(extension, discovered, Collections.singleton(verified));

        try {
            run(sync);

            assertTrue(sync.getLatestRunSummary().startsWith("Failed:"));
            assertTrue(sync.getLatestRunSummary().contains("failures=1"));
            assertEquals(extension.getDescriptors().length, 0);
        } finally {
            sync.stop();
        }
    }

    public void duplicateImportsAreCountedAndLeftUnchanged() throws Exception {
        BHistoryId historyId = BHistoryId.make("remoteDevice", "history");
        BNiagaraHistoryDeviceExt extension = new BNiagaraHistoryDeviceExt();
        BNiagaraHistoryImport first = new BNiagaraHistoryImport();
        first.setHistoryId(BHistoryId.make("^", "history"));
        BNiagaraHistoryImport second = new BNiagaraHistoryImport();
        second.setHistoryId(BHistoryId.make("^", "history"));
        extension.add("Existing", first);
        extension.add("Existing_2", second);
        TestRemoteHistorySync sync =
                configuredSync(extension, historyId, Collections.singleton(historyId));

        try {
            run(sync);

            assertTrue(sync.getLatestRunSummary().contains("existing=1"));
            assertTrue(sync.getLatestRunSummary().contains("duplicates=1"));
            assertTrue(sync.getLatestRunSummary().contains("failures=0"));
            assertEquals(extension.getDescriptors().length, 2);
        } finally {
            sync.stop();
        }
    }

    public void missingNetworkServicePublishesFailureSummary() throws Exception {
        TestRemoteHistorySync sync = new TestRemoteHistorySync();
        sync.networks = new BComponent[0];

        try {
            run(sync);

            assertTrue(sync.getLatestRunSummary().startsWith("Failed:"));
            assertTrue(sync.getLatestRunSummary().contains("failures=1"));
        } finally {
            sync.stop();
        }
    }

    public void executionActionQueuesDiscoveryWhenComponentIsRunning() throws Exception {
        TestRemoteHistorySync sync = new TestRemoteHistorySync();

        try {
            setLicenseValidForTest();
            sync.start();
            sync.execute();

            assertTrue(sync.getLatestRunSummary().contains("unable to submit discovery"));
        } finally {
            clearLicenseOverrideForTest();
            sync.stop();
        }
    }

    public void executionActionRejectsMissingLicense() {
        TestRemoteHistorySync sync = new TestRemoteHistorySync();
        clearLicenseOverrideForTest();
        clearServiceOverrideForTest();
        clearCachedLicenseTypeForTest();

        try {
            sync.start();
            Assert.expectThrows(
                    LicenseGuard.LicenseRequiredException.class,
                    sync::doExecute);
            assertFalse(sync.networksRequested);
        } finally {
            sync.stop();
            clearLicenseOverrideForTest();
            clearServiceOverrideForTest();
            clearCachedLicenseTypeForTest();
        }
    }

    public void runOnceRechecksLicenseBeforeNetworkLookup() throws Exception {
        TestRemoteHistorySync sync = new TestRemoteHistorySync();
        clearLicenseOverrideForTest();
        clearServiceOverrideForTest();
        clearCachedLicenseTypeForTest();

        try {
            sync.start();
            invokeRunOnce(sync);

            assertTrue(sync.getLatestRunSummary().startsWith("Failed:"));
            assertFalse(sync.networksRequested);
        } finally {
            sync.stop();
            clearLicenseOverrideForTest();
            clearServiceOverrideForTest();
            clearCachedLicenseTypeForTest();
        }
    }

    public void mixedStationResultsPublishPartialFailure() throws Exception {
        BHistoryId historyId = BHistoryId.make("remoteDevice", "history");
        BNiagaraHistoryDeviceExt extension = new BNiagaraHistoryDeviceExt();
        BNiagaraStation healthy = new BNiagaraStation();
        healthy.setEnabled(true);
        healthy.setStatus(BStatus.ok);
        healthy.setHistories(extension);

        BNiagaraStation missingHistoryExtension = new MissingHistoryStation();
        missingHistoryExtension.setEnabled(true);
        missingHistoryExtension.setStatus(BStatus.ok);

        BNiagaraNetwork network = new BNiagaraNetwork();
        network.add("healthy", healthy);
        network.add("missing", missingHistoryExtension);
        TestRemoteHistorySync sync = new TestRemoteHistorySync();
        sync.networks = new BComponent[] { network };
        sync.discovery = discovery(historyId);
        sync.verified = Collections.singleton(historyId);

        try {
            run(sync);

            assertTrue(
                    sync.getLatestRunSummary().startsWith("Partial failure:"),
                    sync.getLatestRunSummary());
            assertTrue(sync.getLatestRunSummary().contains("stations=2"), sync.getLatestRunSummary());
            assertTrue(sync.getLatestRunSummary().contains("created=1"), sync.getLatestRunSummary());
            assertTrue(sync.getLatestRunSummary().contains("failures=1"), sync.getLatestRunSummary());
        } finally {
            sync.stop();
        }
    }

    public void stationProcessingExceptionIsCountedWithoutAbortingTheRun() throws Exception {
        BNiagaraNetwork network = new BNiagaraNetwork();
        network.add("failing", new FailingStation());
        TestRemoteHistorySync sync = new TestRemoteHistorySync();
        sync.networks = new BComponent[] { network };

        try {
            run(sync);

            assertTrue(sync.getLatestRunSummary().startsWith("Failed:"));
            assertTrue(sync.getLatestRunSummary().contains("stations=1"));
            assertTrue(sync.getLatestRunSummary().contains("failures=1"));
        } finally {
            sync.stop();
        }
    }

    public void emptyNetworkInventoryCompletesSuccessfully() throws Exception {
        TestRemoteHistorySync sync = new TestRemoteHistorySync();
        sync.networks = new BComponent[] { new BNiagaraNetwork() };

        try {
            run(sync);

            assertTrue(sync.getLatestRunSummary().startsWith("Succeeded:"));
            assertTrue(sync.getLatestRunSummary().contains("stations=0"));
        } finally {
            sync.stop();
        }
    }

    public void unavailableNetworkInventoryFailsWithoutProcessingStations() throws Exception {
        TestRemoteHistorySync sync = new TestRemoteHistorySync();
        sync.networks = null;

        try {
            run(sync);

            assertTrue(sync.getLatestRunSummary().startsWith("Failed:"));
            assertTrue(sync.getLatestRunSummary().contains("failures=1"));
        } finally {
            sync.stop();
        }
    }

    public void missingImportScheduleFailsBeforeNetworkLookup() throws Exception {
        TestRemoteHistorySync sync = new TestRemoteHistorySync();
        sync.missingSchedule = true;

        try {
            run(sync);

            assertTrue(sync.getLatestRunSummary().startsWith("Failed:"));
            assertTrue(sync.getLatestRunSummary().contains("failures=1"));
            assertFalse(sync.networksRequested);
        } finally {
            sync.stop();
        }
    }

    public void dispatchRejectsAnUnavailableJobService() throws Exception {
        TestRemoteHistorySync sync = new TestRemoteHistorySync();

        dispatch(sync, Collections.singletonList(sync));

        assertTrue(sync.getLatestRunSummary().contains("unable to submit discovery"));
        assertTrue(sync.getLatestRunSummary().contains("IllegalStateException"));
    }

    public void dispatchRejectsAJobServiceWithoutAnExecutor() throws Exception {
        TestRemoteHistorySync sync = new TestRemoteHistorySync();
        sync.jobService = new TestJobService(null);

        dispatch(sync, Collections.singletonList(sync));

        assertTrue(sync.getLatestRunSummary().contains("unable to submit discovery"));
        assertTrue(sync.getLatestRunSummary().contains("IllegalStateException"));
    }

    public void dispatchRunsAQueuedComponentOnTheConfiguredExecutor() throws Exception {
        TestRemoteHistorySync sync = new TestRemoteHistorySync();
        SynchronousForkJoinPool executor = new SynchronousForkJoinPool();
        sync.jobService = new TestJobService(executor);

        try {
            sync.start();
            dispatch(sync, Collections.singletonList(sync));

            assertTrue(sync.getLatestRunSummary().startsWith("Failed:"));
            assertTrue(sync.getLatestRunSummary().contains("failures=1"));
        } finally {
            sync.stop();
            executor.shutdown();
        }
    }

    private static TestRemoteHistorySync configuredSync(
            BNiagaraHistoryDeviceExt extension,
            BHistoryId discovered,
            Set<BHistoryId> verified) {
        BNiagaraStation station = new BNiagaraStation();
        station.setEnabled(true);
        station.setStatus(BStatus.ok);
        station.setHistories(extension);

        BNiagaraNetwork network = new BNiagaraNetwork();
        network.add("remote", station);

        TestRemoteHistorySync sync = new TestRemoteHistorySync();
        sync.networks = new BComponent[] { network };
        sync.discovery = discovery(discovered);
        sync.verified = verified;
        return sync;
    }

    private static JSONObject discovery(BHistoryId id) {
        JSONObject history = new JSONObject().put("i", id.encodeToString());
        JSONObject group = new JSONObject()
                .put("n", id.getDeviceName())
                .put("h", new JSONArray().put(history));
        return new JSONObject().put("h", new JSONArray().put(group));
    }

    private static void run(BRemoteHistorySync sync) throws Exception {
        setLicenseValidForTest();
        sync.start();
        try {
            invokeRunOnce(sync);
        } finally {
            clearLicenseOverrideForTest();
        }
    }

    private static void invokeRunOnce(BRemoteHistorySync sync) throws Exception {
        Method method = BRemoteHistorySync.class.getDeclaredMethod("runOnce");
        method.setAccessible(true);
        try {
            method.invoke(sync);
        } catch (InvocationTargetException e) {
            throw new AssertionError(e.getCause());
        }
    }

    private static void dispatch(BRemoteHistorySync sync, List<BRemoteHistorySync> batch)
            throws Exception {
        setLicenseValidForTest();
        Method method = BRemoteHistorySync.class.getDeclaredMethod("dispatch", List.class);
        method.setAccessible(true);
        try {
            method.invoke(sync, batch);
        } catch (InvocationTargetException e) {
            throw new AssertionError(e.getCause());
        } finally {
            clearLicenseOverrideForTest();
        }
    }

    private static void setLicenseValidForTest() throws Exception {
        LicenseGuard guard = LicenseGuard.getInstance();
        Method setter = LicenseGuard.class.getDeclaredMethod(
                "setValidationOverrideForTesting",
                LicenseGuard.LicenseValidationOverride.class);
        setter.setAccessible(true);
        setter.invoke(guard, (LicenseGuard.LicenseValidationOverride) () -> true);
    }

    private static void clearLicenseOverrideForTest() {
        invokeLicenseTestMethod("clearValidationOverrideForTesting");
    }

    private static void clearServiceOverrideForTest() {
        invokeLicenseTestMethod("clearServiceOverrideForTesting");
    }

    private static void clearCachedLicenseTypeForTest() {
        invokeLicenseTestMethod("clearCachedLicenseTypeForTesting");
    }

    private static void invokeLicenseTestMethod(String name) {
        try {
            Method method = LicenseGuard.class.getDeclaredMethod(name);
            method.setAccessible(true);
            method.invoke(LicenseGuard.getInstance());
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    private static final class TestRemoteHistorySync extends BRemoteHistorySync {
        private BComponent[] networks = new BComponent[0];
        private JSONObject discovery = new JSONObject();
        private Set<BHistoryId> verified = Collections.emptySet();
        private BIJobService jobService;
        private boolean missingSchedule;
        private boolean networksRequested;

        @Override
        protected BIJobService getJobService() {
            return jobService;
        }

        @Override
        public BTimeTrigger getImportExecutionTime() {
            return missingSchedule ? null : super.getImportExecutionTime();
        }

        @Override
        protected BComponent[] getNiagaraNetworks() {
            networksRequested = true;
            return networks;
        }

        @Override
        protected String getLocalStationName() {
            return "supervisor";
        }

        @Override
        protected JSONObject discoverHistories(BNiagaraHistoryDeviceExt extension) {
            return discovery;
        }

        @Override
        protected Set<BHistoryId> queryHistoryIds(
                BNiagaraHistoryDeviceExt extension,
                String localStationName) {
            return verified;
        }
    }

    private static final class MissingHistoryStation extends BNiagaraStation {
        @Override
        public BNiagaraHistoryDeviceExt getHistories() {
            return null;
        }
    }

    private static final class FailingStation extends BNiagaraStation {
        @Override
        public boolean getEnabled() {
            throw new IllegalStateException("simulated station failure");
        }
    }

    private static final class TestJobService extends BJobService {
        private final ForkJoinPool executor;

        private TestJobService(ForkJoinPool executor) {
            this.executor = executor;
        }

        @Override
        public ForkJoinPool getExecutor() {
            return executor;
        }
    }

    private static final class SynchronousForkJoinPool extends ForkJoinPool {
        private SynchronousForkJoinPool() {
            super(1);
        }

        @Override
        public void execute(Runnable task) {
            task.run();
        }
    }

//region /*+ ------------ BEGIN BAJA AUTO GENERATED CODE ------------ +*/
//@formatter:off
/*@ $test.com.edisonnextspain.supervisormanager.history.BRemoteHistoryExecutionTest(2979906276)1.0$ @*/
/* Generated Tue Dec 01 17:00:00 CET 2026 by Slot-o-Matic (c) Tridium, Inc. 2012-2026 */

  //region Type

  @Override
  public Type getType() { return TYPE; }
  public static final Type TYPE = Sys.loadType(BRemoteHistoryExecutionTest.class);

  //endregion Type

//@formatter:on
//endregion /*+ ------------ END BAJA AUTO GENERATED CODE -------------- +*/
}
