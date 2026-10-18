package com.backend.receiptservice.ocr;

import com.backend.receiptservice.ocr.model.OcrResponse;
import com.backend.receiptservice.ocr.parser.ReceiptParser;
import com.backend.receiptservice.ocr.strategy.GeminiReceiptStrategy;
import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;

@Service
public class OcrService {

    private static final Logger log = LoggerFactory.getLogger(OcrService.class);

    private final String tessdataPath;
    private final String language;
    private final ReceiptParser receiptParser;
    private final GeminiReceiptStrategy geminiStrategy;

    public OcrService(
            @Value("${kvitt.ocr.tessdata-path:/usr/share/tessdata}") String tessdataPath,
            @Value("${kvitt.ocr.language:nor}") String language,
            ReceiptParser receiptParser,
            GeminiReceiptStrategy geminiStrategy
    ) {
        this.tessdataPath = tessdataPath;
        this.language = language;
        this.receiptParser = receiptParser;
        this.geminiStrategy = geminiStrategy;
    }

    public OcrResponse extractText(MultipartFile file) throws IOException, TesseractException {
        byte[] imageBytes = file.getBytes();
        String contentType = file.getContentType();

        // 1. PRIMARY: Try Gemini AI Vision Parsing
//        try {
//            log.info("========== START AI VISION PARSING ==========");
//            OcrResponse aiResponse = geminiStrategy.parseImage(imageBytes, contentType);
//
//            if (aiResponse != null && aiResponse.items() != null && !aiResponse.items().isEmpty()) {
//                log.info("Gemini Vision successfully parsed receipt with {} items", aiResponse.items().size());
//                return aiResponse;
//            }
//            log.warn("Gemini Vision returned no items. Falling back to local Tesseract OCR...");
//        } catch (Exception e) {
//            log.warn("Gemini Vision parsing failed: {}. Falling back to local Tesseract OCR...", e.getMessage());
//        }

        // 2. FALLBACK: Tesseract OCR + Local Regex Parser
        log.info("========== START TESSERACT FALLBACK PARSING ==========");
        BufferedImage original = ImageIO.read(file.getInputStream());
        if (original == null) {
            throw new IOException("Could not read image file");
        }

        BufferedImage processed = preprocess(original);

        Tesseract tesseract = new Tesseract();
        tesseract.setDatapath(tessdataPath);
        tesseract.setLanguage(language);

        String rawText = tesseract.doOCR(processed);

        log.info("========== OCR RAW TEXT ==========\n{}", rawText);

        return receiptParser.parse(rawText);
    }

    private BufferedImage preprocess(BufferedImage original) {
        int width = original.getWidth();
        int height = original.getHeight();

        BufferedImage grayscale = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D graphics = grayscale.createGraphics();
        graphics.drawImage(original, 0, 0, null);
        graphics.dispose();

        return grayscale;
    }
}