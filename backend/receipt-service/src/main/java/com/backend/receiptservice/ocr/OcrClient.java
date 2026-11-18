package com.backend.receiptservice.ocr;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Component
public class OcrClient {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);

    private final RestClient restClient;

    public OcrClient(
            RestClient.Builder loadBalancedRestClientBuilder,
            @Value("${kvitt.ocr.url:http://ocr-service}") String baseUrl,
            @Value("${kvitt.ocr.timeout:2m}") Duration timeout
    ) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(CONNECT_TIMEOUT);
        requestFactory.setReadTimeout(timeout);

        this.restClient = loadBalancedRestClientBuilder.clone()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }

    public OcrResponse read(byte[] image, String contentType) {
        MultipartBodyBuilder parts = new MultipartBodyBuilder();
        parts.part("file", new ByteArrayResource(image))
                .filename("receipt")
                .contentType(contentType != null
                        ? MediaType.parseMediaType(contentType)
                        : MediaType.APPLICATION_OCTET_STREAM);

        return restClient.post()
                .uri("/api/ocr")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(parts.build())
                .retrieve()
                .onStatus(
                        status -> status.isSameCodeAs(HttpStatus.UNPROCESSABLE_ENTITY),
                        (request, response) -> {
                            throw new ReceiptParsingException("ocr-service found no receipt text in the image");
                        }
                )
                .body(OcrResponse.class);
    }
}
