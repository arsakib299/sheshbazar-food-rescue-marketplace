package com.sheshbazar.util;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Keeps recently made picture thumbnails in memory (least recently used ones are dropped), so each size of each
 * picture is resized once rather than on every page view. Keys include the picture's version, so a new upload
 * never shows an old thumbnail. About 300 small JPEGs fit in a few MB, well within a 512 MB instance.
 */
public class ThumbnailCache {
    private final Map<String, ImageProcessor.Result> entries;

    public ThumbnailCache(int maxEntries) {
        this.entries = new LinkedHashMap<>(64, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, ImageProcessor.Result> eldest) {
                return size() > maxEntries;
            }
        };
    }

    /** The cached thumbnail, or null. */
    public ImageProcessor.Result peek(String key) {
        synchronized (entries) {
            return entries.get(key);
        }
    }

    public void put(String key, ImageProcessor.Result thumbnail) {
        synchronized (entries) {
            entries.put(key, thumbnail);
        }
    }

    public int size() {
        synchronized (entries) {
            return entries.size();
        }
    }
}
