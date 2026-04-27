package com.movies.beans;

/**
 * Represents a Movie entity for database and UI data transfer.
 */
public class Movie {
    private int id;
    private String title;
    private String category;
    private int stock;

    /**
     * Standard constructor for Movie objects.
     */
    public Movie(int id, String title, String category, int stock) {
        this.id = id; 
        this.title = title; 
        this.category = category; 
        this.stock = stock;
    }

    // --- Getters ---
    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getCategory() { return category; }
    public int getStock() { return stock; }

    /**
     * Updates inventory level during rental transactions.
     */
    public void setStock(int newStock) {
    	this.stock = newStock;
    }
}