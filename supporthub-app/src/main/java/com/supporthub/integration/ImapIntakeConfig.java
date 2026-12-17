package com.supporthub.integration;

import jakarta.mail.Address;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.internet.InternetAddress;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.integration.dsl.IntegrationFlow;
import org.springframework.integration.dsl.Pollers;
import org.springframework.integration.mail.dsl.Mail;

import java.io.IOException;
import java.time.Duration;

/**
 * Polls a real mailbox over IMAP. Only active with the {@code imap} profile, so
 * development and most tests run without a mail server.
 */
@Configuration
@Profile("imap")
public class ImapIntakeConfig {

    @Bean
    IntegrationFlow imapIntakeFlow(
            @Value("${supporthub.mail.imap-url}") String imapUrl,
            @Value("${supporthub.mail.poll-interval:PT10S}") Duration pollInterval) {
        return IntegrationFlow
                .from(Mail.imapInboundAdapter(imapUrl)
                                .shouldMarkMessagesAsRead(true)
                                .shouldDeleteMessages(false)
                                .simpleContent(true)
                                .autoCloseFolder(false),
                        endpoint -> endpoint.poller(
                                Pollers.fixedDelay(pollInterval).maxMessagesPerPoll(20)))
                .transform(Message.class, ImapIntakeConfig::toInboundEmail)
                .channel("supportEmailFlow.input")
                .get();
    }

    static InboundEmail toInboundEmail(Message message) {
        try {
            Address[] from = message.getFrom();
            boolean hasSender = from != null && from.length > 0;
            String sender = hasSender && from[0] instanceof InternetAddress ia
                    ? ia.getAddress() : "unknown@invalid";
            return new InboundEmail(sender, message.getSubject(), textOf(message));
        } catch (MessagingException | IOException e) {
            throw new IllegalStateException("Could not read email", e);
        } finally {
            closeFolder(message);
        }
    }

    /** Returns the first text/plain part of a (possibly multipart) message. */
    static String textOf(Part part) throws MessagingException, IOException {
        if (part.isMimeType("text/plain")) {
            return part.getContent().toString();
        }
        if (part.getContent() instanceof Multipart multipart) {
            for (int i = 0; i < multipart.getCount(); i++) {
                String text = textOf(multipart.getBodyPart(i));
                if (!text.isEmpty()) {
                    return text;
                }
            }
        }
        return "";
    }

    private static void closeFolder(Message message) {
        try {
            if (message.getFolder() != null && message.getFolder().isOpen()) {
                message.getFolder().close();
            }
        } catch (MessagingException ignored) {
            // The adapter reopens the folder on the next poll.
        }
    }
}
