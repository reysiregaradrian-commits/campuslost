package org.delcom.ifs25018springbootcampuslost;

import com.sun.net.httpserver.HttpServer;
import org.delcom.ifs25018springbootcampuslost.adapter.ai.OpenAiReportService;
import org.delcom.ifs25018springbootcampuslost.domain.entity.MatchScore;
import org.delcom.ifs25018springbootcampuslost.domain.entity.Report;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportType;
import org.delcom.ifs25018springbootcampuslost.domain.exception.AiException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenAiReportServiceTest {

    private HttpServer server;
    private int status;
    private String responseBody;
    private final AtomicReference<String> requestPath = new AtomicReference<>();
    private final AtomicReference<String> requestMethod = new AtomicReference<>();
    private final AtomicReference<String> requestAuth = new AtomicReference<>();
    private final AtomicReference<String> requestBody = new AtomicReference<>();

    @BeforeEach
    void startServer() throws IOException {
        status = 200;
        responseBody = "{}";
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            requestPath.set(exchange.getRequestURI().getPath());
            requestMethod.set(exchange.getRequestMethod());
            requestAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] bytes = responseBody.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private String baseUrl() {
        return "http://127.0.0.1:" + server.getAddress().getPort() + "/";
    }

    private OpenAiReportService service() {
        return new OpenAiReportService(baseUrl(), "rahasia-123", "test-model", Duration.ofSeconds(5));
    }

    /** Membungkus teks jawaban model ke dalam amplop chat completions. */
    private static String chat(String content) {
        String escaped = content.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
        return "{\"choices\":[{\"index\":0,\"message\":{\"role\":\"assistant\",\"content\":\"" + escaped
                + "\"},\"finish_reason\":\"stop\"}]}";
    }

    @Test
    void rankMatchesSendsOpenAiRequestAndParsesJsonArray() throws Exception {
        responseBody = chat("```json\n["
                + "{\"id\":5,\"score\":85,\"reason\":\" Warna sama \"},"
                + "{\"id\":0,\"score\":50,\"reason\":\"id nol\"},"
                + "{\"id\":6,\"score\":0,\"reason\":\"skor nol\"},"
                + "{\"id\":7,\"score\":101,\"reason\":\"skor besar\"},"
                + "{\"id\":9999999999,\"score\":50,\"reason\":\"id besar\"},"
                + "{\"id\":8,\"score\":40}"
                + "]\n```");
        Report source = new Report(1, 1, "Dompet <hitam>", "Kulit \"asli\"", "Kantin", ReportType.LOST);
        Report candidate = new Report(5, 2, "Dompet", "Hitam", "Kantin", ReportType.FOUND);

        OpenAiReportService service = service();
        List<MatchScore> scores = service.rankMatches(source, List.of(candidate));

        assertEquals("AI OpenAI-compatible (test-model)", service.getName());
        assertEquals("POST", requestMethod.get());
        assertEquals("/chat/completions", requestPath.get());
        assertEquals("Bearer rahasia-123", requestAuth.get());
        assertTrue(requestBody.get().contains("\"model\":\"test-model\""));
        assertTrue(requestBody.get().contains("\"messages\""));
        assertTrue(requestBody.get().contains("<kandidat id=\\\"5\\\">"));
        assertTrue(requestBody.get().contains("nama: Dompet hitam |"));
        assertFalse(requestBody.get().contains("<hitam>"));
        assertFalse(requestBody.get().contains("rahasia-123"));

        assertEquals(List.of(new MatchScore(5, 85, "Warna sama"), new MatchScore(8, 40, "")), scores);
    }

    @Test
    void rankMatchesAcceptsEmptyArray() throws Exception {
        responseBody = chat("[]");
        Report source = new Report(1, 1, "Dompet", "Kulit", "Kantin", ReportType.LOST);

        assertTrue(service().rankMatches(source, List.of()).isEmpty());
    }

    @Test
    void improveDescriptionReturnsTrimmedPlainText() throws Exception {
        responseBody = chat("  Dompet kulit hitam, ada gantungan kunci.\n");

        String result = service().improveDescription("Dompet <x>", "dompet kulit");

        assertEquals("Dompet kulit hitam, ada gantungan kunci.", result);
        assertTrue(requestBody.get().contains("dompet kulit"));
        assertFalse(requestBody.get().contains("<x>"));
    }

    @Test
    void rejectsNon2xxResponses() {
        status = 429;
        responseBody = "{\"error\":{\"message\":\"quota\"}}";

        AiException ex = assertThrows(AiException.class,
                () -> service().improveDescription("Dompet", "dompet kulit"));

        assertTrue(ex.getMessage().contains("HTTP 429"));
    }

    @Test
    void rejectsResponsesWithoutContent() {
        responseBody = "{\"choices\":[]}";
        AiException missing = assertThrows(AiException.class,
                () -> service().improveDescription("Dompet", "dompet kulit"));
        assertEquals("Layanan AI tidak memberikan jawaban.", missing.getMessage());

        responseBody = chat("   ");
        assertThrows(AiException.class, () -> service().improveDescription("Dompet", "dompet kulit"));
    }

    @Test
    void rejectsUnreadableEnvelope() {
        responseBody = "bukan json";

        AiException ex = assertThrows(AiException.class,
                () -> service().improveDescription("Dompet", "dompet kulit"));

        assertEquals("Respons layanan AI tidak dapat dibaca.", ex.getMessage());
    }

    @Test
    void rejectsAnswersThatAreNotAJsonArray() {
        Report source = new Report(1, 1, "Dompet", "Kulit", "Kantin", ReportType.LOST);

        responseBody = chat("Maaf, tidak ada yang cocok.");
        AiException noArray = assertThrows(AiException.class, () -> service().rankMatches(source, List.of()));
        assertEquals("Jawaban layanan AI tidak memuat JSON array.", noArray.getMessage());

        responseBody = chat("] terbalik [");
        AiException reversed = assertThrows(AiException.class, () -> service().rankMatches(source, List.of()));
        assertEquals("Jawaban layanan AI tidak memuat JSON array.", reversed.getMessage());

        responseBody = chat("[{rusak]");
        AiException broken = assertThrows(AiException.class, () -> service().rankMatches(source, List.of()));
        assertEquals("Jawaban layanan AI bukan JSON yang valid.", broken.getMessage());
    }

    @Test
    void rejectsIncompleteConfiguration() {
        Duration timeout = Duration.ofSeconds(1);

        assertThrows(AiException.class, () -> new OpenAiReportService("", "k", "m", timeout)
                .improveDescription("a", "b"));
        assertThrows(AiException.class, () -> new OpenAiReportService("http://x", " ", "m", timeout)
                .improveDescription("a", "b"));
        AiException ex = assertThrows(AiException.class, () -> new OpenAiReportService("http://x", "k", null, timeout)
                .improveDescription("a", "b"));
        assertTrue(ex.getMessage().contains("OPENAI_ENDPOINT"));
    }

    @Test
    void wrapsConnectionFailures() throws IOException {
        int closedPort;
        try (ServerSocket socket = new ServerSocket(0)) {
            closedPort = socket.getLocalPort();
        }
        OpenAiReportService offline = new OpenAiReportService(
                "http://127.0.0.1:" + closedPort, "k", "m", Duration.ofSeconds(2));

        AiException ex = assertThrows(AiException.class, () -> offline.improveDescription("a", "b"));

        assertTrue(ex.getMessage().startsWith("Gagal menghubungi layanan AI"));
    }

    @Test
    void wrapsInterruptedRequests() {
        Thread.currentThread().interrupt();
        try {
            AiException ex = assertThrows(AiException.class,
                    () -> service().improveDescription("Dompet", "dompet kulit"));
            assertEquals("Permintaan ke layanan AI dibatalkan.", ex.getMessage());
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted();
        }
    }

    @Test
    void resolveCompletionsUrlHandlesTrailingSlashAndFullPath() {
        assertEquals("https://x.id/v1/chat/completions",
                OpenAiReportService.resolveCompletionsUrl("https://x.id/v1/"));
        assertEquals("https://x.id/v1/chat/completions",
                OpenAiReportService.resolveCompletionsUrl("https://x.id/v1/chat/completions"));
    }
}
