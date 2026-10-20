package com.backend.receiptservice.ocr;

import com.backend.receiptservice.ocr.model.OcrResponse;
import com.backend.receiptservice.ocr.parser.ReceiptParser;
import com.backend.receiptservice.ocr.strategy.GeminiReceiptStrategy;
import net.sourceforge.tess4j.ITessAPI;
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
import java.awt.image.Raster;
import java.awt.image.WritableRaster;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;
import java.util.regex.Pattern;

@Service
public class OcrService {

    private static final Logger log = LoggerFactory.getLogger(OcrService.class);

    private static final Pattern ITEM_LINE =
            Pattern.compile("(?m)^.*\\p{L}{3}.*\\s\\d{1,4}[.,]\\d{2}[ \\t]*$");

    // neighbourhood is (2r+1)² pixels; ink must be this much darker than its mean
    private static final int THRESHOLD_RADIUS = 15;
    private static final int THRESHOLD_OFFSET = 10;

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
        return extractText(file.getBytes(), file.getContentType());
    }

    public OcrResponse extractText(byte[] imageBytes, String contentType) throws IOException, TesseractException {

        // 1. PRIMARY: Try Gemini AI Vision Parsing
        try {
            log.info("========== START AI VISION PARSING ==========");
            OcrResponse aiResponse = geminiStrategy.parseImage(imageBytes, contentType);

            if (aiResponse != null && aiResponse.items() != null && !aiResponse.items().isEmpty()) {
                log.info("Gemini Vision successfully parsed receipt with {} items", aiResponse.items().size());
                return aiResponse;
            }
            log.warn("Gemini Vision returned no items. Falling back to local Tesseract OCR...");
        } catch (Exception e) {
            log.warn("Gemini Vision parsing failed: {}. Falling back to local Tesseract OCR...", e.getMessage());
        }

        // 2. FALLBACK: Tesseract OCR + Local Regex Parser
        log.info("========== START TESSERACT FALLBACK PARSING ==========");
        BufferedImage original = ImageIO.read(new ByteArrayInputStream(imageBytes));
        if (original == null) {
            throw new IOException("Could not read image file");
        }

        BufferedImage grayscale = preprocess(original);

        Tesseract tesseract = new Tesseract();
        tesseract.setDatapath(tessdataPath);
        tesseract.setLanguage(language);

        String rawText = bestReading(tesseract, grayscale);

        log.info("========== OCR RAW TEXT ==========\n{}", rawText);

        return receiptParser.parse(rawText);
    }

    /**
     * Tesseract's automatic layout analysis splits item names and prices into separate
     * columns when the paper edge is in frame; reading the page as one block keeps lines
     * whole but garbles photos with a busy background. Neither wins on every photo, so
     * read several ways and keep the text with the most item lines.
     */
    private String bestReading(Tesseract tesseract, BufferedImage grayscale) throws TesseractException {
        BufferedImage binarized = binarize(grayscale);

        String best = null;
        int bestScore = -1;

        for (Reading reading : List.of(
                new Reading("grayscale/auto", grayscale, ITessAPI.TessPageSegMode.PSM_AUTO),
                new Reading("grayscale/block", grayscale, ITessAPI.TessPageSegMode.PSM_SINGLE_BLOCK),
                new Reading("binarized/auto", binarized, ITessAPI.TessPageSegMode.PSM_AUTO)
        )) {
            tesseract.setPageSegMode(reading.pageSegMode());
            String text = tesseract.doOCR(reading.image());
            int score = countItemLines(text);

            log.info("OCR reading {}: {} item lines", reading.name(), score);

            if (score > bestScore) {
                best = text;
                bestScore = score;
            }
        }
        return best;
    }

    private record Reading(String name, BufferedImage image, int pageSegMode) {
    }

    // Lines with a word and a price at the end, e.g. "MELK 1L 15% 22,90"
    static int countItemLines(String text) {
        if (text == null) return 0;
        return (int) ITEM_LINE.matcher(text).results().count();
    }

    /**
     * Adaptive threshold: a pixel is ink when it is clearly darker than its
     * neighbourhood. Copes with shadows and faded print where one global
     * threshold would lose one or the other.
     */
    static BufferedImage binarize(BufferedImage grayscale) {
        int width = grayscale.getWidth();
        int height = grayscale.getHeight();
        Raster source = grayscale.getRaster();

        // summed-area table, so each neighbourhood mean is four lookups
        long[] integral = new long[(width + 1) * (height + 1)];
        for (int y = 0; y < height; y++) {
            long rowSum = 0;
            for (int x = 0; x < width; x++) {
                rowSum += source.getSample(x, y, 0);
                integral[(y + 1) * (width + 1) + x + 1] = integral[y * (width + 1) + x + 1] + rowSum;
            }
        }

        BufferedImage binary = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY);
        WritableRaster target = binary.getRaster();
        for (int y = 0; y < height; y++) {
            int top = Math.max(0, y - THRESHOLD_RADIUS);
            int bottom = Math.min(height - 1, y + THRESHOLD_RADIUS);
            for (int x = 0; x < width; x++) {
                int left = Math.max(0, x - THRESHOLD_RADIUS);
                int right = Math.min(width - 1, x + THRESHOLD_RADIUS);
                long sum = integral[(bottom + 1) * (width + 1) + right + 1]
                        - integral[top * (width + 1) + right + 1]
                        - integral[(bottom + 1) * (width + 1) + left]
                        + integral[top * (width + 1) + left];
                long mean = sum / ((long) (right - left + 1) * (bottom - top + 1));
                boolean ink = mean - source.getSample(x, y, 0) > THRESHOLD_OFFSET;
                target.setSample(x, y, 0, ink ? 0 : 255);
            }
        }
        return binary;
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