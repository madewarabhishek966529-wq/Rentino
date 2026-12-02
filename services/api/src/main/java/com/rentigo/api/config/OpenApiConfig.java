package com.rentigo.api.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI rentigoOpenAPI() {
        return new OpenAPI()
            .addServersItem(new Server().url("/api/v1").description("API v1"))
            .info(new Info()
                .title("Rentigo API")
                .version("1.0")
                .description("Self-drive car rental marketplace API"));
    }
}