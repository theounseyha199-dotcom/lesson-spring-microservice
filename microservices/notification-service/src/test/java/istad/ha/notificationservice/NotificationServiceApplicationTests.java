package istad.ha.notificationservice;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {"TELEGRAM_BOT_TOKEN=test", "TELEGRAM_CHAT_ID=123", "spring.kafka.listener.auto-startup=false"})
class NotificationServiceApplicationTests {

    @Test
    void contextLoads() {
    }

}
