package com.sheshbazar.util;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ThumbnailTest {

    private static byte[] jpeg(int w, int h) throws IOException {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                img.setRGB(x, y, (x * 7 + y * 13) & 0xFFFFFF); // detail, so JPEG size depends on pixel count
            }
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "jpeg", out);
        return out.toByteArray();
    }

    @Test
    void aLargePhotoBecomesAMuchSmallerJpegWithTheSameShape() throws IOException {
        byte[] big = jpeg(1200, 900);
        ImageProcessor.Result small = ImageProcessor.thumbnail(big, "image/jpeg", 480);
        assertEquals("image/jpeg", small.contentType());
        assertEquals(480, small.width());
        assertEquals(360, small.height());
        BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(small.data()));
        assertEquals(480, decoded.getWidth());
        assertTrue(small.data().length * 3 < big.length, small.data().length + " vs " + big.length);
    }

    @Test
    void aPhotoAlreadySmallEnoughIsSentUnchanged() throws IOException {
        byte[] small = jpeg(300, 200);
        assertSame(small, ImageProcessor.thumbnail(small, "image/jpeg", 480).data());
    }

    @Test
    void unreadableDataFallsBackToTheStoredBytes() {
        byte[] junk = {1, 2, 3};
        assertSame(junk, ImageProcessor.thumbnail(junk, "image/jpeg", 480).data());
    }

    @Test
    void cacheDropsTheLeastRecentlyUsedEntry() {
        ThumbnailCache cache = new ThumbnailCache(2);
        ImageProcessor.Result r = new ImageProcessor.Result(new byte[] {1}, "image/jpeg", 1, 1);
        cache.put("a", r);
        cache.put("b", r);
        assertNotNull(cache.peek("a")); // a is now the most recently used
        cache.put("c", r);
        assertNull(cache.peek("b"));
        assertNotNull(cache.peek("a"));
        assertEquals(2, cache.size());
    }
}
