package com.planejamentomensal.category.infra;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sqlite.SQLiteDataSource;

class CategoryBudgetMigrationIT {

    @TempDir
    Path dir;

    @Test
    @DisplayName("IMP-74: categories created before the budget existed are updated without a budget")
    void existingCategoriesHaveNoBudget() throws SQLException {
        // Given a database before the budget column, with one category
        SQLiteDataSource source = new SQLiteDataSource();
        source.setUrl("jdbc:sqlite:" + dir.resolve("old.db"));
        Flyway.configure().dataSource(source).locations("classpath:db/migration").target("12").load().migrate();
        try (Connection connection = source.getConnection(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("INSERT INTO category (name, color, icon) VALUES ('Mercado', '#22C55E', 'cart')");
        }
        // When it is updated
        Flyway.configure().dataSource(source).locations("classpath:db/migration").load().migrate();
        // Then the category has no budget and the IPCA table is empty
        try (Connection connection = source.getConnection(); Statement statement = connection.createStatement();
                ResultSet rows = statement.executeQuery("SELECT budget, (SELECT COUNT(*) FROM inflation_rate) AS rates "
                        + "FROM category WHERE name = 'Mercado'")) {
            assertThat(rows.next()).isTrue();
            assertThat(rows.getObject("budget")).isNull();
            assertThat(rows.getInt("rates")).isZero();
        }
    }
}
