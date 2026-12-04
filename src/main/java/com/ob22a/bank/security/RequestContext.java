package com.ob22a.bank.security;

/**
 * Holds the authenticated user id for the current HTTP/gRPC/GraphQL call.
 * Lab auth is intentionally simple: clients send header X-User-Id.
 */
public final class RequestContext {

    private static final ThreadLocal<String> USER_ID = new ThreadLocal<>();
    private static final ThreadLocal<String> REQUEST_ID = new ThreadLocal<>();

    private RequestContext() {
    }

    public static void setUserId(String userId) {
        USER_ID.set(userId);
    }

    public static String requireUserId() {
        String userId = USER_ID.get();
        if (userId == null || userId.isBlank()) {
            throw new IllegalStateException("Authenticated user is missing");
        }
        return userId;
    }

    public static String getUserIdOrNull() {
        return USER_ID.get();
    }

    public static void setRequestId(String requestId) {
        REQUEST_ID.set(requestId);
    }

    public static String getRequestId() {
        return REQUEST_ID.get();
    }

    public static void clear() {
        USER_ID.remove();
        REQUEST_ID.remove();
    }
}
