package com.bhuvan.energypulse.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDateTime;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.bhuvan.energypulse.config.TestDatabase;

@SpringBootTest
@Import(TestDatabase.class)
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
@ExtendWith(OutputCaptureExtension.class)
class ReadingPageControllerTest {

    @Autowired
    private MockMvc mvc;

    @BeforeEach
    void aHome() throws Exception {
        mvc.perform(post("/homes").param("name", "My flat"));
    }

    @Test
    void homesListLinksToTheReadingsPage() throws Exception {
        mvc.perform(get("/"))
                .andExpect(content().string(containsString("href=\"/homes/1/readings\"")));
    }

    @Test
    void emptyHomeSaysNoReadingsYet() throws Exception {
        mvc.perform(get("/homes/1/readings"))
                .andExpect(status().isOk())
                .andExpect(view().name("readings"))
                .andExpect(content().string(containsString("My flat")))
                .andExpect(content().string(containsString("No readings yet")));
    }

    @Test
    void addingAReadingRedirectsAndShowsItInTheTable() throws Exception {
        mvc.perform(post("/homes/1/readings").param("timestamp", "2025-01-01T19:30").param("kw", "1.25"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/homes/1/readings"))
                .andExpect(flash().attribute("message", "Saved 1.25 kW at 2025-01-01T19:30."));

        mvc.perform(get("/homes/1/readings"))
                .andExpect(content().string(containsString("1 reading stored, from 1 Jan 2025, 19:30")))
                .andExpect(content().string(containsString("Wed 1 Jan 2025, 19:30")))
                .andExpect(content().string(containsString("1.250")));
    }

    @Test
    void negativePowerShowsTheErrorOnThePage() throws Exception {
        mvc.perform(post("/homes/1/readings").param("timestamp", "2025-01-01T19:30").param("kw", "-2"))
                .andExpect(status().isOk())
                .andExpect(view().name("readings"))
                .andExpect(content().string(containsString("Power can&#39;t be negative.")));
    }

    @Test
    void filterHidesReadingsOutsideTheRange() throws Exception {
        mvc.perform(post("/homes/1/readings").param("timestamp", "2025-01-01T10:00").param("kw", "1"));
        mvc.perform(post("/homes/1/readings").param("timestamp", "2025-03-01T10:00").param("kw", "2"));

        mvc.perform(get("/homes/1/readings").param("from", "2025-02-01"))
                .andExpect(content().string(containsString("Sat 1 Mar 2025")))
                .andExpect(content().string(not(containsString("Wed 1 Jan 2025"))));
        mvc.perform(get("/homes/1/readings").param("from", "2026-01-01"))
                .andExpect(content().string(containsString("No readings in that range.")));
    }

    @Test
    void reversedRangeShowsAMessageNotAnErrorPage() throws Exception {
        mvc.perform(get("/homes/1/readings").param("from", "2025-03-01").param("to", "2025-01-01"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("is after")))
                .andExpect(content().string(containsString("Showing all readings instead.")));
    }

    @Test
    void tableCanBeSortedAndPagedWithinARange() throws Exception {
        String rows = IntStream.range(0, 201)
                .mapToObj(i -> LocalDateTime.parse("2025-01-01T00:00").plusMinutes(i) + "," + (i + 1))
                .collect(Collectors.joining("\n"));
        uploadCsv(1, "Timestamp,Power_W\n" + rows.replace('T', ' '));

        mvc.perform(get("/homes/1/readings").param("from", "2025-01-01").param("sort", "kw,desc"))
                .andExpect(content().string(containsString(">0.201<")))
                .andExpect(content().string(not(containsString(">0.001<"))))
                .andExpect(content().string(containsString("Page 1 of 2")))
                .andExpect(content().string(containsString(
                        "href=\"/homes/1/readings?from=2025-01-01&amp;to=&amp;sort=kw,desc&amp;page=1\"")));
        mvc.perform(get("/homes/1/readings").param("sort", "kw,desc").param("page", "1"))
                .andExpect(content().string(containsString(">0.001<")))
                .andExpect(content().string(containsString("Previous")));
    }

    @Test
    void unknownSortShowsAMessageNotAnErrorPage() throws Exception {
        mvc.perform(get("/homes/1/readings").param("sort", "colour"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Can&#39;t sort by &#39;colour&#39;.")));
    }

    @Test
    void unknownHomeGoesBackToTheList() throws Exception {
        mvc.perform(get("/homes/42/readings"))
                .andExpect(redirectedUrl("/"))
                .andExpect(flash().attribute("error", "That home doesn't exist any more."));
    }

    private ResultActions uploadCsv(long homeId, String csv) throws Exception {
        return mvc.perform(multipart("/homes/" + homeId + "/readings/csv")
                .file(new MockMultipartFile("file", "meter.csv", "text/csv", csv.getBytes())));
    }

    @Test
    void pageHasAnUploadForm() throws Exception {
        mvc.perform(get("/homes/1/readings"))
                .andExpect(content().string(containsString("action=\"/homes/1/readings/csv\"")))
                .andExpect(content().string(containsString("enctype=\"multipart/form-data\"")));
    }

    @Test
    void uploadingACsvRedirectsWithTheCounts() throws Exception {
        uploadCsv(1, "Timestamp,Power_W\n2025-01-01 19:30,1250\n2025-01-01 19:45,?\n")
                .andExpect(redirectedUrl("/homes/1/readings"))
                .andExpect(flash().attribute("message", "Uploaded: 1 added, 1 skipped with no power value."));

        mvc.perform(get("/homes/1/readings")).andExpect(content().string(containsString("1.250")));
    }

    @Test
    void badCsvShowsTheLineNextToTheFileBox() throws Exception {
        String problem = "Line 2: the power 'lots' isn't a number. Nothing was saved.";
        uploadCsv(1, "Timestamp,Power_kW\n2025-01-01 19:30,lots\n")
                .andExpect(redirectedUrl("/homes/1/readings"))
                .andExpect(flash().attribute("uploadError", problem));

        mvc.perform(get("/homes/1/readings").flashAttr("uploadError", problem))
                .andExpect(content().string(containsString("Line 2: the power &#39;lots&#39; isn&#39;t a number.")));
    }

    @Test
    void uploadWithNoFileChosenAsksForOne() throws Exception {
        uploadCsv(1, "").andExpect(redirectedUrl("/homes/1/readings"))
                .andExpect(flash().attribute("uploadError", "Choose a CSV file with readings in it."));
    }

    @Test
    void uploadToUnknownHomeGoesBackToTheList() throws Exception {
        uploadCsv(42, "Timestamp,Power_kW\n2025-01-01 19:30,1\n").andExpect(redirectedUrl("/"));
    }

    @Test
    void uploadIsLoggedWithItsCounts(CapturedOutput output) throws Exception {
        uploadCsv(1, "Timestamp,Power_W\n2025-01-01 19:30,1250\n2025-01-01 19:45,?\n");

        assertThat(output).contains("CSV upload for home 1: 1 added, 0 replaced, 1 skipped")
                .doesNotContain("readings saved");
    }

    @Test
    void largeCsvGoesToItsProgressPage() throws Exception {
        String csv = "Timestamp,Power_kW\n" + "2025-01-01 19:30,1.25\n".repeat(50_000);

        uploadCsv(1, csv).andExpect(redirectedUrl("/homes/1/uploads/1"));
        uploadCsv(42, csv).andExpect(redirectedUrl("/"));
    }
}
