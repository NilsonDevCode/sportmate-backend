package com.sportmate.backend.sport.domain.enumeration;

/** Defines the fixed sports classification and its Spanish display names. */
public enum SportCategoryEnum {
    TEAM_SPORTS("Deportes de equipo"),
    RACKET_SPORTS("Deportes de raqueta"),
    ATHLETICS_ENDURANCE("Atletismo y resistencia"),
    WATER_SPORTS("Deportes acuáticos"),
    CYCLING("Ciclismo"),
    COMBAT_SPORTS("Deportes de combate"),
    OUTDOOR_SPORTS("Montaña y naturaleza"),
    STRENGTH_CONDITIONING("Fuerza y acondicionamiento"),
    WELLNESS_MOVEMENT("Bienestar y movimiento"),
    PRECISION_SPORTS("Deportes de precisión"),
    URBAN_SPORTS("Deportes urbanos"),
    WINTER_SPORTS("Deportes de invierno"),
    OTHER_SPORTS("Otros deportes");

    private final String displayName;

    SportCategoryEnum(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
