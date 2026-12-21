package com.gameapi.common;

/**
 * Marker for the shared module. Business types are intentionally absent in SCAFFOLD_ONLY.
 */
public final class ScaffoldModule {

    private ScaffoldModule() {
    }

    public static String name() {
        return "game-common";
    }
}
