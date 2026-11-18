package com.backend.ocrservice.ocr;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class OcrControllerTest {

    private final OcrService ocrService = mock(OcrService.class);
    private final OcrController controller = new OcrController(ocrService);

    @Test
    void emptyUploadIsRejectedWithoutRunningOcr() {
        MockMultipartFile empty = new MockMultipartFile("file", "receipt.jpg", "image/jpeg", new byte[0]);

        assertThatThrownBy(() -> controller.read(empty))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));

        verifyNoInteractions(ocrService);
    }

    @Test
    void receiptWithoutTextIsUnprocessable() {
        var response = controller.handleUnreadableReceipt(new ReceiptParsingException("OCR returnerte ingen tekst."));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(response.getBody()).containsEntry("message", "OCR returnerte ingen tekst.");
    }
}
