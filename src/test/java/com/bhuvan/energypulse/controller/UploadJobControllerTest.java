package com.bhuvan.energypulse.controller;

import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.bhuvan.energypulse.config.TestDatabase;
import com.bhuvan.energypulse.exception.UploadQueueFullException;
import com.bhuvan.energypulse.service.UploadJobService;

@SpringBootTest
@Import(TestDatabase.class)
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class UploadJobControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoSpyBean
    private UploadJobService service;

    @BeforeEach
    void twoHomes() throws Exception {
        mvc.perform(post("/homes").param("name", "My flat"));
        mvc.perform(post("/homes").param("name", "My house"));
    }

    private ResultActions upload(long homeId, String csv) throws Exception {
        return mvc.perform(multipart("/api/homes/" + homeId + "/uploads")
                .file(new MockMultipartFile("file", "meter.csv", "text/csv", csv.getBytes())));
    }

    private void waitForStatus(String url, String expected) {
        await().atMost(10, TimeUnit.SECONDS).untilAsserted(() ->
                mvc.perform(get(url)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value(expected)));
    }

    @Test
    void uploadIsAcceptedAndFinishesLater() throws Exception {
        upload(1, "Timestamp,Power_kW\n2025-01-01 00:00,0.5\n2025-01-01 00:15,?\n")
                .andExpect(status().isAccepted())
                .andExpect(header().string("Location", "/api/homes/1/uploads/1"))
                .andExpect(jsonPath("$.id").value(1));

        waitForStatus("/api/homes/1/uploads/1", "DONE");
        mvc.perform(get("/api/homes/1/uploads/1"))
                .andExpect(jsonPath("$.percent").value(100))
                .andExpect(jsonPath("$.result.added").value(1))
                .andExpect(jsonPath("$.result.skipped").value(1))
                .andExpect(jsonPath("$.error").value(nullValue()));
        mvc.perform(get("/api/homes/1/readings")).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void badFileShowsItsLineInTheJob() throws Exception {
        upload(1, "Timestamp,Power_kW\n2025-01-01 00:00,lots\n").andExpect(status().isAccepted());

        waitForStatus("/api/homes/1/uploads/1", "FAILED");
        mvc.perform(get("/api/homes/1/uploads/1"))
                .andExpect(jsonPath("$.error").value("Line 2: the power 'lots' isn't a number."));
    }

    @Test
    void unknownHomeOrJobIs404() throws Exception {
        upload(1, "Timestamp,Power_kW\n2025-01-01 00:00,0.5\n");

        upload(42, "Timestamp,Power_kW\n2025-01-01 00:00,0.5\n").andExpect(status().isNotFound());
        mvc.perform(get("/api/homes/1/uploads/9")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("No upload with id 9 for this home."));
        mvc.perform(get("/api/homes/2/uploads/1")).andExpect(status().isNotFound());
    }

    @Test
    void uploadWithoutAFileIs400() throws Exception {
        mvc.perform(multipart("/api/homes/1/uploads")).andExpect(status().isBadRequest());
    }

    @Test
    void fullQueueIs503() throws Exception {
        doThrow(new UploadQueueFullException()).when(service).submit(eq(1L), any());

        upload(1, "Timestamp,Power_kW\n2025-01-01 00:00,0.5\n")
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value("Too many uploads are waiting. Try again in a minute."));
    }
}
