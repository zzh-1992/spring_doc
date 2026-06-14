package com.example.springdoc.service;

@FunctionalInterface
public interface HtmlFetchListener {

    void onRetry(String url, int retryAttempt, int maxRetries, String error);
}
