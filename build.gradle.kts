plugins {
	id("org.springframework.boot") version "4.0.3"
	id("io.spring.dependency-management") version "1.1.7"
	id("org.graalvm.buildtools.native") version "0.11.5"
	id("org.hibernate.orm") version "7.2.4.Final"
	kotlin("jvm") version "2.3.10"
	kotlin("plugin.spring") version "2.3.10"
	kotlin("plugin.jpa") version "2.3.10"
}

group = "no.nav.reops"
version = "0.0.1-SNAPSHOT"

java {
	toolchain {
		languageVersion = JavaLanguageVersion.of(
			providers.gradleProperty("javaVersion").getOrElse("25")
		)
	}
}

repositories {
	mavenCentral()
}

dependencies {
	implementation("org.springframework.boot:spring-boot-starter-actuator")
	implementation("org.springframework.boot:spring-boot-starter-data-jpa")
	implementation("org.springframework.boot:spring-boot-starter-flyway")
	implementation("org.springframework.boot:spring-boot-starter-webmvc")
	implementation("org.springframework.boot:spring-boot-starter-websocket")
	implementation("org.springframework.boot:spring-boot-starter-security")
	implementation("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server")
	implementation("io.micrometer:micrometer-registry-prometheus")
	implementation("org.flywaydb:flyway-database-postgresql")
	implementation("org.jetbrains.kotlin:kotlin-reflect")
	implementation("tools.jackson.module:jackson-module-kotlin")
	implementation("org.postgresql:postgresql")
	implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:3.0.2")

	testImplementation("org.springframework.boot:spring-boot-starter-actuator-test")
	testImplementation("org.springframework.boot:spring-boot-starter-data-jpa-test")
	testImplementation("org.springframework.boot:spring-boot-starter-flyway-test")
	testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
	testImplementation("org.springframework.boot:spring-boot-starter-test")
	testImplementation("org.springframework.security:spring-security-test")
	testImplementation("org.jetbrains.kotlin:kotlin-test-junit5")
	testImplementation("org.mockito.kotlin:mockito-kotlin:6.2.3")
	testImplementation("org.junit.platform:junit-platform-launcher")
	testImplementation("org.assertj:assertj-core")
	testImplementation("io.zonky.test:embedded-postgres:2.2.2")
	testImplementation("io.zonky.test:embedded-database-spring-test:2.7.1")
	testImplementation("org.postgresql:postgresql")
	testImplementation("org.flywaydb.flyway-test-extensions:flyway-spring-test:10.0.0")
}

kotlin {
	compilerOptions {
		freeCompilerArgs.addAll("-Xjsr305=strict", "-Xannotation-default-target=param-property")
	}
}

allOpen {
	annotation("jakarta.persistence.Entity")
	annotation("jakarta.persistence.MappedSuperclass")
	annotation("jakarta.persistence.Embeddable")
}

hibernate {
	enhancement {
		enableLazyInitialization = true
	}
}

tasks.withType<Test> {
	useJUnitPlatform()
}

tasks.register<Test>("updateSchemaSnapshot") {
	group = "documentation"
	description = "Regenerates docs/schema.md from the Flyway migrations."
	testClassesDirs = sourceSets["test"].output.classesDirs
	classpath = sourceSets["test"].runtimeClasspath
	filter { includeTestsMatching("no.nav.reops.schema.SchemaSnapshotTest") }
	systemProperty("updateSchemaSnapshot", "true")
	outputs.upToDateWhen { false }
}

tasks.named<Jar>("bootJar") {
	archiveFileName.set("app.jar")
}

graalvmNative {
	binaries {
		named("main") {
			imageName.set("app")
			mainClass.set("no.nav.reops.InnblikkBackendApplicationKt")
		}
	}
	binaries.all {
		buildArgs.addAll(
			"-H:+ReportExceptionStackTraces",

			// Strip debug symbols from the binary
			"-H:-IncludeMethodData",

			// Optimize for size over peak throughput
			"-Os",
		)

		if (System.getenv("CI").toBoolean()) {
			buildArgs.add("-J-Xmx32g")
		} else {
			buildArgs.add("-J-Xmx6g")
		}
	}
	// Zonky embedded-database-spring-test is incompatible with Spring AOT code generation
	testSupport.set(false)
}

tasks.named("processTestAot") {
	enabled = false
}

// Native images bake @ConditionalOnProperty/@Profile bean decisions in at AOT-processing
// time, not at actual runtime (see application.yaml). The native binary only ever runs as
// this app in Kubernetes (see Dockerfile + docker-compose.yaml's "native" profile, which
// exercises the same binary), so AOT must resolve conditions as if "kubernetes" were
// active - otherwise application-kubernetes.yaml's overrides never take effect and the
// wrong JwtDecoder bean gets compiled in permanently.
tasks.named<org.springframework.boot.gradle.tasks.aot.ProcessAot>("processAot") {
	systemProperty("spring.profiles.active", "kubernetes")
	// Only the *presence* of issuer-uri matters for AOT's condition evaluation - the actual
	// value below is discarded, since NAIS injects the real one as an env var at container
	// runtime. But the condition eagerly resolves this placeholder during AOT processing
	// itself (before any runtime env vars exist), so it needs *some* non-empty value here
	// or processAot fails outright with an unresolved-placeholder error.
	environment("AZURE_OPENID_CONFIG_ISSUER", "https://aot-build-placeholder.invalid")
}

tasks.register<Exec>("generateChangelog") {
	group = "documentation"
	description = "Generates CHANGELOG.md from Conventional Commits using git-cliff (no versioning)."
	commandLine(
		"bash", "-lc",
		"""
        set -euo pipefail
        git cliff --config cliff.toml --output CHANGELOG.md
        """.trimIndent()
	)
}
