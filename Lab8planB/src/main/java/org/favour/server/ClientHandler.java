package org.favour.server;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.favour.dto.RequestDTO;
import org.favour.dto.ResponseDTO;
import org.favour.server.auth.AuthService;
import org.favour.server.collection.CollectionManager;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.util.ArrayList;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ClientHandler implements Runnable {

    private static final Logger logger = Logger.getLogger(ClientHandler.class.getName());
    private final Socket clientSocket;
    private final AuthService authService;
    private final CollectionManager collectionManager;
    private String authenticatedUser = null; // Store authenticated username for current session

    private static final ObjectMapper objectMapper = new ObjectMapper();

    static {
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);
    }

    public ClientHandler(Socket clientSocket, AuthService authService, CollectionManager collectionManager) {
        this.clientSocket = clientSocket;
        this.authService = authService;
        this.collectionManager = collectionManager;
    }

    @Override
    public void run() {
        String clientAddress = clientSocket.getInetAddress().getHostAddress();
        try (
                DataOutputStream dos = new DataOutputStream(clientSocket.getOutputStream());
                DataInputStream dis = new DataInputStream(clientSocket.getInputStream())
        ) {
            logger.info("Handling client connection from: " + clientAddress);

            String requestJson = dis.readUTF(); // Read ONE JSON string

            // Check if the read string is empty (though readUTF usually throws EOF if no data)
            if (requestJson == null || requestJson.isEmpty()) {
                logger.info("Received empty or null request from " + clientAddress + ". Terminating handler.");
                return; // Exit if no valid request is received
            }

            RequestDTO request = objectMapper.readValue(requestJson, RequestDTO.class);

            logger.info("Received request: " + request.command + " from " + clientAddress);
            ResponseDTO response = processRequest(request);

            String responseJson = objectMapper.writeValueAsString(response);
            dos.writeUTF(responseJson);
            dos.flush();
            logger.info("Sent response for command: " + request.command + " to " + clientAddress);

            // If a logout command was processed, clear authentication (though connection is closing anyway)
            if ("logout".equalsIgnoreCase(request.command)) {
                authenticatedUser = null;
                logger.info("Client " + clientAddress + " explicitly logged out.");
            }
            // After processing one request, the handler will naturally exit the try block
            // and close the socket in the finally block, which is the expected behavior.

        } catch (IOException e) {
            // EOFException is now more likely to mean the client disconnected before sending a full request,
            // or the client closed the connection immediately after writing its request.
            // "Connection reset" is a common indication of client closing the socket abruptly.
            if (e instanceof java.io.EOFException) {
                logger.info("Client " + clientAddress + " disconnected after sending request or did not send full request. (EOFException)");
            } else if (e.getMessage() != null && e.getMessage().contains("Connection reset")) {
                logger.info("Client " + clientAddress + " disconnected abruptly (Connection reset by peer).");
            } else {
                logger.log(Level.WARNING, "I/O Error handling client " + clientAddress + ": " + e.getMessage(), e);
            }
        } catch (Exception e) {
            logger.log(Level.SEVERE, "Unexpected error processing client " + clientAddress + ": " + e.getMessage(), e);
        } finally {
            try {
                if (!clientSocket.isClosed()) {
                    clientSocket.close();
                }
                logger.info("Client handler for " + clientAddress + " terminated.");
            } catch (IOException e) {
                logger.log(Level.SEVERE, "Error closing client socket for " + clientAddress + ": " + e.getMessage(), e);
            }
        }
    }

    private ResponseDTO processRequest(RequestDTO request) {
        // Authenticate user for commands other than login/register
        if (!"login".equalsIgnoreCase(request.command) && !"register".equalsIgnoreCase(request.command)) {
            if (request.login == null || request.password == null || !authService.authenticate(request.login, request.password)) {
                return new ResponseDTO(false, "Authentication required or failed for command: " + request.command);
            }
            authenticatedUser = request.login; // Set authenticated user for this handler
        }

        switch (request.command.toLowerCase()) {
            case "login":
                return authService.login(request.login, request.password);
            case "register":
                return authService.register(request.login, request.password);
            case "show":
                // Authentication check already done above, but can add specific check if needed
                return new ResponseDTO(true, new ArrayList<>(collectionManager.getAllMusicBands()));
            case "add":
                if (request.musicBand == null) return new ResponseDTO(false, "MusicBand object is missing for 'add' command.");
                request.musicBand.setOwner(authenticatedUser); // Set owner from authenticated user
                return collectionManager.addMusicBand(request.musicBand);
            case "update":
                if (request.id == null || request.musicBand == null) return new ResponseDTO(false, "ID or MusicBand object missing for 'update' command.");
                request.musicBand.setOwner(authenticatedUser); // Ensure owner is current user
                return collectionManager.updateMusicBand(request.id, request.musicBand, authenticatedUser);
            case "remove_by_id":
                if (request.id == null) return new ResponseDTO(false, "ID missing for 'remove_by_id' command.");
                return collectionManager.removeMusicBand(request.id, authenticatedUser);
            case "clear":
                return collectionManager.clearCollection(authenticatedUser);
            case "info":
                return collectionManager.getCollectionInfo();
            case "help":
                return new ResponseDTO(true, "Supported commands: login, register, show, add, update {id}, remove_by_id {id}, clear, info, help, logout.");
            case "exit": // Client exit command
                authenticatedUser = null; // Clear session
                return new ResponseDTO(true, "Exiting session.");
            case "logout": // Client logout command
                authenticatedUser = null; // Clear session
                return new ResponseDTO(true, "Logged out successfully.");
            default:
                return new ResponseDTO(false, "Unknown command: " + request.command);
        }
    }
}