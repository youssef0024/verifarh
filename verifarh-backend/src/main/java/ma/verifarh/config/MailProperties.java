package ma.verifarh.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Proprietes "verifarh.mail.*" et connexes (voir application.properties). */
@ConfigurationProperties(prefix = "verifarh")
public record MailProperties(
        Mail mail,
        Frontend frontend,
        ResetPassword resetPassword
) {
    public record Mail(String from) {}
    public record Frontend(String baseUrl) {}
    public record ResetPassword(long codeValiditeSecondes) {}
}
