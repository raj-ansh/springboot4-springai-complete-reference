package com.supporthub.container;

import com.supporthub.container.autoconfig.TicketNumberFormatter;
import com.supporthub.container.lifecycle.CannedReplyCatalog;
import com.supporthub.container.notify.EscalationAuditLog;
import com.supporthub.container.notify.EscalationService;
import com.supporthub.container.proxy.FlakyDirectory;
import com.supporthub.container.rules.Priority;
import com.supporthub.container.rules.PriorityClassifier;
import com.supporthub.container.scope.ReplyComposer;
import com.supporthub.container.scope.ReplyDraft;
import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

@SpringBootTest
class ContainerBehaviourTest {

    @Autowired ApplicationContext context;
    @Autowired PriorityClassifier classifier;
    @Autowired EscalationService escalations;
    @Autowired EscalationAuditLog auditLog;
    @Autowired ReplyComposer composer;
    @Autowired CannedReplyCatalog catalog;
    @Autowired FlakyDirectory directory;
    @Autowired TicketNumberFormatter ticketNumbers;

    @Test
    void listInjectionHonoursOrder() {
        assertThat(classifier.ruleNames()).containsExactly("OutageRule", "BillingRule");
        assertThat(classifier.classify("Site is down and my invoice is wrong"))
                .isEqualTo(Priority.URGENT);           // OutageRule wins: it is checked first
        assertThat(classifier.classify("Refund for invoice 991")).isEqualTo(Priority.HIGH);
        assertThat(classifier.classify("How do I change my avatar?")).isEqualTo(Priority.MEDIUM);
    }

    @Test
    void primaryAndQualifierChooseBetweenCandidates() {
        assertThat(escalations.escalate(42, "customer waiting 3 days"))
                .containsExactly(
                        "email to team-lead@supporthub.example: Ticket 42: customer waiting 3 days",
                        "sms to +1-555-0100: URGENT ticket 42");
    }

    @Test
    void eventsReachListenersTheirPublisherNeverHeardOf() {
        escalations.escalate(7, "VIP customer");
        assertThat(auditLog.entries()).contains("ticket 7 escalated: VIP customer");
    }

    @Test
    void singletonsAreSharedAndPrototypesAreNot() {
        assertThat(context.getBean(ReplyComposer.class)).isSameAs(composer);
        assertThat(context.getBean(ReplyDraft.class)).isNotSameAs(context.getBean(ReplyDraft.class));

        String first = composer.compose("Carla", "Your refund is on its way.");
        String second = composer.compose("Dana", "SSO is now enabled.");
        assertThat(first).doesNotContain("Dana");     // each call got a fresh draft
        assertThat(second).startsWith("Hello Dana,").doesNotContain("Carla");
    }

    @Test
    void postConstructRanAfterInjection() {
        assertThat(catalog.reply("invoice")).isEqualTo("Invoices are under Billing > Documents.");
        assertThat(catalog.isClosed()).isFalse();
    }

    @Test
    void callsThroughTheProxyAreRetried() {
        directory.reset(2);
        assertThat(AopUtils.isAopProxy(directory)).isTrue();

        assertThat(directory.lookup("carla@customer.example"))
                .isEqualTo("carla@customer.example is a GOLD customer");
        assertThat(directory.attempts()).isEqualTo(3);  // two failures, then success
    }

    @Test
    void selfInvocationBypassesTheProxy() {
        directory.reset(2);

        assertThatIllegalStateException()
                .isThrownBy(() -> directory.lookupForReport("carla@customer.example"))
                .withMessage("directory unavailable");
        assertThat(directory.attempts()).isEqualTo(1);  // no retry at all
    }

    @Test
    void autoConfiguredBeanUsesDefaults() {
        assertThat(ticketNumbers.format(42)).isEqualTo("SH-000042");
    }
}
