package jejeyiya.mopl.content.global.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.config.ConfigDataEnvironmentPostProcessor;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

@Order(ConfigDataEnvironmentPostProcessor.ORDER - 1)
public final class ContentDatabaseConfigLocation implements EnvironmentPostProcessor {

    private static final String ADDITIONAL_LOCATIONS = "spring.config.additional-location";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        List<String> externalLocations = Binder.get(environment)
                .bind(ADDITIONAL_LOCATIONS, Bindable.listOf(String.class))
                .orElseGet(List::of);

        // Load the module defaults before any explicitly supplied locations.
        List<String> locations = new ArrayList<>();
        locations.add("classpath:/config/content-database.yaml");
        locations.addAll(externalLocations);
        environment.getPropertySources().addFirst(new MapPropertySource(
                "contentDatabaseConfigLocation", Map.of(ADDITIONAL_LOCATIONS, String.join(",", locations))));
    }
}
