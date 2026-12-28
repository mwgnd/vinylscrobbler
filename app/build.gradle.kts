import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

val secrets = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) load(file.inputStream())
}
fun secret(name: String): String = secrets.getProperty(name, "").orEmpty()

// Release signing. keystore.properties and the .jks live outside version control (see .gitignore);
// when they are absent the release build simply stays unsigned instead of failing the whole build.
val keystoreProps = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) load(file.inputStream())
}
val hasReleaseKeystore = keystoreProps.getProperty("storeFile").isNullOrBlank().not() &&
    rootProject.file(keystoreProps.getProperty("storeFile", "")).exists()

android {
    namespace = "dev.lsy.vinylscrobbler"
    compileSdk = 36

    defaultConfig {
        applicationId = "dev.lsy.vinylscrobbler"
        minSdk = 26
        targetSdk = 36
        versionCode = 4
        versionName = "1.2.0"

        vectorDrawables { useSupportLibrary = true }

        buildConfigField("String", "DISCOGS_CONSUMER_KEY", "\"${secret("discogs.consumerKey")}\"")
        buildConfigField("String", "DISCOGS_CONSUMER_SECRET", "\"${secret("discogs.consumerSecret")}\"")
        buildConfigField("String", "LASTFM_API_KEY", "\"${secret("lastfm.apiKey")}\"")
        buildConfigField("String", "LASTFM_API_SECRET", "\"${secret("lastfm.apiSecret")}\"")
        buildConfigField("Boolean", "PREVIEW_PAYWALL", secret("previewPaywall").ifBlank { "false" })
    }

    signingConfigs {
        if (hasReleaseKeystore) {
            create("release") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        // Debug builds count into a database of their own, so trying things out never ends up in the numbers.
        debug {
            buildConfigField("String", "STATS_URL", "\"${secret("stats.testUrl")}\"")
            buildConfigField("String", "STATS_TOKEN", "\"${secret("stats.testToken")}\"")
        }
        release {
            buildConfigField("String", "STATS_URL", "\"${secret("stats.url")}\"")
            buildConfigField("String", "STATS_TOKEN", "\"${secret("stats.token")}\"")
            // R8 also obfuscates the API secrets that BuildConfig bakes into the binary.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (hasReleaseKeystore) signingConfig = signingConfigs.getByName("release")
        }
    }

    // View models need a Context to be constructed, not to work: let the Android stubs answer null.
    testOptions { unitTests.isReturnDefaultValues = true }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions { jvmTarget = "17" }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" }
    }
}

// Room schema history — commit app/schemas/ so future migrations can be validated against it.
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    debugImplementation(libs.androidx.ui.tooling)

    implementation(libs.androidx.navigation.compose)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)

    implementation(libs.coil.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.billing.ktx)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    // Runs the Room migrations on the JVM, against the schemas exported to app/schemas.
    testImplementation(libs.sqlite.jdbc)
}
