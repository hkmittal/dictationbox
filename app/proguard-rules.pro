# Proguard / R8 rules for DictationBox.
# Most libraries (Room, OkHttp, Firebase, RevenueCat, DataStore, Compose) ship their own consumer rules.

# Tink (used by androidx.security EncryptedSharedPreferences) references compile-only annotations.
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**

# Keep readable stack traces in Play Console crash reports.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
