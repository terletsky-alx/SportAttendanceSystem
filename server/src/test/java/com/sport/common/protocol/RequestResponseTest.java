package com.sport.common.protocol;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты протокола обмена сообщениями (Request / Response).
 */
class RequestResponseTest {

    @Test
    void request_shouldStoreCommandAndUserId() {
        Request req = new Request(Command.LOGIN, 42);
        assertEquals(Command.LOGIN, req.getCommand());
        assertEquals(42, req.getUserId());
    }

    @Test
    void request_paramBuilder_shouldChain() {
        Request req = new Request(Command.LOGIN)
                .param("username", "petrova")
                .param("attempts", 3);

        assertEquals("petrova", req.getStringParam("username"));
        assertEquals(3, req.getIntParam("attempts"));
    }

    @Test
    void request_getIntParam_shouldThrowOnMissing() {
        Request req = new Request(Command.LOGIN);
        assertThrows(IllegalArgumentException.class, () -> req.getIntParam("missing"));
    }

    @Test
    void request_getStringParam_shouldReturnNullForMissing() {
        Request req = new Request(Command.LOGIN);
        assertNull(req.getStringParam("missing"));
    }

    @Test
    void response_ok_withData_shouldBeOk() {
        Response resp = Response.ok("payload");
        assertTrue(resp.isOk());
        assertEquals(Response.Status.OK, resp.getStatus());
        assertEquals("payload", resp.getData());
    }

    @Test
    void response_error_shouldNotBeOk() {
        Response resp = Response.error("Ошибка авторизации");
        assertFalse(resp.isOk());
        assertEquals(Response.Status.ERROR, resp.getStatus());
        assertEquals("Ошибка авторизации", resp.getMessage());
    }

    @Test
    void response_okWithMessageAndData_shouldStoreBoth() {
        Response resp = Response.ok("Готово", 100);
        assertTrue(resp.isOk());
        assertEquals("Готово", resp.getMessage());
        assertEquals(100, resp.getData());
    }
}
