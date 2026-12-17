package com.supporthub.messaging;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Run with --spring.profiles.active=rabbit or --spring.profiles.active=kafka. */
@SpringBootApplication
public class MessagingExamplesApplication {

    public static void main(String[] args) {
        SpringApplication.run(MessagingExamplesApplication.class, args);
    }
}
