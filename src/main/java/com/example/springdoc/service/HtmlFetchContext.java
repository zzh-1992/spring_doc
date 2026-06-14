package com.example.springdoc.service;

import java.util.Optional;

public final class HtmlFetchContext {

    private static final ThreadLocal<HtmlFetchListener> LISTENER = new ThreadLocal<>();

    private HtmlFetchContext() {
    }

    public static void runWith(HtmlFetchListener listener, Runnable action) {
        LISTENER.set(listener);
        try {
            action.run();
        } finally {
            LISTENER.remove();
        }
    }

    static Optional<HtmlFetchListener> listener() {
        return Optional.ofNullable(LISTENER.get());
    }
}
