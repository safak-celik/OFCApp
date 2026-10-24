import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

val versionPropertiesFile = rootProject.file("version.properties")
val versionProperties = Properties()
val iosProjectFile = rootProject.file("iosApp/iosApp.xcodeproj/project.pbxproj")

if (versionPropertiesFile.exists()) {
    versionPropertiesFile.inputStream().use { input -> versionProperties.load(input) }
}

// local.properties explizit laden (wird von Gradle nicht automatisch als Projekt-Properties eingelesen)
val localPropertiesFile = rootProject.file("local.properties")
val localProperties = Properties()
if (localPropertiesFile.exists()) {
    localPropertiesFile.inputStream().use { input -> localProperties.load(input) }
}

fun getSigningProperty(key: String): String? = System.getenv(key)
    ?: project.findProperty(key)?.toString()
    ?: localProperties.getProperty(key)

val defaultVersionCode = versionProperties.getProperty("ANDROID_VERSION_CODE")?.toIntOrNull() ?: 2
val defaultVersionName = versionProperties.getProperty("ANDROID_VERSION_NAME") ?: "1.0.1"
val explicitVersionCode = project.findProperty("ANDROID_VERSION_CODE")?.toString()?.toIntOrNull()
val explicitVersionName = project.findProperty("ANDROID_VERSION_NAME")?.toString()
val autoIncrementVersion = project.findProperty("AUTO_INCREMENT_VERSION")?.toString()?.toBoolean() ?: true
val isReleaseTaskRequested =
    gradle.startParameter.taskNames.any { taskName ->
        taskName.contains("bundleRelease") || taskName.contains("assembleRelease")
    }

val resolvedVersionCode =
    when {
        explicitVersionCode != null -> explicitVersionCode
        isReleaseTaskRequested && autoIncrementVersion -> defaultVersionCode + 1
        else -> defaultVersionCode
    }

val resolvedVersionName = explicitVersionName ?: defaultVersionName
val androidPackageName = "com.safakcelik.ctrapp"
val generatedAppVersionFile = rootProject.file("composeApp/src/commonMain/kotlin/com/example/ofcapp/config/AppVersionValues.kt")

fun escapeKotlinString(value: String): String = value.replace("\\", "\\\\").replace("\"", "\\\"")

val androidVersionNameForDisplay = versionProperties.getProperty("ANDROID_VERSION_NAME") ?: resolvedVersionName
val iosVersionNameForDisplay =
    iosProjectFile
        .takeIf { it.exists() }
        ?.readText()
        ?.let { content ->
            Regex("""MARKETING_VERSION\s*=\s*([^;]+);""")
                .find(content)
                ?.groupValues
                ?.getOrNull(1)
                ?.trim()
                ?.trim('"')
        }
        ?: resolvedVersionName

val escapedAndroidVersionName = escapeKotlinString(androidVersionNameForDisplay)
val escapedIosVersionName = escapeKotlinString(iosVersionNameForDisplay)

generatedAppVersionFile.parentFile.mkdirs()
generatedAppVersionFile.writeText(
    buildString {
        appendLine("package com.example.ofcapp.config")
        appendLine()
        appendLine("const val ANDROID_APP_VERSION_NAME = \"$escapedAndroidVersionName\"")
        appendLine("const val IOS_APP_VERSION_NAME = \"$escapedIosVersionName\"")
        appendLine("const val DESKTOP_APP_VERSION_NAME = \"-\"")
    },
)

if (isReleaseTaskRequested && autoIncrementVersion && explicitVersionCode == null) {
    versionProperties.setProperty("ANDROID_VERSION_CODE", resolvedVersionCode.toString())
    versionProperties.setProperty("ANDROID_VERSION_NAME", resolvedVersionName)
    versionPropertiesFile.outputStream().use { output ->
        versionProperties.store(output, "Managed by Gradle release automation")
    }
    println("[versioning] ANDROID_VERSION_CODE automatisch auf $resolvedVersionCode erhoeht")
}

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.kotlinxSerialization)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.google.services)
    alias(libs.plugins.ktlint)
}

tasks.named("check") {
    dependsOn("ktlintCheck")
}

kotlin {
    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    jvm("desktop") {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    java {
        toolchain {
            languageVersion.set(JavaLanguageVersion.of(17))
        }
    }

    sourceSets {
        androidMain.dependencies {
            implementation(project.dependencies.platform("com.google.firebase:firebase-bom:34.4.0"))
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.activity.compose)
            implementation(libs.kotlinx.coroutines.play.services)
            implementation(libs.firebaseMessagingAndroid)
            implementation(libs.ktor.client.okhttp)
            implementation(libs.koin.android)
        }
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.backdrop)
            implementation(libs.material.icons.extended)
            implementation(libs.compose.navigation3.ui)
            implementation(libs.kotlinx.serialization)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.firebase.analytics)
            implementation(libs.firebase.firestore)
            implementation(libs.firebase.auth)
            implementation(libs.firebase.config)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.ktor.client.core)
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.multiplatform.settings.no.arg)
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
        val desktopMain by getting {
            dependencies {
                implementation(libs.ktor.client.okhttp)
                implementation(compose.desktop.currentOs)
                implementation(libs.kotlinx.coroutines.swing)
            }
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
            implementation(libs.multiplatform.settings.test)
        }
    }
}

android {
    namespace = androidPackageName
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = androidPackageName
        minSdk = libs.versions.android.minSdk.get().toInt()
        //noinspection OldTargetApi
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = resolvedVersionCode
        versionName = resolvedVersionName
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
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
            isMinifyEnabled = false
            val hasSigningCredentials = getSigningProperty("SIGNING_STORE_PASSWORD") != null
            if (hasSigningCredentials) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    debugImplementation(libs.compose.uiTooling)
}

compose.desktop {
    application {
        mainClass = "com.safakcelik.ctrapp.MainKt"
    }
}
