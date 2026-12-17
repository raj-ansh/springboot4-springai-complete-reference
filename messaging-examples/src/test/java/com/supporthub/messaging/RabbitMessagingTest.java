package com.supporthub.messaging;

import com.supporthub.messaging.rabbit.RabbitConfig;
import com.supporthub.messaging.rabbit.RabbitConsumers;
import com.supporthub.messaging.rabbit.RabbitTicketPublisher;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.rabbitmq.RabbitMQContainer;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@ActiveProfiles("rabbit")
@Testcontainers
class RabbitMessagingTest {

    @Container
    @ServiceConnection
    static RabbitMQContainer rabbitmq = new RabbitMQContainer("rabbitmq:4.1");

    @Autowired RabbitTicketPublisher publisher;
    @Autowired RabbitConsumers consumers;
    @Autowired RabbitTemplate rabbit;

    @Test
    void topicExchangeRoutesByPriorityAndPoisonMessagesAreDeadLettered() {
        TicketEvent urgent = TicketEvent.opened(1, "URGENT");
        TicketEvent low = TicketEvent.opened(2, "LOW");
        TicketEvent poison = TicketEvent.opened(-1, "LOW");

        publisher.publish(urgent);
        publisher.publish(low);
        publisher.publish(poison);

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
            assertThat(consumers.paged()).containsExactly(urgent);
            assertThat(consumers.billed()).containsExactlyInAnyOrder(urgent, low);
        });
        Message dead = rabbit.receive(RabbitConfig.BILLING_DLQ, 5_000);
        assertThat(rabbit.getMessageConverter().fromMessage(dead)).isEqualTo(poison);
        // The broker records where the message died and why.
        var death = dead.getMessageProperties().getXDeathHeader().getFirst();
        assertThat(death.get("reason")).isEqualTo("rejected");
        assertThat(death.get("queue")).isEqualTo(RabbitConfig.BILLING_QUEUE);
    }
}
