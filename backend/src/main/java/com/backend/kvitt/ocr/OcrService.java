package com.backend.kvitt.ocr;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class OcrService {

    public String processImage(MultipartFile image) {

        // OCR will go here later

        return "OCR text goes here";
    }
}