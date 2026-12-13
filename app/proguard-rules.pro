# BreathFlow release rules. The app is a single-activity Compose app with no
# reflection, no serialization, and no JNI, so the default optimize rules are
# sufficient. Keep the application entry point explicit for safety.
-keep class com.breathflow.app.MainActivity { *; }
