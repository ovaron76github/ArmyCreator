package ovaron.roster;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Ordered collection of validation issues with helpers for legacy HTML output.
 *
 * <p>The blocking-error predicate preserves live-check behavior expected by
 * clients that use the server's validation response to enable or disable
 * options.</p>
 */
public final class ValidationResult {
    private final List<ValidationIssue> issues = new ArrayList<>();

    /**
     * Adds a classified HTML issue unless its fragment is empty.
     * @param code classification assigned to each normalized issue
     * @param html the HTML source to convert
     */
    public void add(ValidationIssue.Code code, String html) {
        if (!html.isEmpty()) {
            issues.add(new ValidationIssue(code, html));
        }
    }

    /**
     * Appends all issues from another result, preserving their order and classifications.
     * @param other issues to append after the existing issues
     */
    public void addAll(ValidationResult other) {
        issues.addAll(other.issues);
    }

    /**
     * Returns an unmodifiable view of the issues in insertion order.
     * @return an unmodifiable view of the issues in insertion order.
     */
    public List<ValidationIssue> getIssues() {
        return Collections.unmodifiableList(issues);
    }

    /**
     * Reports whether this result contains any validation issues.
     * @return {@code true} when this result contains any validation issues.
     */
    public boolean isEmpty() {
        return issues.isEmpty();
    }

    /**
     * Tests whether the result contains exactly one issue of the requested classification.
     * @param code classification assigned to each normalized issue
     * @return {@code true} when the result contains exactly one issue of the requested classification.
     */
    public boolean only(ValidationIssue.Code code) {
        return issues.size() == 1 && issues.get(0).getCode() == code;
    }

    /**
     * Preserves the live-check behavior where option-name and option-type minimums
     * are displayed without blocking the selection.
     *
     * @return true if any issue other than a minimum-occurrence advisory has nonblank content
     */
    public boolean hasBlockingLiveErrors() {
        for (ValidationIssue issue : issues) {
            if (issue.getCode() != ValidationIssue.Code.MIN_OCCURRENCE
                    && !issue.getHtml().trim().isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Concatenates issue fragments in insertion order for existing HTML consumers.
     * @return concatenates issue fragments in insertion order for existing HTML consumers.
     */
    public String toHtml() {
        StringBuilder html = new StringBuilder();
        for (ValidationIssue issue : issues) {
            html.append(issue.getHtml());
        }
        return html.toString();
    }
}
