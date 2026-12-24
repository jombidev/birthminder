plugins {
    kotlin("jvm") version "2.4.0"
    application
    id("com.gradleup.shadow") version "9.1.0"
}

group = "dev.jombi"
version = "1.0.0-recovered"

repositories {
    mavenCentral()
}

kotlin {
    jvmToolchain(25)
}

application {
    mainClass = "dev.jombi.birthminder.MainKt"
}

dependencies {
    implementation("net.dv8tion:JDA:6.5.0")
    implementation("club.minnced:jda-ktx:0.12.0")
    implementation("org.jetbrains.exposed:exposed-core:1.3.1")
    implementation("org.jetbrains.exposed:exposed-r2dbc:1.3.1")
    implementation("org.jetbrains.exposed:exposed-kotlin-datetime:1.3.1")
    implementation("io.r2dbc:r2dbc-h2:1.1.0.RELEASE")
    implementation("org.jetbrains.kotlinx:kotlinx-datetime:0.8.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-reactive:1.11.0")

    runtimeOnly("org.slf4j:slf4j-simple:2.0.18")

    testImplementation(kotlin("test-junit5"))
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}

tasks.shadowJar {
    archiveFileName = "birthminder.jar"
    mergeServiceFiles()
    manifest.attributes["Multi-Release"] = "true"
}

tasks.build {
    dependsOn(tasks.shadowJar)
}

dependencyLocking {
    lockAllConfigurations()
}
