package ma.verifarh.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "verifarh.fastapi")
public record FastApiProperties(String baseUrl, long timeoutSeconds) {}
