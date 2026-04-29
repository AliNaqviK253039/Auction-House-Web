package models;

import java.util.UUID;

/**
 * Represents an item listed for auction.
 * Implements Identifiable, Serializable, and Biddable interfaces.
 * Demonstrates OOP: encapsulation, interface implementation, and business logic.
 */
public class AuctionItem implements Identifiable, Serializable, Biddable {
    private String id;
    private String title;
    private String description;
    private String category;
    private String imageUrl;
    private String sellerId;
    private double startingPrice;
    private double currentBid;
    private String highestBidderId;
    private String status; // "active", "ended", "sold", "cancelled"
    private long startTime;
    private long endTime;
    private int totalBids;

    // Default constructor
    public AuctionItem() {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.status = "active";
        this.currentBid = 0.0;
        this.highestBidderId = "";
        this.totalBids = 0;
        this.startTime = System.currentTimeMillis();
    }

    // Parameterized constructor
    public AuctionItem(String title, String description, String category, String imageUrl,
                       String sellerId, double startingPrice, long endTime) {
        this();
        this.title = title;
        this.description = description;
        this.category = category;
        this.imageUrl = imageUrl;
        this.sellerId = sellerId;
        this.startingPrice = startingPrice;
        this.currentBid = startingPrice;
        this.endTime = endTime;
    }

    // Full constructor (for loading from file)
    public AuctionItem(String id, String title, String description, String category, String imageUrl,
                       String sellerId, double startingPrice, double currentBid, String highestBidderId,
                       String status, long startTime, long endTime, int totalBids) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.category = category;
        this.imageUrl = imageUrl;
        this.sellerId = sellerId;
        this.startingPrice = startingPrice;
        this.currentBid = currentBid;
        this.highestBidderId = highestBidderId;
        this.status = status;
        this.startTime = startTime;
        this.endTime = endTime;
        this.totalBids = totalBids;
    }

    // --- Identifiable Interface ---
    @Override
    public String getId() { return id; }

    // --- Biddable Interface ---
    @Override
    public boolean placeBid(String bidderId, double amount) {
        if (!isBiddingActive()) return false;
        if (amount <= currentBid) return false;
        if (bidderId.equals(sellerId)) return false; // Seller cannot bid on own item

        this.currentBid = amount;
        this.highestBidderId = bidderId;
        this.totalBids++;
        return true;
    }

    @Override
    public double getCurrentBid() { return currentBid; }

    @Override
    public String getHighestBidderId() { return highestBidderId; }

    @Override
    public boolean isBiddingActive() {
        if (!"active".equals(status)) return false;
        if (System.currentTimeMillis() > endTime) {
            this.status = "ended";
            return false;
        }
        return true;
    }

    // --- Serializable Interface ---
    @Override
    public String toFileString() {
        return String.join(getDelimiter(), id, title, description, category, imageUrl, sellerId,
                String.valueOf(startingPrice), String.valueOf(currentBid), highestBidderId,
                status, String.valueOf(startTime), String.valueOf(endTime), String.valueOf(totalBids));
    }

    /**
     * Factory method to create an AuctionItem from a file-stored string.
     */
    public static AuctionItem fromFileString(String line) {
        try {
            String[] parts = line.split("\\|");
            if (parts.length >= 13) {
                return new AuctionItem(parts[0], parts[1], parts[2], parts[3], parts[4], parts[5],
                        Double.parseDouble(parts[6]), Double.parseDouble(parts[7]), parts[8],
                        parts[9], Long.parseLong(parts[10]), Long.parseLong(parts[11]),
                        Integer.parseInt(parts[12]));
            }
        } catch (Exception e) {
            System.err.println("Error parsing AuctionItem: " + e.getMessage());
        }
        return null;
    }

    // --- Getters & Setters ---
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getSellerId() { return sellerId; }

    public double getStartingPrice() { return startingPrice; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public long getStartTime() { return startTime; }
    public long getEndTime() { return endTime; }
    public void setEndTime(long endTime) { this.endTime = endTime; }

    public int getTotalBids() { return totalBids; }

    @Override
    public String toString() {
        return "AuctionItem{id='" + id + "', title='" + title + "', currentBid=" + currentBid +
                ", status='" + status + "', bids=" + totalBids + "}";
    }
}
