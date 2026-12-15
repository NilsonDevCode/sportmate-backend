package com.sportmate.backend.geography.infrastructure.persistence.repository;

import com.sportmate.backend.geography.application.dto.GeographyOptionDto;
import com.sportmate.backend.geography.application.dto.LocalityOptionDto;
import com.sportmate.backend.geography.infrastructure.persistence.entity.MunicipalityEntity;
import com.sportmate.backend.geography.infrastructure.persistence.projection.GeographySearchProjection;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

/**
 * Provides read-only access to the geographical catalogue.
 */
public interface GeographyRepository
        extends Repository<MunicipalityEntity, Long> {

    @Query("""
            SELECT new com.sportmate.backend.geography.application.dto.GeographyOptionDto(
                c.id,
                c.code,
                c.name
            )
            FROM CountryEntity c
            ORDER BY c.name, c.id
            """)
    List<GeographyOptionDto> findCountries();

    @Query("""
            SELECT new com.sportmate.backend.geography.application.dto.GeographyOptionDto(
                c.id,
                c.ineCode,
                c.name
            )
            FROM AutonomousCommunityEntity c
            ORDER BY c.name, c.id
            """)
    List<GeographyOptionDto> findCommunities();

    @Query("""
            SELECT new com.sportmate.backend.geography.application.dto.GeographyOptionDto(
                p.id,
                p.ineCode,
                p.name
            )
            FROM ProvinceEntity p
            WHERE p.autonomousCommunityId = :communityId
            ORDER BY p.name, p.id
            """)
    List<GeographyOptionDto> findProvinces(
            @Param("communityId") Long communityId
    );

    @Query("""
            SELECT new com.sportmate.backend.geography.application.dto.GeographyOptionDto(
                m.id,
                m.ineCode,
                m.name
            )
            FROM MunicipalityEntity m
            WHERE m.provinceId = :provinceId
            ORDER BY m.name, m.id
            """)
    List<GeographyOptionDto> findMunicipalities(
            @Param("provinceId") Long provinceId
    );

    @Query("""
            SELECT new com.sportmate.backend.geography.application.dto.LocalityOptionDto(
                l.id,
                l.ineCode,
                l.name,
                l.kind,
                l.parentId,
                parent.name
            )
            FROM LocalityEntity l
            LEFT JOIN LocalityEntity parent ON parent.id = l.parentId
            WHERE l.municipalityId = :municipalityId
            ORDER BY l.name, l.id
            """)
    List<LocalityOptionDto> findLocalities(
            @Param("municipalityId") Long municipalityId
    );

    @Query("""
            SELECT DISTINCT p.postalCode
            FROM LocalityPostalCodeEntity p
            WHERE p.localityId = :localityId
            ORDER BY p.postalCode
            """)
    List<String> findLocalityPostalCodes(
            @Param("localityId") Long localityId
    );

    @Query("""
            SELECT DISTINCT p.postalCode
            FROM LocalityPostalCodeEntity p
            WHERE p.municipalityId = :municipalityId
            ORDER BY p.postalCode
            """)
    List<String> findMunicipalityPostalCodes(
            @Param("municipalityId") Long municipalityId
    );

    @Query(value = """
            WITH matches AS (
                SELECT
                    m.id AS municipality_id,
                    CAST(NULL AS BIGINT) AS locality_id,
                    m.name AS result_name,
                    CASE
                        WHEN :postal THEN 0
                        WHEN :query = ANY(
                            string_to_array(m.search_name, ' | ')
                        ) THEN 0
                        WHEN strpos(
                            ' | ' || m.search_name,
                            ' | ' || :query
                        ) > 0 THEN 1
                        ELSE 2
                    END AS relevance
                FROM municipalities m
                WHERE (:municipalityId = 0 OR m.id = :municipalityId)
                  AND (
                    (
                        :postal = FALSE
                        AND strpos(m.search_name, :query) > 0
                    )
                    OR (
                        :postal = TRUE
                        AND EXISTS (
                            SELECT 1
                            FROM locality_postal_codes pc
                            WHERE pc.municipality_id = m.id
                              AND pc.locality_id IS NULL
                              AND pc.postal_code = :query
                        )
                    )
                  )

                UNION ALL

                SELECT
                    l.municipality_id,
                    l.id AS locality_id,
                    l.name AS result_name,
                    CASE
                        WHEN :postal THEN 0
                        WHEN :query = ANY(
                            string_to_array(l.search_name, ' | ')
                        ) THEN 0
                        WHEN strpos(
                            ' | ' || l.search_name,
                            ' | ' || :query
                        ) > 0 THEN 1
                        ELSE 2
                    END AS relevance
                FROM localities l
                WHERE (
                    :municipalityId = 0
                    OR l.municipality_id = :municipalityId
                )
                  AND (
                    (
                        :postal = FALSE
                        AND strpos(l.search_name, :query) > 0
                    )
                    OR (
                        :postal = TRUE
                        AND EXISTS (
                            SELECT 1
                            FROM locality_postal_codes pc
                            WHERE pc.locality_id = l.id
                              AND pc.postal_code = :query
                        )
                    )
                  )
            ),
            paginated_matches AS (
                SELECT *
                FROM matches
                ORDER BY
                    relevance,
                    CASE WHEN locality_id IS NULL THEN 0 ELSE 1 END,
                    result_name,
                    municipality_id,
                    locality_id
                LIMIT :limit
                OFFSET :offset
            )
            SELECT
                m.id AS "municipalityId",
                m.ine_code AS "municipalityCode",
                m.name AS "municipalityName",
                l.id AS "localityId",
                l.ine_code AS "localityCode",
                l.name AS "localityName",
                l.kind AS "localityKind",
                parent.name AS "parentLocalityName",
                p.id AS "provinceId",
                p.name AS "provinceName",
                ac.id AS "autonomousCommunityId",
                ac.name AS "autonomousCommunityName",
                c.id AS "countryId",
                c.name AS "countryName",
                COALESCE(
                    (
                        SELECT string_agg(
                            DISTINCT pc.postal_code,
                            ',' ORDER BY pc.postal_code
                        )
                        FROM locality_postal_codes pc
                        WHERE pc.municipality_id = m.id
                          AND (
                              pm.locality_id IS NULL
                              OR pc.locality_id = pm.locality_id
                          )
                    ),
                    ''
                ) AS "postalCodes"
            FROM paginated_matches pm
            JOIN municipalities m ON m.id = pm.municipality_id
            JOIN provinces p ON p.id = m.province_id
            JOIN autonomous_communities ac
                ON ac.id = p.autonomous_community_id
            JOIN countries c ON c.id = ac.country_id
            LEFT JOIN localities l ON l.id = pm.locality_id
            LEFT JOIN localities parent ON parent.id = l.parent_id
            ORDER BY
                pm.relevance,
                CASE WHEN pm.locality_id IS NULL THEN 0 ELSE 1 END,
                pm.result_name,
                pm.municipality_id,
                pm.locality_id
            """, nativeQuery = true)
    List<GeographySearchProjection> search(
            @Param("query") String query,
            @Param("postal") boolean isPostal,
            @Param("municipalityId") Long municipalityId,
            @Param("limit") int limit,
            @Param("offset") long offset
    );
}