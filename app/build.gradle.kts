import java.time.LocalDate
import java.time.ZoneId

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Set by the GitHub build when the signing secrets exist. See the README.
val signingKeystore: String? = System.getenv("APP_KEYSTORE")

android {
    namespace = "com.ffx271.italiancards"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.ffx271.italiancards"
        minSdk = 26
        targetSdk = 35
        // The GitHub build number, so each new build counts as an update.
        val build = System.getenv("GITHUB_RUN_NUMBER") ?: "1"
        versionCode = build.toInt()
        // Set by the workflow from version.txt; see the "Work out the version" step.
        versionName = System.getenv("VERSION_NAME") ?: "dev"
        // ISO 8601 date shown in About. A fixed zone stops evening builds showing tomorrow's UTC date.
        buildConfigField("String", "BUILD_DATE", "\"${LocalDate.now(ZoneId.of("America/New_York"))}\"")
    }
    signingConfigs {
        if (signingKeystore != null) {
            create("personal") {
                storeFile = file(signingKeystore)
                storePassword = System.getenv("APP_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("APP_KEY_ALIAS")
                keyPassword = System.getenv("APP_KEYSTORE_PASSWORD")
            }
        }
    }
    buildTypes {
        release {
            // Without the secrets, fall back to a throwaway debug key so the build still works.
            signingConfig = signingConfigs.getByName(if (signingKeystore != null) "personal" else "debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            it.maxHeapSize = "2g"
            it.testLogging.exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
            it.systemProperty("roborazzi.test.record", "true")
            it.systemProperty("robolectric.graphicsMode", "NATIVE")
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.15.0")

    testImplementation(composeBom)
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.39.0")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.39.0")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
