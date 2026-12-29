package ovaron.roster;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;
import ovaron.roster.ValidationIssue;
import ovaron.roster.ValidationResult;

/**
 * Normalizes legacy validation HTML and collects unique, classified issues.
 *
 * <p>The resulting messages retain the HTML fragments expected by the desktop
 * and live-check displays.</p>
 */
public final class RosterValidationFormatter {
    private final ValidationResult result = new ValidationResult();
    private final Set<String> seen = new LinkedHashSet<>();

    /**
     * Normalizes legacy HTML break spellings, removes duplicate messages, and appends classified bullet or indented validation fragments.
     * @param errors legacy HTML validation messages to normalize and collect
     * @param code classification assigned to each normalized issue
     */
    public void append(String errors, ValidationIssue.Code code) {
        String normalized = StringUtils.replace(errors, "</br>", "<br>");
        normalized = StringUtils.replace(normalized, "<br/>", "<br>");
        normalized = StringUtils.replace(normalized, "<br />", "<br>");
        normalized = StringUtils.replace(normalized, "<br>", "\n");
        normalized = StringUtils.replace(normalized, "\r", "");

        List<String> errorsToFormat = new ArrayList<>();
        for (String line : StringUtils.split(normalized, "\n")) {
            String error = line.trim();
            if (error.startsWith("&bull;")) {
                error = error.substring("&bull;".length()).trim();
            }
            if (!error.isEmpty() && seen.add(error)) {
                errorsToFormat.add(error);
            }
        }

        for (String error : errorsToFormat) {
            if (error.startsWith("&rarr;")) {
                result.add(code, "&nbsp;&nbsp;&nbsp;" + error + "<br>");
            } else {
                result.add(code, "&bull; " + error + "<br>");
            }
        }
    }

    /**
     * Returns the collected validation result; callers should append additional messages through this formatter to retain de-duplication.
     * @return the collected validation result; callers should append additional messages through this formatter to retain de-duplication.
     */
    public ValidationResult result() {
        return result;
    }
}
