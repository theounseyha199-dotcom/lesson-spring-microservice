package kh.edu.istad.platform.order.domain.message;

public interface MessagePublisher {
    void publish(String message);
}

