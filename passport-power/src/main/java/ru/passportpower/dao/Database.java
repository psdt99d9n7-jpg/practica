package ru.passportpower.dao;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

/** Одно JDBC-соединение с SQLite и создание схемы. */
public class Database implements AutoCloseable {

    private static final List<String> SCHEMA = List.of(
            "PRAGMA foreign_keys = ON",
            """
            CREATE TABLE IF NOT EXISTS country (
                code      TEXT PRIMARY KEY,
                name      TEXT NOT NULL,
                sort_name TEXT NOT NULL
            )""",
            """
            CREATE TABLE IF NOT EXISTS visa_rule (
                id          TEXT PRIMARY KEY,
                name        TEXT NOT NULL,
                name_search TEXT NOT NULL,
                description TEXT NOT NULL DEFAULT '' CHECK (length(description) <= 255),
                passport    TEXT NOT NULL REFERENCES country(code),
                destination TEXT NOT NULL REFERENCES country(code),
                status      TEXT NOT NULL,
                max_days    INTEGER,
                created_at  INTEGER NOT NULL,
                updated_at  INTEGER NOT NULL,
                UNIQUE (passport, destination),
                CHECK (passport <> destination)
            )""",
            "CREATE INDEX IF NOT EXISTS idx_rule_name ON visa_rule(name_search)",
            "CREATE INDEX IF NOT EXISTS idx_rule_status ON visa_rule(status)");

    private final Connection connection;

    private Database(String url) {
        try {
            connection = DriverManager.getConnection(url);
            try (Statement st = connection.createStatement()) {
                for (String sql : SCHEMA) {
                    st.execute(sql);
                }
            }
        } catch (SQLException e) {
            throw new DaoException("Не удалось открыть базу данных", e);
        }
    }

    public static Database open(Path file) {
        try {
            Path parent = file.toAbsolutePath().getParent();
            Files.createDirectories(parent);
        } catch (java.io.IOException e) {
            throw new DaoException("Не удалось создать папку для базы: " + file, e);
        }
        return new Database("jdbc:sqlite:" + file.toAbsolutePath());
    }

    public static Database inMemory() {
        return new Database("jdbc:sqlite::memory:");
    }

    Connection connection() {
        return connection;
    }

    /** Выполняет действие в транзакции: либо всё, либо ничего. */
    public void inTransaction(Runnable action) {
        try {
            connection.setAutoCommit(false);
            try {
                action.run();
                connection.commit();
            } catch (RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new DaoException("Ошибка транзакции", e);
        }
    }

    /** Отмечены ли стартовые данные как уже загруженные. */
    public boolean isSeeded() {
        try (Statement st = connection.createStatement();
             var rs = st.executeQuery("PRAGMA user_version")) {
            return rs.next() && rs.getInt(1) > 0;
        } catch (SQLException e) {
            throw new DaoException("Не удалось прочитать версию базы", e);
        }
    }

    public void markSeeded() {
        try (Statement st = connection.createStatement()) {
            st.execute("PRAGMA user_version = 1");
        } catch (SQLException e) {
            throw new DaoException("Не удалось записать версию базы", e);
        }
    }

    @Override
    public void close() {
        try {
            connection.close();
        } catch (SQLException e) {
            throw new DaoException("Не удалось закрыть базу данных", e);
        }
    }
}
