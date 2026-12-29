package ovaron.server;

import java.util.Hashtable;
import java.util.List;
import ovaron.roster.RosterChecks;
import ovaron.util.Utils;
import ovaron.model.XMLDatabase;

/**
 * Calculates the selected equipment and unit costs for server requests.
 *
 * <p>Cost data is read from {@link ovaron.model.XMLDatabase}; roster option
 * parsing is shared with the desktop implementation.</p>
 */
final class UnitCostService {
    /**
     * Calculates equipment, unit, and repeated-mount costs for an API cost request.
     *
     * <p>Roster text is consulted for {@code Nx} costs; the supplied XML database
     * provides base and equipment costs. Malformed equipment-cost data falls back
     * to the database's basic unit cost calculation.</p>
     *
     * @param unitName unit being costed
     * @param amount model count
     * @param options semicolon-delimited selected equipment
     * @param replace whether the current unit replaces an existing roster entry
     * @param rstRoster current serialized roster used to determine repeated-unit and mount counts
     * @param xml army data and cost rules
     * @return total cost formatted as a decimal string
     */
    String calculateCostValue(String unitName, String amount, String options, Boolean replace, String rstRoster, XMLDatabase xml) {
        Double costs = 0.0;

        StringBuilder sb = new StringBuilder();
        try {
            List<String> list = RosterChecks.optionsToList(options);

            for (String option : list) {
                option = Utils.getNameFromString(option);
                sb.append(option).append(";");
                String actCost = xml.getEquipmentCostForUnitEquipment(unitName, option);
                Boolean perModel = xml.isEquipmentCostPerModel(unitName, option);
                if (perModel) {
                    costs = costs + (Double.parseDouble(actCost) * Double.parseDouble(amount));
                } else {
                    costs = costs + Double.parseDouble(actCost);
                }
            }
        } catch (Exception e) {
            return xml.getBasicCostsFromCount(unitName, amount, "1");
        }

        String nxmount = "1";
        Double mountNxCosts = 0.0;

        try {

            String mountID = Utils.checkAndGetMountNxID(unitName, RosterChecks.optionsToObjectList(options), xml);

            if (!mountID.isEmpty()) {
                Hashtable hash = RosterChecks.getActualNxIDsInTable(Utils.getRosterDataRST(rstRoster), xml);
                int mNx = 1;
                try {
                    mNx = (int) hash.get(mountID) + 1;
                } catch (Exception xxx) {
                }
                String mountName = Utils.getMountFromOptions(unitName, RosterChecks.optionsToObjectList(options), xml);

                String mNxCosts = xml.getNxCostForMount(mountName);
                mountNxCosts = mNx * Double.parseDouble(mNxCosts);
            }

            String nxid = xml.getNxIDForUnit(unitName);

            if (replace) {
                nxmount = String.valueOf(((int) RosterChecks.getActualNxIDsInTable(Utils.getRosterDataRST(rstRoster), xml).get(nxid)));
            } else {
                nxmount = String.valueOf(((int) RosterChecks.getActualNxIDsInTable(Utils.getRosterDataRST(rstRoster), xml).get(nxid) + 1));
            }
        } catch (Exception e) {
        }

        String calc = xml.getBasicCostsFromCount(unitName, amount, nxmount);

        return String.valueOf(costs + Double.parseDouble(calc) + mountNxCosts);
    }

}
