package com.backend.receiptservice.ocr.parser;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Locale;

public class MerchantParser {

    private static final Logger log =
            LoggerFactory.getLogger(MerchantParser.class);

    private static final List<String> MERCHANTS = List.of(
            "KIWI",
            "REMA 1000",
            "REMA",
            "MENY",
            "COOP MEGA",
            "COOP",
            "BUNNPRIS",
            "EUROPRIS",
            "SPAR",
            "JOKER",
            "EXTRA",
            "INNOM"
    );

    public String parse(String text) {

        String upperText =
                text.toUpperCase(Locale.ROOT);

        for (String merchant : MERCHANTS) {

            if (upperText.contains(merchant)) {

                log.info(
                        "OCR MERCHANT FOUND: {}",
                        merchant
                );

                return merchant;
            }
        }

        log.warn("OCR MERCHANT NOT FOUND");

        return null;
    }
}