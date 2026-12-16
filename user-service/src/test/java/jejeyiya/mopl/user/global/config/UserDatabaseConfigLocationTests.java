package jejeyiya.mopl.user.global.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.context.annotation.Configuration;

class UserDatabaseConfigLocationTests {

    @Test
    void keepsTheUserDatabaseWhenAnExternalConfigOnlySetsLogging(@TempDir Path directory) throws IOException {
        Path externalConfig = directory.resolve("logging.properties");
        Files.writeString(externalConfig, "logging.level.root=ERROR\n");

        SpringApplication application = new SpringApplication(ConfigProbe.class);
        application.setWebApplicationType(WebApplicationType.NONE);
        try (var context = application.run(
                "--spring.profiles.active=dev",
                "--spring.config.additional-location=" + externalConfig.toUri(),
                "--MOPL_DB_HOST=127.0.0.1",
                "--MOPL_DB_PORT=3307")) {
            var environment = context.getEnvironment();
            assertThat(environment.getProperty("logging.level.root")).isEqualTo("ERROR");
            assertThat(environment.getProperty("spring.datasource.url"))
                    .isEqualTo("jdbc:mysql://127.0.0.1:3307/mopl_user");
            assertThat(environment.getProperty("spring.datasource.username")).isEqualTo("mopl_user");
        }
    }

    @Test
    void usesTheProductionDatabaseWhenDevAndProdAreActive() {
        SpringApplication application = new SpringApplication(ConfigProbe.class);
        application.setWebApplicationType(WebApplicationType.NONE);
        try (var context = application.run(
                "--spring.profiles.active=dev,prod",
                "--MOPL_DB_HOST=production.example",
                "--MOPL_DB_PORT=3306",
                "--MOPL_DB_NAME=production",
                "--MOPL_DB_USERNAME=production_user")) {
            var environment = context.getEnvironment();
            assertThat(environment.getProperty("spring.datasource.url"))
                    .isEqualTo("jdbc:mysql://production.example:3306/production");
            assertThat(environment.getProperty("spring.datasource.username")).isEqualTo("production_user");
        }
    }

    @Configuration(proxyBeanMethods = false)
    static class ConfigProbe {
    }
}
