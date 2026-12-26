# Strip low-level debug logs in Wear OS release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
