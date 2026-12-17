package com.dsatracker.config;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

/**
 * Render, Railway, Heroku and Neon hand out {@code DATABASE_URL=postgres://user:pass@host:5432/db}.
 * JDBC wants a different shape, so translate it unless the SPRING_DATASOURCE_* variables are already set.
 */
public class DatabaseUrlEnvironmentPostProcessor implements EnvironmentPostProcessor {

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment env, SpringApplication app) {
        String raw = env.getProperty("DATABASE_URL");
        if (raw == null || raw.isBlank() || env.getProperty("SPRING_DATASOURCE_URL") != null) {
            return;
        }
        env.getPropertySources().addFirst(new MapPropertySource("databaseUrl", translate(raw.trim())));
    }

    static Map<String, Object> translate(String raw) {
        Map<String, Object> props = new LinkedHashMap<>();
        if (raw.startsWith("jdbc:")) {
            props.put("spring.datasource.url", raw);
            return props;
        }
        URI uri = URI.create(raw);
        int port = uri.getPort() == -1 ? 5432 : uri.getPort();
        StringBuilder jdbc = new StringBuilder("jdbc:postgresql://").append(uri.getHost()).append(':').append(port).append(uri.getPath());
        String query = uri.getRawQuery();
        if (query != null) {
            // pgjdbc does not know channel_binding; Neon adds it to its connection strings.
            String kept = String.join("&", java.util.Arrays.stream(query.split("&"))
                    .filter(p -> !p.startsWith("channel_binding=")).toList());
            if (!kept.isEmpty()) jdbc.append('?').append(kept);
        }
        props.put("spring.datasource.url", jdbc.toString());
        String userInfo = uri.getUserInfo();
        if (userInfo != null) {
            int colon = userInfo.indexOf(':');
            props.put("spring.datasource.username", colon < 0 ? userInfo : userInfo.substring(0, colon));
            if (colon >= 0) props.put("spring.datasource.password", userInfo.substring(colon + 1));
        }
        return props;
    }
}
