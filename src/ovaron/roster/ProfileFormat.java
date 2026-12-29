package ovaron.roster;

import java.util.Vector;
import ovaron.model.XMLDatabase;

/**
 * Formats unit and mount profiles as HTML tables and tooltip fragments.
 *
 * <p>Profile values and column labels are read from
 * {@link ovaron.model.XMLDatabase}; generated fragments are embedded in
 * roster views.</p>
 */
public final class ProfileFormat {
    /**
     * Prevents instantiation of this static profile-formatting utility.
     */
    private ProfileFormat() {
    }

    /**
     * Renders all option-adjusted mount profiles as a full HTML table using XML-defined profile columns.
     * @param mountName the XML-defined mount name
     * @param xml the loaded army datafile and its schema-backed metadata
     * @param options selected options in the format expected by roster processing
     * @return renders all option-adjusted mount profiles as a full HTML table using XML-defined profile columns.
     */
    public static String mountHtml(String mountName, XMLDatabase xml, String options) {
        StringBuilder sb = new StringBuilder();
        Vector<Vector<String>> profilesMount = xml.getProfileForMount(mountName, options);
        if (profilesMount.size() > 0) {
            sb.append("<table style=\"width:100%;\">");
            sb.append("<tr>");
            sb.append("<th></th>");
            for (int i = 0; i < xml.profileDescription.profileInfo.size(); i++) {
                sb.append("<th>").append(xml.profileDescription.profileInfo.get(i).getName()).append("</th>");
            }
            sb.append("</tr>");
        }
        for (int r = 0; r < profilesMount.size(); r++) {
            Vector<String> profile = profilesMount.get(r);
            sb.append("<tr>");
            for (int i = 0; i < profile.size(); i++) {
                String value = profile.get(i);
                sb.append("<td>").append(value).append("</td>");
            }
            sb.append("</tr>");
        }
        if (sb.length() > 0) {
            sb.append("</table>");
        }
        return sb.toString();
    }

    /**
     * Creates the compact HTML profile table embedded in a mount tooltip.
     * @param mountName the XML-defined mount name
     * @param xml the loaded army datafile and its schema-backed metadata
     * @param options selected options in the format expected by roster processing
     * @return creates the compact HTML profile table embedded in a mount tooltip.
     */
    public static String mountTooltip(String mountName, XMLDatabase xml, String options) {
        StringBuilder sb = new StringBuilder();
        Vector<Vector<String>> profilesMount = xml.getProfileForMount(mountName, options);
        if (!profilesMount.isEmpty()) {
            sb.append("<table cellpadding=\"2\" cellspacing=\"0\"><tr><th></th>");
            for (int i = 0; i < xml.profileDescription.profileInfo.size(); i++) {
                sb.append("<th>").append(xml.profileDescription.profileInfo.get(i).getName()).append("</th>");
            }
            sb.append("</tr>");
            for (Vector<String> profile : profilesMount) {
                sb.append("<tr>");
                for (String value : profile) {
                    sb.append("<td>").append(value).append("</td>");
                }
                sb.append("</tr>");
            }
            sb.append("</table>");
        }
        return sb.toString();
    }

    /**
     * Builds table-cell markup for each profile column in the datafile-defined order.
     * @param xml the loaded army datafile and its schema-backed metadata
     * @return the HTML table-cell markup for each profile column.
     */
    public static String header(XMLDatabase xml) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < xml.profileDescription.profileInfo.size(); i++) {
            sb.append("<td style='border: 1px solid black;'>").append(xml.profileDescription.profileInfo.get(i).getName()).append("</td>");
        }
        return sb.toString();
    }

    /**
     * Renders mount profiles using the compact table layout used in roster details.
     * @param mountName the XML-defined mount name
     * @param xml the loaded army datafile and its schema-backed metadata
     * @param options selected options in the format expected by roster processing
     * @return renders mount profiles using the compact table layout used in roster details.
     */
    public static String mountHtmlSmall(String mountName, XMLDatabase xml, String options) {
        return htmlSmall(xml.getProfileForMount(mountName, options), xml);
    }

    /**
     * Renders unit profiles using the compact table layout used in roster details.
     * @param unitName the XML-defined unit name
     * @param xml the loaded army datafile and its schema-backed metadata
     * @param options selected options in the format expected by roster processing
     * @return renders unit profiles using the compact table layout used in roster details.
     */
    public static String unitHtmlSmall(String unitName, XMLDatabase xml, String options) {
        return htmlSmall(xml.getProfileForUnit(unitName, options), xml);
    }

    /**
     * Formats profile rows with a bold row label, configured characteristic headings and values.
     * @param profiles profile rows ordered according to the army datafile
     * @param xml the loaded army datafile and its schema-backed metadata
     * @return formats profile rows with a bold row label, configured characteristic headings and values.
     */
    private static String htmlSmall(Vector<Vector<String>> profiles, XMLDatabase xml) {
        StringBuilder sb = new StringBuilder();
        if (profiles.size() > 0) {
            sb.append("<table style=\"width:100%;border-collapse: collapse;border-style: hidden;\">");
            for (int r = 0; r < profiles.size(); r++) {
                Vector<String> profile = profiles.get(r);
                sb.append("<tr style='border-collapse: collapse;border-style: hidden;'>").append("<td colspan='" + xml.profileDescription.profileInfo.size() + "'>").append("<b>" + profile.get(0) + "</b>").append("</td>").append("</tr>");
                sb.append(header(xml));
                sb.append("<tr>");
                for (int i = 1; i < profile.size(); i++) {
                    String value = profile.get(i);
                    sb.append("<td style='border: 1px solid black;'>").append(value).append("</td>");
                }
                sb.append("</tr>");
            }
            if (sb.length() > 0) {
                sb.append("</table>");
            }
        }
        return sb.toString();
    }

    /**
     * Formats each selected mount profile as inline HTML text for roster descriptions.
     * @param mountName the XML-defined mount name
     * @param xml the loaded army datafile and its schema-backed metadata
     * @param options selected options in the format expected by roster processing
     * @return formats each selected mount profile as inline HTML text for roster descriptions.
     */
    public static String mountText(String mountName, XMLDatabase xml, String options) {
        StringBuilder sb = new StringBuilder();
        Vector<Vector<String>> profilesMount = xml.getProfileForMount(mountName, options);
        for (int r = 0; r < profilesMount.size(); r++) {
            Vector<String> profile = profilesMount.get(r);
            sb.append("<i><u>").append(profile.get(0)).append("</u></i><br>");
            for (int i = 1; i < profile.size(); i++) {
                String value = profile.get(i);
                sb.append(xml.profileDescription.profileInfo.get(i - 1).getName()).append(":").append(value.replace("-", "&#45;")).append(" ");
            }
            sb.append("<br>");
        }
        return sb.toString();
    }
}
