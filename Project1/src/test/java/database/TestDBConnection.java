package database;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class TestDBConnection extends DBConnection {

    @Override
    public Connection getConnection() throws SQLException {

        Properties properties = new Properties();

        try (InputStream input = getClass()
                .getClassLoader()
                .getResourceAsStream("db-test.properties")) {

            if (input == null) {
                throw new SQLException(
                        "db-test.properties not found"
                );
            }

            properties.load(input);

        } catch (IOException e) {
            throw new SQLException(
                    "Unable to load test database properties", e
            );
        }

        String url = properties.getProperty("db.url");
        String username = properties.getProperty("db.username");
        String password = properties.getProperty("db.password");

        // Safety check
        if (url == null || !url.startsWith(
                "jdbc:mysql://localhost:3306/banking_system_test?")) {

            throw new SQLException(
                    "Integration tests must use the test database"
            );
        }

        Connection connection = DriverManager.getConnection(
                url, username, password
        );

        if (!"banking_system_test".equals(connection.getCatalog())) {
            connection.close();

            throw new SQLException(
                    "Incorrect database selected"
            );
        }

        return connection;
    }
}