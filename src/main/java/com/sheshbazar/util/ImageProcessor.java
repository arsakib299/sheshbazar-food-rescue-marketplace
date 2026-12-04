package com.sheshbazar.util;

import com.sheshbazar.exception.BusinessException;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;

/**
 * Turns an uploaded shop picture into a safe, small image. The type is detected from the file's own bytes
 * (not its name or the browser's content type), only JPEG and PNG are accepted, the pixel size is checked
 * before decoding (protects against "decompression bomb" files), and the picture is resized and re-encoded,
 * which also strips any hidden metadata such as GPS tags.
 */
public final class ImageProcessor {
    public static final int MAX_UPLOAD_BYTES = 2 * 1024 * 1024;
    static final int MIN_SIDE = 64;
    static final int MAX_SIDE = 8000;
    static final long MAX_PIXELS = 40_000_000L;

    private ImageProcessor() {
    }

    /** The processed image ready to store. */
    public record Result(byte[] data, String contentType, int width, int height) {
    }

    /** Product photos: scaled to fit 1200 x 900, not cropped (pages crop them with CSS object-fit). */
    public static final ImageTarget PRODUCT = new ImageTarget() {
        @Override
        public int getMaxWidth() {
            return 1200;
        }

        @Override
        public int getMaxHeight() {
            return 900;
        }

        @Override
        public boolean isSquareCrop() {
            return false;
        }
    };

    public static Result process(byte[] upload, ImageTarget kind) {
        if (upload == null || upload.length == 0) {
            throw new BusinessException("error.image.missing");
        }
        if (upload.length > MAX_UPLOAD_BYTES) {
            throw new BusinessException("error.image.tooLarge", 2);
        }
        String format = sniff(upload);
        if (format == null) {
            throw new BusinessException("error.image.type");
        }
        BufferedImage source = decode(upload, format);
        BufferedImage scaled = resize(source, kind);
        boolean png = "png".equals(format) && scaled.getColorModel().hasAlpha();
        byte[] out = png ? writePng(scaled) : writeJpeg(scaled);
        return new Result(out, png ? "image/png" : "image/jpeg", scaled.getWidth(), scaled.getHeight());
    }

    /** "jpeg", "png" or null, judged by magic bytes. */
    static String sniff(byte[] b) {
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return "jpeg";
        }
        if (b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G'
                && b[4] == 0x0D && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A) {
            return "png";
        }
        return null;
    }

    private static BufferedImage decode(byte[] upload, String format) {
        try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(upload))) {
            Iterator<ImageReader> readers = ImageIO.getImageReadersByFormatName(format);
            if (in == null || !readers.hasNext()) {
                throw new BusinessException("error.image.unreadable");
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(in, true, true);
                int w = reader.getWidth(0);
                int h = reader.getHeight(0);
                if (w < MIN_SIDE || h < MIN_SIDE) {
                    throw new BusinessException("error.image.tooSmall", MIN_SIDE);
                }
                if (w > MAX_SIDE || h > MAX_SIDE || (long) w * h > MAX_PIXELS) {
                    throw new BusinessException("error.image.dimensions", MAX_SIDE);
                }
                BufferedImage img = reader.read(0);
                if (img == null) {
                    throw new BusinessException("error.image.unreadable");
                }
                return img;
            } finally {
                reader.dispose();
            }
        } catch (IOException | RuntimeException e) {
            if (e instanceof BusinessException be) {
                throw be;
            }
            // Corrupt or truncated file, or an unsupported variant (e.g. CMYK JPEG).
            throw new BusinessException("error.image.unreadable");
        }
    }

    /**
     * A smaller copy of a stored picture for display (deal cards need about 480 px, not the stored 1200 px).
     * Pictures already that small are returned unchanged; photos become JPEG, pictures with transparency stay PNG.
     */
    public static Result thumbnail(byte[] stored, String contentType, int maxWidth) {
        try {
            BufferedImage src = ImageIO.read(new ByteArrayInputStream(stored));
            if (src == null || src.getWidth() <= maxWidth) {
                return new Result(stored, contentType, src == null ? 0 : src.getWidth(), src == null ? 0 : src.getHeight());
            }
            int maxHeight = (int) Math.round(maxWidth * (double) src.getHeight() / src.getWidth()) + 1;
            BufferedImage small = resize(src, new ImageTarget() {
                @Override
                public int getMaxWidth() {
                    return maxWidth;
                }

                @Override
                public int getMaxHeight() {
                    return maxHeight;
                }

                @Override
                public boolean isSquareCrop() {
                    return false;
                }
            });
            boolean alpha = small.getColorModel().hasAlpha();
            return new Result(alpha ? writePng(small) : writeJpeg(small), alpha ? "image/png" : "image/jpeg",
                    small.getWidth(), small.getHeight());
        } catch (IOException e) {
            return new Result(stored, contentType, 0, 0);
        }
    }

    static BufferedImage resize(BufferedImage src, ImageTarget kind) {
        int sx = 0;
        int sy = 0;
        int sw = src.getWidth();
        int sh = src.getHeight();
        if (kind.isSquareCrop() && sw != sh) {
            int side = Math.min(sw, sh);
            sx = (sw - side) / 2;
            sy = (sh - side) / 2;
            sw = side;
            sh = side;
        }
        double scale = Math.min(1.0, Math.min((double) kind.getMaxWidth() / sw, (double) kind.getMaxHeight() / sh));
        int tw = Math.max(1, (int) Math.round(sw * scale));
        int th = Math.max(1, (int) Math.round(sh * scale));
        boolean alpha = src.getColorModel().hasAlpha();
        BufferedImage dst = new BufferedImage(tw, th, alpha ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
        Graphics2D g = dst.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (!alpha) {
                g.setColor(java.awt.Color.WHITE);
                g.fillRect(0, 0, tw, th);
            }
            g.drawImage(src, 0, 0, tw, th, sx, sy, sx + sw, sy + sh, null);
        } finally {
            g.dispose();
        }
        return dst;
    }

    private static byte[] writeJpeg(BufferedImage img) {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ImageOutputStream out = ImageIO.createImageOutputStream(bytes)) {
            writer.setOutput(out);
            ImageWriteParam param = writer.getDefaultWriteParam();
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionQuality(0.85f);
            writer.write(null, new IIOImage(img, null, null), param);
        } catch (IOException e) {
            throw new IllegalStateException("JPEG encoding failed", e);
        } finally {
            writer.dispose();
        }
        return bytes.toByteArray();
    }

    private static byte[] writePng(BufferedImage img) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try {
            ImageIO.write(img, "png", bytes);
        } catch (IOException e) {
            throw new IllegalStateException("PNG encoding failed", e);
        }
        return bytes.toByteArray();
    }
}
