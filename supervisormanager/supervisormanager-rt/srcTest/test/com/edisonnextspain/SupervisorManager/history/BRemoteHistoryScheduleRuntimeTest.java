package test.com.edisonnextspain.supervisormanager.history;

import static org.testng.Assert.assertNotSame;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertSame;
import static org.testng.Assert.assertTrue;

import com.edisonnextspain.supervisormanager.history.BRemoteHistorySync;
import com.tridium.nd.history.BNiagaraHistoryImport;
import javax.baja.control.trigger.BTimeTrigger;
import javax.baja.nre.annotations.NiagaraType;
import javax.baja.sys.Sys;
import javax.baja.sys.Type;
import javax.baja.test.BTestNg;
import org.testng.annotations.Test;

@NiagaraType
@Test(groups = { "ci" })
public class BRemoteHistoryScheduleRuntimeTest extends BTestNg {
    public void defaultUnconfiguredTriggersAreNotSharedBetweenComponents() {
        BRemoteHistorySync first = new BRemoteHistorySync();
        BRemoteHistorySync second = new BRemoteHistorySync();

        assertNotSame(first.getImportExecutionTime(), second.getImportExecutionTime());
    }

    public void triggerCanBeCopiedOntoAnImportWithoutReparentingTheSelection() {
    BRemoteHistorySync sync = new BRemoteHistorySync();
        BTimeTrigger selected = new BTimeTrigger();
        sync.set("importExecutionTime", selected);

        BTimeTrigger copy = (BTimeTrigger) selected.newCopy();
        BNiagaraHistoryImport imported = new BNiagaraHistoryImport();
        imported.setExecutionTime(copy);

        assertNotSame(copy, selected);
        assertTrue(copy.equivalent(selected));
        assertSame(selected.getParent(), sync);
        assertSame(copy.getParent(), imported);
    }

    public void newImportAcceptsExecutionTriggerConfiguration() {
        BNiagaraHistoryImport imported = new BNiagaraHistoryImport();
        BTimeTrigger trigger = new BTimeTrigger();

        imported.setExecutionTime(trigger);

        assertSame(imported.getExecutionTime(), trigger);
        assertSame(trigger.getParent(), imported);
        assertNull(imported.getParent());
    }

//region /*+ ------------ BEGIN BAJA AUTO GENERATED CODE ------------ +*/
//@formatter:off
/*@ $test.com.edisonnextspain.supervisormanager.history.BRemoteHistoryScheduleRuntimeTest(2979906276)1.0$ @*/
/* Generated Tue Dec 01 11:17:05 CET 2026 by Slot-o-Matic (c) Tridium, Inc. 2012-2026 */

  //region Type

  @Override
  public Type getType() { return TYPE; }
  public static final Type TYPE = Sys.loadType(BRemoteHistoryScheduleRuntimeTest.class);

  //endregion Type

//@formatter:on
//endregion /*+ ------------ END BAJA AUTO GENERATED CODE -------------- +*/
}
