package com.supporthub.ops;

import org.springframework.jmx.export.annotation.ManagedAttribute;
import org.springframework.jmx.export.annotation.ManagedNotification;
import org.springframework.jmx.export.annotation.ManagedOperation;
import org.springframework.jmx.export.annotation.ManagedResource;
import org.springframework.jmx.export.notification.NotificationPublisher;
import org.springframework.jmx.export.notification.NotificationPublisherAware;
import org.springframework.stereotype.Component;

import javax.management.Notification;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * An operations switch that pauses email intake, for example during a mailbox migration.
 * Exposed as a JMX MBean (Chapter 23) so operators can flip it with JConsole or VisualVM.
 */
@Component
@ManagedResource(objectName = "supporthub:name=IntakeControl",
        description = "Pause or resume email ticket intake")
@ManagedNotification(name = "javax.management.Notification",
        notificationTypes = "supporthub.intake",
        description = "Sent when email intake is paused or resumed")
public class IntakeControl implements NotificationPublisherAware {

    private final AtomicBoolean paused = new AtomicBoolean(false);
    private final AtomicLong sequence = new AtomicLong();
    private NotificationPublisher publisher;

    @ManagedAttribute(description = "True while email intake is paused")
    public boolean isPaused() {
        return paused.get();
    }

    @ManagedOperation(description = "Stop turning emails into tickets")
    public void pause() {
        if (paused.compareAndSet(false, true)) {
            notifyOperators("Email intake paused");
        }
    }

    @ManagedOperation(description = "Resume turning emails into tickets")
    public void resume() {
        if (paused.compareAndSet(true, false)) {
            notifyOperators("Email intake resumed");
        }
    }

    @Override
    public void setNotificationPublisher(NotificationPublisher publisher) {
        this.publisher = publisher;
    }

    private void notifyOperators(String message) {
        if (publisher != null) {
            publisher.sendNotification(new Notification("supporthub.intake", this,
                    sequence.incrementAndGet(), message));
        }
    }
}
