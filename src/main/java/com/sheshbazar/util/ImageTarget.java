package com.sheshbazar.util;

/** The box an uploaded picture is scaled into before it is stored. */
public interface ImageTarget {
    int getMaxWidth();

    int getMaxHeight();

    /** True to centre-crop to a square first (logos). */
    boolean isSquareCrop();
}
