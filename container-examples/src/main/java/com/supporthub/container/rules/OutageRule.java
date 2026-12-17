package com.supporthub.container.rules;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@Order(1)   // checked first: an outage outranks everything else
class OutageRule implements PriorityRule {

    @Override
    public Optional<Priority> evaluate(String subject) {
        String s = subject.toLowerCase();
        return s.contains("down") || s.contains("outage") ? Optional.of(Priority.URGENT)
                                                          : Optional.empty();
    }
}
