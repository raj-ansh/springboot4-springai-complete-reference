package com.supporthub.integration;

import org.springframework.integration.annotation.MessagingGateway;

/**
 * Entry point into the email intake flow for plain Java code.
 * Spring Integration generates the implementation; calling {@link #submit}
 * sends a message to the flow's input channel.
 */
@MessagingGateway(defaultRequestChannel = "supportEmailFlow.input")
public interface SupportEmailGateway {

    void submit(InboundEmail email);
}
