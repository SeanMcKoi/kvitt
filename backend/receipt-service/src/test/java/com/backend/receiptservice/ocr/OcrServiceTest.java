package com.backend.receiptservice.ocr;

import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.awt.image.WritableRaster;

import static org.assertj.core.api.Assertions.assertThat;

class OcrServiceTest {

    @Test
    void readingWithNamesAndPricesOnOneLineScoresHigher() {

        String whole = """
                KIWI 512 SOLLI
                TINE LETTMELK 1L 15% 22,90
                GROVBRØD HJEMMEBAKT 750G 15% 39,90
                + PANT 25% 3,00
                Sum 3 varer 65,80
                """;

        // what automatic layout analysis produces when it splits the columns
        String split = """
                KIWI 512 SOLLI
                TINE LETTMELK 1L
                GROVBRØD HJEMMEBAKT 750G
                + PANT
                Sum 3 varer

                15% 22,90
                15% 39,90
                25% 3,00
                65,80
                """;

        assertThat(OcrService.countItemLines(whole)).isEqualTo(4);
        assertThat(OcrService.countItemLines(split)).isZero();
    }

    @Test
    void priceLinesWithoutAWordDoNotCount() {

        assertThat(OcrService.countItemLines("2 X 18,90\n15,00 456,26 68,44\n0,846 kg x kr 27,90"))
                .isZero();
        assertThat(OcrService.countItemLines(null)).isZero();
    }

    @Test
    void binarizeKeepsTextAndDropsShadowGradient() {

        // background fades from bright paper (240) to shadow (90); "ink" is 40 darker than its surroundings
        int width = 200;
        int height = 60;
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY);
        WritableRaster raster = image.getRaster();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int paper = 240 - 150 * x / width;
                boolean ink = y >= 25 && y < 30 && x % 20 < 4;
                raster.setSample(x, y, 0, ink ? paper - 40 : paper);
            }
        }

        BufferedImage binary = OcrService.binarize(image);

        // bright end and shadowed end both: ink black, paper white
        assertThat(binary.getRaster().getSample(1, 27, 0)).isZero();
        assertThat(binary.getRaster().getSample(181, 27, 0)).isZero();
        assertThat(binary.getRaster().getSample(10, 10, 0)).isEqualTo(255);
        assertThat(binary.getRaster().getSample(190, 10, 0)).isEqualTo(255);
    }
}
