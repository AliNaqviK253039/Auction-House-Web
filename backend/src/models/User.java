package models;

import java.util.UUID;

/**
 * Represents a user in the Auction House system.
 * Implements Identifiable, Serializable, and Authenticatable interfaces.
 * Demonstrates OOP encapsulation with private fields and public getters/setters.
 */
public class User implements Identifiable, Serializable, Authenticatable {
    private String id;
    private String username;
    private String password;
    private String email;
    private String fullName;
    private String role; // "admin", "bidder", "seller"
    private double balance;
    private long createdAt;

    // Default constructor
    public User() {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.createdAt = System.currentTimeMillis();
        this.balance = 0.0;
    }

    // Parameterized constructor
    public User(String username, String password, String email, String fullName, String role) {
        this();
        this.username = username;
        this.password = password;
        this.email = email;
        this.fullName = fullName;
        this.role = role;
    }

    // Full constructor (for loading from file)
    public User(String id, String username, String password, String email, String fullName, String role, double balance, long createdAt) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.email = email;
        this.fullName = fullName;
        this.role = role;
        this.balance = balance;
        this.createdAt = createdAt;
    }

    // --- Identifiable Interface ---
    @Override
    public String getId() { return id; }

    // --- Authenticatable Interface ---
    @Override
    public boolean authenticate(String password) {
        return this.password != null && this.password.equals(password);
    }

    @Override
    public String getUsername() { return username; }

    @Override
    public String getRole() { return role; }

    // --- Serializable Interface ---
    @Override
    public String toFileString() {
        return String.join(getDelimiter(), id, username, password, email, fullName, role,
                String.valueOf(balance), String.valueOf(createdAt));
    }

    /**
     * Factory method to create a User from a file-stored string.
     * @param line The pipe-delimited string from file.
     * @return A User object, or null if parsing fails.
     */
    public static User fromFileString(String line) {
        try {
            String[] parts = line.split("\\|");
            if (parts.length >= 8) {
                return new User(parts[0], parts[1], parts[2], parts[3], parts[4],
                        parts[5], Double.parseDouble(parts[6]), Long.parseLong(parts[7]));
            }
        } catch (Exception e) {
            System.err.println("Error parsing User: " + e.getMessage());
        }
        return null;
    }

    // --- Getters & Setters ---
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public void setRole(String role) { this.role = role; }

    public double getBalance() { return balance; }
    public void setBalance(double balance) { this.balance = balance; }

    public long getCreatedAt() { return createdAt; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    @Override
    public String toString() {
        return "User{id='" + id + "', username='" + username + "', role='" + role + "', balance=" + balance + "}";
    }
}
