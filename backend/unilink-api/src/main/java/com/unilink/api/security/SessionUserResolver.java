package com.unilink.api.security;

import com.unilink.api.exception.custom.UnauthenticatedException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import java.util.UUID;

public final class SessionUserResolver {

    private static final String USER_ID_ATTRIBUTE = "userId";

    private SessionUserResolver() {
    }

    public static UUID requireUserId(HttpServletRequest request) {

        HttpSession session = request.getSession(false);

        if (session == null) {
            throw new UnauthenticatedException(
                    "Usuário não autenticado."
            );
        }

        Object userIdAttribute =
                session.getAttribute(USER_ID_ATTRIBUTE);

        if (!(userIdAttribute instanceof UUID userId)) {
            throw new UnauthenticatedException(
                    "Usuário não autenticado."
            );
        }

        return userId;
    }
}
