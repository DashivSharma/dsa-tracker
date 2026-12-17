package com.dsatracker.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Describes the API in the generated spec and adds the "Authorize" button for the Bearer token. */
@Configuration
public class OpenApiConfig {

    private static final String BEARER = "bearerAuth";

    @Bean
    OpenAPI openApi() {
        return new OpenAPI()
                .info(new Info().title("DSA tracker API").version("1.0.0")
                        .description("180-day, one-question-a-day DSA plan. Register or log in, copy the token, click Authorize."))
                .components(new Components().addSecuritySchemes(BEARER,
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                // Applies to every endpoint; public ones opt out with @SecurityRequirements.
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }
}
