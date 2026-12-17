package com.supporthub.container.scope;

import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/** Mutable, per-use state: a prototype bean, so every request for it creates a new instance. */
@Component
@Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
public class ReplyDraft {

    private final List<String> paragraphs = new ArrayList<>();

    public ReplyDraft add(String paragraph) {
        paragraphs.add(paragraph);
        return this;
    }

    public String text() {
        return String.join("\n\n", paragraphs);
    }
}
