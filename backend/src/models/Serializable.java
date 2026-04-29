package models;

/**
 * Interface for objects that can be serialized to and from a delimited string
 * for file-based persistence. Demonstrates interface usage for file handling.
 */
public interface Serializable {
    /**
     * Converts the object to a pipe-delimited string for file storage.
     * @return A string representation suitable for file storage.
     */
    String toFileString();

    /**
     * Returns the delimiter used for serialization.
     * @return The delimiter character(s).
     */
    default String getDelimiter() {
        return "|";
    }
}
