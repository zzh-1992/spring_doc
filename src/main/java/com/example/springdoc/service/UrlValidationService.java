package com.example.springdoc.service;

import com.example.springdoc.config.AppProperties;
import org.springframework.stereotype.Service;

import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.Locale;

@Service
public class UrlValidationService {

    private final AppProperties appProperties;

    public UrlValidationService(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    public URI validateAndNormalize(String rawUrl) {
        URI uri = CrawlUrlUtil.tryParseUri(rawUrl)
                .orElseThrow(() -> new IllegalArgumentException("Invalid URL format"));

        if (uri.getScheme() == null || uri.getHost() == null) {
            throw new IllegalArgumentException("URL must include scheme and host");
        }

        String scheme = uri.getScheme().toLowerCase(Locale.ROOT);
        if (!appProperties.getUrlImport().getAllowedSchemes().contains(scheme)) {
            throw new IllegalArgumentException("URL scheme is not allowed: " + scheme);
        }

        String host = uri.getHost().toLowerCase(Locale.ROOT);
        if (appProperties.getUrlImport().getBlockedHosts().contains(host)) {
            throw new IllegalArgumentException("URL host is blocked: " + host);
        }

        if (isPrivateOrLoopback(host)) {
            throw new IllegalArgumentException("URL host resolves to a private or loopback address");
        }

        return uri;
    }

    private boolean isPrivateOrLoopback(String host) {
        try {
            InetAddress address = InetAddress.getByName(host);
            return address.isAnyLocalAddress()
                    || address.isLoopbackAddress()
                    || address.isLinkLocalAddress()
                    || address.isSiteLocalAddress();
        } catch (UnknownHostException ex) {
            throw new IllegalArgumentException("Unable to resolve URL host: " + host);
        }
    }
}
