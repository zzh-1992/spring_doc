package com.example.springdoc.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@Getter
@Setter
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private Document document = new Document();
    private Rag rag = new Rag();
    private UrlImport urlImport = new UrlImport();
    private Crawl crawl = new Crawl();
    private Mcp mcp = new Mcp();

    @Getter
    @Setter
    public static class Document {
        private String uploadDir = "./uploads";
        private int chunkSize = 800;
        private int chunkOverlap = 100;
    }

    @Getter
    @Setter
    public static class Rag {
        private int topK = 5;
    }

    @Getter
    @Setter
    public static class UrlImport {
        private List<String> allowedSchemes = List.of("http", "https");
        private List<String> blockedHosts = List.of("localhost", "127.0.0.1", "0.0.0.0");
    }

    @Getter
    @Setter
    public static class Crawl {
        private int maxPages = 200;
        private int delayMs = 300;
        private int parallelism = 4;
    }

    @Getter
    @Setter
    public static class Mcp {
        private boolean enabled = true;
        private String rbacTopicName = "RBAC";
        private int maxToolCalls = 3;
    }
}
