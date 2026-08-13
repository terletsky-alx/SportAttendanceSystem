package com.sport.common.protocol;

import java.io.Serial;
import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * Универсальный объект-запрос от клиента к серверу.
 * Передаётся через сериализацию Java через TCP/IP-сокет.
 */
public class Request implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private Command command;
    private Integer userId;           // ID авторизованного пользователя (для проверки прав)
    private Map<String, Object> params = new HashMap<>();

    public Request() {}

    public Request(Command command) {
        this.command = command;
    }

    public Request(Command command, Integer userId) {
        this.command = command;
        this.userId = userId;
    }

    public Command getCommand() { return command; }
    public void setCommand(Command command) { this.command = command; }

    public Integer getUserId() { return userId; }
    public void setUserId(Integer userId) { this.userId = userId; }

    public Map<String, Object> getParams() { return params; }
    public void setParams(Map<String, Object> params) { this.params = params; }

    public Request param(String key, Object value) {
        this.params.put(key, value);
        return this;
    }

    @SuppressWarnings("unchecked")
    public <T> T getParam(String key) {
        return (T) params.get(key);
    }

    public int getIntParam(String key) {
        Object v = params.get(key);
        if (v == null) throw new IllegalArgumentException("Параметр не найден: " + key);
        if (v instanceof Integer i) return i;
        return Integer.parseInt(v.toString());
    }

    public String getStringParam(String key) {
        Object v = params.get(key);
        return v == null ? null : v.toString();
    }
}
