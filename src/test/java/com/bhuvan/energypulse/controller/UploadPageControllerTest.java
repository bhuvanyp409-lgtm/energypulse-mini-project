package com.bhuvan.energypulse.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.bhuvan.energypulse.config.TestDatabase;
import com.bhuvan.energypulse.dto.CsvUploadResponse;
import com.bhuvan.energypulse.dto.UploadJobResponse;
import com.bhuvan.energypulse.exception.UploadNotFoundException;
import com.bhuvan.energypulse.model.UploadStatus;
import com.bhuvan.energypulse.service.UploadJobService;

@SpringBootTest
@Import(TestDatabase.class)
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class UploadPageControllerTest {

    private static final String REFRESH = "http-equiv=\"refresh\"";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private UploadJobService uploads;

    @BeforeEach
    void aHome() throws Exception {
        mvc.perform(post("/homes").param("name", "My flat"));
    }

    private String page(UploadStatus status, int percent, CsvUploadResponse result, String error) throws Exception {
        when(uploads.get(1, 1)).thenReturn(new UploadJobResponse(1, 1, status, percent, result, error));
        return mvc.perform(get("/homes/1/uploads/1"))
                .andExpect(status().isOk())
                .andExpect(view().name("upload"))
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void runningUploadShowsProgressAndRefreshes() throws Exception {
        assertThat(page(UploadStatus.RUNNING, 42, null, null))
                .contains(REFRESH, "value=\"42\"", "Reading your file.")
                .doesNotContain("Upload finished.", "Nothing was saved.");
    }

    @Test
    void waitingUploadSaysSo() throws Exception {
        assertThat(page(UploadStatus.QUEUED, 0, null, null)).contains(REFRESH, "Waiting for another upload");
    }

    @Test
    void finishedUploadShowsTheCountsAndStopsRefreshing() throws Exception {
        assertThat(page(UploadStatus.DONE, 100, new CsvUploadResponse(1, 5000, 12, 3, 5012), null))
                .contains("Upload finished.", "<dd>5000</dd>", "<dd>12</dd>", "<dd>3</dd>")
                .doesNotContain(REFRESH, "<progress");
    }

    @Test
    void failedUploadShowsTheProblem() throws Exception {
        assertThat(page(UploadStatus.FAILED, 60, null, "Line 7: the power isn't a number."))
                .contains("Line 7: the power isn&#39;t a number.", "Nothing was saved.")
                .doesNotContain(REFRESH);
    }

    @Test
    void unknownUploadGoesBackToTheReadings() throws Exception {
        when(uploads.get(1, 9)).thenThrow(new UploadNotFoundException(9));

        mvc.perform(get("/homes/1/uploads/9"))
                .andExpect(redirectedUrl("/homes/1/readings"))
                .andExpect(flash().attribute("uploadError", "That upload isn't listed any more."));
        mvc.perform(get("/homes/42/uploads/1")).andExpect(redirectedUrl("/"));
    }
}
