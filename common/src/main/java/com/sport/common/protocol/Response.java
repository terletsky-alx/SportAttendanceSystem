package com.sport.common.protocol;

import java.io.Serial;
import java.io.Serializable;

/**
 * Универсальный объект-ответ от сервера клиенту.
 */
public class Response implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    public enum Status { OK, ERROR }

    private Status status;
    private String message;
    private Object data;

    public Response() {}

    public Response(Status status, String message, Object data) {
        this.status = status;
        this.message = message;
        this.data = data;
    }

    public static Response ok() {
        return new Response(Status.OK, "OK", null);
    }

    public static Response ok(Object data) {
        return new Response(Status.OK, "OK", data);
    }

    public static Response ok(String message, Object data) {
        return new Response(Status.OK, message, data);
    }

    public static Response error(String message) {
        return new Response(Status.ERROR, message, null);
    }

    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public Object getData() { return data; }
    public void setData(Object data) { this.data = data; }

    public boolean isOk() {
        return status == Status.OK;
    }

    @SuppressWarnings("unchecked")
    public <T> T getDataAs() {
        return (T) data;
    }
}
