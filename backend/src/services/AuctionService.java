package services;

import models.User;
import models.AuctionItem;
import models.Bid;
import java.util.ArrayList;
import java.util.List;

/**
 * Service layer that provides business logic operations for the Auction House.
 * Demonstrates OOP principles: encapsulation, separation of concerns, and composition.
 * Uses FileHandler for persistence (file handling).
 */
public class AuctionService {
    private static final String USERS_FILE = "users.txt";
    private static final String ITEMS_FILE = "items.txt";
    private static final String BIDS_FILE = "bids.txt";

    private final FileHandler fileHandler;

    /**
     * Constructs the AuctionService with a FileHandler for data persistence.
     * @param fileHandler The file handler instance.
     */
    public AuctionService(FileHandler fileHandler) {
        this.fileHandler = fileHandler;
        initializeDefaultData();
    }

    /**
     * Creates default admin user and sample items if data files are empty.
     */
    private void initializeDefaultData() {
        // Create default admin if no users exist
        if (fileHandler.count(USERS_FILE) == 0) {
            User admin = new User("admin", "admin123", "admin@auction.com", "Administrator", "admin");
            admin.setBalance(100000);
            fileHandler.appendLine(USERS_FILE, admin.toFileString());

            // Create sample bidders
            User bidder1 = new User("john_doe", "pass123", "john@mail.com", "John Doe", "bidder");
            bidder1.setBalance(50000);
            fileHandler.appendLine(USERS_FILE, bidder1.toFileString());

            User bidder2 = new User("jane_smith", "pass123", "jane@mail.com", "Jane Smith", "bidder");
            bidder2.setBalance(75000);
            fileHandler.appendLine(USERS_FILE, bidder2.toFileString());

            User seller1 = new User("art_dealer", "pass123", "art@mail.com", "Art Dealer Inc.", "seller");
            seller1.setBalance(25000);
            fileHandler.appendLine(USERS_FILE, seller1.toFileString());

            // Create sample auction items
            long now = System.currentTimeMillis();
            long oneDay = 86400000L;
            long oneWeek = oneDay * 7;

            AuctionItem item1 = new AuctionItem("Vintage Rolex Submariner", 
                "A pristine 1965 Rolex Submariner with original box and papers. Excellent condition.",
                "Watches", "https://images.unsplash.com/photo-1523170335258-f5ed11844a49?w=600",
                seller1.getId(), 15000, now + oneWeek);
            fileHandler.appendLine(ITEMS_FILE, item1.toFileString());

            AuctionItem item2 = new AuctionItem("Renaissance Oil Painting",
                "Original 17th century oil painting attributed to the Dutch Golden Age school.",
                "Art", "https://images.unsplash.com/photo-1578662996442-48f60103fc96?w=600",
                seller1.getId(), 25000, now + oneDay * 5);
            fileHandler.appendLine(ITEMS_FILE, item2.toFileString());

            AuctionItem item3 = new AuctionItem("1967 Shelby GT500",
                "Fully restored classic muscle car. Numbers matching, show-quality restoration.",
                "Automobiles", "https://images.unsplash.com/photo-1544636331-e26879cd4d9b?w=600",
                seller1.getId(), 120000, now + oneDay * 10);
            fileHandler.appendLine(ITEMS_FILE, item3.toFileString());

            AuctionItem item4 = new AuctionItem("Diamond Necklace - 5ct",
                "Stunning 5-carat diamond necklace set in 18K white gold. GIA certified.",
                "Jewelry", "https://images.unsplash.com/photo-1515562141589-67f0d569b6fc?w=600",
                seller1.getId(), 35000, now + oneDay * 3);
            fileHandler.appendLine(ITEMS_FILE, item4.toFileString());

            AuctionItem item5 = new AuctionItem("Antique Persian Rug",
                "Hand-woven silk Persian rug from the 19th century. Museum quality piece.",
                "Antiques", "https://images.unsplash.com/photo-1600166898405-da9535204843?w=600",
                seller1.getId(), 8000, now + oneDay * 6);
            fileHandler.appendLine(ITEMS_FILE, item5.toFileString());

            AuctionItem item6 = new AuctionItem("First Edition - Great Gatsby",
                "F. Scott Fitzgerald's masterpiece, first edition 1925. Dust jacket intact.",
                "Books", "https://images.unsplash.com/photo-1544947950-fa07a98d237f?w=600",
                seller1.getId(), 45000, now + oneDay * 4);
            fileHandler.appendLine(ITEMS_FILE, item6.toFileString());

            System.out.println("Default data initialized successfully.");
        }
    }

    // ==================== USER OPERATIONS ====================

    /**
     * Registers a new user.
     * @return The created User, or null if username already exists.
     */
    public User registerUser(String username, String password, String email, String fullName, String role) {
        // Check if username already exists
        List<String> lines = fileHandler.readAll(USERS_FILE);
        for (String line : lines) {
            User existing = User.fromFileString(line);
            if (existing != null && existing.getUsername().equals(username)) {
                return null; // Username taken
            }
        }
        User user = new User(username, password, email, fullName, role);
        user.setBalance(10000); // Starting balance
        fileHandler.appendLine(USERS_FILE, user.toFileString());
        return user;
    }

    /**
     * Authenticates a user by username and password.
     * @return The authenticated User, or null if credentials are invalid.
     */
    public User loginUser(String username, String password) {
        List<String> lines = fileHandler.readAll(USERS_FILE);
        for (String line : lines) {
            User user = User.fromFileString(line);
            if (user != null && user.getUsername().equals(username) && user.authenticate(password)) {
                return user;
            }
        }
        return null;
    }

    /**
     * Gets a user by ID.
     */
    public User getUserById(String id) {
        String line = fileHandler.findById(USERS_FILE, id);
        return line != null ? User.fromFileString(line) : null;
    }

    /**
     * Gets all users.
     */
    public List<User> getAllUsers() {
        List<User> users = new ArrayList<>();
        for (String line : fileHandler.readAll(USERS_FILE)) {
            User user = User.fromFileString(line);
            if (user != null) users.add(user);
        }
        return users;
    }

    // ==================== AUCTION ITEM OPERATIONS ====================

    /**
     * Creates a new auction item.
     * @return The created AuctionItem.
     */
    public AuctionItem createItem(String title, String description, String category,
                                   String imageUrl, String sellerId, double startingPrice, long durationMs) {
        long endTime = System.currentTimeMillis() + durationMs;
        AuctionItem item = new AuctionItem(title, description, category, imageUrl, sellerId, startingPrice, endTime);
        fileHandler.appendLine(ITEMS_FILE, item.toFileString());
        return item;
    }

    /**
     * Gets all auction items, updating expired statuses.
     */
    public List<AuctionItem> getAllItems() {
        List<AuctionItem> items = new ArrayList<>();
        List<String> lines = fileHandler.readAll(ITEMS_FILE);
        boolean updated = false;
        List<String> updatedLines = new ArrayList<>();

        for (String line : lines) {
            AuctionItem item = AuctionItem.fromFileString(line);
            if (item != null) {
                // Auto-expire items
                if ("active".equals(item.getStatus()) && System.currentTimeMillis() > item.getEndTime()) {
                    if (!item.getHighestBidderId().isEmpty()) {
                        item.setStatus("sold");
                    } else {
                        item.setStatus("ended");
                    }
                    updated = true;
                }
                items.add(item);
                updatedLines.add(item.toFileString());
            }
        }

        if (updated) {
            fileHandler.writeAll(ITEMS_FILE, updatedLines);
        }

        return items;
    }

    /**
     * Gets active auction items only.
     */
    public List<AuctionItem> getActiveItems() {
        List<AuctionItem> active = new ArrayList<>();
        for (AuctionItem item : getAllItems()) {
            if ("active".equals(item.getStatus())) {
                active.add(item);
            }
        }
        return active;
    }

    /**
     * Gets an auction item by ID.
     */
    public AuctionItem getItemById(String id) {
        String line = fileHandler.findById(ITEMS_FILE, id);
        return line != null ? AuctionItem.fromFileString(line) : null;
    }

    /**
     * Gets items by category.
     */
    public List<AuctionItem> getItemsByCategory(String category) {
        List<AuctionItem> items = new ArrayList<>();
        // Category is at index 3
        List<String> lines = fileHandler.findByField(ITEMS_FILE, 3, category);
        for (String line : lines) {
            AuctionItem item = AuctionItem.fromFileString(line);
            if (item != null) items.add(item);
        }
        return items;
    }

    /**
     * Gets items by seller.
     */
    public List<AuctionItem> getItemsBySeller(String sellerId) {
        List<AuctionItem> items = new ArrayList<>();
        List<String> lines = fileHandler.findByField(ITEMS_FILE, 5, sellerId);
        for (String line : lines) {
            AuctionItem item = AuctionItem.fromFileString(line);
            if (item != null) items.add(item);
        }
        return items;
    }

    /**
     * Deletes an auction item by ID.
     */
    public boolean deleteItem(String id) {
        return fileHandler.deleteById(ITEMS_FILE, id);
    }

    // ==================== BID OPERATIONS ====================

    /**
     * Places a bid on an item. Validates the bid using the Biddable interface.
     * @return The created Bid, or null if the bid was rejected.
     */
    public Bid placeBid(String itemId, String bidderId, double amount) {
        AuctionItem item = getItemById(itemId);
        if (item == null) return null;

        User bidder = getUserById(bidderId);
        if (bidder == null) return null;

        // Use the Biddable interface's placeBid method for validation
        if (!item.placeBid(bidderId, amount)) {
            return null;
        }

        // Update item in file
        fileHandler.updateById(ITEMS_FILE, itemId, item.toFileString());

        // Create and save bid record
        Bid bid = new Bid(itemId, bidderId, bidder.getFullName(), amount);
        fileHandler.appendLine(BIDS_FILE, bid.toFileString());

        return bid;
    }

    /**
     * Gets all bids for a specific item.
     */
    public List<Bid> getBidsForItem(String itemId) {
        List<Bid> bids = new ArrayList<>();
        // itemId is at index 1
        List<String> lines = fileHandler.findByField(BIDS_FILE, 1, itemId);
        for (String line : lines) {
            Bid bid = Bid.fromFileString(line);
            if (bid != null) bids.add(bid);
        }
        return bids;
    }

    /**
     * Gets all bids by a specific bidder.
     */
    public List<Bid> getBidsByBidder(String bidderId) {
        List<Bid> bids = new ArrayList<>();
        List<String> lines = fileHandler.findByField(BIDS_FILE, 2, bidderId);
        for (String line : lines) {
            Bid bid = Bid.fromFileString(line);
            if (bid != null) bids.add(bid);
        }
        return bids;
    }

    // ==================== STATISTICS ====================

    /**
     * Gets total number of users.
     */
    public int getTotalUsers() { return fileHandler.count(USERS_FILE); }

    /**
     * Gets total number of items.
     */
    public int getTotalItems() { return fileHandler.count(ITEMS_FILE); }

    /**
     * Gets total number of bids.
     */
    public int getTotalBids() { return fileHandler.count(BIDS_FILE); }

    /**
     * Gets the total value of all active auctions.
     */
    public double getTotalActiveValue() {
        double total = 0;
        for (AuctionItem item : getActiveItems()) {
            total += item.getCurrentBid();
        }
        return total;
    }
}
