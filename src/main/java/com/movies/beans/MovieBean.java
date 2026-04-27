package com.movies.beans;

import java.io.Serializable;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import jakarta.enterprise.context.SessionScoped;
import jakarta.inject.Named;
import jakarta.inject.Inject;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;

/**
 * Controller bean responsible for the movie catalog, rental transactions, 
 * and administrative inventory management.
 * * Features: Inventory caching, SQL transaction management, and real-time stock validation.
 */
@Named("movieBean")
@SessionScoped
public class MovieBean implements Serializable {
    private static final long serialVersionUID = 300L; 

    @Inject
    private loginBean loginBean;

    private List<Movie> cart = new ArrayList<>();
    private String searchQuery = "";
    private String selectedCategory = "All";
    private String newMovieTitle = "";
    private String newMovieCategory = "";
    private int newMovieStock = 0;
    private List<Movie> cachedMovies = null;

    private final String DB_URL = "jdbc:h2:~/moviesrentaldb;AUTO_SERVER=TRUE";
    private final String DB_USER = "sa";
    private final String DB_PASS = "";

    static {
        try { Class.forName("org.h2.Driver"); } catch (Exception e) { e.printStackTrace(); }
    }

    /**
     * Helper method to verify session authentication status.
     */
    public boolean isLoggedIn() {
        return loginBean != null && loginBean.getUsername() != null && !loginBean.getUsername().trim().isEmpty();
    }

    // --- Catalog Management with Caching ---

    /**
     * Retrieves movies from the database based on search query and category filters.
     * Implements basic caching to reduce database load.
     */
    public List<Movie> getMovies() {
        if (cachedMovies != null) return cachedMovies;
        List<Movie> movies = new ArrayList<>();
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {
            StringBuilder sql = new StringBuilder("SELECT * FROM Movies WHERE (LOWER(Title) LIKE ? OR ? = '')");
            if (!"All".equals(selectedCategory)) sql.append(" AND Category = ?");
            try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
                ps.setString(1, "%" + searchQuery.toLowerCase() + "%");
                ps.setString(2, searchQuery);
                if (!"All".equals(selectedCategory)) ps.setString(3, selectedCategory);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        movies.add(new Movie(rs.getInt("ID"), rs.getString("Title"), rs.getString("Category"), rs.getInt("Stock")));
                    }
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
        this.cachedMovies = movies;
        return movies;
    }

    // --- Cart Operations ---

    /**
     * Adds a movie to the user's session cart.
     * Prevents duplicate entries and ensures users cannot rent the same movie twice.
     */
    public void addToCart(Movie m) {
        if (m == null) return;
        for (Movie item : cart) {
            if (item.getId() == m.getId()) {
                addMessage(FacesMessage.SEVERITY_WARN, "אופס!", "הסרט כבר נמצא בעגלה שלך.");
                return;
            }
        }
        if (isAlreadyRented(m.getId())) {
            addMessage(FacesMessage.SEVERITY_ERROR, "שגיאה:", "כבר שאלת את הסרט הזה, אי אפשר לשאול עותק שני.");
            return;
        }
        cart.add(m);
        addMessage(FacesMessage.SEVERITY_INFO, "הצלחה!", "הסרט '" + m.getTitle() + "' נוסף לעגלה.");
    }

    private boolean isAlreadyRented(int movieId) {
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
             PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM Rentals WHERE Username = ? AND MovieID = ? AND isReturned = FALSE")) {
            ps.setString(1, loginBean.getUsername());
            ps.setInt(2, movieId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1) > 0;
            }
        } catch (Exception e) { e.printStackTrace(); }
        return false;
    }

    // --- Rental Transaction (Checkout) ---

    /**
     * Processes the checkout transaction using SQL AutoCommit(false) to ensure atomicity.
     * Validates stock levels in real-time before finalizing the rental record.
     */
    public String checkout() {
        if (cart.isEmpty() || !isLoggedIn()) return null;
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {
            conn.setAutoCommit(false);
            try {
                for (Movie m : new ArrayList<>(cart)) {
                    try (PreparedStatement ps = conn.prepareStatement("UPDATE Movies SET Stock = Stock - 1 WHERE ID = ? AND Stock > 0")) {
                        ps.setInt(1, m.getId());
                        if (ps.executeUpdate() > 0) {
                            try (PreparedStatement psR = conn.prepareStatement("INSERT INTO Rentals (Username, MovieID, RentalDate, isReturned) VALUES (?, ?, CURRENT_TIMESTAMP, FALSE)")) {
                                psR.setString(1, loginBean.getUsername());
                                psR.setInt(2, m.getId());
                                psR.executeUpdate();
                            }
                        } else {
                            conn.rollback();
                            cart.remove(m);
                            this.cachedMovies = null;
                            addMessage(FacesMessage.SEVERITY_ERROR, "אזל המלאי!", "הסרט '" + m.getTitle() + "' נחטף ברגע האחרון והוסר מהעגלה.");
                            return null;
                        }
                    }
                }
                conn.commit();
                cart.clear();
                this.cachedMovies = null;
                FacesContext.getCurrentInstance().getExternalContext().redirect("successRent.xhtml");
            } catch (Exception ex) { conn.rollback(); throw ex; }
        } catch (Exception e) { e.printStackTrace(); }
        return null;
    }

    // --- Admin: Delete Movie with Safety Check ---

    /**
     * Deletes a movie from the catalog only if there are no outstanding active rentals.
     */
    public void deleteMovie(Movie movie) {
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {
            String checkSql = "SELECT COUNT(*) FROM Rentals WHERE MovieID = ? AND isReturned = FALSE";
            try (PreparedStatement psCheck = conn.prepareStatement(checkSql)) {
                psCheck.setInt(1, movie.getId());
                ResultSet rs = psCheck.executeQuery();
                if (rs.next() && rs.getInt(1) > 0) {
                    addMessage(FacesMessage.SEVERITY_ERROR, "חסימת מחיקה:", "לא ניתן למחוק את '" + movie.getTitle() + "' כי הוא מושאל כרגע.");
                    return;
                }
            }
            try (PreparedStatement psDel = conn.prepareStatement("DELETE FROM Movies WHERE ID = ?")) {
                psDel.setInt(1, movie.getId());
                psDel.executeUpdate();
                this.cachedMovies = null;
                addMessage(FacesMessage.SEVERITY_INFO, "מחיקה הצליחה:", "הסרט הוסר מהמערכת.");
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    // --- Admin: Upsert Logic (New Movie or Stock Update) ---

    /**
     * Handles adding new titles or updating stock for existing titles (Upsert pattern).
     */
    public void addNewMovie() {
        boolean hasError = false;
        if (newMovieTitle == null || newMovieTitle.trim().isEmpty()) {
            addMessage(FacesMessage.SEVERITY_ERROR, "שגיאה:", "יש להזין שם סרט.");
            hasError = true;
        }
        if (newMovieCategory == null || newMovieCategory.trim().isEmpty()) {
            addMessage(FacesMessage.SEVERITY_ERROR, "שגיאה:", "יש לבחור קטגוריה.");
            hasError = true;
        }
        if (newMovieStock <= 0) {
            addMessage(FacesMessage.SEVERITY_ERROR, "שגיאה:", "יש להזין כמות מלאי חיובית.");
            hasError = true;
        }
        if (hasError) return;

        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {
            String title = newMovieTitle.trim();
            try (PreparedStatement psCheck = conn.prepareStatement("SELECT ID FROM Movies WHERE LOWER(Title) = LOWER(?)")) {
                psCheck.setString(1, title);
                ResultSet rs = psCheck.executeQuery();
                if (rs.next()) {
                    updateStock(rs.getInt(1), newMovieStock);
                    addMessage(FacesMessage.SEVERITY_INFO, "עדכון:", "הסרט קיים, המלאי עודכן ב-" + newMovieStock + " יחידות.");
                } else {
                    try (PreparedStatement psIn = conn.prepareStatement("INSERT INTO Movies (Title, Category, Stock) VALUES (?, ?, ?)")) {
                        psIn.setString(1, title);
                        psIn.setString(2, newMovieCategory);
                        psIn.setInt(3, newMovieStock);
                        psIn.executeUpdate();
                        addMessage(FacesMessage.SEVERITY_INFO, "חדש!", "הסרט '" + title + "' נוסף בהצלחה.");
                    }
                }
            }
            newMovieTitle = ""; newMovieCategory = ""; newMovieStock = 0; this.cachedMovies = null;
        } catch (Exception e) { e.printStackTrace(); }
    }

    /**
     * Processes returns by marking the rental as returned and incrementing movie stock.
     */
    public void returnMovie(RentalRecord record) {
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps1 = conn.prepareStatement("UPDATE Rentals SET isReturned = TRUE WHERE Username = ? AND MovieID = ? AND isReturned = FALSE");
                 PreparedStatement ps2 = conn.prepareStatement("UPDATE Movies SET Stock = Stock + 1 WHERE ID = ?")) {
                ps1.setString(1, record.getUsername()); ps1.setInt(2, record.getMovieId());
                if (ps1.executeUpdate() > 0) {
                    ps2.setInt(1, record.getMovieId()); ps2.executeUpdate();
                    conn.commit(); this.cachedMovies = null;
                    addMessage(FacesMessage.SEVERITY_INFO, "החזרה:", "הסרט הוחזר למלאי.");
                }
            } catch (Exception e) { conn.rollback(); }
        } catch (Exception e) { e.printStackTrace(); }
    }

    public void incrementStock(Movie m) { updateStock(m.getId(), 1); addMessage(FacesMessage.SEVERITY_INFO, "מלאי:", "התווסף עותק ל-" + m.getTitle()); }
    public void decrementStock(Movie m) { 
        if(m.getStock() > 0) { 
            updateStock(m.getId(), -1); 
            addMessage(FacesMessage.SEVERITY_INFO, "מלאי:", "הוסר עותק מ-" + m.getTitle());
        } 
    }
    
    private void updateStock(int id, int c) {
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
             PreparedStatement ps = conn.prepareStatement("UPDATE Movies SET Stock = Stock + ? WHERE ID = ?")) {
            ps.setInt(1, c); ps.setInt(2, id); ps.executeUpdate(); this.cachedMovies = null;
        } catch (Exception e) { e.printStackTrace(); }
    }

    // --- Data Fetching Methods for Views ---

    public List<RentalRecord> getMyRentals() { return getRentalsForUser(loginBean.getUsername(), false); }
    public List<RentalRecord> getRentalHistory() { return getRentalsForUser(loginBean.getUsername(), false); }
    
    /**
     * Administrative method to fetch all current active rentals in the system.
     */
    public List<RentalRecord> getAllActiveRentals() {
        List<RentalRecord> active = new ArrayList<>();
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
             PreparedStatement ps = conn.prepareStatement(
                 "SELECT r.Username, m.ID, m.Title, r.RentalDate, r.isReturned " +
                 "FROM Rentals r JOIN Movies m ON r.MovieID = m.ID " +
                 "WHERE r.isReturned = FALSE ORDER BY r.RentalDate DESC")) {
            
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                active.add(new RentalRecord(rs.getInt(2), rs.getString(3), rs.getTimestamp(4).toString(), rs.getBoolean(5), rs.getString(1)));
            }
        } catch (Exception e) { e.printStackTrace(); }
        return active;
    }

    private List<RentalRecord> getRentalsForUser(String user, boolean onlyActive) {
        List<RentalRecord> list = new ArrayList<>();
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {
            StringBuilder sql = new StringBuilder("SELECT r.Username, m.ID, m.Title, r.RentalDate, r.isReturned FROM Rentals r JOIN Movies m ON r.MovieID = m.ID");
            if (user != null) sql.append(" WHERE r.Username = ?");
            else if (onlyActive) sql.append(" WHERE r.isReturned = FALSE");
            sql.append(" ORDER BY r.RentalDate DESC");
            try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
                if (user != null) ps.setString(1, user);
                ResultSet rs = ps.executeQuery();
                while (rs.next()) {
                    list.add(new RentalRecord(rs.getInt(2), rs.getString(3), rs.getTimestamp(4).toString(), rs.getBoolean(5), rs.getString(1)));
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
        return list;
    }

    public void removeFromCart(Movie m) { cart.remove(m); }
    public void refreshCatalog() { this.cachedMovies = null; }
    private void addMessage(FacesMessage.Severity s, String sum, String det) { FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(s, sum, det)); }

    // Getters & Setters
    public List<Movie> getCart() { return cart; }
    public int getCartSize() { return cart.size(); }
    public String getSearchQuery() { return searchQuery; }
    public void setSearchQuery(String s) { this.searchQuery = s; this.cachedMovies = null; }
    public String getSelectedCategory() { return selectedCategory; }
    public void setSelectedCategory(String s) { this.selectedCategory = s; this.cachedMovies = null; }
    public String getNewMovieTitle() { return newMovieTitle; }
    public void setNewMovieTitle(String s) { this.newMovieTitle = s; }
    public String getNewMovieCategory() { return newMovieCategory; }
    public void setNewMovieCategory(String s) { this.newMovieCategory = s; }
    public int getNewMovieStock() { return newMovieStock; }
    public void setNewMovieStock(int i) { this.newMovieStock = i; }

    /**
     * DTO (Data Transfer Object) representing a rental transaction record.
     */
    public static class RentalRecord implements Serializable {
        private static final long serialVersionUID = 1L;
        private int movieId; private String movieTitle, rentalDate, username; private boolean returned;
        public RentalRecord(int id, String t, String d, boolean r, String u) { this.movieId = id; this.movieTitle = t; this.rentalDate = d; this.returned = r; this.username = u; }
        public int getMovieId() { return movieId; } public String getMovieTitle() { return movieTitle; } public String getRentalDate() { return rentalDate; } public boolean isReturned() { return returned; } public String getUsername() { return username; }
    }
}