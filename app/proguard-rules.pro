# ==============================================================================
# Mi Colección — Reglas R8 / ProGuard agresivas y seguras para tamaño mínimo
# ==============================================================================

# Habilitar modificación de visibilidad para que R8 fusione/elimine mejor
-allowaccessmodification

# Conservar atributos mínimos para anotaciones, genéricos y trazas legibles
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Puntos de entrada declarados en AndroidManifest (sin bloquear métodos internos)
-keep class com.example.MiColeccionApp { public <init>(); }
-keep class com.example.MainActivity { public <init>(); }
-keep class androidx.core.content.FileProvider { public <init>(); }

# Room (las clases *_Impl generadas por KSP y las consumer rules de Room cubren DAO/Entity)
-keep class * extends androidx.room.RoomDatabase { public <init>(); }
-keep class com.example.data.local.**_Impl { public <init>(); }

# Google Play Services Identity AuthorizationClient (SafeParcelable / reflection)
-keep class com.google.android.gms.auth.api.identity.** { *; }

# Suprimir advertencias benignas de dependencias opcionales no empaquetadas
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
-dontwarn org.bouncycastle.**
-dontwarn androidx.biometric.**
-dontwarn coil.**

# Eliminar logs verbosos, debug e info en builds release (mantener w/e para diagnósticos)
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
