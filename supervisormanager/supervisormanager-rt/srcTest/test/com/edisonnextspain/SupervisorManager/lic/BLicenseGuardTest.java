package test.com.edisonnextspain.supervisormanager.lic;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertSame;
import static org.testng.Assert.assertTrue;

import com.edisonnextspain.pointprovisioner.lic.LicenseGuard;
import com.edisonnextspain.supervisormanager.BSupervisorManager;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import javax.baja.sys.BBoolean;
import javax.baja.sys.BComponent;
import javax.baja.nre.annotations.NiagaraType;
import javax.baja.sys.Type;
import javax.baja.sys.Sys;
import javax.baja.sys.Type;
import javax.baja.test.BTestNg;
import org.testng.Assert;
import org.testng.annotations.Test;

@NiagaraType
@Test(groups = { "ci" })
public class BLicenseGuardTest extends BTestNg {
    public void validationOverrideControlsLicenseResult() throws Exception {
        LicenseGuard guard = LicenseGuard.getInstance();
        try {
            setValidationOverride(guard, () -> true);
            assertTrue(guard.isValid());

            setValidationOverride(guard, () -> false);
            assertFalse(guard.isValid());
        } finally {
            clearValidationOverride(guard);
        }
    }

    public void throwingValidationOverrideFailsClosed() throws Exception {
        LicenseGuard guard = LicenseGuard.getInstance();
        try {
            setValidationOverride(guard, () -> {
                throw new IllegalStateException();
            });

            assertFalse(guard.isValid());
        } finally {
            clearValidationOverride(guard);
        }
    }

    public void requireValidLicenseAllowsValidOverrideAndRejectsInvalidOverride() throws Exception {
        LicenseGuard guard = LicenseGuard.getInstance();
        try {
            setValidationOverride(guard, () -> true);
            guard.requireValidLicense();

            setValidationOverride(guard, () -> false);
            Assert.expectThrows(
                    LicenseGuard.LicenseRequiredException.class,
                    guard::requireValidLicense);
        } finally {
            clearValidationOverride(guard);
        }
    }

    public void missingExternalServiceFailsClosed() {
        LicenseGuard guard = LicenseGuard.getInstance();
        clearValidationOverride(guard);
        clearServiceOverride(guard);
        clearCachedLicenseType(guard);

        try {
            assertFalse(guard.isValid());
            Assert.expectThrows(
                    LicenseGuard.LicenseRequiredException.class,
                    guard::requireValidLicense);
        } finally {
            clearValidationOverride(guard);
            clearServiceOverride(guard);
            clearCachedLicenseType(guard);
        }
    }

    public void serviceResolutionChecksValidityPropertyAndAuthorizationAction() throws Exception {
        LicenseGuard guard = LicenseGuard.getInstance();
        BComponent service = new BComponent();
        clearValidationOverride(guard);
        setServiceOverride(guard, service);

        try {
            assertFalse(guard.isValid());

            service.add("isValid", BBoolean.make(false));
            assertFalse(guard.isValid());

            service.set("isValid", BBoolean.make(true));
            assertFalse(guard.isValid());
        } finally {
            clearServiceOverride(guard);
        }
    }

    public void cachedLicenseTypeIsReusedUntilCleared() throws Exception {
        LicenseGuard guard = LicenseGuard.getInstance();
        Field cachedType = LicenseGuard.class.getDeclaredField("licenseType");
        cachedType.setAccessible(true);
        Type expected = BSupervisorManager.TYPE;
        cachedType.set(guard, expected);

        try {
            assertSame(invoke(guard, "getLicenseType"), expected);
        } finally {
            clearCachedLicenseType(guard);
        }
    }

    private static void setValidationOverride(
            LicenseGuard guard,
            LicenseGuard.LicenseValidationOverride override) throws Exception {
        invoke(guard, "setValidationOverrideForTesting",
                new Class<?>[] { LicenseGuard.LicenseValidationOverride.class }, override);
    }

    private static void clearValidationOverride(LicenseGuard guard) {
        invokeUnchecked(guard, "clearValidationOverrideForTesting");
    }

    private static void setServiceOverride(LicenseGuard guard, BComponent service)
            throws Exception {
        invoke(guard, "setServiceOverrideForTesting",
                new Class<?>[] { BComponent.class }, service);
    }

    private static void clearServiceOverride(LicenseGuard guard) {
        invokeUnchecked(guard, "clearServiceOverrideForTesting");
    }

    private static void clearCachedLicenseType(LicenseGuard guard) {
        invokeUnchecked(guard, "clearCachedLicenseTypeForTesting");
    }

    private static void invokeUnchecked(LicenseGuard guard, String name) {
        try {
            invoke(guard, name, new Class<?>[0]);
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    private static void invoke(
            LicenseGuard guard,
            String name,
            Class<?>[] parameterTypes,
            Object... arguments) throws Exception {
        Method method = LicenseGuard.class.getDeclaredMethod(name, parameterTypes);
        method.setAccessible(true);
        method.invoke(guard, arguments);
    }

    public void safeFailureTextHandlesMissingBlankAndUsefulMessages() throws Exception {
        LicenseGuard guard = LicenseGuard.getInstance();

        assertEquals(invokeSafeMessage(guard, null), "Unknown error");
        assertEquals(
                invokeSafeMessage(guard, new IllegalArgumentException("  ")),
                IllegalArgumentException.class.getName());
        assertEquals(invokeSafeMessage(guard, new IllegalArgumentException("details")), "details");
    }

    private static String invokeSafeMessage(LicenseGuard guard, Throwable failure)
            throws Exception {
        Method method = LicenseGuard.class.getDeclaredMethod("safeMessage", Throwable.class);
        method.setAccessible(true);
        return (String) method.invoke(guard, failure);
    }

    private static Type invoke(LicenseGuard guard, String name) throws Exception {
        Method method = LicenseGuard.class.getDeclaredMethod(name);
        method.setAccessible(true);
        return (Type) method.invoke(guard);
    }

//region /*+ ------------ BEGIN BAJA AUTO GENERATED CODE ------------ +*/
//@formatter:off
/*@ $test.com.edisonnextspain.supervisormanager.lic.BLicenseGuardTest(2979906276)1.0$ @*/
/* Generated Tue Dec 01 16:00:00 CET 2026 by Slot-o-Matic (c) Tridium, Inc. 2012-2026 */

  //region Type

  @Override
  public Type getType() { return TYPE; }
  public static final Type TYPE = Sys.loadType(BLicenseGuardTest.class);

  //endregion Type

//@formatter:on
//endregion /*+ ------------ END BAJA AUTO GENERATED CODE -------------- +*/
}
