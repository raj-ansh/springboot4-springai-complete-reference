package com.supporthub.messaging.rabbit;

import com.supporthub.messaging.TicketEvent;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
@Profile("rabbit")
public class RabbitConsumers {

    private final List<TicketEvent> paged = new CopyOnWriteArrayList<>();
    private final List<TicketEvent> billed = new CopyOnWriteArrayList<>();

    @RabbitListener(queues = RabbitConfig.PAGER_QUEUE)
    public void page(TicketEvent event) {
        paged.add(event);
    }

    /**
     * A message that can never succeed (a "poison message") is rejected without requeue,
     * so the broker moves it to the dead-letter queue instead of redelivering it forever.
     */
    @RabbitListener(queues = RabbitConfig.BILLING_QUEUE)
    public void bill(TicketEvent event) {
        if (event.ticketId() <= 0) {
            throw new AmqpRejectAndDontRequeueException(
                    "Invalid ticket id " + event.ticketId());
        }
        billed.add(event);
    }

    public List<TicketEvent> paged() { return List.copyOf(paged); }
    public List<TicketEvent> billed() { return List.copyOf(billed); }
}
