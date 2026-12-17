package com.dsatracker.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class DatabaseUrlTest {

    @Test
    void translatesRenderStyleUrl() {
        var p = DatabaseUrlEnvironmentPostProcessor.translate("postgres://alice:s3cret@dpg-abc.render.com:5432/dsa");
        assertThat(p).containsEntry("spring.datasource.url", "jdbc:postgresql://dpg-abc.render.com:5432/dsa")
                .containsEntry("spring.datasource.username", "alice")
                .containsEntry("spring.datasource.password", "s3cret");
    }

    @Test
    void translatesNeonUrl_defaultsThePort_keepsSslmode_dropsChannelBinding() {
        var p = DatabaseUrlEnvironmentPostProcessor.translate(
                "postgresql://bob:pw@ep-cool-123.us-east-2.aws.neon.tech/neondb?sslmode=require&channel_binding=require");
        assertThat(p).containsEntry("spring.datasource.url",
                "jdbc:postgresql://ep-cool-123.us-east-2.aws.neon.tech:5432/neondb?sslmode=require");
    }

    @Test
    void jdbcUrlsPassThrough() {
        var p = DatabaseUrlEnvironmentPostProcessor.translate("jdbc:postgresql://h:5432/d");
        assertThat(p).containsOnlyKeys("spring.datasource.url");
    }
}
