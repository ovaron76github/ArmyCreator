package ovaron.roster;

import java.util.ArrayList;
import java.util.List;
import org.apache.commons.lang3.StringUtils;
import ovaron.roster.RosterChecks;
import ovaron.model.RosterData;
import ovaron.model.XMLDatabase;

/**
 * Evaluates roster-wide composition constraints defined by an army datafile.
 *
 * <p>Checks operate on {@link ovaron.model.RosterData} and query the
 * corresponding {@link ovaron.model.XMLDatabase}; their messages are consumed
 * by the shared roster validation and formatting flows.</p>
 */
public final class ArmyCompositionChecks {
    /**
     * Prevents instantiation of this static composition-check utility.
     */
    private ArmyCompositionChecks() {
    }

    /**
     * Collects the roster unit names whose normalized selected options contain the General designation.
     * @param roster the roster whose selected rows are to be examined or serialized
     * @return collects the roster unit names whose normalized selected options contain the General designation.
     */
    public static List<String> countGenerals(RosterData roster) {
        List<String> result = new ArrayList<>();
        for (int i = 0, len = roster.data.size(); i < len; i++) {
            String options = RosterChecks.multilineToOptions(roster.data.get(i).unitOptions);
            for (String option : StringUtils.split(options, ";")) {
                if (StringUtils.lowerCase(option).equals("general")) {
                    result.add(roster.data.get(i).unitName);
                }
            }
        }
        return result;
    }

    /**
     * Collects Lord-category roster units only when the corresponding XML check flag is enabled.
     * @param roster the roster whose selected rows are to be examined or serialized
     * @param xml the loaded army datafile and its schema-backed metadata
     * @return collects Lord-category roster units only when the corresponding XML check flag is enabled.
     */
    public static List<String> checkLordCount(RosterData roster, XMLDatabase xml) {
        List<String> result = new ArrayList<>();
        if (xml.getCheckState("checkLordCount")) {
            for (int i = 0, len = roster.data.size(); i < len; i++) {
                String name = roster.data.get(i).unitName;
                String type = xml.getCategoryForUnit(name);
                if (type.equals("lord")) {
                    result.add(name);
                }
            }
        }
        return result;
    }

    /**
     * Collects battle-standard units only when the army datafile enables the battle-standard count check.
     * @param roster the roster whose selected rows are to be examined or serialized
     * @param xml the loaded army datafile and its schema-backed metadata
     * @return collects battle-standard units only when the army datafile enables the battle-standard count check.
     */
    public static List<String> checkBattleStandardCount(RosterData roster, XMLDatabase xml) {
        List<String> result = new ArrayList<>();
        if (xml.getCheckState("CheckBattleStandardCount")) {
            for (int i = 0, len = roster.data.size(); i < len; i++) {
                String name = roster.data.get(i).unitName;
                if (RosterChecks.checkIfUnitIsBattleStandard(name)) {
                    result.add(name);
                }
            }
        }
        return result;
    }
}
