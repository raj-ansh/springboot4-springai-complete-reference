package com.supporthub.container;

import com.supporthub.container.autoconfig.TicketNumberAutoConfiguration;
import com.supporthub.container.autoconfig.TicketNumberFormatter;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * ApplicationContextRunner starts tiny contexts in milliseconds, which makes it the
 * standard way to test every branch of an auto-configuration's conditions.
 */
class TicketNumberAutoConfigurationTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(TicketNumberAutoConfiguration.class));

    @Test
    void createsAFormatterWithDefaults() {
        runner.run(context -> {
            assertThat(context).hasSingleBean(TicketNumberFormatter.class);
            var formatter = context.getBean(TicketNumberFormatter.class);
            assertThat(formatter.format(7)).isEqualTo("SH-000007");
        });
    }

    @Test
    void propertiesCustomiseTheFormatter() {
        runner.withPropertyValues("supporthub.ticket-number.prefix=HELP",
                                  "supporthub.ticket-number.digits=3")
              .run(context -> {
                  var formatter = context.getBean(TicketNumberFormatter.class);
                  assertThat(formatter.format(7)).isEqualTo("HELP-007");
              });
    }

    @Test
    void backsOffWhenTheApplicationDefinesItsOwnBean() {
        runner.withBean(TicketNumberFormatter.class, () -> id -> "#" + id)
              .run(context -> {
                  assertThat(context).hasSingleBean(TicketNumberFormatter.class);
                  var formatter = context.getBean(TicketNumberFormatter.class);
                  assertThat(formatter.format(7)).isEqualTo("#7");
              });
    }

    @Test
    void canBeSwitchedOff() {
        runner.withPropertyValues("supporthub.ticket-number.enabled=false")
              .run(context ->
                      assertThat(context).doesNotHaveBean(TicketNumberFormatter.class));
    }
}
