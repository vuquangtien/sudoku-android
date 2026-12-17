plugins {
    alias(libs.plugins.kotlin.jvm)
}

val engineTestSourceSet = sourceSets.named("test")

tasks.register<JavaExec>("generationExperiment") {
    group = "verification"
    description = "Runs the fixed 300-seed Sudoku generation quality experiment."
    classpath = engineTestSourceSet.get().runtimeClasspath
    mainClass.set("dev.tien.sudoku.engine.GenerationExperiment")
    workingDir = rootProject.projectDir
    args("reports/m02/generation-experiment.csv")
    dependsOn(tasks.named("testClasses"))
}

tasks.register<JavaExec>("generationHoldoutExperiment") {
    group = "verification"
    description = "Runs the one-pass M03 holdout generation check on seeds 1000 through 1009."
    classpath = engineTestSourceSet.get().runtimeClasspath
    mainClass.set("dev.tien.sudoku.engine.GenerationHoldoutExperiment")
    workingDir = rootProject.projectDir
    args("reports/m03/engine-holdout.csv")
    dependsOn(tasks.named("testClasses"))
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

dependencies {
    testImplementation(libs.junit)
}
