package ovaron.roster;

import ovaron.model.RosterData;
import ovaron.util.Utils;
import ovaron.model.XMLDatabase;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;
import org.eclipse.jetty.util.StringUtil;

/**
 * Builds normalized per-unit option lookup entries for roster checks.
 *
 * <p>Entries combine selected options with defaults from the
 * {@link ovaron.model.XMLDatabase} and preserve the original selection for
 * validation and cost reporting.</p>
 */
public class RosterCheckLookup {

    public class Entry {

        public int position = 0;
        public String unitName = "";
        public String options = "";
        public List<String> optionsList;
        public String optionsOriginal = "";
        public Double magicCosts = 0.0;
    }

    /**
     * Builds one normalized lookup entry per active roster row, including description-implied options, mount options, option groups and cached magic-item cost.
     * @param tableRooster the roster being processed
     * @param xml the loaded army datafile and its schema-backed metadata
     * @return lookup entries in original roster order, with normalized options and calculated magic-item costs.
     */
    public List<Entry> lookupValues(RosterData tableRooster, XMLDatabase xml) {
        return lookupValues(tableRooster, xml, RosterChecks.getOptionGroupItems(xml.getRulesAll()));
    }

    /**
     * Builds one normalized lookup entry per active roster row, including description-implied options, mount options, option groups and cached magic-item cost.
     * @param tableRooster the roster being processed
     * @param xml the loaded army datafile and its schema-backed metadata
     * @param optionGroups mapping of option names to XML-defined group names
     * @return lookup entries in original roster order, with normalized options and calculated magic-item costs.
     */
    public List<Entry> lookupValues(RosterData tableRooster, XMLDatabase xml, Map<String, String> optionGroups) {
        List<Entry> result = new ArrayList<>();

        for (int i = 0, len = tableRooster.data.size(); i < len; i++) {
            StringBuilder options = new StringBuilder(RosterChecks.multilineToOptions((String) tableRooster.data.get(i).unitOptions));
            String optionsOriginal = options.toString();
            String unitName = tableRooster.data.get(i).unitName;
            Double magicCosts = RosterChecks.getOptionlistMagicCosts(unitName, optionsOriginal, xml);

            List<String> descOptions = Utils.parseDescriptionForOptions(xml.getDescriptionForUnit(unitName), xml);
            for (int desc = 0, len2 = descOptions.size(); desc < len2; desc++) {
                options.append(descOptions.get(desc)).append(";");
            }

            String mount = Utils.getMountFromOptionsList(unitName, RosterChecks.optionsToList(optionsOriginal), xml);
            if (!mount.isEmpty()) {
                List<String> mountOptions = Utils.parseDescriptionForOptions(xml.getDescriptionForMount(mount), xml);
                for (int desc = 0, len2 = mountOptions.size(); desc < len2; desc++) {
                    options.append(mountOptions.get(desc)).append(";");
                }
            }

            options.append(tableRooster.data.get(i).unitType).append(";");
            options.append(RosterChecks.listToOptions(RosterChecks.getOptionGroups(optionGroups, options.toString())));

            Set<String> uniqueOptions = new LinkedHashSet<>();
            for (String option : StringUtils.split(options.toString(), ";")) {
                if (!option.isEmpty()) {
                    uniqueOptions.add(option);
                }
            }

            options.setLength(0);
            for (String option : uniqueOptions) {
                options.append(option).append(";");
            }

            Entry newEntry = new Entry();
            newEntry.unitName = unitName;
            newEntry.magicCosts = magicCosts;
            newEntry.options = options.toString();
            newEntry.optionsOriginal = optionsOriginal;
            newEntry.optionsList = RosterChecks.optionsToList(newEntry.options);
            newEntry.position = i;
            result.add(newEntry);
        }

        return result;
    }
}
