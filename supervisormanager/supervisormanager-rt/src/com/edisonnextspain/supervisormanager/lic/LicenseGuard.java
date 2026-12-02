package com.edisonnextspain.pointprovisioner.lic;

import javax.baja.sys.Action;
import javax.baja.sys.BBoolean;
import javax.baja.sys.BComponent;
import javax.baja.sys.BString;
import javax.baja.sys.BValue;
import javax.baja.sys.Property;
import javax.baja.sys.Sys;
import javax.baja.sys.Type;
import java.util.logging.Logger;

/**
 * Global singleton that resolves the license validity state from an external
 * CheckLicense service present in the station.
 *
 * All module components must check this guard before performing any protected
 * operation.
 */
public final class LicenseGuard
{
    private static final Logger log =
        Logger.getLogger(LicenseGuard.class.getName());

    private static final LicenseGuard INSTANCE = new LicenseGuard();

    /**
     * Optional test-only override.
     *
     * It is null during normal production execution. Tests can install an
     * implementation to simulate a licensed or unlicensed station without
     * requiring the external licenseChecker module.
     */
    private volatile LicenseValidationOverride validationOverride;

    private volatile BComponent serviceOverrideForTesting;

    private volatile Type licenseType;

    private LicenseGuard()
    {
    }

    public static LicenseGuard getInstance()
    {
        return INSTANCE;
    }

    /**
     * Test seam used when the external licenseChecker module is not available
     * in the Niagara test runtime.
     *
     * Production code must not install an override.
     */
    public interface LicenseValidationOverride
    {
        boolean isValid();
    }

    /**
     * Installs a test-only license validation override.
     *
     * Passing null restores normal production license resolution.
     *
     * @param override validation implementation used by tests
     */
    void setValidationOverrideForTesting(
        LicenseValidationOverride override)
    {
        validationOverride = override;
    }

    /**
     * Clears the test override and restores external service resolution.
     *
     * Tests must call this during teardown to prevent state leaking between
     * test classes because LicenseGuard is a singleton.
     */
    void clearValidationOverrideForTesting()
    {
        validationOverride = null;
    }

    void setServiceOverrideForTesting(BComponent service)
    {
        serviceOverrideForTesting = service;
    }

    void clearServiceOverrideForTesting()
    {
        serviceOverrideForTesting = null;
    }

    /**
     * Clears any cached external license type.
     *
     * This is useful for tests that change the available module or service
     * configuration between executions.
     */
    void clearCachedLicenseTypeForTesting()
    {
        licenseType = null;
    }

    /**
     * Returns true only if the external CheckLicense service reports a valid
     * license and this module is authorized.
     *
     * If a test override is explicitly installed, the override is used instead
     * of resolving the external Niagara service.
     */
    public boolean isValid()
    {
        LicenseValidationOverride override = validationOverride;

        if (override != null)
        {
            try
            {
                return override.isValid();
            }
            catch (RuntimeException e)
            {
                log.severe(
                    "[LicenseGuard] Test validation override failed: "
                        + safeMessage(e)
                );
                return false;
            }
        }

        BComponent service = resolveLicenseService();

        if (service == null)
        {
            log.warning(
                "[LicenseGuard] CheckLicense service not found in station"
            );
            return false;
        }

        try
        {
            Property validProperty =
                (Property) service.getSlot("isValid");

            if (validProperty == null)
            {
                log.warning(
                    "[LicenseGuard] isValid property not found."
                );
                return false;
            }

            if (!service.getBoolean(validProperty))
            {
                return false;
            }

            Action checkAction =
                service.getAction("isFeatureAuthorized");

            if (checkAction == null)
            {
                log.warning(
                    "[LicenseGuard] isFeatureAuthorized action not found."
                );
                return false;
            }

            BValue result = service.invoke(
                checkAction,
                BString.make("supervisorManager"),
                null
            );

            if (!(result instanceof BBoolean))
            {
                log.warning(
                    "[LicenseGuard] isFeatureAuthorized returned an "
                        + "unexpected result type: "
                        + (result == null
                            ? "null"
                            : result.getClass().getName())
                );
                return false;
            }

            return ((BBoolean) result).getBoolean();
        }
        catch (Exception e)
        {
            log.severe(
                "[LicenseGuard] Error verifying module authorization: "
                    + safeMessage(e)
            );
            return false;
        }
    }

    /**
     * Throws a dedicated exception when no valid license is available.
     */
    public void requireValidLicense()
    {
        if (!isValid())
        {
            throw new LicenseRequiredException(
                "Supervisor Manager: A valid license is required to use this "
                    + "module. Ensure a CheckLicense service is present in "
                    + "the station with a valid license."
            );
        }
    }

    /**
     * Resolves the external CheckLicense service from the station.
     */
    private BComponent resolveLicenseService()
    {
        BComponent override = serviceOverrideForTesting;

        if (override != null)
        {
            return override;
        }

        try
        {
            Type type = getLicenseType();

            if (type == null)
            {
                return null;
            }

            return (BComponent) Sys.getService(type);
        }
        catch (Exception e)
        {
            log.warning(
                "[LicenseGuard] Error resolving CheckLicense service: "
                    + safeMessage(e)
            );
            return null;
        }
    }

    /**
     * Lazily resolves the external CheckLicense type.
     */
    private Type getLicenseType()
    {
        Type cached = licenseType;

        if (cached != null)
        {
            return cached;
        }

        try
        {
            cached = Sys.getType("licenseChecker:CheckLicense");
            licenseType = cached;
            return cached;
        }
        catch (Exception e)
        {
            log.warning(
                "[LicenseGuard] Cannot resolve CheckLicense type: "
                    + safeMessage(e)
            );
            return null;
        }
    }

    private String safeMessage(Throwable failure)
    {
        if (failure == null)
        {
            return "Unknown error";
        }

        String message = failure.getMessage();

        return message == null || message.trim().isEmpty()
            ? failure.getClass().getName()
            : message;
    }

    /**
     * Dedicated exception for license enforcement so callers can distinguish
     * license failures from other security failures.
     */
    public static class LicenseRequiredException
        extends SecurityException
    {
        public LicenseRequiredException(String message)
        {
            super(message);
        }
    }
}