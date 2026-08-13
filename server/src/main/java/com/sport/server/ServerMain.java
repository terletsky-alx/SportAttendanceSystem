package com.sport.server;

import com.sport.server.handler.ClientHandler;
import com.sport.server.util.ConfigLoader;
import com.sport.server.util.DBConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.sql.SQLException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Точка входа в серверное приложение.
 * Слушает порт из config.properties, для каждого клиента запускает ClientHandler в пуле потоков.
 */
public class ServerMain {

    private static final Logger log = LoggerFactory.getLogger(ServerMain.class);

    public static void main(String[] args) {
        ConfigLoader cfg = ConfigLoader.getInstance();
        int port = cfg.getInt("server.port", 8080);
        int poolSize = cfg.getInt("server.threadPoolSize", 20);

        // Проверка соединения с БД на старте
        try {
            DBConnection.getInstance().testConnection();
        } catch (SQLException e) {
            log.error("Не удалось подключиться к БД. Проверьте config.properties и доступность PostgreSQL.", e);
            System.exit(1);
        }

        ExecutorService threadPool = Executors.newFixedThreadPool(poolSize);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            log.info("Остановка сервера...");
            threadPool.shutdown();
        }));

        try (ServerSocket serverSocket = new ServerSocket(port)) {
            log.info("=================================================");
            log.info("  Сервер запущен на порту {}", port);
            log.info("  Размер пула потоков: {}", poolSize);
            log.info("  Ожидание клиентов...");
            log.info("=================================================");

            while (!serverSocket.isClosed()) {
                Socket socket = serverSocket.accept();
                threadPool.submit(new ClientHandler(socket));
            }
        } catch (IOException e) {
            log.error("Ошибка сервера", e);
        }
    }
}
