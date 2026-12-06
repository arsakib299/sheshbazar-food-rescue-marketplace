package com.sheshbazar.util;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.LuminanceSource;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import org.junit.jupiter.api.Test;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The poster's QR code: drawn from the SVG path, it must scan back to the shop's link. */
class QrCodeTest {
    private static final Pattern RUN = Pattern.compile("M(\\d+) (\\d+)h(\\d+)v1h-\\3z");

    @Test
    void pathScansBackToTheLink() throws Exception {
        String link = "https://sheshbazar.onrender.com/shop?id=12";
        QrCode qr = QrCode.of(link);
        assertTrue(qr.size() > 2 * QrCode.QUIET_ZONE);

        // Paint the path at 8 pixels per module, as a printer would, and read it with a scanner.
        int scale = 8;
        int px = qr.size() * scale;
        int[] pixels = new int[px * px];
        java.util.Arrays.fill(pixels, 0xFFFFFFFF);
        Matcher m = RUN.matcher(qr.path());
        int end = 0;
        while (m.find()) {
            assertEquals(end, m.start(), "the path is only runs of dark modules");
            end = m.end();
            int x = Integer.parseInt(m.group(1));
            int y = Integer.parseInt(m.group(2));
            int run = Integer.parseInt(m.group(3));
            for (int dy = 0; dy < scale; dy++) {
                for (int dx = 0; dx < run * scale; dx++) {
                    pixels[(y * scale + dy) * px + x * scale + dx] = 0xFF000000;
                }
            }
        }
        assertEquals(qr.path().length(), end);
        LuminanceSource source = new RGBLuminanceSource(px, px, pixels);
        String read = new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(source))).getText();
        assertEquals(link, read);
    }

    @Test
    void quietZoneStaysBlank() {
        QrCode qr = QrCode.of("https://example.org/shop?id=1");
        Matcher m = RUN.matcher(qr.path());
        while (m.find()) {
            int x = Integer.parseInt(m.group(1));
            int y = Integer.parseInt(m.group(2));
            int run = Integer.parseInt(m.group(3));
            assertTrue(x >= QrCode.QUIET_ZONE && y >= QrCode.QUIET_ZONE);
            assertTrue(x + run <= qr.size() - QrCode.QUIET_ZONE && y < qr.size() - QrCode.QUIET_ZONE);
        }
    }
}
