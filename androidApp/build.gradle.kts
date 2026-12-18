import java.util.Properties

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.google.services)
    alias(libs.plugins.ktlint)
}

tasks.named("check") {
    dependsOn("ktlintCheck")
}

val localPropertiesFile = rootProject.file("local.properties")
val localProperties = Properties()
if (localPropertiesFile.exists()) {
    localPropertiesFile.inputStream().use(localProperties::load)
}

fun getSigningProperty(key: String): String? = System.getenv(key)
    ?: project.findProperty(key)?.toString()
    ?: localProperties.getProperty(key)

val resolvedVersionCode = rootProject.extra["clubsrating.androidVersionCode"] as Int
val resolvedVersionName = rootProject.extra["clubsrating.androidVersionName"] as String
val androidApplicationId = "com.safakcelik.ctrapp"

android {
    namespace = "com.safakcelik.clubsrating"
    compileSdk {
        version = release(libs.versions.android.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        applicationId = androidApplicationId
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = resolvedVersionCode
        versionName = resolvedVersionName
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            excludes.add("/META-INF/AL2.0")
            excludes.add("/META-INF/LGPL2.1")
        }
    }

    signingConfigs {
        create("release") {
            storeFile = file(System.getProperty("user.home") + "/ofcapp.keystore")
            storePassword = getSigningProperty("SIGNING_STORE_PASSWORD")
            keyAlias = getSigningProperty("SIGNING_KEY_ALIAS")
            keyPassword = getSigningProperty("SIGNING_KEY_PASSWORD")

            if (storePassword == null || keyAlias == null || keyPassword == null) {
                println(
                    "⚠️  Signing-Konfiguration unvollständig. Bitte setzen Sie SIGNING_STORE_PASSWORD, SIGNING_KEY_ALIAS und SIGNING_KEY_PASSWORD in local.properties oder als Umgebungsvariablen.",
                )
                storePassword = "dummy"
                keyAlias = "dummy"
                keyPassword = "dummy"
            }
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            val hasSigningCredentials = getSigningProperty("SIGNING_STORE_PASSWORD") != null
            if (hasSigningCredentials) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        // Installs next to the real app and talks to the Firebase project ofcapp-debug.
        create("staging") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".test"
            matchingFallbacks += "debug"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(projects.shared)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services)
    implementation(libs.googleid)
    implementation(libs.compose.uiToolingPreview)
    implementation(libs.firebaseMessagingAndroid)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.appcheck.playintegrity)
    debugImplementation(libs.firebase.appcheck.debug)
    "stagingImplementation"(libs.firebase.appcheck.debug)
    implementation(libs.koin.android)
    implementation(libs.kotlinx.coroutines.core)
    debugImplementation(libs.compose.uiTooling)
}
