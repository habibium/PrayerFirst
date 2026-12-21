plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.kotlin.serialization)
  alias(libs.plugins.androidx.baselineprofile)
}

android {
  namespace = "com.habibium.prayerfirst"
  compileSdk {
    version = release(37) { minorApiLevel = 2 }
  }

  defaultConfig {
    applicationId = "com.habibium.prayerfirst"
    minSdk = 31
    targetSdk = 37
    versionCode = 4
    versionName = "0.4.0"
    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  // Credentials live in ~/.gradle/gradle.properties, never in the repo.
  val releaseKeystore = providers.gradleProperty("PRAYERFIRST_KEYSTORE_FILE").orNull
  signingConfigs {
    if (releaseKeystore != null) {
      create("release") {
        storeFile = file(releaseKeystore)
        storePassword = providers.gradleProperty("PRAYERFIRST_KEYSTORE_PASSWORD").get()
        keyAlias = providers.gradleProperty("PRAYERFIRST_KEY_ALIAS").get()
        keyPassword = storePassword
      }
    }
  }

  buildTypes {
    release {
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Without the key, release falls back to debug signing so builds still work elsewhere;
      // such APKs can't update copies signed with the release key.
      signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
    }
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
  }

  buildFeatures {
    compose = true
    aidl = false
    buildConfig = false
    shaders = false
  }

  androidResources {
    localeFilters += listOf("en", "ar")
  }

  packaging {
    resources {
      excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
  }
}

kotlin {
  jvmToolchain(21)
  compilerOptions {
    optIn.add("androidx.compose.material3.ExperimentalMaterial3ExpressiveApi")
  }
}

dependencies {
  implementation(project(":core:prayer"))

  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.core.splashscreen)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.lifecycle.viewmodel.navigation3)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.serialization.core)

  val composeBom = platform(libs.androidx.compose.bom)
  implementation(composeBom)
  androidTestImplementation(composeBom)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.material3.adaptive.navigation.suite)
  implementation(libs.androidx.graphics.shapes)
  debugImplementation(libs.androidx.compose.ui.tooling)
  debugImplementation(libs.androidx.compose.ui.test.manifest)

  implementation(libs.androidx.navigation3.runtime)
  implementation(libs.androidx.navigation3.ui)

  implementation(libs.androidx.datastore.preferences)

  implementation(libs.androidx.glance.appwidget)
  implementation(libs.androidx.glance.material3)
  // Glance pulls WorkManager 2.7 (Room 2.2), whose database fails to instantiate under R8.
  implementation(libs.androidx.work.runtime)

  implementation(libs.androidx.lifecycle.process)
  implementation(libs.androidx.startup.runtime)
  implementation(libs.androidx.profileinstaller)
  baselineProfile(project(":baselineprofile"))

  testImplementation(libs.junit4)
  testImplementation(libs.kotlinx.coroutines.test)

  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.test.core)
  androidTestImplementation(libs.androidx.test.ext.junit)
  androidTestImplementation(libs.androidx.test.runner)
  androidTestImplementation(libs.androidx.test.espresso.core)
}
