package com.supporthub.container.notify;

import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/** The default Notifier: injected wherever a Notifier is requested without a qualifier. */
@Component
@Primary
class EmailNotifier implements Notifier {

    @Override
    public String send(String recipient, String message) {
        return "email to " + recipient + ": " + message;
    }
}
