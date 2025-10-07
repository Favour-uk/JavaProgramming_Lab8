package org.favour.server.collection;

import org.favour.dto.ResponseDTO;
import org.favour.model.MusicBand;

import java.io.*; // Import for file operations
import java.time.ZonedDateTime;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Level; // Import for logging levels
import java.util.logging.Logger;

public class CollectionManager {

    private static final Logger logger = Logger.getLogger(CollectionManager.class.getName());
    private Set<MusicBand> musicBands = Collections.synchronizedSet(new LinkedHashSet<>());
    private ZonedDateTime initializationDate;
    private AtomicLong nextId = new AtomicLong(1);

    // Define the file path for collection persistence
    private static final String COLLECTION_FILE = "music_bands.dat"; // Or .json, .xml if using other serialization

    public CollectionManager() {
        this.initializationDate = ZonedDateTime.now();
        logger.info("CollectionManager initialized. Collection type: " + musicBands.getClass().getName());
        loadCollection(); // Attempt to load existing collection on startup
    }

    // --- Persistence Methods ---

    @SuppressWarnings("unchecked") // Suppress warning for unchecked cast
    private void loadCollection() {
        File file = new File(COLLECTION_FILE);
        if (!file.exists()) {
            logger.info("Collection file '" + COLLECTION_FILE + "' not found. Starting with empty collection.");
            return;
        }

        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
            Set<MusicBand> loadedBands = (Set<MusicBand>) ois.readObject();
            musicBands.clear(); // Clear existing (empty) set
            musicBands.addAll(loadedBands);
            logger.info("Collection loaded from '" + COLLECTION_FILE + "'. " + musicBands.size() + " bands loaded.");

            // Recalculate nextId after loading to ensure uniqueness
            if (!musicBands.isEmpty()) {
                long maxId = musicBands.stream()
                        .mapToLong(MusicBand::getId)
                        .max()
                        .orElse(0L);
                nextId.set(maxId + 1);
            } else {
                nextId.set(1);
            }

        } catch (IOException | ClassNotFoundException e) {
            logger.log(Level.SEVERE, "Failed to load collection from '" + COLLECTION_FILE + "': " + e.getMessage(), e);
            // Decide what to do here: start with empty, or throw exception. For now, start with empty.
        }
    }

    public void saveCollection() {
        File file = new File(COLLECTION_FILE);
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(file))) {
            oos.writeObject(new LinkedHashSet<>(musicBands)); // Write a copy
            logger.info("Collection saved to '" + COLLECTION_FILE + "'. " + musicBands.size() + " bands saved.");
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Failed to save collection to '" + COLLECTION_FILE + "': " + e.getMessage(), e);
        }
    }

    // --- Existing Methods (Modified to call saveCollection) ---

    public synchronized Set<MusicBand> getAllMusicBands() {
        return new LinkedHashSet<>(musicBands);
    }

    public ResponseDTO addMusicBand(MusicBand band) {
        if (band == null) {
            return new ResponseDTO(false, "Music band object cannot be null.");
        }
        if (band.getId() == null || band.getId() == 0) {
            band.setId(nextId.getAndIncrement());
        } else {
            if (musicBands.stream().anyMatch(mb -> mb.getId().equals(band.getId()))) {
                return new ResponseDTO(false, "Music band with ID " + band.getId() + " already exists.");
            }
            if (band.getId() >= nextId.get()) {
                nextId.set(band.getId() + 1);
            }
        }
        band.setCreationDate(ZonedDateTime.now());
        if (musicBands.add(band)) {
            logger.info("Added music band: " + band.getName() + " (ID: " + band.getId() + ")");
            saveCollection(); // Save after successful add
            return new ResponseDTO(true, "Music band '" + band.getName() + "' added successfully. ID: " + band.getId());
        }
        return new ResponseDTO(false, "Failed to add music band.");
    }

    public ResponseDTO updateMusicBand(Long id, MusicBand updatedBand, String owner) {
        if (id == null || updatedBand == null) {
            return new ResponseDTO(false, "ID and music band object cannot be null for update.");
        }

        Optional<MusicBand> existingBandOpt = musicBands.stream()
                .filter(mb -> mb.getId().equals(id))
                .findFirst();

        if (existingBandOpt.isEmpty()) {
            return new ResponseDTO(false, "Music band with ID " + id + " not found.");
        }

        MusicBand existingBand = existingBandOpt.get();
        if (!existingBand.getOwner().equals(owner)) {
            return new ResponseDTO(false, "You do not own this music band and cannot update it.");
        }

        // Use a temporary list to avoid issues with modifying set during iteration if needed,
        // but for remove/add, direct manipulation is fine if the set is synchronized
        musicBands.remove(existingBand);
        updatedBand.setId(id);
        updatedBand.setCreationDate(existingBand.getCreationDate());
        updatedBand.setOwner(owner);

        if (musicBands.add(updatedBand)) {
            logger.info("Updated music band: " + updatedBand.getName() + " (ID: " + id + ")");
            saveCollection(); // Save after successful update
            return new ResponseDTO(true, "Music band with ID " + id + " updated successfully.");
        } else {
            logger.warning("Failed to add updated music band after removal for ID: " + id);
            // If add fails, consider re-adding the original band to maintain state
            musicBands.add(existingBand); // Revert if update failed
            return new ResponseDTO(false, "Failed to update music band.");
        }
    }

    public ResponseDTO removeMusicBand(Long id, String owner) {
        if (id == null) {
            return new ResponseDTO(false, "ID cannot be null for removal.");
        }

        Optional<MusicBand> bandToRemoveOpt = musicBands.stream()
                .filter(mb -> mb.getId().equals(id))
                .findFirst();

        if (bandToRemoveOpt.isEmpty()) {
            return new ResponseDTO(false, "Music band with ID " + id + " not found.");
        }

        MusicBand bandToRemove = bandToRemoveOpt.get();
        if (!bandToRemove.getOwner().equals(owner)) {
            return new ResponseDTO(false, "You do not own this music band and cannot remove it.");
        }

        if (musicBands.remove(bandToRemove)) {
            logger.info("Removed music band: " + bandToRemove.getName() + " (ID: " + id + ")");
            saveCollection(); // Save after successful removal
            return new ResponseDTO(true, "Music band with ID " + id + " removed successfully.");
        }
        return new ResponseDTO(false, "Failed to remove music band.");
    }

    public ResponseDTO clearCollection(String owner) {
        int initialSize = musicBands.size();
        musicBands.removeIf(band -> band.getOwner().equals(owner));
        int removedCount = initialSize - musicBands.size();
        if (removedCount > 0) {
            logger.info("Cleared " + removedCount + " music bands for owner: " + owner);
            saveCollection(); // Save after successful clear
            return new ResponseDTO(true, "Cleared " + removedCount + " of your music bands from the collection.");
        } else {
            return new ResponseDTO(true, "No music bands found to clear for your user.");
        }
    }

    public ResponseDTO getCollectionInfo() {
        String info = String.format(
                "Collection Type: %s\n" +
                        "Number of elements: %d\n" +
                        "Initialization Date: %s",
                musicBands.getClass().getName(),
                musicBands.size(),
                initializationDate.format(java.time.format.DateTimeFormatter.ofLocalizedDateTime(java.time.format.FormatStyle.MEDIUM))
        );
        return new ResponseDTO(true, info);
    }
}