package test.com.edisonnextspain.supervisormanager.history;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertNotSame;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertSame;
import static org.testng.Assert.assertTrue;

import com.edisonnextspain.supervisormanager.history.BRemoteHistorySync;
import com.tridium.nd.history.BNiagaraHistoryDeviceExt;
import com.tridium.nd.history.BNiagaraHistoryImport;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import javax.baja.control.trigger.BManualTriggerMode;
import javax.baja.control.trigger.BTimeTrigger;
import javax.baja.driver.util.BAbstractDescriptor;
import javax.baja.history.BCapacity;
import javax.baja.history.BFullPolicy;
import javax.baja.history.BHistoryId;
import javax.baja.nre.annotations.NiagaraType;
import javax.baja.sys.Action;
import javax.baja.sys.BRelTime;
import javax.baja.sys.BString;
import javax.baja.sys.BValue;
import javax.baja.sys.Context;
import javax.baja.util.IFuture;
import javax.baja.sys.IPropertyValidator;
import javax.baja.sys.Property;
import javax.baja.sys.Sys;
import javax.baja.sys.Type;
import javax.baja.sys.Validatable;
import javax.baja.test.BTestNg;
import org.testng.Assert;
import org.testng.annotations.Test;

@NiagaraType
@Test(groups = { "ci" })
public class BRemoteHistoryScheduleTest extends BTestNg {
    public void selectionAndDiscoveryIntervalAreIndependent() {
        BRemoteHistorySync sync = new BRemoteHistorySync();
        BTimeTrigger trigger = new BTimeTrigger();
        BRelTime interval = BRelTime.makeMinutes(30);

        sync.set("importExecutionTime", trigger);
        sync.set("discoveryInterval", interval);

        assertSame(sync.get("importExecutionTime"), trigger);
        assertSame(sync.get("discoveryInterval"), interval);
    }

    public void invalidIntervalsAreRejectedWithoutReplacingTheValidValue() {
        BRemoteHistorySync sync = new BRemoteHistorySync();
        BRelTime validInterval = BRelTime.makeMinutes(30);
        sync.set(BRemoteHistorySync.discoveryInterval, validInterval, Context.NULL);

        assertIntervalRejected(sync, BRelTime.make(0));
        assertIntervalRejected(sync, BRelTime.make(-1));
        assertIntervalRejected(sync, BString.make("not a duration"));

        assertSame(sync.get("discoveryInterval"), validInterval);
    }

    public void arrayValidatorFindsDiscoveryIntervalAfterOtherProperties() {
        BRemoteHistorySync sync = new BRemoteHistorySync();
        Property[] properties = {
            BRemoteHistorySync.latestRunSummary,
            BRemoteHistorySync.discoveryInterval
        };
        BValue[] values = { BString.make("unchanged"), BRelTime.make(0) };
        IPropertyValidator validator =
                sync.getPropertyValidator(properties, Context.NULL);

        Assert.assertNotNull(validator);
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> validator.validateSet(
                        new Validatable(sync, properties, values),
                        Context.NULL));
    }

    public void arrayValidatorFallsBackWhenNoPropertiesAreProvided() {
        BRemoteHistorySync sync = new BRemoteHistorySync();

        assertNull(sync.getPropertyValidator(new Property[0], Context.NULL));
    }

    public void positiveIntervalPassesItsValidator() {
        BRemoteHistorySync sync = new BRemoteHistorySync();
        Property[] properties = { BRemoteHistorySync.discoveryInterval };
        BValue[] values = { BRelTime.makeMinutes(30) };
        IPropertyValidator validator =
                sync.getPropertyValidator(BRemoteHistorySync.discoveryInterval, Context.NULL);

        Assert.assertNotNull(validator);
        validator.validateSet(new Validatable(sync, properties, values), Context.NULL);
    }

    public void unrelatedPropertyUsesDefaultValidator() {
        BRemoteHistorySync sync = new BRemoteHistorySync();

        assertNull(sync.getPropertyValidator(
                BRemoteHistorySync.latestRunSummary,
                Context.NULL));
    }

    private void assertIntervalRejected(BRemoteHistorySync sync, BValue interval) {
        Property[] properties = { BRemoteHistorySync.discoveryInterval };
        BValue[] values = { interval };
        IPropertyValidator validator =
                sync.getPropertyValidator(BRemoteHistorySync.discoveryInterval, Context.NULL);
        Assert.assertNotNull(validator);
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> validator.validateSet(new Validatable(sync, properties, values), Context.NULL));
    }

    public void manualImportExecutionTimeIsPermittedAndCopiedForTheRun() {
        BRemoteHistorySync sync = new BRemoteHistorySync();
        BTimeTrigger selected = sync.getImportExecutionTime();

        assertTrue(selected.getTriggerMode() instanceof BManualTriggerMode);

        BTimeTrigger snapshot = (BTimeTrigger) invoke(
                sync,
                "snapshotImportExecutionTime",
                new Class<?>[0]);

        assertNotSame(snapshot, selected);
        assertTrue(snapshot.equivalent(selected));
        assertTrue(snapshot.getTriggerMode() instanceof BManualTriggerMode);
    }

    public void initialImportIsInvokedRegardlessOfItsManualTrigger() {
        RecordingHistoryImport imported = new RecordingHistoryImport();
        imported.setExecutionTime(new BTimeTrigger(BManualTriggerMode.DEFAULT));

        invoke(
                null,
                "executeInitialImport",
                new Class<?>[] { BNiagaraHistoryImport.class },
                imported);

        assertSame(imported.invokedAction, BAbstractDescriptor.execute);
        assertSame(imported.invokedContext, Context.NULL);
    }

    public void manualScheduleCanBeAssignedToANewImport() {
        BRemoteHistorySync sync = new BRemoteHistorySync();
        BTimeTrigger manual = new BTimeTrigger(BManualTriggerMode.DEFAULT);
        BNiagaraHistoryDeviceExt extension = new BNiagaraHistoryDeviceExt();
        BHistoryId historyId = BHistoryId.make("device", "history");

        BNiagaraHistoryImport created = (BNiagaraHistoryImport) invoke(
                sync,
                "createImportIfMissing",
                new Class<?>[] {
                    BNiagaraHistoryDeviceExt.class,
                    BHistoryId.class,
                    BTimeTrigger.class
                },
                extension,
                historyId,
                manual);

        assertNotNull(created);
        assertTrue(created.getExecutionTime().getTriggerMode() instanceof BManualTriggerMode);
        assertTrue(created.getExecutionTime().equivalent(manual));
    }

    public void configuredCapacityAndFullPolicyAreAppliedToNewImports() {
        BRemoteHistorySync sync = new BRemoteHistorySync();
        BCapacity capacity = BCapacity.makeByRecordCount(100);
        BFullPolicy fullPolicy = BFullPolicy.roll;
        sync.setCapacity(capacity);
        sync.setFullPolicy(fullPolicy);

        BNiagaraHistoryImport created = (BNiagaraHistoryImport) invoke(
                sync,
                "createImportIfMissing",
                new Class<?>[] {
                    BNiagaraHistoryDeviceExt.class,
                    BHistoryId.class,
                    BTimeTrigger.class
                },
                new BNiagaraHistoryDeviceExt(),
                BHistoryId.make("device", "history"),
                new BTimeTrigger());

        assertNotNull(created);
        assertEquals(created.getConfigOverrides().get("capacity"), capacity);
        assertEquals(created.getConfigOverrides().get("fullPolicy"), fullPolicy);
        assertEquals(created.getConfigOverrides().getPropertiesArray().length, 2);
    }

    public void selectedImportExecutionTimeIsCopiedForTheRun() {
        BRemoteHistorySync sync = new BRemoteHistorySync();
        BTimeTrigger selected = new BTimeTrigger();
        sync.set("importExecutionTime", selected);

        BTimeTrigger snapshot = (BTimeTrigger) invoke(
                sync,
                "snapshotImportExecutionTime",
                new Class<?>[0]);

        assertNotSame(snapshot, selected);
        assertTrue(snapshot.equivalent(selected));
    }

    public void existingImportIsNotModifiedOrReplaced() {
        BNiagaraHistoryDeviceExt extension = new BNiagaraHistoryDeviceExt();
        BHistoryId historyId = BHistoryId.make("device", "history");
        BTimeTrigger existingTrigger = new BTimeTrigger();
        BNiagaraHistoryImport existing = new BNiagaraHistoryImport();
        existing.setHistoryId(historyId);
        existing.setExecutionTime(existingTrigger);
        extension.add("existing", existing);

        Object created = invoke(
                new BRemoteHistorySync(),
                "createImportIfMissing",
                new Class<?>[] {
                    BNiagaraHistoryDeviceExt.class,
                    BHistoryId.class,
                    BTimeTrigger.class
                },
                extension,
                historyId,
                new BTimeTrigger());

        assertNull(created);
        assertSame(extension.get("existing"), existing);
        assertSame(existing.getExecutionTime(), existingTrigger);
        assertEquals(extension.getDescriptors().length, 1);
    }

    public void eachNewImportReceivesAnIndependentTriggerCopy() {
        BTimeTrigger selected = new BTimeTrigger();

        BTimeTrigger first = (BTimeTrigger) invoke(
                null,
                "copyExecutionTime",
                new Class<?>[] { BTimeTrigger.class },
                selected);
        BTimeTrigger second = (BTimeTrigger) invoke(
                null,
                "copyExecutionTime",
                new Class<?>[] { BTimeTrigger.class },
                selected);

        assertNotSame(first, selected);
        assertNotSame(second, selected);
        assertNotSame(first, second);
        assertTrue(first.equivalent(selected));
        assertTrue(second.equivalent(selected));
    }

    public void missingTriggerCannotBeCopied() {
        Assert.expectThrows(
                IllegalStateException.class,
                () -> invoke(
                        null,
                        "copyExecutionTime",
                        new Class<?>[] { BTimeTrigger.class },
                        (Object) null));
    }

    public void snapshotRejectsAMissingImportSchedule() {
        BRemoteHistorySync sync = new BRemoteHistorySync() {
            @Override
            public BTimeTrigger getImportExecutionTime() {
                return null;
            }
        };

        Assert.expectThrows(
                IllegalStateException.class,
                () -> invoke(sync, "snapshotImportExecutionTime", new Class<?>[0]));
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

    private static class RecordingHistoryImport extends BNiagaraHistoryImport {
        private Action invokedAction;
        private Context invokedContext;

        @Override
        protected IFuture postExecute(Action action, BValue argument, Context context) {
            invokedAction = action;
            invokedContext = context;
            return null;
        }
    }

//region /*+ ------------ BEGIN BAJA AUTO GENERATED CODE ------------ +*/
//@formatter:off
/*@ $test.com.edisonnextspain.supervisormanager.history.BRemoteHistoryScheduleTest(2979906276)1.0$ @*/
/* Generated Tue Dec 01 11:17:05 CET 2026 by Slot-o-Matic (c) Tridium, Inc. 2012-2026 */

  //region Type

  @Override
  public Type getType() { return TYPE; }
  public static final Type TYPE = Sys.loadType(BRemoteHistoryScheduleTest.class);

  //endregion Type

//@formatter:on
//endregion /*+ ------------ END BAJA AUTO GENERATED CODE -------------- +*/
}
