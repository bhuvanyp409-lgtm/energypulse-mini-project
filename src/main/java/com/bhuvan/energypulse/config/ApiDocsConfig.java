package com.bhuvan.energypulse.config;

import java.util.Arrays;

import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;

@Configuration
public class ApiDocsConfig {

    @Bean
    OpenAPI apiInfo() {
        return new OpenAPI().info(new Info()
                .title("EnergyPulse API")
                .version("0.1")
                .description("Homes, meter readings, CSV uploads, usage overviews, forecast model scores and forecasts."));
    }

    /** springdoc lists file uploads as JSON unless the mapping says what it consumes. */
    @Bean
    OperationCustomizer uploadsAreForms() {
        return (operation, handler) -> {
            boolean upload = Arrays.stream(handler.getMethodParameters())
                    .anyMatch(parameter -> parameter.getParameterType() == MultipartFile.class);
            if (upload) {
                Content content = operation.getRequestBody().getContent();
                operation.getRequestBody().setContent(new Content().addMediaType(
                        MediaType.MULTIPART_FORM_DATA_VALUE, content.values().iterator().next()));
            }
            return operation;
        };
    }
}
