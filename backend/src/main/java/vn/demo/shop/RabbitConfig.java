package vn.demo.shop;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
@Configuration
public class RabbitConfig {
    @Bean
    public TopicExchange shopEventsExchange() { return new TopicExchange("shop.events", true, false); }
}
