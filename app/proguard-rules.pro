# Keep multiplayer, updater, and SVG renderer classes
-keep class com.jeysi.chess.multiplayer.** { *; }
-keep class com.jeysi.chess.updater.** { *; }
-keep class com.caverock.androidsvg.** { *; }
-dontwarn com.caverock.androidsvg.**

# Keep enum names & values() / valueOf() used in SharedPreferences and JSON persistence
-keepclassmembers enum com.jeysi.chess.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
