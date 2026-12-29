package ovaron.roster;

import java.util.Vector;
import ovaron.roster.RosterChecks;
import ovaron.model.RosterData;
import ovaron.util.Utils;
import ovaron.model.XMLDatabase;

/** Produces the plain-text roster and cost summary shown by the application. */
public final class RosterTextExport {
    /**
     * Prevents instantiation of this static roster text-export utility.
     */
    private RosterTextExport() {
    }

    /**
     * Creates the current plain-text roster export, including army data and formatted unit profiles.
     * @param xml the loaded army datafile and its schema-backed metadata
     * @param rst the rst
     * @return creates the current plain-text roster export, including army data and formatted unit profiles.
     */
    public static String text(XMLDatabase xml, RosterData rst) {
        String nL = System.lineSeparator();
        String attachmendText = "Attatched: ";
        StringBuilder sb = new StringBuilder();
        sb.append("Army: ").append(xml.getArmyName()).append(nL);

        for (int i = 0; i < rst.data.size(); i++) {
            String unitName = rst.data.get(i).unitName;
            String unitAmount = rst.data.get(i).unitAmount;
            String unitOptions = rst.data.get(i).unitOptions;
            String unitCosts = rst.data.get(i).unitCosts;

            boolean isAttachmend = (rst.data.get(i).respId.trim() != "");

            if (isAttachmend) {
                sb.append(attachmendText);
            } else {
                sb.append(nL);
            }

            sb.append(unitAmount).append("x ").append(unitName).append(" (").append(unitCosts).append(")");
            if (unitOptions.trim().length() > 0) {
                sb.append(": ").append(nL).append(unitOptions);
            }
            sb.append(nL);
        }

        sb.append(nL);
        sb.append(nL);
        sb.append("Costs:").append(nL);

        RosterChecks.recalculateRooster(rst, xml);

        Vector<String> calculation = Utils.calculateCosts(rst, xml);
        int lines = calculation.size();

        if (xml.getGameSystem().toLowerCase().equals("warhammerce")) {
            lines = lines - 2;
        } else {
            lines = lines - 1;
        }

        for (int i = 0; i < lines; i++) {
            sb.append(String.format("%s: %s" + nL, xml.categoryDescription.categoryInfo.get(i).categoryName, calculation.get(i)));
        }

        if (xml.getGameSystem().toLowerCase().equals("warhammerce")) {
            sb.append(String.format("%s: %s" + nL, "Complete", calculation.get(lines + 1))).append(nL);
            sb.append("Deployment slots: ").append(calculation.get(lines)).append(nL);
        } else {
            sb.append(String.format("%s: %s" + nL, "Complete", calculation.get(lines)));
        }

        return sb.toString();
    }

    /**
     * Creates the legacy plain-text roster export, optionally substituting nicknames for unit names.
     * @param xml the loaded army datafile and its schema-backed metadata
     * @param rst the rst
     * @param useNick the use nick
     * @return creates the legacy plain-text roster export, optionally substituting nicknames for unit names.
     */
    public static String oldText(XMLDatabase xml, RosterData rst, boolean useNick) {
        String nL = System.lineSeparator();

        String attachmendText = "Attatched: ";
        int maxUnitnameLength = maxUnitnameLength(attachmendText.length(), rst);

        StringBuilder sb = new StringBuilder();
        sb.append("Army: ").append(xml.getArmyName()).append(nL);
        sb.append("--------------------------------------------------------------------------------------------------------------------------").append(nL);
        String header = String.format("%-4s  %-" + maxUnitnameLength + "s  %-6s  %-7s  %-80s", "Type", "Unitname", "Amount", "Costs", "Options");
        sb.append(header.trim()).append(nL);
        header = String.format("%-4s  %-" + maxUnitnameLength + "s  %-6s  %-7s  %-80s", "====", "========", "======", "=====", "=======");
        sb.append(header.trim()).append(nL);

        for (int i = 0; i < rst.data.size(); i++) {
            String unitType = rst.data.get(i).unitType;
            String unitName = rst.data.get(i).unitName;
            String unitAmount = rst.data.get(i).unitAmount;
            String unitOptions = rst.data.get(i).unitOptions;
            String unitCosts = rst.data.get(i).unitCosts;
            String nickName = rst.data.get(i).nickName;

            if (!useNick) {
                nickName = "";
            }

            String respid = "";
            respid = rst.data.get(i).respId;

            if (!respid.equals("")) {
                unitName = attachmendText + unitName;
            }

            if (unitType.length() > 4) {
                unitType = unitType.substring(0, 4);
            }

            if (nickName == null) {
                nickName = "";
            }

            if (!nickName.equals("")) {
                sb.append(nL).append(nickName).append(":").append(nL);
            }

            String line = String.format("%-4s  %-" + maxUnitnameLength + "s  %-6s  %-7s  %-80s", unitType, unitName, unitAmount, unitCosts, unitOptions);
            sb.append(line.trim()).append(nL);
            if (!nickName.equals("")) {
                sb.append(nL);
            }
        }
        sb.append("--------------------------------------------------------------------------------------------------------------------------").append(nL);

        sb.append(nL);
        sb.append("Costs:").append(nL);
        sb.append("--------------------").append(nL);

        RosterChecks.recalculateRooster(rst, xml);

        Vector<String> calculation = Utils.calculateCosts(rst, xml);
        int lines = calculation.size();

        if (xml.getGameSystem().toLowerCase().equals("warhammerce")) {
            lines = lines - 2;
        } else {
            lines = lines - 1;
        }

        for (int i = 0; i < lines; i++) {
            sb.append(String.format("%-11s %8s" + nL, xml.categoryDescription.categoryInfo.get(i).categoryName, calculation.get(i)));
        }

        sb.append(String.format("%-11s %8s" + nL, "", "--------"));
        if (xml.getGameSystem().toLowerCase().equals("warhammerce")) {
            sb.append(String.format("%-11s %8s" + nL, "Complete", calculation.get(lines + 1)));
        } else {
            sb.append(String.format("%-11s %8s" + nL, "Complete", calculation.get(lines)));
        }

        return sb.toString();
    }

    /**
     * Calculates the display width needed for unit names and attachment labels in the supplied roster.
     * @param attachmendLength the attachmend length
     * @param rst the rst
     * @return calculates the display width needed for unit names and attachment labels in the supplied roster.
     */
    public static int maxUnitnameLength(int attachmendLength, RosterData rst) {
        int maxUnitnameLength = 0;
        for (int i = 0; i < rst.data.size(); i++) {
            String unitName = rst.data.get(i).unitName;
            String respid = "";
            respid = rst.data.get(i).respId;
            int length = unitName.length();
            if (!respid.equals("")) {
                length = length + attachmendLength;
            }
            if (length > maxUnitnameLength) {
                maxUnitnameLength = length;
            }
        }
        return maxUnitnameLength;
    }

    /**
     * Creates a BBCode roster export using army profiles, options and calculated costs.
     * @param xml the loaded army datafile and its schema-backed metadata
     * @param rst the rst
     * @return creates a BBCode roster export using army profiles, options and calculated costs.
     */
    public static String bbcode(XMLDatabase xml, RosterData rst) {
        String nL = System.lineSeparator();

        StringBuilder sb = new StringBuilder();
        sb.append("[u]Army: ").append(xml.getArmyName()).append("[/u]").append(nL);
        sb.append(nL);

        for (int i = 0; i < rst.data.size(); i++) {
            String unitType = rst.data.get(i).unitType;
            String unitName = rst.data.get(i).unitName;
            String unitAmount = rst.data.get(i).unitAmount;
            String unitOptions = rst.data.get(i).unitOptions;
            String unitCosts = rst.data.get(i).unitCosts;
            String nickName = rst.data.get(i).nickName;

            if (nickName == null) {
                nickName = "";
            }

            String respid = "";
            respid = rst.data.get(i).respId;

            if (!respid.equals("")) {
                unitName = "Attatched: " + unitName;
            }

            if (!nickName.equals("")) {
                sb.append("[u]").append(nickName).append(":[/u]").append(nL);
            }

            String line = "#" + unitAmount + " (" + unitType + ") [b]" + unitName + "[/b] @ " + unitCosts;
            sb.append(line.trim()).append(nL);
            if (!unitOptions.trim().isEmpty()) {
                line = "[i]" + unitOptions + "[/i]";
                sb.append(line.trim()).append(nL);
            }
            sb.append(nL);
        }

        sb.append(nL);
        sb.append("[u]Costs:[/u]").append(nL);

        RosterChecks.recalculateRooster(rst, xml);

        Vector<String> calculation = Utils.calculateCosts(rst, xml);
        int lines = calculation.size();

        if (xml.getGameSystem().toLowerCase().equals("warhammerce")) {
            lines = lines - 2;
        } else {
            lines = lines - 1;
        }
        for (int i = 0; i < lines; i++) {
            sb.append("[i]").append(xml.categoryDescription.categoryInfo.get(i).categoryName).append(":[/i] ").append(calculation.get(i)).append(nL);
        }
        sb.append(nL);

        if (xml.getGameSystem().toLowerCase().equals("warhammerce")) {
            sb.append("[i]Complete:[/i] ").append(calculation.get(lines + 1)).append(nL);
            sb.append(nL);
            sb.append("[i]Deployment slots:[/i] ").append(calculation.get(lines)).append(nL);
        } else {
            sb.append("[i]Complete:[/i] ").append(calculation.get(lines)).append(nL);
        }

        return sb.toString();
    }
}
