package com.supporthub;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Entry point for SupportHub, the help-desk application built throughout the book.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class SupportHubApplication {

    public static void main(String[] args) {
        SpringApplication.run(SupportHubApplication.class, args);
    }
}
