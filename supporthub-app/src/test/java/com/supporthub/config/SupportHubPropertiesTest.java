package com.supporthub.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.validation.autoconfigure.ValidationAutoConfiguration;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.SystemEnvironmentPropertySource;

import java.net.URI;
import java.time.Duration;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.core.env.StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME;

/**
 * Binding and validation of {@link SupportHubProperties}, without starting the application.
 */
class SupportHubPropertiesTest {

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(SupportHubProperties.class)
    static class Config {
    }

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ValidationAutoConfiguration.class))
            .withUserConfiguration(Config.class)
            .withPropertyValues("supporthub.security.remember-me-key=" + "k".repeat(32));

    @Test
    void defaultsApplyWhenNothingIsConfigured() {
        runner.run(context -> {
            SupportHubProperties props = context.getBean(SupportHubProperties.class);
            assertThat(props.pageSize()).isEqualTo(20);
            assertThat(props.urgentResponseTarget()).isEqualTo(Duration.ofHours(4));
            assertThat(props.directory().baseUrl())
                    .isEqualTo(URI.create("http://localhost:8089"));
            assertThat(props.directory().timeout()).isEqualTo(Duration.ofSeconds(2));
        });
    }

    @Test
    void durationsAcceptSimpleAndIsoFormats() {
        runner.withPropertyValues("supporthub.urgent-response-target=90m",
                        "supporthub.directory.timeout=PT0.5S")
                .run(context -> {
                    SupportHubProperties props = context.getBean(SupportHubProperties.class);
                    assertThat(props.urgentResponseTarget()).isEqualTo(Duration.ofMinutes(90));
                    assertThat(props.directory().timeout()).isEqualTo(Duration.ofMillis(500));
                });
    }

    @Test
    void environmentVariablesBindThroughRelaxedNames() {
        // The name matters: Boot maps names like BASEURL only for "systemEnvironment".
        var env = new SystemEnvironmentPropertySource(
                SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME, Map.of(
                "SUPPORTHUB_PAGE_SIZE", "30",
                "SUPPORTHUB_DIRECTORY_BASEURL", "https://directory.example"));
        runner.withInitializer(ctx -> ctx.getEnvironment().getPropertySources().addFirst(env))
                .run(context -> {
                    SupportHubProperties props = context.getBean(SupportHubProperties.class);
                    assertThat(props.pageSize()).isEqualTo(30);
                    assertThat(props.directory().baseUrl())
                            .isEqualTo(URI.create("https://directory.example"));
                });
    }

    @Test
    void invalidValuesStopTheApplicationFromStarting() {
        runner.withPropertyValues("supporthub.page-size=500")
                .run(context -> assertThat(context).hasFailed()
                        .getFailure().rootCause()
                        .hasMessageContaining("supporthub.page-size")
                        .hasMessageContaining("must be less than or equal to 100"));
    }

    @Test
    void aMissingSecretIsReportedAtStartup() {
        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(ValidationAutoConfiguration.class))
                .withUserConfiguration(Config.class)
                .run(context -> assertThat(context).hasFailed()
                        .getFailure().rootCause()
                        .hasMessageContaining("supporthub.security.rememberMeKey")
                        .hasMessageContaining("must not be blank"));
    }
}
