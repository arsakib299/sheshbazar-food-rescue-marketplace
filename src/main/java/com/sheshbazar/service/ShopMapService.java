package com.sheshbazar.service;

import com.sheshbazar.model.GeoPoint;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * A small map picture around a shop with a pin, for e-mails (mail programs cannot show an interactive map). Built from
 * the configured map tiles and kept in memory, so each shop's tiles are fetched once, not for every reader.
 */
public class ShopMapService {
    private static final Logger LOG = Logger.getLogger(ShopMapService.class.getName());
    static final int WIDTH = 640;
    static final int HEIGHT = 260;
    static final int ZOOM = 16;
    private static final int TILE = 256;
    private static final int MAX_KEPT = 60;
    private static final long RETRY_AFTER_MS = 60_000;

    private final String tileUrl;
    private final String siteUrl;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final Map<String, byte[]> kept = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, byte[]> eldest) {
            return size() > MAX_KEPT;
        }
    };
    private long failedAt = -RETRY_AFTER_MS;

    /** @param siteUrl identifies the site to the tile provider, as its usage policy asks */
    public ShopMapService(String tileUrl, String siteUrl) {
        this.tileUrl = tileUrl;
        this.siteUrl = siteUrl;
    }

    /** PNG of the area, or null when the tiles cannot be read right now. One picture is made at a time. */
    public synchronized byte[] png(GeoPoint at) {
        String key = at.getLat() + "," + at.getLon();
        byte[] png = kept.get(key);
        long now = System.nanoTime() / 1_000_000;
        if (png != null || (failedAt >= 0 && now - failedAt < RETRY_AFTER_MS)) {
            return png;
        }
        try {
            png = draw(at);
            kept.put(key, png);
            return png;
        } catch (IOException e) {
            failedAt = now;
            LOG.log(Level.WARNING, "Shop map could not be made: " + e.getMessage());
            return null;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        }
    }

    /** World pixel position at {@link #ZOOM} (Web Mercator). */
    static double[] pixel(GeoPoint p) {
        double size = TILE * Math.pow(2, ZOOM);
        double sin = Math.sin(Math.toRadians(p.getLat()));
        return new double[] {(p.getLon() + 180) / 360 * size,
                (0.5 - Math.log((1 + sin) / (1 - sin)) / (4 * Math.PI)) * size};
    }

    private byte[] draw(GeoPoint at) throws IOException, InterruptedException {
        double[] centre = pixel(at);
        int left = (int) Math.round(centre[0] - WIDTH / 2.0);
        int top = (int) Math.round(centre[1] - HEIGHT / 2.0 - 12); // a little room above for the pin
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            for (int x = Math.floorDiv(left, TILE); x * TILE < left + WIDTH; x++) {
                for (int y = Math.floorDiv(top, TILE); y * TILE < top + HEIGHT; y++) {
                    g.drawImage(tile(x, y), x * TILE - left, y * TILE - top, null);
                }
            }
            pin(g, centre[0] - left, centre[1] - top);
        } finally {
            g.dispose();
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    private BufferedImage tile(int x, int y) throws IOException, InterruptedException {
        String url = tileUrl.replace("{s}", "a").replace("{r}", "").replace("{z}", String.valueOf(ZOOM))
                .replace("{x}", String.valueOf(x)).replace("{y}", String.valueOf(y));
        HttpResponse<byte[]> r = http.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(8))
                .header("User-Agent", "SheshBazar/1.0 (+" + siteUrl + ")").header("Referer", siteUrl + "/").build(), HttpResponse.BodyHandlers.ofByteArray());
        BufferedImage tile = r.statusCode() == 200 ? ImageIO.read(new ByteArrayInputStream(r.body())) : null;
        if (tile == null) {
            throw new IOException("map tile answered " + r.statusCode());
        }
        return tile;
    }

    /** Drawn as shapes: the server may have no fonts installed. The tip is at the shop. */
    private static void pin(Graphics2D g, double x, double y) {
        Path2D shape = new Path2D.Double();
        shape.moveTo(x, y);
        shape.curveTo(x - 5, y - 14, x - 17, y - 20, x - 17, y - 32);
        shape.curveTo(x - 17, y - 54, x + 17, y - 54, x + 17, y - 32);
        shape.curveTo(x + 17, y - 20, x + 5, y - 14, x, y);
        shape.closePath();
        g.setColor(new Color(0x1B6F41));
        g.fill(shape);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(2.5f));
        g.draw(shape);
        g.fill(new Ellipse2D.Double(x - 6, y - 39, 12, 12));
    }
}
