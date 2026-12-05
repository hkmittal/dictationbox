import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("kotlin-kapt")
    id("com.google.gms.google-services")
}

// google-services.json lives in src/play/ only; the github flavor has no Firebase.
googleServices {
    missingGoogleServicesStrategy = com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy.IGNORE
}

// Load keys from local.properties
val localProps = Properties().also { props ->
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { props.load(it) }
}

// Version comes from git: versionName from the latest tag (v1.0.0 -> 1.0.0, or 1.0.0-3-gabc123
// when commits follow the tag); versionCode from the commit count. Falls back outside a git checkout.
fun git(vararg args: String): String? = try {
    val p = ProcessBuilder("git", *args).directory(rootProject.projectDir).redirectErrorStream(true).start()
    p.inputStream.bufferedReader().readText().trim().takeIf { p.waitFor() == 0 && it.isNotEmpty() }
} catch (e: Exception) { null }

val gitVersionName = git("describe", "--tags", "--match", "v[0-9]*", "--exclude", "*-play", "--dirty")?.removePrefix("v") ?: "1.0.0"
val gitVersionCode = git("rev-list", "--count", "HEAD")?.toIntOrNull() ?: 1

// GitHub APKs have their own signing key, described by a properties file kept outside the repo
// (storeFile, storePassword, keyAlias, keyPassword). GITHUB_SIGNING_FILE in local.properties moves it.
val githubSigning: Properties? = file(
    localProps.getProperty("GITHUB_SIGNING_FILE")
        ?: "${System.getProperty("user.home")}/keys/dictationbox-github.properties"
).takeIf { it.exists() }?.let { f -> Properties().apply { f.inputStream().use { load(it) } } }

android {
    namespace = "com.dictationbox.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.dictationbox.app"
        minSdk = 26
        targetSdk = 36
        versionCode = gitVersionCode
        versionName = gitVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }

        // Pro (paywall, sign-in) is hidden until managed cloud + purchases are wired up.
        buildConfigField("boolean", "SHOW_PRO", "false")
        buildConfigField("boolean", "SUPPORTS_AUTO_PASTE", "false")
    }

    // Release signing: set RELEASE_STORE_FILE / RELEASE_STORE_PASSWORD / RELEASE_KEY_ALIAS /
    // RELEASE_KEY_PASSWORD in local.properties. Without them, release stays unsigned.
    // For on-device testing of a release build only: ./gradlew assembleRelease -PsignReleaseWithDebug
    // (Play rejects debug-signed uploads, so this can't leak into a real release.)
    val releaseStoreFile = localProps.getProperty("RELEASE_STORE_FILE")
    signingConfigs {
        if (githubSigning != null) {
            create("github") {
                storeFile = file(githubSigning.getProperty("storeFile"))
                storePassword = githubSigning.getProperty("storePassword")
                keyAlias = githubSigning.getProperty("keyAlias")
                keyPassword = githubSigning.getProperty("keyPassword")
            }
        }
        if (releaseStoreFile != null) {
            create("release") {
                storeFile = file(releaseStoreFile)
                storePassword = localProps.getProperty("RELEASE_STORE_PASSWORD")
                keyAlias = localProps.getProperty("RELEASE_KEY_ALIAS")
                keyPassword = localProps.getProperty("RELEASE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            if (releaseStoreFile != null) signingConfig = signingConfigs.getByName("release")
            else if (project.hasProperty("signReleaseWithDebug")) signingConfig = signingConfigs.getByName("debug")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    // Two builds from one codebase:
    //  play   - Play Store. Clipboard only (no accessibility service); Google sign-in and purchases live here.
    //  github - GitHub releases. Bring your own key, optional auto-paste via accessibility, no Google services.
    flavorDimensions += "distribution"
    productFlavors {
        create("play") {
            dimension = "distribution"
            // Purchases exist only in this flavor, so the key never reaches the github APK.
            buildConfigField("String", "REVENUECAT_API_KEY",
                "\"${localProps.getProperty("REVENUECAT_API_KEY", "")}\""
            )
        }
        create("github") {
            dimension = "distribution"
            applicationIdSuffix = ".github"
            versionNameSuffix = "-github"
            buildConfigField("boolean", "SUPPORTS_AUTO_PASTE", "true")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
    kotlinOptions {
        jvmTarget = "1.8"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.8"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

// The github release is signed with its own key, replacing whatever the release build type set.
// -PsignReleaseWithDebug still wins, so a test build can update an app installed with the debug key.
androidComponents {
    onVariants(selector().withName("githubRelease")) { variant ->
        if (githubSigning != null && !project.hasProperty("signReleaseWithDebug")) {
            variant.signingConfig.setConfig(android.signingConfigs.getByName("github"))
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")
    implementation("androidx.lifecycle:lifecycle-service:2.7.0")
    implementation("androidx.activity:activity-compose:1.8.2")

    // Jetpack Compose
    implementation(platform("androidx.compose:compose-bom:2024.02.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    // SavedState for LifecycleService + ComposeView overlay
    implementation("androidx.savedstate:savedstate-ktx:1.2.1")

    // DataStore Preferences
    implementation("androidx.datastore:datastore-preferences:1.0.0")

    // Security Crypto for EncryptedSharedPreferences
    implementation("androidx.security:security-crypto:1.1.0-alpha06")

    // OkHttp for resumable/streaming model download with byte progress
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    // ViewModel Compose
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")

    // Room Database
    val roomVersion = "2.6.1"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    kapt("androidx.room:room-compiler:$roomVersion")

    // ── play flavor only: Google services and purchases ───────────────────
    // Firebase BOM (manages all Firebase library versions together)
    "playImplementation"(platform("com.google.firebase:firebase-bom:33.5.1"))
    "playImplementation"("com.google.firebase:firebase-auth-ktx")

    // Google Sign-In (for Firebase Auth)
    "playImplementation"("com.google.android.gms:play-services-auth:21.2.0")

    // RevenueCat — subscription & billing management
    "playImplementation"("com.revenuecat.purchases:purchases:7.12.0")
    "playImplementation"("com.revenuecat.purchases:purchases-ui:7.12.0")

    // Google Play Billing (RevenueCat wraps this, but explicit dep helps Gradle)
    "playImplementation"("com.android.billingclient:billing-ktx:7.0.0")

    // Testing
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.02.00"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
