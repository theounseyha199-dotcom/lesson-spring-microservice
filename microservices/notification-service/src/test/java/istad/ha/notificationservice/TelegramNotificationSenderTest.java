package istad.ha.notificationservice;

import com.sun.net.httpserver.HttpServer;
import istad.ha.notificationservice.listener.MessageEventListener;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.net.URI;
import java.util.concurrent.atomic.AtomicReference;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;

class TelegramNotificationSenderTest {
    @Test
    void forwardsEncodedTextAndPropagatesDeliveryErrors() throws Exception {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        var body = new AtomicReference<String>();
        server.createContext("/sendMessage", exchange -> {
            String previous = body.getAndSet(new String(exchange.getRequestBody().readAllBytes(), UTF_8));
            exchange.sendResponseHeaders(previous == null ? 200 : 429, -1);
            exchange.close();
        });
        server.start();
        try {
            URI endpoint = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/sendMessage");
            var listener = new MessageEventListener(new TelegramNotificationSender(endpoint, "123"));
            listener.listen("A & B");
            assertEquals("chat_id=123&text=A+%26+B", body.get());
            assertThrows(IllegalStateException.class, () -> listener.listen("second"));
        } finally {
            server.stop(0);
        }
    }
}
