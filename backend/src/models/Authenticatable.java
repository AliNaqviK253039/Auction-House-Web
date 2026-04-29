package models;

/**
 * Interface for entities that can be authenticated.
 * Used by User class for login/authentication support.
 */
public interface Authenticatable {
    /**
     * Validates the provided password against the stored password.
     * @param password The password to validate.
     * @return true if the password matches.
     */
    boolean authenticate(String password);

    /**
     * Gets the username for authentication.
     * @return The username.
     */
    String getUsername();

    /**
     * Gets the role of the authenticated entity.
     * @return The role (e.g., "admin", "bidder", "seller").
     */
    String getRole();
}
