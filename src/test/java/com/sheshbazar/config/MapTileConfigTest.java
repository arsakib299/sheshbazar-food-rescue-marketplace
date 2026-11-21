package com.sheshbazar.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The Content-Security-Policy image source must follow whatever tile provider is configured. */
class MapTileConfigTest {

    @Test
    void cspSourceIsTheTileHost() {
        assertEquals("https://tile.openstreetmap.org", AppConfig.cspSourceOf("https://tile.openstreetmap.org/{z}/{x}/{y}.png"));
    }

    @Test
    void subdomainPlaceholderBecomesWildcard() {
        assertEquals("https://*.tile.example.com", AppConfig.cspSourceOf("https://{s}.tile.example.com/{z}/{x}/{y}{r}.png"));
    }

    @Test
    void keyedProviderKeepsOnlyTheOrigin() {
        assertEquals("https://tiles.stadiamaps.com",
                AppConfig.cspSourceOf("https://tiles.stadiamaps.com/tiles/alidade_smooth/{z}/{x}/{y}{r}.png?api_key=abc"));
    }
}
