package org.favour.client;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.favour.dto.RequestDTO;
import org.favour.dto.ResponseDTO;
import org.favour.model.MusicBand;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.net.Socket;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.util.List;
import java.util.Map; // Import Map to correctly check type of payload elements

public class ClientNetworkManager {
    private static final Logger logger = LoggerFactory.getLogger(ClientNetworkManager.class);
    private static final String SERVER_ADDRESS = "localhost";
    private static final int SERVER_PORT = 8080;
    private static final int TIMEOUT_MILLIS = 5000;

    private static ObjectMapper objectMapper = new ObjectMapper();

    static {
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);
    }

    public static ResponseDTO sendRequest(RequestDTO request) throws IOException, ClassNotFoundException {
        try (Socket socket = new Socket(SERVER_ADDRESS, SERVER_PORT)) {
            socket.setSoTimeout(TIMEOUT_MILLIS);

            OutputStream os = socket.getOutputStream();
            InputStream is = socket.getInputStream();

            String requestJson = objectMapper.writeValueAsString(request);
            logger.info("Sending request: {}", requestJson);
            DataOutputStream dos = new DataOutputStream(os);
            dos.writeUTF(requestJson);
            dos.flush();

            DataInputStream dis = new DataInputStream(is);
            String responseJson = dis.readUTF();
            logger.info("Received response: {}", responseJson);

            // Deserialize the outer ResponseDTO first.
            // At this point, if payload is a list of MusicBand, it will be deserialized as List<LinkedHashMap>
            ResponseDTO response = objectMapper.readValue(responseJson, ResponseDTO.class);

            // Check if the response is successful AND the payload is a list that needs re-typing
            // Check for Map elements to confirm they are indeed generic JSON objects from initial deserialization
            if (response.success && response.payload instanceof List &&
                    !((List<?>) response.payload).isEmpty() &&
                    ((List<?>) response.payload).get(0) instanceof Map) { // Using Map as the type for internal check
                try {
                    // Convert the payload (List<LinkedHashMap>) back to a JSON string
                    // Then deserialize that JSON string explicitly into a List<MusicBand>
                    String payloadAsJson = objectMapper.writeValueAsString(response.payload);
                    List<MusicBand> musicBands = objectMapper.readValue(payloadAsJson, new TypeReference<List<MusicBand>>() {});
                    // Create a new ResponseDTO with the correctly typed payload
                    response = new ResponseDTO(response.success, musicBands);
                } catch (Exception e) {
                    logger.error("Failed to re-deserialize payload to List<MusicBand>: {}", e.getMessage());
                    // If re-deserialization fails, create an error response
                    response = new ResponseDTO(false, "Failed to parse music band data due to internal error.");
                }
            }
            return response;

        } catch (SocketTimeoutException e) {
            logger.error("Server communication timed out: {}", e.getMessage());
            return new ResponseDTO(false, "Server did not respond in time.");
        } catch (SocketException e) {
            logger.error("Socket error during communication: {}", e.getMessage());
            return new ResponseDTO(false, "Network error: " + e.getMessage());
        } catch (IOException e) {
            logger.error("I/O error during communication: {}", e.getMessage());
            return new ResponseDTO(false, "Communication error: " + e.getMessage());
        }
    }
}