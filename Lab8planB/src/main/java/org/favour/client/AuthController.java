package org.favour.client;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ComboBox;
import javafx.collections.FXCollections;
import org.favour.dto.RequestDTO;
import org.favour.dto.ResponseDTO;

import java.io.IOException;
import java.util.Locale;
import java.util.Map;

public class AuthController {

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label messageLabel;
    @FXML private ComboBox<String> languageComboBox;

    private MainApplication mainApp;

    private Map<String, Locale> supportedLocales;

    @FXML
    public void initialize() {
        supportedLocales = Resources.getSupportedLocales();

        languageComboBox.setItems(FXCollections.observableArrayList(supportedLocales.keySet()));
        languageComboBox.getSelectionModel().select(Resources.getDisplayNameForLocale(Resources.getCurrentLocale()));

        languageComboBox.setOnAction(event -> {
            String selectedLang = languageComboBox.getSelectionModel().getSelectedItem();
            if (selectedLang != null) {
                Locale newLocale = supportedLocales.get(selectedLang);
                if (!newLocale.equals(Resources.getCurrentLocale())) {
                    Resources.setLocale(newLocale);
                    if (mainApp != null) {
                        try {
                            mainApp.showLoginView();
                        } catch (IOException e) {
                            e.printStackTrace();
                            messageLabel.setText("Error reloading view after locale change.");
                        }
                    }
                }
            }
        });
    }

    public void setMainApp(MainApplication mainApp) {
        this.mainApp = mainApp;
    }

    @FXML
    private void handleLogin(ActionEvent event) {
        String username = usernameField.getText();
        String password = passwordField.getText();

        if (username.isEmpty() || password.isEmpty()) {
            messageLabel.setText(Resources.getString("auth.enterLoginPrompt"));
            return;
        }

        RequestDTO request = new RequestDTO();
        request.command = "login";
        request.login = username;
        request.password = password;

        try {
            ResponseDTO response = ClientNetworkManager.sendRequest(request);
            if (response.success) {
                messageLabel.setText(Resources.getString("auth.loginSuccess"));
                if (mainApp != null) {
                    // MODIFIED: Pass both username and password to MainApplication
                    mainApp.showMainAppView(username, password);
                }
            } else {
                messageLabel.setText(Resources.getString("auth.loginFailed"));
            }
        } catch (IOException | ClassNotFoundException e) {
            messageLabel.setText(Resources.getString("error.connection") + ": " + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void handleRegister(ActionEvent event) {
        String username = usernameField.getText();
        String password = passwordField.getText();

        if (username.isEmpty() || password.isEmpty()) {
            messageLabel.setText(Resources.getString("auth.enterLoginPrompt"));
            return;
        }

        RequestDTO request = new RequestDTO();
        request.command = "register";
        request.login = username;
        request.password = password;

        try {
            ResponseDTO response = ClientNetworkManager.sendRequest(request);
            if (response.success) {
                messageLabel.setText(Resources.getString("auth.registerSuccess"));
                usernameField.clear();
                passwordField.clear();
            } else {
                messageLabel.setText(Resources.getString("auth.registerFailed"));
            }
        } catch (IOException | ClassNotFoundException e) {
            messageLabel.setText(Resources.getString("error.connection") + ": " + e.getMessage());
            e.printStackTrace();
        }
    }
}