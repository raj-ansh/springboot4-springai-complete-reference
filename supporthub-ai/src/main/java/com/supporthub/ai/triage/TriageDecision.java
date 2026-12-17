package com.supporthub.ai.triage;

/**
 * The structured result the model must return. Spring AI derives a JSON schema from
 * this record, adds it to the prompt, and converts the model's JSON back into it.
 */
public record TriageDecision(Category category, Priority priority, String summary,
                             double confidence, boolean needsHuman) {

    public enum Category { ACCOUNT, BILLING, TECHNICAL, FEATURE_REQUEST, OTHER }

    public enum Priority { LOW, MEDIUM, HIGH, URGENT }

    /** The safe default when the model's answer cannot be used. */
    public static TriageDecision forHumanReview() {
        return new TriageDecision(Category.OTHER, Priority.MEDIUM,
                "Automatic triage was not possible.", 0.0, true);
    }

    /** Business rule applied after the model: low confidence always goes to a person. */
    public TriageDecision withConfidenceRule(double threshold) {
        return confidence < threshold && !needsHuman
                ? new TriageDecision(category, priority, summary, confidence, true)
                : this;
    }
}
