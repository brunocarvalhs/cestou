plugins {
    id("com.android.application")
    id("com.google.devtools.ksp")
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
    id("com.google.dagger.hilt.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Same keystore and credentials as :app - see the comment in app/build.gradle.kts.
val releaseKeystore = rootProject.file(
    System.getenv("KEYSTORE_PATH") ?: "app/release.keystore"
)
val canSignRelease = releaseKeystore.exists() &&
    !System.getenv("KEYSTORE_PASSWORD").isNullOrBlank() &&
    !System.getenv("KEYSTORE_ALIAS").isNullOrBlank() &&
    !System.getenv("KEY_PASSWORD").isNullOrBlank()

// Wear and phone share one applicationId, so Play needs their versionCodes to be
// unique across both. The phone's versionCode is bumped by version.sh; wear takes
// it and lives in its own range (100000 + phone). Phone codes stay far below
// 100000, so the two can't collide.
val phoneVersionCode = Regex("""versionCode\s*=\s*(\d+)""")
    .find(rootProject.file("app/build.gradle.kts").readText())!!
    .groupValues[1].toInt()

android {
    namespace = "br.com.brunocarvalhs.howmuch.wear"
    compileSdk {
        version = release(libs.versions.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
        }
    }

    signingConfigs {
        if (canSignRelease) {
            create("release") {
                storeFile = releaseKeystore
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEYSTORE_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    // build.yml (develop -> Firebase App Distribution) passes -PdevBuildNumber so internal builds
    // read "2.1.0-dev.412" (debug) / "2.1.0-release.412" (release); release.yml (store) never does,
    // so the published versionName stays the defaultConfig line that .github/scripts/version.sh bumps.
    val devBuildNumber = providers.gradleProperty("devBuildNumber").orNull

    defaultConfig {
        // Same applicationId as the phone app: Wear Data Layer messages (MessageClient, DataClient)
        // are routed by package name, so a different id never receives the phone's messages.
        applicationId = "br.com.brunocarvalhs.howmuch"
        minSdk = 30
        targetSdk = 37
        versionCode = 100_000 + phoneVersionCode
        versionName = "1.0"
    }

    buildTypes {
        debug {
            devBuildNumber?.let { versionNameSuffix = "-dev.$it" }
        }
        release {
            devBuildNumber?.let { versionNameSuffix = "-release.$it" }
            if (canSignRelease) {
                signingConfig = signingConfigs.getByName("release")
            }
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    useLibrary("wear-sdk")
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(project(":core:theme"))
    implementation(project(":core:common"))
    implementation(project(":core:analytics"))
    implementation(project(":core:domain"))
    implementation(project(":core:auth"))
    implementation(project(":core:navigation"))
    implementation(project(":feature:shopping"))
    implementation(project(":feature:profile"))
    implementation(project(":feature:auth"))
    implementation(project(":feature:products"))
    implementation(project(":feature:cart"))
    implementation(project(":feature:chat"))
    implementation(project(":feature:ai-agent"))
    implementation(project(":feature:settings"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.navigation)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.wear.compose.foundation)
    implementation(libs.androidx.wear.compose.material3)
    implementation(libs.androidx.wear.compose.ui.tooling)
    implementation(libs.androidx.wear.tooling.preview)
    implementation(libs.play.services.wearable)
    implementation(libs.androidx.wear.tiles)
    implementation(libs.androidx.wear.protolayout)
    implementation(libs.androidx.wear.protolayout.expression)
    implementation(libs.kotlinx.coroutines.guava)

    implementation(libs.timber)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)

    // Firebase
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.auth)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}