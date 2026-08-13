package com.sport.server.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Менеджер подключений к PostgreSQL.
 * Реализован по паттерну Singleton (double-checked locking).
 * Создаёт новое соединение для каждого запроса (короткоживущие соединения
 * с try-with-resources в DAO).
 */
public final class DBConnection {

    private static final Logger log = LoggerFactory.getLogger(DBConnection.class);
    private static volatile DBConnection instance;

    private final String url;
    private final String user;
    private final String password;

    private DBConnection() {
        ConfigLoader cfg = ConfigLoader.getInstance();
        this.url = cfg.get("db.url");
        this.user = cfg.get("db.user");
        this.password = cfg.get("db.password");
        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("Драйвер PostgreSQL не найден в classpath", e);
        }
        log.info("DBConnection инициализирован. URL: {}", url);
    }

    public static DBConnection getInstance() {
        if (instance == null) {
            synchronized (DBConnection.class) {
                if (instance == null) {
                    instance = new DBConnection();
                }
            }
        }
        return instance;
    }

    /**
     * Возвращает новое JDBC-соединение. Должно использоваться внутри try-with-resources.
     */
    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    /**
     * Проверяет доступность БД на старте сервера.
     */
    public void testConnection() throws SQLException {
        try (Connection c = getConnection()) {
            if (c == null || c.isClosed()) {
                throw new SQLException("Соединение не установлено");
            }
            log.info("Проверка соединения с БД: OK");
        }
    }
}
