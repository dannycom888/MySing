import java.util.Properties

/**
 * Release signing: same shared keystore as MyLRC Auto, via the
 * gitignored `keystore.properties` at the project root
 * (storeFile / storePassword / keyAlias / keyPassword), or the
 * BL_KEYSTORE_* environment variables. Without either, release
 * builds stay unsigned.
 */
val keystoreProperties = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun signingValue(propertyKey: String, environmentKey: String): String? =
    keystoreProperties.getProperty(propertyKey)?.takeIf { it.isNotBlank() }
        ?: System.getenv(environmentKey)?.takeIf { it.isNotBlank() }

val releaseStoreFile = signingValue("storeFile", "BL_KEYSTORE_FILE")
val releaseStorePassword = signingValue("storePassword", "BL_KEYSTORE_PASSWORD")
val releaseKeyAlias = signingValue("keyAlias", "BL_KEY_ALIAS")
val releaseKeyPassword = signingValue("keyPassword", "BL_KEY_PASSWORD")
val canSignRelease = listOf(
    releaseStoreFile, releaseStorePassword, releaseKeyAlias, releaseKeyPassword,
).all { it != null } && file(releaseStoreFile!!).exists()

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.dannycom888.shieldkaraoke"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.dannycom888.shieldkaraoke"
        minSdk = 26
        targetSdk = 36
        versionCode = 111
        versionName = "1.1.20"
    }

    if (canSignRelease) {
        signingConfigs {
            create("release") {
                storeFile = file(releaseStoreFile!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
                enableV1Signing = true
                enableV2Signing = true
            }
        }
    }

    buildTypes {
        release {
            if (canSignRelease) signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
            isShrinkResources = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlin {
        jvmToolchain(17)
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
        // v1.1.17: Robolectric compose focus tests need the
        // merged resources/manifest (ui-test-manifest's
        // ComponentActivity).
        unitTests.isIncludeAndroidResources = true
        unitTests.all { test ->
            with(test) {
            // Robolectric downloads its android-all runtime
            // from Maven Central at test time; in this
            // sandbox that needs the egress proxy + ALPN
            // agent the Gradle daemon already uses. Derive
            // from the environment at build time — nothing
            // is hardcoded, and on a normal machine (no
            // https_proxy) this block is a no-op.
            val proxy = System.getenv("https_proxy")
            if (!proxy.isNullOrBlank()) {
                val m = Regex("""://(?:([^:]+):([^@]+)@)?([^:/]+):(\d+)""")
                    .find(proxy)
                if (m != null) {
                    val (user, pass, host, port) = m.destructured
                    // The proxy hostname resolves to a policy
                    // shim on IPv4; env.sh gives the literal
                    // IPv6 in EGRESS_PROXY_HOST.
                    val realHost = System.getenv("EGRESS_PROXY_HOST") ?: host
                    systemProperty("https.proxyHost", realHost)
                    systemProperty("https.proxyPort", port)
                    systemProperty("http.proxyHost", realHost)
                    systemProperty("http.proxyPort", port)
                    if (user.isNotEmpty()) {
                        systemProperty("https.proxyUser", user)
                        systemProperty("https.proxyPassword", pass)
                        systemProperty("http.proxyUser", user)
                        systemProperty("http.proxyPassword", pass)
                    }
                    systemProperty("java.net.preferIPv6Addresses", "true")
                    val trust = File(
                        System.getProperty("user.home"),
                        "workspace/aalyrics-local/tools/truststore/egress.jks",
                    )
                    if (trust.exists()) {
                        systemProperty("javax.net.ssl.trustStore", trust.absolutePath)
                        systemProperty("javax.net.ssl.trustStorePassword", "changeit")
                    }
                    val alpn = File(
                        System.getProperty("user.home"),
                        "workspace/aalyrics-local/tools/alpn/alpn-agent.jar",
                    )
                    if (alpn.exists()) jvmArgs("-javaagent:${alpn.absolutePath}")
                }
            }
            }
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.documentfile)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.common)
    implementation(libs.zxing.core)
    testImplementation(libs.junit)
    // Real org.json for local unit tests (the android.jar stub is
    // inert even with returnDefaultValues): the socket-level server
    // tests exercise the actual JSON routes over real sockets.
    testImplementation("org.json:json:20240303")
    // v1.1.17: prove the D-pad focus chain in a real
    // composition (Robolectric) instead of shipping another
    // unproven focus path — see FocusChainRobolectricTest.
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    testImplementation(libs.robolectric)
}
