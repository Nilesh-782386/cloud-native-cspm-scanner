package com.nilesh.cspm_scanner.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI cspmScannerOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("CSPM Scanner API")
                        .version("1.0.0")
                        .description("Local Kubernetes Cloud-Native Security Posture Management API"));
    }
}
