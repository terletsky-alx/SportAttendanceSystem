package com.sport.client.util;

import com.sport.common.model.User;

/**
 * Хранит данные текущей пользовательской сессии на клиенте.
 */
public final class SessionContext {
    private static volatile SessionContext instance;

    private User currentUser;

    private SessionContext() {}

    public static SessionContext getInstance() {
        if (instance == null) {
            synchronized (SessionContext.class) {
                if (instance == null) instance = new SessionContext();
            }
        }
        return instance;
    }

    public User getCurrentUser() { return currentUser; }
    public void setCurrentUser(User currentUser) { this.currentUser = currentUser; }

    public void clear() { this.currentUser = null; }
}
