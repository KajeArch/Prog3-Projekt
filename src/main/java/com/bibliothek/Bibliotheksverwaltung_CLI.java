package com.bibliothek;

import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;

public class Bibliotheksverwaltung_CLI 
{
    /**
     * Initialisiert die Datenbank, und lädt das Schema aus der Datei.
     * @param connection
     * @throws IOException
     * @throws SQLException
     */
    public static void initializeDatabase(Connection connection) throws IOException, SQLException {
        try (var input = Bibliotheksverwaltung_CLI.class.getResourceAsStream("/db/schema.sql")) {
            if (input == null) {
                throw new IOException("Das Schema konnte nicht geladen werden.");
            }
            String schema = new String(input.readAllBytes());
            try (var statement = connection.createStatement()) {
                statement.executeUpdate(schema);
            }
        }
    }

    public static void main( String[] args )
    {

        System.out.println( "Hello World!" );
    }
}
