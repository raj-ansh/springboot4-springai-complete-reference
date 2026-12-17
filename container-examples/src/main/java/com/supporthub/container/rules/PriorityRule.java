package com.supporthub.container.rules;

import java.util.Optional;

/** One way of deciding a ticket's priority from its subject. Several rules can exist. */
public interface PriorityRule {

    Optional<Priority> evaluate(String subject);
}
