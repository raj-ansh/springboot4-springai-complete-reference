package com.supporthub.container.notify;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

@Component
@Qualifier("pager")
class SmsNotifier implements Notifier {

    @Override
    public String send(String recipient, String message) {
        return "sms to " + recipient + ": " + message;
    }
}
