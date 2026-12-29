package ovaron.roster;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Vector;
import ovaron.model.DetailCost;
import ovaron.roster.RosterChecks;
import ovaron.model.RosterData;
import ovaron.model.Row;
import ovaron.util.Utils;
import ovaron.model.XMLDatabase;
import static ovaron.roster.RosterChecks.optionsToList;

/**
 * Calculates category costs and composition slots for a roster.
 *
 * <p>Calculations use unit, equipment and category definitions from
 * {@link ovaron.model.XMLDatabase} and the selected rows in
 * {@link ovaron.model.RosterData}. Results are shared by roster display,
 * validation and export code.</p>
 */
public final class RosterCostCalculator {
    /**
     * Prevents instantiation of this static roster-cost calculation utility.
     */
    private RosterCostCalculator() {
    }

    /**
     * Counts composition slots using unit profiles and categories; character units and war machines each contribute at most one shared slot.
     * @param tableRooster the roster being processed
     * @param xml the loaded army datafile and its schema-backed metadata
     * @return counts composition slots using unit profiles and categories; character units and war machines each contribute at most one shared slot.
     */
    public static int getUnitSlots(RosterData tableRooster, XMLDatabase xml) {
        int unitSlots = 0;
        boolean hasCharacters = false;
        boolean hasWarmachines = false;

        for (int i = 0; i < tableRooster.data.size(); i++) {
            String unitName = RosterChecks.multilineToOptions(tableRooster.data.get(i).unitName);
            Vector<Vector<String>> profile = xml.getProfileForUnit(unitName, tableRooster.data.get(i).unitOptions);
            for (int k = 0; k < profile.size(); k++) {
                Vector<String> row = profile.get(k);
                if (!Utils.toLowerCase(unitName).startsWith("detachment")) {
                    String unitType = Utils.toLowerCase(row.get(11));
                    String unitCategory = Utils.toLowerCase(xml.getCategoryForUnit(unitName));
                    if (unitCategory.equals("lord") || unitCategory.equals("hero")) {
                        hasCharacters = true;
                    } else if (unitType.equals("warm")) {
                        hasWarmachines = true;
                    } else if (!unitType.equals("-")) {
                        unitSlots++;
                        break;
                    }
                }
            }
        }

        if (hasCharacters) {
            unitSlots++;
        }
        if (hasWarmachines) {
            unitSlots++;
        }
        return unitSlots;
    }

    /**
     * Returns the zero-based position of a category in the army datafile order, or zero when it is not found.
     * @param category the army datafile category name
     * @param xml the loaded army datafile and its schema-backed metadata
     * @return the zero-based position of a category in the army datafile order, or zero when it is not found.
     */
    public static int getCategoryNo(String category, XMLDatabase xml) {
        int result = 0;
        for (int i = 0; i < xml.categoryDescription.categoryInfo.size(); i++) {
            if (xml.categoryDescription.categoryInfo.get(i).categoryName.equals(category)) {
                result = i;
                break;
            }
        }
        return result;
    }

    /**
     * Aggregates detail costs and rule-based cost affiliations by XML-defined category, then appends applicable slot and total values.
     * @param tableRooster the roster being processed
     * @param xml the loaded army datafile and its schema-backed metadata
     * @return aggregates detail costs and rule-based cost affiliations by XML-defined category, then appends applicable slot and total values.
     */
    public static Vector<String> calculateCosts(RosterData tableRooster, XMLDatabase xml) {
        Vector<String> result = new Vector<>();
        int categoryCount = xml.categoryDescription.categoryInfo.size();
        double[] costsList = new double[categoryCount];
        Map<String, Integer> categoryIndexes = new HashMap<>();
        for (int i = 0; i < categoryCount; i++) {
            categoryIndexes.put(xml.categoryDescription.categoryInfo.get(i).categoryName, i);
        }

        double reduceSum = 0.0;
        for (int i = 0; i < tableRooster.data.size(); i++) {
            Row row = tableRooster.data.get(i);
            String unitName = RosterChecks.multilineToOptions(row.unitName);
            String type = xml.getCategoryForUnit(unitName);

            List<String> descOptions = Utils.parseDescriptionForOptions(xml.getDescriptionForUnit(unitName), xml);
            StringBuilder optionsBuilder = new StringBuilder(RosterChecks.multilineToOptions(row.unitOptions));
            for (String descOption : descOptions) {
                optionsBuilder.append(descOption).append(';');
            }

            List<String> unitOptions = optionsToList(optionsBuilder.toString());
            String mount = Utils.getMountFromOptionsList(unitName, unitOptions, xml);
            if (!mount.isEmpty()) {
                List<String> mountOptions = Utils.parseDescriptionForOptions(xml.getDescriptionForMount(mount), xml);
                for (String mountOption : mountOptions) {
                    optionsBuilder.append(mountOption).append(';');
                }
            }

            String options = optionsBuilder.toString();
            List<Object> objList = RosterChecks.optionsToObjectList(options);
            String mountName = Utils.getMountFromOptions(unitName, objList, xml);
            boolean mountAlsoCountsToRidersCategory = Boolean.valueOf(xml.getMountAlsoCountsToRidersCategory(mountName));
            String mountCostCategory = mountAlsoCountsToRidersCategory ? xml.getMountCostCategory(mountName) : "";

            for (DetailCost detailCost : row.detailCosts) {
                double detailCostValue = Double.parseDouble(detailCost.getCosts());
                int categoryNo = categoryIndexes.getOrDefault(detailCost.getCategory(), 0);
                costsList[categoryNo] += detailCostValue;
                if (mountAlsoCountsToRidersCategory && detailCost.getCategory().equals(mountCostCategory)) {
                    int cat = categoryIndexes.getOrDefault(type, 0);
                    costsList[cat] += detailCostValue;
                    reduceSum += detailCostValue;
                }
            }

            List<String> extraCostAffiliation = RosterChecks.doRulesCheckForCostAffiliation(row.unitName, options, xml);
            if (extraCostAffiliation.size() > 0) {
                for (int c = 0; c < extraCostAffiliation.size(); c++) {
                    String costCategory = extraCostAffiliation.get(c);
                    double unitCosts = Double.parseDouble(row.unitCosts);
                    if (costCategory.startsWith("§§§")) {
                        costCategory = costCategory.replace("§§§", "");
                        int categoryOriginal = categoryIndexes.getOrDefault(xml.getCategoryForUnit(row.unitName), 0);
                        costsList[categoryOriginal] -= unitCosts;
                        reduceSum = reduceSum - unitCosts;
                    }
                    int categoryNo = categoryIndexes.getOrDefault(costCategory, 0);
                    costsList[categoryNo] += unitCosts;
                    reduceSum = reduceSum + unitCosts;
                }
            }
        }

        double sum = 0;
        for (double categoryCost : costsList) {
            result.add(Double.toString(categoryCost));
            sum += categoryCost;
        }

        sum = sum - reduceSum;
        if (xml.getGameSystem().toLowerCase().equals("warhammerce")) {
            result.add(Integer.toString(getUnitSlots(tableRooster, xml)));
        }
        result.add(String.valueOf(sum));
        return result;
    }

    /**
     * Recalculates the roster before returning its complete points total; temporarily disables GUI behavior while doing the calculation.
     * @param tableRooster roster entries whose costs are to be recalculated
     * @param xml the loaded army datafile and its schema-backed metadata
     * @return recalculates the roster before returning its complete points total; temporarily disables GUI behavior while doing the calculation.
     */
    public static String getCompleteCosts(RosterData tableRooster, XMLDatabase xml) {
        boolean useGUI = xml.useGUI;
        xml.useGUI = false;
        RosterChecks.recalculateRooster(tableRooster, xml);
        Vector<String> calculation = calculateCosts(tableRooster, xml);
        String completeCosts = "0";
        int lines = calculation.size();

        if (xml.getGameSystem().toLowerCase().equals("warhammerce")) {
            lines = lines - 2;
        } else {
            lines = lines - 1;
        }
        if (xml.getGameSystem().toLowerCase().equals("warhammerce")) {
            completeCosts = calculation.get(lines + 1);
        } else {
            completeCosts = calculation.get(lines);
        }

        xml.useGUI = useGUI;
        return completeCosts;
    }
}
