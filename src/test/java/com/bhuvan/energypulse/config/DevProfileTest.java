package com.bhuvan.energypulse.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@Import(TestDatabase.class)
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@ExtendWith(OutputCaptureExtension.class)
class DevProfileTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void servesPagesFromSourceAndLogsDetails(CapturedOutput output) throws Exception {
        mvc.perform(post("/homes").param("name", "My flat"));

        mvc.perform(get("/homes/1")).andExpect(status().isOk())
                .andExpect(content().string(containsString("My flat")));
        mvc.perform(get("/css/style.css")).andExpect(status().isOk());

        assertThat(output).contains("Added home 1", "Overview for home 1 from 0 readings")
                .doesNotContain("My flat");
    }
}
