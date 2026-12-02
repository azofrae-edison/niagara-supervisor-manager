# ProGuard configuration for supervisormanager-rt.
# The build task must supply input, output, Java and Niagara library jars.

-dontshrink
-dontoptimize
-keepattributes Signature,InnerClasses,EnclosingMethod,Exceptions,*Annotation*,SourceFile,LineNumberTable
-adaptresourcefilecontents **.xml

# Niagara resolves component classes and their slots and actions by name.
-keep class com.edisonnextspain.supervisormanager.B* { public *; protected *; }
-keep class com.edisonnextspain.supervisormanager.**.B* { public *; protected *; }

-keep class com.edisonnextspain.pointprovisioner.lic.LicenseGuard { public *; }
-keep class com.edisonnextspain.pointprovisioner.lic.LicenseGuard$LicenseRequiredException { public *; }
-keep interface com.edisonnextspain.pointprovisioner.lic.LicenseGuard$LicenseValidationOverride { *; }

-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}
