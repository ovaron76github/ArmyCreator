package ovaron.roster;

import java.util.UUID;
import java.util.Vector;
import javax.swing.table.TableModel;
import ovaron.roster.RosterChecks;
import ovaron.util.Utils;

/**
 * Converts between editor table values and the established RST text format.
 *
 * <p>Column ordering is part of the roster interchange contract; keep it
 * aligned with {@link ovaron.roster.RosterCodec}.</p>
 */
public final class RosterTableFormat {
    /**
     * Prevents instantiation of this static table/RST conversion utility.
     */
    private RosterTableFormat() {
    }

    /**
     * Converts semicolon-separated options to the editor's HTML line-break representation and emphasizes the General option.
     * @param options selected options in the format expected by roster processing
     * @return converts semicolon-separated options to the editor's HTML line-break representation and emphasizes the General option.
     */
    public static String optionsToMultiline(String options) {
        String result = "<html>" + Utils.fastReplace(options, ";", ";<br>") + "</html>";
        if (result.indexOf("<b>General</b>") == -1) {
            result = Utils.fastReplace(result, "General", "<b>General</b>");
        }
        return result;
    }

    /**
     * Converts fixed-order RST fields to editor cells, applying name/nickname markup and creating an ID when the RST field is blank.
     * @param fields the fields
     * @return converts fixed-order RST fields to editor cells, applying name/nickname markup and creating an ID when the RST field is blank.
     */
    public static Vector<String> importRow(String[] fields) {
        Vector<String> row = new Vector<>(fields.length);
        for (int column = 0; column < fields.length; column++) {
            String value = fields[column];
            switch (column) {
                case 1:
                    row.add(optionsToMultiline("<b>" + value + "</b>"));
                    break;
                case 7:
                    row.add(optionsToMultiline("<i>" + value + "</i>"));
                    break;
                case 8:
                    row.add(value.trim());
                    break;
                default:
                    row.add(optionsToMultiline(value));
                    break;
            }
        }
        if (fields[5].isEmpty()) {
            row.set(5, UUID.randomUUID().toString());
        }
        return row;
    }

    /**
     * Serializes the table model with the established army/points markers and pipe-separated fields; cell conversion failures are logged and represented as empty values.
     * @param model the editor table model to serialize
     * @param armyName the army name written to the RST header
     * @param maxRosterPoints the points value written to the RST header
     * @param logErrors whether conversion errors should be logged
     * @return serializes the table model with the established army/points markers and pipe-separated fields; cell conversion failures are logged and represented as empty values.
     */
    public static String createRST(TableModel model, String armyName, double maxRosterPoints, boolean logErrors) {
        if (model.getRowCount() == 0) {
            return "";
        }
        StringBuilder result = new StringBuilder();
        result.append("###").append(armyName).append("###\n");
        result.append("$$$").append(maxRosterPoints).append("$$$\n");
        for (int row = 0; row < model.getRowCount(); row++) {
            for (int column = 0; column < model.getColumnCount(); column++) {
                String value = "";
                try {
                    value = RosterChecks.multilineToOptions((String) model.getValueAt(row, column));
                } catch (Exception e) {
                    Utils.logException(logErrors, e);
                }
                result.append(value).append("|");
            }
            result.append("\n");
        }
        return result.toString();
    }
}
