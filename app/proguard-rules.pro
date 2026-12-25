# Cave Runner - Regles ProGuard / R8 per reduir la mida de l'APK

-optimizationpasses 5
-allowaccessmodification

# Elimina logs de depuració en release
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
    public static int i(...);
}
