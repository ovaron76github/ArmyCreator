package ovaron.server;

import java.util.ArrayList;
import java.util.Hashtable;
import java.util.List;
import java.util.Vector;
import org.apache.commons.lang3.StringUtils;
import ovaron.roster.RosterChecks;
import ovaron.model.RosterData;
import ovaron.model.Row;
import ovaron.util.Utils;
import ovaron.model.XMLDatabase;
import ovaron.rules.LiveCheckRules;
import ovaron.roster.ValidationIssue;
import ovaron.roster.ValidationResult;

/**
 * Provides validation and option-check operations for HTTP endpoints.
 *
 * <p>The service reuses the roster rules and XML army data shared with the
 * desktop editor. Its live-check results are consumed by AConline and must
 * retain the established response behavior.</p>
 */
final class RosterValidationService {
    /**
     * Sums the costs of selected magical equipment for the requested unit.
     *
     * @param unitName unit whose equipment is being checked
     * @param options semicolon-delimited selected option names
     * @param xml army rules and equipment database
     * @return total cost of selected magical options
     */
    public Double getOptionlistMagicCosts(String unitName, String options, XMLDatabase xml) {
        double optionCosts = 0;

        boolean magicSelected = RosterChecks.isMagicItemSelected(unitName, options, xml);
        for (String option : StringUtils.split(options, ";")) {
            String type = xml.getEquipmentTypeforUnit(unitName, option);

            boolean isMagicalOption;
            if (magicSelected) {
                List<String> magicTypeList = new ArrayList<>();
                magicTypeList.add("B");
                magicTypeList.add("RB");
                isMagicalOption = xml.checkIfOptionTypeIsMagical(StringUtils.upperCase(type), true, magicTypeList);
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
     * Determines whether the loaded database uses the WarhammerCE ruleset.
     *
     * @param xml army rules database
     * @return {@code true} when its game-system name contains {@code WarhammerCE}
     */
    public boolean isWarhammerCE(XMLDatabase xml) {
        return StringUtils.lowerCase(xml.getGameSystem()).contains("warhammerce");
    }

    /**
     * Counts selected options by their equipment type.
     *
     * @param unitName unit whose equipment types are queried
     * @param options semicolon-delimited selected option names
     * @param xml army equipment database
     * @return map from equipment type to number of selected options of that type
     */
    public Hashtable getOptionlistCategoryCount(String unitName, String options, XMLDatabase xml) {
        Hashtable hash = new Hashtable();

        for (String option : options.split(";")) {
            option = Utils.getNameFromString(option);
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
     * Builds HTML warnings when an option type restricted to one selection occurs multiple times.
     *
     * @param unitName unit name included in any warning
     * @param options semicolon-delimited selected option names
     * @param xml army rules database used to identify restricted types
     * @return HTML warning text, or an empty string when no type-count rule is violated
     */
    public String checkTypeCount(String unitName, String options, XMLDatabase xml) {
        StringBuilder sb = new StringBuilder();

        Hashtable hash = getOptionlistCategoryCount(unitName, options, xml);
        hash.keySet().stream().forEach((type) -> {
            String sType = (String) type;
            int count = (int) hash.get(type);
            if ((count > 1) && (RosterChecks.shouldBeCheckedOptionType(sType, xml))) {
                sb.append("Unit <b>").append(unitName).append("</b>: Too many options with type ").append(type).append(" (").append(count).append(").<br>");
            }
        });

        return sb.toString();
    }

    /**
     * Checks other roster rows for the same item, including configured alternative names.
     *
     * @param itemName item being considered
     * @param actualUUID identifier of the current row, which is excluded from the search
     * @param roster roster whose other rows are searched
     * @param xml army database providing item aliases
     * @return {@code true} if another row already contains this item
     */
    public boolean isItemAlreadyUsed(String itemName, String actualUUID, RosterData roster, XMLDatabase xml) {
        boolean checkResult = false;

        for (int i = 0; i < roster.data.size(); i++) {

            if (!roster.data.get(i).id.equals(actualUUID)) {
                String options = RosterChecks.multilineToOptions(roster.data.get(i).unitOptions);

                for (String option : options.split(";")) {
                    Vector<String> optionAlternativeName = xml.getItemAlternativeNames(option);
                    if ((option.equals(itemName) || optionAlternativeName.indexOf(itemName) != -1) && (!StringUtils.lowerCase(itemName.trim()).endsWith("(c)"))) {
                        checkResult = true;
                        return checkResult;
                    }
                }
            }
        }

        return checkResult;
    }

    /**
     * Tests whether the localized standard-bearer option is among the selections.
     *
     * @param options semicolon-delimited selected option names
     * @param xml army database providing the roster language
     * @return {@code true} when the localized standard option is selected
     */
    public boolean isStandardSelected(String options, XMLDatabase xml) {
        boolean checkResult = false;

        for (String option : options.split(";")) {
            option = Utils.getNameFromString(option);
            if (StringUtils.lowerCase(option).trim().equals(Utils.getTextForStandard(xml.getLanguage()))) {
                checkResult = true;
                break;
            }

        }

        return checkResult;
    }

    /**
     * Determines whether the unit or one of its selected mounts has cavalry type.
     *
     * @param options semicolon-delimited selected option names
     * @param unitName unit whose profile and mounts are inspected
     * @param xml army rules database
     * @return {@code true} when barding is allowed by a cavalry profile
     */
    public boolean isBardingAllowed(String options, String unitName, XMLDatabase xml) {
        boolean checkResult = false;

        Vector<Vector<String>> tmp = xml.getProfileForUnit(unitName, options);
        String unitIsType = tmp.get(0).get(11).toLowerCase().trim();

        if (unitIsType.equals("cav")) {
            checkResult = true;
        } else {
            for (String option : options.split(";")) {
                option = Utils.getNameFromString(option);
                String type = xml.getEquipmentTypeforUnit(unitName, option);
                if (RosterChecks.isTypeMount(type)) {
                    String mountType = new String();
                    try {
                        Vector<Vector<String>> mntInfo = xml.getProfileForMount(option, options);
                        mountType = mntInfo.get(0).get(11);
                    } catch (Exception e) {
                    }

                    if (StringUtils.lowerCase(mountType.trim()).equals("cav")) {
                        checkResult = true;
                        break;
                    }
                }
            }
        }

        return checkResult;
    }

    /**
     * Checks the configured battle-standard restriction on additional magical equipment.
     *
     * @param unitName unit name used to identify a battle-standard bearer
     * @param options semicolon-delimited selected options; an empty value is permitted
     * @param xml army rules database containing the check setting
     * @return rule violation text, or an empty string when the restriction passes or is disabled
     */
    public String checkBattleStandardRulesOkay(String unitName, String options, XMLDatabase xml) {
        StringBuilder checkResult = new StringBuilder();
        if (xml.getCheckState("CheckBattleStandardRules")) {
            if (StringUtils.lowerCase(unitName.trim()).indexOf("battle standard") != -1 || StringUtils.lowerCase(unitName.trim()).indexOf("bsb") != -1) {
                Hashtable hash;
                if (options.length() > 0) {
                    hash = RosterChecks.getOptionlistCategoryCount(unitName, options, xml);
                } else {
                    hash = getOptionlistCategoryCount(unitName, options, xml);
                }
                int cntBanner = 0;
                try {
                    if (hash.get("B") != null) {
                        cntBanner = (int) hash.get("B");
                    }
                } catch (Exception e) {
                }
                int cntRunicBanner = 0;
                try {
                    if (hash.get("RB") != null) {
                        cntRunicBanner = (int) hash.get("RB");
                    }
                } catch (Exception e) {
                }
                if (cntBanner > 0 || cntRunicBanner > 0) {
                    hash.keySet().stream().forEach((type) -> {
                        String sType = StringUtils.upperCase((String) type);
                        int count = (int) hash.get(type);
                        if (!sType.startsWith("O") && !sType.equals("B") && !sType.equals("RB") && !RosterChecks.isTypeMount(sType) && count > 0) {
                            checkResult.append("A Battle Standard bearer with a magical banner is not allowed to get other magical equipment!\n");
                        }
                    });
                }

            }

        }
        return checkResult.toString();
    }

    /**
     * Runs the full live-validation rules and renders their findings as legacy HTML.
     *
     * @param liveRules rules loaded for the current army
     * @param amount requested unit count
     * @param unitCost unit cost supplied by the editor
     * @param item item currently being considered
     * @param unitName unit being edited
     * @param actualUUID roster row identifier used to avoid self-matching
     * @param options semicolon-delimited selected options
     * @param rstRoster current roster for cross-row checks
     * @param xml army rules and cost database
     * @return trimmed HTML validation response for existing clients
     */
    public String doLiveCheck(LiveCheckRules liveRules, String amount, String unitCost, String item, String unitName, String actualUUID, String options, RosterData rstRoster, XMLDatabase xml) {
        return doLiveValidation(liveRules, amount, unitCost, item, unitName, actualUUID, options, rstRoster, xml).toHtml().trim();
    }

    /**
     * Collects direct and live-rule findings without reducing them to HTML.
     *
     * @param liveRules rules loaded for the current army
     * @param amount requested unit count
     * @param unitCost unit cost supplied by the editor
     * @param item item currently being considered
     * @param unitName unit being edited
     * @param actualUUID roster row identifier used to avoid self-matching
     * @param options semicolon-delimited selected options
     * @param rstRoster current roster for cross-row checks
     * @param xml army rules and cost database
     * @return structured validation findings, including each issue's code and HTML text
     */
    public ValidationResult doLiveValidation(LiveCheckRules liveRules, String amount, String unitCost, String item, String unitName, String actualUUID, String options, RosterData rstRoster, XMLDatabase xml) {
        return validateLive(liveRules, amount, unitCost, item, unitName, actualUUID, options, rstRoster, xml, false);
    }

    /**
     * Applies direct checks and live rules, optionally returning as soon as a blocking check fails.
     *
     * @param liveRules rules loaded for the current army
     * @param amount requested unit count
     * @param unitCost unit cost supplied by the editor
     * @param item item currently being considered
     * @param unitName unit being edited
     * @param actualUUID roster row identifier used to avoid self-matching
     * @param options semicolon-delimited selected options
     * @param rstRoster current roster for cross-row checks
     * @param xml army rules and cost database
     * @param stopOnError whether to short-circuit after the first accumulated direct-check failure
     * @return structured findings from the checks that ran
     */
    private ValidationResult validateLive(LiveCheckRules liveRules, String amount, String unitCost, String item, String unitName, String actualUUID, String options, RosterData rstRoster, XMLDatabase xml, boolean stopOnError) {
        ValidationResult result = new ValidationResult();
        StringBuilder errorMessage = new StringBuilder();
        if (xml.getCheckState("CheckDirectChecks")) {
            String itemName = Utils.getNameFromString(item);

            String costs = RosterChecks.checkMagicOptionsCosts(unitName, options, getOptionlistMagicCosts(unitName, options, xml), xml);
            if (!costs.isEmpty()) {
                errorMessage.append("&bull; ").append(costs).append("<br>");
            }

            if (stopOnError && errorMessage.length() > 0) {
                result.add(ValidationIssue.Code.OTHER, errorMessage.toString());
                return result;
            }
            if (isWarhammerCE(xml)) {
                String errors = checkTypeCount(unitName, options, xml);
                if (!errors.isEmpty()) {
                    errorMessage.append("&bull; ").append(errors).append("<br>");
                }

                if (stopOnError && errorMessage.length() > 0) {
                    result.add(ValidationIssue.Code.OTHER, errorMessage.toString());
                    return result;
                }
                if (!itemName.isEmpty()) {
                    String type = xml.getEquipmentTypeforUnit(unitName, itemName);
                    if (!RosterChecks.allowMultibleItemAppearances(type, xml)) {
                        if (isItemAlreadyUsed(itemName, actualUUID, rstRoster, xml)) {
                            errorMessage.append("&bull; ").append("Item \"<b>" + itemName + "</b>\" already occurs in roster!").append("<br>");
                        }
                    }

                    if (stopOnError && errorMessage.length() > 0) {
                        result.add(ValidationIssue.Code.OTHER, errorMessage.toString());
                        return result;
                    }
                    if (RosterChecks.needsUnitStandardBearer(unitName, xml) && !isStandardSelected(options, xml) && StringUtils.lowerCase(type).equals("b")) {
                        errorMessage.append("&bull; ").append("Magical Banner \"<b>" + itemName + "</b>\" needs a Standard Bearer in unit!").append("<br>");
                    }
                }

                if (stopOnError && errorMessage.length() > 0) {
                    result.add(ValidationIssue.Code.OTHER, errorMessage.toString());
                    return result;
                }
                if (!isBardingAllowed(options, unitName, xml) && StringUtils.lowerCase(itemName).equals("barding")) {
                    errorMessage.append("&bull; ").append("<b>" + itemName + "</b>\" is only allowed for a selected mount of type \"Cav\" !").append("<br>");
                }

                if (stopOnError && errorMessage.length() > 0) {
                    result.add(ValidationIssue.Code.OTHER, errorMessage.toString());
                    return result;
                }
                String bsbErrors = checkBattleStandardRulesOkay(unitName, "", xml);
                if (bsbErrors.length() > 0) {
                    errorMessage.append("&bull; ").append(bsbErrors).append("<br>");
                }
            }

            if (stopOnError && errorMessage.length() > 0) {
                result.add(ValidationIssue.Code.OTHER, errorMessage.toString());
                return result;
            }
            RosterData tableRooster = new RosterData();
            tableRooster.armyName = xml.getArmyName();
            Row dataRow = new Row();

            dataRow.unitName = unitName;
            dataRow.unitAmount = amount;
            dataRow.unitOptions = options;
            dataRow.unitCosts = unitCost;
            dataRow.id = "";
            dataRow.respId = "";
            dataRow.nickName = "";
            tableRooster.data.add(dataRow);
            result.add(ValidationIssue.Code.OTHER, errorMessage.toString());
            result.addAll(RosterChecks.doRulesLiveValidation(liveRules, tableRooster, xml));
        }

        return result;
    }

    /**
     * Performs short-circuit validation for a candidate option.
     *
     * @param liveRules rules loaded for the current army
     * @param amount requested unit count
     * @param unitCost unit cost supplied by the editor
     * @param item option being tested
     * @param unitName unit being edited
     * @param actualUUID roster row identifier used to avoid self-matching
     * @param options proposed semicolon-delimited selections
     * @param rstRoster current roster for cross-row checks
     * @param xml army rules and cost database
     * @return {@code true} if no blocking live-validation issue is found
     */
    public boolean doFastLiveCheck(LiveCheckRules liveRules, String amount, String unitCost, String item, String unitName, String actualUUID, String options, RosterData rstRoster, XMLDatabase xml) {
        return !validateLive(liveRules, amount, unitCost, item, unitName, actualUUID,
                options, rstRoster, xml, true).hasBlockingLiveErrors();
    }

    /**
     * Filters a unit's equipment list to options that pass fast live validation.
     *
     * @param xml army rules, equipment, and cost database
     * @param unitName unit whose available equipment is requested
     * @param selectedOptions semicolon-delimited options already selected
     * @param amount current number of models
     * @return allowed option names terminated by semicolons, preserving database order
     */
    public String choosableOptions(XMLDatabase xml, String unitName, String selectedOptions, String amount) {
        List<String> options = xml.getEquipmentNameForUnit(unitName);
        List<String> selectedOptionsList = RosterChecks.optionsToList(selectedOptions);
        List<String> allowedOptions = new Vector<>();

        RosterData rst = new RosterData();
        LiveCheckRules liveRules = new LiveCheckRules(xml);

        for (String optionName : options) {
            if (selectedOptionsList.indexOf(optionName) == -1) {
                Boolean okay = doFastLiveCheck(liveRules, amount, xml.getBasicCostsForUnit(unitName), optionName, unitName, "", selectedOptions + optionName + ";", rst, xml);
                if (okay) {
                    if (allowedOptions.indexOf(optionName) == -1) {
                        allowedOptions.add(optionName);
                    }
                }
            } else {
                if (allowedOptions.indexOf(optionName) == -1) {
                    allowedOptions.add(optionName);
                }
            }
        }

        StringBuilder result = new StringBuilder();

        for (int i = 0; i < allowedOptions.size(); i++) {
            result.append(allowedOptions.get(i)).append(";");
        }

        return result.toString();
    }

}
