package services;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Generic file handler that provides CRUD operations for file-based persistence.
 * Demonstrates file handling, generics concept through method design, and OOP abstraction.
 * 
 * Each entity type is stored in its own text file with pipe-delimited records.
 */
public class FileHandler {
    private final String dataDir;

    /**
     * Constructs a FileHandler that stores data in the specified directory.
     * Creates the directory if it doesn't exist.
     * @param dataDir The directory path for data files.
     */
    public FileHandler(String dataDir) {
        this.dataDir = dataDir;
        File dir = new File(dataDir);
        if (!dir.exists()) {
            dir.mkdirs();
        }
    }

    /**
     * Reads all lines from a data file.
     * @param fileName The name of the file to read.
     * @return A list of strings, one per line.
     */
    public List<String> readAll(String fileName) {
        List<String> lines = new ArrayList<>();
        File file = new File(dataDir, fileName);
        if (!file.exists()) return lines;

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.trim().isEmpty()) {
                    lines.add(line);
                }
            }
        } catch (IOException e) {
            System.err.println("Error reading file " + fileName + ": " + e.getMessage());
        }
        return lines;
    }

    /**
     * Appends a single line to a data file.
     * @param fileName The name of the file.
     * @param data The line to append.
     */
    public synchronized void appendLine(String fileName, String data) {
        File file = new File(dataDir, fileName);
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file, true))) {
            writer.write(data);
            writer.newLine();
        } catch (IOException e) {
            System.err.println("Error writing to file " + fileName + ": " + e.getMessage());
        }
    }

    /**
     * Writes all lines to a data file, replacing existing content.
     * @param fileName The name of the file.
     * @param lines The lines to write.
     */
    public synchronized void writeAll(String fileName, List<String> lines) {
        File file = new File(dataDir, fileName);
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file, false))) {
            for (String line : lines) {
                writer.write(line);
                writer.newLine();
            }
        } catch (IOException e) {
            System.err.println("Error writing to file " + fileName + ": " + e.getMessage());
        }
    }

    /**
     * Updates a specific record in a file by matching the record ID (first field).
     * @param fileName The name of the file.
     * @param id The ID to match (first pipe-delimited field).
     * @param newData The new data to replace the matched line.
     * @return true if the record was found and updated.
     */
    public synchronized boolean updateById(String fileName, String id, String newData) {
        List<String> lines = readAll(fileName);
        boolean found = false;
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            String lineId = line.split("\\|")[0];
            if (lineId.equals(id)) {
                lines.set(i, newData);
                found = true;
                break;
            }
        }
        if (found) {
            writeAll(fileName, lines);
        }
        return found;
    }

    /**
     * Deletes a record from a file by matching the record ID.
     * @param fileName The name of the file.
     * @param id The ID to match.
     * @return true if the record was found and deleted.
     */
    public synchronized boolean deleteById(String fileName, String id) {
        List<String> lines = readAll(fileName);
        boolean removed = lines.removeIf(line -> line.split("\\|")[0].equals(id));
        if (removed) {
            writeAll(fileName, lines);
        }
        return removed;
    }

    /**
     * Finds a single record by ID.
     * @param fileName The name of the file.
     * @param id The ID to search for.
     * @return The matching line, or null if not found.
     */
    public String findById(String fileName, String id) {
        List<String> lines = readAll(fileName);
        for (String line : lines) {
            String lineId = line.split("\\|")[0];
            if (lineId.equals(id)) {
                return line;
            }
        }
        return null;
    }

    /**
     * Finds records matching a value in a specific field position.
     * @param fileName The name of the file.
     * @param fieldIndex The 0-based index of the field to search.
     * @param value The value to match.
     * @return A list of matching lines.
     */
    public List<String> findByField(String fileName, int fieldIndex, String value) {
        List<String> results = new ArrayList<>();
        List<String> lines = readAll(fileName);
        for (String line : lines) {
            String[] parts = line.split("\\|");
            if (parts.length > fieldIndex && parts[fieldIndex].equals(value)) {
                results.add(line);
            }
        }
        return results;
    }

    /**
     * Checks if the data directory and file exist.
     * @param fileName The file to check.
     * @return true if the file exists.
     */
    public boolean fileExists(String fileName) {
        return new File(dataDir, fileName).exists();
    }

    /**
     * Gets the total number of records in a file.
     * @param fileName The file to count records in.
     * @return The number of non-empty lines.
     */
    public int count(String fileName) {
        return readAll(fileName).size();
    }
}
