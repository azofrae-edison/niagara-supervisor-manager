package test.com.edisonnextspain.supervisormanager.history;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

import com.edisonnextspain.supervisormanager.BSupervisorManager;
import com.edisonnextspain.supervisormanager.history.BRemoteHistorySync;
import com.tridium.nd.BNiagaraStation;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import javax.baja.control.trigger.BTimeTrigger;
import javax.baja.nre.annotations.NiagaraType;
import javax.baja.sys.BRelTime;
import javax.baja.sys.BValue;
import javax.baja.sys.Context;
import javax.baja.sys.IPropertyValidator;
import javax.baja.sys.Property;
import javax.baja.sys.Sys;
import javax.baja.sys.Type;
import javax.baja.sys.Validatable;
import javax.baja.test.BTestNg;
import javax.baja.util.BFolder;
import org.testng.Assert;
import org.testng.annotations.Test;

@NiagaraType
@Test(groups = { "ci" })
public class BRemoteHistoryFailureTest extends BTestNg {
    public void existingExclusionPropertiesAndRunSummaryRemainConfigurable() {
        BRemoteHistorySync sync = new BRemoteHistorySync();

        sync.setExcludedStations("stationA");
        sync.setExcludedHistories("historyA");
        sync.setLatestRunSummary("ready");

        assertEquals(sync.getExcludedStations(), "stationA");
        assertEquals(sync.getExcludedHistories(), "historyA");
        assertEquals(sync.getLatestRunSummary(), "ready");
    }

    public void paletteAndStationParentsUseNiagaraDefaultLegality() {
        BRemoteHistorySync sync = new BRemoteHistorySync();

        assertTrue(sync.isParentLegal(new BSupervisorManager()));
        assertTrue(sync.isParentLegal(new BFolder()));
        assertTrue(sync.isParentLegal(new BNiagaraStation()));
        assertEquals(new BSupervisorManager().getServiceTypes().length, 1);
        Assert.expectThrows(IllegalStateException.class, sync::doExecute);
    }

    public void arrayPropertyValidatorRejectsNonPositiveIntervals() {
        BRemoteHistorySync sync = new BRemoteHistorySync();
        BRelTime valid = BRelTime.makeMinutes(30);
        sync.setDiscoveryInterval(valid);
        Property[] properties = { BRemoteHistorySync.discoveryInterval };
        BValue[] values = { BRelTime.make(0) };
        IPropertyValidator validator =
                sync.getPropertyValidator(properties, Context.NULL);

        Assert.assertNotNull(validator);
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> validator.validateSet(
                        new Validatable(sync, properties, values),
                        Context.NULL));
        assertEquals(sync.getDiscoveryInterval(), valid);
    }

    public void validScheduleWithoutNetworkPublishesFailure() throws Exception {
        BRemoteHistorySync sync = new BRemoteHistorySync();
        sync.setImportExecutionTime(new BTimeTrigger());
        try {
            sync.start();
            invoke(sync, "runOnce", new Class<?>[0]);
            assertTrue(sync.getLatestRunSummary().startsWith("Failed:"));
            assertTrue(sync.getLatestRunSummary().contains("failures=1"));
        } finally {
            sync.stop();
        }
    }

    public void defaultLookupsUseNiagaraServiceRegistry() throws Exception {
        BRemoteHistorySync sync = new BRemoteHistorySync();

        Assert.expectThrows(
                Exception.class,
                () -> invoke(sync, "getNiagaraNetworks", new Class<?>[0]));
        Assert.assertNotNull(invoke(sync, "getJobService", new Class<?>[0]));
    }

    public void publishedSummaryIncludesSkippedStationsAndCounts() throws Exception {
        BRemoteHistorySync sync = new BRemoteHistorySync();
        Object summary = newSummary();
        field(summary, "stations").setInt(summary, 2);
        field(summary, "createdImports").setInt(summary, 3);
        field(summary, "failures").setInt(summary, 1);
        @SuppressWarnings("unchecked")
        java.util.List<String> skipped = (java.util.List<String>) field(summary, "skippedStations").get(summary);
        skipped.add("disabledStation");

        try {
            sync.start();
            invoke(
                    sync,
                    "publishSummary",
                    new Class<?>[] { String.class, summary.getClass() },
                    "Partial failure",
                    summary);
            assertTrue(sync.getLatestRunSummary().contains("Partial failure"));
            assertTrue(sync.getLatestRunSummary().contains("disabledStation"));
            assertTrue(sync.getLatestRunSummary().contains("created=3"));
            assertTrue(sync.getLatestRunSummary().contains("failures=1"));
        } finally {
            sync.stop();
        }
    }

    private static Object newSummary() throws Exception {
        Class<?> type = Class.forName(
                "com.edisonnextspain.supervisormanager.history.BRemoteHistorySync$RunSummary");
        java.lang.reflect.Constructor<?> constructor = type.getDeclaredConstructor();
        constructor.setAccessible(true);
        return constructor.newInstance();
    }

    private static Field field(Object receiver, String name) throws Exception {
        Field field = receiver.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field;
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

//region /*+ ------------ BEGIN BAJA AUTO GENERATED CODE ------------ +*/
//@formatter:off
/*@ $test.com.edisonnextspain.supervisormanager.history.BRemoteHistoryFailureTest(2979906276)1.0$ @*/
/* Generated Tue Dec 01 11:46:45 CET 2026 by Slot-o-Matic (c) Tridium, Inc. 2012-2026 */

  //region Type

  @Override
  public Type getType() { return TYPE; }
  public static final Type TYPE = Sys.loadType(BRemoteHistoryFailureTest.class);

  //endregion Type

//@formatter:on
//endregion /*+ ------------ END BAJA AUTO GENERATED CODE -------------- +*/
}
