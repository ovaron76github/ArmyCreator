package ovaron.roster;

import java.util.List;
import ovaron.model.CategoryInfo;

/** Formats calculated category costs and percentages for roster displays. */
public final class RosterCostDisplay {
    /**
     * Prevents instantiation of this static cost-display utility.
     */
    private RosterCostDisplay() {
    }

    /**
     * Formats the first requested category totals as aligned plain-text lines in army category order.
     * @param calculation category costs followed by any game-specific totals
     * @param categories categories in the same order as the calculation vector
     * @param lines number of category entries to include
     * @return formats the first requested category totals as aligned plain-text lines in army category order.
     */
    public static String categoryCosts(List<String> calculation, List<CategoryInfo> categories, int lines) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < lines; i++) {
            StringBuilder name = new StringBuilder(categories.get(i).categoryName).append(" ");
            while (name.length() < 30) {
                name.append(".");
            }
            text.append(String.format("  %-30s %-6s\n", name.toString(), calculation.get(i)));
        }
        return text.toString();
    }

    /**
     * Creates an HTML table showing each requested category as a percentage of the complete roster cost; nonpositive totals produce zero percentages.
     * @param calculation category costs followed by any game-specific totals
     * @param categories categories in the same order as the calculation vector
     * @param lines number of category entries to include
     * @param completeCosts the complete roster cost used as the percentage denominator
     * @return creates an HTML table showing each requested category as a percentage of the complete roster cost; nonpositive totals produce zero percentages.
     */
    public static String percentages(List<String> calculation, List<CategoryInfo> categories,
            int lines, double completeCosts) {
        StringBuilder text = new StringBuilder();
        text.append("<html><head><style>tr, th, td{border: 1px solid orange;}</style></head><table>");
        for (int i = 0; i < lines; i++) {
            String categoryName = categories.get(i).categoryName;
            double costUsed = Double.parseDouble(calculation.get(i));
            double percentage = completeCosts > 0 ? (100.0 / completeCosts) * costUsed : 0.0;
            text.append("<tr><td>").append(categoryName).append("</td><td>")
                    .append(String.format("%.2f", percentage)).append("%</td></tr>");
        }
        text.append("</table></html>");
        return text.toString();
    }
}
