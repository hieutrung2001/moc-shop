package vn.demo.shop;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import java.util.Map;

@Component
public class OrderEventPublisher {
    public static final String EXCHANGE = "shop.events";
    private final RabbitTemplate rabbit;
    public OrderEventPublisher(RabbitTemplate rabbit) { this.rabbit = rabbit; }
    public void orderCreated(long orderId, String phone, String status) {
        rabbit.convertAndSend(EXCHANGE, "order.created", Map.of(
            "orderId", orderId, "phone", phone, "status", status));
    }
}
