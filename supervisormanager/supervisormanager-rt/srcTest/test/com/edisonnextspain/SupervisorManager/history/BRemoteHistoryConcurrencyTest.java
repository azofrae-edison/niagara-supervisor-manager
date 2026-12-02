package test.com.edisonnextspain.supervisormanager.history;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertSame;
import static org.testng.Assert.assertTrue;

import com.edisonnextspain.supervisormanager.history.BRemoteHistorySync;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import javax.baja.nre.annotations.NiagaraType;
import javax.baja.sys.Sys;
import javax.baja.sys.Type;
import javax.baja.test.BTestNg;
import org.testng.annotations.Test;

@NiagaraType
@Test(groups = { "ci" })
public class BRemoteHistoryConcurrencyTest extends BTestNg {
    public void overlappingRequestsCoalescePerComponentIdentity() throws Exception {
        BRemoteHistorySync first = new BRemoteHistorySync();
        BRemoteHistorySync second = new BRemoteHistorySync();
        Field active = BRemoteHistorySync.class.getDeclaredField("runActive");
        Field queued = BRemoteHistorySync.class.getDeclaredField("QUEUED_RUNS");
        active.setAccessible(true);
        queued.setAccessible(true);
        @SuppressWarnings("unchecked")
        List<BRemoteHistorySync> pending = (List<BRemoteHistorySync>) queued.get(null);
        pending.clear();
        active.setBoolean(null, true);

        try {
            request(first);
            request(first);
            request(second);

            assertEquals(pending.size(), 2);
            assertSame(pending.get(0), first);
            assertSame(pending.get(1), second);
        } finally {
            pending.clear();
            active.setBoolean(null, false);
        }
    }

    public void takingQueuedBatchClearsQueueAndReleasesIdleLock() throws Exception {
        BRemoteHistorySync first = new BRemoteHistorySync();
        BRemoteHistorySync second = new BRemoteHistorySync();
        Field active = BRemoteHistorySync.class.getDeclaredField("runActive");
        Field queued = BRemoteHistorySync.class.getDeclaredField("QUEUED_RUNS");
        active.setAccessible(true);
        queued.setAccessible(true);
        @SuppressWarnings("unchecked")
        List<BRemoteHistorySync> pending = (List<BRemoteHistorySync>) queued.get(null);
        pending.clear();
        active.setBoolean(null, true);

        try {
            pending.add(first);
            pending.add(second);

            List<?> batch = takeQueuedRuns();

            assertEquals(batch.size(), 2);
            assertSame(batch.get(0), first);
            assertSame(batch.get(1), second);
            assertTrue(pending.isEmpty());
            assertTrue(active.getBoolean(null));
            assertNull(takeQueuedRuns());
            assertFalse(active.getBoolean(null));
        } finally {
            pending.clear();
            active.setBoolean(null, false);
        }
    }

    public void stoppingComponentRemovesEveryQueuedRequest() throws Exception {
        BRemoteHistorySync sync = new BRemoteHistorySync();
        Field active = BRemoteHistorySync.class.getDeclaredField("runActive");
        Field queued = BRemoteHistorySync.class.getDeclaredField("QUEUED_RUNS");
        active.setAccessible(true);
        queued.setAccessible(true);
        @SuppressWarnings("unchecked")
        List<BRemoteHistorySync> pending = (List<BRemoteHistorySync>) queued.get(null);
        pending.clear();
        active.setBoolean(null, true);

        try {
            sync.start();
            pending.add(sync);
            pending.add(sync);
            sync.stop();

            assertFalse(pending.contains(sync));
        } finally {
            pending.clear();
            active.setBoolean(null, false);
            if (sync.isRunning()) {
                sync.stop();
            }
        }
    }

    private static void request(BRemoteHistorySync component) throws Exception {
        Method request = BRemoteHistorySync.class.getDeclaredMethod(
                "requestRun",
                BRemoteHistorySync.class);
        request.setAccessible(true);
        request.invoke(null, component);
    }

    private static List<?> takeQueuedRuns() throws Exception {
        Method take = BRemoteHistorySync.class.getDeclaredMethod("takeQueuedRuns");
        take.setAccessible(true);
        return (List<?>) take.invoke(null);
    }

//region /*+ ------------ BEGIN BAJA AUTO GENERATED CODE ------------ +*/
//@formatter:off
/*@ $test.com.edisonnextspain.supervisormanager.history.BRemoteHistoryConcurrencyTest(2979906276)1.0$ @*/
/* Generated Tue Dec 01 11:43:18 CET 2026 by Slot-o-Matic (c) Tridium, Inc. 2012-2026 */

  //region Type

  @Override
  public Type getType() { return TYPE; }
  public static final Type TYPE = Sys.loadType(BRemoteHistoryConcurrencyTest.class);

  //endregion Type

//@formatter:on
//endregion /*+ ------------ END BAJA AUTO GENERATED CODE -------------- +*/
}
