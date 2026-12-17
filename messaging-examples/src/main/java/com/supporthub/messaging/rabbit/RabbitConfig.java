package com.supporthub.messaging.rabbit;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Topology: producers publish to one topic exchange; each consumer owns a queue and
 * decides which routing keys it wants. Routing keys look like "ticket.opened.urgent".
 *
 * <pre>
 *  supporthub.tickets (topic exchange)
 *    --ticket.opened.*------> billing.ticket-events --(rejected)--> billing.ticket-events.dlq
 *    --ticket.opened.urgent--> pager.urgent
 * </pre>
 */
@Configuration
@Profile("rabbit")
public class RabbitConfig {

    public static final String EXCHANGE = "supporthub.tickets";
    public static final String BILLING_QUEUE = "billing.ticket-events";
    public static final String BILLING_DLQ = "billing.ticket-events.dlq";
    public static final String PAGER_QUEUE = "pager.urgent";

    @Bean
    TopicExchange ticketsExchange() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    Queue billingQueue() {
        return QueueBuilder.durable(BILLING_QUEUE)
                .deadLetterExchange("")               // default exchange...
                .deadLetterRoutingKey(BILLING_DLQ)     // ...routes rejected messages to the DLQ
                .build();
    }

    @Bean
    Queue billingDeadLetterQueue() {
        return QueueBuilder.durable(BILLING_DLQ).build();
    }

    @Bean
    Queue pagerQueue() {
        return QueueBuilder.durable(PAGER_QUEUE).build();
    }

    @Bean
    Binding billingBinding() {
        return BindingBuilder.bind(billingQueue()).to(ticketsExchange())
                .with("ticket.opened.*");
    }

    @Bean
    Binding pagerBinding() {
        return BindingBuilder.bind(pagerQueue()).to(ticketsExchange())
                .with("ticket.opened.urgent");
    }

    /**
     * JSON on the wire; Spring Boot applies this converter to RabbitTemplate and listeners.
     * Only classes from trusted packages may be created from the message's type header:
     * deserializing arbitrary classes named by a message is a classic security hole.
     */
    @Bean
    MessageConverter rabbitMessageConverter() {
        return new JacksonJsonMessageConverter("com.supporthub.messaging");
    }
}
