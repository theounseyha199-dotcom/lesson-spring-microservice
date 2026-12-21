package istad.ha.notificationservice;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import static java.nio.charset.StandardCharsets.UTF_8;

@Component
@ConditionalOnProperty(name = "telegram.enabled", havingValue = "true")
public class TelegramNotificationSender {
    private final HttpClient client = HttpClient.newHttpClient();
    private final URI endpoint;
    private final String chatId;

    @Autowired
    public TelegramNotificationSender(@Value("${TELEGRAM_BOT_TOKEN}") String token,
                                      @Value("${TELEGRAM_CHAT_ID}") String chatId) {
        this(URI.create("https://api.telegram.org/bot" + token + "/sendMessage"), chatId);
    }

    TelegramNotificationSender(URI endpoint, String chatId) {
        this.endpoint = endpoint;
        this.chatId = chatId;
    }

    public void send(String text) {
        String form = "chat_id=" + URLEncoder.encode(chatId, UTF_8)
                + "&text=" + URLEncoder.encode(text, UTF_8);
        var request = HttpRequest.newBuilder(endpoint)
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build();
        try {
            int status = client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
            if (status / 100 != 2) {
                throw new IllegalStateException("Telegram returned HTTP " + status);
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Telegram delivery interrupted", ex);
        } catch (IOException ex) {
            throw new IllegalStateException("Telegram delivery failed", ex);
        }
    }
}
