package ovaron.roster;

import java.util.Arrays;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import org.apache.commons.lang3.StringUtils;
import ovaron.model.RosterData;
import ovaron.model.Row;
import ovaron.util.Utils;

/**
 * Parses and serializes the line-oriented RST roster interchange format.
 *
 * <p>The encoded field order is shared with the desktop editor, CreatorCloud
 * and the HTTP API. Changes to this format can therefore affect stored rosters
 * and external clients. The parsed representation is
 * {@link ovaron.model.RosterData}.</p>
 */
public final class RosterCodec {
    private static final Logger LOGGER = Logger.getLogger(RosterCodec.class.getName());

    /**
     * Prevents instantiation of this static RST parsing and serialization utility.
     */
    private RosterCodec() {
    }

    /**
     * Splits one RST row into the fixed roster-field order.
     *
     * @param line one line from an RST roster
     * @return the nine roster fields, padded with empty strings when absent
     */
    public static String[] parseFields(String line) {
        if (line.endsWith("\r")) {
            line = line.substring(0, line.length() - 1);
        }
        boolean hasTrailingDelimiter = line.endsWith("|");
        String[] fields = line.split(Pattern.quote("|"), -1);
        int fieldCount = fields.length - (hasTrailingDelimiter ? 1 : 0);
        String[] result = new String[9];
        Arrays.fill(result, "");
        System.arraycopy(fields, 0, result, 0, Math.min(fieldCount, result.length));
        return result;
    }

    /**
     * Parses RST text into an in-memory roster, skipping inactive rows.
     *
     * @param data complete RST text
     * @return the parsed roster data
     */
    public static RosterData parse(String data) {
        RosterData result = new RosterData();
        for (String line : StringUtils.split(data, "\n")) {
            if (!line.trim().isEmpty() && !line.startsWith("###") && !line.startsWith("$$$")) {
                String[] fields = parseFields(Utils.removeSpecialCharacters(line));
                Row row = new Row();
                row.unitType = fields[0];
                row.unitName = fields[1];
                row.unitAmount = fields[2];
                row.unitOptions = fields[3];
                row.unitCosts = fields[4];
                row.id = fields[5];
                row.respId = fields[6];
                row.nickName = fields[7];
                row.inactive = fields[8];
                if (row.inactive.isEmpty()) {
                    result.data.add(row);
                }
            } else if (line.startsWith("###")) {
                result.armyName = StringUtils.replace(line, "###", "").trim();
            } else if (line.startsWith("$$$")) {
                String points = StringUtils.replace(line, "$$$", "").trim();
                if (points.isEmpty()) {
                    points = "0.0";
                }
                try {
                    result.armyPoints = Double.parseDouble(points);
                } catch (NumberFormatException e) {
                    LOGGER.log(Level.WARNING, "Invalid roster points value: {0}", points);
                    result.armyPoints = 0.0;
                }
            }
        }
        return result;
    }

    /**
     * Serializes a roster using the established RST markers and row ordering.
     *
     * @param roster roster to serialize
     * @return RST text
     */
    public static String format(RosterData roster) {
        StringBuilder text = new StringBuilder();
        text.append("###").append(roster.armyName).append("###").append("\n");
        text.append("$$$").append(roster.armyPoints).append("$$$\n");
        for (int i = 0; i < roster.data.size(); i++) {
            Row unit = roster.data.get(i);
            text.append(unit.unitType).append("|");
            text.append(unit.unitName).append("|");
            text.append(unit.unitAmount).append("|");
            text.append(unit.unitOptions).append("|");
            text.append(unit.unitCosts).append("|");
            text.append(unit.id).append("|");
            text.append(unit.respId).append("|");
            text.append(unit.nickName).append("\n");
        }
        return text.toString().trim();
    }
}
