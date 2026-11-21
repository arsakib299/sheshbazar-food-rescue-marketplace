package com.sheshbazar.model;

import com.sheshbazar.util.ImageTarget;

/** Which shop picture: a square logo or a wide cover photo. Each kind knows the size it is stored at. */
public enum ShopImageKind implements ImageTarget {
    LOGO(512, 512, true),
    COVER(1600, 600, false);

    private final int maxWidth;
    private final int maxHeight;
    /** Logos are cropped to a centred square; covers are only scaled down. */
    private final boolean squareCrop;

    ShopImageKind(int maxWidth, int maxHeight, boolean squareCrop) {
        this.maxWidth = maxWidth;
        this.maxHeight = maxHeight;
        this.squareCrop = squareCrop;
    }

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
        return squareCrop;
    }

    /** Parses "logo" / "COVER"; returns null for anything else. */
    public static ShopImageKind parse(String value) {
        if (value == null) {
            return null;
        }
        for (ShopImageKind k : values()) {
            if (k.name().equalsIgnoreCase(value.trim())) {
                return k;
            }
        }
        return null;
    }
}
