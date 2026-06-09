plugins {
    java
    application
    id("com.github.johnrengelman.shadow") version "8.1.1"
    id("io.freefair.lombok") version "8.14"
    id("edu.sc.seis.launch4j") version "3.0.6"
}

group = "ge.azry"
version = "1.0.0"

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

application {
    mainClass = "ge.azry.sacoalib.gui.Launcher"
}

val javafxVersion = "21.0.4"

repositories {
    mavenCentral()
}

dependencies {
    // All platform natives bundled so the same JAR runs on Windows, macOS, and Linux
    listOf("mac-aarch64", "mac", "win", "linux").forEach { platform ->
        implementation("org.openjfx:javafx-base:$javafxVersion:$platform")
        implementation("org.openjfx:javafx-graphics:$javafxVersion:$platform")
        implementation("org.openjfx:javafx-controls:$javafxVersion:$platform")
    }
}

tasks.shadowJar {
    archiveBaseName = "sacoa-server-emulator-gui"
    archiveClassifier = ""
    archiveVersion = project.version.toString()
    manifest {
        attributes["Main-Class"] = "ge.azry.sacoalib.gui.Launcher"
    }
}

// Windows .exe via Launch4j (can be built cross-platform from macOS/Linux)
launch4j {
    mainClassName.set("ge.azry.sacoalib.gui.Launcher")
    outfile.set("SacoaServerEmulator.exe")
    jreMinVersion.set("17")
    downloadUrl.set("https://adoptium.net/")
    supportUrl.set("https://adoptium.net/")
    setJarTask(tasks.shadowJar.get())
}

tasks.named("createExe") {
    dependsOn(tasks.shadowJar)
}
