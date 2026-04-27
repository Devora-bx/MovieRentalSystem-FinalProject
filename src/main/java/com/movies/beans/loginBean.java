package com.movies.beans;

import java.io.Serializable;
import java.sql.*;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.enterprise.context.SessionScoped;
import jakarta.inject.Named;

/**
 * Session-scoped bean managing user authentication and authorization.
 * Handles login, registration, password recovery, and session management.
 */
@Named("loginBean")
@SessionScoped
public class loginBean implements Serializable {
    private static final long serialVersionUID = 1L;

    private String username;
    private String password;
    private String role;
    private boolean userFound = false; // Flag to control password recovery steps

    // Database Connection Settings
    private final String DB_URL = "jdbc:h2:~/moviesrentaldb;AUTO_SERVER=TRUE";
    private final String DB_USER = "sa";
    private final String DB_PASS = "";

    public loginBean() {}

    // --- Getters and Setters ---
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public boolean isUserFound() { return userFound; }
    public void setUserFound(boolean userFound) { this.userFound = userFound; }

    /**
     * Grants guest access to the catalog without requiring authentication.
     */
    public String viewCatalog() {
        this.username = null; 
        this.password = ""; 
        this.role = "guest"; 
        return "catalog?faces-redirect=true";
    }

    // --- Password Recovery Logic ---

    /**
     * Step 1: Validates if the entered username exists in the database.
     */
    public void verifyUser() {
        try {
            Class.forName("org.h2.Driver");
            try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {
                String sql = "SELECT COUNT(*) FROM Users WHERE username = ?";
                PreparedStatement ps = conn.prepareStatement(sql);
                ps.setString(1, username);
                ResultSet rs = ps.executeQuery();
                
                if (rs.next() && rs.getInt(1) > 0) {
                    this.userFound = true;
                } else {
                    addMessage(FacesMessage.SEVERITY_ERROR, "שגיאה", "שם המשתמש לא נמצא במערכת.");
                }
            }
        } catch (Exception e) { 
            e.printStackTrace(); 
        }
    }

    /**
     * Step 2: Updates the user's password in the database.
     */
    public String updatePassword() {
        try {
            try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {
                String sql = "UPDATE Users SET password = ? WHERE username = ?";
                PreparedStatement ps = conn.prepareStatement(sql);
                ps.setString(1, password); 
                ps.setString(2, username);
                ps.executeUpdate();
                
                // Reset state after successful update
                this.userFound = false;
                this.password = "";
                
                FacesContext.getCurrentInstance().getExternalContext().getFlash().setKeepMessages(true);
                addMessage(FacesMessage.SEVERITY_INFO, "הצלחה!", "הסיסמה עודכנה בהצלחה. כעת ניתן להתחבר.");
                
                return "login?faces-redirect=true";
            }
        } catch (Exception e) { 
            e.printStackTrace(); 
        }
        return null;
    }

    // --- Authentication Logic ---

    /**
     * Registers a new user with a default 'user' role.
     */
    public String register() {
        try {
            Class.forName("org.h2.Driver");
            try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {
                String sql = "INSERT INTO Users (username, password, role) VALUES (?, ?, 'user')";
                PreparedStatement ps = conn.prepareStatement(sql);
                ps.setString(1, username);
                ps.setString(2, password);

                if (ps.executeUpdate() > 0) {
                    FacesContext.getCurrentInstance().getExternalContext().getFlash().setKeepMessages(true);
                    addMessage(FacesMessage.SEVERITY_INFO, "הצלחה!", "המשתמש נוצר בהצלחה.");
                    this.username = ""; 
                    this.password = "";
                    return "login?faces-redirect=true";
                }
            }
        } catch (SQLException e) {
            if (e.getErrorCode() == 23505) { // Unique constraint violation
                addMessage(FacesMessage.SEVERITY_ERROR, "שגיאה", "שם המשתמש תפוס.");
            }
            e.printStackTrace();
        } catch (Exception e) { 
            e.printStackTrace(); 
        }
        return null;
    }

    /**
     * Authenticates user credentials and redirects based on assigned roles.
     */
    public String login() {
        try {
            Class.forName("org.h2.Driver");
            try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {
                String sql = "SELECT role FROM Users WHERE username = ? AND password = ?";
                PreparedStatement ps = conn.prepareStatement(sql);
                ps.setString(1, username);
                ps.setString(2, password);
                ResultSet rs = ps.executeQuery();

                if (rs.next()) {
                    this.role = rs.getString("role");
                    return "admin".equals(this.role) ? "admin_dashboard?faces-redirect=true" : "catalog?faces-redirect=true";
                } else {
                    addMessage(FacesMessage.SEVERITY_ERROR, "שגיאה", "פרטים שגויים.");
                }
            }
        } catch (Exception e) { 
            e.printStackTrace(); 
        }
        return null;
    }

    /**
     * Invalidates the current session and redirects to the login page.
     */
    public String logout() {
        FacesContext.getCurrentInstance().getExternalContext().invalidateSession();
        return "login?faces-redirect=true";
    }

    /**
     * Helper method to add FacesMessages to the current context.
     */
    private void addMessage(FacesMessage.Severity severity, String summary, String detail) {
        FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(severity, summary, detail));
    }
}