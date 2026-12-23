plugins {
	java
	id("org.springframework.boot") version "3.5.16"
	id("io.spring.dependency-management") version "1.1.7"
}

group = "ru.sbrf"
version = "0.0.1-SNAPSHOT"

java {
	toolchain {
		languageVersion = JavaLanguageVersion.of(17)
	}
}

configurations {
	compileOnly {
		extendsFrom(configurations.annotationProcessor.get())
	}
}

repositories {
	mavenLocal {
		content { includeModule("ru.sbrf.sbof.mon", "prism-graphql") }
	}
	mavenCentral()
}

dependencies {
	implementation("ru.sbrf.sbof.mon:prism-graphql:0.0.1")
	implementation("org.springframework.boot:spring-boot-starter-data-jpa")
	implementation("org.springframework.boot:spring-boot-starter-web")
	implementation("com.flipkart.zjsonpatch:zjsonpatch:0.4.14")
	implementation("org.apache.commons:commons-lang3:3.20.0")
	implementation("com.fasterxml.uuid:java-uuid-generator:5.1.0")
	compileOnly("org.projectlombok:lombok:1.18.44")
	annotationProcessor("org.projectlombok:lombok:1.18.44")
	runtimeOnly("com.h2database:h2")
	testImplementation("org.springframework.boot:spring-boot-starter-test")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<Test> {
	useJUnitPlatform()
}
