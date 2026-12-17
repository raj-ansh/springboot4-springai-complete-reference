package com.supporthub.ops;

import java.lang.management.ManagementFactory;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import javax.management.MBeanServer;
import javax.management.NotificationListener;
import javax.management.ObjectName;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Operations features that are easy to misconfigure silently: the custom health status
 * order, and what is exported over JMX. A threshold of 1 puts the three demo tickets into a backlog.
 */
@SpringBootTest(properties = {
        "supporthub.backlog-warning-threshold=1",
        "spring.jmx.enabled=true"   // @SpringBootTest turns JMX off by default
})
@AutoConfigureMockMvc
class OperationsTest {

    @Autowired MockMvcTester mvc;
    @Autowired IntakeControl intake;

    @Test
    @WithMockUser(roles = "ADMIN")
    void aBacklogChangesTheOverallStatusButNotReadiness() {
        assertThat(mvc.get().uri("/actuator/health"))
                .hasStatusOk()                       // custom statuses map to 200
                .bodyJson().extractingPath("$.status").isEqualTo("BACKLOG");
        assertThat(mvc.get().uri("/actuator/health/readiness"))
                .hasStatusOk()
                .bodyJson().extractingPath("$.status").isEqualTo("UP");
    }

    @Test
    void operatorsCanUseJmx() throws Exception {
        MBeanServer server = ManagementFactory.getPlatformMBeanServer();
        assertThat(server.isRegistered(
                new ObjectName("org.springframework.boot:type=Endpoint,name=Tickets"))).isTrue();

        ObjectName intakeName = new ObjectName("supporthub:name=IntakeControl");
        List<String> received = new CopyOnWriteArrayList<>();
        NotificationListener listener = (n, handback) -> received.add(n.getMessage());
        server.addNotificationListener(intakeName, listener, null, null);
        try {
            server.invoke(intakeName, "pause", null, null);
            assertThat(server.getAttribute(intakeName, "Paused")).isEqualTo(true);
        }
        finally {
            intake.resume();
            server.removeNotificationListener(intakeName, listener);
        }
        assertThat(received).containsExactly("Email intake paused", "Email intake resumed");
    }
}
