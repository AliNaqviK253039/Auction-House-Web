package models;

/**
 * Interface for items that can receive bids in an auction.
 * Demonstrates interface-based polymorphism.
 */
public interface Biddable {
    /**
     * Places a bid on the item.
     * @param bidderId The ID of the bidder.
     * @param amount The bid amount.
     * @return true if the bid was accepted, false otherwise.
     */
    boolean placeBid(String bidderId, double amount);

    /**
     * Gets the current highest bid amount.
     * @return The current highest bid.
     */
    double getCurrentBid();

    /**
     * Gets the ID of the current highest bidder.
     * @return The highest bidder's ID, or null if no bids.
     */
    String getHighestBidderId();

    /**
     * Checks if bidding is currently active.
     * @return true if the item is open for bidding.
     */
    boolean isBiddingActive();
}
