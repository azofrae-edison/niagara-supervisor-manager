package com.edisonnextspain.supervisormanager;

import javax.baja.nre.annotations.NiagaraType;
import javax.baja.sys.Type;
import javax.baja.sys.BAbstractService;
import javax.baja.sys.Sys;

@NiagaraType
public class BSupervisorManager  extends BAbstractService {
//region /*+ ------------ BEGIN BAJA AUTO GENERATED CODE ------------ +*/
//@formatter:off
/*@ $com.edisonnextspain.supervisormanager.BSupervisorManager(2979906276)1.0$ @*/
/* Generated Fri Nov 20 11:31:45 CET 2026 by Slot-o-Matic (c) Tridium, Inc. 2012-2026 */

  //region Type

  @Override
  public Type getType() { return TYPE; }
  public static final Type TYPE = Sys.loadType(BSupervisorManager.class);

  //endregion Type

//@formatter:on
//endregion /*+ ------------ END BAJA AUTO GENERATED CODE -------------- +*/

  @Override
  public Type[] getServiceTypes() {
    return new Type[] { TYPE };
  }
}
