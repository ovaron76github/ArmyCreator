package ovaron.roster;

import ovaron.model.DetailCost;
import ovaron.model.GeneralEntry;
import ovaron.rules.LiveCheckRules;
import ovaron.model.RosterData;
import ovaron.model.Row;
import ovaron.model.Rule;
import ovaron.util.Utils;
import ovaron.model.XMLDatabase;

import ovaron.roster.ArmyCompositionChecks;
import ovaron.roster.RosterValidationFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Hashtable;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Vector;
import org.apache.commons.lang3.StringUtils;
import ovaron.roster.RosterCheckLookup.Entry;

/**
 * Shared roster parsing helpers, rule checks and validation operations.
 *
 * <p>This class is used by both the desktop editor and the HTTP API. Its
 * behavior is coupled to {@link ovaron.model.RosterData}, the army XML
 * schema exposed by {@link ovaron.model.XMLDatabase}, and the established
 * RST roster format.</p>
 */
public class RosterChecks {

    private static final List<String> MAGIC_BANNER_TYPES = Collections.unmodifiableList(Arrays.asList("B", "RB"));

    /**
     * Tests whether an XML equipment type identifies a mount.
     * @param type XML equipment type label
     * @return {@code true} when an XML equipment type identifies a mount.
     */
    public static boolean isTypeMount(String type) {
        return "MOUNT".equalsIgnoreCase(type);
    }

    /**
     * Returns the equipment type names treated as mounts by selection and validation.
     * @return the equipment type names treated as mounts by selection and validation.
     */
    public static List<String> getMountTypes() {
        List<String> result = new ArrayList<>();

        result.add("MOUNT");

        return result;
    }

    /**
     * Checks selected magical-option costs against maxmagiccost after XML rule adjustments; returns legacy HTML on excess cost or an empty string.
     * @param unitName unit name as declared in the army XML
     * @param options selected options in semicolon-delimited roster form
     * @param actCosts calculated cost of the selected magical options
     * @param xml loaded army XML metadata and rule definitions
     * @return the legacy HTML error text, or an empty string when no violation is found.
     */
    public static String checkMagicOptionsCosts(String unitName, String options, double actCosts, XMLDatabase xml) {
        String checkResult = "";

        if (xml.getCheckState("CheckMagicOptionsCosts")) {
            double maxMagicCosts = Double.parseDouble(xml.getMaxMagicCostsForUnit(unitName));

            List<Rule> rules = getCostRules(xml.getRulesAll(), unitName);
            String additionText = "";

            for (int i = 0, len = rules.size(); i < len; i++) {
                if (findSubStringInOptionList(options, rules.get(i).leftTerm, true)) {
                    if (rules.get(i).rightTerm.startsWith("+")) {
                        String costs = rules.get(i).rightTerm.replace("+", "");
                        maxMagicCosts = maxMagicCosts + Double.parseDouble(costs);
                    } else if (rules.get(i).rightTerm.startsWith("-")) {
                        String costs = rules.get(i).rightTerm.replace("-", "");
                        maxMagicCosts = maxMagicCosts - Double.parseDouble(costs);
                    } else {
                        maxMagicCosts = Double.parseDouble(rules.get(i).rightTerm);
                    }
                    additionText = " <b>" + rules.get(i).leftTerm + "</b> changed it.";
                }
            }

            if (actCosts > maxMagicCosts) {
                checkResult = "<b>" + unitName + ":</b> Max. costs (" + maxMagicCosts + "p) for magic items exceeded: You are using " + actCosts + "p." + additionText;
            }
        }
        return checkResult;
    }

    /**
     * Sums costs of selected magical options; XML magic-banner types are handled specially when a magic item is selected.
     * @param unitName unit name as declared in the army XML
     * @param optionString selected option text in roster form
     * @param xml loaded army XML metadata and rule definitions
     * @return the sum of costs of selected magical options; XML magic-banner types are handled specially when a magic item is selected
     */
    public static Double getOptionlistMagicCosts(String unitName, String optionString, XMLDatabase xml) {
        double optionCosts = 0;
        List<String> options = optionsToList(optionString);
        boolean magicSelected = RosterChecks.isMagicItemSelected(unitName, optionString, xml);

        for (int i = 0, len = options.size(); i < len; i++) {
            String option = Utils.getNameFromString((String) options.get(i));
            String type = xml.getEquipmentTypeforUnit(Utils.getNameFromString(unitName), option);

            boolean isMagicalOption;
            if (magicSelected) {
                isMagicalOption = xml.checkIfOptionTypeIsMagical(StringUtils.upperCase(type), true, MAGIC_BANNER_TYPES);
            } else {
                isMagicalOption = xml.checkIfOptionTypeIsMagical(StringUtils.upperCase(type), true);
            }
            if (isMagicalOption) {
                double optionCost = Double.parseDouble(xml.getEquipmentCostForUnitEquipment(unitName, option));
                optionCosts = optionCosts + optionCost;
            }
        }

        return optionCosts;
    }

    /**
     * Removes editor HTML decoration from a multiline cell, yielding the semicolon-delimited option form used by checks and RST.
     * @param options selected options in semicolon-delimited roster form
     * @return the option text with editor HTML decoration removed.
     */
    public static String multilineToOptions(String options) {

        return Utils.removeStrings(options, Utils.HTML_DESC_REMOVE_ELEMENTS);
    }

    /**
     * Delegates to the composition helper to collect roster entries marked General.
     * @param tableRooster roster entries and the selected army
     * @return the result returned by the delegated composition helper.
     */
    public static List<String> countGenerals(RosterData tableRooster) {
        return ArmyCompositionChecks.countGenerals(tableRooster);
    }

    /**
     * Collects Lord-category entries when the corresponding XML check is enabled.
     * @param tableRooster roster entries and the selected army
     * @param xml loaded army XML metadata and rule definitions
     * @return the collected Lord-category entries when the corresponding XML check is enabled
     */
    public static List<String> checkLordCount(RosterData tableRooster, XMLDatabase xml) {
        return ArmyCompositionChecks.checkLordCount(tableRooster, xml);
    }

    /**
     * Collects battle-standard entries when its XML check is enabled.
     * @param tableRooster roster entries and the selected army
     * @param xml loaded army XML metadata and rule definitions
     * @return the collected battle-standard entries when its XML check is enabled
     */
    public static List<String> checkBattleStandardCount(RosterData tableRooster, XMLDatabase xml) {
        return ArmyCompositionChecks.checkBattleStandardCount(tableRooster, xml);
    }

    /**
     * Checks whether the unit has a General equipment option in XML.
     * @param unitName unit name as declared in the army XML
     * @param xml loaded army XML metadata and rule definitions
     * @return {@code true} when the unit has a General equipment option in XML.
     */
    public static boolean canModelBeGeneral(String unitName, XMLDatabase xml) {
        return !xml.getEquipmentTypeforUnit(unitName, "General").isEmpty();
    }

    /**
     * Tests whether the option string includes the General designation, ignoring case.
     * @param options selected options in semicolon-delimited roster form
     * @return {@code true} when the option string includes the General designation, ignoring case.
     */
    public static boolean isModelGeneral(String options) {
        boolean result = false;
        for (String option : StringUtils.split(options, ";")) {
            if (StringUtils.lowerCase(option).equals("general")) {
                result = true;
                return result;
            }
        }

        return result;
    }

    /**
     * Applies the mult. item app. option-type rule, or allows repetitions when that validation is disabled.
     * @param type XML equipment type label
     * @param xml loaded army XML metadata and rule definitions
     * @return the supplied profile rows with applicable rule changes applied.
     */
    public static boolean allowMultibleItemAppearances(String type, XMLDatabase xml) {
        boolean checkResult = false;

        if (xml.getCheckState("CheckMultibleAppearances")) {
            List<Rule> rules = xml.getRulesAll();

            rules = getFilteredRules(rules, "Option Type", type, "mult. item app.", "");

            if (rules.size() > 0) {
                if (rules.get(0).rightTerm.toLowerCase().equals("true")) {
                    checkResult = true;
                }
            }
        } else {
            checkResult = true;
        }

        return checkResult;
    }

    /**
     * Finds repeated non-consumable item names when enabled, respecting XML option-type repetition rules.
     * @param tableRooster roster entries and the selected army
     * @param xml loaded army XML metadata and rule definitions
     * @return the matching repeated non-consumable item names when enabled, respecting XML option-type repetition rules
     */
    public static List<String> checkItemAppearances(RosterData tableRooster, XMLDatabase xml) {
        List<String> checkResult = new ArrayList<>();
        Hashtable hash = new Hashtable();

        if (xml.getCheckState("CheckItemOccurence")) {
            boolean checkMultipleAppearances = xml.getCheckState("CheckMultibleAppearances");
            Map<String, Boolean> multipleAppearancesByType = new HashMap<>();
            if (checkMultipleAppearances) {
                for (Rule rule : xml.getRulesAll()) {
                    if (rule.type.equals("Option Type")
                            && rule.action.equals("mult. item app.")
                            && rule.unit.isEmpty()
                            && !multipleAppearancesByType.containsKey(rule.leftTerm)) {
                        multipleAppearancesByType.put(rule.leftTerm, rule.rightTerm.toLowerCase().equals("true"));
                    }
                }
            }

            for (int i = 0, len = tableRooster.data.size(); i < len; i++) {
                String unitname = RosterChecks.multilineToOptions(tableRooster.data.get(i).unitName);
                String options = RosterChecks.multilineToOptions(tableRooster.data.get(i).unitOptions);

                for (String option : StringUtils.split(options, ";")) {
                    if (!StringUtils.lowerCase(option).endsWith("(c)")) {
                        String type = xml.getEquipmentTypeforUnit(unitname, option);
                        String optionAlternativeName = option;
                        try {
                            optionAlternativeName = xml.getItemAlternativeNames(option).get(0);
                        } catch (Exception e) {
                        }
                        if (checkMultipleAppearances && !Boolean.TRUE.equals(multipleAppearancesByType.get(type))) {
                            if (hash.get(optionAlternativeName) != null) {
                                int cnt = (int) hash.get(optionAlternativeName);
                                cnt++;
                                hash.replace(optionAlternativeName, cnt);
                            } else {
                                int cnt = 1;
                                hash.put(optionAlternativeName, cnt);
                            }

                        }
                    }
                }

            }

            Enumeration<String> keys = hash.keys();
            while (keys.hasMoreElements()) {
                String itemName = keys.nextElement();
                int cnt = (int) hash.get(itemName);
                if (cnt > 1 && (!itemName.isEmpty()) && (!StringUtils.lowerCase(itemName).endsWith("(c)"))) {
                    checkResult.add(itemName);
                }
            }
        }

        return checkResult;
    }

    /**
     * Returns the XML should be checked setting for an option type, defaulting to true when no rule exists.
     * @param type XML equipment type label
     * @param xml loaded army XML metadata and rule definitions
     * @return the XML should be checked setting for an option type, defaulting to true when no rule exists.
     */
    public static boolean shouldBeCheckedOptionType(String type, XMLDatabase xml) {
        boolean checkResult = true;

        List<Rule> rules = xml.getRulesAll();
        rules = getFilteredRules(rules, "Option Type", type, "should be checked", "");

        if (rules.size() > 0) {
            if (rules.get(0).rightTerm.toLowerCase().equals("false")) {
                checkResult = false;
            }
        }

        return checkResult;
    }

    /**
     * Tests whether a standard is selected in the unit options using its XML option type.
     * @param options selected options in semicolon-delimited roster form
     * @param xml loaded army XML metadata and rule definitions
     * @return {@code true} when a standard is selected in the unit options using its XML option type.
     */
    public static boolean isStandardSelected(String options, XMLDatabase xml) {
        boolean checkResult = false;

        if (xml.getCheckState("CheckMagicalStandard")) {
            for (String option : StringUtils.split(options, ";")) {
                if (StringUtils.lowerCase(option).equals(Utils.getTextForStandard(xml.getLanguage()))) {
                    checkResult = true;
                    break;
                }
            }
        }

        return checkResult;
    }

    /**
     * Checks XML unit options and rules for a required standard bearer.
     * @param unitName unit name as declared in the army XML
     * @param xml loaded army XML metadata and rule definitions
     * @return {@code true} when the unit XML/rules require a standard bearer.
     */
    public static boolean needsUnitStandardBearer(String unitName, XMLDatabase xml) {
        boolean checkResult = false;

        for (Enumeration<String> e = xml.getEquipmentNameForUnit(unitName).elements(); e.hasMoreElements();) {
            String option = e.nextElement();
            if (StringUtils.lowerCase(option).equals(Utils.getTextForStandard(xml.getLanguage()))) {
                return true;
            }
        }

        return checkResult;
    }

    /**
     * Determines whether a selected unit option is an XML-defined magical banner.
     * @param options selected options in semicolon-delimited roster form
     * @param unitName unit name as declared in the army XML
     * @param xml loaded army XML metadata and rule definitions
     * @return {@code true} when a selected unit option is an XML-defined magical banner.
     */
    public static boolean isMagicalBannerSelected(String options, String unitName, XMLDatabase xml) {
        boolean checkResult = false;

        if (xml.getCheckState("CheckMagicalStandard")) {
            for (String option : StringUtils.split(options, ";")) {
                String type = xml.getEquipmentTypeforUnit(unitName, option);
                if (StringUtils.lowerCase(type).equals("b")) {
                    return true;
                }
            }
        }

        return checkResult;
    }

    /**
     * Checks whether the selected mount permits barding under the XML rules.
     * @param options selected options in semicolon-delimited roster form
     * @param unitName unit name as declared in the army XML
     * @param xml loaded army XML metadata and rule definitions
     * @return {@code true} when the selected mount permits barding under the XML rules.
     */
    public static boolean isBardingAllowed(String options, String unitName, XMLDatabase xml) {
        boolean checkResult = false;

        if (xml.getCheckState("CheckBarding")) {
            Vector<Vector<String>> tmp = xml.getProfileForUnit(unitName, options);
            String unitIsType = tmp.get(0).get(11).toLowerCase();

            if (unitIsType.equals("cav")) {
                checkResult = true;
            } else {
                for (String option : StringUtils.split(options, ";")) {
                    String type = xml.getEquipmentTypeforUnit(unitName, option);
                    if (RosterChecks.isTypeMount(type)) {
                        String mountType = new String();
                        try {
                            Vector<Vector<String>> mntInfo = xml.getProfileForMount(option, options);
                            mountType = mntInfo.get(0).get(11);
                        } catch (Exception e) {
                        }

                        if (StringUtils.lowerCase(mountType).equals("cav")) {
                            checkResult = true;
                            break;
                        }
                    }
                }
            }
        } else {
            checkResult = true;
        }

        return checkResult;
    }

    /**
     * Tests whether the option list contains a barding selection.
     * @param options selected options in semicolon-delimited roster form
     * @return {@code true} when the option list contains a barding selection.
     */
    public static boolean isBardingSelected(String options) {
        boolean checkResult = false;

        for (String option : StringUtils.split(options, ";")) {
            if (StringUtils.lowerCase(option).equals("barding")) {
                return true;
            }
        }

        return checkResult;
    }

    /**
     * Counts selected options by category using the unit schema-defined option types.
     * @param unitName unit name as declared in the army XML
     * @param options selected options in semicolon-delimited roster form
     * @param xml loaded army XML metadata and rule definitions
     * @return the count of selected options by category using the unit schema-defined option types
     */
    public static Hashtable getOptionlistCategoryCount(String unitName, String options, XMLDatabase xml) {
        Hashtable hash = new Hashtable();
        for (String option : StringUtils.split(options, ";")) {
            String type = xml.getEquipmentTypeforUnit(unitName, option);
            int value;
            if ((hash.get(type)) != null) {
                value = (int) hash.get(type);
                value++;
                hash.replace(type, value);
            } else {
                hash.put(type, 1);
            }
        }
        return hash;
    }

    /**
     * Checks whether the unit name has the legacy battle-standard designation.
     * @param unitName unit name as declared in the army XML
     * @return {@code true} when the unit name has the legacy battle-standard designation.
     */
    public static boolean checkIfUnitIsBattleStandard(String unitName) {
        if (StringUtils.lowerCase(unitName).contains("battle standard") || StringUtils.lowerCase(unitName).contains("bsb")) {
            return true;
        } else {
            return false;
        }
    }

    /**
     * Tests whether selected options include an item that XML rules recognize as magical.
     * @param unitName unit name as declared in the army XML
     * @param options selected options in semicolon-delimited roster form
     * @param xml loaded army XML metadata and rule definitions
     * @return {@code true} when selected options include an item that XML rules recognize as magical.
     */
    public static boolean isMagicItemSelected(String unitName, String options, XMLDatabase xml) {

        boolean result = false;
        Hashtable hash;
        hash = getOptionlistCategoryCount(unitName, options, xml);

        Enumeration<String> keys = hash.keys();

        while (keys.hasMoreElements()) {
            String key = keys.nextElement();
            if (xml.checkIfOptionTypeIsMagical(key, true)) {
                result = true;
                break;
            }
        }

        return result;
    }

    /**
     * Validates battle-standard option and cost constraints and returns compatible HTML messages.
     * @param unitName unit name as declared in the army XML
     * @param options selected options in semicolon-delimited roster form
     * @param xml loaded army XML metadata and rule definitions
     * @return the legacy HTML error text, or an empty string when no violation is found.
     */
    public static String checkBattleStandardRulesOkay(String unitName, String options, XMLDatabase xml) {
        StringBuilder checkResult = new StringBuilder();

        if (xml.getCheckState("CheckBattleStandardRules")) {
            if (checkIfUnitIsBattleStandard(unitName)) {
                Hashtable hash;
                hash = getOptionlistCategoryCount(unitName, options, xml);
                int cntBanner = 0;
                try {
                    cntBanner = (int) hash.get("B");
                } catch (Exception e) {
                }
                int cntRunicBanner = 0;
                try {
                    cntRunicBanner = (int) hash.get("RB");
                } catch (Exception e) {
                }
                if (cntBanner > 0 || cntRunicBanner > 0) {
                    for (Object type : hash.keySet()) {
                        String sType = StringUtils.upperCase((String) type);
                        int count = (int) hash.get(type);
                        if (!sType.startsWith("O") && !sType.equals("B") && !sType.equals("RB") && !RosterChecks.isTypeMount(sType) && count > 0) {
                            checkResult.append("A Battle Standard bearer with a magical banner is not allowed to get other magical equipment!<br>");
                        }
                    }
                }

            }
        }

        return checkResult.toString();
    }

    /**
     * Checks whether an option is offered to the unit by army or shared-item XML.
     * @param option option name to test
     * @param unitName unit name as declared in the army XML
     * @param xml loaded army XML metadata and rule definitions
     * @return {@code true} when an option is offered to the unit by army or shared-item XML.
     */
    public static boolean doesOptionExist(String option, String unitName, XMLDatabase xml) {
        boolean result = true;
        String type = xml.getEquipmentTypeforUnit(unitName, option);
        if (type.isEmpty() && !option.isEmpty()) {
            result = false;
        }

        return result;
    }

    /**
     * Returns selected option names absent from the unit equipment and item definitions.
     * @param options selected options in semicolon-delimited roster form
     * @param unitName unit name as declared in the army XML
     * @param xml loaded army XML metadata and rule definitions
     * @return selected option names absent from the unit equipment and item definitions.
     */
    public static String getNonExistingOptions(String options, String unitName, XMLDatabase xml) {
        StringBuilder sb = new StringBuilder();

        for (String option : StringUtils.split(options, ";")) {
            String type = xml.getEquipmentTypeforUnit(unitName, option);
            if (type.isEmpty() && !option.isEmpty()) {
                sb.append("&bull; <b>").append(unitName).append("</b>: \"").append(option).append("\" does not exist! Option removed.<br>");
            }
        }

        return sb.toString();
    }

    /**
     * Checks unit spell-selection and occurrence constraints and returns legacy HTML error text.
     * @param options selected options in semicolon-delimited roster form
     * @param unitName unit name as declared in the army XML
     * @param xml loaded army XML metadata and rule definitions
     * @return the legacy HTML error text, or an empty string when no violation is found.
     */
    public static String checkSpellAppearance(String options, String unitName, XMLDatabase xml) {
        StringBuilder sb = new StringBuilder();

        if (xml.getCheckState("CheckSpellCount")) {
            int minPM = Integer.parseInt(xml.getUnitMinPM(unitName));
            int maxPM = Integer.parseInt(xml.getUnitMaxPM(unitName));
            int minBM = Integer.parseInt(xml.getUnitMinBM(unitName));
            int maxBM = Integer.parseInt(xml.getUnitMaxBM(unitName));

            boolean checkNeeded = false;
            boolean wizardUpgradeAvaiable = false;
            boolean wizardUpgradeSelected = false;

            if (minPM + maxPM + minBM + maxBM > 0) {
                checkNeeded = true;
            }

            Vector<String> items = xml.getEquipmentNameForUnit(unitName);

            for (int i = 0, len = items.size(); i < len; i++) {
                String item = StringUtils.lowerCase(items.get(i));
                if ((item.contains("Upgrade") || item.contains("upgrade")) && (item.contains("Wizard") || item.contains("wizard"))) {
                    checkNeeded = false;
                    wizardUpgradeAvaiable = true;
                    if ((options.contains("Upgrade") || options.contains("upgrade")) && (options.contains("Wizard") || options.contains("wizard"))) {
                        checkNeeded = true;
                        wizardUpgradeSelected = true;
                    }
                }
            }

            int countPM = 0;
            int countBM = 0;

            for (String option : StringUtils.split(options, ";")) {
                String type = xml.getEquipmentTypeforUnit(unitName, option);

                if (StringUtils.upperCase(type).startsWith("O")) {
                    if (option.contains("BM ") || option.contains(" BM")) {
                        countBM++;
                    } else if (option.contains("PM ") || option.contains(" PM")) {
                        countPM++;
                    }
                }
            }

            if (wizardUpgradeAvaiable && !wizardUpgradeSelected && (minPM + maxPM + minBM + maxBM > 0) && ((countBM > 0) || (countPM > 0))) {
                sb.append("&bull; <b>").append(unitName).append("</b>: You have to select the wizard upgrade to choose spells!<br>");
                checkNeeded = true;
            }

            if (checkNeeded) {

                if (countPM < minPM) {
                    sb.append("&bull; <b>").append(unitName).append("</b>: contains to less PM spells -> (min. ").append(minPM).append(" PM's are needed!)<br>");
                }

                if (countPM > maxPM) {
                    sb.append("&bull; <b>").append(unitName).append("</b>: contains to much PM spells -> (").append(maxPM).append(" PM's are maximum!)<br>");
                }

                if (countBM < minBM) {
                    sb.append("&bull; <b>").append(unitName).append("</b>: contains to less BM spells -> (min. ").append(minBM).append(" BM's are needed!)<br>");
                }

                if (countBM > maxBM) {
                    sb.append("&bull; <b>").append(unitName).append("</b>: contains to much BM spells -> (").append(maxPM).append(" BM's are maximum!)<br>");
                }

            }

        }

        return sb.toString();
    }

    /**
     * Returns all candidate generals tied for the highest Leadership value.
     * @param possibleGenerals eligible General candidates with profile Leadership values
     * @return all candidate generals tied for the highest Leadership value.
     */
    public static List<GeneralEntry> getHighestLD(ArrayList<GeneralEntry> possibleGenerals) {
        ArrayList<GeneralEntry> ld = new ArrayList<>();
        int highestLD = 0;

        for (GeneralEntry ge : possibleGenerals) {
            if (ge.Ld > highestLD) {
                highestLD = ge.Ld;
            }
        }

        for (GeneralEntry ge : possibleGenerals) {
            if (ge.Ld == highestLD) {
                ld.add(ge);
            }
        }

        return ld;
    }

    /**
     * Returns the candidate explicitly marked General, or an empty entry if none is marked.
     * @param possibleGenerals eligible General candidates with profile Leadership values
     * @return the candidate explicitly marked General, or an empty entry if none is marked.
     */
    public static GeneralEntry getActualGeneral(ArrayList<GeneralEntry> possibleGenerals) {
        GeneralEntry unit = new GeneralEntry();

        for (GeneralEntry ge : possibleGenerals) {
            if (ge.isGeneral) {
                unit = ge;
            }
        }

        return unit;
    }

    /**
     * Checks the selected General against the highest eligible Leadership and army-specific constraints.
     * @param tableRooster roster entries and the selected army
     * @param xml loaded army XML metadata and rule definitions
     * @return the legacy HTML error text, or an empty string when no violation is found.
     */
    public static String checkCorrectGeneral(RosterData tableRooster, XMLDatabase xml) {
        StringBuilder sb = new StringBuilder();

        if (xml.getCheckState("CheckGeneral") && xml.getCheckState("CheckGeneralHighestLD")) {
            ArrayList<GeneralEntry> possibleGenerals = new ArrayList<>();

            for (int i = 0, len = tableRooster.data.size(); i < len; i++) {
                String unitname = RosterChecks.multilineToOptions((String) tableRooster.data.get(i).unitName);
                if (RosterChecks.canModelBeGeneral(unitname, xml)) {
                    String options = RosterChecks.multilineToOptions((String) tableRooster.data.get(i).unitOptions);
                    int Ld = Integer.parseInt(xml.getProfileValue(unitname, xml.profileDescription.profileInfo.get(xml.profileDescription.getLdNo()).getName(), xml.getProfileForUnit(unitname, tableRooster.data.get(i).unitOptions).get(0), tableRooster.data.get(i).unitOptions));
                    GeneralEntry ge = new GeneralEntry();
                    ge.unitName = unitname;
                    ge.Ld = Ld;
                    ge.isGeneral = RosterChecks.isModelGeneral(options);
                    possibleGenerals.add(ge);
                }
            }

            GeneralEntry actGeneral = getActualGeneral(possibleGenerals);
            List<GeneralEntry> highestLD = getHighestLD(possibleGenerals);

            if (actGeneral.Ld < highestLD.get(0).Ld) {
                sb.append("&bull; You have not selected the character with the <b>highest LD as general</b>:<br>");
                sb.append("&rarr; <b>").append(actGeneral.unitName).append("</b> ").append(" has a lower LD then following characters: ");
                boolean first = true;
                int c = 0;
                for (GeneralEntry ge : highestLD) {
                    c++;
                    if (c == 1) {
                        sb.append("<i>").append(ge.unitName).append("</i>");
                    } else {
                        sb.append(", <i>").append(ge.unitName).append("</i>");
                    }
                }
                sb.append("<br>");
            }

            if (tableRooster.armyName != null && tableRooster.armyName.toLowerCase().equals("dwarfs")) {
                boolean onlySlaver = true;
                for (int o = 0, len = tableRooster.data.size(); o < len; o++) {
                    List<String> standardOptions = Utils.parseDescriptionForOptions(xml.getDescriptionForUnit(tableRooster.data.get(o).unitName), xml);
                    if (!standardOptions.contains("Slayer") && !standardOptions.contains("Slayers")) {
                        onlySlaver = false;
                    }
                }
                List<String> generalOptions = Utils.parseDescriptionForOptions(xml.getDescriptionForUnit(actGeneral.unitName), xml);
                if (generalOptions.contains("Slayer") && !onlySlaver) {
                    sb.append("&bull; A slayer as general is only allowed in slayer only armies.<br>");
                }
            }

        }

        return sb.toString();
    }

    /**
     * Checks each row against XML magical-option cost limits and formats violations as HTML.
     * @param tableRooster roster entries and the selected army
     * @param xml loaded army XML metadata and rule definitions
     * @return the legacy HTML error text, or an empty string when no violation is found.
     */
    public static String checkRoosterForMagicItemsCosts(RosterData tableRooster, XMLDatabase xml) {
        StringBuilder sb = new StringBuilder();

        for (int i = 0, len = tableRooster.data.size(); i < len; i++) {
            String unitname = RosterChecks.multilineToOptions(tableRooster.data.get(i).unitName);
            String options = RosterChecks.multilineToOptions(tableRooster.data.get(i).unitOptions);
            double optionCosts = 0;
            boolean magicSelected = RosterChecks.isMagicItemSelected(unitname, options, xml);

            for (String option : StringUtils.split(options, ";")) {
                String type = xml.getEquipmentTypeforUnit(unitname, option);

                boolean isMagicalOption;
                if (magicSelected) {
                    isMagicalOption = xml.checkIfOptionTypeIsMagical(StringUtils.upperCase(type), true, MAGIC_BANNER_TYPES);
                } else {
                    isMagicalOption = xml.checkIfOptionTypeIsMagical(StringUtils.upperCase(type), true);
                }

                if (isMagicalOption) {
                    double optionCost = Double.parseDouble(xml.getEquipmentCostForUnitEquipment(unitname, option));
                    optionCosts = optionCosts + optionCost;
                }
            }
            String error = RosterChecks.checkMagicOptionsCosts(unitname, options, optionCosts, xml);
            if (!error.isEmpty()) {
                sb.append("&bull; <b>").append(unitname).append("</b>: ").append(error).append("<br>");
            }
        }

        return sb.toString();
    }

    /**
     * Validates army-wide unit and mount nxid minimum/maximum counts, including points-based multipliers.
     * @param tableRooster roster entries and the selected army
     * @param xml loaded army XML metadata and rule definitions
     * @return the legacy HTML error text, or an empty string when no violation is found.
     */
    public static String checkNxIdOccurrence(RosterData tableRooster, XMLDatabase xml) {
        Hashtable hash = RosterChecks.getActualNxIDsInTable(tableRooster, xml);
        StringBuilder result = new StringBuilder();
        List<String> allUnitNxIDs = xml.getAllNxIdsUnit();
        List<String> allMountNxIDs = xml.getAllNxIdsMount();

        //calculate used roster points for min/max per points check
        float rosterPoints = 0;
        if (tableRooster.armyPoints > 0.0) {
            rosterPoints = tableRooster.armyPoints.floatValue();
        } else {
            for (int i = 0, len = tableRooster.data.size(); i < len; i++) {
                if (!tableRooster.data.get(i).unitCosts.isEmpty()) {
                    rosterPoints += Float.parseFloat(tableRooster.data.get(i).unitCosts);
                }
            }
        }

        //add unused unit nxids to list for min check
        for (String unitId : allUnitNxIDs) {
            if (!unitId.isEmpty()) {
                if (!hash.containsKey(unitId)) {
                    hash.put(unitId, (int) 0);
                }
            }
        }

        //add unused mount nxids to list for min check
        for (String mountId : allMountNxIDs) {
            if (!mountId.isEmpty()) {
                if (!hash.containsKey(mountId)) {
                    hash.put(mountId, (int) 0);
                }
            }
        }

        Enumeration<String> enumKey = hash.keys();
        while (enumKey.hasMoreElements()) {
            String nxid = enumKey.nextElement();
            int amount = (int) hash.get(nxid);

            List<String> list = xml.getNxIdUnits(nxid);
            List<String> listMounts = xml.getNxIdMounts(nxid);
            int occurrenceToCheck = 9999;
            for (String unitName : list) {
                int maxoccurrenceUnit = Integer.parseInt(xml.getNxCostMaxOccurrenceUnit(unitName));
                int minoccurrenceUnit = Integer.parseInt(xml.getNxCostMinOccurrenceUnit(unitName));
                int nxPerPointsUnit = Integer.parseInt(xml.getNxCostOccurrencePerPoints(unitName));

                float floatMulti = rosterPoints / nxPerPointsUnit;
                String tmp = Float.toString(floatMulti);
                int occurenceMultiplicator = Integer.parseInt(tmp.substring(0, tmp.indexOf(".")));

                if (rosterPoints < nxPerPointsUnit) {
                    occurenceMultiplicator = 1;
                }

                /*
                //With this code for example 1300p would use restrictions from 2000p.
                //Without this code 1300p would use restrictions for 1000p.
                if (rosterPoints > nxPerPointsUnit) {
                    occurenceMultiplicator++;
                }
                 */
                maxoccurrenceUnit = maxoccurrenceUnit * occurenceMultiplicator;
                minoccurrenceUnit = minoccurrenceUnit * occurenceMultiplicator;

                occurrenceToCheck = maxoccurrenceUnit;
                if (amount > occurrenceToCheck) {
                    result.append("&bull; Unit: Max. occurrence for <b>").append(list.toString()).append("</b> is ").append(occurrenceToCheck).append(" but ").append(amount).append(" are used.<br>");
                }
                occurrenceToCheck = minoccurrenceUnit;
                if (amount < occurrenceToCheck) {
                    result.append("&bull; Unit: Min. occurrence for <b>").append(list.toString()).append("</b> is ").append(occurrenceToCheck).append(" but ").append(amount).append(" are used.<br>");
                }
            }

            for (String unitName : listMounts) {
                int maxoccurrenceMount = Integer.parseInt(xml.getNxMaxOccurrenceMount(unitName));
                int minoccurrenceMount = Integer.parseInt(xml.getNxMinOccurrenceMount(unitName));
                int nxPerPointsMount = Integer.parseInt(xml.getNxOccurrencePerPointsMount(unitName));

                float floatMulti = rosterPoints / nxPerPointsMount;
                String tmp = Float.toString(floatMulti);
                int occurenceMultiplicator = Integer.parseInt(tmp.substring(0, tmp.indexOf(".")));

                if (rosterPoints < nxPerPointsMount) {
                    occurenceMultiplicator = 1;
                }

                /*
                if (rosterPoints > nxPerPointsMount) {
                    occurenceMultiplicator++;
                }
                */

                maxoccurrenceMount = maxoccurrenceMount * occurenceMultiplicator;
                minoccurrenceMount = minoccurrenceMount * occurenceMultiplicator;

                occurrenceToCheck = maxoccurrenceMount;
                if (amount > occurrenceToCheck) {
                    result.append("&bull; Mount: Max. occurrence for <b>").append(listMounts.toString()).append("</b> is ").append(occurrenceToCheck).append(" but ").append(amount).append(" are used.<br>");
                }
                occurrenceToCheck = minoccurrenceMount;
                if (amount < occurrenceToCheck) {
                    result.append("&bull; Mount: Min. occurrence for <b>").append(listMounts.toString()).append("</b> is ").append(occurrenceToCheck).append(" but ").append(amount).append(" are used.<br>");
                }
            }

        }

        return result.toString();
    }

    /**
     * Checks roster-wide model-count restrictions declared by the army datafile.
     * @param tableRooster roster entries and the selected army
     * @param xml loaded army XML metadata and rule definitions
     * @return the legacy HTML error text, or an empty string when no violation is found.
     */
    public static String checkForArmyModelCount(RosterData tableRooster, XMLDatabase xml) {
        Hashtable models = new Hashtable();

        StringBuilder result = new StringBuilder();

        for (Row data : tableRooster.data) {
            int modelCount = Integer.parseInt(data.unitAmount);

            if (models.get(data.unitName) != null) {
                int modelCountHash = (int) models.get(data.unitName);
                models.replace(data.unitName, modelCountHash + modelCount);
            } else {
                models.put(data.unitName, modelCount);
            }
        }

        models.keySet().stream().forEach((unit) -> {
            String unitName = (String) unit;
            int count = (int) models.get(unitName);
            int maxCount = Integer.parseInt(xml.getMaxArmyModelsForUnit(unitName));

            if ((count > maxCount)) {
                result.append("&bull; <b>").append(unitName).append("</b>: ").append(": Max.  ").append(maxCount).append(" models are allowed per army. You use ").append(count).append(" models!<br>");
            }
        });

        return result.toString();
    }

    /**
     * Runs static roster validation and concatenates the legacy HTML errors.
     * @param tableRooster roster entries and the selected army
     * @param xml loaded army XML metadata and rule definitions
     * @return the legacy HTML error text, or an empty string when no violation is found.
     */
    public static String checkRoosterForErrors(RosterData tableRooster, XMLDatabase xml) {
        return checkRosterValidation(tableRooster, xml).toHtml();
    }

    /**
     * Runs static checks and returns their messages as classified, ordered validation issues.
     * @param tableRooster roster entries and the selected army
     * @param xml loaded army XML metadata and rule definitions
     * @return runs static checks and returns their messages as classified, ordered validation issues.
     */
    public static ValidationResult checkRosterValidation(RosterData tableRooster, XMLDatabase xml) {
        StringBuilder unitErrors = new StringBuilder();
        StringBuilder datafileRuleErrors = new StringBuilder();
        StringBuilder armyErrors = new StringBuilder();
        StringBuilder sb = unitErrors;
        int missingGeneralStart = -1;
        int missingGeneralEnd = -1;

        if (xml.getCheckState("RuleBasedChecks")) {
            datafileRuleErrors.append(doRulesCheck(tableRooster, xml));
        }

        if (xml.getCheckState("CheckItemOccurence")) {
            armyErrors.append(doItemCountCheck(tableRooster, xml));
        }

        if (xml.getCheckState("ChecksEnabled")) {

            for (int i = 0, len = tableRooster.data.size(); i < len; i++) {
                String unitname = RosterChecks.multilineToOptions(tableRooster.data.get(i).unitName);
                String options = RosterChecks.multilineToOptions(tableRooster.data.get(i).unitOptions);

                if (xml.getCheckState("CheckOptionType")) {
                    Hashtable hash = new Hashtable();

                    for (String option : StringUtils.split(options, ";")) {
                        String type = xml.getEquipmentTypeforUnit(unitname, option);
                        int value;
                        if ((hash.get(type)) != null) {
                            value = (int) hash.get(type);
                            value++;
                            hash.replace(type, value);
                        } else {
                            hash.put(type, 1);
                        }
                    }

                    hash.keySet().stream().forEach((type) -> {
                        String sType = (String) type;
                        int count = (int) hash.get(type);
                        if ((count > 1) && (shouldBeCheckedOptionType(sType, xml))) {
                            String desc = xml.getItemDescription(sType);
                            if (desc.isEmpty()) {
                                desc = sType;
                            }
                            unitErrors.append("&bull; <b>").append(unitname).append("</b>: Too many options with type ").append(desc).append(" (").append(count).append(").<br>");
                        }
                    });
                }

                if (!isStandardSelected(options, xml) && needsUnitStandardBearer(unitname, xml) && isMagicalBannerSelected(options, unitname, xml)) {
                    sb.append("&bull; <b>").append(unitname).append("</b>: Magical Banner needs a Standard Bearer in unit \"").append(unitname).append("\" !<br>");
                }

                if (!isBardingAllowed(options, unitname, xml) && isBardingSelected(options)) {
                    sb.append("&bull; <b>").append(unitname).append("</b>: Barding is only allowed for a selected mount of type \"<b>Cav</b>\"!<br>");
                }

                String bsbErrors = checkBattleStandardRulesOkay(unitname, options, xml);
                if (bsbErrors.length() > 0) {
                    unitErrors.append("&bull; <b>").append(unitname).append("</b>: ").append(bsbErrors);
                }

                String oldOptions = getNonExistingOptions(options, unitname, xml);
                if (!oldOptions.isEmpty()) {
                    unitErrors.append(oldOptions);
                }

                String spellAppearanceErrors = checkSpellAppearance(options, unitname, xml);
                if (!spellAppearanceErrors.isEmpty()) {
                    unitErrors.append(spellAppearanceErrors);
                }

            }

            if (xml.getCheckState("CheckGeneral")) {
                List<String> generals = RosterChecks.countGenerals(tableRooster);
                if (generals.size() > 1) {
                    String error = "&bull; An army needs <b>only one general</b> but " + generals.size() + " generals are selected: <i>" + generals.toString() + "</i><br>";
                    if (!armyErrors.toString().contains(error)) {
                        armyErrors.append(error);
                    }
                } else if (generals.size() == 0) {
                    missingGeneralStart = armyErrors.length();
                    armyErrors.append("&bull; No general has been choosen. Your <b>army needs a general</b>!\n");
                    missingGeneralEnd = armyErrors.length();
                }

                if (generals.size() == 1) {
                    String checkGeneral = checkCorrectGeneral(tableRooster, xml);
                    if (!checkGeneral.isEmpty()) {
                        armyErrors.append(checkGeneral);
                    }
                }
            }

            List<String> lordCount = checkLordCount(tableRooster, xml);
            int maxLordCount = 1;
            if (tableRooster.armyName != null && tableRooster.armyName.toLowerCase().equals("orks and goblins")) {
                boolean containsOrcs = false;
                for (int o = 0, len = tableRooster.data.size(); o < len; o++) {
                    List<String> standardOptions = Utils.parseDescriptionForOptions(xml.getDescriptionForUnit(tableRooster.data.get(o).unitName), xml);
                    if (standardOptions.contains("Orc")) {
                        containsOrcs = true;
                    }
                }
                if (!containsOrcs) {
                    maxLordCount = 2;
                }

            }
            if (lordCount.size() > maxLordCount) {
                String error = "&bull; An army may contain <b>only " + maxLordCount + " lord character</b>: You are using " + lordCount.size() + " lords <i>" + lordCount.toString() + "</i>.<br>";
                if (!armyErrors.toString().contains(error)) {
                    armyErrors.append(error);
                }
            }

            List<String> bsbCount = checkBattleStandardCount(tableRooster, xml);
            if (bsbCount.size() > 1) {
                String error = "&bull; An army may contain <b>only one Battle Standard</b>: You are using " + bsbCount.size() + ".\n";
                if (!armyErrors.toString().contains(error)) {
                    armyErrors.append(error);
                }
            }

            List<String> doubleItems = RosterChecks.checkItemAppearances(tableRooster, xml);
            if (doubleItems.size() > 0) {
                for (int i = 0, len = doubleItems.size(); i < len; i++) {
                    if (!hasOwnOccurenceRules(doubleItems.get(i), xml)) {
                        armyErrors.append("&bull; Army: Item \"<b>").append(doubleItems.get(i)).append("</b>\" occurs more than once.\n");
                    }
                }
            }

            String costError = checkRoosterForMagicItemsCosts(tableRooster, xml);
            if (!costError.isEmpty()) {
                unitErrors.append(costError);
            }

            String nxCount = checkNxIdOccurrence(tableRooster, xml);
            if (!nxCount.isEmpty()) {
                armyErrors.append(nxCount);
            }

            String maxModels = checkForArmyModelCount(tableRooster, xml);
            if (!maxModels.isEmpty()) {
                armyErrors.append(maxModels);
            }

            String runeChecks = checkRuneCombinations(tableRooster, xml);
            if (!runeChecks.isEmpty()) {
                armyErrors.append(runeChecks);
            }

        }

        RosterValidationFormatter formatter = new RosterValidationFormatter();
        formatter.append(unitErrors.toString(), ValidationIssue.Code.OTHER);
        formatter.append(datafileRuleErrors.toString(), ValidationIssue.Code.OTHER);
        String army = armyErrors.toString();
        if (missingGeneralStart < 0) {
            formatter.append(army, ValidationIssue.Code.OTHER);
        } else {
            formatter.append(army.substring(0, missingGeneralStart), ValidationIssue.Code.OTHER);
            formatter.append(army.substring(missingGeneralStart, missingGeneralEnd), ValidationIssue.Code.MISSING_GENERAL);
            formatter.append(army.substring(missingGeneralEnd), ValidationIssue.Code.OTHER);
        }
        return formatter.result();
    }

    /**
     * Combines unit, datafile-rule and army-rule HTML fragments in their established output order.
     * @param unitErrors the unit errors
     * @param datafileRuleErrors the datafile rule errors
     * @param armyErrors the army errors
     * @return the legacy HTML validation messages, or an empty string when no violation is found.
     */
    public static String formatValidationErrors(String unitErrors, String datafileRuleErrors, String armyErrors) {
        RosterValidationFormatter formatter = new RosterValidationFormatter();
        formatter.append(unitErrors, ValidationIssue.Code.OTHER);
        formatter.append(datafileRuleErrors, ValidationIssue.Code.OTHER);
        formatter.append(armyErrors, ValidationIssue.Code.OTHER);
        return formatter.result().toHtml();
    }

    /**
     * Returns XML option groups containing the named option.
     * @param optionName option name to resolve against XML group rules
     * @param xml loaded army XML metadata and rule definitions
     * @return XML option groups containing the named option.
     */
    public static List<String> getGroupsOfOption(String optionName, XMLDatabase xml) {
        List<String> result = new ArrayList<>();

        List<Rule> rules = xml.getRulesAll();
        for (Rule rule : rules) {
            if (rule.type.toLowerCase().equals("option group") && rule.action.toLowerCase().equals("add to group")) {
                if (rule.leftTerm.toLowerCase().equals(optionName.toLowerCase())) {
                    if (!result.contains(rule.rightTerm)) {
                        result.add(rule.rightTerm);
                    }
                }
            }
        }

        return result;
    }

    /**
     * Returns group labels assigned to an option under the loaded rule set.
     * @param optionName option name to resolve against XML group rules
     * @param xml loaded army XML metadata and rule definitions
     * @return group labels assigned to an option under the loaded rule set.
     */
    public static List<String> getGroupsForOption(String optionName, XMLDatabase xml) {
        List<String> result = new ArrayList<>();

        List<Rule> rules = xml.getRulesAll();
        for (Rule rule : rules) {
            if (rule.type.toLowerCase().equals("option group")) {
                if (rule.leftTerm.toLowerCase().equals(optionName.toLowerCase())) {
                    if (!result.contains(rule.leftTerm)) {
                        result.add(rule.leftTerm);
                    }
                }
            }
        }

        if (!result.contains(optionName)) {
            result.add(optionName);
        }

        return result;
    }

    /**
     * Returns option groups applicable to the named unit.
     * @param unitName unit name as declared in the army XML
     * @param xml loaded army XML metadata and rule definitions
     * @return option groups applicable to the named unit.
     */
    public static List<String> getGroupsForUnit(String unitName, XMLDatabase xml) {
        List<String> result = new ArrayList<>();

        List<Rule> rules = xml.getRulesAll();
        for (Rule rule : rules) {
            if (rule.type.toLowerCase().equals("unit group") && rule.action.toLowerCase().equals("add to group")) {
                if (rule.leftTerm.toLowerCase().equals(unitName.toLowerCase())) {
                    if (!result.contains(rule.rightTerm)) {
                        result.add(rule.rightTerm);
                    }
                }
            }
        }

        return result;
    }

    /**
     * Tests whether an option has its own occurrence rule instead of inheriting a group rule.
     * @param optionName option name to resolve against XML group rules
     * @param xml loaded army XML metadata and rule definitions
     * @return {@code true} when an option has its own occurrence rule instead of inheriting a group rule.
     */
    public static boolean hasOwnOccurenceRules(String optionName, XMLDatabase xml) {
        boolean result = false;

        List<Rule> rules = xml.getRulesAll();
        List<String> groups = getGroupsForOption(optionName, xml);

        for (Rule rule : rules) {
            if (rule.action.toLowerCase().contains("occurrence")
                    && (groups.contains(rule.leftTerm)
                    || groups.contains(rule.rightTerm))) {
                result = true;
                break;
            }
        }

        return result;
    }

    /**
     * Counts selected unit and mount nxids in the roster for occurrence validation.
     * @param tableRooster roster entries and the selected army
     * @param xml loaded army XML metadata and rule definitions
     * @return the count of selected unit and mount nxids in the roster for occurrence validation
     */
    public static Hashtable getActualNxIDsInTable(RosterData tableRooster, XMLDatabase xml) {
        Hashtable hash = new Hashtable();

        for (int i = 0, len = tableRooster.data.size(); i < len; i++) {
            String unitname = RosterChecks.multilineToOptions(tableRooster.data.get(i).unitName);
            String options = RosterChecks.multilineToOptions(tableRooster.data.get(i).unitOptions);

            //Add Mount NXIDs
            List<Object> objList = new ArrayList<>();
            for (String option : StringUtils.split(options, ";")) {
                objList.add((Object) option);
            }
            String nxid = xml.getNxIDForUnit(unitname);
            String mount = Utils.getMountFromOptions(unitname, objList, xml);
            if (!mount.isEmpty()) {
                String mountNxId = xml.getNxIDForMount(mount);
                if (!mountNxId.isEmpty()) {
                    if (hash.get(mountNxId) != null) {
                        int amount = (int) hash.get(mountNxId);
                        hash.remove(mountNxId);
                        amount++;
                        hash.put(mountNxId, amount);
                    } else {
                        int amount = 1;
                        hash.put(mountNxId, amount);
                    }
                }

            }

            //NxIDs of normal units
            if (hash.get(nxid) != null) {
                int amount = (int) hash.get(nxid);
                hash.remove(nxid);
                amount++;
                hash.put(nxid, amount);
            } else {
                int amount = 1;
                hash.put(nxid, amount);
            }
        }

        return hash;
    }

    /**
     * Finds and validates the selected mount, returning its nxid for roster calculations.
     * @param unitName unit name as declared in the army XML
     * @param options selected options in semicolon-delimited roster form
     * @param xml loaded army XML metadata and rule definitions
     * @return the selected mount nxid, or an empty string when no valid mount is selected.
     */
    public static String checkAndGetMountNxID(String unitName, List<Object> options, XMLDatabase xml) {
        String usedMount = Utils.getMountFromOptions(unitName, options, xml);
        String mountID = "";

        if (RosterChecks.isTypeMount(xml.getEquipmentTypeforUnit(unitName, usedMount))) {
            mountID = xml.getNxIDForMount(usedMount);
        }

        return mountID;
    }

    /**
     * Recomputes each row amount, options, detailed category costs and total cost from XML and rules.
     * @param tableRooster roster entries and the selected army
     * @param xml loaded army XML metadata and rule definitions
     */
    public static void recalculateRooster(RosterData tableRooster, XMLDatabase xml) {
        Hashtable hash = RosterChecks.getActualNxIDsInTable(tableRooster, xml);

        for (int i = 0, len = tableRooster.data.size(); i < len; i++) {
            String unitname = RosterChecks.multilineToOptions((String) tableRooster.data.get(i).unitName);
            String amount = RosterChecks.multilineToOptions((String) tableRooster.data.get(i).unitAmount);
            String options = RosterChecks.multilineToOptions((String) tableRooster.data.get(i).unitOptions);

            Double costs = 0.0;
            Double mountNxCosts = 0.0;
            Double mountCosts = 0.0;
            String mountCostCategory = "";

            List<Object> objList = new ArrayList<>();
            for (String option : StringUtils.split(options, ";")) {
                objList.add((Object) option);
            }
            String mountID = checkAndGetMountNxID(unitname, objList, xml);
            if (!mountID.isEmpty()) {
                int mNx = 1;
                try {
                    mNx = (int) hash.get(mountID);
                } catch (Exception xxx) {
                }
                String mountName = Utils.getMountFromOptions(unitname, objList, xml);

                boolean useMountCostCategory = Boolean.valueOf(xml.getUseMountCostCategory(mountName));
                if (useMountCostCategory) {
                    mountCostCategory = xml.getMountCostCategory(mountName);
                }

                String mNxCosts = xml.getNxCostForMount(mountName);
                mountNxCosts = mNx * Double.parseDouble(mNxCosts);
            }

            String mountName = Utils.getMountFromOptions(unitname, objList, xml);

            for (String option : StringUtils.split(options, ";")) {
                if (!option.isEmpty()) {
                    boolean doesItemExist = doesOptionExist(option, unitname, xml);
                    if (!doesItemExist) {
                        tableRooster.data.get(i).unitOptions = StringUtils.replace(tableRooster.data.get(i).unitOptions, option + ";", "");
                    } else {
                        String actCost = xml.getEquipmentCostForUnitEquipment(unitname, option);
                        if (actCost.isEmpty()) {
                            actCost = "0.0";
                        }

                        Boolean perModel = xml.isEquipmentCostPerModel(unitname, option);
                        actCost = StringUtils.replace(actCost, ",", ".");
                        if (perModel) {
                            if (StringUtils.lowerCase(option).equals(mountName.toLowerCase()) && (!mountCostCategory.isEmpty())) {
                                mountCosts = mountCosts + (Double.parseDouble(actCost) * Double.parseDouble(amount));
                            } else {
                                costs = costs + (Double.parseDouble(actCost) * Double.parseDouble(amount));
                            }
                        } else {
                            if (StringUtils.lowerCase(option).equals(mountName.toLowerCase()) && (!mountCostCategory.isEmpty())) {
                                mountCosts = mountCosts + Double.parseDouble(actCost);
                            } else {
                                costs = costs + Double.parseDouble(actCost);
                            }
                        }
                    }
                }
            }

            String nxmount = "1";
            try {
                String nxid = xml.getNxIDForUnit(unitname);
                nxmount = String.valueOf(((int) hash.get(nxid)));
            } catch (Exception e) {

            }
            double calc = Double.parseDouble(xml.getBasicCostsFromCount(unitname, amount, nxmount));
            costs = costs + calc + mountCosts + mountNxCosts;
            tableRooster.data.get(i).unitCosts = String.valueOf(costs);
            List<DetailCost> detailCosts = new ArrayList<>();

            DetailCost unitCosts = new DetailCost();
            unitCosts.setCategory(xml.getCategoryForUnit(unitname));
            if (!mountCostCategory.isEmpty()) {
                unitCosts.setCosts(Double.toString(costs - mountCosts - mountNxCosts));
            } else {
                unitCosts.setCosts(Double.toString(costs));
            }
            detailCosts.add(unitCosts);

            if (!mountCostCategory.isEmpty()) {
                DetailCost unitCategory = new DetailCost();
                unitCategory.setCategory(mountCostCategory);
                unitCategory.setCosts(Double.toString(mountCosts + mountNxCosts));
                detailCosts.add(unitCategory);
            }

            tableRooster.data.get(i).detailCosts = detailCosts;
        }
    }

    /**
     * Selects rules whose type and scope match the requested values, ignoring case.
     * @param rules XML-derived rules to evaluate
     * @param type rule selector or XML equipment type
     * @param scope rule scope declared in XML
     * @return selects rules whose type and scope match the requested values, ignoring case.
     */
    public static List<Rule> getRulesByType(List<Rule> rules, String type, String scope) {
        List<Rule> rulesFiltered = new ArrayList<>();

        for (Rule rule : rules) {
            if (rule.type.toLowerCase().equals(type.toLowerCase())
                    && rule.scope.toLowerCase().equals(scope.toLowerCase())) {
                rulesFiltered.add(rule);
            }
        }

        return rulesFiltered;
    }

    /**
     * Returns the named rule from the supplied list, or null when absent.
     * @param rules XML-derived rules to evaluate
     * @param ruleName the rule name
     * @return the named rule from the supplied list, or null when absent.
     */
    private static Rule getRuleFromList(List<Rule> rules, String ruleName) {
        for (Rule rule : rules) {
            if (rule.name.equals(ruleName)) {
                return rule;
            }
        }

        return null;
    }

    /**
     * Filters rules by type, left term, action and optional unit applicability.
     * @param rules XML-derived rules to evaluate
     * @param type rule selector or XML equipment type
     * @param leftTerm rule left-term selector
     * @param action rule action declared in XML
     * @param unitName unit name as declared in the army XML
     * @return filters rules by type, left term, action and optional unit applicability.
     */
    private static List<Rule> getFilteredRules(List<Rule> rules, String type, String leftTerm, String action, String unitName) {
        List<Rule> result = new ArrayList<>();

        for (Rule rule : rules) {
            if (rule.type.equals(type)
                    && rule.leftTerm.equals(leftTerm)
                    && rule.action.equals(action)) {

                if (rule.unit.isEmpty()) {
                    result.add(rule);
                } else if (rule.unit.equals(unitName)) {
                    result.add(rule);
                }
            }
        }

        return result;
    }

    /**
     * Formats rule fields as readable text for diagnostics and rule-display consumers.
     * @param rules XML-derived rules to evaluate
     * @return readable text representing the supplied rule definitions.
     */
    public static String allRulesToText(List<Rule> rules) {
        StringBuilder sb = new StringBuilder();
        for (Rule rule : rules) {
            sb.append(rule.name).append(";");
            sb.append(rule.leftTerm).append(";");
            sb.append(rule.action).append(";");
            sb.append(rule.onlyForOption).append(";");
            sb.append(rule.rightTerm).append(";");
            sb.append(rule.scope).append(";");
            sb.append(rule.type).append(";");
            sb.append(rule.unit).append(";");
            sb.append("\n");
        }

        return sb.toString();
    }

    /**
     * Returns rules that change costs for the unit, including rules with no unit restriction.
     * @param rules XML-derived rules to evaluate
     * @param unitName unit name as declared in the army XML
     * @return the cost-changing rules applicable to the unit.
     */
    private static List<Rule> getCostRules(List<Rule> rules, String unitName) {
        List<Rule> result = new ArrayList<>();
        String type = "Option Name";
        String action = "chg max magic pts to";

        for (Rule rule : rules) {
            if (rule.type.equals(type)
                    && rule.action.equals(action)) {

                if (rule.unit.isEmpty()) {
                    result.add(rule);
                } else if (rule.unit.equals(unitName)) {
                    result.add(rule);
                }
            }
        }

        return result;
    }

    /**
     * Selects the minimum-occurrence rule from a filtered rule list.
     * @param rules XML-derived rules to evaluate
     * @return the minimum-occurrence rule, or null when none is present.
     */
    private static Rule getMinRule(List<Rule> rules) {
        Rule result = null;

        for (Rule rule : rules) {
            if (result == null) {
                result = rule;
            }

            if (Integer.parseInt(rule.rightTerm) < Integer.parseInt(result.rightTerm)) {
                result = rule;
            }
        }

        return result;
    }

    /**
     * Selects the maximum-occurrence rule from a filtered rule list.
     * @param rules XML-derived rules to evaluate
     * @return the maximum-occurrence rule, or null when none is present.
     */
    private static Rule getMaxRule(List<Rule> rules) {
        Rule result = null;

        for (Rule rule : rules) {
            if (result == null) {
                result = rule;
            }

            if (Integer.parseInt(rule.rightTerm) > Integer.parseInt(result.rightTerm)) {
                result = rule;
            }
        }

        return result;
    }

    /**
     * Combines applicable unit and roster rules into the compact rule list used by interactive validation.
     * @param rules XML-derived rules to evaluate
     * @param unitName unit name as declared in the army XML
     * @return the combined applicable unit and roster rules into the compact rule list used by interactive validation
     */
    public static List<Rule> summarizeRulesForUnit(List<Rule> rules, String unitName) {
        List<String> rulesToUse = new ArrayList<>();
        List<Rule> filteredRules = new ArrayList<>();
        List<Rule> ignoreRules = new ArrayList<>();

        for (Rule rule : rules) {
            if (rule.unit.isEmpty() || rule.unit.equals(unitName)) {
                String useRule = rule.name;

                if (rule.action.toLowerCase().equals("min occurrence") || rule.action.toLowerCase().equals("max occurrence")) {
                    for (Rule singleRule : rules) {
                        if (singleRule.type == rule.type
                                && singleRule.leftTerm == rule.leftTerm
                                && singleRule.action == rule.action
                                && (singleRule.unit.isEmpty() || singleRule.unit.equals(unitName))) {
                            if (rule.action.toLowerCase().equals("min occurrence")) {
                                if (Integer.parseInt(rule.rightTerm) >= Integer.parseInt(singleRule.rightTerm)) {
                                    Rule maxRule = getMaxRule(getFilteredRules(rules, singleRule.type, singleRule.leftTerm, "max occurrence", unitName));
                                    Rule minMaxRule = getMaxRule(getFilteredRules(rules, singleRule.type, singleRule.leftTerm, "min occurrence", unitName));
                                    if (maxRule != null && Integer.parseInt(singleRule.rightTerm) > Integer.parseInt(maxRule.rightTerm)) {
                                        ignoreRules.add(maxRule);
                                    }
                                    if (minMaxRule != null && Integer.parseInt(singleRule.rightTerm) > Integer.parseInt(minMaxRule.rightTerm)) {
                                        ignoreRules.add(singleRule);
                                    }
                                    useRule = singleRule.name;
                                }

                            } else if (rule.action.toLowerCase().equals("max occurrence")) {
                                if (Integer.parseInt(rule.rightTerm) <= Integer.parseInt(singleRule.rightTerm)) {
                                    Rule minRule = getMinRule(getFilteredRules(rules, singleRule.type, singleRule.leftTerm, "min occurrence", unitName));
                                    Rule maxMinRule = getMaxRule(getFilteredRules(rules, singleRule.type, singleRule.leftTerm, "max occurrence", unitName));
                                    if (minRule != null && Integer.parseInt(singleRule.rightTerm) < Integer.parseInt(minRule.rightTerm)) {
                                        ignoreRules.add(minRule);
                                    }
                                    if (maxMinRule != null && Integer.parseInt(singleRule.rightTerm) < Integer.parseInt(maxMinRule.rightTerm)) {
                                        ignoreRules.add(singleRule);
                                    }
                                    useRule = singleRule.name;
                                }
                            }
                        }
                    }

                }

                if (!rulesToUse.contains(useRule)) {
                    if (getRuleFromList(ignoreRules, useRule) == null) {
                        rulesToUse.add(useRule);
                    }
                }
            }

        }

        for (String ruleName : rulesToUse) {
            filteredRules.add(getRuleFromList(rules, ruleName));
        }

        return filteredRules;
    }

    /**
     * Checks option-name rules per unit and records minimum ranges separately for live-check consumers.
     * @param entries normalized option lookup entries for roster rows
     * @param tableRooster roster entries and the selected army
     * @param rules XML-derived rules to evaluate
     * @param allRules all applicable rules, including roster-scoped rules
     * @param xml loaded army XML metadata and rule definitions
     * @param isLiveCheck whether minimum rules should be recorded as live-check advisories
     * @param liveRules preloaded live-check rule index and option-group data
     * @param minimumRanges mutable ranges in which minimum occurrence messages are advisory
     * @return the legacy HTML validation messages, or an empty string when no violation is found.
     */
    private static String checkRulesOptionNameUnit(List<Entry> entries, RosterData tableRooster, List<Rule> rules, List<Rule> allRules, XMLDatabase xml, boolean isLiveCheck, LiveCheckRules liveRules, List<int[]> minimumRanges) {
        StringBuilder sb = new StringBuilder();
        Map<String, List<Rule>> summarizedRulesByUnit = new HashMap<>();
        for (int i = 0, len = tableRooster.data.size(); i < len; i++) {
            String unitName = entries.get(i).unitName;
            String options = entries.get(i).options;
            String optionsOriginal = entries.get(i).optionsOriginal;
            Double magicCosts = entries.get(i).magicCosts;
            List<String> optionsList = entries.get(i).optionsList;

            List<Rule> unitRules = liveRules == null
                    ? summarizedRulesByUnit.computeIfAbsent(unitName, name -> summarizeRulesForUnit(rules, name))
                    : liveRules.getSummarizedRulesForUnit(rules, unitName);

            for (String option : StringUtils.split(options, ";")) {
                for (int o = 0, len2 = unitRules.size(); o < len2; o++) {

                    //Do not check if it is a live check and option for ignore on live check is set in datafile
                    if (unitRules.get(o).checkAfterAdding.toLowerCase().equals("true") && isLiveCheck) {
                    } else {
                        if (findSubString(option, unitRules.get(o).leftTerm, false) && (unitRules.get(o).unit.isEmpty() || (!unitRules.get(o).unit.isEmpty() && unitName.equals(unitRules.get(o).unit)))) {
                            switch (unitRules.get(o).action) {
                                case "min occurrence": {
                                    if (options.split(unitRules.get(o).leftTerm).length - 1 < Integer.parseInt(unitRules.get(o).rightTerm)) {
                                        StringBuilder part = new StringBuilder();
                                        part.append("&bull; <b>").append(unitName).append("</b>: Option <b>").append(unitRules.get(o).leftTerm).append("</b> has min occurrence ").append(unitRules.get(o).rightTerm).append("<br>");
                                        if (!sb.toString().contains(part.toString())) {
                                            int start = sb.length();
                                            sb.append(part.toString());
                                            if (minimumRanges != null) {
                                                minimumRanges.add(new int[]{start, sb.length()});
                                            }
                                        }

                                    }
                                    break;
                                }
                                case "max occurrence": {
                                    if (options.split(unitRules.get(o).leftTerm).length - 1 > Integer.parseInt(unitRules.get(o).rightTerm)) {
                                        StringBuilder part = new StringBuilder();
                                        part.append("&bull; <b>").append(unitName).append("</b>: Option <b>").append(unitRules.get(o).leftTerm).append("</b> has max occurrence ").append(unitRules.get(o).rightTerm).append("<br>");
                                        if (!sb.toString().contains(part.toString())) {
                                            sb.append(part.toString());
                                        }

                                    }
                                    break;
                                }
                                case "needs": {
                                    if (!findSubStringInOptionList(optionsList, unitRules.get(o).rightTerm, true) && !findSubString(unitName, unitRules.get(o).rightTerm, true)) {
                                        StringBuilder part = new StringBuilder();
                                        part.append("&bull; <b>").append(unitName).append("</b>: Option <b>").append(removeSearchChar(unitRules.get(o).leftTerm)).append("</b> needs <b>").append(removeSearchChar(unitRules.get(o).rightTerm)).append("</b><br>");
                                        if (!sb.toString().contains(part.toString())) {
                                            sb.append(part.toString());
                                        }

                                    }
                                    break;
                                }
                                case "forbidden on": {
                                    if (findSubStringInOptionList(optionsList, unitRules.get(o).rightTerm, true) || findSubString(unitName, unitRules.get(o).rightTerm, true)) {
                                        StringBuilder part = new StringBuilder();
                                        part.append("&bull; <b>").append(unitName).append("</b>: Option <b>").append(removeSearchChar(unitRules.get(o).leftTerm)).append("</b> is forbidden on ").append(removeSearchChar(unitRules.get(o).rightTerm)).append("<br>");
                                        if (!sb.toString().contains(part.toString())) {
                                            sb.append(part.toString());
                                        }

                                    }
                                    break;
                                }

                                case "chg max models to": {
                                    int modelsInUnit = Integer.parseInt(tableRooster.data.get(i).unitAmount);
                                    int maxModels = Integer.parseInt(unitRules.get(o).rightTerm);
                                    if (modelsInUnit > maxModels) {
                                        StringBuilder part = new StringBuilder();
                                        part.append("&bull; <b>").append(unitName).append("</b>: Option <b>").append(unitRules.get(o).leftTerm).append("</b> changes max. models to ").append(maxModels).append(" but unit has ").append(modelsInUnit).append(" models!").append("<br>");
                                        if (!sb.toString().contains(part.toString())) {
                                            sb.append(part.toString());
                                        }
                                    }
                                    break;
                                }
                            }
                        }
                    }
                }
            }
        }
        return sb.toString();
    }

    /**
     * Counts occurrences of a unit/option combination in the roster.
     * @param unitName unit name as declared in the army XML
     * @param option option name to match or count
     * @param tableRooster roster entries and the selected army
     * @param xml loaded army XML metadata and rule definitions
     * @return the count of occurrences of a unit/option combination in the roster
     */
    private static int countUnit(String unitName, String option, RosterData tableRooster, XMLDatabase xml) {
        int result = 0;
        List<String> optionsOfGroups = getItemsOfOptionGroup(xml.getRulesAll(), option);
        boolean withOption = !option.isEmpty();
        for (int i = 0, len = tableRooster.data.size(); i < len; i++) {
            if (tableRooster.data.get(i).unitName.equals(unitName) && !withOption) {
                result++;
            } else if (tableRooster.data.get(i).unitName.equals(unitName) && tableRooster.data.get(i).unitOptions.toLowerCase().contains(StringUtils.lowerCase(option))) {
                result++;
            } else if (tableRooster.data.get(i).unitName.equals(unitName)) {
                for (int o = 0, len2 = optionsOfGroups.size(); o < len2; o++) {
                    if (tableRooster.data.get(i).unitOptions.toLowerCase().contains(optionsOfGroups.get(o).toLowerCase())) {
                        result++;
                        break;
                    }
                }
            }
        }

        return result;
    }

    /**
     * Counts models of the specified unit that satisfy the requested option condition.
     * @param tableRooster roster entries and the selected army
     * @param unitName unit name as declared in the army XML
     * @param option option name to match or count
     * @return the count of models of the specified unit that satisfy the requested option condition
     */
    private static int getModelCount(RosterData tableRooster, String unitName, String option) {
        int modelCount = 0;

        for (int i = 0, len = tableRooster.data.size(); i < len; i++) {
            Row unit = tableRooster.data.get(i);
            if (unit.unitName.toLowerCase().equals(unitName.toLowerCase())) {
                if (option.isEmpty()) {
                    modelCount += Integer.parseInt(unit.unitAmount);
                } else {
                    if (unit.unitOptions.toLowerCase().contains(StringUtils.lowerCase(option))) {
                        modelCount += Integer.parseInt(unit.unitAmount);
                    }
                }
            }
        }

        return modelCount;
    }

    /**
     * Checks roster-scoped option-name rules against aggregate selected options.
     * @param tableRooster roster entries and the selected army
     * @param rules XML-derived rules to evaluate
     * @param allRules all applicable rules, including roster-scoped rules
     * @param xml loaded army XML metadata and rule definitions
     * @return the legacy HTML validation messages, or an empty string when no violation is found.
     */
    private static String checkRulesOptionNameRoster(RosterData tableRooster, List<Rule> rules, List<Rule> allRules, XMLDatabase xml) {
        class Infos {

            int count = 0;
            String optionCategory = "";
            List<String> units = new ArrayList<>();
        }

        StringBuilder sb = new StringBuilder();

        Hashtable hash = new Hashtable();
        Hashtable modelCount = new Hashtable();
        List<String> unitList = new ArrayList<>();
        List<String> rosterOptionList = new ArrayList<>();
        Hashtable unitOptions = new Hashtable();
        String allOptions = "";

        double completeCosts = 0.0;
        if (tableRooster.armyPoints > 0.0) {
            completeCosts = tableRooster.armyPoints;
        } else {
            try {
                completeCosts = Double.valueOf(Utils.getCompleteCosts(tableRooster, xml));
            } catch (Exception e) {
                completeCosts = 0.0;
            }
        }

        for (int i = 0, len = tableRooster.data.size(); i < len; i++) {
            String options = tableRooster.data.get(i).unitType + ";" + RosterChecks.multilineToOptions((String) tableRooster.data.get(i).unitOptions);
            String unitName = tableRooster.data.get(i).unitName;
            String mount = Utils.getMountFromOptionsList(unitName, optionsToList(options), xml);
            unitList.add(unitName);

            if (unitOptions.get(unitName) != null) {
                String uOptions = (String) unitOptions.get(unitName);
                uOptions = uOptions += options + ";";
                unitOptions.replace(unitName, uOptions);
            } else {
                unitOptions.put(unitName, options);
            }

            if (modelCount.get(unitName) == null) {
                modelCount.put(unitName, Integer.parseInt(tableRooster.data.get(i).unitAmount));
            } else {
                int cnt = (int) modelCount.get(unitName);
                cnt = cnt + Integer.parseInt(tableRooster.data.get(i).unitAmount);
                modelCount.replace(unitName, cnt);
            }

            List<String> descOptions = Utils.parseDescriptionForOptions(xml.getDescriptionForUnit(unitName), xml);
            for (int desc = 0, len2 = descOptions.size(); desc < len2; desc++) {
                options += descOptions.get(desc) + ";";
            }

            if (!mount.isEmpty()) {
                List<String> mountOptions = Utils.parseDescriptionForOptions(xml.getDescriptionForMount(mount), xml);
                for (int desc = 0, len2 = mountOptions.size(); desc < len2; desc++) {
                    options += mountOptions.get(desc) + ";";
                }
            }

            for (String option : StringUtils.split(options, ";")) {
                if (hash.get(option) == null) {
                    Infos info = new Infos();
                    info.count++;
                    info.units.add(unitName);
                    info.optionCategory = xml.getEquipmentTypeforUnit(unitName, option);
                    hash.put(option, info);
                    rosterOptionList.add(option);
                    List<String> groups = getGroupsOfOption(option, xml);
                    for (int grp = 0, len2 = groups.size(); grp < len2; grp++) {
                        if (!rosterOptionList.contains(groups.get(grp))) {
                            rosterOptionList.add(groups.get(grp));
                        }
                    }

                } else {
                    Infos info = (Infos) hash.get(option);
                    info.count++;
                    if (!info.units.contains(unitName)) {
                        info.units.add(unitName);
                    }
                    hash.replace(option, info);
                }
            }

            allOptions += options;
        }

        List<String> groups = getOptionGroups(allRules, allOptions);
        List<String> groupNames = getAllGroupNames(allRules);
        Map<String, Integer> optionGroupTypeCount = getOptionGroupTypeCount(allRules, allOptions);

        for (int i = 0, len2 = groups.size(); i < len2; i++) {
            Infos info = new Infos();
            info.count = optionGroupTypeCount.get(groups.get(i));
            info.units.add(groups.get(i));
            info.optionCategory = "#groupscount";
            hash.put(groups.get(i), info);
        }

        for (int i = 0, len = rules.size(); i < len; i++) {
            switch (rules.get(i).action) {
                case "min occurrence": {
                    Infos info = (Infos) hash.get(rules.get(i).leftTerm);
                    if (info == null || info.count < Integer.parseInt(rules.get(i).rightTerm)) {
                        StringBuilder part = new StringBuilder();
                        String optionString = "Option";
                        if (groupNames.contains(rules.get(i).leftTerm)) {
                            optionString = "Group";
                        }
                        part.append("&bull; <b>").append("Roster</b>: ").append(optionString).append(" <b>").append(rules.get(i).leftTerm).append("</b> has min occurrence ").append(rules.get(i).rightTerm).append("<br>");
                        if (!sb.toString().contains(part.toString())) {
                            sb.append(part.toString());
                        }
                    }
                    break;
                }
                case "max occurrence": {
                    Infos info = (Infos) hash.get(rules.get(i).leftTerm);
                    if (info != null && info.count > Integer.parseInt(rules.get(i).rightTerm)) {
                        StringBuilder part = new StringBuilder();
                        String optionString = "Option";
                        if (groupNames.contains(rules.get(i).leftTerm)) {
                            optionString = "Group";
                        }
                        part.append("&bull; <b>").append("Roster</b>: ").append(optionString).append(" <b>").append(rules.get(i).leftTerm).append("</b> has max occurrence ").append(rules.get(i).rightTerm).append("<br>");
                        if (!sb.toString().contains(part.toString())) {
                            sb.append(part.toString());
                        }
                    }
                    break;
                }
                case "needs": {
                    Infos infoLeft = (Infos) hash.get(rules.get(i).leftTerm);
                    Infos infoRight = (Infos) hash.get(rules.get(i).rightTerm);
                    if (infoLeft != null) {
                        if (infoRight == null) {
                            boolean found = false;
                            for (int u = 0, len2 = tableRooster.data.size(); u < len2; u++) {
                                if (rules.get(i).rightTerm.equals(tableRooster.data.get(u).unitName)) {
                                    found = true;
                                    break;
                                }
                            }
                            if (!found) {
                                StringBuilder part = new StringBuilder();
                                part.append("&bull; <b>").append("Roster</b>: Option <b>").append(rules.get(i).leftTerm).append("</b> needs <b>").append(rules.get(i).rightTerm).append("</b><br>");
                                if (!sb.toString().contains(part.toString())) {
                                    sb.append(part.toString());
                                }
                            }
                        } else {
                        }
                    }
                    break;
                }
                case "chg max unit occur.": {
                    int maxOccurance = 0;
                    int occurance = 0;
                    boolean ruleActive = false;
                    String onlyForOption = "";
                    for (int u = 0, len2 = tableRooster.data.size(); u < len2; u++) {
                        Row unit = tableRooster.data.get(u);
                        List<String> unitNames = xml.getAllUnitNames();
                        if (unit.unitName.equals(rules.get(i).unit)) {
                            if (rosterOptionList.contains(rules.get(i).leftTerm)) {
                                maxOccurance = Integer.parseInt(rules.get(i).rightTerm);

                                if (!rules.get(i).perPoints.isEmpty() && !rules.get(i).perPoints.equals("0") && !rules.get(i).perPoints.equals("0.0")) {
                                    int perPointsUnit = Integer.parseInt(rules.get(i).perPoints);
                                    float floatMulti = (float) (completeCosts / perPointsUnit);
                                    String tmp = Float.toString(floatMulti);
                                    int occurenceMultiplicator = Integer.parseInt(tmp.substring(0, tmp.indexOf(".")));

                                    if (completeCosts < perPointsUnit) {
                                        occurenceMultiplicator = 1;
                                    }
                                    /*
                                    if (completeCosts > perPointsUnit) {
                                        occurenceMultiplicator++;
                                    }
                                    */
                                    maxOccurance = maxOccurance * occurenceMultiplicator;
                                }

                                if (Boolean.parseBoolean(rules.get(i).onlyForOption)) {
                                    occurance = countUnit(rules.get(i).unit, rules.get(i).leftTerm, tableRooster, xml);
                                    onlyForOption = "(<i>with option " + rules.get(i).leftTerm + "</i>) ";
                                } else {
                                    occurance = countUnit(rules.get(i).unit, "", tableRooster, xml);
                                }
                                ruleActive = true;
                                break;
                            }
                        }
                    }
                    if (ruleActive && (occurance > maxOccurance)) {
                        StringBuilder part = new StringBuilder();
                        part.append("&bull; <b>").append(rules.get(i).unit).append("</b>: Roster-Option <b>").append(rules.get(i).leftTerm).append("</b> changes max. unit occurance to ").append(maxOccurance).append(" but unit ").append(onlyForOption).append("occurs ").append(occurance).append(" times!").append("<br>");
                        if (!sb.toString().contains(part.toString())) {
                            sb.append(part.toString());
                        }
                    }
                    break;
                }
                case "chg max army models": {
                    Rule rule = rules.get(i);
                    if (unitOptions.get(rule.unit) != null
                            && optionsToList((String) unitOptions.get(rule.unit)).contains(rule.leftTerm)) {
                        int modelCnt = 0;
                        int maxCnt = Integer.parseInt(rule.rightTerm);
                        try {
                            modelCnt = (int) modelCount.get(rule.unit);
                        } catch (Exception e) {
                        }

                        String onlyForOption = "";
                        if (!rule.onlyForOption.isEmpty()) {
                            modelCnt = getModelCount(tableRooster, rule.unit, rules.get(i).leftTerm);
                            onlyForOption = "(<i>with " + rules.get(i).leftTerm + ")</i> ";
                        }

                        if (modelCnt > maxCnt) {
                            StringBuilder part = new StringBuilder();
                            part.append("&bull; <b>").append(rules.get(i).unit).append("</b>: Option <b>").append(rules.get(i).leftTerm).append("</b> changes max army models ").append(onlyForOption).append("to ").append(maxCnt).append(" but ").append(modelCnt).append(" are in use!").append("<br>");
                            if (!sb.toString().contains(part.toString())) {
                                sb.append(part.toString());
                            }
                        }
                    }
                    break;
                }
                case "forbidden on": {
                    Rule rule = rules.get(i);
                    if (rosterOptionList.contains(rule.leftTerm) && rosterOptionList.contains(rule.rightTerm)) {
                        Infos infoLeft = (Infos) hash.get(rules.get(i).leftTerm);
                        Infos infoRight = (Infos) hash.get(rules.get(i).rightTerm);
                        StringBuilder part = new StringBuilder();
                        part.append("&bull; <b>Roster:</b> ").append("Option <b>").append(rule.leftTerm).append("</b> is forbidden if option <b>").append(rule.rightTerm).append("</b> existis in roster.<br>");
                        part.append("&rarr; <b>").append(rule.leftTerm).append("</b> is used by: ").append(infoLeft.units.toString()).append(".<br>");
                        part.append("&rarr; <b>").append(rule.rightTerm).append("</b> is used by: ").append(infoRight.units.toString()).append(".<br>");
                        if (!sb.toString().contains(part.toString())) {
                            sb.append(part.toString());
                        }
                    }
                    break;
                }
                case "needs attachment": {
                    Rule rule = rules.get(i);

                    for (int u = 0, len2 = tableRooster.data.size(); u < len2; u++) {
                        if (findSubStringInOptionList(tableRooster.data.get(u).unitOptions, rule.leftTerm, false)) {
                            String id = tableRooster.data.get(u).id;
                            Boolean hasAttachments = false;
                            for (int r = 0, len3 = tableRooster.data.size(); r < len3; r++) {
                                if (tableRooster.data.get(r).respId != null && tableRooster.data.get(r).respId.equals(id) && findSubString(tableRooster.data.get(r).unitName, rule.rightTerm, true)) {
                                    hasAttachments = true;
                                }
                            }

                            if (!hasAttachments) {
                                StringBuilder part = new StringBuilder();
                                part.append("&bull; <b>").append(tableRooster.data.get(u).unitName).append("</b>: Option <b>").append(rule.leftTerm).append("</b> causes <b>").append(tableRooster.data.get(u).unitName).append("</b> to require an attachment: ").append(formatRuleTerm(rule.rightTerm)).append(".").append("<br>");
                                if (!sb.toString().contains(part.toString())) {
                                    sb.append(part.toString());
                                }
                            }
                        }

                    }
                    break;
                }

            }
        }

        return sb.toString();
    }

    /**
     * Writes rule definitions to standard output for diagnostics.
     * @param rules XML-derived rules to evaluate
     */
    public static void printRules(List<Rule> rules) {
        for (int i = 0, len = rules.size(); i < len; i++) {
            Rule rule = rules.get(i);
            System.out.println(rule.name + "/" + rule.type + "/" + rule.leftTerm + "/" + rule.action + "/" + rule.rightTerm + "/" + rule.scope + "/" + rule.unit);
        }
    }

    /**
     * Sums costs of selected options of one XML equipment type.
     * @param unitName unit name as declared in the army XML
     * @param options selected options in semicolon-delimited roster form
     * @param optionType XML equipment option type
     * @param xml loaded army XML metadata and rule definitions
     * @return the sum of costs of selected options of one XML equipment type
     */
    private static double getOptionTypeCosts(String unitName, String options, String optionType, XMLDatabase xml) {
        double costs = 0.0;

        for (String option : StringUtils.split(options, ";")) {
            String type = xml.getEquipmentTypeforUnit(unitName, option);
            if (type.toLowerCase().equals(optionType.toLowerCase())) {
                String optionCost = xml.getEquipmentCostForUnitEquipment(unitName, option);
                costs = costs + Double.parseDouble(optionCost);
            }
        }

        return costs;
    }

    /**
     * Checks option-type rules per unit and records advisory minimum ranges for live validation.
     * @param entries normalized option lookup entries for roster rows
     * @param tableRooster roster entries and the selected army
     * @param rules XML-derived rules to evaluate
     * @param xml loaded army XML metadata and rule definitions
     * @param liveRules preloaded live-check rule index and option-group data
     * @param minimumRanges mutable ranges in which minimum occurrence messages are advisory
     * @return the legacy HTML validation messages, or an empty string when no violation is found.
     */
    private static String checkRulesOptionTypeUnit(List<Entry> entries, RosterData tableRooster, List<Rule> rules, XMLDatabase xml, LiveCheckRules liveRules, List<int[]> minimumRanges) {
        StringBuilder sb = new StringBuilder();
        Map<String, List<Rule>> summarizedRulesByUnit = new HashMap<>();

        for (int i = 0, len = tableRooster.data.size(); i < len; i++) {
            String unitName = entries.get(i).unitName;
            String options = entries.get(i).options;
            String optionsOriginal = entries.get(i).optionsOriginal;
            Double magicCosts = entries.get(i).magicCosts;
            List<String> optionsList = entries.get(i).optionsList;
            List<Rule> unitRules = liveRules == null
                    ? summarizedRulesByUnit.computeIfAbsent(unitName, name -> summarizeRulesForUnit(rules, name))
                    : liveRules.getSummarizedRulesForUnit(rules, unitName);

            Hashtable hash = new Hashtable();

            for (String option : StringUtils.split(options, ";")) {
                String type = xml.getEquipmentTypeforUnit(unitName, option);
                int value;
                if ((hash.get(type)) != null) {
                    value = (int) hash.get(type);
                    value++;
                    hash.replace(type, value);
                } else {
                    hash.put(type, 1);
                }
            }

            for (int o = 0, len2 = unitRules.size(); o < len2; o++) {

                if (unitRules.get(o).unit.isEmpty() || (!unitRules.get(o).unit.isEmpty() && unitName.equals(unitRules.get(o).unit))) {
                    switch (unitRules.get(o).action) {
                        case "min occurrence": {
                            int countType = 0;
                            try {
                                countType = (int) hash.get(unitRules.get(o).leftTerm);
                            } catch (Exception e) {
                            }

                            if (countType < Integer.parseInt(unitRules.get(o).rightTerm)) {
                                StringBuilder part = new StringBuilder();
                                String desc = xml.getItemDescription(unitRules.get(o).leftTerm);
                                if (desc.isEmpty()) {
                                    desc = unitRules.get(o).leftTerm;
                                }
                                part.append("&bull; <b>").append(unitName).append("</b>: Option type <b>").append(desc).append("</b> has min occurrence ").append(unitRules.get(o).rightTerm).append("<br>");
                                if (!sb.toString().contains(part.toString())) {
                                    int start = sb.length();
                                    sb.append(part.toString());
                                    if (minimumRanges != null) {
                                        minimumRanges.add(new int[]{start, sb.length()});
                                    }
                                }
                            }
                            break;
                        }

                        case "max occurrence": {
                            int countType = 0;
                            try {
                                countType = (int) hash.get(unitRules.get(o).leftTerm);
                            } catch (Exception e) {
                            }

                            if (countType > Integer.parseInt(unitRules.get(o).rightTerm)) {
                                StringBuilder part = new StringBuilder();
                                String desc = xml.getItemDescription(unitRules.get(o).leftTerm);
                                if (desc.isEmpty()) {
                                    desc = unitRules.get(o).leftTerm;
                                }
                                part.append("&bull; <b>").append(unitName).append("</b>: Option type <b>").append(desc).append("</b> has max occurrence ").append(unitRules.get(o).rightTerm).append("<br>");
                                if (!sb.toString().contains(part.toString())) {
                                    sb.append(part.toString());
                                }
                            }
                            break;
                        }

                        case "needs": {
                            if (hash.get(unitRules.get(o).leftTerm) != null && !findSubStringInOptionList(optionsList, unitRules.get(o).rightTerm, true) && !unitName.toLowerCase().contains(unitRules.get(o).rightTerm.toLowerCase())) {
                                StringBuilder part = new StringBuilder();
                                String desc = xml.getItemDescription(unitRules.get(o).leftTerm);
                                if (desc.isEmpty()) {
                                    desc = unitRules.get(o).leftTerm;
                                }
                                part.append("&bull; <b>").append(unitName).append("</b>: Option type ").append(desc).append(" needs ").append(removeSearchChar(unitRules.get(o).rightTerm)).append("<br>");
                                if (!sb.toString().contains(part.toString())) {
                                    sb.append(part.toString());
                                }
                            }

                            break;
                        }

                        case "forbidden on": {
                            if (hash.get(unitRules.get(o).leftTerm) != null && (findSubStringInOptionList(optionsList, unitRules.get(o).rightTerm, true) || findSubString(unitName, unitRules.get(o).rightTerm, true))) {
                                StringBuilder part = new StringBuilder();
                                String desc = xml.getItemDescription(unitRules.get(o).leftTerm);
                                if (desc.isEmpty()) {
                                    desc = rules.get(o).leftTerm;
                                }
                                part.append("&bull; <b>").append(unitName).append("</b>: Option type <b>").append(desc).append("</b> is forbidden if ").append(removeSearchChar(unitRules.get(o).rightTerm)).append(" is selected<br>");
                                if (!sb.toString().contains(part.toString())) {
                                    sb.append(part.toString());
                                }
                            }
                            break;
                        }

                        case "has max costs": {
                            Double costs = getOptionTypeCosts(unitName, optionsOriginal, unitRules.get(o).leftTerm, xml);
                            Double maxCosts = Double.parseDouble(unitRules.get(o).rightTerm);
                            if (costs > maxCosts) {
                                StringBuilder part = new StringBuilder();
                                String desc = xml.getItemDescription(unitRules.get(o).leftTerm);
                                if (desc.isEmpty()) {
                                    desc = unitRules.get(o).leftTerm;
                                }
                                part.append("&bull; <b>").append(unitName).append("</b>: Option type <b>").append(desc).append("</b> has max costs ").append(removeSearchChar(unitRules.get(o).rightTerm)).append("p. You are using ").append(costs).append("p.<br>");
                                if (!sb.toString().contains(part.toString())) {
                                    sb.append(part.toString());
                                }
                            }
                            break;
                        }
                    }
                }
            }
        }

        return sb.toString();
    }

    /**
     * Finds a matching key in a legacy Hashtable using the established case-insensitive comparison.
     * @param hash the hash
     * @param search text to search for in options or rules
     * @return the matching Hashtable key, or an empty result when there is no match.
     */
    private static String searchKey(Hashtable hash, String search) {
        String result = "";
        String searchString = search.toLowerCase();
        Set<String> keys = hash.keySet();
        for (String key : keys) {
            if (key.toLowerCase().contains(searchString)) {
                result = key;
            }

        }
        return result;
    }

    /**
     * Finds the selected option matching a search term using the legacy text comparison.
     * @param options selected options in semicolon-delimited roster form
     * @param search text to search for in options or rules
     * @return the matching selected option, or an empty result when there is no match.
     */
    private static String searchOption(List<String> options, String search) {
        String result = "";

        for (int i = 0, len = options.size(); i < len; i++) {
            if (options.get(i).toLowerCase().contains(search.toLowerCase())) {
                result = options.get(i);
                break;
            }
        }

        return result;
    }

    /**
     * Joins option names with the semicolon delimiter used in roster cells and RST.
     * @param optionList the option list
     * @return the joined option names with the semicolon delimiter used in roster cells and RST
     */
    public static String listToOptions(List<String> optionList) {
        StringBuilder result = new StringBuilder();

        for (int i = 0, len = optionList.size(); i < len; i++) {
            result.append(optionList.get(i)).append(";");
        }

        return result.toString();
    }

    /**
     * Checks roster-scoped option-type occurrence and cost rules.
     * @param tableRooster roster entries and the selected army
     * @param rules XML-derived rules to evaluate
     * @param xml loaded army XML metadata and rule definitions
     * @return the legacy HTML validation messages, or an empty string when no violation is found.
     */
    private static String checkRulesOptionTypeRoster(RosterData tableRooster, List<Rule> rules, XMLDatabase xml) {
        StringBuilder sb = new StringBuilder();
        List<String> optionList = new ArrayList<>();

        Hashtable hash = new Hashtable();
        for (int i = 0, len = tableRooster.data.size(); i < len; i++) {
            String options = RosterChecks.multilineToOptions((String) tableRooster.data.get(i).unitOptions);
            String unitName = tableRooster.data.get(i).unitName;

            for (String option : StringUtils.split(options, ";")) {
                if (!optionList.contains(option)) {
                    optionList.add(option);
                }
                String type = xml.getEquipmentTypeforUnit(unitName, option);
                int value;
                if ((hash.get(type)) != null) {
                    value = (int) hash.get(type);
                    value++;
                    hash.replace(type, value);
                } else {
                    hash.put(type, 1);
                }
            }

            List<String> descOptions = Utils.parseDescriptionForOptions(xml.getDescriptionForUnit(unitName), xml);
            optionList.addAll(descOptions);
            String mount = Utils.getMountFromOptionsList(unitName, optionsToList(options), xml);
            if (!mount.isEmpty()) {
                List<String> mountOptions = Utils.parseDescriptionForOptions(xml.getDescriptionForMount(mount), xml);
                optionList.addAll(mountOptions);
            }

        }

        for (int o = 0, len = rules.size(); o < len; o++) {
            switch (rules.get(o).action) {
                case "min occurrence": {
                    int countType = 0;
                    try {
                        countType = (int) hash.get(rules.get(o).leftTerm);
                    } catch (Exception e) {
                    }

                    if (countType < Integer.parseInt(rules.get(o).rightTerm)) {
                        StringBuilder part = new StringBuilder();
                        String desc = xml.getItemDescription(rules.get(o).leftTerm);
                        if (desc.isEmpty()) {
                            desc = rules.get(o).leftTerm;
                        }
                        part.append("&bull; <b>").append("Roster</b>: Option type <b>").append(desc).append("</b> has min occurrence ").append(rules.get(o).rightTerm).append("<br>");
                        if (!sb.toString().contains(part.toString())) {
                            sb.append(part.toString());
                        }
                    }
                    break;
                }

                case "max occurrence": {
                    int countType = 0;
                    try {
                        countType = (int) hash.get(rules.get(o).leftTerm);
                    } catch (Exception e) {
                    }

                    if (countType > Integer.parseInt(rules.get(o).rightTerm)) {
                        StringBuilder part = new StringBuilder();
                        String desc = xml.getItemDescription(rules.get(o).leftTerm);
                        if (desc.isEmpty()) {
                            desc = rules.get(o).leftTerm;
                        }
                        part.append("&bull; <b>").append("Roster</b>: Option type <b>").append(desc).append("</b> has max occurrence ").append(rules.get(o).rightTerm).append("<br>");
                        if (!sb.toString().contains(part.toString())) {
                            sb.append(part.toString());
                        }
                    }
                    break;
                }

                case "needs": {
                    if (hash.get(rules.get(o).leftTerm) != null && !findSubStringInOptionList(optionList, rules.get(o).rightTerm, true)) {
                        StringBuilder part = new StringBuilder();
                        String desc = xml.getItemDescription(rules.get(o).leftTerm);
                        if (desc.isEmpty()) {
                            desc = rules.get(o).leftTerm;
                        }
                        part.append("&bull; <b>").append("Roster</b>: Option type <b>").append(desc).append("</b> needs ").append(removeSearchChar(rules.get(o).rightTerm)).append("<br>");
                        if (!sb.toString().contains(part.toString())) {
                            sb.append(part.toString());
                        }
                    }
                    break;
                }

                case "forbidden on": {
                    if (hash.get(rules.get(o).leftTerm) != null && findSubStringInOptionList(optionList, rules.get(o).rightTerm, true)) {
                        StringBuilder part = new StringBuilder();
                        String desc = xml.getItemDescription(rules.get(o).leftTerm);
                        if (desc.isEmpty()) {
                            desc = rules.get(o).leftTerm;
                        }
                        part.append("&bull; <b>").append("Roster</b>: Option type <b>").append(desc).append("</b> forbidden on ").append(removeSearchChar(rules.get(o).rightTerm)).append("<br>");
                        if (!sb.toString().contains(part.toString())) {
                            sb.append(part.toString());
                        }
                    }
                    break;
                }
            }

        }

        return sb.toString();
    }

    /**
     * Builds the option-to-group lookup from XML option-group rules.
     * @param rules XML-derived rules to evaluate
     * @return the the option-to-group lookup from XML option-group rules
     */
    public static Map<String, String> getOptionGroupItems(List<Rule> rules) {
        Map<String, String> map = new HashMap<>();

        for (int i = 0, len = rules.size(); i < len; i++) {
            if (rules.get(i).action.toLowerCase().equals("add to group")) {
                String group = rules.get(i).rightTerm;
                String optionName = rules.get(i).leftTerm;
                if (!map.containsKey(optionName)) {
                    map.put(optionName, group);
                }
            }
        }

        return map;
    }

    /**
     * Returns option names assigned to the named XML option group.
     * @param rules XML-derived rules to evaluate
     * @param groupName XML option-group name
     * @return option names assigned to the named XML option group.
     */
    private static List<String> getItemsOfOptionGroup(List<Rule> rules, String groupName) {
        List<String> map = new ArrayList<>();

        for (int i = 0, len = rules.size(); i < len; i++) {
            if (rules.get(i).action.toLowerCase().equals("add to group") && rules.get(i).type.toLowerCase().equals("option group")) {
                String group = rules.get(i).rightTerm;
                String optionName = rules.get(i).leftTerm;
                if (groupName.equals(group)) {
                    if (!map.contains(optionName)) {
                        map.add(optionName);
                    }
                }
            }
        }

        return map;
    }

    /**
     * Counts selected options by their declared option-group type.
     * @param rules XML-derived rules to evaluate
     * @param options selected options in semicolon-delimited roster form
     * @return the count of selected options by their declared option-group type
     */
    private static Map<String, Integer> getOptionGroupTypeCount(List<Rule> rules, String options) {
        Map<String, Integer> map = new HashMap<>();
        Map<String, String> optionGroupList = getOptionGroupItems(rules);
        List<String> optionList = optionsToList(options);

        for (int i = 0, len = optionList.size(); i < len; i++) {
            if (optionGroupList.containsKey(optionList.get(i))) {
                String optionType = optionGroupList.get(optionList.get(i));
                if (map.containsKey(optionType)) {
                    Integer cnt = map.get(optionType);
                    map.put(optionType, cnt + 1);
                } else {
                    map.put(optionType, 1);
                }
            }
        }

        return map;
    }

    /**
     * Returns selected group labels for options using either rules or a prebuilt lookup.
     * @param rules XML-derived rules to evaluate
     * @param options selected options in semicolon-delimited roster form
     * @return selected group labels for options using either rules or a prebuilt lookup.
     */
    public static List<String> getOptionGroups(List<Rule> rules, String options) {
        return getOptionGroups(getOptionGroupItems(rules), options);
    }

    /**
     * Returns selected group labels for options using either rules or a prebuilt lookup.
     * @param optionGroupList prebuilt mapping of option names to group names
     * @param options selected options in semicolon-delimited roster form
     * @return selected group labels for options using either rules or a prebuilt lookup.
     */
    public static List<String> getOptionGroups(Map<String, String> optionGroupList, String options) {
        List<String> optionList = optionsToList(options);
        List<String> result = new Vector<>();

        for (int i = 0, len = optionList.size(); i < len; i++) {
            String optionName = optionList.get(i);
            if (optionGroupList.containsKey(optionName)) {
                String optionType = optionGroupList.get(optionName);
                if (result.indexOf(optionType) == -1) {
                    result.add(optionType);
                }
            }
        }

        return result;
    }

    /**
     * Returns distinct option-group names declared by the rules.
     * @param rules XML-derived rules to evaluate
     * @return distinct option-group names declared by the rules.
     */
    private static List<String> getAllGroupNames(List<Rule> rules) {
        List<String> result = new Vector<>();

        for (int i = 0, len = rules.size(); i < len; i++) {
            if (rules.get(i).action.toLowerCase().equals("add to group")) {
                String group = rules.get(i).rightTerm;
                if (!result.contains(group)) {
                    result.add(group);
                }
            }
        }

        return result;
    }

    /**
     * Finds the group assigned to one option in the rule list.
     * @param rules XML-derived rules to evaluate
     * @param option option name to match or count
     * @return the group name assigned to the option, or an empty string when none is declared.
     */
    private static String getOptionGroup(List<Rule> rules, String option) {
        Map<String, String> optionGroupList = getOptionGroupItems(rules);
        String result = "";

        if (optionGroupList.containsKey(option)) {
            result = optionGroupList.get(option);
        }

        return result;
    }

    /**
     * Returns selected options of the requested XML equipment type.
     * @param rules XML-derived rules to evaluate
     * @param options selected options in semicolon-delimited roster form
     * @param optionType XML equipment option type
     * @return selected options of the requested XML equipment type.
     */
    private static List<String> getOptionsForType(List<Rule> rules, String options, String optionType) {
        List<String> result = new Vector<>();

        Map<String, String> optionGroupList = getOptionGroupItems(rules);
        List<String> optionList = optionsToList(options);

        for (int i = 0, len = optionList.size(); i < len; i++) {
            if (optionGroupList.containsKey(optionList.get(i))) {
                if (optionGroupList.get(optionList.get(i)).equals(optionType)) {
                    if (result.indexOf(optionList.get(i)) == -1) {
                        result.add(optionList.get(i));
                    }
                }
            }
        }

        return result;
    }

    /**
     * Checks option-group constraints for each roster unit.
     * @param entries normalized option lookup entries for roster rows
     * @param tableRooster roster entries and the selected army
     * @param rules XML-derived rules to evaluate
     * @param allRules all applicable rules, including roster-scoped rules
     * @param xml loaded army XML metadata and rule definitions
     * @return the legacy HTML validation messages, or an empty string when no violation is found.
     */
    private static String checkRulesOptionGroupUnit(List<Entry> entries, RosterData tableRooster, List<Rule> rules, List<Rule> allRules, XMLDatabase xml) {
        StringBuilder sb = new StringBuilder();

        for (int i = 0, len = tableRooster.data.size(); i < len; i++) {
            String unitName = entries.get(i).unitName;
            String options = entries.get(i).options;
            String optionsOriginal = entries.get(i).optionsOriginal;
            Double magicCosts = entries.get(i).magicCosts;

            Map<String, Integer> optionGroupTypeCount = getOptionGroupTypeCount(allRules, options);
            for (int o = 0, len2 = rules.size(); o < len2; o++) {
                if (rules.get(o).unit.isEmpty() || rules.get(o).unit.equals(unitName)) {
                    switch (rules.get(o).action) {

                        case "min occurrence": {
                            String optionGroup = rules.get(o).leftTerm;
                            Integer groupCnt = Integer.parseInt(rules.get(o).rightTerm);

                            if (optionGroupTypeCount.containsKey(optionGroup)) {
                                Integer realGroupCnt = optionGroupTypeCount.get(optionGroup);
                                if (realGroupCnt < groupCnt) {
                                    StringBuilder part = new StringBuilder();
                                    part.append("&bull; <b>").append(unitName).append("</b>: Option group <b>").append(optionGroup).append("</b> has min. occurrence <b>").append(groupCnt).append("</b>. ").append(getOptionsForType(allRules, options, optionGroup)).append("<br>");
                                    if (!sb.toString().contains(part.toString())) {
                                        sb.append(part.toString());
                                    }
                                }
                            }
                            break;
                        }

                        case "max occurrence": {
                            String optionGroup = rules.get(o).leftTerm;
                            Integer groupCnt = Integer.parseInt(rules.get(o).rightTerm);

                            if (optionGroupTypeCount.containsKey(optionGroup)) {
                                Integer realGroupCnt = optionGroupTypeCount.get(optionGroup);
                                if (realGroupCnt > groupCnt) {
                                    StringBuilder part = new StringBuilder();
                                    part.append("&bull; <b>").append(unitName).append("</b>: Option group <b>").append(optionGroup).append("</b> has max. occurrence <b>").append(groupCnt).append("</b>. ").append(getOptionsForType(allRules, options, optionGroup)).append("<br>");
                                    if (!sb.toString().contains(part.toString())) {
                                        sb.append(part.toString());
                                    }
                                }
                            }
                            break;
                        }
                    }
                }

            }

        }

        return sb.toString();
    }

    /**
     * Checks roster-level unit-group rules against all selected units.
     * @param tableRooster roster entries and the selected army
     * @param rules XML-derived rules to evaluate
     * @param allRules all applicable rules, including roster-scoped rules
     * @param xml loaded army XML metadata and rule definitions
     * @return the legacy HTML validation messages, or an empty string when no violation is found.
     */
    private static String checkRulesUnitGroupRoster(RosterData tableRooster, List<Rule> rules, List<Rule> allRules, XMLDatabase xml) {
        StringBuilder sb = new StringBuilder();

        Map<String, Integer> map = new HashMap<>();
        for (int i = 0, len = tableRooster.data.size(); i < len; i++) {
            String unitName = tableRooster.data.get(i).unitName;
            List<String> groups = getGroupsForUnit(unitName, xml);
            for (int g = 0, len2 = groups.size(); g < len2; g++) {
                if (map.containsKey(groups.get(g))) {
                    int cnt = map.get(groups.get(g));
                    map.put(groups.get(g), cnt + 1);
                } else {
                    map.put(groups.get(g), 1);
                }
            }
        }

        double completeCosts = 0.0;
        if (tableRooster.armyPoints > 0.0) {
            completeCosts = tableRooster.armyPoints;
        } else {
            try {
                completeCosts = Double.valueOf(Utils.getCompleteCosts(tableRooster, xml));
            } catch (Exception e) {
                completeCosts = 0.0;
            }
        }

        for (int i = 0, len = rules.size(); i < len; i++) {
            switch (rules.get(i).action) {
                case "min occurrence": {

                    String unitGroup = rules.get(i).leftTerm;
                    Integer groupCnt = Integer.parseInt(rules.get(i).rightTerm);

                    if (!rules.get(i).perPoints.isEmpty() && !rules.get(i).perPoints.equals("0") && !rules.get(i).perPoints.equals("0.0")) {
                        int perPointsUnit = Integer.parseInt(rules.get(i).perPoints);
                        float floatMulti = (float) (completeCosts / perPointsUnit);
                        String tmp = Float.toString(floatMulti);
                        int occurenceMultiplicator = Integer.parseInt(tmp.substring(0, tmp.indexOf(".")));

                        if (completeCosts < perPointsUnit) {
                            occurenceMultiplicator = 1;
                        }
                        /*
                        if (completeCosts > perPointsUnit) {
                            occurenceMultiplicator++;
                        }
                        */

                        groupCnt = groupCnt * occurenceMultiplicator;
                    }

                    Integer realGroupCnt = 0;
                    if (map.containsKey(unitGroup)) {
                        realGroupCnt = map.get(unitGroup);
                    }
                    if (realGroupCnt < groupCnt) {
                        StringBuilder part = new StringBuilder();
                        part.append("&bull; <b>").append("Roster").append("</b>: Unit group <b>").append(unitGroup).append("</b> has min. occurrence <b>").append(groupCnt).append("</b> (").append(realGroupCnt).append(" in use).<br>");
                        if (!sb.toString().contains(part.toString())) {
                            sb.append(part.toString());
                        }
                    }

                    break;
                }

                case "max occurrence": {
                    String unitGroup = rules.get(i).leftTerm;
                    Integer groupCnt = Integer.parseInt(rules.get(i).rightTerm);

                    if (!rules.get(i).perPoints.isEmpty() && !rules.get(i).perPoints.equals("0") && !rules.get(i).perPoints.equals("0.0")) {
                        int perPointsUnit = Integer.parseInt(rules.get(i).perPoints);
                        float floatMulti = (float) (completeCosts / perPointsUnit);
                        String tmp = Float.toString(floatMulti);
                        int occurenceMultiplicator = Integer.parseInt(tmp.substring(0, tmp.indexOf(".")));

                        if (completeCosts < perPointsUnit) {
                            occurenceMultiplicator = 1;
                        }
                        /*
                        if (completeCosts > perPointsUnit) {
                            occurenceMultiplicator++;
                        }
                        */

                        groupCnt = groupCnt * occurenceMultiplicator;
                    }

                    if (map.containsKey(unitGroup)) {
                        Integer realGroupCnt = map.get(unitGroup);
                        if (realGroupCnt > groupCnt) {
                            StringBuilder part = new StringBuilder();
                            part.append("&bull; <b>").append("Roster").append("</b>: Unit group <b>").append(unitGroup).append("</b> has max. occurrence <b>").append(groupCnt).append("</b> (").append(realGroupCnt).append(" in use).<br>");
                            if (!sb.toString().contains(part.toString())) {
                                sb.append(part.toString());
                            }
                        }
                    }
                    break;
                }
            }
        }

        return sb.toString();
    }

    /**
     * Checks roster-level option-group constraints and totals.
     * @param tableRooster roster entries and the selected army
     * @param rules XML-derived rules to evaluate
     * @param allRules all applicable rules, including roster-scoped rules
     * @param xml loaded army XML metadata and rule definitions
     * @return the legacy HTML validation messages, or an empty string when no violation is found.
     */
    private static String checkRulesOptionGroupRoster(RosterData tableRooster, List<Rule> rules, List<Rule> allRules, XMLDatabase xml) {
        StringBuilder sb = new StringBuilder();
        StringBuilder allOptions = new StringBuilder();

        for (int i = 0, len = tableRooster.data.size(); i < len; i++) {
            String options = RosterChecks.multilineToOptions((String) tableRooster.data.get(i).unitOptions);
            allOptions.append(options);
            String unitName = tableRooster.data.get(i).unitName;
            List<String> descOptions = Utils.parseDescriptionForOptions(xml.getDescriptionForUnit(unitName), xml);
            String mount = Utils.getMountFromOptionsList(unitName, optionsToList(options), xml);
            for (int desc = 0, len2 = descOptions.size(); desc < len2; desc++) {
                allOptions.append(descOptions.get(desc)).append(";");
            }

            if (!mount.isEmpty()) {
                List<String> mountOptions = Utils.parseDescriptionForOptions(xml.getDescriptionForMount(mount), xml);
                for (int desc = 0, len2 = mountOptions.size(); desc < len2; desc++) {
                    allOptions.append(mountOptions.get(desc)).append(";");
                }
            }

            allOptions.append(tableRooster.data.get(i).unitType).append(";");
        }

        Map<String, Integer> optionGroupTypeCount = getOptionGroupTypeCount(allRules, allOptions.toString());

        double completeCosts = 0.0;
        try {
            completeCosts = Double.valueOf(Utils.getCompleteCosts(tableRooster, xml));
        } catch (Exception e) {
            completeCosts = 0.0;
        }

        for (int i = 0, len2 = rules.size(); i < len2; i++) {
            switch (rules.get(i).action) {
                case "min occurrence": {
                    String optionGroup = rules.get(i).leftTerm;
                    Integer groupCnt = Integer.parseInt(rules.get(i).rightTerm);

                    if (!rules.get(i).perPoints.isEmpty() && !rules.get(i).perPoints.equals("0") && !rules.get(i).perPoints.equals("0.0")) {
                        int perPointsUnit = Integer.parseInt(rules.get(i).perPoints);
                        float floatMulti = (float) (completeCosts / perPointsUnit);
                        String tmp = Float.toString(floatMulti);
                        int occurenceMultiplicator = Integer.parseInt(tmp.substring(0, tmp.indexOf(".")));

                        if (completeCosts < perPointsUnit) {
                            occurenceMultiplicator = 1;
                        }
                        /*
                        if (completeCosts > perPointsUnit) {
                            occurenceMultiplicator++;
                        }
                        */

                        groupCnt = groupCnt * occurenceMultiplicator;
                    }

                    if (optionGroupTypeCount.containsKey(optionGroup)) {
                        Integer realGroupCnt = optionGroupTypeCount.get(optionGroup);
                        if (realGroupCnt < groupCnt) {
                            StringBuilder part = new StringBuilder();
                            part.append("&bull; <b>").append("Roster").append("</b>: Option group <b>").append(optionGroup).append("</b> has min. occurrence <b>").append(groupCnt).append("</b> (").append(realGroupCnt).append(" occurences).<br>");
                            if (!sb.toString().contains(part.toString())) {
                                sb.append(part.toString());
                            }
                        }
                    }
                    break;
                }

                case "max occurrence": {
                    String optionGroup = rules.get(i).leftTerm;
                    Integer groupCnt = Integer.parseInt(rules.get(i).rightTerm);

                    if (!rules.get(i).perPoints.isEmpty() && !rules.get(i).perPoints.equals("0") && !rules.get(i).perPoints.equals("0.0")) {
                        int perPointsUnit = Integer.parseInt(rules.get(i).perPoints);
                        float floatMulti = (float) (completeCosts / perPointsUnit);
                        String tmp = Float.toString(floatMulti);
                        int occurenceMultiplicator = Integer.parseInt(tmp.substring(0, tmp.indexOf(".")));

                        if (completeCosts < perPointsUnit) {
                            occurenceMultiplicator = 1;
                        }
                        /*
                        if (completeCosts > perPointsUnit) {
                            occurenceMultiplicator++;
                        }
                        */

                        groupCnt = groupCnt * occurenceMultiplicator;
                    }

                    if (optionGroupTypeCount.containsKey(optionGroup)) {
                        Integer realGroupCnt = optionGroupTypeCount.get(optionGroup);
                        if (realGroupCnt > groupCnt) {
                            StringBuilder part = new StringBuilder();
                            part.append("&bull; <b>").append("Roster").append("</b>: Option group <b>").append(optionGroup).append("</b> has max. occurrence <b>").append(groupCnt).append("</b> (").append(realGroupCnt).append(" occurences).<br>");
                            if (!sb.toString().contains(part.toString())) {
                                sb.append(part.toString());
                            }
                        }
                    }
                    break;
                }
            }
        }

        return sb.toString();
    }

    /**
     * Calculates roster-wide statistics consumed by army-rule checks.
     * @param tableRooster roster entries and the selected army
     * @param xml loaded army XML metadata and rule definitions
     * @return the calculated roster-wide statistics used by army-rule checks.
     */
    private static Hashtable getActualStatistics(RosterData tableRooster, XMLDatabase xml) {
        Vector<String> statistics = Utils.calculateCosts(tableRooster, xml);
        Double sumCosts = Double.parseDouble(statistics.lastElement());
        Hashtable result = new Hashtable();

        for (int i = 0, len = xml.getCategoryDescription().categoryInfo.size(); i < len; i++) {
            String category = xml.getCategoryDescription().categoryInfo.get(i).categoryName.toLowerCase();
            if (result.get(category) == null) {
                double percentage = 0.0;
                try {
                    percentage = (Double.parseDouble(statistics.get(i)) * 100) / sumCosts;
                } catch (Exception e) {
                }
                result.put(category, percentage);
            }
        }

        return result;
    }

    /**
     * Checks roster category counts against the datafile category rules.
     * @param tableRooster roster entries and the selected army
     * @param rules XML-derived rules to evaluate
     * @param xml loaded army XML metadata and rule definitions
     * @return the legacy HTML validation messages, or an empty string when no violation is found.
     */
    private static String checkRulesCategoryNameRoster(RosterData tableRooster, List<Rule> rules, XMLDatabase xml) {
        StringBuilder sb = new StringBuilder();

        Hashtable hash = new Hashtable();
        for (int i = 0, len = tableRooster.data.size(); i < len; i++) {
            int value;
            if ((hash.get(tableRooster.data.get(i).unitType)) != null) {
                value = (int) hash.get(tableRooster.data.get(i).unitType);
                value++;
                hash.replace(tableRooster.data.get(i).unitType, value);
            } else {
                hash.put(tableRooster.data.get(i).unitType, 1);
            }
        }

        Hashtable actStat = new Hashtable();
        if (rules.size() > 0) {
            RosterChecks.recalculateRooster(tableRooster, xml);
            actStat = getActualStatistics(tableRooster, xml);
        }

        for (int o = 0, len = rules.size(); o < len; o++) {
            switch (rules.get(o).action) {
                case "min occurrence": {
                    int countCategory = 0;
                    try {
                        countCategory = (int) hash.get(rules.get(o).leftTerm);
                    } catch (Exception e) {
                    }
                    if (countCategory < Integer.parseInt(rules.get(o).rightTerm)) {
                        sb.append("&bull; <b>").append("Roster</b>: Category name <b>").append(rules.get(o).leftTerm).append("</b> has min occurrence ").append(rules.get(o).rightTerm).append("</br>");
                    }
                    break;
                }

                case "max occurrence": {
                    int countCategory = 0;
                    try {
                        countCategory = (int) hash.get(rules.get(o).leftTerm);
                    } catch (Exception e) {
                    }
                    if (countCategory > Integer.parseInt(rules.get(o).rightTerm)) {
                        sb.append("&bull; <b>").append("Roster</b>: Category name <b>").append(rules.get(o).leftTerm).append("</b> has max occurrence ").append(rules.get(o).rightTerm).append("<br>");
                    }
                    break;
                }

                case "has min percentage": {
                    String category = rules.get(o).leftTerm.toLowerCase();
                    Double percentage = 0.0;
                    try {
                        percentage = Double.parseDouble(rules.get(o).rightTerm);
                    } catch (Exception exx) {
                    }

                    Double minPercentage = 0.0;
                    if (actStat.get(category) != null) {
                        minPercentage = (Double) actStat.get(category);
                    }
                    if (minPercentage < percentage) {
                        sb.append("&bull; <b>").append("Roster</b>: Category name <b>").append(rules.get(o).leftTerm).append("</b> must occupy at least <b>").append(rules.get(o).rightTerm).append("%</b> of the roster.<br>");
                    }
                    break;
                }

                case "has max percentage": {
                    String category = rules.get(o).leftTerm.toLowerCase();
                    Double percentage = 0.0;
                    try {
                        percentage = Double.parseDouble(rules.get(o).rightTerm);
                    } catch (Exception exx) {
                    }

                    Double maxPercentage = 0.0;
                    if (actStat.get(category) != null) {
                        maxPercentage = (Double) actStat.get(category);
                    }
                    if (maxPercentage >= percentage) {
                        sb.append("&bull; <b>").append("Roster</b>: Category name <b>").append(rules.get(o).leftTerm).append("</b> must occupy less than <b>").append(rules.get(o).rightTerm).append("%</b> of the roster.<br>");
                    }
                    break;
                }

            }
        }

        return sb.toString();
    }

    /**
     * Checks roster-scoped rules whose selector is a unit.
     * @param tableRooster roster entries and the selected army
     * @param rules XML-derived rules to evaluate
     * @param xml loaded army XML metadata and rule definitions
     * @return the legacy HTML validation messages, or an empty string when no violation is found.
     */
    private static String checkRulesUnitRoster(RosterData tableRooster, List<Rule> rules, XMLDatabase xml) {
        StringBuilder sb = new StringBuilder();
        List<String> selectedOptions = new ArrayList<>();
        List<String> selectedUnits = new ArrayList<>();

        for (int i = 0, len = tableRooster.data.size(); i < len; i++) {
            String options = RosterChecks.multilineToOptions((String) tableRooster.data.get(i).unitOptions);
            String unitName = tableRooster.data.get(i).unitName;
            String mount = Utils.getMountFromOptionsList(unitName, optionsToList(options), xml);
            if (!mount.isEmpty()) {
                List<String> mountOptions = Utils.parseDescriptionForOptions(xml.getDescriptionForMount(mount), xml);
                for (int desc = 0, len2 = mountOptions.size(); desc < len2; desc++) {
                    options += mountOptions.get(desc) + ";";
                }
            }

            for (String option : StringUtils.split(options, ";")) {
                if (!selectedOptions.contains(option)) {
                    selectedOptions.add(option);
                }
            }
            if (!selectedOptions.contains(unitName)) {
                selectedOptions.add(unitName);
            }

            List<String> unitGroups = getGroupsForUnit(unitName, xml);
            for (int g = 0, len2 = unitGroups.size(); g < len2; g++) {
                if (!selectedOptions.contains(unitGroups.get(g))) {
                    selectedOptions.add(unitGroups.get(g));
                }
            }

            if (!selectedUnits.contains(unitName)) {
                selectedUnits.add(unitName);
            }
        }

        for (int i = 0, len = rules.size(); i < len; i++) {
            switch (rules.get(i).action) {
                case "not allowed on": {
                    Rule rule = rules.get(i);
                    for (int u = 0, len2 = selectedUnits.size(); u < len2; u++) {
                        if (selectedUnits.get(u).equals(rule.leftTerm)) {
                            for (int o = 0, len3 = selectedOptions.size(); o < len3; o++) {
                                if (findSubString(selectedOptions.get(o), rule.rightTerm, true)) {
                                    StringBuilder part = new StringBuilder();
                                    part.append("&bull; <b>").append("Roster</b>: Unit <b>").append(rule.leftTerm).append("</b> is not allowed when option <b>").append(removeSearchChar(rule.rightTerm)).append("</b> is selected in roster.<br>");
                                    if (!sb.toString().contains(part.toString())) {
                                        sb.append(part.toString());
                                    }
                                }
                            }
                        }
                    }
                    break;
                }
                case "only allowed on": {
                    Rule rule = rules.get(i);
                    for (int u = 0, len2 = selectedUnits.size(); u < len2; u++) {
                        if (selectedUnits.get(u).equals(rule.leftTerm)) {
                            boolean found = false;
                            for (int o = 0, len3 = selectedOptions.size(); o < len3; o++) {
                                if (findSubString(selectedOptions.get(o), rule.rightTerm, true)) {
                                    found = true;
                                }
                            }
                            if (!found) {
                                StringBuilder part = new StringBuilder();
                                part.append("&bull; <b>").append("Roster</b>: Unit <b>").append(rule.leftTerm).append("</b> is only allowed when option <b>").append(removeSearchChar(rule.rightTerm)).append("</b> is selected in roster.<br>");
                                if (!sb.toString().contains(part.toString())) {
                                    sb.append(part.toString());
                                }

                            }
                        }
                    }
                    break;
                }
                case "max attachments": {
                    Rule rule = rules.get(i);
                    for (int u = 0, len2 = tableRooster.data.size(); u < len2; u++) {
                        if (tableRooster.data.get(u).unitName.equals(rule.leftTerm)) {
                            int attachments = countAttachment(tableRooster, tableRooster.data.get(u).id);
                            int maxAttachments = Integer.parseInt(rule.rightTerm);
                            if (attachments > maxAttachments) {
                                StringBuilder part = new StringBuilder();
                                part.append("&bull; <b>").append("Roster</b>: Unit <b>").append(rule.leftTerm).append("</b> has ").append(attachments).append(" attachments and only ").append(rule.rightTerm).append(" are allowed.<br>");
                                if (!sb.toString().contains(part.toString())) {
                                    sb.append(part.toString());
                                }
                            }
                        }
                    }
                    break;
                }
            }
        }

        return sb.toString();
    }

    /**
     * Counts rows attached to the row identified by the given roster ID.
     * @param tableRooster roster entries and the selected army
     * @param id roster row ID used to locate the attached unit
     * @return the count of rows attached to the row identified by the given roster ID
     */
    private static int countAttachment(RosterData tableRooster, String id) {
        int result = 0;
        for (int u = 0, len = tableRooster.data.size(); u < len; u++) {
            String respid = tableRooster.data.get(u).respId;
            if (respid != null) {
                if (respid.equals(id)) {
                    result++;
                }
            }
        }

        return result;
    }

    /**
     * Checks unit-scoped unit rules against each unit and its attached entries.
     * @param tableRooster roster entries and the selected army
     * @param rules XML-derived rules to evaluate
     * @param xml loaded army XML metadata and rule definitions
     * @return the legacy HTML validation messages, or an empty string when no violation is found.
     */
    private static String checkRulesUnitUnit(RosterData tableRooster, List<Rule> rules, XMLDatabase xml) {
        StringBuilder sb = new StringBuilder();
        Hashtable unitList = new Hashtable();

        for (int i = 0, len = tableRooster.data.size(); i < len; i++) {
            String unitName = tableRooster.data.get(i).unitName;
            if (unitList.get(unitName) != null) {
                int cnt = (int) unitList.get(unitName);
                unitList.replace(unitName, cnt + 1);
            } else {
                unitList.put(unitName, 1);
            }

            List<String> unitGroups = getGroupsForUnit(unitName, xml);
            for (String group : unitGroups) {
                if (unitList.get(group) != null) {
                    int cnt = (int) unitList.get(group);
                    unitList.replace(group, cnt + 1);
                } else {
                    unitList.put(group, 1);
                }
            }
        }

        for (Rule rule : rules) {
            switch (rule.action) {
                case "chg max occurrence": {
                    if (unitList.get(rule.leftTerm) != null && unitList.get(rule.unit) != null) {
                        int cnt = (int) unitList.get(rule.unit);
                        int maxCnt = 0;
                        if (rule.rightTerm.toLowerCase().equals("=")) {
                            maxCnt = (int) unitList.get(rule.leftTerm);
                        } else {
                            maxCnt = Integer.parseInt(rule.rightTerm);
                        }
                        if (cnt > maxCnt) {
                            StringBuilder part = new StringBuilder();
                            part.append("&bull; <b>").append(rule.unit).append("</b>: Unit ").append(rule.leftTerm).append(" reduces max occurance of ").append(rule.unit).append(" to ").append(maxCnt);
                            part.append(" but unit occurance is ").append(cnt).append("!<br>");
                            if (!sb.toString().contains(part.toString())) {
                                sb.append(part.toString());
                            }
                        }
                    }
                    break;
                }
                case "needs to be attatched": {
                    for (Row rosterEntry : tableRooster.data) {
                        if (rosterEntry.unitName.equals(rule.leftTerm) && (rosterEntry.respId == null || rosterEntry.respId.isEmpty())) {
                            StringBuilder part = new StringBuilder();
                            if (!rule.rightTerm.equals(getUnitFromID(tableRooster, rosterEntry.respId)) && !rule.rightTerm.isEmpty()) {
                                part.append("&bull; Unit <b>").append(rule.leftTerm).append("</b> needs to be attatched to ").append(formatRuleTerm(rule.rightTerm)).append(".<br>");
                            } else {
                                part.append("&bull; Unit <b>").append(rule.leftTerm).append("</b> needs to be attatched to another unit.<br>");
                            }
                            if (!sb.toString().contains(part.toString())) {
                                sb.append(part.toString());
                            }
                        }
                    }
                    break;
                }
            }
        }

        return sb.toString();
    }

    /**
     * Checks attachment relationships against roster-scoped XML rules.
     * @param tableRooster roster entries and the selected army
     * @param rules XML-derived rules to evaluate
     * @param xml loaded army XML metadata and rule definitions
     * @return the legacy HTML validation messages, or an empty string when no violation is found.
     */
    private static String checkRulesAttachmentRoster(RosterData tableRooster, List<Rule> rules, XMLDatabase xml) {
        StringBuilder sb = new StringBuilder();

        for (Rule rule : rules) {
            switch (rule.action) {
                case "needs at main unit": {
                    //loop over all units
                    for (int t = 0, len = tableRooster.data.size(); t < len; t++) {
                        //check if unit is included in rule
                        if (tableRooster.data.get(t).unitName.equals(rule.leftTerm)) {
                            String respid = tableRooster.data.get(t).respId;
                            //Apply only if unit is attatched to some other unit
                            if (respid != null) {
                                for (int s = 0, len2 = tableRooster.data.size(); s < len2; s++) {
                                    //Search main unit
                                    if (tableRooster.data.get(s).id.equals(respid)) {
                                        //check if needed option is set
                                        if (!findSubStringInOptionList(tableRooster.data.get(s).unitOptions, rule.rightTerm, true)) {
                                            StringBuilder part = new StringBuilder();
                                            part.append("&bull; Unit <b>").append(tableRooster.data.get(s).unitName).append("</b> needs option <b>").append(rule.rightTerm).append("</b> to allow attachment of <b>").append(rule.leftTerm).append("</b>.<br>");
                                            if (!sb.toString().contains(part.toString())) {
                                                sb.append(part.toString());
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    break;
                }
            }
        }

        return sb.toString();
    }

    /**
     * Resolves a roster row ID to its unit name.
     * @param tableRooster roster entries and the selected army
     * @param id roster row ID used to locate the attached unit
     * @return resolves a roster row ID to its unit name.
     */
    private static String getUnitFromID(RosterData tableRooster, String id) {
        String result = "";
        for (int i = 0, len = tableRooster.data.size(); i < len; i++) {
            if (tableRooster.data.get(i).id.equals(id)) {
                result = tableRooster.data.get(i).unitName;
                return result;
            }
        }
        return result;
    }

    /**
     * Fills missing unit type values from XML without replacing supplied values.
     * @param tableRooster roster entries and the selected army
     * @param xml loaded army XML metadata and rule definitions
     * @return fills missing unit type values from XML without replacing supplied values.
     */
    public static RosterData fillUnitType(RosterData tableRooster, XMLDatabase xml) {
        for (int i = 0, len = tableRooster.data.size(); i < len; i++) {
            tableRooster.data.get(i).unitType = xml.getCategoryForUnit(tableRooster.data.get(i).unitName);
        }

        return tableRooster;
    }

    /**
     * Returns cost-category affiliations produced by XML rules for the unit and selected options.
     * @param unitName unit name as declared in the army XML
     * @param options selected options in semicolon-delimited roster form
     * @param xml loaded army XML metadata and rule definitions
     * @return cost-category affiliations produced by XML rules for the unit and selected options.
     */
    public static List<String> doRulesCheckForCostAffiliation(String unitName, String options, XMLDatabase xml) {
        List<Rule> rules = getRulesByType(xml.getRulesAll(), "Unit counts to", "Unit");
        List<Rule> filteredRules = new ArrayList<>();
        List<String> result = new ArrayList<>();
        for (Rule rule : rules) {
            if (rule.unit.toLowerCase().equals(unitName.toLowerCase()) || rule.unit.isEmpty()) {
                filteredRules.add(rule);
            }
        }

        for (Rule rule : filteredRules) {
            for (String option : StringUtils.split(options, ";")) {
                if (findSubString(option, rule.rightTerm, true)) {
                    if (!result.contains(rule.leftTerm) && !result.contains("§§§" + rule.leftTerm)) {
                        if (!rule.onlyForOption.isEmpty() && rule.onlyForOption.toLowerCase().equals("true")) {
                            result.add("§§§" + rule.leftTerm);
                        } else {
                            result.add(rule.leftTerm);
                        }
                    }
                }
            }

        }

        return result;
    }

    /**
     * Runs datafile rule validation and returns its legacy HTML messages.
     * @param tableRooster roster entries and the selected army
     * @param xml loaded army XML metadata and rule definitions
     * @return the legacy HTML validation messages, or an empty string when no violation is found.
     */
    public static String doRulesCheck(RosterData tableRooster, XMLDatabase xml) {
        StringBuilder sb = new StringBuilder();

        if (tableRooster.armyPoints > 0.0) {
            double completeCosts = 0.0;
            try {
                completeCosts = Double.valueOf(Utils.getCompleteCosts(tableRooster, xml));
            } catch (Exception e) {
                completeCosts = 0.0;
            }
            if (completeCosts > tableRooster.armyPoints) {
                sb.append("&bull; The maximum point costs were exceeded. A maximum of ").append(tableRooster.armyPoints).append(" points may be used but ").append(completeCosts).append(" are used.<br>");
            }
        }

        if (xml.getCheckState("RuleBasedChecks")) {
            tableRooster = fillUnitType(tableRooster, xml);
            List<Rule> rules = xml.getRulesAll();

            List<Rule> rulesOptionNameUnit = getRulesByType(rules, "Option Name", "Unit");
            List<Rule> rulesOptionNameRoster = getRulesByType(rules, "Option Name", "Roster");

            List<Rule> rulesOptionTypeUnit = getRulesByType(rules, "Option Type", "Unit");
            List<Rule> rulesOptionTypeRoster = getRulesByType(rules, "Option Type", "Roster");

            List<Rule> rulesOptionGroupUnit = getRulesByType(rules, "Option Group", "Unit");
            List<Rule> rulesOptionGroupRoster = getRulesByType(rules, "Option Group", "Roster");

            List<Rule> rulesUnitGroupRoster = getRulesByType(rules, "Unit Group", "Roster");

            List<Rule> rulesCategoryNameRoster = getRulesByType(rules, "Category Name", "Roster");

            List<Rule> rulesUnitRoster = getRulesByType(rules, "Unit", "Roster");
            List<Rule> rulesUnitUnit = getRulesByType(rules, "Unit", "Unit");
            List<Rule> rulesAttachment = getRulesByType(rules, "Attachment", "Roster");

            RosterCheckLookup rcl = new RosterCheckLookup();
            List<Entry> entries = rcl.lookupValues(tableRooster, xml);

            sb.append(checkRulesOptionNameUnit(entries, tableRooster, rulesOptionNameUnit, rules, xml, false, null, null));
            sb.append(checkRulesOptionNameRoster(tableRooster, rulesOptionNameRoster, rules, xml));

            sb.append(checkRulesOptionGroupUnit(entries, tableRooster, rulesOptionGroupUnit, rules, xml));
            sb.append(checkRulesOptionGroupRoster(tableRooster, rulesOptionGroupRoster, rules, xml));

            sb.append(checkRulesUnitGroupRoster(tableRooster, rulesUnitGroupRoster, rules, xml));

            sb.append(checkRulesOptionTypeUnit(entries, tableRooster, rulesOptionTypeUnit, xml, null, null));
            sb.append(checkRulesOptionTypeRoster(tableRooster, rulesOptionTypeRoster, xml));

            sb.append(checkRulesCategoryNameRoster(tableRooster, rulesCategoryNameRoster, xml));

            sb.append(checkRulesUnitRoster(tableRooster, rulesUnitRoster, xml));
            sb.append(checkRulesUnitUnit(tableRooster, rulesUnitUnit, xml));

            sb.append(checkRulesAttachmentRoster(tableRooster, rulesAttachment, xml));
        }

        return sb.toString();
    }

    /**
     * Runs interactive checks and returns legacy HTML for the option-selection response.
     * @param liveRules preloaded live-check rule index and option-group data
     * @param tableRooster roster entries and the selected army
     * @param xml loaded army XML metadata and rule definitions
     * @return the legacy HTML validation messages, or an empty string when no violation is found.
     */
    public static String doRulesLiveCheck(LiveCheckRules liveRules, RosterData tableRooster, XMLDatabase xml) {
        return doRulesLiveValidation(liveRules, tableRooster, xml).toHtml();
    }

    /**
     * Runs interactive checks and returns classified issues plus advisory minimum ranges.
     * @param liveRules preloaded live-check rule index and option-group data
     * @param tableRooster roster entries and the selected army
     * @param xml loaded army XML metadata and rule definitions
     * @return runs interactive checks and returns classified issues plus advisory minimum ranges.
     */
    public static ValidationResult doRulesLiveValidation(LiveCheckRules liveRules, RosterData tableRooster, XMLDatabase xml) {
        ValidationResult result = new ValidationResult();
        if (xml.getCheckState("RuleBasedChecks")) {
            tableRooster = fillUnitType(tableRooster, xml);

            RosterCheckLookup rcl = new RosterCheckLookup();
            List<Entry> entries = rcl.lookupValues(tableRooster, xml, liveRules.getOptionGroups());

            List<int[]> ranges = new ArrayList<>();
            String nameErrors = checkRulesOptionNameUnit(entries, tableRooster, liveRules.rulesOptionNameUnit, liveRules.rules, xml, true, liveRules, ranges);
            appendLiveIssues(result, nameErrors, ranges);
            ranges.clear();
            String typeErrors = checkRulesOptionTypeUnit(entries, tableRooster, liveRules.rulesOptionTypeUnit, xml, liveRules, ranges);
            appendLiveIssues(result, typeErrors, ranges);
            result.add(ValidationIssue.Code.OTHER, checkRulesOptionGroupUnit(entries, tableRooster, liveRules.rulesOptionGroupUnit, liveRules.rules, xml));
            result.add(ValidationIssue.Code.OTHER, checkRulesUnitUnit(tableRooster, liveRules.rulesUnitUnit, xml));
        }
        result.add(ValidationIssue.Code.OTHER, checkRuneCombinations(tableRooster, xml));

        return result;
    }

    /**
     * Adds a live-check HTML fragment to the result and associates any minimum-occurrence ranges with its issue.
     * @param result the result
     * @param html the html
     * @param minimumRanges mutable ranges in which minimum occurrence messages are advisory
     */
    private static void appendLiveIssues(ValidationResult result, String html, List<int[]> minimumRanges) {
        int offset = 0;
        for (int[] range : minimumRanges) {
            result.add(ValidationIssue.Code.OTHER, html.substring(offset, range[0]));
            result.add(ValidationIssue.Code.MIN_OCCURRENCE, html.substring(range[0], range[1]));
            offset = range[1];
        }
        result.add(ValidationIssue.Code.OTHER, html.substring(offset));
    }

    /**
     * Checks selected item totals against XML occurrence constraints and formats violations.
     * @param tableRooster roster entries and the selected army
     * @param xml loaded army XML metadata and rule definitions
     * @return the legacy HTML validation messages, or an empty string when no violation is found.
     */
    public static String doItemCountCheck(RosterData tableRooster, XMLDatabase xml) {
        StringBuilder result = new StringBuilder();
        Map<String, Integer> map = new HashMap<>();

        for (int i = 0, len = tableRooster.data.size(); i < len; i++) {

            String optionsCsv = RosterChecks.multilineToOptions((String) tableRooster.data.get(i).unitOptions);
            String mount = Utils.getMountFromOptionsList(tableRooster.data.get(i).unitName, optionsToList(optionsCsv), xml);
            List<String> descOptions = Utils.parseDescriptionForOptions(xml.getDescriptionForUnit(tableRooster.data.get(i).unitName), xml);
            for (int desc = 0, len2 = descOptions.size(); desc < len2; desc++) {
                optionsCsv += descOptions.get(desc) + ";";
            }

            if (!mount.isEmpty()) {
                List<String> mountOptions = Utils.parseDescriptionForOptions(xml.getDescriptionForMount(mount), xml);
                for (int desc = 0, len2 = mountOptions.size(); desc < len2; desc++) {
                    optionsCsv += mountOptions.get(desc) + ";";
                }
            }

            String[] options = optionsCsv.split(";");
            for (int o = 0, len2 = options.length; o < len2; o++) {
                String itemID = options[o];
                Boolean perModel = false;
                try {
                    itemID = xml.getItemsValue(options[o], "id").get(0);
                    perModel = Boolean.parseBoolean(xml.getItemsValue(options[o], "perModel").get(0));
                } catch (Exception e) {
                }
                if (map.get(itemID) != null) {
                    Integer cnt = map.get(itemID);
                    if (perModel) {
                        cnt = cnt + Integer.parseInt(tableRooster.data.get(i).unitAmount);
                    } else {
                        cnt++;
                    }
                    map.put(itemID, cnt);
                } else {
                    if (perModel) {
                        map.put(itemID, Integer.parseInt(tableRooster.data.get(i).unitAmount));
                    } else {
                        map.put(itemID, 1);
                    }

                }
            }
        }

        for (String key : map.keySet()) {
            Integer value = map.get(key);
            List<String> maxOccurence = xml.getItemsValueById(key, "maxOccurence");
            if (maxOccurence.size() > 0) {
                Integer max = Integer.parseInt(maxOccurence.get(0));
                if (value > max) {
                    List<String> itemList = xml.getItemsByID(key);
                    result.append("&bull; <b>").append(itemList.toString()).append("</b> appears more then ").append(max).append(" times [").append(value).append("x].<br>");
                }
            }
        }

        return result.toString().trim();
    }

    /**
     * Converts internal rule terms into readable text for validation output.
     * @param term the term
     * @return the readable form of the supplied internal rule term.
     */
    public static String formatRuleTerm(String term) {
        String result = term;

        if (term.contains("|")) {
            term = "<b>" + term.replace("|", "</b>|<b>") + "</b>";
        }

        term = term.replace("|", " or ").replace(":", "").replace(".", "");

        return term;
    }

    /**
     * Searches for text within a source string, optionally lowercasing both sides.
     * @param source text in which a rule term is sought
     * @param searchString the search string
     * @param toLower whether both values should be normalized to lowercase
     * @return {@code true} when the search text occurs in the source string under the requested case handling.
     */
    public static boolean findSubString(String source, String searchString, boolean toLower) {
        boolean result
                = false;

        class SearchTerm {

            String searchString;
            String contolChar;
        }

        if (!source.isEmpty()
                && !searchString.isEmpty()) {
            String sourceTmp = source;
            String searchStringTmp = searchString;
            String controlChar = searchString.substring(0, 1);

            if (toLower) {
                sourceTmp = source.toLowerCase();
                searchStringTmp = searchString.toLowerCase();
            }

            List<SearchTerm> searchStrings = new ArrayList<>();
            if (searchStringTmp.indexOf("|") > -1) {
                for (String searchPart : searchStringTmp.split("\\|")) {
                    SearchTerm searchTerm = new SearchTerm();
                    searchTerm.contolChar = searchPart.substring(0, 1);
                    if (!searchTerm.contolChar.equals(":") && !searchTerm.contolChar.equals(".")) {
                        searchTerm.contolChar = "";
                    }
                    searchTerm.searchString = searchPart.substring(0, searchPart.length()).replace(".", "").replace(":", "");
                    searchStrings.add(searchTerm);
                }
            }

            if (searchStrings.isEmpty()) {
                SearchTerm searchTerm = new SearchTerm();
                searchTerm.contolChar = controlChar;
                searchTerm.searchString = searchStringTmp;
                searchStrings.add(searchTerm);
            }

            for (int i = 0, len = searchStrings.size(); i < len; i++) {
                switch (searchStrings.get(i).contolChar) {
                    case ".": {
                        result = sourceTmp.equals(searchStrings.get(i).searchString.substring(1, searchStrings.get(i).searchString.length()));
                        break;
                    }
                    case ":": {
                        result = sourceTmp.contains(searchStrings.get(i).searchString.substring(1, searchStrings.get(i).searchString.length()));
                        break;
                    }
                    default: {
                        result = sourceTmp.startsWith(searchStrings.get(i).searchString);
                        break;
                    }
                }

                if (result) {
                    break;
                }

            }

        }

        return result;
    }

    /**
     * Performs the legacy variant of substring matching used by rule-term evaluation.
     * @param source text in which a rule term is sought
     * @param searchString the search string
     * @param toLower whether both values should be normalized to lowercase
     * @return {@code true} when the legacy substring comparison finds a match.
     */
    public static boolean findSubString2(String source, String searchString, boolean toLower) {
        boolean result
                = false;

        class SearchTerm {

            String searchString;
            String contolChar;
        }

        if (!source.isEmpty() && !searchString.isEmpty()) {
            String sourceTmp = source;
            String searchStringTmp = searchString;
            String controlChar = searchString.substring(0, 1);

            if (toLower) {
                sourceTmp = source.toLowerCase();
                searchStringTmp = searchString.toLowerCase();
            }

            List<SearchTerm> searchStrings = new ArrayList<>();
            if (searchStringTmp.indexOf("|") != -1) {
                for (String searchPart : searchStringTmp.split("\\|")) {
                    SearchTerm searchTerm = new SearchTerm();
                    searchTerm.contolChar = searchPart.substring(0, 1);
                    if (!searchTerm.contolChar.equals(":") && !searchTerm.contolChar.equals(".")) {
                        searchTerm.contolChar = "";
                    }
                    searchTerm.searchString = searchPart.substring(0, searchPart.length()).replace(".", "").replace(":", "");
                    searchStrings.add(searchTerm);
                }
            }

            if (searchStrings.size() == 0) {
                SearchTerm searchTerm = new SearchTerm();
                searchTerm.contolChar = controlChar;
                searchTerm.searchString = searchStringTmp;
                searchStrings.add(searchTerm);
            }

            for (int i = 0, len = searchStrings.size(); i < len; i++) {
                switch (searchStrings.get(i).contolChar) {
                    case ".": {
                        result = sourceTmp.equals(searchStrings.get(i).searchString.substring(1, searchStrings.get(i).searchString.length()));
                        break;
                    }
                    case ":": {
                        result = sourceTmp.contains(searchStrings.get(i).searchString.substring(1, searchStrings.get(i).searchString.length()));
                        break;
                    }
                    default: {
                        result = sourceTmp.startsWith(searchStrings.get(i).searchString);
                        break;
                    }
                }

                if (result) {
                    break;
                }

            }

        }

        return result;
    }

    /**
     * Removes search-only formatting characters before rule-term comparison.
     * @param search text to search for in options or rules
     * @return the search text with comparison-only formatting characters removed.
     */
    public static String removeSearchChar(String search) {
        String result;

        switch (search.substring(0, 1)) {
            case ".": {
                result = search.substring(1, search.length());
                break;
            }
            case ":": {
                result = search.substring(1, search.length());
                break;
            }
            default: {
                result = search;
                break;
            }
        }

        return formatRuleTerm(result);
    }

    /**
     * Splits semicolon-delimited roster options into individual strings.
     * @param options selected options in semicolon-delimited roster form
     * @return the individual options in source order.
     */
    public static List<String> optionsToList(String options) {
        List<String> result = new ArrayList<>();

        for (String option : StringUtils.split(options, ";")) {
            result.add(option);
        }

        return result;
    }

    /**
     * Converts delimited option text into the legacy object-list representation.
     * @param options selected options in semicolon-delimited roster form
     * @return the legacy object-list representation of the delimited options.
     */
    public static List<Object> optionsToObjectList(String options) {
        List<Object> result = new ArrayList<>();

        if (!options.isEmpty()) {
            for (String option : StringUtils.split(options, ";")) {
                result.add(option);
            }
        }

        return result;
    }

    /**
     * Tests whether a search term occurs in delimited or pre-split options using the requested case behavior.
     * @param options selected options in semicolon-delimited roster form
     * @param searchString the search string
     * @param toLower whether both values should be normalized to lowercase
     * @return {@code true} when a selected option contains the search term under the requested case handling.
     */
    public static boolean findSubStringInOptionList(String options, String searchString, boolean toLower) {
        List<String> optionList = optionsToList(options);

        for (int i = 0, len = optionList.size(); i < len; i++) {
            if (findSubString(optionList.get(i), searchString, toLower)) {
                return true;
            }
        }

        return false;
    }

    /**
     * Tests whether a search term occurs in delimited or pre-split options using the requested case behavior.
     * @param optionList the option list
     * @param searchString the search string
     * @param toLower whether both values should be normalized to lowercase
     * @return {@code true} when a search term occurs in delimited or pre-split options using the requested case behavior.
     */
    public static boolean findSubStringInOptionList(List<String> optionList, String searchString, boolean toLower) {
        for (int i = 0, len = optionList.size(); i < len; i++) {
            if (findSubString(optionList.get(i), searchString, toLower)) {
                return true;
            }
        }

        return false;
    }

    /**
     * Validates rune-combination restrictions against the army XML rules.
     * @param tableRooster roster entries and the selected army
     * @param xml loaded army XML metadata and rule definitions
     * @return the legacy HTML validation messages, or an empty string when no violation is found.
     */
    public static String checkRuneCombinations(RosterData tableRooster, XMLDatabase xml) {
        StringBuilder sb = new StringBuilder();

        if (tableRooster.armyName == null) {
            return "";
        }

        if ((tableRooster.armyName.toLowerCase().startsWith("dwarfs") && xml.getGameSystem().toLowerCase().startsWith("warhammerce"))
                || (tableRooster.armyName.toLowerCase().startsWith("[tow] dwarfen") && xml.getGameSystem().toLowerCase().startsWith("warhammer the old world"))) {
            Map<String, Integer> checkRW = new HashMap<>();
            Map<String, Integer> checkRA = new HashMap<>();
            Map<String, Integer> checkRT = new HashMap<>();
            Map<String, Integer> checkRB = new HashMap<>();
            Map<String, Integer> checkRE = new HashMap<>();
            Boolean masterRunesRW = false;
            Boolean masterRunesRA = false;
            Boolean masterRunesRT = false;
            Boolean masterRunesRB = false;
            Boolean masterRunesRE = false;

            List<String> runeTypes = new ArrayList<>();
            runeTypes.add("rw");
            runeTypes.add("ra");
            runeTypes.add("rt");
            runeTypes.add("rb");
            runeTypes.add("re");

            for (int i = 0, len = tableRooster.data.size(); i < len; i++) {
                String unitname = RosterChecks.multilineToOptions(tableRooster.data.get(i).unitName);
                String options = RosterChecks.multilineToOptions(tableRooster.data.get(i).unitOptions);
                List<String> unitRuneListRW = new ArrayList<>();
                List<String> unitRuneListRA = new ArrayList<>();
                List<String> unitRuneListRT = new ArrayList<>();
                List<String> unitRuneListRB = new ArrayList<>();
                List<String> unitRuneListRE = new ArrayList<>();

                int unitMasterRunesRW = 0;
                int unitMasterRunesRA = 0;
                int unitMasterRunesRT = 0;
                int unitMasterRunesRB = 0;
                int unitMasterRunesRE = 0;

                for (String option : StringUtils.split(options, ";")) {
                    String itemName = Utils.removeExtentionFromOption(option);
                    String type = xml.getEquipmentTypeforUnit(unitname, option).toLowerCase();
                    if (runeTypes.contains(type) && !itemName.isEmpty()) {
                        if (type.equals("rw")) {
                            unitRuneListRW.add(itemName);
                            if (itemName.toLowerCase().contains("master rune")) {
                                unitMasterRunesRW++;
                            }
                        }
                        if (type.equals("ra")) {
                            unitRuneListRA.add(itemName);
                            if (itemName.toLowerCase().contains("master rune")) {
                                unitMasterRunesRA++;
                            }
                        }
                        if (type.equals("rt")) {
                            unitRuneListRT.add(itemName);
                            if (itemName.toLowerCase().contains("master rune")) {
                                unitMasterRunesRT++;
                            }
                        }
                        if (type.equals("rb")) {
                            unitRuneListRB.add(itemName);
                            if (itemName.toLowerCase().contains("master rune")) {
                                unitMasterRunesRB++;
                            }
                        }
                        if (type.equals("re")) {
                            unitRuneListRE.add(itemName);
                            if (itemName.toLowerCase().contains("master rune")) {
                                unitMasterRunesRE++;
                            }
                        }
                    }

                }

                if (unitMasterRunesRW > 1) {
                    masterRunesRW = true;
                }
                if (unitMasterRunesRA > 1) {
                    masterRunesRA = true;
                }
                if (unitMasterRunesRT > 1) {
                    masterRunesRT = true;
                }
                if (unitMasterRunesRB > 1) {
                    masterRunesRW = true;
                }
                if (unitMasterRunesRE > 1) {
                    masterRunesRE = true;
                }

                Collections.sort(unitRuneListRW);
                Collections.sort(unitRuneListRA);
                Collections.sort(unitRuneListRT);
                Collections.sort(unitRuneListRB);
                Collections.sort(unitRuneListRE);

                //runic weapons
                if (unitRuneListRW.size() > 0) {
                    String runeString = "";
                    for (int r = 0, len2 = unitRuneListRW.size(); r < len2; r++) {
                        runeString += unitRuneListRW.get(r) + ";";
                    }
                    if (!runeString.isEmpty()) {
                        if (!checkRW.containsKey(runeString)) {
                            checkRW.put(runeString, 1);
                        } else {
                            int c = checkRW.get(runeString) + 1;
                            checkRW.replace(runeString, c);
                        }
                    }
                }

                //runic armor
                if (unitRuneListRA.size() == 1 && unitRuneListRA.get(0).toLowerCase().equals("rune of stone")) {

                } else if (unitRuneListRA.size() > 0) {
                    String runeString = "";
                    for (int r = 0, len2 = unitRuneListRA.size(); r < len2; r++) {
                        runeString += unitRuneListRA.get(r) + ";";
                    }
                    if (!runeString.isEmpty()) {
                        if (!checkRA.containsKey(runeString)) {
                            checkRA.put(runeString, 1);
                        } else {
                            int c = checkRA.get(runeString) + 1;
                            checkRA.replace(runeString, c);
                        }
                    }
                }

                //runic talisman
                if (unitRuneListRT.size() > 0) {
                    String runeString = "";
                    for (int r = 0, len2 = unitRuneListRT.size(); r < len2; r++) {
                        runeString += unitRuneListRT.get(r) + ";";
                    }
                    if (!runeString.isEmpty()) {
                        if (!checkRT.containsKey(runeString)) {
                            checkRT.put(runeString, 1);
                        } else {
                            int c = checkRT.get(runeString) + 1;
                            checkRT.replace(runeString, c);
                        }
                    }
                }

                //runic banner
                if (unitRuneListRB.size() > 0) {
                    String runeString = "";
                    for (int r = 0, len2 = unitRuneListRB.size(); r < len2; r++) {
                        runeString += unitRuneListRB.get(r) + ";";
                    }
                    if (!runeString.isEmpty()) {
                        if (!checkRB.containsKey(runeString)) {
                            checkRB.put(runeString, 1);
                        } else {
                            int c = checkRB.get(runeString) + 1;
                            checkRB.replace(runeString, c);
                        }
                    }
                }

                //runic engineering
                if (unitRuneListRE.size() > 0) {
                    String runeString = "";
                    for (int r = 0, len2 = unitRuneListRE.size(); r < len2; r++) {
                        runeString += unitRuneListRE.get(r) + ";";
                    }
                    if (!runeString.isEmpty()) {
                        if (!checkRE.containsKey(runeString)) {
                            checkRE.put(runeString, 1);
                        } else {
                            int c = checkRE.get(runeString) + 1;
                            checkRE.replace(runeString, c);
                        }
                    }
                }

            }

            for (Map.Entry<String, Integer> entry : checkRW.entrySet()) {
                if (optionsToList(entry.getKey()).size() > 3) {
                    sb.append("&bull; You are using more than 3 weapon runes: <i>" + entry.getKey() + "</i><br>");
                } else if (entry.getValue() > 1) {
                    sb.append("&bull; Weapon rune combination <i>" + entry.getKey() + "</i> is used more than once!<br>");
                }
            }
            for (Map.Entry<String, Integer> entry : checkRA.entrySet()) {
                if (optionsToList(entry.getKey()).size() > 3) {
                    sb.append("&bull; You are using more than 3 armour runes: <i>" + entry.getKey() + "</i><br>");
                } else if (entry.getValue() > 1) {
                    sb.append("&bull; Armour rune combination <i>" + entry.getKey() + "</i> is used more than once!<br>");
                }
            }
            for (Map.Entry<String, Integer> entry : checkRT.entrySet()) {
                if (optionsToList(entry.getKey()).size() > 3) {
                    sb.append("&bull; You are using more than 3 talisman runes: <i>" + entry.getKey() + "</i><br>");
                } else if (entry.getValue() > 1) {
                    sb.append("&bull; Talisman rune combination <i>" + entry.getKey() + "</i> is used more than once!<br>");
                }
            }
            for (Map.Entry<String, Integer> entry : checkRB.entrySet()) {
                if (optionsToList(entry.getKey()).size() > 3) {
                    sb.append("&bull; You are using more than 3 banner runes: <i>" + entry.getKey() + "</i><br>");
                } else if (entry.getValue() > 1) {
                    sb.append("&bull; Banner rune combination <i>" + entry.getKey() + "</i> is used more than once!<br>");
                }
            }
            for (Map.Entry<String, Integer> entry : checkRE.entrySet()) {
                if (optionsToList(entry.getKey()).size() > 3) {
                    sb.append("&bull; You are using more than 3 engineering runes: <i>" + entry.getKey() + "</i><br>");
                } else if (entry.getValue() > 1) {
                    sb.append("&bull; Engineering rune combination <i>" + entry.getKey() + "</i> is used more than once!<br>");
                }
            }

            if (masterRunesRA) {
                sb.append("&bull; Only one <b>armour master rune</b> per item is allowed!<br>");
            }
            if (masterRunesRB) {
                sb.append("&bull; Only one <b>banner master rune</b> per item is allowed!<br>");
            }
            if (masterRunesRT) {
                sb.append("&bull; Only one <b>talisman master rune</b> per item is allowed!<br>");
            }
            if (masterRunesRW) {
                sb.append("&bull; Only one <b>weapon master rune</b> per item is allowed!<br>");
            }
            if (masterRunesRE) {
                sb.append("&bull; Only one <b>engineering master rune</b> per item is allowed!<br>");
            }
        }
        return sb.toString();
    }

    /**
     * Runs the legacy command-line validation entry point.
     * @param args command-line arguments; unused by this entry point
     */
    public static void main(String[] args) {


        /*
        System.out.println(RosterChecks.findSubString("Dies ist ein Test", "ein", true));
        System.out.println(RosterChecks.findSubString("Dies ist ein Test", "ein.", true));
        System.out.println(RosterChecks.findSubString("Dies ist ein Test", "ein:", true));
        System.out.println(RosterChecks.findSubString("Dies ist ein Test", "Dies ist ein Test", true));
        System.out.println("");
        System.out.println(RosterChecks.findSubStringInOptionList("Greatsword;Standard;Banner of Might", "Might", true));
        System.out.println(RosterChecks.findSubStringInOptionList("Greatsword;Standard;Banner of Might", "Might.", true));
        System.out.println(RosterChecks.findSubStringInOptionList("Greatsword;Standard;Banner of Might", "Might:", true));
        System.out.println(RosterChecks.findSubStringInOptionList("Greatsword;Standard;Banner of Might", "Banner of Might", true));
         */

 /*
        StringBuilder sb = new StringBuilder();
        sb.append("###Dwarfs###\n");
        sb.append("lord|Lord|1|General;Shield;Master Rune of Flight;Master Rune of Skalf Blackhammer;Rune of Speed#1;Rune of Speed#2;|185.0|fb3a1d82-537f-4270-9da8-fb3f6e116d98||||\n");
        sb.append("core|Warrior|15|Rune of Sanctuary#1;Rune of Stoicism;Rune of Battle#1;|190.0|93131c26-7124-45c6-8fa4-d1a8595417be||||\n");
        sb.append("core|Warrior|15|Rune of Sanctuary#2;Rune of Stoicism;Rune of Battle#1;|190.0|93131c26-7124-45c6-8fa4-d1a8595417be||||\n");
        
        XMLDatabase xml = new XMLDatabase(Utils.getDataDirectory(), "whce_dwarfs", true);
        RosterChecks rst = new RosterChecks();
        RosterData rosterData = Utils.getRosterDataRST(sb.toString());
        
        String chk = rst.checkRuneCombinations(rosterData, xml);
        System.out.println(chk);
         */
    }

}
