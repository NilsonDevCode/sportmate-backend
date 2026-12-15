package com.sportmate.backend.geography.infrastructure.persistence.repository;

import static com.sportmate.backend.geography.constant.GeographySearchConstant.ALL_MUNICIPALITIES;
import static com.sportmate.backend.geography.constant.GeographySearchConstant.POSTAL_CODE_SEPARATOR;
import static com.sportmate.backend.geography.infrastructure.persistence.constant.GeographySchemaConstant.AUTONOMOUS_COMMUNITIES_TABLE;
import static com.sportmate.backend.geography.infrastructure.persistence.constant.GeographySchemaConstant.AUTONOMOUS_COMMUNITY_ID_COLUMN;
import static com.sportmate.backend.geography.infrastructure.persistence.constant.GeographySchemaConstant.COUNTRIES_TABLE;
import static com.sportmate.backend.geography.infrastructure.persistence.constant.GeographySchemaConstant.COUNTRY_ID_COLUMN;
import static com.sportmate.backend.geography.infrastructure.persistence.constant.GeographySchemaConstant.ID_COLUMN;
import static com.sportmate.backend.geography.infrastructure.persistence.constant.GeographySchemaConstant.INE_CODE_COLUMN;
import static com.sportmate.backend.geography.infrastructure.persistence.constant.GeographySchemaConstant.KIND_COLUMN;
import static com.sportmate.backend.geography.infrastructure.persistence.constant.GeographySchemaConstant.LOCALITIES_TABLE;
import static com.sportmate.backend.geography.infrastructure.persistence.constant.GeographySchemaConstant.LOCALITY_ID_COLUMN;
import static com.sportmate.backend.geography.infrastructure.persistence.constant.GeographySchemaConstant.LOCALITY_POSTAL_CODES_TABLE;
import static com.sportmate.backend.geography.infrastructure.persistence.constant.GeographySchemaConstant.MUNICIPALITIES_TABLE;
import static com.sportmate.backend.geography.infrastructure.persistence.constant.GeographySchemaConstant.MUNICIPALITY_ID_COLUMN;
import static com.sportmate.backend.geography.infrastructure.persistence.constant.GeographySchemaConstant.NAME_COLUMN;
import static com.sportmate.backend.geography.infrastructure.persistence.constant.GeographySchemaConstant.PARENT_ID_COLUMN;
import static com.sportmate.backend.geography.infrastructure.persistence.constant.GeographySchemaConstant.POSTAL_CODE_COLUMN;
import static com.sportmate.backend.geography.infrastructure.persistence.constant.GeographySchemaConstant.PROVINCES_TABLE;
import static com.sportmate.backend.geography.infrastructure.persistence.constant.GeographySchemaConstant.PROVINCE_ID_COLUMN;
import static com.sportmate.backend.geography.infrastructure.persistence.constant.GeographySchemaConstant.SEARCH_NAME_COLUMN;

/**
 * Defines the parameterized read-only geographical queries.
 */
final class GeographyQueryConstant {

    static final String COMMUNITY_ID_PARAMETER = "communityId";
    static final String PROVINCE_ID_PARAMETER = "provinceId";
    static final String MUNICIPALITY_ID_PARAMETER = "municipalityId";
    static final String LOCALITY_ID_PARAMETER = "localityId";
    static final String QUERY_PARAMETER = "query";
    static final String POSTAL_PARAMETER = "postal";
    static final String LIMIT_PARAMETER = "limit";
    static final String OFFSET_PARAMETER = "offset";

    static final boolean NATIVE_QUERY = true;

    private static final String ALIAS_SEPARATOR = " | ";
    private static final int EXACT_MATCH_RANK = 0;
    private static final int PREFIX_MATCH_RANK = 1;
    private static final int PARTIAL_MATCH_RANK = 2;
    private static final int MUNICIPALITY_SORT_RANK = 0;
    private static final int LOCALITY_SORT_RANK = 1;

    static final String FIND_COUNTRIES =
            """
            SELECT new com.sportmate.backend.geography.application.dto.GeographyOptionDto(
                c.id,
                c.code,
                c.name
            )
            FROM CountryEntity c
            ORDER BY c.name, c.id
            """;

    static final String FIND_COMMUNITIES =
            """
            SELECT new com.sportmate.backend.geography.application.dto.GeographyOptionDto(
                c.id,
                c.ineCode,
                c.name
            )
            FROM AutonomousCommunityEntity c
            ORDER BY c.name, c.id
            """;

    static final String FIND_PROVINCES =
            "SELECT new com.sportmate.backend.geography.application.dto.GeographyOptionDto(\n" +
            "    p.id,\n" +
            "    p.ineCode,\n" +
            "    p.name\n" +
            ")\n" +
            "FROM ProvinceEntity p\n" +
            "WHERE p.autonomousCommunityId = " + ":" + COMMUNITY_ID_PARAMETER + "\n" +
            "ORDER BY p.name, p.id\n";

    static final String FIND_MUNICIPALITIES =
            "SELECT new com.sportmate.backend.geography.application.dto.GeographyOptionDto(\n" +
            "    m.id,\n" +
            "    m.ineCode,\n" +
            "    m.name\n" +
            ")\n" +
            "FROM MunicipalityEntity m\n" +
            "WHERE m.provinceId = " + ":" + PROVINCE_ID_PARAMETER + "\n" +
            "ORDER BY m.name, m.id\n";

    static final String FIND_LOCALITIES =
            "SELECT new com.sportmate.backend.geography.application.dto.LocalityOptionDto(\n" +
            "    l.id,\n" +
            "    l.ineCode,\n" +
            "    l.name,\n" +
            "    l.kind,\n" +
            "    l.parentId,\n" +
            "    parent.name\n" +
            ")\n" +
            "FROM LocalityEntity l\n" +
            "LEFT JOIN LocalityEntity parent ON parent.id = l.parentId\n" +
            "WHERE l.municipalityId = " + ":" + MUNICIPALITY_ID_PARAMETER + "\n" +
            "ORDER BY l.name, l.id\n";

    static final String FIND_LOCALITY_POSTAL_CODES =
            "SELECT DISTINCT p.postalCode\n" +
            "FROM LocalityPostalCodeEntity p\n" +
            "WHERE p.localityId = " + ":" + LOCALITY_ID_PARAMETER + "\n" +
            "ORDER BY p.postalCode\n";

    static final String FIND_MUNICIPALITY_POSTAL_CODES =
            "SELECT DISTINCT p.postalCode\n" +
            "FROM LocalityPostalCodeEntity p\n" +
            "WHERE p.municipalityId = " + ":" + MUNICIPALITY_ID_PARAMETER + "\n" +
            "ORDER BY p.postalCode\n";

    static final String SEARCH =
            "WITH matches AS (\n" +
            "    SELECT\n" +
            "        m." + ID_COLUMN + " AS " + MUNICIPALITY_ID_COLUMN + ",\n" +
            "        CAST(NULL AS BIGINT) AS " + LOCALITY_ID_COLUMN + ",\n" +
            "        m." + NAME_COLUMN + " AS result_name,\n" +
            "        CASE\n" +
            "            WHEN " + ":" + POSTAL_PARAMETER + " THEN " + EXACT_MATCH_RANK + "\n" +
            "            WHEN " + ":" + QUERY_PARAMETER + " = ANY(\n" +
            "                string_to_array(m." + SEARCH_NAME_COLUMN + ", " + "'" + ALIAS_SEPARATOR + "'" + ")\n" +
            "            ) THEN " + EXACT_MATCH_RANK + "\n" +
            "            WHEN strpos(\n" +
            "                " + "'" + ALIAS_SEPARATOR + "'" + " || m." + SEARCH_NAME_COLUMN + ",\n" +
            "                " + "'" + ALIAS_SEPARATOR + "'" + " || " + ":" + QUERY_PARAMETER + "\n" +
            "            ) > 0 THEN " + PREFIX_MATCH_RANK + "\n" +
            "            ELSE " + PARTIAL_MATCH_RANK + "\n" +
            "        END AS relevance\n" +
            "    FROM " + MUNICIPALITIES_TABLE + " m\n" +
            "    WHERE (" + ":" + MUNICIPALITY_ID_PARAMETER + " = " + ALL_MUNICIPALITIES + " OR m." + ID_COLUMN +
                " = " + ":" + MUNICIPALITY_ID_PARAMETER + ")\n" +
            "      AND (\n" +
            "        (\n" +
            "            " + ":" + POSTAL_PARAMETER + " = FALSE\n" +
            "            AND strpos(m." + SEARCH_NAME_COLUMN + ", " + ":" + QUERY_PARAMETER + ") > 0\n" +
            "        )\n" +
            "        OR (\n" +
            "            " + ":" + POSTAL_PARAMETER + " = TRUE\n" +
            "            AND EXISTS (\n" +
            "                SELECT 1\n" +
            "                FROM " + LOCALITY_POSTAL_CODES_TABLE + " pc\n" +
            "                WHERE pc." + MUNICIPALITY_ID_COLUMN + " = m." + ID_COLUMN + "\n" +
            "                  AND pc." + LOCALITY_ID_COLUMN + " IS NULL\n" +
            "                  AND pc." + POSTAL_CODE_COLUMN + " = " + ":" + QUERY_PARAMETER + "\n" +
            "            )\n" +
            "        )\n" +
            "      )\n" +
            "\n" +
            "    UNION ALL\n" +
            "\n" +
            "    SELECT\n" +
            "        l." + MUNICIPALITY_ID_COLUMN + ",\n" +
            "        l." + ID_COLUMN + " AS " + LOCALITY_ID_COLUMN + ",\n" +
            "        l." + NAME_COLUMN + " AS result_name,\n" +
            "        CASE\n" +
            "            WHEN " + ":" + POSTAL_PARAMETER + " THEN " + EXACT_MATCH_RANK + "\n" +
            "            WHEN " + ":" + QUERY_PARAMETER + " = ANY(\n" +
            "                string_to_array(l." + SEARCH_NAME_COLUMN + ", " + "'" + ALIAS_SEPARATOR + "'" + ")\n" +
            "            ) THEN " + EXACT_MATCH_RANK + "\n" +
            "            WHEN strpos(\n" +
            "                " + "'" + ALIAS_SEPARATOR + "'" + " || l." + SEARCH_NAME_COLUMN + ",\n" +
            "                " + "'" + ALIAS_SEPARATOR + "'" + " || " + ":" + QUERY_PARAMETER + "\n" +
            "            ) > 0 THEN " + PREFIX_MATCH_RANK + "\n" +
            "            ELSE " + PARTIAL_MATCH_RANK + "\n" +
            "        END AS relevance\n" +
            "    FROM " + LOCALITIES_TABLE + " l\n" +
            "    WHERE (\n" +
            "        " + ":" + MUNICIPALITY_ID_PARAMETER + " = " + ALL_MUNICIPALITIES + "\n" +
            "        OR l." + MUNICIPALITY_ID_COLUMN + " = " + ":" + MUNICIPALITY_ID_PARAMETER + "\n" +
            "    )\n" +
            "      AND (\n" +
            "        (\n" +
            "            " + ":" + POSTAL_PARAMETER + " = FALSE\n" +
            "            AND strpos(l." + SEARCH_NAME_COLUMN + ", " + ":" + QUERY_PARAMETER + ") > 0\n" +
            "        )\n" +
            "        OR (\n" +
            "            " + ":" + POSTAL_PARAMETER + " = TRUE\n" +
            "            AND EXISTS (\n" +
            "                SELECT 1\n" +
            "                FROM " + LOCALITY_POSTAL_CODES_TABLE + " pc\n" +
            "                WHERE pc." + LOCALITY_ID_COLUMN + " = l." + ID_COLUMN + "\n" +
            "                  AND pc." + POSTAL_CODE_COLUMN + " = " + ":" + QUERY_PARAMETER + "\n" +
            "            )\n" +
            "        )\n" +
            "      )\n" +
            "),\n" +
            "paginated_matches AS (\n" +
            "    SELECT *\n" +
            "    FROM matches\n" +
            "    ORDER BY\n" +
            "        relevance,\n" +
            "        CASE WHEN " + LOCALITY_ID_COLUMN + " IS NULL THEN " + MUNICIPALITY_SORT_RANK + " ELSE " +
                LOCALITY_SORT_RANK + " END,\n" +
            "        result_name,\n" +
            "        " + MUNICIPALITY_ID_COLUMN + ",\n" +
            "        " + LOCALITY_ID_COLUMN + "\n" +
            "    LIMIT " + ":" + LIMIT_PARAMETER + "\n" +
            "    OFFSET " + ":" + OFFSET_PARAMETER + "\n" +
            ")\n" +
            "SELECT\n" +
            "    m." + ID_COLUMN + " AS \"municipalityId\",\n" +
            "    m." + INE_CODE_COLUMN + " AS \"municipalityCode\",\n" +
            "    m." + NAME_COLUMN + " AS \"municipalityName\",\n" +
            "    l." + ID_COLUMN + " AS \"localityId\",\n" +
            "    l." + INE_CODE_COLUMN + " AS \"localityCode\",\n" +
            "    l." + NAME_COLUMN + " AS \"localityName\",\n" +
            "    l." + KIND_COLUMN + " AS \"localityKind\",\n" +
            "    parent." + NAME_COLUMN + " AS \"parentLocalityName\",\n" +
            "    p." + ID_COLUMN + " AS \"provinceId\",\n" +
            "    p." + NAME_COLUMN + " AS \"provinceName\",\n" +
            "    ac." + ID_COLUMN + " AS \"autonomousCommunityId\",\n" +
            "    ac." + NAME_COLUMN + " AS \"autonomousCommunityName\",\n" +
            "    c." + ID_COLUMN + " AS \"countryId\",\n" +
            "    c." + NAME_COLUMN + " AS \"countryName\",\n" +
            "    COALESCE(\n" +
            "        (\n" +
            "            SELECT string_agg(\n" +
            "                DISTINCT pc." + POSTAL_CODE_COLUMN + ",\n" +
            "                " + "'" + POSTAL_CODE_SEPARATOR + "'" + " ORDER BY pc." + POSTAL_CODE_COLUMN + "\n" +
            "            )\n" +
            "            FROM " + LOCALITY_POSTAL_CODES_TABLE + " pc\n" +
            "            WHERE pc." + MUNICIPALITY_ID_COLUMN + " = m." + ID_COLUMN + "\n" +
            "              AND (\n" +
            "                  pm." + LOCALITY_ID_COLUMN + " IS NULL\n" +
            "                  OR pc." + LOCALITY_ID_COLUMN + " = pm." + LOCALITY_ID_COLUMN + "\n" +
            "              )\n" +
            "        ),\n" +
            "        ''\n" +
            "    ) AS \"postalCodes\"\n" +
            "FROM paginated_matches pm\n" +
            "JOIN " + MUNICIPALITIES_TABLE + " m ON m." + ID_COLUMN + " = pm." + MUNICIPALITY_ID_COLUMN + "\n" +
            "JOIN " + PROVINCES_TABLE + " p ON p." + ID_COLUMN + " = m." + PROVINCE_ID_COLUMN + "\n" +
            "JOIN " + AUTONOMOUS_COMMUNITIES_TABLE + " ac\n" +
            "    ON ac." + ID_COLUMN + " = p." + AUTONOMOUS_COMMUNITY_ID_COLUMN + "\n" +
            "JOIN " + COUNTRIES_TABLE + " c ON c." + ID_COLUMN + " = ac." + COUNTRY_ID_COLUMN + "\n" +
            "LEFT JOIN " + LOCALITIES_TABLE + " l ON l." + ID_COLUMN + " = pm." + LOCALITY_ID_COLUMN + "\n" +
            "LEFT JOIN " + LOCALITIES_TABLE + " parent ON parent." + ID_COLUMN + " = l." + PARENT_ID_COLUMN + "\n" +
            "ORDER BY\n" +
            "    pm.relevance,\n" +
            "    CASE WHEN pm." + LOCALITY_ID_COLUMN + " IS NULL THEN " + MUNICIPALITY_SORT_RANK + " ELSE " +
                LOCALITY_SORT_RANK + " END,\n" +
            "    pm.result_name,\n" +
            "    pm." + MUNICIPALITY_ID_COLUMN + ",\n" +
            "    pm." + LOCALITY_ID_COLUMN + "\n";

    private GeographyQueryConstant() {
        // no-op
    }
}
