plugins {
    id("java-library")
    id("xyz.jpenilla.run-paper") version "3.1.0"
    kotlin("jvm")
    kotlin("plugin.lombok") version "2.4.21"
}

repositories {
    mavenCentral()
    mavenLocal()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT")

    // 开发库
    compileOnly("com.zeolite:ZeoliteLib:1.0-SNAPSHOT")
    compileOnly("com.laktone:LaktoneLib:1.0-SNAPSHOT")
    compileOnly("com.hydroarena:HydroArenaAPI:1.0-SNAPSHOT")

    // lombok
    compileOnly("org.projectlombok:lombok:1.18.48")
    annotationProcessor("org.projectlombok:lombok:1.18.48")

    testCompileOnly("org.projectlombok:lombok:1.18.48")
    testAnnotationProcessor("org.projectlombok:lombok:1.18.48")
    testImplementation(kotlin("test"))
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(21)
}

tasks {
    runServer {
        // Configure the Minecraft version for our task.
        // This is the only required configuration besides applying the plugin.
        // Your plugin's jar (or shadowJar if present) will be used automatically.
        minecraftVersion("1.21.11")
        jvmArgs("-Xms2G", "-Xmx2G")
    }

    processResources {
        val props = mapOf("version" to version)
        filesMatching("plugin.yml") {
            expand(props)
        }
    }
}
kotlin {
    jvmToolchain(21)
}