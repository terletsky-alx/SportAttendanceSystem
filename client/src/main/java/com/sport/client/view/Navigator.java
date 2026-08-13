package com.sport.client.view;

import com.sport.common.model.UserRole;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;

/**
 * Управление переходами между сценами JavaFX.
 */
public final class Navigator {

    private static Stage primaryStage;

    private Navigator() {}

    public static void init(Stage stage) {
        primaryStage = stage;
    }

    public static Stage getPrimaryStage() { return primaryStage; }

    public static void show(String fxml, String title, int width, int height) throws IOException {
        URL url = Navigator.class.getResource(fxml);
        if (url == null) throw new IOException("FXML не найден: " + fxml);
        FXMLLoader loader = new FXMLLoader(url);
        Parent root = loader.load();
        Scene scene = new Scene(root, width, height);
        URL css = Navigator.class.getResource("/css/app.css");
        if (css != null) scene.getStylesheets().add(css.toExternalForm());
        primaryStage.setTitle(title);
        primaryStage.setScene(scene);
        primaryStage.centerOnScreen();
        primaryStage.show();
    }

    public static void showLogin() throws IOException {
        show("/fxml/login.fxml", "Вход в систему", 480, 540);
    }

    public static void showRegister() throws IOException {
        show("/fxml/register.fxml", "Регистрация", 640, 640);
    }

    public static void showMain(UserRole role) throws IOException {
        switch (role) {
            case ADMIN -> show("/fxml/admin_main.fxml", "Панель администратора", 1100, 720);
            case TRAINER -> show("/fxml/trainer_main.fxml", "Панель тренера", 1100, 720);
            case ATHLETE -> show("/fxml/athlete_main.fxml", "Панель спортсмена", 1000, 700);
        }
    }
}
