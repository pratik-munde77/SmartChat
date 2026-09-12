plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
    alias(libs.plugins.google.services)
}

android {
    namespace = "com.example.smartchat"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.smartchat"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        val apiUrl = providers.gradleProperty("SMARTCHAT_API_BASE_URL").orElse("https://localhost/api/").get()
        require(apiUrl.startsWith("https://") && apiUrl.endsWith("/")) { "SMARTCHAT_API_BASE_URL must be HTTPS and end with /" }
        buildConfigField("String", "API_BASE_URL", "\"$apiUrl\"")
        val mediaUrl = providers.gradleProperty("SMARTCHAT_SUPABASE_URL").orElse("").get().trim().trimEnd('/')
        val mediaKey = providers.gradleProperty("SMARTCHAT_SUPABASE_PUBLISHABLE_KEY").orElse("").get().trim()
        require(mediaUrl.isEmpty() || mediaUrl.matches(Regex("https://[a-z0-9-]+\\.supabase\\.co"))) {
            "SMARTCHAT_SUPABASE_URL must be your hosted Supabase HTTPS project URL"
        }
        require(mediaKey.isEmpty() || mediaKey.matches(Regex("sb_publishable_[A-Za-z0-9_-]+"))) {
            "Use a Supabase publishable key, never a secret/service-role key"
        }
        buildConfigField("String", "SUPABASE_URL", "\"$mediaUrl\"")
        buildConfigField("String", "SUPABASE_PUBLISHABLE_KEY", "\"$mediaKey\"")
    }

    buildTypes {
        debug {
            buildConfigField("boolean", "SMART_REPLY_TEST_MODE",
                providers.gradleProperty("SMARTCHAT_REPLY_TEST_MODE").orElse("true").get().also {
                    require(it == "true" || it == "false") { "SMARTCHAT_REPLY_TEST_MODE must be true or false" }
                })
        }
        release {
            buildConfigField("boolean", "SMART_REPLY_TEST_MODE", "false")
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

ksp { arg("room.schemaLocation", "$projectDir/schemas") }

dependencies {
    implementation(libs.androidx.work.runtime)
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
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)

    implementation(libs.hilt.android)
    implementation(libs.firebase.auth)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)
    implementation(libs.firebase.database)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.coil.compose)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)

    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}
