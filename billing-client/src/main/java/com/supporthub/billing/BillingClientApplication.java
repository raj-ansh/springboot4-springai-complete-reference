package com.supporthub.billing;

import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/**
 * A command-line stand-in for the billing system: prints the tickets whose ids are
 * given with --ticket=ID.
 */
@SpringBootApplication
public class BillingClientApplication {

    public static void main(String[] args) {
        SpringApplication.run(BillingClientApplication.class, args);
    }

    @Bean
    ApplicationRunner printTickets(SupportHubTickets tickets) {
        return args -> {
            if (args.containsOption("ticket")) {
                for (String id : args.getOptionValues("ticket")) {
                    System.out.println(tickets.ticket(Long.parseLong(id)));
                }
            }
        };
    }
}
