package com.techtask.jobs.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Jobs Scrapper API")
                        .description("Job listings scraped from jobs.techstars.com with filtering and pagination")
                        .version("1.0.0"));
    }
}
