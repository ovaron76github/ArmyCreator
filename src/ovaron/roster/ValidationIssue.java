package ovaron.roster;

/**
 * A classified HTML fragment. OTHER can contain multiple legacy live-check messages.
 */
public final class ValidationIssue {
    public enum Code {
        MISSING_GENERAL,
        MIN_OCCURRENCE,
        OTHER
    }

    private final Code code;
    private final String html;

    /**
     * Creates a validation issue with its classification and preformatted HTML fragment.
     * @param code classification assigned to each normalized issue
     * @param html the HTML source to convert
     */
    public ValidationIssue(Code code, String html) {
        this.code = code;
        this.html = html;
    }

    /**
     * Returns the classification used by live validation to distinguish blocking errors from advisory minimums.
     * @return the classification used by live validation to distinguish blocking errors from advisory minimums.
     */
    public Code getCode() {
        return code;
    }

    /**
     * Returns the HTML fragment retained for legacy desktop and HTTP response rendering.
     * @return the HTML fragment retained for legacy desktop and HTTP response rendering.
     */
    public String getHtml() {
        return html;
    }
}
