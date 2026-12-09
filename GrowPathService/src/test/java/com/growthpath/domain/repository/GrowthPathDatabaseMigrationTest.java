package com.growthpath.domain.repository;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

/** Verifies that startup tracks the baseline and UI alignment migrations and makes the schema available to JPA. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
class GrowthPathDatabaseMigrationTest {

    @Autowired
    private Flyway flyway;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void startupTracksMigrationsAndCreatesDomainTables() {
        assertThat(flyway.info().applied())
                .extracting(MigrationInfo::getVersion)
                .contains(MigrationVersion.fromVersion("1"), MigrationVersion.fromVersion("2"));

        var tableNames = jdbc.queryForList("""
                SELECT table_name
                FROM information_schema.tables
                WHERE table_schema = current_schema()
                """, String.class);

        assertThat(tableNames).contains(
                "categories", "contents", "tags", "content_tags", "comments",
                "content_likes", "content_daily_views", "contact_messages", "site_settings");
    }
}
