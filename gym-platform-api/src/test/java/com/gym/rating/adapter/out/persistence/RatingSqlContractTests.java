package com.gym.rating.adapter.out.persistence;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class RatingSqlContractTests {
    private static final Path MIGRATION = Path.of(
            "src/main/resources/db/migration/V052__rating_foundation.sql"
    );

    @Test
    void migrationKeepsOnePtRatingSourceAndDatabasePrivacyGuards() throws IOException {
        String sql = Files.readString(MIGRATION);

        assertTrue(sql.contains("DROP TABLE pt.pt_rating"));
        assertTrue(sql.contains("ux_rating_pt_booking_once"));
        assertTrue(sql.contains("ck_rating_pt_booking_required"));
        assertTrue(sql.contains("ck_rating_pt_author_hidden"));
        assertTrue(sql.contains("author_visible_to_subject SET DEFAULT false"));
        assertTrue(sql.contains("ADD COLUMN branch_id BIGINT NOT NULL"));
    }

    @Test
    void searchUsesBranchScopeAndWindowCountWithoutCrossSchemaJoin() throws IOException {
        String sql = Files.readString(Path.of(
                "src/main/resources/sql/rating/search_pt_ratings.sql"
        ));

        assertTrue(sql.contains("rating.branch_id = :branchId"));
        assertTrue(sql.contains("count(*) OVER ()"));
        assertTrue(!sql.contains("JOIN pt."));
        assertTrue(!sql.contains("JOIN member."));
        assertTrue(!sql.contains("JOIN booking."));
    }
}
