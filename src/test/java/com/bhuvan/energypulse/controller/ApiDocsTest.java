package com.bhuvan.energypulse.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import com.bhuvan.energypulse.config.TestDatabase;
import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@Import(TestDatabase.class)
@AutoConfigureMockMvc
class ApiDocsTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping mappings;

    private String docs() throws Exception {
        return mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void theDocsListEveryApiEndpointAndNoWebPages() throws Exception {
        Set<String> expected = new TreeSet<>();
        mappings.getHandlerMethods().keySet().forEach(info -> info.getPatternValues().stream()
                .filter(path -> path.startsWith("/api/"))
                .forEach(path -> info.getMethodsCondition().getMethods()
                        .forEach(method -> expected.add(method.name().toLowerCase() + " " + path))));

        Map<String, Map<String, Object>> paths = JsonPath.read(docs(), "$.paths");
        Set<String> documented = new TreeSet<>();
        paths.forEach((path, methods) -> methods.keySet().forEach(method -> documented.add(method + " " + path)));

        assertThat(documented).hasSizeGreaterThanOrEqualTo(13).isEqualTo(expected);
    }

    @Test
    void theDocsShowPagingUploadsAndStatuses() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.paths['/api/homes'].get.parameters[*].name",
                        containsInAnyOrder("search", "page", "size", "sort")))
                .andExpect(jsonPath("$.paths['/api/homes'].post.responses['201']").exists())
                .andExpect(jsonPath("$.paths['/api/homes/{id}'].delete.responses['204']").exists())
                .andExpect(jsonPath("$.paths['/api/homes/{homeId}/readings/csv'].post.requestBody"
                        + ".content['multipart/form-data'].schema.properties.file.format").value("binary"))
                .andExpect(jsonPath("$.paths['/api/homes/{homeId}/uploads'].post.requestBody"
                        + ".content['multipart/form-data'].schema.properties.file.format").value("binary"))
                .andExpect(jsonPath("$.paths['/api/homes/{homeId}/uploads'].post.responses['202']").exists());
    }

    @Test
    void swaggerUiOpens() throws Exception {
        mvc.perform(get("/swagger-ui.html")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }
}
