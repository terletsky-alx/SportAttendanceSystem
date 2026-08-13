package com.sport.client.controller;

import com.sport.client.network.ClientConnection;
import com.sport.client.util.AlertUtil;
import com.sport.client.view.Navigator;
import com.sport.common.model.UserRole;
import com.sport.common.protocol.Command;
import com.sport.common.protocol.Request;
import com.sport.common.protocol.Response;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;

import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.util.ResourceBundle;

public class RegisterController implements Initializable {

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField passwordConfirmField;
    @FXML private TextField fullNameField;
    @FXML private TextField emailField;
    @FXML private TextField phoneField;
    @FXML private DatePicker birthDatePicker;
    @FXML private ComboBox<String> roleCombo;
    @FXML private Label errorLabel;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // спортсмены могут регистрироваться сами; тренер/админ только через админ-панель
        roleCombo.getItems().setAll("athlete");
        roleCombo.getSelectionModel().selectFirst();
    }

    @FXML
    private void onRegister(ActionEvent e) {
        String username = text(usernameField);
        String password = passwordField.getText();
        String passwordConfirm = passwordConfirmField.getText();
        String fullName = text(fullNameField);
        String email = text(emailField);
        String phone = text(phoneField);
        LocalDate birthDate = birthDatePicker.getValue();
        String roleStr = roleCombo.getValue();

        // клиентская валидация
        if (username.isEmpty() || password.isEmpty() || fullName.isEmpty() || email.isEmpty()) {
            showError("Заполните все обязательные поля");
            return;
        }
        if (username.length() < 3) { showError("Логин должен быть не менее 3 символов"); return; }
        if (password.length() < 6) { showError("Пароль должен быть не менее 6 символов"); return; }
        if (!password.equals(passwordConfirm)) { showError("Пароли не совпадают"); return; }
        if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) { showError("Некорректный email"); return; }

        try {
            Request req = new Request(Command.REGISTER)
                    .param("username", username)
                    .param("password", password)
                    .param("fullName", fullName)
                    .param("email", email)
                    .param("phone", phone)
                    .param("birthDate", birthDate)
                    .param("role", UserRole.ATHLETE.name());
            Response resp = ClientConnection.getInstance().send(req);
            if (resp.isOk()) {
                AlertUtil.info("Регистрация", "Аккаунт создан. Войдите в систему.");
                Navigator.showLogin();
            } else {
                showError(resp.getMessage());
            }
        } catch (IOException ex) {
            AlertUtil.error("Ошибка соединения", ex.getMessage());
        }
    }

    @FXML
    private void onShowLogin(ActionEvent e) {
        try { Navigator.showLogin(); }
        catch (IOException ex) { AlertUtil.error("Ошибка", ex.getMessage()); }
    }

    private void showError(String msg) {
        errorLabel.setText(msg);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private String text(TextField f) {
        return f.getText() == null ? "" : f.getText().trim();
    }
}
