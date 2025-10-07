package org.favour.client;

import javafx.collections.FXCollections;
import javafx.event.ActionEvent; // Added for the event filter
import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.favour.dto.RequestDTO;
import org.favour.model.Album;
import org.favour.model.Coordinates;
import org.favour.model.MusicBand;
import org.favour.model.MusicGenre;

public class MusicBandInputDialogController {

    @FXML private TextField nameField;
    @FXML private TextField xCoordField;
    @FXML private TextField yCoordField;
    @FXML private TextField participantsField;
    @FXML private TextField singlesField;
    @FXML private ComboBox<MusicGenre> genreComboBox;
    @FXML private TextField albumNameField;
    @FXML private TextField albumTracksField;
    @FXML private TextField albumLengthField;
    @FXML private ButtonType okButtonType;

    private MusicBand musicBand;
    private MainAppController mainAppController;
    private Dialog<MusicBand> currentDialog; // Store the Dialog instance

    @FXML
    public void initialize() {
        genreComboBox.setItems(FXCollections.observableArrayList(MusicGenre.values()));

        xCoordField.textProperty().addListener((obs, oldVal, newVal) -> validateLong(xCoordField, newVal));
        yCoordField.textProperty().addListener((obs, oldVal, newVal) -> validateLong(yCoordField, newVal));
        participantsField.textProperty().addListener((obs, oldVal, newVal) -> validatePositiveInt(participantsField, newVal));
        singlesField.textProperty().addListener((obs, oldVal, newVal) -> validatePositiveInt(singlesField, newVal));
        albumTracksField.textProperty().addListener((obs, oldVal, newVal) -> validatePositiveInt(albumTracksField, newVal));
        albumLengthField.textProperty().addListener((obs, oldVal, newVal) -> validateOptionalInt(albumLengthField, newVal));
    }

    public void setMusicBand(MusicBand band) {
        this.musicBand = band;
        if (band != null) {
            nameField.setText(band.getName());
            xCoordField.setText(String.valueOf(band.getCoordinates().getX()));
            yCoordField.setText(String.valueOf(band.getCoordinates().getY()));
            participantsField.setText(String.valueOf(band.getNumberOfParticipants()));
            singlesField.setText(String.valueOf(band.getSinglesCount()));
            genreComboBox.setValue(band.getGenre());
            if (band.getBestAlbum() != null) {
                albumNameField.setText(band.getBestAlbum().getName());
                albumTracksField.setText(String.valueOf(band.getBestAlbum().getTracks()));
                albumLengthField.setText(band.getBestAlbum().getLength() != null ? String.valueOf(band.getBestAlbum().getLength()) : "");
            } else {
                albumNameField.clear();
                albumTracksField.clear();
                albumLengthField.clear();
            }
        } else {
            nameField.clear();
            xCoordField.clear();
            yCoordField.clear();
            participantsField.clear();
            singlesField.clear();
            genreComboBox.setValue(null);
            albumNameField.clear();
            albumTracksField.clear();
            albumLengthField.clear();
        }
    }

    public void setMainAppController(MainAppController controller, Dialog<MusicBand> dialog) {
        this.mainAppController = controller;
        this.currentDialog = dialog;

        if (this.currentDialog != null) {
            // OPTIONAL IMPROVEMENT: Add an event filter to prevent dialog close on validation failure
            this.currentDialog.getDialogPane().lookupButton(okButtonType).addEventFilter(ActionEvent.ACTION, event -> {
                // Try to process the result first. If it returns null, it means validation failed.
                if (processResultForValidationOnly() == null) {
                    event.consume(); // Consume the event to prevent the dialog from closing
                }
            });

            this.currentDialog.setResultConverter(dialogButton -> {
                if (dialogButton == okButtonType) {
                    // This will only be called if the event filter didn't consume the event
                    // due to validation, or if it's the final call after successful validation.
                    return processResult(); // This will perform the actual data processing and submission
                }
                return null;
            });
        }
    }

    // Helper method to run validation without submitting to MainAppController immediately
    private MusicBand processResultForValidationOnly() {
        try {
            if (nameField.getText().isEmpty() || xCoordField.getText().isEmpty() ||
                    yCoordField.getText().isEmpty() || participantsField.getText().isEmpty() ||
                    singlesField.getText().isEmpty() || genreComboBox.getValue() == null) {
                showAlert("Validation Error", "Please fill in all required fields.");
                return null;
            }

            // Parse numeric fields to ensure they are valid without full object creation
            Long.parseLong(xCoordField.getText());
            Long.parseLong(yCoordField.getText());
            Integer.parseInt(participantsField.getText());
            Integer.parseInt(singlesField.getText());

            if (!albumNameField.getText().isEmpty()) {
                if (albumTracksField.getText().isEmpty()) {
                    showAlert("Validation Error", "Album name provided, but Album Tracks is empty.");
                    return null;
                }
                Integer.parseInt(albumTracksField.getText()); // Validate album tracks
                if (!albumLengthField.getText().isEmpty()) {
                    Integer.parseInt(albumLengthField.getText()); // Validate album length if provided
                }
            }
            return new MusicBand(); // Return a dummy object if validation passes
        } catch (NumberFormatException e) {
            showAlert("Invalid Input", "Please enter valid numbers for numeric fields: " + e.getMessage());
            return null;
        } catch (IllegalArgumentException e) {
            showAlert("Invalid Input", e.getMessage());
            return null;
        }
    }


    private MusicBand processResult() {
        // Validation is now primarily handled by processResultForValidationOnly and the event filter.
        // This method focuses on creating the objects and sending the request.
        try {
            String name = nameField.getText();
            long x = Long.parseLong(xCoordField.getText());
            long y = Long.parseLong(yCoordField.getText());
            Coordinates coords = new Coordinates(x, y);

            int participants = Integer.parseInt(participantsField.getText());
            int singles = Integer.parseInt(singlesField.getText());
            MusicGenre genre = genreComboBox.getValue();

            Album album = null;
            if (!albumNameField.getText().isEmpty()) {
                String albumName = albumNameField.getText();
                int albumTracks = Integer.parseInt(albumTracksField.getText());
                Integer albumLength = albumLengthField.getText().isEmpty() ? null : Integer.parseInt(albumLengthField.getText());
                album = new Album(albumName, albumTracks, albumLength);
            }

            MusicBand newBand = new MusicBand(name, coords, participants, singles, genre, album, mainAppController.getCurrentUser());
            if (musicBand != null) {
                newBand.setId(musicBand.getId());
                newBand.setCreationDate(musicBand.getCreationDate());
            }

            RequestDTO request = new RequestDTO();
            request.login = mainAppController.getCurrentUser();
            request.password = mainAppController.getLoggedInPassword(); // FIXED: Use actual password
            request.musicBand = newBand;

            if (musicBand == null) {
                request.command = "add";
            } else {
                request.command = "update";
                request.id = musicBand.getId();
            }
            mainAppController.handleMusicBandSubmission(request);
            return newBand;
        } catch (NumberFormatException e) {
            showAlert("Invalid Input", "Please enter valid numbers for numeric fields: " + e.getMessage());
            return null;
        } catch (IllegalArgumentException e) {
            showAlert("Invalid Input", e.getMessage());
            return null;
        }
    }

    private void validateLong(TextField field, String text) {
        if (!text.isEmpty()) {
            try {
                Long.parseLong(text);
                field.setStyle(null);
            } catch (NumberFormatException e) {
                field.setStyle("-fx-border-color: red;");
            }
        } else {
            field.setStyle("-fx-border-color: red;");
        }
    }

    private void validatePositiveInt(TextField field, String text) {
        if (!text.isEmpty()) {
            try {
                int value = Integer.parseInt(text);
                if (value <= 0) {
                    field.setStyle("-fx-border-color: red;");
                } else {
                    field.setStyle(null);
                }
            } catch (NumberFormatException e) {
                field.setStyle("-fx-border-color: red;");
            }
        } else {
            field.setStyle("-fx-border-color: red;");
        }
    }

    private void validateOptionalInt(TextField field, String text) {
        if (!text.isEmpty()) {
            try {
                Integer.parseInt(text);
                field.setStyle(null);
            } catch (NumberFormatException e) {
                field.setStyle("-fx-border-color: red;");
            }
        } else {
            field.setStyle(null);
        }
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}