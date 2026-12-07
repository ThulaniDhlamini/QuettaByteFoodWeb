package com.fooddelivery.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Opens connections to the Derby database.
 *
 * Defaults match the original development setup. They can be overridden
 * without recompiling using JVM properties (-Dqbf.db.url=...) or the
 * environment variables QBF_DB_URL, QBF_DB_USER and QBF_DB_PASSWORD.
 */
public class DBConnection {

    private static final String URL = setting("qbf.db.url", "QBF_DB_URL",
            "jdbc:derby://localhost:1527/food_delivery_db");
    private static final String USER = setting("qbf.db.user", "QBF_DB_USER", "app");
    private static final String PASSWORD = setting("qbf.db.password", "QBF_DB_PASSWORD", "123");

    private static String setting(String property, String env, String fallback) {
        String value = System.getProperty(property);
        if (value == null || value.isEmpty()) {
            value = System.getenv(env);
        }
        return value == null || value.isEmpty() ? fallback : value;
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
