package com.backend.receiptservice.ocr;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OcrClientTest {

    private HttpServer ocrService;
    private OcrClient client;
    private final AtomicReference<String> uploadContentType = new AtomicReference<>();

    private int status;
    private String body;

    @BeforeEach
    void startFakeOcrService() throws IOException {
        ocrService = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        ocrService.createContext("/api/ocr", exchange -> {
            uploadContentType.set(exchange.getRequestHeaders().getFirst("Content-Type"));
            exchange.getRequestBody().readAllBytes();

            byte[] response = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, response.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(response);
            }
        });
        ocrService.start();

        client = new OcrClient(
                RestClient.builder(),
                "http://localhost:" + ocrService.getAddress().getPort(),
                Duration.ofSeconds(5)
        );
    }

    @AfterEach
    void stopFakeOcrService() {
        ocrService.stop(0);
    }

    @Test
    void uploadsTheImageAndReadsTheDraft() {
        status = 200;
        body = """
                {"merchant":"KIWI","location":"SOLLI","receiptDate":"2026-10-18","total":22.90,
                 "items":[{"name":"TINE LETTMELK 1L","quantity":1,"price":22.90}],
                 "rawText":"raw","warnings":[]}
                """;

        OcrResponse response = client.read(new byte[]{1, 2, 3}, "image/jpeg");

        assertThat(uploadContentType.get()).startsWith("multipart/form-data");
        assertThat(response.merchant()).isEqualTo("KIWI");
        assertThat(response.receiptDate()).isEqualTo(LocalDate.of(2026, 10, 18));
        assertThat(response.items()).singleElement()
                .satisfies(item -> {
                    assertThat(item.name()).isEqualTo("TINE LETTMELK 1L");
                    assertThat(item.price()).isEqualByComparingTo("22.90");
                });
    }

    @Test
    void imageWithoutReceiptTextBecomesAParsingError() {
        status = 422;
        body = """
                {"error":"Receipt Parsing Failed","message":"OCR returnerte ingen tekst."}
                """;

        assertThatThrownBy(() -> client.read(new byte[]{1}, "image/png"))
                .isInstanceOf(ReceiptParsingException.class);
    }

    @Test
    void otherOcrServiceErrorsAreNotParsingErrors() {
        status = 500;
        body = "{}";

        assertThatThrownBy(() -> client.read(new byte[]{1}, "image/png"))
                .isInstanceOf(RestClientException.class)
                .isNotInstanceOf(ReceiptParsingException.class);
    }
}
