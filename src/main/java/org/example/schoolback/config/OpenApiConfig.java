package org.example.schoolback.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;

import java.io.IOException;

@Configuration
public class OpenApiConfig {

    private static final String BASIC_AUTH = "basicAuth";

    @Bean
    public OpenAPI schoolBackOpenAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("School Back API")
                .description("Документация API School Back")
                .version("v1"))
            //вход по логину и паролю: даёт в Swagger кнопку «Authorize», без неё
            //нельзя проверять запросы от разных пользователей — браузер помнит только одного
            .components(new Components().addSecuritySchemes(BASIC_AUTH,
                new SecurityScheme()
                    .type(SecurityScheme.Type.HTTP)
                    .scheme("basic")))
            .addSecurityItem(new SecurityRequirement().addList(BASIC_AUTH));
    }

    @EventListener(ApplicationReadyEvent.class)
    public void openBrowserOnStartup() {
        String swaggerUrl = "http://localhost:8080/swagger-ui/index.html";
        String os = System.getProperty("os.name").toLowerCase();
        String[] command;
        if (os.contains("win")) {
            command = new String[]{"cmd", "/c", "start", swaggerUrl};
        } else if (os.contains("mac")) {
            command = new String[]{"open", swaggerUrl};
        } else {
            command = new String[]{"xdg-open", swaggerUrl};
        }
        try {
            Runtime.getRuntime().exec(command);
            System.out.println("Swagger UI открыт по адресу " + swaggerUrl);
        } catch (IOException e) {
            System.err.println("Не удалось открыть Swagger UI в браузере. " + e.getMessage());
        }
    }
}


