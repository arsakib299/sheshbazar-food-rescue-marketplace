package com.sheshbazar.util;

import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.model.ShopImageKind;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImageProcessorTest {

    private static byte[] image(int w, int h, String format, boolean alpha) throws IOException {
        BufferedImage img = new BufferedImage(w, h, alpha ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(27, 111, 65, alpha ? 128 : 255));
        g.fillRect(0, 0, w, h);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, format, out);
        return out.toByteArray();
    }

    private static String error(byte[] data, ShopImageKind kind) {
        return assertThrows(BusinessException.class, () -> ImageProcessor.process(data, kind)).getMessageKey();
    }

    @Test
    void logoIsCroppedToSquareAndScaledDown() throws IOException {
        ImageProcessor.Result r = ImageProcessor.process(image(1200, 800, "jpg", false), ShopImageKind.LOGO);
        assertEquals(512, r.width());
        assertEquals(512, r.height());
        assertEquals("image/jpeg", r.contentType());
    }

    @Test
    void coverKeepsAspectRatioWithinBounds() throws IOException {
        ImageProcessor.Result r = ImageProcessor.process(image(3000, 1000, "png", false), ShopImageKind.COVER);
        assertEquals(1600, r.width());
        assertEquals(533, r.height());
        // Opaque PNG photos are stored as JPEG (much smaller).
        assertEquals("image/jpeg", r.contentType());
        BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(r.data()));
        assertEquals(1600, decoded.getWidth());
    }

    @Test
    void smallImagesAreNotEnlargedAndTransparencyIsKept() throws IOException {
        ImageProcessor.Result r = ImageProcessor.process(image(200, 200, "png", true), ShopImageKind.LOGO);
        assertEquals(200, r.width());
        assertEquals("image/png", r.contentType());
    }

    @Test
    void rejectsFilesThatAreNotJpegOrPngWhateverTheirName() throws IOException {
        assertEquals("error.image.type", error(image(100, 100, "gif", false), ShopImageKind.LOGO));
        assertEquals("error.image.type", error(image(100, 100, "bmp", false), ShopImageKind.LOGO));
        assertEquals("error.image.type", error("<svg onload=alert(1)>".getBytes(StandardCharsets.UTF_8), ShopImageKind.LOGO));
    }

    @Test
    void rejectsEmptyOversizedTinyAndCorruptFiles() throws IOException {
        assertEquals("error.image.missing", error(new byte[0], ShopImageKind.LOGO));
        byte[] big = new byte[ImageProcessor.MAX_UPLOAD_BYTES + 1];
        big[0] = (byte) 0xFF;
        big[1] = (byte) 0xD8;
        big[2] = (byte) 0xFF;
        assertEquals("error.image.tooLarge", error(big, ShopImageKind.COVER));
        assertEquals("error.image.tooSmall", error(image(40, 40, "png", false), ShopImageKind.LOGO));
        byte[] truncated = java.util.Arrays.copyOf(image(300, 300, "png", false), 40);
        assertEquals("error.image.unreadable", error(truncated, ShopImageKind.LOGO));
    }

    @Test
    void rejectsDecompressionBombBeforeDecoding() {
        // A tiny PNG whose header claims 30000 x 30000 pixels.
        assertEquals("error.image.dimensions", error(pngHeaderOnly(30000, 30000), ShopImageKind.COVER));
    }

    @Test
    void reEncodingDropsMetadata() throws IOException {
        byte[] jpeg = image(300, 300, "jpg", false);
        // Insert an EXIF (APP1) segment with a fake GPS marker right after the SOI marker.
        byte[] payload = "Exif\0\0GPS-SECRET".getBytes(StandardCharsets.ISO_8859_1);
        ByteArrayOutputStream withExif = new ByteArrayOutputStream();
        withExif.write(jpeg, 0, 2);
        withExif.write(0xFF);
        withExif.write(0xE1);
        withExif.write((payload.length + 2) >> 8);
        withExif.write((payload.length + 2) & 0xFF);
        withExif.write(payload);
        withExif.write(jpeg, 2, jpeg.length - 2);
        assertTrue(new String(withExif.toByteArray(), StandardCharsets.ISO_8859_1).contains("GPS-SECRET"));
        ImageProcessor.Result r = ImageProcessor.process(withExif.toByteArray(), ShopImageKind.LOGO);
        assertFalse(new String(r.data(), StandardCharsets.ISO_8859_1).contains("GPS-SECRET"));
    }

    private static byte[] pngHeaderOnly(int w, int h) {
        ByteBuffer ihdr = ByteBuffer.allocate(17);
        ihdr.put("IHDR".getBytes(StandardCharsets.US_ASCII)).putInt(w).putInt(h)
                .put((byte) 8).put((byte) 2).put((byte) 0).put((byte) 0).put((byte) 0);
        CRC32 crc = new CRC32();
        crc.update(ihdr.array());
        ByteBuffer png = ByteBuffer.allocate(8 + 4 + 17 + 4);
        png.put(new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A});
        png.putInt(13).put(ihdr.array()).putInt((int) crc.getValue());
        return png.array();
    }
}
