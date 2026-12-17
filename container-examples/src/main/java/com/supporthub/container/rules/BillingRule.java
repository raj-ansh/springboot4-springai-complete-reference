package com.supporthub.container.rules;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@Order(2)
class BillingRule implements PriorityRule {

    @Override
    public Optional<Priority> evaluate(String subject) {
        String s = subject.toLowerCase();
        return s.contains("invoice") || s.contains("refund") ? Optional.of(Priority.HIGH)
                                                             : Optional.empty();
    }
}
