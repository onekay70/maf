package com.example.myapp.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("MyApp API")
                        .version("v1")
                        .description("""
                                API pentadbiran (peranan ADMIN sahaja).
                                1) POST /api/auth/login  (jika MFA aktif, sahkan OTP melalui POST /api/auth/verify-otp)
                                2) Salin accessToken, klik butang Authorize, tampal token.
                                """))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")));
    }
}
