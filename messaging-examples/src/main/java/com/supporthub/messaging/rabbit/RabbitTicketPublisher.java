package com.supporthub.messaging.rabbit;

import com.supporthub.messaging.TicketEvent;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
@Profile("rabbit")
public class RabbitTicketPublisher {

    private final RabbitTemplate rabbit;

    public RabbitTicketPublisher(RabbitTemplate rabbit) {
        this.rabbit = rabbit;
    }

    public void publish(TicketEvent event) {
        String routingKey = "ticket." + event.type().toLowerCase(Locale.ROOT)
                + "." + event.priority().toLowerCase(Locale.ROOT);
        rabbit.convertAndSend(RabbitConfig.EXCHANGE, routingKey, event);
    }
}
