-dontwarn com.google.android.gms.common.annotation.NoNullnessRewrite

# kotlinx-datetime 0.9.0 JvmTimeZone.toString() references JDK-only ZoneRulesProvider (absent on Android).
-dontwarn java.time.zone.ZoneRulesProvider
