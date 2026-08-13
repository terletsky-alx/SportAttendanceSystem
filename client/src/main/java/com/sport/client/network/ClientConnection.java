package com.sport.client.network;

import com.sport.client.util.ClientConfig;
import com.sport.common.protocol.Request;
import com.sport.common.protocol.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;

/**
 * Сетевое соединение клиента с сервером по TCP/IP.
 * Реализован как Singleton — одна сессия на одно клиентское приложение.
 */
public final class ClientConnection {

    private static final Logger log = LoggerFactory.getLogger(ClientConnection.class);
    private static volatile ClientConnection instance;

    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private final Object lock = new Object();

    private ClientConnection() {}

    public static ClientConnection getInstance() {
        if (instance == null) {
            synchronized (ClientConnection.class) {
                if (instance == null) instance = new ClientConnection();
            }
        }
        return instance;
    }

    public void connect() throws IOException {
        ClientConfig cfg = ClientConfig.getInstance();
        socket = new Socket();
        socket.connect(new InetSocketAddress(cfg.getHost(), cfg.getPort()), cfg.getConnectTimeout());
        socket.setSoTimeout(cfg.getReadTimeout());
        out = new ObjectOutputStream(socket.getOutputStream());
        out.flush();
        in = new ObjectInputStream(socket.getInputStream());
        log.info("Подключено к {}:{}", cfg.getHost(), cfg.getPort());
    }

    public boolean isConnected() {
        return socket != null && socket.isConnected() && !socket.isClosed();
    }

    public Response send(Request request) throws IOException {
        synchronized (lock) {
            if (!isConnected()) {
                connect();
            }
            try {
                out.writeObject(request);
                out.reset();
                out.flush();
                Object resp = in.readObject();
                if (resp instanceof Response r) return r;
                return Response.error("Сервер вернул некорректный ответ");
            } catch (ClassNotFoundException e) {
                return Response.error("Ошибка десериализации ответа: " + e.getMessage());
            } catch (IOException e) {
                // попытка переподключения один раз
                log.warn("Соединение потеряно, переподключаюсь...", e);
                disconnect();
                connect();
                out.writeObject(request);
                out.reset();
                out.flush();
                try {
                    Object resp = in.readObject();
                    if (resp instanceof Response r) return r;
                    return Response.error("Сервер вернул некорректный ответ");
                } catch (ClassNotFoundException ex) {
                    return Response.error("Ошибка десериализации: " + ex.getMessage());
                }
            }
        }
    }

    public void disconnect() {
        try {
            if (in != null) in.close();
            if (out != null) out.close();
            if (socket != null) socket.close();
        } catch (IOException ignored) {
        } finally {
            in = null; out = null; socket = null;
        }
    }
}
