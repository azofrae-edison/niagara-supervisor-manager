package test.com.edisonnextspain.supervisormanager.history;

import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertNotSame;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;
import static org.testng.Assert.assertFalse;

import com.edisonnextspain.supervisormanager.history.BRemoteHistorySync;
import java.lang.reflect.Field;
import javax.baja.sys.BRelTime;
import javax.baja.nre.annotations.NiagaraType;
import javax.baja.sys.Sys;
import javax.baja.sys.Type;
import javax.baja.test.BTestNg;
import org.testng.annotations.Test;

@NiagaraType
@Test(groups = { "ci" })
public class BRemoteHistoryIntervalTest extends BTestNg {
    public void configuredIntervalDoesNotScheduleBeforeStart() throws Exception {
        BRemoteHistorySync sync = new BRemoteHistorySync();
        sync.setDiscoveryInterval(BRelTime.makeMinutes(30));

        assertFalse(sync.isRunning());
        assertNull(field(sync, "discoveryTicket"));
    }

    public void positiveIntervalSchedulesAndReplacesTheLifecycleTimer() throws Exception {
        BRemoteHistorySync sync = new BRemoteHistorySync();
        sync.setDiscoveryInterval(BRelTime.makeMinutes(30));

        try {
            sync.start();
            Object firstTicket = field(sync, "discoveryTicket");
            assertNotNull(firstTicket);

            sync.setDiscoveryInterval(BRelTime.makeMinutes(60));
            Object replacementTicket = field(sync, "discoveryTicket");

            assertNotNull(replacementTicket);
            assertNotSame(replacementTicket, firstTicket);
            assertTrue(sync.isRunning());
        } finally {
            sync.stop();
        }

        assertNull(field(sync, "discoveryTicket"));
    }

    public void missingIntervalDoesNotScheduleAndStopRemainsSafe() throws Exception {
        BRemoteHistorySync sync = new BRemoteHistorySync();
        try {
            sync.start();
            assertNull(field(sync, "discoveryTicket"));
        } finally {
            sync.stop();
        }
        assertNull(field(sync, "discoveryTicket"));
    }

    private static Object field(Object receiver, String name) throws Exception {
        Field field = BRemoteHistorySync.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(receiver);
    }

//region /*+ ------------ BEGIN BAJA AUTO GENERATED CODE ------------ +*/
//@formatter:off
/*@ $test.com.edisonnextspain.supervisormanager.history.BRemoteHistoryIntervalTest(2979906276)1.0$ @*/
/* Generated Tue Dec 01 11:43:18 CET 2026 by Slot-o-Matic (c) Tridium, Inc. 2012-2026 */

  //region Type

  @Override
  public Type getType() { return TYPE; }
  public static final Type TYPE = Sys.loadType(BRemoteHistoryIntervalTest.class);

  //endregion Type

//@formatter:on
//endregion /*+ ------------ END BAJA AUTO GENERATED CODE -------------- +*/
}
