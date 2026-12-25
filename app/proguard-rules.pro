# Keep manifest-declared components intact in release builds
-keep class com.shawon.focuslock.FocusLockApp { *; }
-keep class com.shawon.focuslock.MainActivity { *; }
-keep class com.shawon.focuslock.features.session.BlockScreenActivity { *; }
-keep class com.shawon.focuslock.services.FocusForegroundService { *; }
-keep class com.shawon.focuslock.blocking.FocusAccessibilityService { *; }
-keep class com.shawon.focuslock.scheduler.alarms.BootReceiver { *; }
-keep class com.shawon.focuslock.scheduler.alarms.RoutineAlarmReceiver { *; }
-keep class com.shawon.focuslock.scheduler.alarms.SessionWatchdogReceiver { *; }
-keep class com.shawon.focuslock.admin.FocusDeviceAdminReceiver { *; }
-keep class com.shawon.focuslock.services.FocusTileService { *; }
-keep class com.shawon.focuslock.widgets.FocusWidgetProvider { *; }

-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
