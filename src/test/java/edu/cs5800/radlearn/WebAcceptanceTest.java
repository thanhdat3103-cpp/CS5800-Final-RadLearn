package edu.cs5800.radlearn;

import java.net.*;
import java.net.http.*;
import java.nio.file.Path;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import static org.junit.jupiter.api.Assertions.*;

class WebAcceptanceTest {
    @TempDir Path data;
    final HttpClient client = HttpClient.newHttpClient();
    ServletWebServerApplicationContext context;
    String base;

    @BeforeEach void start() {
        context = (ServletWebServerApplicationContext) new SpringApplicationBuilder(RadLearn.class).run(
                "--server.port=0", "--spring.datasource.url=jdbc:h2:file:" + data.resolve("radlearn").toAbsolutePath());
        base = "http://127.0.0.1:" + context.getWebServer().getPort();
    }
    @AfterEach void stop() { if (context != null) context.close(); }
    HttpResponse<String> get(String path) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create(base + path)).GET().build(), HttpResponse.BodyHandlers.ofString());
    }
    HttpResponse<String> post(String path, String fields) throws Exception {
        var r = HttpRequest.newBuilder(URI.create(base + path)).header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(fields)).build();
        return client.send(r, HttpResponse.BodyHandlers.ofString());
    }
    String session(String mode) throws Exception {
        var res = post("/sessions", "mode=" + mode);
        assertEquals(302, res.statusCode());
        return URI.create(res.headers().firstValue("Location").orElseThrow()).getPath();
    }

    @Test void studyDisplaysTheImageAndExplainsOneAttempt() throws Exception {
        assertTrue(get("/").body().contains("Chest radiography"));
        var path = session("STUDY");
        var page = get(path);
        assertEquals(200, page.statusCode());
        var img = client.send(HttpRequest.newBuilder(URI.create(base + "/images/view-01.jpg")).build(),
                HttpResponse.BodyHandlers.ofByteArray());
        assertEquals(200, img.statusCode());
        assertTrue(img.body().length > 10000);
        assertTrue(page.body().contains("/images/view-01.jpg"));
        assertEquals(302, post(path + "/answers", "question=R01&choice=1").statusCode());
        assertTrue(get(path).body().contains(Catalogue.get("R01").explanation()));
        assertTrue(get(path).body().contains(Catalogue.get("R01").source()));
        assertEquals(409, post(path + "/answers", "question=R01&choice=0").statusCode());
    }

    @Test void adaptiveStartsWithAnUnseenCaseInTheWeakestTopic() throws Exception {
        var study = session("STUDY");
        assertEquals(302, post(study + "/answers", "question=R01&choice=1").statusCode());
        var path = session("ADAPTIVE");
        assertTrue(get(path).body().contains(Catalogue.get("R02").prompt()));
    }

    @Test void examSurvivesRestartDefersFeedbackAndGradesUnansweredAsZero() throws Exception {
        var path = session("EXAM");
        assertEquals(302, post(path + "/answers","question=R01&choice=0").statusCode());
        var draft = get(path).body();
        assertFalse(draft.contains(Catalogue.get("R01").explanation()));
        assertFalse(draft.contains(Catalogue.get("R01").source()));
        assertEquals(302, post(path + "/position","index=1").statusCode());
        stop(); start();
        assertTrue(get(path).body().contains("Question 2 of 2"));
        assertTrue(get(path).body().contains("1 of 2 saved"));
        assertEquals(302, post(path + "/position","index=0").statusCode());
        assertTrue(get(path).body().matches("(?s).*value=\"0\"[^>]*checked[^>]*>.*"));
        assertEquals(302, post(path + "/finish","").statusCode());
        assertTrue(get(path).body().contains("Score: 1/2"));
        assertTrue(get(path).body().contains("Unanswered"));
        assertEquals(409, post(path + "/answers","question=R01&choice=1").statusCode());
        assertEquals(302, post(path + "/finish","").statusCode());
        assertTrue(get(path).body().contains("Score: 1/2"));
    }

    @Test void fullExamCanNavigateWithoutDisclosingTheAnswerKey() throws Exception {
        var res = post("/sessions", "mode=EXAM&size=22");
        assertEquals(302, res.statusCode());
        String path = URI.create(res.headers().firstValue("Location").orElseThrow()).getPath();
        assertEquals(302, post(path + "/position", "index=4").statusCode());
        var html = get(path).body();
        assertTrue(html.contains("Question 5 of 22"));
        assertFalse(html.contains(Catalogue.get("R05").explanation()));
        assertEquals(400, post("/sessions", "mode=EXAM&size=23").statusCode());
    }
}
