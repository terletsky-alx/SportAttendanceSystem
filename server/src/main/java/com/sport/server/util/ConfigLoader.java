package com.sport.server.util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Загрузчик конфигурации из config.properties.
 * Реализован по паттерну Singleton.
 *
 * Файл ищется по очереди в нескольких местах, чтобы запуск работал
 * и из IDE (IntelliJ / VS Code), и из Maven, и из собранного jar:
 *   1) classpath (target/classes/config.properties — кладётся туда Maven при сборке);
 *   2) ./server/src/main/resources/config.properties (запуск из корня проекта);
 *   3) ./src/main/resources/config.properties (запуск из папки server);
 *   4) ./config.properties (рядом с jar/исполняемым каталогом);
 *   5) системное свойство -Dconfig.file=/путь/к/файлу.properties.
 *
 * Если файл не найден ни в одном из мест — используются встроенные значения по умолчанию,
 * чтобы сервер всё равно стартовал. В консоль выводится предупреждение.
 */
public final class ConfigLoader {
    private static final String CONFIG_FILE = "config.properties";
    private static volatile ConfigLoader instance;

    private final Properties properties;
    private String loadedFrom;

    private ConfigLoader() {
        properties = new Properties();
        setDefaults();

        // 1) Явный путь через системное свойство
        String sysPath = System.getProperty("config.file");
        if (sysPath != null && tryLoadFromFile(Paths.get(sysPath))) return;

        // 2) Classpath
        if (tryLoadFromClasspath()) return;

        // 3) Типичные расположения относительно текущего каталога
        Path[] candidates = new Path[]{
                Paths.get("server", "src", "main", "resources", CONFIG_FILE),
                Paths.get("src", "main", "resources", CONFIG_FILE),
                Paths.get("..", "server", "src", "main", "resources", CONFIG_FILE),
                Paths.get(CONFIG_FILE)
        };
        for (Path p : candidates) {
            if (tryLoadFromFile(p)) return;
        }

        // 4) Файл не найден — работаем с дефолтами
        loadedFrom = "встроенные значения по умолчанию";
        System.err.println("[ConfigLoader] ⚠ Файл " + CONFIG_FILE
                + " не найден ни в classpath, ни на диске.");
        System.err.println("[ConfigLoader]   Используются значения по умолчанию: "
                + "db.url=" + properties.getProperty("db.url")
                + ", db.user=" + properties.getProperty("db.user")
                + ", server.port=" + properties.getProperty("server.port"));
        System.err.println("[ConfigLoader]   Чтобы переопределить — создайте файл "
                + "server/src/main/resources/config.properties "
                + "или передайте -Dconfig.file=/путь/к/config.properties");
    }

    private void setDefaults() {
        properties.setProperty("db.url", "jdbc:postgresql://localhost:5432/sport_attendance");
        properties.setProperty("db.user", "postgres");
        properties.setProperty("db.password", "postgres");
        properties.setProperty("server.port", "8080");
        properties.setProperty("server.threads", "20");
    }

    private boolean tryLoadFromClasspath() {
        try (InputStream is = ConfigLoader.class.getClassLoader().getResourceAsStream(CONFIG_FILE)) {
            if (is == null) return false;
            properties.load(is);
            loadedFrom = "classpath: " + CONFIG_FILE;
            System.out.println("[ConfigLoader] Конфигурация загружена из " + loadedFrom);
            return true;
        } catch (IOException e) {
            System.err.println("[ConfigLoader] Не удалось прочитать config из classpath: " + e.getMessage());
            return false;
        }
    }

    private boolean tryLoadFromFile(Path path) {
        try {
            if (!Files.isRegularFile(path)) return false;
            try (InputStream is = Files.newInputStream(path)) {
                properties.load(is);
                loadedFrom = path.toAbsolutePath().toString();
                System.out.println("[ConfigLoader] Конфигурация загружена из " + loadedFrom);
                return true;
            }
        } catch (IOException e) {
            System.err.println("[ConfigLoader] Не удалось прочитать " + path + ": " + e.getMessage());
            return false;
        }
    }

    public static ConfigLoader getInstance() {
        if (instance == null) {
            synchronized (ConfigLoader.class) {
                if (instance == null) {
                    instance = new ConfigLoader();
                }
            }
        }
        return instance;
    }

    public String get(String key) {
        return properties.getProperty(key);
    }

    public String get(String key, String defaultValue) {
        return properties.getProperty(key, defaultValue);
    }

    public int getInt(String key, int defaultValue) {
        String v = properties.getProperty(key);
        if (v == null || v.isBlank()) return defaultValue;
        try {
            return Integer.parseInt(v.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public String getLoadedFrom() {
        return loadedFrom;
    }
}
