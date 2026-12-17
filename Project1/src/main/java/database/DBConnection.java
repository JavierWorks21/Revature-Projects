package database;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class DBConnection {

    public Connection getConnection() throws SQLException {

        Properties properties = new Properties();

        try (InputStream input = DBConnection.class
                .getClassLoader()
                .getResourceAsStream("db.properties")) {

            if (input == null) {
                throw new SQLException("db.properties not found");
            }

            properties.load(input);

        } catch (IOException e) {
            throw new SQLException(
                "Unable to load database properties", e
            );
        }

        String dbURL = properties.getProperty("db.url");
        String userName = properties.getProperty("db.username");
        String dbPassword = properties.getProperty("db.password");

        return DriverManager.getConnection(
            dbURL, userName, dbPassword
        );
    }
}