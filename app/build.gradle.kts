import java.io.File
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.myknowledgeboard"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.myknowledgeboard"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    signingConfigs {
        create("release") {
            val externalProps = Properties().apply {
                listOf(
                    "${rootDir}/keystore.properties",
                    "${rootDir}/key.properties",
                    "${rootDir}/signing.properties",
                    "${rootDir}/release.properties",
                    "${rootDir}/local.properties",
                    "${projectDir}/keystore.properties",
                    "${projectDir}/key.properties"
                ).forEach { path ->
                    val f = file(path)
                    if (f.exists()) {
                        f.inputStream().use { load(it) }
                    }
                }
            }
            fun resolveExternal(vararg keys: String): String? {
                for (key in keys) {
                    val envVal = System.getenv(key)
                    if (!envVal.isNullOrBlank()) return envVal
                    val gradleVal = project.findProperty(key)?.toString()
                    if (!gradleVal.isNullOrBlank()) return gradleVal
                    val propVal = externalProps.getProperty(key)
                    if (!propVal.isNullOrBlank()) return propVal
                }
                return null
            }
            fun scanEnvOrProps(predicate: (String) -> Boolean): String? {
                System.getenv().entries.firstOrNull { (k, v) ->
                    v.isNotBlank() && !k.contains("DEBUG", ignoreCase = true) && predicate(k.uppercase())
                }?.value?.let { return it }
                project.properties.entries.firstOrNull { (k, v) ->
                    val str = v?.toString().orEmpty()
                    str.isNotBlank() && !k.contains("DEBUG", ignoreCase = true) && predicate(k.uppercase())
                }?.value?.toString()?.let { return it }
                return null
            }
            fun resolveExistingFile(path: String): File? {
                val direct = file(path)
                if (direct.exists() && direct.isFile) return direct
                val fromRoot = rootProject.file(path)
                if (fromRoot.exists() && fromRoot.isFile) return fromRoot
                return null
            }

            val explicitStorePath = resolveExternal(
                "android.injected.signing.store.file",
                "RELEASE_STORE_FILE",
                "RELEASE_KEYSTORE_PATH",
                "RELEASE_KEYSTORE_FILE",
                "RELEASE_KEYSTORE",
                "KEYSTORE_PATH",
                "KEYSTORE_FILE",
                "KEY_STORE_FILE",
                "KEY_STORE_PATH",
                "ANDROID_KEYSTORE_PATH",
                "ANDROID_KEYSTORE_FILE",
                "ANDROID_SIGNING_KEYSTORE",
                "ANDROID_SIGNING_STORE_FILE",
                "UPLOAD_KEYSTORE_PATH",
                "UPLOAD_STORE_FILE",
                "SIGNING_STORE_FILE",
                "SIGNING_KEYSTORE_PATH",
                "STORE_FILE",
                "storeFile",
                "keystorePath",
                "keystoreFile"
            ) ?: scanEnvOrProps { key ->
                (key.contains("KEYSTORE") || key.contains("STORE_FILE") || key.contains("STORE_PATH")) &&
                    !key.contains("PASS") && !key.contains("ALIAS") && !key.contains("BASE64")
            }

            val discoveredExternalKeystore = listOf(rootDir, projectDir)
                .flatMap { dir -> dir.listFiles()?.toList().orEmpty() }
                .firstOrNull { f ->
                    f.isFile &&
                        (f.extension.equals("keystore", ignoreCase = true) ||
                            f.extension.equals("jks", ignoreCase = true) ||
                            f.extension.equals("p12", ignoreCase = true)) &&
                        !f.name.contains("debug", ignoreCase = true) &&
                        !f.name.equals("upload-release.keystore", ignoreCase = true)
                }

            val externalFile = explicitStorePath?.let { resolveExistingFile(it) } ?: discoveredExternalKeystore

            if (externalFile != null) {
                storeFile = externalFile
                storePassword = resolveExternal(
                    "android.injected.signing.store.password",
                    "RELEASE_STORE_PASSWORD",
                    "RELEASE_KEYSTORE_PASSWORD",
                    "KEYSTORE_PASSWORD",
                    "KEY_STORE_PASSWORD",
                    "ANDROID_KEYSTORE_PASSWORD",
                    "ANDROID_SIGNING_STORE_PASSWORD",
                    "UPLOAD_KEYSTORE_PASSWORD",
                    "UPLOAD_STORE_PASSWORD",
                    "SIGNING_STORE_PASSWORD",
                    "STORE_PASSWORD",
                    "storePassword",
                    "keystorePassword"
                ) ?: scanEnvOrProps { key ->
                    (key.contains("STORE") && key.contains("PASS"))
                } ?: ""
                keyAlias = resolveExternal(
                    "android.injected.signing.key.alias",
                    "RELEASE_KEY_ALIAS",
                    "KEY_ALIAS",
                    "ANDROID_KEY_ALIAS",
                    "ANDROID_SIGNING_KEY_ALIAS",
                    "UPLOAD_KEY_ALIAS",
                    "SIGNING_KEY_ALIAS",
                    "keyAlias"
                ) ?: scanEnvOrProps { key ->
                    key.contains("KEY") && key.contains("ALIAS")
                } ?: ""
                keyPassword = resolveExternal(
                    "android.injected.signing.key.password",
                    "RELEASE_KEY_PASSWORD",
                    "KEY_PASSWORD",
                    "ANDROID_KEY_PASSWORD",
                    "ANDROID_SIGNING_KEY_PASSWORD",
                    "UPLOAD_KEY_PASSWORD",
                    "SIGNING_KEY_PASSWORD",
                    "keyPassword"
                ) ?: scanEnvOrProps { key ->
                    key.contains("KEY") && key.contains("PASS") && !key.contains("STORE")
                } ?: ""
            } else {
                val fallbackPropsFile = rootProject.file("upload-keystore.properties")
                if (fallbackPropsFile.exists()) {
                    val fallbackProps = Properties().apply {
                        fallbackPropsFile.inputStream().use { load(it) }
                    }
                    val fallbackKeystore = rootProject.file(
                        fallbackProps.getProperty("storeFile", "upload-release.keystore")
                    )
                    if (fallbackKeystore.exists()) {
                        storeFile = fallbackKeystore
                        storePassword = fallbackProps.getProperty("storePassword", "")
                        keyAlias = fallbackProps.getProperty("keyAlias", "")
                        keyPassword = fallbackProps.getProperty("keyPassword", "")
                    }
                }
            }
        }
        create("debugConfig") {
            storeFile = file("${rootDir}/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debugConfig")
        }
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.json)
    debugImplementation(libs.androidx.ui.tooling)
}
