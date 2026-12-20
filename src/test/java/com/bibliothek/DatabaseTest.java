/* Hier befinden sich alle Testfälle für die Datenbank */

package com.bibliothek;

import java.io.IOException;
import java.sql.SQLException;

import static org.sqlite.SQLiteErrorCode.SQLITE_CONSTRAINT_CHECK;
import static org.sqlite.SQLiteErrorCode.SQLITE_CONSTRAINT_FOREIGNKEY;
import static org.sqlite.SQLiteErrorCode.SQLITE_CONSTRAINT_PRIMARYKEY;
import static org.sqlite.SQLiteErrorCode.SQLITE_CONSTRAINT_TRIGGER;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;

import org.jooq.DSLContext;
import org.jooq.SQLDialect;
import org.jooq.exception.DataAccessException;
import org.jooq.impl.DSL;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.function.Executable;

import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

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

    private void insertBook() {
        db.execute(INSERT_BOOK, ISBN, "Test1234", "Garfield", 1999);
    }

    private void insertCopy() {
        db.execute("INSERT INTO copysample (isbn) VALUES (?)", ISBN);
    }

    private static void assertConstraint(SQLiteErrorCode expected, Executable operation) {
        DataAccessException error = assertThrows(DataAccessException.class, operation);
        SQLiteException cause = assertInstanceOf(SQLiteException.class, error.getCause());
        assertEquals(expected, cause.getResultCode(), error::getMessage);
    }

    /**
     * Testet, ob die Datenbank nach Initialisierung wieder leer ist.
     */
    @Test
    public void bookTest() {
        assertEquals(0, db.fetchCount(DSL.table("book")));
    }

    /**
     * Testet, ob ein Buch erfolgreich hinzugefügt wird.
     */
    @Test
    public void bookAddTest() {
        insertBook();
        var book = db.fetchSingle("SELECT title FROM book WHERE isbn = ?", ISBN);
        assertEquals("Test1234", book.get("title", String.class));
    }

    /**
     * Testet, ob ein Buch erfolgreich gelöscht wird.
     */
    @Test
    public void bookRemoveTest() {
        insertBook();
        assertEquals(1, db.execute("DELETE FROM book WHERE isbn = ?", ISBN));
        assertEquals(0, db.fetchCount(DSL.table("book")));
    }

    /**
     * Testet, ob ein Buch und eine Kopie korrekt miteinander verknüpft sind.
     */
    void assertBookAndCopy() {
        var row = db.fetchOne("""
                SELECT b.title, b.author, b.publication_year, c.availability
                FROM book b JOIN copysample c ON c.isbn = b.isbn
                WHERE b.isbn = ?
                """, ISBN);
        assertEquals("Test1234", row.get("title"));
        assertEquals("Garfield", row.get("author"));
        assertEquals(1999, row.get("publication_year"));
        assertEquals(Boolean.TRUE, row.get("availability"));
    }

    /**
     * Testest, ob nach Neustart der Datenbank Buch und Exemplar noch vorhanden sind.
     */
    @Test
    void bookCopySurviveRestart() throws SQLException {
        insertBook();
        insertCopy();

        connection.close();
        openConnection();

        assertBookAndCopy();
    }

    /**
     * 
     * Testet, ob das hinzugefügte Exemplar den Status "Aktiv" hat bzw. verfügbar ist.
     * 
    */
    @Test
    void newBookCopyHasActiveStatus() {
        insertBook();
        insertCopy();

        var copy = db.fetchSingle("SELECT availability FROM copysample WHERE isbn = ?", ISBN);
        assertEquals(Boolean.TRUE, copy.get("availability"));
    }

    /**
     * 
     * Testet, ob ein Buch mit gleicher Exemplar-ID nicht doppelt hinzugefügt werden kann.
     * 
     */
    @Test
    void duplicateSampleIsRejected() {
        insertBook();
        String insert = "INSERT INTO copysample (copysampleID, isbn) VALUES (?, ?)";
        db.execute(insert, 42, ISBN);

        assertConstraint(SQLITE_CONSTRAINT_PRIMARYKEY, () -> db.execute(insert, 42, ISBN));
    }

    /**
     * 
     * Testet, ob ein Exemplar ohne entsprechendes Buch hinzugefügt werden kann.
     */
    @Test
    void sampleCopyWithoutBookIsRejected() {
        assertConstraint(SQLITE_CONSTRAINT_FOREIGNKEY, () -> db.execute("INSERT INTO copysample (isbn) VALUES (?)", ISBN));
    }


    /**
     * Testet, ob ein Buch mit gleicher ISBN nicht erneut hinzugefügt werden kann.
     */
    @Test
    void duplicateIsbnIsRejected() {
        insertBook();
        assertConstraint(SQLITE_CONSTRAINT_PRIMARYKEY, () -> db.execute(INSERT_BOOK, ISBN, "BuchTest123421", "Heinz", 2021));
    }

    /**
     * Testet, ob ein Buch mit leerer ISBN nicht hinzugefügt werden kann.
     */
    @Test
    void blankIsbnIsRejected() {
        assertConstraint(SQLITE_CONSTRAINT_CHECK, () -> db.execute(INSERT_BOOK, "", "Grab der Schmetterlinge", "Aya Tanaka", 2016));
    }

    /**
     * Testet, ob eine ISBN nachträglich noch geändert werden kann. Das sollte natürlich nicht möglich sein.
     */
    @Test
    void invalidIsbnUpdateOriginalBookUnchanged() {
       insertBook();
        assertConstraint(SQLITE_CONSTRAINT_TRIGGER,
                () -> db.execute("UPDATE book SET isbn = ? WHERE isbn = ?", "978-1-34-324681-2", ISBN));
        assertEquals(ISBN, db.fetchSingle("SELECT isbn FROM book").get("isbn"));
    }

    /**
     * Testet, ob ein Buch mit leerem Titel nicht hinzugefügt werden kann.
     */
    @Test
    void blankTitleIsRejected() {
        assertConstraint(SQLITE_CONSTRAINT_CHECK, () -> db.execute(INSERT_BOOK, "978-1-34-324681-2", "", "Aya Tanaka", 2016));
    }

    /**
     * Testet, ob ein Buch mit leerem Autor nicht hinzugefügt werden kann.
     */
    @Test
    void blankAuthorIsRejected() {
        assertConstraint(SQLITE_CONSTRAINT_CHECK, () -> db.execute(INSERT_BOOK, "978-1-34-324681-2", "Grab der Schmetterlinge", "", 2016));
    }
    
    /**
     * Testet, ob ein Buch mit ungültigem Erscheinungsjahr nicht hinzugefügt werden kann.
     */
    @Test
    void invalidPublicationYearIsRejected() {
        assertConstraint(SQLITE_CONSTRAINT_CHECK, () -> db.execute(INSERT_BOOK, "978-1-34-324681-2", "Grab der Schmetterlinge", "Aya Tanaka", -1));
    }

    /**
     * Testet, ob ein Buch mit einem Erscheinungsjahr in der Zukunft nicht hinzugefügt werden kann.
     */
    @Test
    void futurePublicationYearIsRejected() {
        assertConstraint(SQLITE_CONSTRAINT_CHECK, () -> db.execute(INSERT_BOOK, "978-1-34-324681-2", "Grab der Schmetterlinge", "Aya Tanaka", 2027));
    }

    /**
     * Testet, ob mehrere Exemplare desselben Buches hinzugefügt werden können.
     */
    @Test
    void multipleCopiesOfSameBookAreAllowed() {
        insertBook();
        insertCopy();
        insertCopy();

        var copies = db.fetch("SELECT DISTINCT copysampleID FROM copysample WHERE isbn = ?", ISBN);
        assertEquals(2, copies.size());    }


    /**
     * Testet, ob nur gültige ISBN-Formate akzeptiert werden. ISBN-10 und ISBN-13 sind erlaubt.
     */
    @ParameterizedTest
    @ValueSource(strings = {"3-925177-11-6", "978-3-16-148410-0", "0-306-40615-2", "978-1-56619-909-4"})
    void validIsbnIsAccepted(String isbn) {
        db.execute(INSERT_BOOK, isbn, "Test1234", "ASDF", 2024);
        assertEquals(1, db.fetchCount(DSL.table("book")));
    }
    

    /**
     * Testet, ob erfolgreich eine Datenbankverbindung aufgebaut wird
     */
    @Test
    void testDatabaseConnection() throws SQLException {
        assertTrue(connection != null && !connection.isClosed(), "Datenbankverbindung konnte nicht aufgebaut werden.");
    }

}
