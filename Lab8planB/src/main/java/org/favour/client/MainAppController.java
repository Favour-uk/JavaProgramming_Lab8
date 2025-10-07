package org.favour.client;

import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import org.favour.client.components.MusicBandVisualizer;
import org.favour.dto.RequestDTO;
import org.favour.dto.ResponseDTO;
import org.favour.model.MusicBand;
import org.favour.model.MusicGenre;

import java.io.IOException;
import java.text.MessageFormat;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;


public class MainAppController {

    private static final Logger logger = Logger.getLogger(MainAppController.class.getName());

    @FXML private Label currentUserLabel;
    @FXML private TableView<MusicBand> musicBandTable;
    @FXML private TextField filterField;
    @FXML private TextField commandField;
    @FXML private Label commandMessageLabel;
    @FXML private Canvas visualizationCanvas;
    private MusicBandVisualizer visualizerInstance;

    @FXML private Label visualizationInfoLabel;
    @FXML private ContextMenu tableContextMenu;
    @FXML private MenuItem editMenuItem;
    @FXML private MenuItem deleteMenuItem;
    @FXML private ComboBox<String> languageComboBox;
    @FXML private TabPane mainTabPane;
    @FXML private Tab tableTab;
    @FXML private Tab visualizationTab;

    private String currentUsername;
    private String loggedInPassword;
    private ObservableList<MusicBand> musicBandData = FXCollections.observableArrayList();
    private FilteredList<MusicBand> filteredData;
    private ScheduledExecutorService refreshExecutor;
    private Map<String, Color> userColors = new HashMap<>();

    private Map<String, Locale> supportedLocales = new LinkedHashMap<>();
    private MainApplication mainApp;


    public MainAppController() {
        supportedLocales.put("English (US)", new Locale("en", "US"));
        supportedLocales.put("Русский", new Locale("ru"));
        supportedLocales.put("Português", new Locale("pt"));
        supportedLocales.put("Italiano", new Locale("it"));
    }

    public void setMainApp(MainApplication mainApp) {
        this.mainApp = mainApp;
    }

    public void setCurrentUser(String username) {
        this.currentUsername = username;
        currentUserLabel.setText(MessageFormat.format(Resources.getString("main.welcomeMessage"), username));
    }

    public void setLoggedInPassword(String password) {
        this.loggedInPassword = password;
    }

    public String getCurrentUser() {
        return currentUsername;
    }

    public String getLoggedInPassword() {
        return loggedInPassword;
    }

    @FXML
    public void initialize() {
        visualizerInstance = new MusicBandVisualizer(visualizationCanvas);

        visualizerInstance.setOnBandClicked(this::handleVisualizationBandClick);

        visualizerInstance.setOnBandDoubleClicked((band, event) -> {
            if (band != null) {
                if (currentUsername.equals(band.getOwner())) {
                    showMusicBandInputDialog(band);
                } else {
                    Platform.runLater(() -> commandMessageLabel.setText(Resources.getString("main.notOwnerEditError")));
                }
            }
        });

        setupTable();
        setupFilteringAndSorting();
        setupLocaleComboBox();

        refreshExecutor = Executors.newSingleThreadScheduledExecutor();
        refreshExecutor.scheduleAtFixedRate(this::fetchMusicBandData, 5, 5, TimeUnit.SECONDS);

        musicBandTable.setContextMenu(tableContextMenu);
        editMenuItem.disableProperty().bind(Bindings.createBooleanBinding(() -> {
            MusicBand selectedBand = musicBandTable.getSelectionModel().getSelectedItem();
            return selectedBand == null || !currentUsername.equals(selectedBand.getOwner());
        }, musicBandTable.getSelectionModel().selectedItemProperty(), currentUserLabel.textProperty()));

        deleteMenuItem.disableProperty().bind(Bindings.createBooleanBinding(() -> {
            MusicBand selectedBand = musicBandTable.getSelectionModel().getSelectedItem();
            return selectedBand == null || !currentUsername.equals(selectedBand.getOwner());
        }, musicBandTable.getSelectionModel().selectedItemProperty(), currentUserLabel.textProperty()));

        updateLocalizedTexts();
    }

    private void setupLocaleComboBox() {
        languageComboBox.setItems(FXCollections.observableArrayList(supportedLocales.keySet()));
        languageComboBox.getSelectionModel().select(getDisplayNameForLocale(Resources.getCurrentLocale()));

        languageComboBox.setOnAction(event -> {
            String selectedLang = languageComboBox.getSelectionModel().getSelectedItem();
            if (selectedLang != null) {
                Locale newLocale = supportedLocales.get(selectedLang);
                if (!newLocale.equals(Resources.getCurrentLocale())) {
                    Resources.setLocale(newLocale);
                    if (mainApp != null) {
                        try {
                            mainApp.showMainAppView(currentUsername, loggedInPassword);
                        } catch (IOException e) {
                            logger.log(Level.SEVERE, "Error reloading view after locale change: " + e.getMessage(), e);
                            Platform.runLater(() -> commandMessageLabel.setText("Error reloading view after locale change."));
                        }
                    }
                }
            }
        });
    }

    private String getDisplayNameForLocale(Locale locale) {
        for (Map.Entry<String, Locale> entry : supportedLocales.entrySet()) {
            if (entry.getValue().equals(locale)) {
                return entry.getKey();
            }
        }
        return "English (US)";
    }

    private void updateLocalizedTexts() {
        currentUserLabel.setText(MessageFormat.format(Resources.getString("main.welcomeMessage"), currentUsername));
        tableTab.setText(Resources.getString("main.tableTab"));
        visualizationTab.setText(Resources.getString("main.visualizationTab"));
        filterField.setPromptText(Resources.getString("main.filterPrompt"));
        commandField.setPromptText(Resources.getString("main.enterCommandPrompt"));

        musicBandTable.getColumns().clear();
        setupTable();
    }

    private void setupTable() {
        musicBandTable.getColumns().clear();

        TableColumn<MusicBand, Long> idColumn = new TableColumn<>(Resources.getString("table.idColumn"));
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        idColumn.setId("id");

        TableColumn<MusicBand, String> nameColumn = new TableColumn<>(Resources.getString("table.nameColumn"));
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        nameColumn.setId("name");

        TableColumn<MusicBand, String> xCoordColumn = new TableColumn<>(Resources.getString("table.coordinatesXColumn"));
        xCoordColumn.setCellValueFactory(cellData -> new SimpleStringProperty(
                cellData.getValue().getCoordinates() != null ? Resources.getNumberFormat().format(cellData.getValue().getCoordinates().getX()) : "N/A"
        ));
        xCoordColumn.setId("coordinatesX");

        TableColumn<MusicBand, String> yCoordColumn = new TableColumn<>(Resources.getString("table.coordinatesYColumn"));
        yCoordColumn.setCellValueFactory(cellData -> new SimpleStringProperty(
                cellData.getValue().getCoordinates() != null ? Resources.getNumberFormat().format(cellData.getValue().getCoordinates().getY()) : "N/A"
        ));
        yCoordColumn.setId("coordinatesY");

        TableColumn<MusicBand, String> creationDateColumn = new TableColumn<>(Resources.getString("table.creationDateColumn"));
        creationDateColumn.setCellValueFactory(cellData -> new SimpleStringProperty(
                cellData.getValue().getCreationDate() != null ? Resources.getDateTimeFormatter().format(cellData.getValue().getCreationDate()) : "N/A"
        ));
        creationDateColumn.setId("creationDate");

        TableColumn<MusicBand, String> participantsColumn = new TableColumn<>(Resources.getString("table.participantsColumn"));
        participantsColumn.setCellValueFactory(cellData -> new SimpleStringProperty(Resources.getNumberFormat().format(cellData.getValue().getNumberOfParticipants())));
        participantsColumn.setId("participants");

        TableColumn<MusicBand, String> singlesColumn = new TableColumn<>(Resources.getString("table.singlesColumn"));
        singlesColumn.setCellValueFactory(cellData -> new SimpleStringProperty(Resources.getNumberFormat().format(cellData.getValue().getSinglesCount())));
        singlesColumn.setId("singles");

        TableColumn<MusicBand, MusicGenre> genreColumn = new TableColumn<>(Resources.getString("table.genreColumn"));
        genreColumn.setCellValueFactory(new PropertyValueFactory<>("genre"));
        genreColumn.setId("genre");

        TableColumn<MusicBand, String> albumNameColumn = new TableColumn<>(Resources.getString("table.albumNameColumn"));
        albumNameColumn.setCellValueFactory(cellData -> new SimpleStringProperty(
                cellData.getValue().getBestAlbum() != null ? cellData.getValue().getBestAlbum().getName() : "N/A"
        ));
        albumNameColumn.setId("albumName");

        TableColumn<MusicBand, String> albumTracksColumn = new TableColumn<>(Resources.getString("table.albumTracksColumn"));
        albumTracksColumn.setCellValueFactory(cellData -> new SimpleStringProperty(
                cellData.getValue().getBestAlbum() != null ? Resources.getNumberFormat().format(cellData.getValue().getBestAlbum().getTracks()) : "N/A"
        ));
        albumTracksColumn.setId("albumTracks");

        TableColumn<MusicBand, String> albumLengthColumn = new TableColumn<>(Resources.getString("table.albumLengthColumn"));
        albumLengthColumn.setCellValueFactory(cellData -> new SimpleStringProperty(
                cellData.getValue().getBestAlbum() != null && cellData.getValue().getBestAlbum().getLength() != null ? Resources.getNumberFormat().format(cellData.getValue().getBestAlbum().getLength()) : "N/A"
        ));
        albumLengthColumn.setId("albumLength");

        TableColumn<MusicBand, String> ownerColumn = new TableColumn<>(Resources.getString("table.ownerColumn"));
        ownerColumn.setCellValueFactory(new PropertyValueFactory<>("owner"));
        ownerColumn.setId("owner");

        musicBandTable.getColumns().addAll(idColumn, nameColumn, xCoordColumn, yCoordColumn,
                creationDateColumn, participantsColumn, singlesColumn, genreColumn,
                albumNameColumn, albumTracksColumn, albumLengthColumn, ownerColumn);

        musicBandTable.setItems(musicBandData);
        musicBandTable.getSortOrder().add(idColumn);
    }

    private void setupFilteringAndSorting() {
        filteredData = new FilteredList<>(musicBandData, p -> true);

        filterField.textProperty().addListener((observable, oldValue, newValue) -> {
            filteredData.setPredicate(musicBand -> {
                if (newValue == null || newValue.isEmpty()) {
                    return true;
                }

                String lowerCaseFilter = newValue.toLowerCase();

                return String.valueOf(musicBand.getId()).contains(lowerCaseFilter) ||
                        (musicBand.getName() != null && musicBand.getName().toLowerCase().contains(lowerCaseFilter)) ||
                        (musicBand.getCoordinates() != null && String.valueOf(musicBand.getCoordinates().getX()).contains(lowerCaseFilter)) ||
                        (musicBand.getCoordinates() != null && String.valueOf(musicBand.getCoordinates().getY()).contains(lowerCaseFilter)) ||
                        String.valueOf(musicBand.getNumberOfParticipants()).contains(lowerCaseFilter) ||
                        String.valueOf(musicBand.getSinglesCount()).contains(lowerCaseFilter) ||
                        (musicBand.getGenre() != null && musicBand.getGenre().name().toLowerCase().contains(lowerCaseFilter)) ||
                        (musicBand.getBestAlbum() != null && musicBand.getBestAlbum().getName() != null && musicBand.getBestAlbum().getName().toLowerCase().contains(lowerCaseFilter)) ||
                        (musicBand.getOwner() != null && musicBand.getOwner().toLowerCase().contains(lowerCaseFilter));
            });
        });

        SortedList<MusicBand> sortedData = new SortedList<>(filteredData);
        sortedData.comparatorProperty().bind(musicBandTable.comparatorProperty());
        musicBandTable.setItems(sortedData);
    }

    public void initializeData() {
        fetchMusicBandData();
    }

    private void fetchMusicBandData() {
        RequestDTO request = new RequestDTO();
        request.command = "show";
        request.login = currentUsername;
        request.password = loggedInPassword;

        new Thread(() -> {
            try {
                ResponseDTO response = ClientNetworkManager.sendRequest(request);
                if (response.success && response.payload instanceof List) {
                    Platform.runLater(() -> {
                        musicBandData.setAll(FXCollections.observableArrayList((List<MusicBand>) response.payload));
                        assignUserColors(musicBandData);
                        visualizerInstance.drawMusicBands(musicBandData, userColors);
                    });
                } else if (response.payload instanceof String) {
                    Platform.runLater(() -> commandMessageLabel.setText(response.payload.toString()));
                } else {
                    Platform.runLater(() -> commandMessageLabel.setText("Failed to fetch data: " + (response.payload != null ? response.payload.toString() : "null payload")));
                }
            } catch (Exception e) {
                logger.log(Level.SEVERE, "Connection error during data fetch: " + e.getMessage(), e);
                Platform.runLater(() -> commandMessageLabel.setText("Connection error: " + e.getMessage()));
            }
        }).start();
    }

    private void assignUserColors(ObservableList<MusicBand> bands) {
        Color[] colors = {Color.RED, Color.BLUE, Color.GREEN, Color.ORANGE, Color.PURPLE, Color.CYAN, Color.MAGENTA, Color.BROWN, Color.LIGHTCORAL, Color.LIGHTSKYBLUE};
        int colorIndex = 0;
        for (MusicBand band : bands) {
            if (band.getOwner() != null && !userColors.containsKey(band.getOwner())) {
                userColors.put(band.getOwner(), colors[colorIndex % colors.length]);
                colorIndex++;
            }
        }
    }

    @FXML
    private void handleCommandEnter(ActionEvent event) {
        handleExecuteCommand();
    }

    @FXML
    private void handleExecuteCommand() {
        String commandLine = commandField.getText().trim();
        if (commandLine.isEmpty()) {
            Platform.runLater(() -> commandMessageLabel.setText("Command cannot be empty."));
            return;
        }

        String[] parts = commandLine.split("\\s+", 2);
        String command = parts[0];
        String[] args = parts.length > 1 ? parts[1].split("\\s+") : new String[0];

        RequestDTO request = new RequestDTO();
        request.command = command;
        request.args = args;
        request.login = currentUsername;
        request.password = loggedInPassword;

        if ("add".equalsIgnoreCase(command)) {
            showMusicBandInputDialog(null);
            commandField.clear();
            return;
        } else if ("update".equalsIgnoreCase(command)) {
            MusicBand selectedBand = musicBandTable.getSelectionModel().getSelectedItem();
            if (selectedBand == null) {
                Platform.runLater(() -> commandMessageLabel.setText(Resources.getString("error.selectBandToUpdate")));
                return;
            }
            if (!currentUsername.equals(selectedBand.getOwner())) {
                Platform.runLater(() -> commandMessageLabel.setText(Resources.getString("main.notOwnerEditError")));
                return;
            }
            showMusicBandInputDialog(selectedBand);
            commandField.clear();
            return;
        } else if ("remove_by_id".equalsIgnoreCase(command)) {
            if (args.length == 0) {
                Platform.runLater(() -> commandMessageLabel.setText(Resources.getString("error.idMissingForRemove")));
                return;
            }
            try {
                long bandIdToRemove = Long.parseLong(args[0]);
                MusicBand bandToRemove = musicBandData.stream()
                        .filter(b -> b.getId() == bandIdToRemove)
                        .findFirst()
                        .orElse(null);

                if (bandToRemove == null) {
                    Platform.runLater(() -> commandMessageLabel.setText(MessageFormat.format(Resources.getString("error.bandNotFound"), bandIdToRemove)));
                    return;
                }
                if (!currentUsername.equals(bandToRemove.getOwner())) {
                    Platform.runLater(() -> commandMessageLabel.setText(Resources.getString("main.notOwnerDeleteError")));
                    return;
                }

                Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
                alert.setTitle(Resources.getString("main.confirmDeleteTitle"));
                alert.setHeaderText(MessageFormat.format(Resources.getString("main.confirmDeleteHeader"), bandToRemove.getName()));
                alert.setContentText(Resources.getString("main.confirmDeleteContent"));

                alert.showAndWait().ifPresent(response -> {
                    if (response == ButtonType.OK) {
                        request.id = bandIdToRemove;
                        sendClientRequest(request);
                    } else {
                        Platform.runLater(() -> commandMessageLabel.setText("Remove operation cancelled."));
                    }
                });
                commandField.clear();
                return;
            } catch (NumberFormatException e) {
                Platform.runLater(() -> commandMessageLabel.setText(Resources.getString("error.invalidIdFormat")));
                return;
            }
        }

        sendClientRequest(request);
        commandField.clear();
    }

    private void sendClientRequest(RequestDTO request) {
        new Thread(() -> {
            try {
                ResponseDTO response = ClientNetworkManager.sendRequest(request);
                Platform.runLater(() -> {
                    if (response.success) {
                        commandMessageLabel.setText(response.payload.toString());
                        fetchMusicBandData();
                    } else {
                        commandMessageLabel.setText("Error: " + (response.payload != null ? response.payload.toString() : "Unknown error"));
                    }
                });
            } catch (IOException e) {
                logger.log(Level.SEVERE, "Network error during client request: " + e.getMessage(), e);
                Platform.runLater(() -> commandMessageLabel.setText(Resources.getString("error.connection") + ": " + e.getMessage()));
            } catch (ClassNotFoundException e) {
                logger.log(Level.SEVERE, "Class not found error during client request: " + e.getMessage(), e);
                Platform.runLater(() -> commandMessageLabel.setText(Resources.getString("error.dataFormat") + ": " + e.getMessage()));
            } catch (Exception e) {
                logger.log(Level.SEVERE, "General error during client request: " + e.getMessage(), e);
                Platform.runLater(() -> commandMessageLabel.setText(Resources.getString("error.general") + ": " + e.getMessage()));
            }
        }).start();
    }

    @FXML
    private void clearFilter() {
        filterField.clear();
    }

    @FXML
    private void handleLogout() {
        if (refreshExecutor != null && !refreshExecutor.isShutdown()) {
            refreshExecutor.shutdownNow();
            logger.info("Refresh executor shut down.");
        }
        if (mainApp != null) {
            new Thread(() -> {
                try {
                    RequestDTO logoutRequest = new RequestDTO();
                    logoutRequest.command = "logout";
                    logoutRequest.login = currentUsername;
                    logoutRequest.password = loggedInPassword;
                    ResponseDTO response = ClientNetworkManager.sendRequest(logoutRequest);
                    if (!response.success) {
                        logger.log(Level.WARNING, "Server indicated logout failed for user: " + currentUsername + " with message: " + response.payload);
                    }

                    // *** CRITICAL FIX HERE: Wrap the showLoginView() call in its own try-catch ***
                    Platform.runLater(() -> {
                        try {
                            mainApp.showLoginView();
                        } catch (IOException e) {
                            logger.log(Level.SEVERE, "Error showing login view after logout: " + e.getMessage(), e);
                            commandMessageLabel.setText(Resources.getString("error.general") + " during login view display: " + e.getMessage());
                        }
                    });
                } catch (IOException e) {
                    logger.log(Level.SEVERE, "Logout network error: " + e.getMessage(), e);
                    Platform.runLater(() -> commandMessageLabel.setText(Resources.getString("error.logout") + ": " + e.getMessage()));
                } catch (ClassNotFoundException e) {
                    logger.log(Level.SEVERE, "Logout ClassNotFound error: " + e.getMessage(), e);
                    Platform.runLater(() -> commandMessageLabel.setText(Resources.getString("error.dataFormat") + " during logout."));
                } catch (Exception e) {
                    logger.log(Level.SEVERE, "General error during logout: " + e.getMessage(), e);
                    Platform.runLater(() -> commandMessageLabel.setText(Resources.getString("error.general") + " during logout: " + e.getMessage()));
                }
            }).start();
        }
    }

    private void handleVisualizationBandClick(MusicBand band) {
        if (band != null) {
            showBandInfo(band);
        } else {
            visualizationInfoLabel.setText("");
        }
    }

    private void showBandInfo(MusicBand band) {
        String info = String.format(
                "ID: %d\n" +
                        "Name: %s\n" +
                        "Owner: %s\n" +
                        "Coordinates: (%s, %s)\n" +
                        "Creation Date: %s\n" +
                        "Participants: %s\n" +
                        "Singles Count: %s\n" +
                        "Genre: %s\n" +
                        "Album Name: %s\n" +
                        "Album Tracks: %s\n" +
                        "Album Length: %s",
                band.getId(),
                band.getName(),
                band.getOwner(),
                band.getCoordinates() != null ? Resources.getNumberFormat().format(band.getCoordinates().getX()) : "N/A",
                band.getCoordinates() != null ? Resources.getNumberFormat().format(band.getCoordinates().getY()) : "N/A",
                band.getCreationDate() != null ? Resources.getDateTimeFormatter().format(band.getCreationDate()) : "N/A",
                Resources.getNumberFormat().format(band.getNumberOfParticipants()),
                Resources.getNumberFormat().format(band.getSinglesCount()),
                band.getGenre() != null ? band.getGenre().name() : "N/A",
                band.getBestAlbum() != null ? band.getBestAlbum().getName() : "N/A",
                band.getBestAlbum() != null ? Resources.getNumberFormat().format(band.getBestAlbum().getTracks()) : "N/A",
                band.getBestAlbum() != null && band.getBestAlbum().getLength() != null ? Resources.getNumberFormat().format(band.getBestAlbum().getLength()) : "N/A"
        );
        visualizationInfoLabel.setText(info);
    }

    @FXML
    private void handleEditMusicBand() {
        MusicBand selectedBand = musicBandTable.getSelectionModel().getSelectedItem();
        if (selectedBand != null) {
            if (currentUsername.equals(selectedBand.getOwner())) {
                showMusicBandInputDialog(selectedBand);
            } else {
                Platform.runLater(() -> commandMessageLabel.setText(Resources.getString("main.notOwnerEditError")));
            }
        } else {
            Platform.runLater(() -> commandMessageLabel.setText(Resources.getString("error.selectBandToEdit")));
        }
    }

    @FXML
    private void handleDeleteMusicBand() {
        MusicBand selectedBand = musicBandTable.getSelectionModel().getSelectedItem();
        if (selectedBand != null) {
            if (!currentUsername.equals(selectedBand.getOwner())) {
                Platform.runLater(() -> commandMessageLabel.setText(Resources.getString("main.notOwnerDeleteError")));
                return;
            }

            Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
            alert.setTitle(Resources.getString("main.confirmDeleteTitle"));
            alert.setHeaderText(MessageFormat.format(Resources.getString("main.confirmDeleteHeader"), selectedBand.getName()));
            alert.setContentText(Resources.getString("main.confirmDeleteContent"));

            alert.showAndWait().ifPresent(response -> {
                if (response == ButtonType.OK) {
                    RequestDTO request = new RequestDTO();
                    request.command = "remove_by_id";
                    request.id = selectedBand.getId();
                    request.login = currentUsername;
                    request.password = loggedInPassword;
                    sendClientRequest(request);
                }
            });
        } else {
            Platform.runLater(() -> commandMessageLabel.setText(Resources.getString("error.selectBandToDelete")));
        }
    }

    private void showMusicBandInputDialog(MusicBand bandToEdit) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/music_band_input_dialog.fxml"),
                    ResourceBundle.getBundle("locales.messages", Resources.getCurrentLocale()));
            DialogPane dialogPane = loader.load();
            MusicBandInputDialogController controller = loader.getController();

            Dialog<MusicBand> dialog = new Dialog<>();
            dialog.setDialogPane(dialogPane);
            dialog.setTitle(bandToEdit == null ? Resources.getString("bandInput.addTitle") : Resources.getString("bandInput.editTitle"));
            dialog.initModality(Modality.APPLICATION_MODAL);
            if (mainApp != null && mainApp.getPrimaryStage() != null) {
                dialog.initOwner(mainApp.getPrimaryStage());
            }

            controller.setMainAppController(this, dialog);

            if (bandToEdit != null) {
                controller.setMusicBand(bandToEdit);
            }

            dialog.showAndWait();

        } catch (IOException e) {
            logger.log(Level.SEVERE, "Error opening MusicBand input dialog: " + e.getMessage(), e);
            Platform.runLater(() -> commandMessageLabel.setText(Resources.getString("error.openInputDialog")));
        } catch (Exception e) {
            logger.log(Level.SEVERE, "Unexpected error during MusicBand input dialog setup: " + e.getMessage(), e);
            Platform.runLater(() -> commandMessageLabel.setText(Resources.getString("error.general") + ": " + e.getMessage()));
        }
    }

    public void handleMusicBandSubmission(RequestDTO request) {
        request.login = currentUsername;
        request.password = loggedInPassword;
        sendClientRequest(request);
    }

    public void stopRefreshing() {
        if (refreshExecutor != null && !refreshExecutor.isShutdown()) {
            refreshExecutor.shutdownNow();
            logger.info("Refresh executor shut down.");
        }
    }
}