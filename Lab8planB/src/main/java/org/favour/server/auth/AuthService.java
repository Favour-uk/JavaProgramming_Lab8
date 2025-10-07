package org.favour.server.auth;

import org.favour.dto.ResponseDTO;
import org.favour.server.util.PasswordHasher;

import java.io.*; // Import for file operations
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level; // Import for logging levels
import java.util.logging.Logger;

public class AuthService {

    private static final Logger logger = Logger.getLogger(AuthService.class.getName());
    private Map<String, String> users = new HashMap<>();

    // Define the file path for user persistence
    private static final String USERS_FILE = "users.dat";

    public AuthService() {
        loadUsers(); // Attempt to load existing users on startup
        // Add some default users for testing ONLY if file is empty or loading failed
        if (users.isEmpty()) {
            users.put("testuser", PasswordHasher.hashPassword("testpass"));
            users.put("admin", PasswordHasher.hashPassword("admin"));
            saveUsers(); // Save default users if they were added
            logger.info("AuthService initialized with default users (new file created).");
        } else {
            logger.info("AuthService initialized with " + users.size() + " users from file.");
        }
    }

    // --- Persistence Methods ---

    @SuppressWarnings("unchecked") // Suppress warning for unchecked cast
    private void loadUsers() {
        File file = new File(USERS_FILE);
        if (!file.exists()) {
            logger.info("Users file '" + USERS_FILE + "' not found. Starting with default users.");
            return;
        }

        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
            users = (Map<String, String>) ois.readObject();
        } catch (IOException | ClassNotFoundException e) {
            logger.log(Level.SEVERE, "Failed to load users from '" + USERS_FILE + "': " + e.getMessage(), e);
            users = new HashMap<>(); // Re-initialize to empty if load fails
        }
    }

    public void saveUsers() {
        File file = new File(USERS_FILE);
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(file))) {
            oos.writeObject(users);
            logger.info("Users saved to '" + USERS_FILE + "'. " + users.size() + " users saved.");
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Failed to save users to '" + USERS_FILE + "': " + e.getMessage(), e);
        }
    }

    // --- Existing Methods (Modified to call saveUsers) ---

    public ResponseDTO register(String username, String password) {
        if (username == null || username.isEmpty() || password == null || password.isEmpty()) {
            return new ResponseDTO(false, "Username and password cannot be empty.");
        }
        if (users.containsKey(username)) {
            return new ResponseDTO(false, "Username '" + username + "' is already taken.");
        }

        String hashedPassword = PasswordHasher.hashPassword(password);
        users.put(username, hashedPassword);
        saveUsers(); // Save after successful registration
        logger.info("User registered: " + username);
        return new ResponseDTO(true, "User '" + username + "' registered successfully.");
    }

    public ResponseDTO login(String username, String password) {
        if (username == null || username.isEmpty() || password == null || password.isEmpty()) {
            return new ResponseDTO(false, "Username and password cannot be empty.");
        }
        String storedHashedPassword = users.get(username);
        if (storedHashedPassword == null) {
            return new ResponseDTO(false, "User '" + username + "' not found.");
        }

        if (PasswordHasher.checkPassword(password, storedHashedPassword)) {
            logger.info("User logged in: " + username);
            // No need to save on login unless you track login times, etc.
            return new ResponseDTO(true, "Login successful for user: " + username);
        } else {
            logger.warning("Failed login attempt for user: " + username);
            return new ResponseDTO(false, "Invalid username or password.");
        }
    }

    public boolean authenticate(String username, String password) {
        String storedHashedPassword = users.get(username);
        return storedHashedPassword != null && PasswordHasher.checkPassword(password, storedHashedPassword);
    }
}