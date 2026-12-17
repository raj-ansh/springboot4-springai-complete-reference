package com.supporthub.container.rules;

import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Receives every PriorityRule bean, in @Order order. Adding a rule means adding a
 * class; this service never changes (the open/closed principle, enforced by the container).
 */
@Service
public class PriorityClassifier {

    private final List<PriorityRule> rules;

    public PriorityClassifier(List<PriorityRule> rules) {
        this.rules = List.copyOf(rules);
    }

    public Priority classify(String subject) {
        return rules.stream()
                .flatMap(rule -> rule.evaluate(subject).stream())
                .findFirst()
                .orElse(Priority.MEDIUM);
    }

    public List<String> ruleNames() {
        return rules.stream().map(rule -> rule.getClass().getSimpleName()).toList();
    }
}
