package com.sport.client.controller;

import com.sport.client.network.ClientConnection;
import com.sport.client.util.AlertUtil;
import com.sport.client.util.SessionContext;
import com.sport.client.view.Navigator;
import com.sport.common.model.User;
import com.sport.common.protocol.Command;
import com.sport.common.protocol.Request;
import com.sport.common.protocol.Response;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.io.IOException;

public class LoginController {

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;
    @FXML private Button loginButton;

    @FXML
    private void onLogin(ActionEvent event) {
        String username = usernameField.getText() == null ? "" : usernameField.getText().trim();
        String password = passwordField.getText() == null ? "" : passwordField.getText();

        if (username.isEmpty() || password.isEmpty()) {
            showError("Введите логин и пароль");
            return;
        }

        loginButton.setDisable(true);
        try {
            ClientConnection conn = ClientConnection.getInstance();
            Request req = new Request(Command.LOGIN)
                    .param("username", username)
                    .param("password", password);
            Response resp = conn.send(req);
            if (resp.isOk()) {
                User user = resp.getDataAs();
                SessionContext.getInstance().setCurrentUser(user);
                Navigator.showMain(user.getRole());
            } else {
                showError(resp.getMessage());
            }
        } catch (IOException e) {
            AlertUtil.error("Ошибка соединения",
                    "Не удалось подключиться к серверу: " + e.getMessage() +
                            "\n\nПроверьте, что сервер запущен и параметры в config.properties верны.");
        } finally {
            loginButton.setDisable(false);
        }
    }

    @FXML
    private void onShowRegister(ActionEvent event) {
        try {
            Navigator.showRegister();
        } catch (IOException e) {
            AlertUtil.error("Ошибка", "Не удалось открыть окно регистрации: " + e.getMessage());
        }
    }

    private void showError(String msg) {
        errorLabel.setText(msg);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }
}
