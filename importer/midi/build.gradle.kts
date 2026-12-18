plugins { id("org.jetbrains.kotlin.jvm") }
kotlin { jvmToolchain(17) }
dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:midi"))
    implementation(project(":core:timeline"))
    testImplementation(project(":core:project"))
    testImplementation(kotlin("test"))
}
tasks.test { useJUnitPlatform() }
