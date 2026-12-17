package com.supporthub.ai.reply;

import java.util.List;

/** A draft reply for an agent to review, plus the knowledge-base sources it used. */
public record ReplySuggestion(String draft, List<String> sources) {
}
