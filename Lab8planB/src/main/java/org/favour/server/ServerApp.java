package org.favour.server;

import org.favour.server.auth.AuthService;
import org.favour.server.collection.CollectionManager;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ServerApp {

    private static final Logger logger = Logger.getLogger(ServerApp.class.getName());
    private static final int PORT = 8080;

    private static AuthService authService;
    private static CollectionManager collectionManager;
    private static ExecutorService clientPool;

    public static void main(String[] args) {
        // Initialize services
        authService = new AuthService(); // AuthService will load users in its constructor
        collectionManager = new CollectionManager(); // CollectionManager will load data in its constructor
        clientPool = Executors.newFixedThreadPool(10);

        // --- ADD SHUTDOWN HOOK ---
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            logger.info("Server is shutting down. Attempting to save data...");
            if (authService != null) {
                authService.saveUsers();
            }
            if (collectionManager != null) {
                collectionManager.saveCollection();
            }
            // Shut down client pool gracefully (already in finally block, but good to have here too for robustness)
            if (clientPool != null && !clientPool.isShutdown()) {
                clientPool.shutdown();
                try {
                    if (!clientPool.awaitTermination(30, TimeUnit.SECONDS)) { // Shorter wait for shutdown hook
                        clientPool.shutdownNow();
                    }
                } catch (InterruptedException e) {
                    clientPool.shutdownNow();
                    Thread.currentThread().interrupt();
                }
            }
            logger.info("Server data saved. Shutdown hook completed.");
        }));
        // --- END SHUTDOWN HOOK ---

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            logger.info("Server started on port " + PORT);
            logger.info("Waiting for client connections...");

            while (!serverSocket.isClosed()) {
                Socket clientSocket = serverSocket.accept();
                logger.info("New client connected: " + clientSocket.getInetAddress().getHostAddress());
                clientPool.execute(new ClientHandler(clientSocket, authService, collectionManager));
            }

        } catch (IOException e) {
            logger.log(Level.SEVERE, "Server error: " + e.getMessage(), e);
        } finally {
            // This finally block handles unexpected exits or exceptions,
            // the shutdown hook handles graceful exits.
            if (clientPool != null && !clientPool.isShutdown()) {
                clientPool.shutdown();
                try {
                    if (!clientPool.awaitTermination(60, TimeUnit.SECONDS)) {
                        clientPool.shutdownNow();
                    }
                } catch (InterruptedException e) {
                    clientPool.shutdownNow();
                    Thread.currentThread().interrupt();
                }
            }
            logger.info("Server main thread finished."); // This will now typically be logged *before* the shutdown hook message
        }
    }
}