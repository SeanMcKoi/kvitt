package com.backend.receiptservice.ocr;

import com.backend.receiptservice.ocr.model.OcrResponse;
import com.backend.receiptservice.ocr.parser.ReceiptParser;
import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;

@Service
public class OcrService {

    private final String resolvedTessdataPath;
    private final String language;
    private final ReceiptParser receiptParser;

    public OcrService(
            @Value("${kvitt.ocr.tessdata-path:classpath:tessdata}") String tessdataPath,
            @Value("${kvitt.ocr.language:nor}") String language,
            ReceiptParser receiptParser,
            ResourceLoader resourceLoader
    ) {
        this.language = language;
        this.receiptParser = receiptParser;

        try {
            Resource resource = resourceLoader.getResource(tessdataPath);
            this.resolvedTessdataPath = resource.getFile().getAbsolutePath();
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Klarte ikke å lokalisere tessdata i resources-mappen!",
                    e
            );
        }
    }

    public OcrResponse extractText(MultipartFile file)
            throws IOException, TesseractException {

        BufferedImage original = ImageIO.read(file.getInputStream());

        if (original == null) {
            throw new IOException("Could not read image");
        }

        BufferedImage processed = preprocess(original);

        Tesseract tesseract = new Tesseract();

        tesseract.setDatapath(resolvedTessdataPath);
        tesseract.setLanguage(language);

        String rawText = tesseract.doOCR(processed);

        System.out.println("========== OCR RAW TEXT ==========");
        System.out.println(rawText);
        System.out.println("========== END OCR RAW TEXT ==========");

        return receiptParser.parse(rawText);
    }

    private BufferedImage preprocess(BufferedImage original) {

        int width = original.getWidth();
        int height = original.getHeight();

        BufferedImage grayscale = new BufferedImage(
                width,
                height,
                BufferedImage.TYPE_BYTE_GRAY
        );

        Graphics2D graphics = grayscale.createGraphics();

        graphics.drawImage(
                original,
                0,
                0,
                null
        );

        graphics.dispose();

        return grayscale;
    }
}