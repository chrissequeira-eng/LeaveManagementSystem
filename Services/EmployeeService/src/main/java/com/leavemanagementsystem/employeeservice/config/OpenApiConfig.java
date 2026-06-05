package com.leavemanagementsystem.employeeservice.config;

import com.leavemanagementsystem.employeeservice.security.GatewayHeaderAuthFilter;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI employeeOpenApi() {
        final String gatewayAuth = "GatewayHeaders";

        return new OpenAPI()
                .info(new Info()
                        .title("Leave Management — Employee API")
                        .description("Employee service. Authenticated via API Gateway forwarded headers (no JWT in this service).")
                        .version("1.0"))
                .addSecurityItem(new SecurityRequirement().addList(gatewayAuth))
                .components(new Components()
                        .addSecuritySchemes(gatewayAuth, new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER)
                                .name(GatewayHeaderAuthFilter.USER_ID_HEADER)
                                .description("Requires X-User-Id, X-User-Email, and X-User-Role from API Gateway")));
    }
}
