package com.movies.listeners;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

/**
 * Initializes the H2 database when the web application starts.
 * Executes the schema and data seeding from 'init-db.sql'.
 */
@WebListener
public class DatabaseSetupListener implements ServletContextListener {

    private static final String DB_URL = "jdbc:h2:~/moviesrentaldb;AUTO_SERVER=TRUE";
    private static final String DB_USER = "sa";
    private static final String DB_PASSWORD = "";

    /**
     * Triggered on application startup to set up the database environment.
     */
    @Override
    public void contextInitialized(ServletContextEvent sce) {
        System.out.println("Initializing H2 Database...");
        try {
            Class.forName("org.h2.Driver");
            try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
                 Statement stmt = conn.createStatement();
                 InputStream is = sce.getServletContext().getResourceAsStream("/init-db.sql")) {
                 
                if (is != null) {
                    // Reads SQL script from resources and executes it
                    String sql = new String(is.readAllBytes(), StandardCharsets.UTF_8);
                    stmt.execute(sql);
                    System.out.println("Database tables created and initialized successfully.");
                } else {
                    System.err.println("Database initialization error: /init-db.sql not found.");
                }
            }
        } catch (Exception e) {
            System.err.println("Critical failure during database setup: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Triggered on application shutdown for cleanup logic.
     */
    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        System.out.println("Shutting down Database Setup Listener...");
    }
}