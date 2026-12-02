package test.com.edisonnextspain.supervisormanager.history;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

import com.edisonnextspain.supervisormanager.history.BRemoteHistorySync;
import com.tridium.json.JSONObject;
import com.tridium.nd.BNiagaraStation;
import com.tridium.nd.history.BNiagaraHistoryDeviceExt;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;
import javax.baja.control.trigger.BTimeTrigger;
import javax.baja.history.BHistoryId;
import javax.baja.nre.annotations.NiagaraType;
import javax.baja.status.BStatus;
import javax.baja.sys.Context;
import javax.baja.sys.Sys;
import javax.baja.sys.Type;
import javax.baja.test.BTestNg;
import org.testng.annotations.Test;

@NiagaraType
@Test(groups = { "ci" })
public class BRemoteHistoryFailureRuntimeTest extends BTestNg {
    public void disabledStationIsReportedWithoutQueryingItsHistoryExtension() throws Exception {
        BRemoteHistorySync sync = new BRemoteHistorySync();
        TestStation station = new TestStation(new FailingHistoryExtension());
        station.setEnabled(false);
        station.setStatus(BStatus.ok);
        Object summary = newSummary();

        processStation(sync, station, summary);

        assertFalse(station.historiesQueried);
        assertEquals(field(summary, "failures"), 0);
        assertEquals(((List<?>) field(summary, "skippedStations")).size(), 1);
    }

    public void missingHistoryExtensionIsReportedAsFailure() throws Exception {
        BRemoteHistorySync sync = new BRemoteHistorySync();
        TestStation station = new TestStation(null);
        Object summary = newSummary();

        processStation(sync, station, summary);

        assertEquals(field(summary, "failures"), 1);
        assertEquals(field(summary, "completedStations"), 0);
    }

    public void discoveryFailureDoesNotMarkTheStationComplete() throws Exception {
        BRemoteHistorySync sync = new BRemoteHistorySync();
        TestStation station = new TestStation(new FailingHistoryExtension());
        Object summary = newSummary();

        processStation(sync, station, summary);

        assertTrue(station.historiesQueried);
        assertEquals(field(summary, "failures"), 1);
        assertEquals(field(summary, "completedStations"), 0);
    }

    public void runWithoutASelectedSchedulePublishesACompletedFailure() throws Exception {
        BRemoteHistorySync sync = new BRemoteHistorySync();
        try {
            sync.start();
            invoke(sync, "runOnce", new Class<?>[0]);
            assertTrue(sync.getLatestRunSummary().startsWith("Failed:"));
            assertTrue(sync.getLatestRunSummary().contains("failures=1"));
        } finally {
            sync.stop();
        }
    }

    public void submissionFailureSummaryOmitsSensitiveExceptionText() throws Exception {
        BRemoteHistorySync sync = new BRemoteHistorySync();
        try {
            sync.start();
            invoke(
                    sync,
                    "recordSubmissionFailure",
                    new Class<?>[] { RuntimeException.class },
                    new RuntimeException("sensitive connection detail"));
            assertTrue(sync.getLatestRunSummary().contains("RuntimeException"));
            assertFalse(sync.getLatestRunSummary().contains("sensitive connection detail"));
        } finally {
            sync.stop();
        }
    }

    public void completedSummaryIsNotPublishedAfterComponentStops() throws Exception {
        BRemoteHistorySync sync = new BRemoteHistorySync();
        sync.setLatestRunSummary("previous result");

        invoke(
                sync,
                "publishSummary",
                new Class<?>[] { String.class, newSummary().getClass() },
                "Succeeded",
                newSummary());

        assertEquals(sync.getLatestRunSummary(), "previous result");
    }

    public void missingFailureUsesSafeFallbackText() throws Exception {
        assertEquals(
                invoke(null, "failureType", new Class<?>[] { Throwable.class }, (Object) null),
                "unknown error");
    }

    public void stationAndHistoryNamesUseTheirExpectedFallbacks() throws Exception {
        TestStation named = new TestStation(null, "remoteStation");
        TestStation unnamed = new TestStation(null, "");

        assertEquals(
                invoke(null, "stationName", new Class<?>[] { BNiagaraStation.class }, named),
                "remoteStation");
        assertEquals(
                invoke(null, "stationName", new Class<?>[] { BNiagaraStation.class }, unnamed),
                unnamed.getName());
        assertEquals(
                invoke(
                        null,
                        "historyName",
                        new Class<?>[] { BHistoryId.class },
                        BHistoryId.make("remoteStation", "history")),
                "remoteStation/history");
    }

    private static void processStation(
            BRemoteHistorySync sync,
            BNiagaraStation station,
            Object summary) throws Exception {
        invoke(
                sync,
                "processStation",
                new Class<?>[] {
                    BNiagaraStation.class,
                    BTimeTrigger.class,
                    summary.getClass()
                },
                station,
                new BTimeTrigger(),
                summary);
    }

    private static Object newSummary() throws Exception {
        Class<?> type = Class.forName(
                "com.edisonnextspain.supervisormanager.history.BRemoteHistorySync$RunSummary");
        java.lang.reflect.Constructor<?> constructor = type.getDeclaredConstructor();
        constructor.setAccessible(true);
        return constructor.newInstance();
    }

    private static Object field(Object receiver, String name) throws Exception {
        Field field = receiver.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(receiver);
    }

    private static Object invoke(
            Object receiver,
            String name,
            Class<?>[] parameterTypes,
            Object... arguments) throws Exception {
        try {
            Method method = BRemoteHistorySync.class.getDeclaredMethod(name, parameterTypes);
            method.setAccessible(true);
            return method.invoke(receiver, arguments);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof Exception) {
                throw (Exception) cause;
            }
            throw new AssertionError(cause);
        }
    }

    private static final class TestStation extends BNiagaraStation {
        private final BNiagaraHistoryDeviceExt extension;
        private final String stationName;
        private boolean historiesQueried;

        private TestStation(BNiagaraHistoryDeviceExt extension) {
            this(extension, null);
        }

        private TestStation(BNiagaraHistoryDeviceExt extension, String stationName) {
            this.extension = extension;
            this.stationName = stationName;
        }

        @Override
        public BNiagaraHistoryDeviceExt getHistories() {
            historiesQueried = true;
            return extension;
        }

        @Override
        public String getStationName() {
            return stationName;
        }
    }

    private static final class FailingHistoryExtension extends BNiagaraHistoryDeviceExt {
        @Override
        public JSONObject discoverHistories(Context cx) throws Exception {
            throw new IOException("simulated discovery failure");
        }
    }

//region /*+ ------------ BEGIN BAJA AUTO GENERATED CODE ------------ +*/
//@formatter:off
/*@ $test.com.edisonnextspain.supervisormanager.history.BRemoteHistoryFailureRuntimeTest(2979906276)1.0$ @*/
/* Generated Tue Dec 01 11:43:18 CET 2026 by Slot-o-Matic (c) Tridium, Inc. 2012-2026 */

  //region Type

  @Override
  public Type getType() { return TYPE; }
  public static final Type TYPE = Sys.loadType(BRemoteHistoryFailureRuntimeTest.class);

  //endregion Type

//@formatter:on
//endregion /*+ ------------ END BAJA AUTO GENERATED CODE -------------- +*/
}
