package com.bhuvan.energypulse.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.bhuvan.energypulse.config.TestDatabase;

@SpringBootTest
@Import(TestDatabase.class)
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ReadingControllerTest {

    private static final String TWO_READINGS = """
            [ {"timestamp": "2025-01-01T00:15", "kw": 0.69},
              {"timestamp": "2025-01-01T00:00", "kw": 0.57} ]""";

    @Autowired
    private MockMvc mvc;

    @BeforeEach
    void twoHomes() throws Exception {
        for (String name : new String[] {"Flat", "Parents"}) {
            mvc.perform(post("/api/homes").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"name\": \"" + name + "\"}"));
        }
    }

    private ResultActions postReadings(long homeId, String json) throws Exception {
        return mvc.perform(post("/api/homes/" + homeId + "/readings")
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void addReturns201WithCounts() throws Exception {
        postReadings(1, TWO_READINGS)
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/homes/1/readings"))
                .andExpect(jsonPath("$.homeId").value(1))
                .andExpect(jsonPath("$.added").value(2))
                .andExpect(jsonPath("$.replaced").value(0))
                .andExpect(jsonPath("$.total").value(2));
    }

    @Test
    void readingsComeBackSortedAsIsoTimes() throws Exception {
        postReadings(1, TWO_READINGS);

        mvc.perform(get("/api/homes/1/readings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].timestamp").value("2025-01-01T00:00:00"))
                .andExpect(jsonPath("$[0].kw").value(0.57));
    }

    @Test
    void home1ReadingsCannotBeReadFromHome2() throws Exception {
        postReadings(1, TWO_READINGS);

        mvc.perform(get("/api/homes/2/readings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void dateFilterAndEmptyRange() throws Exception {
        postReadings(1, """
                [ {"timestamp": "2025-01-01T10:00", "kw": 1},
                  {"timestamp": "2025-02-01T10:00", "kw": 2} ]""");

        mvc.perform(get("/api/homes/1/readings").param("from", "2025-02-01").param("to", "2025-02-01"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].kw").value(2.0));
        mvc.perform(get("/api/homes/1/readings").param("from", "2030-01-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void readingsCanBeSortedAndPagedWithoutRepeats() throws Exception {
        postReadings(1, """
                [ {"timestamp": "2025-01-01T00:00", "kw": 1}, {"timestamp": "2025-01-01T01:00", "kw": 5},
                  {"timestamp": "2025-01-01T02:00", "kw": 1}, {"timestamp": "2025-01-01T03:00", "kw": 1} ]""");

        mvc.perform(get("/api/homes/1/readings").param("sort", "kw,desc").param("size", "2"))
                .andExpect(header().string("X-Total-Count", "4"))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].kw").value(5.0))
                .andExpect(jsonPath("$[1].timestamp").value("2025-01-01T00:00:00"));
        mvc.perform(get("/api/homes/1/readings").param("sort", "kw,desc").param("size", "2").param("page", "1"))
                .andExpect(jsonPath("$[0].timestamp").value("2025-01-01T02:00:00"))
                .andExpect(jsonPath("$[1].timestamp").value("2025-01-01T03:00:00"));
    }

    @Test
    void oneHundredReadingsAPageUnlessAskedAndNeverOverAThousand() throws Exception {
        LocalDateTime start = LocalDateTime.parse("2025-01-01T00:00");
        postReadings(1, IntStream.range(0, 1100)
                .mapToObj(i -> "{\"timestamp\": \"" + start.plusMinutes(i) + "\", \"kw\": 1}")
                .collect(Collectors.joining(",", "[", "]")));

        mvc.perform(get("/api/homes/1/readings"))
                .andExpect(header().string("X-Total-Count", "1100"))
                .andExpect(jsonPath("$", hasSize(100)));
        mvc.perform(get("/api/homes/1/readings").param("size", "5000")).andExpect(jsonPath("$", hasSize(1000)));
    }

    @Test
    void unknownSortAndImpossiblePageAre400() throws Exception {
        mvc.perform(get("/api/homes/1/readings").param("sort", "home.name"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Can't sort by 'home.name'. Use one of: kw, timestamp."));
        mvc.perform(get("/api/homes/1/readings").param("page", "2147483647")).andExpect(status().isBadRequest());
    }

    @Test
    void reversedRangeIs400() throws Exception {
        mvc.perform(get("/api/homes/1/readings").param("from", "2025-03-01").param("to", "2025-01-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("'from' (2025-03-01) is after 'to' (2025-01-01). Swap them, or leave one out."));
    }

    @Test
    void badDateIs400() throws Exception {
        mvc.perform(get("/api/homes/1/readings").param("from", "yesterday"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("'yesterday' isn't a valid from."));
    }

    @Test
    void unknownHomeIs404() throws Exception {
        postReadings(42, TWO_READINGS).andExpect(status().isNotFound());
        mvc.perform(get("/api/homes/42/readings"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("No home with id 42."));
    }

    @Test
    void emptyListIs400() throws Exception {
        postReadings(1, "[]")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.readings").value("Send at least one reading."));
    }

    @Test
    void badReadingInsideTheListSaysWhichOne() throws Exception {
        postReadings(1, """
                [ {"timestamp": "2025-01-01T00:00", "kw": 0.5},
                  {"timestamp": "2025-01-01T00:15", "kw": -1},
                  {"kw": 0.5} ]""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields['[1].kw']").value("Power can't be negative."))
                .andExpect(jsonPath("$.fields['[2].timestamp']").exists());

        // Nothing was stored: validation ran before the service.
        mvc.perform(get("/api/homes/1/readings")).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void unreadableTimeIs400() throws Exception {
        postReadings(1, "[{\"timestamp\": \"tomorrow\", \"kw\": 1}]")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void deletingTheHomeRemovesItsReadings() throws Exception {
        postReadings(1, TWO_READINGS);
        mvc.perform(delete("/api/homes/1")).andExpect(status().isNoContent());

        mvc.perform(get("/api/homes/1/readings")).andExpect(status().isNotFound());
    }

    private ResultActions uploadCsv(long homeId, String csv) throws Exception {
        return mvc.perform(multipart("/api/homes/" + homeId + "/readings/csv")
                .file(new MockMultipartFile("file", "meter.csv", "text/csv", csv.getBytes())));
    }

    @Test
    void csvUploadReturns201WithCounts() throws Exception {
        uploadCsv(1, "Date;Time;Global_active_power\n16/12/2006;17:24:00;4.216\n16/12/2006;17:25:00;?\n")
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/homes/1/readings"))
                .andExpect(jsonPath("$.added").value(1))
                .andExpect(jsonPath("$.skipped").value(1))
                .andExpect(jsonPath("$.total").value(1));

        mvc.perform(get("/api/homes/1/readings"))
                .andExpect(jsonPath("$[0].timestamp").value("2006-12-16T17:24:00"));
    }

    @Test
    void badCsvReturns400WithTheLineAndSavesNothing() throws Exception {
        uploadCsv(1, "Timestamp,Power_kW\n2025-01-01 00:00,0.5\n2025-01-01 00:15,lots\n")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Line 3: the power 'lots' isn't a number."));

        mvc.perform(get("/api/homes/1/readings")).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void csvForUnknownHomeIs404() throws Exception {
        uploadCsv(42, "Timestamp,Power_kW\n2025-01-01 00:00,0.5\n").andExpect(status().isNotFound());
    }

    @Test
    void uploadWithoutAFileIs400() throws Exception {
        mvc.perform(multipart("/api/homes/1/readings/csv")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/homes/1/readings/csv").contentType(MediaType.TEXT_PLAIN).content("hello"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Send the CSV as a form upload, in a part named 'file'."));
    }

    @Test
    void valuesTheDatabaseCannotStoreAre400() throws Exception {
        for (String reading : new String[] {
                "{\"timestamp\": \"2025-01-01T00:00\", \"kw\": 1e400}",
                "{\"timestamp\": \"+999999-01-01T00:00\", \"kw\": 1}"}) {
            mvc.perform(post("/api/homes/1/readings").contentType(MediaType.APPLICATION_JSON)
                            .content("[" + reading + "]"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("One of the values is out of range."));
        }
    }

    @Test
    void aValueTheDatabaseRefusesSavesNoneOfTheUpload() throws Exception {
        LocalDateTime start = LocalDateTime.parse("2025-01-01T00:00");
        String good = IntStream.range(0, 1500)
                .mapToObj(i -> "{\"timestamp\": \"" + start.plusMinutes(i) + "\", \"kw\": 1}")
                .collect(Collectors.joining(","));

        mvc.perform(post("/api/homes/1/readings").contentType(MediaType.APPLICATION_JSON)
                        .content("[" + good + ", {\"timestamp\": \"+999999-01-01T00:00\", \"kw\": 1}]"))
                .andExpect(status().isBadRequest());

        mvc.perform(get("/api/homes/1/readings")).andExpect(jsonPath("$.length()").value(0));
    }
}
