package com.bhuvan.energypulse.controller;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import com.bhuvan.energypulse.config.TestDatabase;
import com.bhuvan.energypulse.dto.HomeRequest;
import com.bhuvan.energypulse.service.HomeService;

/** MockMvc doesn't apply the upload limit, so this runs a real Tomcat with a 1 KB one. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.servlet.multipart.max-file-size=1KB")
@Import(TestDatabase.class)
class UploadSizeLimitTest {

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private HomeService homes;

    private HttpResponse<String> uploadTooMuch(String path) throws Exception {
        String body = "--cut\r\nContent-Disposition: form-data; name=\"file\"; filename=\"big.csv\"\r\n\r\n"
                + "x".repeat(5000) + "\r\n--cut--\r\n";
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "multipart/form-data; boundary=cut")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build();
        return HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void apiAnswers413() throws Exception {
        long id = homes.create(new HomeRequest("Flat", null)).id();

        HttpResponse<String> response = uploadTooMuch("/api/homes/" + id + "/readings/csv");

        assertThat(response.statusCode()).isEqualTo(413);
        assertThat(response.body()).contains("That file is too big.");
    }

    @Test
    void pageGoesBackToTheReadings() throws Exception {
        long id = homes.create(new HomeRequest("Flat", null)).id();

        HttpResponse<String> response = uploadTooMuch("/homes/" + id + "/readings/csv");

        assertThat(response.statusCode()).isEqualTo(302);
        assertThat(response.headers().firstValue("Location")).get().asString()
                .endsWith("/homes/" + id + "/readings");
    }
}
