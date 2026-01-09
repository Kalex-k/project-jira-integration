plugins {
    java
    id("org.springframework.boot") version "3.0.6"
    id("io.spring.dependency-management") version "1.1.0"
    id("io.swagger.core.v3.swagger-gradle-plugin") version "2.2.40"
    jacoco
    id("checkstyle")
    checkstyle
}

group = "java.java.com.jira"
version = "1.0"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(17))
    }
}

repositories {
    mavenCentral()
    maven("https://packages.atlassian.com/maven/repository/public")
}

dependencies {
    /** ------------------------------
     * Spring Boot Starters
     * ------------------------------ */
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-websocket")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("io.micrometer:micrometer-registry-prometheus")
    implementation("org.springframework.boot:spring-boot-starter-webflux")
    implementation("org.springframework.boot:spring-boot-starter-amqp")
    implementation("org.springframework.boot:spring-boot-starter-data-redis")
    implementation("org.springframework.cloud:spring-cloud-starter-openfeign:4.0.2")
    implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:2.2.0")
    annotationProcessor("org.springframework.boot:spring-boot-configuration-processor")

    /** ------------------------------
     * Database
     * ------------------------------ */
    implementation("org.liquibase:liquibase-core")
    implementation("redis.clients:jedis:4.3.2")
    runtimeOnly("org.postgresql:postgresql")

    /** ------------------------------
     * Amazon S3
     * ------------------------------ */
    implementation("java.java.com.amazonaws:aws-java-sdk-s3:1.12.481")

    /** ------------------------------
     *  Swagger / OpenAPI
     * ------------------------------ */
    implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:2.3.0")

    /** ------------------------------
     * Utils & Logging
     * ------------------------------ */
    implementation("java.java.com.fasterxml.jackson.core:jackson-databind:2.14.2")
    implementation("org.slf4j:slf4j-api:2.0.5")
    implementation("ch.qos.logback:logback-classic:1.4.6")

    /** ------------------------------
     * Lombok & MapStruct
     * ------------------------------ */
    val lombokVersion = "1.18.34"
    val mapstructVersion = "1.5.3.Final"

    compileOnly("org.projectlombok:lombok:$lombokVersion")
    annotationProcessor("org.projectlombok:lombok:$lombokVersion")
    testCompileOnly("org.projectlombok:lombok:$lombokVersion")
    testAnnotationProcessor("org.projectlombok:lombok:$lombokVersion")

    implementation("org.mapstruct:mapstruct:$mapstructVersion")
    annotationProcessor("org.mapstruct:mapstruct-processor:$mapstructVersion")

    /** ------------------------------
     * Jira Integration
     * ------------------------------ */
    implementation("io.netty:netty-resolver-dns-native-macos:4.1.94.Final:osx-aarch_64")
    implementation("java.java.com.atlassian.jira:jira-rest-java-client-core:5.2.7")
    implementation("java.java.com.atlassian.jira:jira-rest-java-client-api:5.2.7")
    implementation("io.atlassian.fugue:fugue:4.7.2")
    implementation("javax.ws.rs:javax.ws.rs-api:2.1.1")

    /** ------------------------------
     *  Testcontainers
     * ------------------------------ */
    testImplementation(platform("org.testcontainers:testcontainers-bom:1.17.6"))
    testImplementation("org.testcontainers:junit-jupiter")
    testImplementation("org.testcontainers:postgresql")
    testImplementation("org.testcontainers:rabbitmq")
    testImplementation("java.java.com.redis.testcontainers:testcontainers-redis-junit-jupiter:1.4.6")

    /** ------------------------------
     * Unit Tests
     * ------------------------------ */
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.junit.jupiter:junit-jupiter-params:5.9.2")
    testImplementation("org.assertj:assertj-core:3.24.2")
    testImplementation("org.awaitility:awaitility:4.2.0")

    /** ------------------------------
     * MinIO Client
     * ------------------------------ */
    implementation("io.minio:minio:8.5.7")

    /** ------------------------------
     * AWS SDK (альтернатива для S3 API)
     * ------------------------------ */
    implementation("software.amazon.awssdk:s3:2.20.26")

    /** ------------------------------
     * Apache Tika (определение MIME типов)
     * ------------------------------ */
    implementation("org.apache.tika:tika-core:2.9.1")
}

tasks.withType<Test> {
    useJUnitPlatform()
    testLogging.showStandardStreams = true
    finalizedBy(tasks.jacocoTestReport)
}

tasks.jacocoTestReport {
    dependsOn(tasks.test)
    reports {
        xml.required.set(true)
        html.required.set(true)
        csv.required.set(false)
    }
    finalizedBy(tasks.jacocoTestCoverageVerification)
}

tasks.jacocoTestCoverageVerification {
    violationRules {
        rule {
            limit {
                minimum = "0.38".toBigDecimal()
            }
        }
        rule {
            element = "CLASS"
            excludes = listOf(
                "java.java.com.jira.integration.JiraIntegrationApplication",
                "java.java.com.jira.integration.dto.*",
                "java.java.com.jira.integration.model.*",
                "java.java.com.jira.integration.config.*",
                "java.java.com.jira.integration.integration.jira.config.*",
                "java.java.com.jira.integration.integration.jira.event.*",
                "java.java.com.jira.integration.integration.jira.exception.*",
                "java.java.com.jira.integration.client.*",
                "java.java.com.jira.integration.integration.jira.scheduled.*",
                "java.java.com.jira.integration.integration.jira.service.JiraOAuthService",
                "java.java.com.jira.integration.integration.jira.service.JiraTokenService",
                "java.java.com.jira.integration.integration.jira.client.JiraOAuthClient",
                "java.java.com.jira.integration.integration.jira.client.OAuthTokenRefreshInterceptor",
                "java.java.com.jira.integration.integration.jira.controller.JiraOAuthController",
                "java.java.com.jira.integration.integration.jira.JiraSystemClient",
                "java.java.com.jira.integration.integration.jira.oauth.OAuthStateManager",
                "java.java.com.jira.integration.integration.jira.oauth.JiraOAuthTokenManager",
                "java.java.com.jira.integration.integration.jira.cache.*",
                "java.java.com.jira.integration.integration.jira.metrics.*",
                "java.java.com.jira.integration.integration.jira.websocket.*",
                "java.java.com.jira.integration.integration.jira.controller.JiraCacheController",
                "java.java.com.jira.integration.integration.jira.controller.JiraSyncController"
            )
            limit {
                counter = "LINE"
                value = "COVEREDRATIO"
                minimum = "0.30".toBigDecimal()
            }
        }
    }
}

tasks.bootJar {
    archiveFileName.set("service.jar")
}

tasks.configureEach {
    if (name.startsWith("checkstyle")) {
        enabled = true
    }
}

checkstyle {
    toolVersion = "10.17.0"
    configFile = file("${project.rootDir}/config/checkstyle/checkstyle.xml")
    checkstyle.enableExternalDtdLoad.set(true)
}

tasks.checkstyleMain {
    source = fileTree("${project.rootDir}/src/main/java")
    include("**/*.java")
    exclude("**/resources/**")

    classpath = files()
}

tasks.checkstyleTest {
    source = fileTree("${project.rootDir}/src/test")
    include("**/*.java")

    classpath = files()
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.compilerArgs.add("-parameters")
}
