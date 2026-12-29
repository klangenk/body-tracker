# Room
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Vico
-keep class com.patrykandpatrick.vico.** { *; }
