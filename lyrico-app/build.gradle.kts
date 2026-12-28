import com.android.build.api.variant.FilterConfiguration
import java.time.LocalDate
import java.time.format.DateTimeFormatter

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.kotlin.serialization)
    id("kotlin-parcelize")
    alias(libs.plugins.aboutLibraries)
}

aboutLibraries {
    collect {
        configPath = file("config")
    }
}

fun gitOutput(vararg args: String): String = providers.exec {
    workingDir(rootDir)
    commandLine("git", *args)
    isIgnoreExitValue = true
}.standardOutput.asText.get().trim()

val gitVersionCode = gitOutput("rev-list", "--first-parent", "--count", "HEAD").toIntOrNull()
val gitVersionTag = gitOutput("describe", "--tags", "--first-parent", "--match", "v[0-9]*", "--abbrev=0", "HEAD")
    .removePrefix("v")
val gitCommitHash = gitOutput("rev-parse", "--short", "HEAD")

val buildDate: String = LocalDate.now()
    .format(DateTimeFormatter.ofPattern("yyyyMMdd"))

val releaseSigningEnv = listOf(
    "LYRICO_KEYSTORE_PATH",
    "LYRICO_KEYSTORE_PASSWORD",
    "LYRICO_KEY_ALIAS",
    "LYRICO_KEY_PASSWORD"
).associateWith { providers.environmentVariable(it).orNull?.takeIf(String::isNotEmpty) }
val hasReleaseSigning = releaseSigningEnv.values.any { it != null }
if (hasReleaseSigning) {
    require(releaseSigningEnv.values.all { it != null }) {
        "Incomplete Release signing configuration. Missing: " +
            releaseSigningEnv.filterValues { it == null }.keys.joinToString()
    }
}

android {
    namespace = "com.lonx.lyrico"
    ndkVersion = "29.0.14206865"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a")
            isUniversalApk = false
        }
    }
    defaultConfig {
        applicationId = "com.lonx.lyrico"
        minSdk = 28
        targetSdk = 36
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        versionCode = gitVersionCode ?: 1
        versionName = "${gitVersionTag.ifEmpty { "1.0.0" }}-${gitCommitHash.ifEmpty { "unknown" }}"

        externalNativeBuild {
            cmake {
                cppFlags += ""
            }
        }
    }

    androidResources {
        noCompress += "lpd.xz"
        localeFilters += listOf("en", "zh-rCN", "zh-rTW", "zh-rHK")
    }

    packaging {
        resources {
            // OpenCC supplies its own trie; nlp-common's general word-frequency dictionary is unused.
            excludes += "nlp/word_freq_dict.txt"
        }
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(releaseSigningEnv.getValue("LYRICO_KEYSTORE_PATH")!!)
                storePassword = releaseSigningEnv.getValue("LYRICO_KEYSTORE_PASSWORD")
                keyAlias = releaseSigningEnv.getValue("LYRICO_KEY_ALIAS")
                keyPassword = releaseSigningEnv.getValue("LYRICO_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            isShrinkResources = true
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        create("alpha") {
            initWith(getByName("release"))
            matchingFallbacks += listOf("release")
            val dateSuffix = buildDate.let { ".$it" }.orEmpty()
            versionNameSuffix = "-alpha$dateSuffix"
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
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "4.1.2"
        }
    }
}

androidComponents {
    onVariants(selector().all()) { variant ->
        variant.outputs.forEach { output ->
            val abi = output.filters
                .singleOrNull { it.filterType == FilterConfiguration.FilterType.ABI }
                ?.identifier
            val abiSuffix = abi?.let { "-$it" }.orEmpty()

            output.outputFileName.set(
                output.versionName.map { versionName ->
                    "Lyrico-$versionName$abiSuffix.apk"
                }
            )
        }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}
dependencies {
    implementation(libs.vico.compose)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.runner)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.work.testing)
    implementation(libs.salt.ui)
    implementation(libs.miuix.blur)
    implementation(libs.miuix.glass)
    implementation(libs.miuix.icons.symbol.android)
    implementation(libs.miuix.nav.android)
    // Project Modules
    implementation(project(":lyrico-audiotag"))
    implementation(project(":lyrico-phonetics"))

    // network
    implementation(libs.okhttp)
    // JSON 解析
    implementation(libs.kotlinx.serialization.json)
    // Compose & UI
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.miuix.preference.android)
    implementation(libs.miuix.ui.android)
    implementation(libs.coil.compose)
    implementation(libs.zoomable)
    implementation(libs.coil.network.okhttp)
    implementation(libs.reorderable)
    implementation(libs.compose.markdown)
    // AndroidX
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.session)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.documentfile)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.work.runtime.ktx)

    // Dependency Injection
    implementation(libs.koin.android)
    implementation(libs.koin.androidx.compose)

    // Utilities
    implementation(libs.devicecompat)
    implementation(libs.tinypinyin)
    implementation(libs.opencc4j)
    implementation(libs.aboutlibraries.compose.core)
    // KSP
    ksp(libs.androidx.room.compiler)

    debugImplementation(libs.androidx.compose.ui.tooling)
}
