package models;

import java.util.UUID;

/**
 * Represents a single bid placed on an auction item.
 * Implements Identifiable and Serializable interfaces.
 */
public class Bid implements Identifiable, Serializable {
    private String id;
    private String itemId;
    private String bidderId;
    private String bidderName;
    private double amount;
    private long timestamp;

    // Default constructor
    public Bid() {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.timestamp = System.currentTimeMillis();
    }

    // Parameterized constructor
    public Bid(String itemId, String bidderId, String bidderName, double amount) {
        this();
        this.itemId = itemId;
        this.bidderId = bidderId;
        this.bidderName = bidderName;
        this.amount = amount;
    }

    // Full constructor (for loading from file)
    public Bid(String id, String itemId, String bidderId, String bidderName, double amount, long timestamp) {
        this.id = id;
        this.itemId = itemId;
        this.bidderId = bidderId;
        this.bidderName = bidderName;
        this.amount = amount;
        this.timestamp = timestamp;
    }

    // --- Identifiable Interface ---
    @Override
    public String getId() { return id; }

    // --- Serializable Interface ---
    @Override
    public String toFileString() {
        return String.join(getDelimiter(), id, itemId, bidderId, bidderName,
                String.valueOf(amount), String.valueOf(timestamp));
    }

    /**
     * Factory method to create a Bid from a file-stored string.
     */
    public static Bid fromFileString(String line) {
        try {
            String[] parts = line.split("\\|");
            if (parts.length >= 6) {
                return new Bid(parts[0], parts[1], parts[2], parts[3],
                        Double.parseDouble(parts[4]), Long.parseLong(parts[5]));
            }
        } catch (Exception e) {
            System.err.println("Error parsing Bid: " + e.getMessage());
        }
        return null;
    }

    // --- Getters ---
    public String getItemId() { return itemId; }
    public String getBidderId() { return bidderId; }
    public String getBidderName() { return bidderName; }
    public double getAmount() { return amount; }
    public long getTimestamp() { return timestamp; }

    @Override
    public String toString() {
        return "Bid{id='" + id + "', itemId='" + itemId + "', amount=" + amount + "}";
    }
}
