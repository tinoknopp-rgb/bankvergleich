plugins { id("com.android.application") }

val vc = (System.getenv("VC") ?: "1").toInt()
val ks = System.getenv("KEYSTORE_FILE")

android {
    namespace = "de.tino.bankvergleich"
    compileSdk = 35
    defaultConfig {
        applicationId = "de.tino.bankvergleich"
        minSdk = 24
        targetSdk = 35
        versionCode = vc
        versionName = "1.$vc"
        // Kein Konto fest im Code: kommt aus dem Build (Besitzer/bankvergleich-Updates)
        buildConfigField("String", "APP_REPO", "\"${System.getenv("APP_REPO") ?: ""}\"")
        buildConfigField("String", "FEEDBACK_TOKEN", "\"${System.getenv("FEEDBACK_TOKEN") ?: ""}\"")
    }
    buildFeatures { buildConfig = true }
    signingConfigs {
        create("fest") {
            if (ks != null) {
                storeFile = file(ks)
                storePassword = System.getenv("KEYSTORE_PASS")
                keyAlias = System.getenv("KEY_ALIAS") ?: "tino"
                keyPassword = System.getenv("KEYSTORE_PASS")
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = if (ks != null) signingConfigs.getByName("fest") else signingConfigs.getByName("debug")
        }
    }
    // Web-App (code/index.html + data.json) direkt als App-Inhalt
    sourceSets["main"].assets.srcDirs("../../code")
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}

dependencies { testImplementation("junit:junit:4.13.2") }
