# AndroidJUnitRunner calls this shared dependency at runtime. Keep it in the optimized target
# so release instrumentation can run against the exact distributable APK.
-keep class androidx.tracing.** { *; }
