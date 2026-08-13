package com.sport.client.util;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class ClientConfig {
    private static final String FILE = "config.properties";
    private static volatile ClientConfig instance;

    private final Properties props = new Properties();

    private ClientConfig() {
        try (InputStream is = ClientConfig.class.getClassLoader().getResourceAsStream(FILE)) {
            if (is != null) props.load(is);
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось прочитать конфигурацию клиента", e);
        }
    }

    public static ClientConfig getInstance() {
        if (instance == null) {
            synchronized (ClientConfig.class) {
                if (instance == null) instance = new ClientConfig();
            }
        }
        return instance;
    }

    public String getHost() { return props.getProperty("server.host", "localhost"); }
    public int getPort() { return Integer.parseInt(props.getProperty("server.port", "8080")); }
    public int getConnectTimeout() { return Integer.parseInt(props.getProperty("connect.timeout.ms", "5000")); }
    public int getReadTimeout() { return Integer.parseInt(props.getProperty("read.timeout.ms", "15000")); }
}
