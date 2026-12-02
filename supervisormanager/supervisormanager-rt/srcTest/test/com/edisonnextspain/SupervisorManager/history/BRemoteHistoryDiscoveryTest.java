package test.com.edisonnextspain.supervisormanager.history;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

import com.edisonnextspain.supervisormanager.history.BRemoteHistorySync;
import com.tridium.json.JSONArray;
import com.tridium.json.JSONObject;
import com.tridium.nd.history.BNiagaraHistoryDeviceExt;
import com.tridium.nd.history.BNiagaraHistoryImport;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.LinkedHashSet;
import java.util.Set;
import javax.baja.control.trigger.BTimeTrigger;
import javax.baja.history.BHistoryId;
import javax.baja.nre.annotations.NiagaraType;
import javax.baja.sys.Sys;
import javax.baja.sys.Type;
import javax.baja.test.BTestNg;
import org.testng.Assert;
import org.testng.annotations.Test;

@NiagaraType
@Test(groups = { "ci" })
public class BRemoteHistoryDiscoveryTest extends BTestNg {
    public void emptyDiscoveryProducesNoHistories() throws Exception {
        Set<?> ids = (Set<?>) invoke(
                null,
                "parseDiscovery",
                new Class<?>[] { JSONObject.class, String.class },
                new JSONObject(),
                "supervisor");

        assertTrue(ids.isEmpty());
    }

    public void groupedDiscoveryUsesDeviceAndHistoryIdentityAndFiltersLocalStation()
            throws Exception {
        BHistoryId first = BHistoryId.make("deviceA", "sharedHistory");
        BHistoryId second = BHistoryId.make("deviceB", "sharedHistory");
        BHistoryId local = BHistoryId.make("supervisor", "localHistory");

        Set<?> ids = (Set<?>) invoke(
                null,
                "parseDiscovery",
                new Class<?>[] { JSONObject.class, String.class },
                discovery(first, second, local),
                "supervisor");

        assertEquals(ids.size(), 2);
        assertTrue(ids.contains(first));
        assertTrue(ids.contains(second));
        assertFalse(ids.contains(local));
    }

    public void mismatchedGroupIdentityFailsClosed() throws Exception {
        JSONObject entry = new JSONObject().put("i", BHistoryId.make("device", "history").encodeToString());
        JSONObject group = new JSONObject().put("n", "anotherDevice").put("h", new JSONArray().put(entry));
        JSONObject discovery = new JSONObject().put("h", new JSONArray().put(group));

        IllegalStateException error = Assert.expectThrows(
                IllegalStateException.class,
                () -> invoke(
                        null,
                        "parseDiscovery",
                        new Class<?>[] { JSONObject.class, String.class },
                        discovery,
                        "supervisor"));

        assertTrue(error.getMessage().contains("identity"));
    }

    public void duplicateHistoryIdentitiesFailClosed() throws Exception {
        BHistoryId id = BHistoryId.make("device", "history");

        IllegalStateException error = Assert.expectThrows(
                IllegalStateException.class,
                () -> invoke(
                        null,
                        "parseDiscovery",
                        new Class<?>[] { JSONObject.class, String.class },
                        discovery(id, id),
                        "supervisor"));

        assertTrue(error.getMessage().contains("duplicate"));
    }

    public void importsAreScopedToTheirStationExtensionAndRetryDoesNotDuplicate() {
        BRemoteHistorySync sync = new BRemoteHistorySync();
        BNiagaraHistoryDeviceExt firstStation = new BNiagaraHistoryDeviceExt();
        BNiagaraHistoryDeviceExt secondStation = new BNiagaraHistoryDeviceExt();
        BHistoryId id = BHistoryId.make("device", "sharedHistory");
        BTimeTrigger trigger = new BTimeTrigger();

        BNiagaraHistoryImport first = (BNiagaraHistoryImport) invoke(
                sync,
                "createImportIfMissing",
                new Class<?>[] {
                    BNiagaraHistoryDeviceExt.class,
                    BHistoryId.class,
                    BTimeTrigger.class
                },
                firstStation,
                id,
                trigger);
        BNiagaraHistoryImport second = (BNiagaraHistoryImport) invoke(
                sync,
                "createImportIfMissing",
                new Class<?>[] {
                    BNiagaraHistoryDeviceExt.class,
                    BHistoryId.class,
                    BTimeTrigger.class
                },
                secondStation,
                id,
                trigger);
        Object retry = invoke(
                sync,
                "createImportIfMissing",
                new Class<?>[] {
                    BNiagaraHistoryDeviceExt.class,
                    BHistoryId.class,
                    BTimeTrigger.class
                },
                firstStation,
                id,
                trigger);

        assertNotNull(first);
        assertNotNull(second);
        assertNull(retry);
        assertEquals(firstStation.getDescriptors().length, 1);
        assertEquals(secondStation.getDescriptors().length, 1);
        assertEquals(first.getHistoryId(), BHistoryId.make("^", "sharedHistory"));
        assertEquals(first.getHistoryId().encodeToString(), "^sharedHistory");
        assertEquals(first.getName(), "Remota_sharedHistory");
        assertTrue(first.getExecutionTime().equivalent(trigger));
        assertTrue(second.getExecutionTime().equivalent(trigger));
    }

    public void stationRelativeIdsAreUnique() throws Exception {
        BHistoryId id = BHistoryId.make("device", "sharedHistory");
        BHistoryId stationRelative = (BHistoryId) invoke(
                null,
                "toStationRelativeHistoryId",
                new Class<?>[] { BHistoryId.class },
                id);

        assertEquals(stationRelative, BHistoryId.make("^", "sharedHistory"));
    }

    public void duplicateStationRelativeIdsFailClosed() throws Exception {
        Set<BHistoryId> ids = new LinkedHashSet<>();
        ids.add(BHistoryId.make("deviceA", "sharedHistory"));
        ids.add(BHistoryId.make("deviceB", "sharedHistory"));

        IllegalStateException error = Assert.expectThrows(
                IllegalStateException.class,
                () -> invoke(
                        null,
                        "toStationRelativeHistoryIds",
                        new Class<?>[] { Set.class },
                        ids));

        assertTrue(error.getMessage().contains("station-relative"));
    }

    public void invalidHistoryIdentityFailsClosed() {
        IllegalStateException error = Assert.expectThrows(
                IllegalStateException.class,
                () -> invoke(
                        null,
                        "decodeHistoryId",
                        new Class<?>[] { String.class },
                        BHistoryId.DEFAULT.encodeToString()));

        assertTrue(error.getMessage().contains("invalid"));
    }

    public void stationRelativeHistoryIdsPreserveDistinctNames() {
        Set<BHistoryId> ids = new LinkedHashSet<>();
        ids.add(BHistoryId.make("deviceA", "historyA"));
        ids.add(BHistoryId.make("deviceB", "historyB"));

        Set<?> stationRelative = (Set<?>) invoke(
                null,
                "toStationRelativeHistoryIds",
                new Class<?>[] { Set.class },
                ids);

        assertEquals(stationRelative.size(), 2);
        assertTrue(stationRelative.contains(BHistoryId.make("^", "historyA")));
        assertTrue(stationRelative.contains(BHistoryId.make("^", "historyB")));
    }

    public void importNameUsesTheRemoteHistoryNameAndAvoidsSlotCollisions() {
        BRemoteHistorySync sync = new BRemoteHistorySync();
        BNiagaraHistoryDeviceExt extension = new BNiagaraHistoryDeviceExt();
        BNiagaraHistoryImport collision = new BNiagaraHistoryImport();
        collision.setHistoryId(BHistoryId.make("^", "anotherHistory"));
        extension.add("Remota_sharedHistory", collision);

        BNiagaraHistoryImport imported = (BNiagaraHistoryImport) invoke(
                sync,
                "createImportIfMissing",
                new Class<?>[] {
                    BNiagaraHistoryDeviceExt.class,
                    BHistoryId.class,
                    BTimeTrigger.class
                },
                extension,
                BHistoryId.make("device", "sharedHistory"),
                new BTimeTrigger());

        assertNotNull(imported);
        assertEquals(imported.getName(), "Remota_sharedHistory_2");
    }

    public void invalidExistingImportIdentityDoesNotHideRemoteHistory() {
        BRemoteHistorySync sync = new BRemoteHistorySync();
        BNiagaraHistoryDeviceExt extension = new BNiagaraHistoryDeviceExt();
        extension.add("unrelated", new BNiagaraHistoryImport());

        BNiagaraHistoryImport imported = (BNiagaraHistoryImport) invoke(
                sync,
                "createImportIfMissing",
                new Class<?>[] {
                    BNiagaraHistoryDeviceExt.class,
                    BHistoryId.class,
                    BTimeTrigger.class
                },
                extension,
                BHistoryId.make("device", "history"),
                new BTimeTrigger());

        assertNotNull(imported);
        assertEquals(extension.getDescriptors().length, 2);
    }

    private static JSONObject discovery(BHistoryId... ids) throws Exception {
        JSONObject result = new JSONObject();
        JSONArray groups = new JSONArray();
        for (BHistoryId id : ids) {
            JSONObject history = new JSONObject().put("i", id.encodeToString()).put("t", "");
            JSONArray histories = new JSONArray().put(history);
            groups.put(new JSONObject().put("n", id.getDeviceName()).put("h", histories));
        }
        result.put("h", groups);
        return result;
    }

    private Object invoke(
            BRemoteHistorySync receiver,
            String name,
            Class<?>[] parameterTypes,
            Object... arguments) {
        try {
            Method method = BRemoteHistorySync.class.getDeclaredMethod(name, parameterTypes);
            method.setAccessible(true);
            return method.invoke(receiver, arguments);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException) {
                throw (RuntimeException) cause;
            }
            throw new AssertionError(cause);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

//region /*+ ------------ BEGIN BAJA AUTO GENERATED CODE ------------ +*/
//@formatter:off
/*@ $test.com.edisonnextspain.supervisormanager.history.BRemoteHistoryDiscoveryTest(2979906276)1.0$ @*/
/* Generated Tue Dec 01 11:40:14 CET 2026 by Slot-o-Matic (c) Tridium, Inc. 2012-2026 */

  //region Type

  @Override
  public Type getType() { return TYPE; }
  public static final Type TYPE = Sys.loadType(BRemoteHistoryDiscoveryTest.class);

  //endregion Type

//@formatter:on
//endregion /*+ ------------ END BAJA AUTO GENERATED CODE -------------- +*/
}
