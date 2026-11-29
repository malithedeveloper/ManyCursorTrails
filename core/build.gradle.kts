plugins { `java-library` }

repositories { mavenCentral() }

dependencies {
    // The oldest Gson any supported Minecraft ships (1.7.10), so newer calls cannot slip in.
    compileOnly("com.google.code.gson:gson:2.2.4")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release = 8
    options.compilerArgs.add("-Xlint:-options")
}
