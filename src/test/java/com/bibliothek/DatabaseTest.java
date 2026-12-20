/* Hier befinden sich alle Testfälle für die Datenbank */

package com.bibliothek;

import java.io.IOException;
import java.sql.SQLException;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;

import org.jooq.DSLContext;
import org.jooq.SQLDialect;
import org.jooq.exception.DataAccessException;
import org.jooq.impl.DSL;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.*;

import org.sqlite.SQLiteErrorCode;
import org.sqlite.SQLiteException;

public class DatabaseTest {

    @TempDir
    Path tempDir;

    private static final String ISBN = "3-925177-11-6";
    private static final String INSERT_BOOK = "INSERT INTO book (isbn, title, author, publication_year) VALUES (?, ?, ?, ?)";

    private Connection connection;
    private DSLContext db;

    @BeforeEach
    void setup() throws SQLException, IOException {
        openConnection();
        Bibliotheksverwaltung_CLI.initializeDatabase(connection);
    }

    /**
     * Öffnet eine Verbindung zur Datenbank.
     * @throws SQLException
     */
    private void openConnection() throws SQLException {
        connection = DriverManager.getConnection("jdbc:sqlite:" + tempDir.resolve("bibliothek.db"));
        db = DSL.using(connection, SQLDialect.SQLITE);
        db.execute("PRAGMA foreign_keys = ON");
    }
    
    @AfterEach
    void closeConnection() throws SQLException {
        if (connection != null && !connection.isClosed()) {
            connection.close();
            db = null;
        }
    }

    /**
     * Testet, ob erfolgreich eine Datenbankverbindung aufgebaut wird
     */
    @Test
    void testDatabaseConnection() throws SQLException {
        assertTrue(connection != null && !connection.isClosed(), "Datenbankverbindung konnte nicht aufgebaut werden.");
    }

}
