import org.jetbrains.intellij.platform.gradle.extensions.intellijPlatform

plugins {
    id("java")
    alias(libs.plugins.intellijPlatform)
}

repositories {
    mavenCentral()

    // https://plugins.jetbrains.com/docs/intellij/tools-intellij-platform-gradle-plugin-repositories-extension.html
    intellijPlatform {
        defaultRepositories()
    }
}

val platformType = providers.gradleProperty("platformType")

// Machine-specific, set in ~/.gradle/gradle.properties. Unset, the platform is downloaded.
val platformLocalPath = providers.gradleProperty("platformLocalPath").orNull
val riderLocalPath = providers.gradleProperty("riderLocalPath").orNull

fun productCodeOf(path: String) = providers.fileContents(objects.fileProperty().fileValue(File(path, "product-info.json"))).asText.orNull?.let { Regex("\"productCode\"\\s*:\\s*\"([^\"]+)\"").find(it)?.groupValues?.get(1) }

// A local path overrides platformType, so an unchecked one retargets the whole build in
// silence.
fun requireProduct(path: String?, expected: String, property: String) {
    if (path == null) return
    val actual = productCodeOf(path)
    require(actual == expected) { "$property is ${actual ?: "not an IDE installation"} ($path) but $expected is expected. Point it at an installed $expected, or unset it." }
}

requireProduct(platformLocalPath, platformType.get(), "platformLocalPath")
requireProduct(riderLocalPath, "RD", "riderLocalPath")

dependencies {
    // https://plugins.jetbrains.com/docs/intellij/tools-intellij-platform-gradle-plugin-dependencies-extension.html
    intellijPlatform {
        if (platformLocalPath != null) {
            local(platformLocalPath)
        } else {
            create(platformType, providers.gradleProperty("platformVersion"))
        }
    }

    // @ExtensionMethod is erased to plain static calls, so no Lombok reaches the jar.
    compileOnly(libs.lombok)
    annotationProcessor(libs.lombok)
    testCompileOnly(libs.lombok)
    testAnnotationProcessor(libs.lombok)

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

// Every test task, not just `test`: the per-IDE tasks below are separate Test tasks and
// would otherwise fall back to JUnit 4 and discover nothing.
tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    testLogging {
        events("passed", "skipped", "failed")
    }
}

intellijPlatform {
    pluginConfiguration {
        ideaVersion {
            sinceBuild = providers.gradleProperty("pluginSinceBuild")
            untilBuild = provider { null }
        }
    }

    buildSearchableOptions = false

    pluginVerification {
        ides {
            platformLocalPath?.let { local(it) }
            riderLocalPath?.let { local(it) }
        }
    }
}

if (riderLocalPath != null) {
    intellijPlatformTesting {
        runIde.register("runRider") {
            localPath = file(riderLocalPath)
        }
        testIde.register("testRider") {
            localPath = file(riderLocalPath)
        }
    }
}

// Cross-compiling via --release avoids the exactly-matching JDK the plugin's own toolchain
// would otherwise require on every build machine.
val buildJdk = JavaVersion.current().majorVersion.toInt()
val javaTarget = providers.gradleProperty("javaTargetVersion").get().toInt()

require(buildJdk >= javaTarget) { "Gradle is running on JDK $buildJdk, but this plugin targets Java $javaTarget. javac cannot emit bytecode newer than itself — run Gradle on JDK $javaTarget or newer via JAVA_HOME, or Settings | Build, Execution, Deployment | Build Tools | Gradle | Gradle JVM." }

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(buildJdk)
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release = javaTarget
    options.compilerArgs.addAll(listOf("-Xlint:deprecation", "-Xlint:unchecked"))
}
