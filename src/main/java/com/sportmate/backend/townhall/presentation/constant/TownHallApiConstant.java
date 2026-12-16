package com.sportmate.backend.townhall.presentation.constant;

/** Defines the desktop's authenticated municipal context route. */
public final class TownHallApiConstant {

    public static final String BASE_PATH = "/api/v1/town-halls";
    public static final String ME_PATH = "/me";
    public static final String ME_ENDPOINT = BASE_PATH + ME_PATH;

    private TownHallApiConstant() {
        // no-op
    }
}
