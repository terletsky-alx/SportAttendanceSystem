package com.sport.client;

import com.sport.client.network.ClientConnection;
import com.sport.client.view.Navigator;
import javafx.application.Application;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Точка входа клиентского JavaFX-приложения.
 */
public class ClientMain extends Application {

    private static final Logger log = LoggerFactory.getLogger(ClientMain.class);

    @Override
    public void start(Stage stage) throws Exception {
        Navigator.init(stage);
        stage.setOnCloseRequest(e -> {
            ClientConnection.getInstance().disconnect();
            log.info("Клиент закрыт");
        });
        Navigator.showLogin();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
