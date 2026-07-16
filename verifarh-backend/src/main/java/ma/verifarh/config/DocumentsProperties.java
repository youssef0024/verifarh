package ma.verifarh.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "verifarh.documents")
public record DocumentsProperties(String storagePath) {}
