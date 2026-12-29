import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import java.io.File
import java.security.SecureRandom
import java.time.Duration
import java.util.Properties
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import org.gradle.api.DefaultTask
import org.gradle.api.provider.Property
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

android {
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.gbtent.tablics"
    minSdk = 24
    targetSdk = 36
    versionCode = 22
    versionName = "2.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    ndk {
      abiFilters += listOf("arm64-v8a", "x86_64")
    }
    val tabEnvFile = rootProject.file(".env")
    val tabServerUrl = if (tabEnvFile.isFile) {
      Properties().apply { tabEnvFile.inputStream().use { load(it) } }
        .getProperty("TABLICS_SERVER_URL", "")
    } else {
      ""
    }.ifBlank { System.getenv("TABLICS_SERVER_URL").orEmpty() }
      .trim().trim('"').trim('\'').replace("\\", "\\\\").replace("\"", "\\\"")
    buildConfigField("String", "TABLICS_SERVER_URL", "\"$tabServerUrl\"")
  }

  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/tablics-release.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = System.getenv("KEY_ALIAS") ?: "tablics-release"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      isDebuggable = false
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      signingConfig = signingConfigs.getByName("debugConfig")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
  lint {
    abortOnError = false
    checkReleaseBuilds = false
  }
  packaging {
    jniLibs {
      useLegacyPackaging = true
    }
  }
}

tasks.withType<Test> {
  failFast = true
  timeout.set(Duration.ofMinutes(2))
  testLogging {
    events("passed", "failed", "skipped")
  }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
  ignoreList.add("CLOUDFLARE_ACCOUNT_ID")
  ignoreList.add("CLOUDFLARE_API_KEY")
  ignoreList.add("TABLICS_SERVER_URL")
}

abstract class GenerateHexCloudVaultTask : DefaultTask() {
  @get:Input
  @get:Optional
  abstract val envFilePath: Property<String>

  @get:OutputDirectory
  abstract val outputDir: DirectoryProperty

  @TaskAction
  fun generate() {
    val props = Properties()
    val path = envFilePath.orNull
    if (!path.isNullOrBlank()) {
      val f = File(path)
      if (f.isFile) {
        f.inputStream().use { props.load(it) }
      }
    }
    val acc = props.getProperty("CLOUDFLARE_ACCOUNT_ID", "").trim().trim('"').trim('\'')
      .let { if (it == "YOUR_CLOUDFLARE_ACCOUNT_ID") "" else it }
    val key = props.getProperty("CLOUDFLARE_API_KEY", "").trim().trim('"').trim('\'')
      .let { if (it == "YOUR_CLOUDFLARE_API_KEY") "" else it }

    val rng = SecureRandom()
    val aesKey = ByteArray(32).also { rng.nextBytes(it) }
    val mask = ByteArray(32).also { rng.nextBytes(it) }
    val masked = ByteArray(32) { i -> (aesKey[i].toInt() xor mask[i].toInt()).toByte() }

    fun encrypt(value: String): Pair<ByteArray, ByteArray> {
      if (value.isEmpty()) return ByteArray(0) to ByteArray(0)
      val iv = ByteArray(12).also { rng.nextBytes(it) }
      val cipher = Cipher.getInstance("AES/GCM/NoPadding")
      cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(aesKey, "AES"), GCMParameterSpec(128, iv))
      return iv to cipher.doFinal(value.toByteArray(Charsets.UTF_8))
    }

    fun toJavaBytes(bytes: ByteArray): String =
      bytes.joinToString(",") { "(byte)0x${"%02x".format(it)}" }

    val (accIv, accCt) = encrypt(acc)
    val (keyIv, keyCt) = encrypt(key)

    val outFile = outputDir.get().file("com/example/ui/ai/HexCloudVault.java").asFile
    outFile.parentFile.mkdirs()
    outFile.writeText(
      """
      package com.example.ui.ai;

      import java.nio.charset.StandardCharsets;
      import java.util.Arrays;
      import javax.crypto.Cipher;
      import javax.crypto.spec.GCMParameterSpec;
      import javax.crypto.spec.SecretKeySpec;

      public final class HexCloudVault {
          private static final byte[] K1 = new byte[]{${toJavaBytes(masked.copyOfRange(0, 16))}};
          private static final byte[] K2 = new byte[]{${toJavaBytes(masked.copyOfRange(16, 32))}};
          private static final byte[] M1 = new byte[]{${toJavaBytes(mask.copyOfRange(0, 16))}};
          private static final byte[] M2 = new byte[]{${toJavaBytes(mask.copyOfRange(16, 32))}};
          private static final byte[] A_IV = new byte[]{${toJavaBytes(accIv)}};
          private static final byte[] A_CT = new byte[]{${toJavaBytes(accCt)}};
          private static final byte[] T_IV = new byte[]{${toJavaBytes(keyIv)}};
          private static final byte[] T_CT = new byte[]{${toJavaBytes(keyCt)}};

          private HexCloudVault() {}

          public static String accountId() {
              return open(A_IV, A_CT);
          }

          public static String apiKey() {
              return open(T_IV, T_CT);
          }

          private static String open(byte[] iv, byte[] ct) {
              if (iv.length == 0 || ct.length == 0) return "";
              byte[] key = new byte[32];
              try {
                  for (int i = 0; i < 16; i++) {
                      key[i] = (byte) (K1[i] ^ M1[i]);
                      key[i + 16] = (byte) (K2[i] ^ M2[i]);
                  }
                  Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
                  cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, iv));
                  byte[] plain = cipher.doFinal(ct);
                  return new String(plain, StandardCharsets.UTF_8);
              } catch (Exception e) {
                  return "";
              } finally {
                  Arrays.fill(key, (byte) 0);
              }
          }
      }
      """.trimIndent() + "\n"
    )
  }
}

androidComponents {
  onVariants { variant ->
    val capName = variant.name.replaceFirstChar { it.uppercase() }
    val vaultTask = tasks.register<GenerateHexCloudVaultTask>("generate${capName}HexCloudVault") {
      envFilePath.set(rootProject.layout.projectDirectory.file(".env").asFile.absolutePath)
      outputDir.set(layout.buildDirectory.dir("generated/source/hexVault/${variant.name}"))
      outputs.upToDateWhen { false }
    }
    variant.sources.java?.addGeneratedSourceDirectory(vaultTask, GenerateHexCloudVaultTask::outputDir)
  }
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.camera.camera2)
  implementation(libs.androidx.camera.core)
  implementation(libs.androidx.camera.lifecycle)
  implementation(libs.androidx.camera.view)
  implementation(libs.zxing.core)
  implementation(libs.stream.webrtc.android)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation("androidx.work:work-runtime-ktx:2.10.1")
  // implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  // implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.coil.compose)
  // implementation(libs.converter.moshi)
  // Firebase
  implementation(platform(libs.firebase.bom))
  implementation(libs.firebase.firestore)
  implementation(libs.firebase.auth)

  // Google Sign-In via Credential Manager & Google ID
  implementation(libs.androidx.credentials)
  implementation(libs.androidx.credentials.play.services)
  implementation(libs.googleid)
  implementation(libs.firebase.appcheck.recaptcha)
  implementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  // implementation(libs.logging.interceptor)
  // implementation(libs.moshi.kotlin)
  implementation(libs.okhttp)
  // implementation(libs.play.services.location)
  // implementation(libs.retrofit)
  implementation("ru.rustore.sdk:pay:11.2.0")
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}