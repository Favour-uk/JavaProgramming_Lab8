package org.favour.client;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.Locale;
import java.util.ResourceBundle;

public class MainApplication extends Application {

    private Stage stage; // This is your primary stage
    private String currentUsername; // Keep track of logged-in user
    private String currentLoggedInPassword; // To store the logged-in password

    @Override
    public void start(Stage primaryStage) throws Exception {
        this.stage = primaryStage; // Assign the primaryStage provided by JavaFX to your 'stage' field
        this.stage.setMinHeight(400); // Set minimum height for the stage
        this.stage.setMinWidth(600);  // Set minimum width for the stage

        // Initialize Resources with a default locale (e.g., English US)
        Resources.setLocale(new Locale("en", "US"));

        showLoginView();
    }

    /**
     * Provides access to the primary Stage of the application.
     * This method is added to resolve the 'getPrimaryStage' error in MainAppController
     * by returning the 'stage' field that holds the primary Stage.
     * @return The primary Stage of the application.
     */
    public Stage getPrimaryStage() {
        return this.stage;
    }

    public void showLoginView() throws IOException {
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/fxml/auth_view.fxml"),
                ResourceBundle.getBundle("locales.messages", Resources.getCurrentLocale())
        );
        Scene scene = new Scene(loader.load());
        stage.setScene(scene);
        stage.setTitle(Resources.getString("auth.title"));
        stage.show();

        AuthController controller = loader.getController();
        controller.setMainApp(this);
    }

    public void showMainAppView(String username, String password) throws IOException {
        this.currentUsername = username; // Store the logged-in username
        this.currentLoggedInPassword = password; // Store the logged-in password

        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/fxml/main_app_view.fxml"),
                ResourceBundle.getBundle("locales.messages", Resources.getCurrentLocale())
        );
        Scene scene = new Scene(loader.load());
        stage.setScene(scene);
        stage.setTitle(Resources.getString("main.title"));
        stage.show();

        MainAppController controller = loader.getController();
        controller.setMainApp(this);
        controller.setCurrentUser(username);
        controller.setLoggedInPassword(password);
        controller.initializeData(); // Fetch initial data for the table
    }

    public static void main(String[] args) {
        launch(args);
    }
}