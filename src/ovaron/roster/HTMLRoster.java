package ovaron.roster;

import ovaron.model.Armies;
import ovaron.util.HTMLEntities;
import ovaron.model.RosterData;
import ovaron.util.Utils;
import ovaron.model.XMLDatabase;

import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.Hashtable;
import java.util.List;
import java.util.UUID;
import java.util.Vector;
import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import org.apache.commons.lang3.StringUtils;

/**
 * Generates browser- and print-oriented HTML for an army roster.
 *
 * <p>The generator combines {@link ovaron.model.RosterData} with the army
 * metadata in {@link ovaron.model.XMLDatabase}, using the shared cost,
 * profile and validation helpers in this package. The resulting HTML is also
 * consumed by CreatorCloud, which relies on fixed text markers for points and
 * validation results; preserve those markers when changing the output.</p>
 *
 * <p>The compatibility facade {@link ovaron.HTMLRoster} retains the original
 * package-level entry point used by CreatorCloud.</p>
 */
public class HTMLRoster {

    XMLDatabase xml;
    String directory = Utils.getDataDirectory();
    String iconPath = Utils.getIconDirectory();
    public String htmlRoster = "";
    private String versionAdditive = "";
    String globalErrors = "";

    private HashMap xmlHash = new HashMap();

    /**
     * Creates an empty renderer instance for callers that populate the rendering state themselves.
     */
    public HTMLRoster() {
    }

    /**
     * Loads a roster file, resolves its army datafile from the local XML directory, validates and recalculates it, then writes rendered HTML to standard output.
     * @param fileName path of the roster or XML file to read
     */
    public HTMLRoster(String fileName) {
        versionAdditive = " (via CreatorCloud)";

        RosterData roster = Utils.getRosterData(fileName);
        Path p = Paths.get(fileName);
        String file = p.getFileName().toString();
        String id;
        try {
            id = file.substring(0, 13);
        } catch (Exception ex) {
            id = "unknown";
        }

        List<Armies> armies = loadArmies();
        String datafile = (String) xmlHash.get(Utils.fastReplace(roster.armyName, " ", ""));
        if (datafile == null) {
            System.out.println("<html>\n<title>Error</title>\n<body>\nAn error appeared: Wrong or old roster format.<br>\nThe roster cannot be converted to HTML.<br>\n<br>\nPlease load and save this roster with an actual version of ArmyCreator.<br>\nAfter doing this reupload it to the CreatorCloud.<br>\n<br>\nIf this does not solves your problem feel free to contact <a href=\"mailto:ovaron@armycreator.de?subject=Error with CreatorCloud ID " + id + "\">ArmyCreator support</a>.\n</body>\n</html>\n");
        } else {
            xml = new XMLDatabase(false, directory, datafile, true);

            globalErrors = RosterChecks.checkRoosterForErrors(roster, xml);
            RosterChecks.recalculateRooster(roster, xml);
            String html = getNewHTMLContent(roster, true, true, true, true);
            System.out.println(html);
        }
    }

    /**
     * Renders the supplied RST roster with the given XML database and presentation flags, retaining the HTML for the HTTP response.
     * @param xml loaded army XML database and rule definitions
     * @param rstData serialized roster text in the established RST format
     * @param showItemDescription whether item descriptions are included in the output
     * @param showItemTooltips whether item profile tooltips are included
     * @param showComments whether roster comments are included
     * @param showCalculationButtons whether calculation controls are rendered
     */
    public HTMLRoster(XMLDatabase xml, String rstData, Boolean showItemDescription, Boolean showItemTooltips, Boolean showComments, Boolean showCalculationButtons) {
        this.xml = xml;

        versionAdditive = "";

        RosterData roster = Utils.getRosterDataRST(rstData);
        RosterChecks.recalculateRooster(roster, xml);
        String html = getNewHTMLContent(roster, showItemDescription, showItemTooltips, showComments, showCalculationButtons);

        this.htmlRoster = html;
    }

    /**
     * Lowercases a value using the default locale, preserving this legacy helper behavior.
     * @param value text to convert to lowercase
     * @return the converted value.
     */
    public static final String toLowerCase(String value) {
        return value.toLowerCase();
    }

    /**
     * Uppercases a value using the default locale, preserving this legacy helper behavior.
     * @param pString text to convert to uppercase
     * @return the converted value.
     */
    public static String toUpperString(String pString) {
        return pString.toUpperCase();
    }

    /**
     * Extracts and trims the first simple XML tag body; this helper is used only for local army-file discovery.
     * @param xml XML source text to search
     * @param tag simple XML tag name to extract
     * @return the trimmed first tag body, or an empty string when the tag pair is absent.
     */
    private String extractXmlTag(String xml, String tag) {
        String xmlTagStart = "<" + tag + ">";
        String xmlTagEnd = "</" + tag + ">";

        int xmlTagStartLength = xmlTagStart.length();
        int start = xml.indexOf(xmlTagStart) + xmlTagStartLength;
        int end = xml.indexOf(xmlTagEnd);

        String resultValue;

        if (end > start) {
            resultValue = xml.substring(start, end).trim();
        } else {
            resultValue = "";
        }

        return resultValue;
    }

    /**
     * Reads the army name from a local XML file; an unreadable file yields an empty name.
     * @param fileName path of the roster or XML file to read
     * @return army metadata with the extracted name, or an empty name if reading fails.
     */
    private Armies readArmy(String fileName) {
        Armies army = new Armies();

        try {
            String content = new String(Files.readAllBytes(Paths.get(fileName)));
            String armyString = extractXmlTag(content, "army");
            String armyName = extractXmlTag(armyString, "name");

            army.armyName = armyName;
        } catch (IOException ex) {
        }

        return army;
    }

    /**
     * Scans the data directory for non-general XML datafiles and builds a normalized army-name-to-filename lookup.
     * @return the army metadata records discovered in the data directory.
     */
    private List<Armies> loadArmies() {
        List<Armies> armies = new Vector<>();
        File folder = new File(directory);
        File[] listOfFiles = folder.listFiles();
        xmlHash.clear();

        for (File listOfFile : listOfFiles) {
            if (listOfFile.isFile()) {
                String fileName = listOfFile.getName();
                String fileNameLowerCase = fileName.toLowerCase();
                if (fileNameLowerCase.endsWith(".xml") && !fileNameLowerCase.startsWith("general_")) {
                    String name = Utils.fastReplace(fileNameLowerCase, ".xml", "");
                    Armies army = readArmy(directory + fileName);
                    if (!army.armyName.isEmpty()) {
                        armies.add(army);
                        String searchLine = army.armyName;
                        searchLine = Utils.fastReplace(searchLine, " ", "");

                        if (xmlHash.get(searchLine) == null) {
                            xmlHash.put(searchLine, name);
                        } else {
                            xmlHash.replace(searchLine, name);
                        }
                    }
                }
            }
        }

        return armies;
    }

    /**
     * Returns the first selected option whose XML equipment type is MOUNT.
     * @param unitName unit name as declared in the army XML
     * @param options selected equipment options in roster form
     * @return the first selected mount option, or an empty string if none is present.
     */
    public String getMountFromOptions(String unitName, List<Object> options) {
        String mountFromOptions = "";
        for (Object obj : options) {
            String option = (String) obj;
            if (RosterChecks.isTypeMount(xml.getEquipmentTypeforUnit(unitName, option))) {
                mountFromOptions = option;
                break;
            }
        }
        return mountFromOptions;
    }

    /**
     * Converts an image to JPEG bytes for legacy image handling.
     * @param image source image to encode or copy
     * @return the converted image bytes.
     */
    private byte[] getImgBytes(Image image) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try {
            ImageIO.write(getBufferedImage(image), "JPEG", baos);
        } catch (IOException ex) {
            //handle it here.... not implemented yet...
        }
        return baos.toByteArray();
    }

    /**
     * Copies the supplied image into an RGB BufferedImage for ImageIO encoding.
     * @param image source image to encode or copy
     * @return the buffered RGB image.
     */
    private BufferedImage getBufferedImage(Image image) {
        int width = image.getWidth(null);
        int height = image.getHeight(null);
        BufferedImage bi = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = bi.createGraphics();
        g2d.drawImage(image, 0, 0, null);
        return bi;
    }

    /**
     * Reads the first available ArmyCreator_t.png from the runtime, icon or source icon path; fails if none exists.
     * @return the bytes of the first readable ArmyCreator_t.png at a supported location.
     * @throws IOException if none of the supported logo files can be read
     */
    private byte[] loadArmyCreatorLogo() throws IOException {
        Path[] logoPaths = {
            Paths.get(Utils.getMainDirectory(), "icons", "ArmyCreator_t.png"),
            Paths.get(iconPath, "ArmyCreator_t.png"),
            Paths.get("src", "ovaron", "icons", "ArmyCreator_t.png")
        };
        for (Path logoPath : logoPaths) {
            if (Files.isRegularFile(logoPath)) {
                return Files.readAllBytes(logoPath);
            }
        }
        throw new IOException("ArmyCreator logo not found in " + java.util.Arrays.toString(logoPaths));
    }

    /**
     * Builds complete roster HTML from the datafile and selected roster, including profiles and validation markup; CreatorCloud consumes fixed result markers from this output.
     * @param tableRooster roster entries and the selected army
     * @param showItemDescription whether item descriptions are included in the output
     * @param showItemTooltips whether item profile tooltips are included
     * @param showComments whether roster comments are included
     * @param showCalculationButtons whether calculation controls are rendered
     * @return complete roster HTML, including fixed markers consumed by CreatorCloud.
     */
    public String getNewHTMLContent(RosterData tableRooster, Boolean showItemDescription, Boolean showItemTooltips, Boolean showComments, Boolean showCalculationButtons) {

        StringBuilder sb = new StringBuilder();
        Hashtable hash = RosterChecks.getActualNxIDsInTable(tableRooster, xml);
        Vector<String> allOptions = new Vector<>();
        Vector<String> printedItems = new Vector<>();
        String xmlDataVersion = xml.getArmyVersion();
        String xmlLrbVersion = xml.getLrbVersion();
        int profileType = xml.getProfileDescription().getTypeNo("TYPE");

        if (!xml.getGameSystem().toLowerCase().equals("warhammerce")) {
            showCalculationButtons = false;
        }

        /* Create army logo from icon png as base64 string for html embedded picture*/
        String b64ArmyLogo = xml.getArmyIcon();

        if (b64ArmyLogo.isEmpty()) {
            try {
                Image img = Utils.resizeIcon(new ImageIcon(iconPath + "logo_empty.png"), 60, 60).getImage();
                b64ArmyLogo = Base64.getEncoder().encodeToString(getImgBytes(img));
            } catch (Exception e) {
            }
        } else {
            Image img = Utils.resizeIcon(new ImageIcon(Base64.getDecoder().decode(b64ArmyLogo)), 60, 60).getImage();
            b64ArmyLogo = Base64.getEncoder().encodeToString(getImgBytes(img));
        }

        String b64ArmyCreatorLogo = "";
        try {
            byte[] armyCreatorLogo = loadArmyCreatorLogo();
            b64ArmyCreatorLogo = Base64.getEncoder().encodeToString(armyCreatorLogo);
        } catch (IOException e) {
            throw new IllegalStateException("Could not load the ArmyCreator logo", e);
        }
        String htmlSrcImgACLogo = "<img src=\"data:image/png;base64," + b64ArmyCreatorLogo + "\" style=\"max-width: 100%; height: auto; object-fit: contain;\" width=\"64\" alt=\"ArmyCreator\">";

        String fontSize = "font-size: small;";
        String fontSizePrint = "font-size: 8pt;";
        String fontFamily = "font-family: Helvetica Neue, Helvetica, Arial, sans-serif; " + fontSize;
        String fontFamilyPrint = "font-family: Helvetica Neue, Helvetica, Arial, sans-serif; " + fontSizePrint;

        boolean showButtons = showCalculationButtons;
        String stackedRosterStyles =
                ".roster-unit-row, .roster-unit-row > .profile-cell, .roster-unit-row > .unit-details { display: block; width: 100% !important; box-sizing: border-box; }\n"
                + ".roster-columns { display: none; }\n"
                + ".roster-title { width: 100% !important; }\n"
                + ".stacked-columns { display: table-row; }\n"
                + ".unit-details .row-name { width: 30%; }\n"
                + ".unit-details .row-amount { width: 8%; }\n"
                + ".unit-details .row-options { width: 47%; }\n"
                + ".unit-details .row-costs { width: 15%; white-space: nowrap; overflow-wrap: normal; }\n";

        /* Create HTML document*/
        sb.append("<!DOCTYPE html>");
        sb.append("<html lang=\"de\">\n");
        sb.append("   <head>\n");
        sb.append("      <meta charset=\"UTF-8\">\n");
        sb.append("      <meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">\n");

        sb.append("      <style type=\"text/css\" media=\"print\"> \n");
        sb.append("         @page {\n");
        sb.append("           size: A4;\n");
        sb.append("           margin: 0;\n");
        sb.append("         }\n");

        if (showButtons) {
            sb.append("		@media print {\n");
            sb.append("			input,label,button {\n");
            sb.append("				display: none;\n");
            sb.append("			}\n");
            sb.append("                 .dont-print {\n");
            sb.append("                     display: none !important;\n");
            sb.append("			}\n");
            sb.append("		}\n");
            sb.append("		#snackbar {\n");
            sb.append("			visibility: hidden;\n");
            sb.append("			min-width: 250px;\n");
            sb.append("			margin-left: -125px;\n");
            sb.append("			background-color: #333;\n");
            sb.append("			color: #fff;\n");
            sb.append("			text-align: center;\n");
            sb.append("			border-radius: 2px;\n");
            sb.append("			padding: 16px;\n");
            sb.append("			position: fixed;\n");
            sb.append("			z-index: 1;\n");
            sb.append("			left: 50%;\n");
            sb.append("			bottom: 30px;\n");
            sb.append("		}\n");
            sb.append("		#snackbar.show {\n");
            sb.append("			visibility: visible;\n");
            sb.append("			-webkit-animation: fadein 0.5s, fadeout 0.5s 2.5s;\n");
            sb.append("			animation: fadein 0.5s, fadeout 0.5s 2.5s;\n");
            sb.append("		}\n");
            sb.append("		@-webkit-keyframes fadein {\n");
            sb.append("			from {bottom: 0; opacity: 0;}\n");
            sb.append("			to {bottom: 30px; opacity: 1;}\n");
            sb.append("		}\n");
            sb.append("		@keyframes fadein {\n");
            sb.append("			from {bottom: 0; opacity: 0;}\n");
            sb.append("			to {bottom: 30px; opacity: 1;}\n");
            sb.append("		}\n");
            sb.append("		@-webkit-keyframes fadeout {\n");
            sb.append("			from {bottom: 30px; opacity: 1;}\n");
            sb.append("			to {bottom: 0; opacity: 0;}\n");
            sb.append("		}\n");
            sb.append("		@keyframes fadeout {\n");
            sb.append("			from {bottom: 30px; opacity: 1;}\n");
            sb.append("			to {bottom: 0; opacity: 0;}\n");
            sb.append("		}\n");
        }

        sb.append("         @page { size: auto; margin: 7mm; }\n");
        sb.append("         .roster-header { display: flex; align-items: center; gap: 8px; padding: 5px 8px; margin-bottom: 5px; background: #243b53; color: #fff; border-radius: 4px; -webkit-print-color-adjust: exact; print-color-adjust: exact; page-break-inside: avoid; break-inside: avoid; }\n");
        sb.append("         .roster-header img { width: 32px; height: 32px; object-fit: contain; }\n");
        sb.append("         .roster-header h1 { margin: 0; font-size: 13pt; line-height: 1.1; }\n");
        sb.append("         .roster-header p { margin: 0; color: #dce8f2; font-size: 7pt; }\n");
        sb.append("         .description-toggle { display: none !important; }\n");
        sb.append("         .roster-scroll > .users.roster-heading-table { display: none; }\n");
        sb.append("         table, td, tr, th {table-layout: fixed; page-break-inside: avoid; padding-left: 1px; padding-top: 2px; padding-bottom:1px; border: solid 1px black; border-collapse: collapse; ").append("}\n");
        sb.append("         html, body, p, div, label, table, td, tr, th, button, form  {\n");
        sb.append("              ").append(fontFamilyPrint).append("\n");
        sb.append("               -webkit-text-size-adjust: none;\n");
        sb.append("         }\n");
        sb.append("         .users {\n");
        sb.append("         table-layout: fixed;\n");
        sb.append("         width: 100%;\n");
        sb.append("         vertical-align: text-top;\n");
        sb.append("         //border-bottom-style: hidden;\n");
        sb.append("         }\n");
        sb.append("         .users td {\n");
        sb.append("         overflow: hidden;\n");
        sb.append("         text-overflow: ellipsis;\n");
        sb.append("         vertical-align: text-top;\n");
        sb.append("         }\n");
        sb.append("         .row-1 {\n");
        sb.append("         width: 40%; padding-top: 2px; padding-bottom:2px; padding-left:2px; padding-right:2px;\n");
        sb.append("         vertical-align: text-top;\n");
        sb.append("         }\n");
        sb.append("         .row-name {\n");
        sb.append("         width: 22%;\n");
        sb.append("         vertical-align: text-top;\n");
        sb.append("         }\n");
        sb.append("         .row-amount {\n");
        sb.append("         width: 4%;\n");
        sb.append("         vertical-align: text-top;\n");
        sb.append("         }\n");
        sb.append("         .row-options {\n");
        sb.append("         width: 30%;\n");
        sb.append("         vertical-align: text-top;\n");
        sb.append("         }\n");
        sb.append("         .row-costs {\n");
        sb.append("         width: 4%;\n");
        sb.append("         vertical-align: text-top;\n");
        sb.append("         }\n");
        sb.append("         .row-description {\n");
        sb.append("         width: 65%;\n");
        sb.append("         vertical-align: text-top;\n");
        sb.append("         border-right-style: hidden;\n");
        sb.append("         border-top-style: solid;\n");
        sb.append("         }\n");
        sb.append("         .button{\n");
        sb.append("         }\n");

        sb.append("         .profilevalue {\n");
        sb.append("         word-break:break-all;\n");
        sb.append("         word-break:break-all;\n");
        sb.append("         }\n");

        if (showItemTooltips) {
            sb.append("         span.tooltip {\n");
            sb.append("         display:block;\n");
            sb.append("         border:1px;\n");
            sb.append("         background-color:gray;\n");
            sb.append("         border-style:solid;\n");
            sb.append("         border-width:1px;\n");
            sb.append("         border-color:black;\n");
            sb.append("         padding:3px;\n");
            sb.append("         color:white;\n");
            sb.append("         }\n");
        }
        sb.append("         body { margin: 0; color: #233143; line-height: 1.1; }\n");
        sb.append("         table, td, th { border-color: #cbd5df; }\n");
        sb.append("         td, th { padding: 1px 2px; }\n");
        sb.append("         th { color: #243b53; background-color: #e4ebf1; }\n");
        sb.append("         .users td { overflow: visible; text-overflow: clip; }\n");
        sb.append("         .row-description { color: #46596c; }\n");
        sb.append("         .section-title { margin: 6pt 0 3pt; color: #243b53; font-size: 10pt; font-weight: bold; page-break-after: avoid; }\n");
        sb.append("         .description-heading { display: block; margin: 10pt 0 3pt; }\n");
        sb.append("         .description-heading .section-title { margin: 0; }\n");
        sb.append("         .validation-summary { border: 1px solid #cbd5df; border-left: 3px solid #286a9c; border-collapse: separate; border-spacing: 0; border-radius: 4px; overflow: hidden; background: #fff; -webkit-print-color-adjust: exact; print-color-adjust: exact; }\n");
        sb.append("         .validation-summary td { padding: 5px 7px; border: 0; background: #fff; vertical-align: middle; }\n");
        sb.append("         .validation-summary td:first-child { width: 10%; min-width: 72px; background: #e4ebf1; border-right: 1px solid #cbd5df; }\n");
        sb.append("         .validation-summary td > b:first-child { display: inline; margin: 0; color: #243b53; }\n");
        sb.append("         .cost-summary { border: 1px solid #cbd5df; border-left: 3px solid #286a9c; border-collapse: separate; border-spacing: 0; border-radius: 4px; overflow: hidden; background: #fff; -webkit-print-color-adjust: exact; print-color-adjust: exact; }\n");
        sb.append("         .cost-summary th, .cost-summary td { padding: 4px 5px; border: 0; border-right: 1px solid #cbd5df; border-bottom: 1px solid #cbd5df; }\n");
        sb.append("         .cost-summary tr:first-child th { color: #243b53; background: #e4ebf1; }\n");
        sb.append("         .cost-summary th:first-child { background: #e4ebf1; }\n");
        sb.append("         .cost-summary tr:nth-child(2) td { color: #243b53; background: #fff; font-weight: bold; }\n");
        sb.append("         .cost-summary tr:nth-child(2) td[style=\"background-color: #E6E6E6; text-align: center;\"] { color: #243b53; background-color: #e4ebf1 !important; }\n");
        sb.append("         .cost-summary tr:nth-child(3) td { color: #46596c; background: #f7f9fb; }\n");
        sb.append("         .roster-unit-row { border: 0; -webkit-print-color-adjust: exact; print-color-adjust: exact; }\n");
        sb.append("         .roster-tail { display: none; }\n");
        sb.append("         ").append(stackedRosterStyles);
        sb.append("         .roster-heading-row, .roster-title { border: 0; }\n");
        sb.append("         .roster-scroll > .users { display: block; box-sizing: border-box; page-break-inside: avoid; }\n");
        sb.append("         .roster-heading-table, .roster-title, .profile-cell th, .stacked-columns th { background-color: #e4ebf1; -webkit-print-color-adjust: exact; print-color-adjust: exact; }\n");
        sb.append("         #descriptionTable > table.users td { color: #46596c; background-color: #fff; border-color: #cbd5df; -webkit-print-color-adjust: exact; print-color-adjust: exact; }\n");
        sb.append("         #descriptionTable > table.users:nth-of-type(even) td { background-color: #eaf1f7; }\n");
        sb.append("         #descriptionTable > table.users td:first-child { color: #243b53; background-color: #e4ebf1; border-left: 2px solid #286a9c; font-weight: bold; }\n");
        sb.append("         #descriptionTable > table.users td { border-bottom: 1px solid #9daab5 !important; }\n");
        sb.append("         #descriptionTable > table.users td b, #descriptionTable > table.users td strong { color: #243b53; }\n");
        sb.append("         #descriptionTable > table.users + table.users { margin-top: 3px; }\n");
        sb.append("         #descriptionTable table, #descriptionTable tr, #descriptionTable td { page-break-inside: auto; break-inside: auto; }\n");
        sb.append("         #descriptionTable td { border-bottom-style: solid !important; }\n");
        sb.append("         #descriptionTable > table + table { margin-top: -1px; }\n");
        sb.append("         #descriptionTable > table:not(.users) { display: none; }\n");
        sb.append("      </style>\n");

        sb.append("      <style type=\"text/css\" media=\"screen\"> \n");

        if (showButtons) {
            sb.append("		@media print {\n");
            sb.append("                 body, table, td, th, p, label, button, span {\n");
            sb.append("                         font-size: xx-small;\n");
            sb.append("                 }\n");
            sb.append("			input,label,button {\n");
            sb.append("				display: none;\n");
            sb.append("			}\n");
            sb.append("                 .dont-print {\n");
            sb.append("                     display: none;\n");
            sb.append("			}\n");
            sb.append("		}\n");
            sb.append("		#snackbar {\n");
            sb.append("			visibility: hidden;\n");
            sb.append("			min-width: 250px;\n");
            sb.append("			margin-left: -125px;\n");
            sb.append("			background-color: #333;\n");
            sb.append("			color: #fff;\n");
            sb.append("			text-align: center;\n");
            sb.append("			border-radius: 2px;\n");
            sb.append("			padding: 16px;\n");
            sb.append("			position: fixed;\n");
            sb.append("			z-index: 1;\n");
            sb.append("			left: 50%;\n");
            sb.append("			bottom: 30px;\n");
            sb.append("		}\n");
            sb.append("		#snackbar.show {\n");
            sb.append("			visibility: visible;\n");
            sb.append("			-webkit-animation: fadein 0.5s, fadeout 0.5s 2.5s;\n");
            sb.append("			animation: fadein 0.5s, fadeout 0.5s 2.5s;\n");
            sb.append("		}\n");
            sb.append("		@-webkit-keyframes fadein {\n");
            sb.append("			from {bottom: 0; opacity: 0;}\n");
            sb.append("			to {bottom: 30px; opacity: 1;}\n");
            sb.append("		}\n");
            sb.append("		@keyframes fadein {\n");
            sb.append("			from {bottom: 0; opacity: 0;}\n");
            sb.append("			to {bottom: 30px; opacity: 1;}\n");
            sb.append("		}\n");
            sb.append("		@-webkit-keyframes fadeout {\n");
            sb.append("			from {bottom: 30px; opacity: 1;}\n");
            sb.append("			to {bottom: 0; opacity: 0;}\n");
            sb.append("		}\n");
            sb.append("		@keyframes fadeout {\n");
            sb.append("			from {bottom: 30px; opacity: 1;}\n");
            sb.append("			to {bottom: 0; opacity: 0;}\n");
            sb.append("		}\n");
        }

        sb.append("         @page { size: auto;  margin: 10mm; }\n");
        sb.append("         table, td, tr, th {table-layout: fixed; page-break-inside: avoid; padding-left: 1px; padding-top: 2px; padding-bottom:1px; border: solid 1px black; border-collapse: collapse; ").append("}\n");
        sb.append("         html, body, p, div, label, table, td, tr, th, button, form {\n");
        sb.append("              ").append(fontFamily).append("\n");
        sb.append("               -webkit-text-size-adjust: none;\n");
        sb.append("         }\n");
        sb.append("         .users {\n");
        sb.append("         table-layout: fixed;\n");
        sb.append("         width: 100%;\n");
        sb.append("         vertical-align: text-top;\n");
        sb.append("         //border-bottom-style: hidden;\n");
        sb.append("         }\n");
        sb.append("         .users td {\n");
        sb.append("         overflow: hidden;\n");
        sb.append("         text-overflow: ellipsis;\n");
        sb.append("         vertical-align: text-top;\n");
        sb.append("         }\n");
        sb.append("         .row-1 {\n");
        sb.append("         width: 40%; padding-top: 2px; padding-bottom:2px; padding-left:2px; padding-right:2px;\n");
        sb.append("         vertical-align: text-top;\n");
        sb.append("         }\n");
        sb.append("         .row-name {\n");
        sb.append("         width: 22%;\n");
        sb.append("         vertical-align: text-top;\n");
        sb.append("         }\n");
        sb.append("         .row-amount {\n");
        sb.append("         width: 4%;\n");
        sb.append("         vertical-align: text-top;\n");
        sb.append("         }\n");
        sb.append("         .row-options {\n");
        sb.append("         width: 30%;\n");
        sb.append("         vertical-align: text-top;\n");
        sb.append("         }\n");
        sb.append("         .row-costs {\n");
        sb.append("         width: 4%;\n");
        sb.append("         vertical-align: text-top;\n");
        sb.append("         }\n");
        sb.append("         .row-description {\n");
        sb.append("         width: 65%;\n");
        sb.append("         vertical-align: text-top;\n");
        sb.append("         border-right-style: hidden;\n");
        sb.append("         border-top-style: solid;\n");
        sb.append("         }\n");
        sb.append("         .button{\n");
        sb.append("         }\n");

        sb.append("         .profilevalue {\n");
        sb.append("         word-break:break-all;\n");
        sb.append("         word-break:break-all;\n");
        sb.append("         }\n");

        if (showItemTooltips) {
            sb.append("         span.tooltip {\n");
            sb.append("         display:block;\n");
            sb.append("         border:1px;\n");
            sb.append("         background-color:gray;\n");
            sb.append("         border-style:solid;\n");
            sb.append("         border-width:1px;\n");
            sb.append("         border-color:black;\n");
            sb.append("         padding:3px;\n");
            sb.append("         color:white;\n");
            sb.append("         ").append(fontFamily).append("\n");
            sb.append("         }\n");
        }
        sb.append("         body { width: 100%; box-sizing: border-box; margin: 0; padding: 28px; background: #f0f3f6; color: #233143; line-height: 1.45; }\n");
        sb.append("         .roster-header { display: flex; align-items: center; gap: 18px; padding: 22px 24px; margin-bottom: 20px; background: #243b53; color: #fff; border-radius: 10px; }\n");
        sb.append("         .roster-header img { width: 60px; height: 60px; object-fit: contain; }\n");
        sb.append("         .roster-header h1 { margin: 2px 0 0; font-size: 24px; line-height: 1.2; }\n");
        sb.append("         .roster-header p { margin: 0; color: #dce8f2; font-size: 13px; }\n");
        sb.append("         .roster-scroll, .summary-scroll { overflow-x: auto; }\n");
        sb.append("         .stacked-columns { display: none; }\n");
        sb.append("         .roster-scroll > .users { width: 100%; box-sizing: border-box; min-width: 760px; }\n");
        sb.append("         .summary-scroll > table { min-width: 600px; }\n");
        sb.append("         table, td, th { border-color: #cbd5df; }\n");
        sb.append("         td, th { padding: 6px; }\n");
        sb.append("         th { background: #e4ebf1; color: #243b53; }\n");
        sb.append("         .users td { text-overflow: clip; overflow-wrap: anywhere; }\n");
        sb.append("         .roster-scroll .users > tbody > tr > td { padding: 8px; }\n");
        sb.append("         .roster-scroll > .users > tbody > .roster-tail { display: none; }\n");
        sb.append("         .row-description { color: #46596c; }\n");
        sb.append("         .row-options[onclick], .row-description[onclick] { cursor: pointer; }\n");
        sb.append("         span.tooltip { margin-top: 8px; padding: 10px; background: #eaf1f7; border: 1px solid #b9cad8; border-radius: 5px; color: #233143; }\n");
        sb.append("         input[type=button] { padding: 7px 10px; margin: 2px; border-radius: 5px; cursor: pointer; }\n");
        sb.append("         input[type=button]:focus-visible { outline: 2px solid #286a9c; outline-offset: 2px; }\n");
        sb.append("         .section-title { margin: 24px 0 10px; font-size: 17px; font-weight: bold; color: #243b53; }\n");
        sb.append("         .description-heading { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin: 24px 0 10px; }\n");
        sb.append("         .description-heading .section-title { margin: 0; }\n");
        sb.append("         .description-status { display: none; margin: -4px 0 10px; color: #65798b; font-size: 13px; font-style: italic; }\n");
        sb.append("         #descriptionTable { background: #fff; }\n");
        sb.append("         #descriptionTable > table.users td { color: #46596c; background-color: #fff; border-color: #cbd5df; }\n");
        sb.append("         #descriptionTable > table.users:nth-of-type(even) td { background-color: #eaf1f7; }\n");
        sb.append("         #descriptionTable > table.users td:first-child { color: #243b53; background-color: #e4ebf1; border-left: 2px solid #286a9c; font-weight: bold; }\n");
        sb.append("         #descriptionTable > table.users td { border-bottom: 1px solid #9daab5; }\n");
        sb.append("         #descriptionTable > table.users td b, #descriptionTable > table.users td strong { color: #243b53; }\n");
        sb.append("         .validation-summary { border: 1px solid #cbd5df; border-left: 4px solid #286a9c; border-collapse: separate; border-spacing: 0; border-radius: 8px; overflow: hidden; background: #fff; }\n");
        sb.append("         .validation-summary td { padding: 10px 12px; border: 0; background: #fff; vertical-align: middle; }\n");
        sb.append("         .validation-summary td:first-child { width: 10%; min-width: 72px; background: #e4ebf1; border-right: 1px solid #cbd5df; }\n");
        sb.append("         .validation-summary td > b:first-child { display: inline; margin: 0; color: #243b53; }\n");
        sb.append("         .cost-summary { border: 1px solid #cbd5df; border-left: 4px solid #286a9c; border-collapse: separate; border-spacing: 0; border-radius: 8px; overflow: hidden; background: #fff; }\n");
        sb.append("         .cost-summary th, .cost-summary td { padding: 8px; border: 0; border-right: 1px solid #cbd5df; border-bottom: 1px solid #cbd5df; }\n");
        sb.append("         .cost-summary tr:first-child th { color: #243b53; background: #e4ebf1; }\n");
        sb.append("         .cost-summary th:first-child { background: #e4ebf1; }\n");
        sb.append("         .cost-summary tr:nth-child(2) td { color: #243b53; background: #fff; font-weight: bold; }\n");
        sb.append("         .cost-summary tr:nth-child(2) td[style=\"background-color: #E6E6E6; text-align: center;\"] { color: #243b53; background-color: #e4ebf1 !important; }\n");
        sb.append("         .cost-summary tr:nth-child(3) td { color: #46596c; background: #f7f9fb; }\n");
        sb.append("         .calculation-controls { display: flex; justify-content: flex-end; margin-bottom: 8px; }\n");
        sb.append("         .calculation-toggle, .calc-button, .calculation-reset { appearance: none; border: 1px solid #9db4c7; border-radius: 5px; background: #eaf1f7; color: #243b53; font-weight: bold; cursor: pointer; }\n");
        sb.append("         .description-toggle { appearance: none; margin: 0; padding: 7px 12px; border: 1px solid #9db4c7; border-radius: 5px; background: #eaf1f7; color: #243b53; font-weight: bold; cursor: pointer; }\n");
        sb.append("         .description-toggle:hover { background: #d7e5f0; }\n");
        sb.append("         .calculation-toggle { padding: 7px 12px; }\n");
        sb.append("         .calc-button { box-sizing: border-box; width: 20%; max-width: 130px; min-width: 54px; margin: 2px; padding: 5px 8px; }\n");
        sb.append("         .calc-button-add:hover, .calculation-toggle:hover { background: #d7e5f0; }\n");
        sb.append("         .calc-button-subtract { background: #f2f5f7; border-color: #b9c6d0; }\n");
        sb.append("         .calc-button-subtract:hover, .calculation-reset:hover { background: #e4ebf1; }\n");
        sb.append("         .calculation-toggle:focus-visible, .calc-button:focus-visible, .calculation-reset:focus-visible { outline: 2px solid #286a9c; outline-offset: 2px; }\n");
        sb.append("         .description-toggle:focus-visible { outline: 2px solid #286a9c; outline-offset: 2px; }\n");
        sb.append("         .calculation-adjustments { text-align: right; }\n");
        sb.append("         .calculation-note { margin-left: 6px; color: #65798b; font-size: 12px; }\n");
        sb.append("         .calculated-points-heading { width: 18%; }\n");
        sb.append("         .calculated-points-cell { text-align: center; }\n");
        sb.append("         .calculated-points-value { box-sizing: border-box; width: 100%; max-width: 120px; padding: 6px 8px; border: 1px solid #9db4c7; border-radius: 5px; background: #eaf1f7; color: #243b53; font-weight: bold; text-align: center; }\n");
        sb.append("         .calculation-reset { padding: 5px 12px; }\n");
        sb.append("         @media (max-width: 900px) { .roster-scroll > .users { min-width: 0; } .profile-cell table th, .profile-cell table td { padding: 2px; } ").append(stackedRosterStyles).append(" }\n");
        sb.append("         @media (max-width: 640px) { body { padding: 12px; } .roster-header { padding: 16px; } .roster-header h1 { font-size: 20px; } }\n");
        sb.append("         @media (max-width: 640px) { .summary-scroll { overflow-x: visible; } .summary-scroll > .cost-summary { min-width: 0; table-layout: fixed; } .cost-summary th[rowspan=\"3\"] { display: none; } .cost-summary th, .cost-summary td { padding: 5px 2px; font-size: 11px; overflow-wrap: anywhere; } }\n");
        sb.append("      </style>\n");
        sb.append("      <title>ArmyCreator roster for ").append(HTMLEntities.htmlentities(xml.getArmyName())).append("</title>\n");
        sb.append("   </head>\n");
        sb.append("   <body>\n");
        sb.append("      <div class=\"roster-header\"><img src=\"data:image/jpeg;base64,").append(b64ArmyLogo).append("\" alt=\"\"><div><p>")
                .append(HTMLEntities.htmlentities(xml.getGameSystem())).append("</p><h1>")
                .append(HTMLEntities.htmlentities(xml.getArmyName())).append("</h1></div></div>\n");

        if (showButtons) {
            sb.append("      <div class=\"dont-print calculation-controls\"><input class=\"calculation-toggle\" type=\"button\" value=\"Disable/Enable calculation buttons\" onclick=\"disableAllButtons()\"></input></div>\n");
        }

        sb.append("      <div class=\"roster-scroll\">\n");
        sb.append("      <table class=\"users roster-heading-table\">\n");
        sb.append("         <tr class=\"roster-heading-row\">\n");
        sb.append("            <th class=\"row-1 roster-title\" style=\"text-align: left; width:40%;\">").append(xml.getGameSystem()).append(" - Army: ").append(HTMLEntities.htmlentities(xml.getArmyName())).append("</th>\n");
        sb.append("            <th class=\"roster-columns\">\n");
        sb.append("               <table style=\"border-bottom-style: hidden; border-top-style: hidden; border-right-style: hidden; border-left-style: hidden; width:100%;\">\n");
        sb.append("                  <tr>\n");
        sb.append("                      <th class=\"row-name\" style=\"border-right-style: hidden; border-left-style: hidden; text-align: left;\">Unit</th>\n");
        sb.append("                      <th class=\"row-amount\" style=\"border-right-style: hidden; border-left-style: hidden; text-align: center;\">#</th>\n");
        sb.append("                      <th class=\"row-options\" style=\"border-right-style: hidden; border-left-style: hidden; text-align: left;\">Options</th>\n");
        sb.append("                      <th class=\"row-costs\" style=\"border-right-style: hidden; border-left-style: hidden; text-align: left;\">Costs</th>\n");
        sb.append("                  </tr>\n");
        sb.append("               </table>\n");
        sb.append("            </th>\n");
        sb.append("         </tr>\n");

        String oldId = "";
        String oldRespId = "";
        String oldColor = "#FFFFFF";

        for (int i = 0; i < tableRooster.data.size(); i++) {
            String unitType = RosterChecks.multilineToOptions(tableRooster.data.get(i).unitType);
            String unitName = RosterChecks.multilineToOptions(tableRooster.data.get(i).unitName);
            if (unitType.isEmpty()) {
                unitType = xml.getCategoryForUnit(unitName);
            }
            String unitAmount = RosterChecks.multilineToOptions(tableRooster.data.get(i).unitAmount);
            String unitOptions = RosterChecks.multilineToOptions(tableRooster.data.get(i).unitOptions);
            String unitCosts = RosterChecks.multilineToOptions(tableRooster.data.get(i).unitCosts);
            String nickName = RosterChecks.multilineToOptions(tableRooster.data.get(i).nickName);
            if (nickName == null || !showComments) {
                nickName = "";
            }

            Vector<Vector<String>> profile = xml.getProfileForUnit(unitName, tableRooster.data.get(i).unitOptions);
            String basicUnitCosts = xml.getBasicCostsFromCount(unitName, unitAmount, "0");

            String bgcolor;

            if (oldColor.equals("#FFFFFF")) {
                bgcolor = "#F3F6F9";
            } else {
                bgcolor = "#FFFFFF";
            }

            String id = "";
            String respId = "";
            String tableBorder = "";
            try {
                id = RosterChecks.multilineToOptions(tableRooster.data.get(i).id);
                respId = RosterChecks.multilineToOptions(tableRooster.data.get(i).respId);
            } catch (Exception e) {
            }

            String preText = "";
            if (!respId.equals("")) {
                bgcolor = oldColor;
                preText = "Attached: ";
            }

            String nxmount = "1";
            try {
                String nxid = xml.getNxIDForUnit(unitName);
                nxmount = String.valueOf(((int) hash.get(nxid)));
            } catch (Exception e) {

            }
            String nxCosts = xml.getNxCosts(unitName, "1");

            Double mountNxCosts = 0.0;

            List<Object> objList = new Vector<>();
            for (String option : StringUtils.split(unitOptions, ";")) {
                objList.add((Object) option);
            }
            String mountID = Utils.checkAndGetMountNxID(unitName, objList, xml);
            String mountName = getMountFromOptions(unitName, objList);
            String mountType = xml.getCategoryForMount(mountName);
            Vector<Vector<String>> profilesMount = xml.getProfileForMount(mountName, tableRooster.data.get(i).unitOptions);
            profile.addAll(profilesMount);

            int mNx = 1;
            if (!mountID.isEmpty()) {
                //int mNx = 1;
                try {
                    mNx = (int) hash.get(mountID);
                } catch (Exception xxx) {
                }

                String mNxCosts = xml.getNxCostForMount(mountName);
                mountNxCosts = Double.parseDouble(mNxCosts);
            }

            String displayBasicCosts;
            if (Integer.parseInt(nxCosts) > 0) {
                displayBasicCosts = "(" + basicUnitCosts + "p + " + nxmount + "x" + nxCosts + "p";
            } else {
                displayBasicCosts = "(" + basicUnitCosts + "p";

            }

            Double mountAdditionalCosts = 0.0;
            if (mountNxCosts > 0) {
                displayBasicCosts = displayBasicCosts + " + Mount " + mNx + "x" + String.valueOf(mountNxCosts) + "p";
                mountAdditionalCosts = mNx * mountNxCosts;
            }
            displayBasicCosts = displayBasicCosts + ")";

            String description = xml.getDescriptionForUnit(unitName);
            if (!description.trim().endsWith(".")) {
                description = description + ".";
            }

            if (!mountName.isEmpty()) {
                description = description + " " + mountName + ": " + xml.getDescriptionForMount(mountName);
            }

            if (!description.trim().endsWith(".")) {
                description = description + ".";
            }

            StringBuilder optionDesc = new StringBuilder();
            StringBuilder optionList = new StringBuilder();
            String mountCosts = "0";
            Vector<String> tooltipOptions = new Vector<>();
            for (String option : StringUtils.split(unitOptions, ";")) {
                if (!option.isEmpty()) {
                    String cost = xml.getEquipmentCostForUnitEquipment(unitName, option);
                    if (option.equals(mountName)) {
                        mountCosts = Double.toString(Double.parseDouble(cost) + mountAdditionalCosts);
                    }
                    String desc = Utils.getDescriptionFromOption(option);
                    Vector<String> alternativeNames = xml.getItemAlternativeNames(option);
                    Boolean newDesc = false;
                    for (String name : alternativeNames) {
                        if (printedItems.indexOf(name) == -1) {
                            printedItems.add(name);
                            newDesc = true;
                        }
                    }
                    if (newDesc) {
                        if (allOptions.indexOf(desc) == -1) {
                            allOptions.add(desc);
                        }
                    }

                    optionList.append("&bull; ").append(HTMLEntities.htmlentities(option)).append(" (").append(cost).append("p)" + "<br>");

                    if (showItemTooltips && tooltipOptions.indexOf(desc) == -1) {
                        tooltipOptions.add(desc);
                        String descItem = xml.getItemDescription(desc);
                        if (!descItem.isEmpty()) {
                            descItem = Utils.fastReplace(descItem, " - ", "<br>- ");
                            descItem = Utils.fastReplace(descItem, "\n", "<br>");
                        }

                        if (!descItem.isEmpty() && !option.toLowerCase().equals(Utils.getTextForChampion(xml.getLanguage())) && !option.toLowerCase().equals(Utils.getTextForMusician(xml.getLanguage())) && !option.toLowerCase().equals(Utils.getTextForStandard(xml.getLanguage())) && !option.toLowerCase().equals("general")) {
                            optionDesc.append("<b>").append(desc).append("</b>: ").append(descItem).append("<br><br>");
                        }
                    }
                }
            }

            if (optionDesc.length() > 0) {
                optionDesc.delete(optionDesc.length() - 4, optionDesc.length());
            }

            List<String> standardOption = Utils.parseDescriptionForOptions(description, xml);

            for (String option : StringUtils.split(unitOptions, ";")) {
                String descOpt = xml.getItemDescription(option);
                if (descOpt != null && !descOpt.trim().isEmpty()) {
                    List<String> optionalItems = Utils.parseDescriptionForOptions(descOpt, xml);
                    if (optionalItems.size() > 0) {
                        for (int optCnt = 0; optCnt < optionalItems.size(); optCnt++) {
                            if (!standardOption.contains(optionalItems.get(optCnt))) {
                                standardOption.add(optionalItems.get(optCnt));
                            }
                        }
                    }
                }
            }

            if (standardOption.size() > 0) {
                for (int o = 0; o < standardOption.size(); o++) {
                    String option = standardOption.get(o);
                    List<String> optionOptions = Utils.parseDescriptionForOptions(Utils.removeHtmlParts(xml.getItemDescription(option)), xml);
                    for (String toCheck : optionOptions) {
                        if (!xml.getItemDescription(toCheck).isEmpty() && standardOption.indexOf(toCheck) == -1) {
                            standardOption.add(toCheck);
                        }
                    }
                }
                for (int o = 0; o < standardOption.size(); o++) {
                    Vector<String> alternativeNames = xml.getItemAlternativeNames(standardOption.get(o));

                    boolean isAlreadyInOptions = false;
                    for (String name : alternativeNames) {
                        if (allOptions.indexOf(name) != -1) {
                            isAlreadyInOptions = true;
                        }
                    }

                    if (allOptions.indexOf(standardOption.get(o)) == -1 && !isAlreadyInOptions) {
                        allOptions.add(standardOption.get(o));
                    }
                }
            }

            String tempStyle = "";
            sb.append("      </table>\n");
            if (preText.equals("")) {
                sb.append("      <br>\n");
            } else {
                tempStyle = "style=\"border-top-style: hidden;\"";

            }
            sb.append("      <table class=\"users\" ").append(tempStyle).append(">\n");
            sb.append("                  <tr class=\"roster-unit-row\" style=\"background-color:").append(bgcolor).append("\">\n");
            sb.append("                     <td class=\"row-1 profile-cell\" style=\"text-align: left; width:40%;\">\n");
            sb.append("                        <table style=\"padding: 0; width:100%;\">\n");
            sb.append("                           <tr>\n");

            for (int g = 0; g < xml.profileDescription.profileInfo.size(); g++) {
                if ((g != profileType - 1)) {
                    sb.append("                              <th style=\"text-align: center; width:9%;\">").append(xml.profileDescription.profileInfo.get(g).getName()).append("</th>\n");
                }
            }
            sb.append("                           </tr>\n");

            //print profiles for unit
            for (int p = 0; p < profile.size(); p++) {
                if ((p != profileType - 1) && (profile.get(p).get(0).equals("Champion") && optionList.toString().indexOf("Champion") != -1) || (!profile.get(p).get(0).equals("Champion"))) {
                    sb.append("                           <tr>\n");
                    int colspan = xml.profileDescription.profileInfo.size();
                    String typeString = "";
                    if (profileType > -1) {
                        colspan--;
                        String typeValue = profile.get(p).get(profileType).trim();
                        if (!typeValue.isEmpty() && !typeValue.equals("-")) {
                            typeString = "<i> (" + xml.profileDescription.profileInfo.get(profileType - 1).getName() + ": " + profile.get(p).get(profileType) + ")</i>";
                        }
                    }
                    sb.append("                              <td colspan=\"").append(colspan).append("\" style=\"").append("\">\n");
                    sb.append("                                 ").append("<b>").append(profile.get(p).get(0)).append("</b>").append(typeString).append("\n");
                    sb.append("                              </td>\n");
                    sb.append("                           </tr>\n");
                    sb.append("                           <tr>\n");

                    for (int w = 1; w < profile.get(p).size(); w++) {
                        if (w != profileType) {
                            String profileValue = profile.get(p).get(w);
                            sb.append("                              <td class=\"profilevalue\" style=\"text-align: center; width:9%;\">").append(profileValue).append("</td>\n");
                        }

                    }

                    sb.append("                           </tr>\n");

                    if ((p != profileType - 1) && profile.get(p).get(0).equals(mountName) && !mountType.toLowerCase().equals("cav")) {
                        if (showButtons) {
                            String calulatorCosts = mountCosts.trim();
                            String calulatorCostsHalf = Float.toString(Float.parseFloat(calulatorCosts) / 2);
                            sb.append("                              <tr class=\"dont-print\"><td colspan=").append(colspan).append(" style=\"text-align:right;\">\n"); //bgcolor
                            sb.append("                              <input class=\"canBeDisabled calc-button calc-button-add\" style=\"display:none;\" type=\"button\" value=\"+100%\" onclick=\"fSumme('+',").append(calulatorCosts).append(")\"></input> \n");
                            sb.append("                              <input class=\"canBeDisabled calc-button calc-button-subtract\" style=\"display:none;\" type=\"button\" value=\"-100%\" onclick=\"fSumme('-',").append(calulatorCosts).append(")\"></input> \n");
                            sb.append("                              <input class=\"canBeDisabled calc-button calc-button-add\" style=\"display:none;\" type=\"button\" value=\"+50%\" onclick=\"fSumme('+',").append(calulatorCostsHalf).append(")\"></input> \n");
                            sb.append("                              <input class=\"canBeDisabled calc-button calc-button-subtract\" style=\"display:none;\" type=\"button\" value=\"-50%\" onclick=\"fSumme('-',").append(calulatorCostsHalf).append(")\"></input> \n");
                            sb.append("                              </td></tr>\n");
                            //sb.append(mountCosts+"\n<br>");
                        }
                    } else if ((p != profileType - 1) && profile.get(p).get(0).equals(unitName) && !mountCosts.equals("0") && !mountType.toLowerCase().equals("cav")) {
                        if (showButtons) {
                            String calulatorCosts = Double.toString(Double.parseDouble(unitCosts.trim()) - Double.parseDouble(mountCosts));
                            String calulatorCostsHalf = Float.toString(Float.parseFloat(calulatorCosts) / 2);
                            sb.append("                              <tr class=\"dont-print\"><td colspan=").append(colspan).append(" style=\"text-align:right;\">\n");
                            sb.append("                              <input class=\"canBeDisabled calc-button calc-button-add\" style=\"display:none;\" type=\"button\" value=\"+100%\" onclick=\"fSumme('+',").append(calulatorCosts).append(")\"></input> \n");
                            sb.append("                              <input class=\"canBeDisabled calc-button calc-button-subtract\" style=\"display:none;\" type=\"button\" value=\"-100%\" onclick=\"fSumme('-',").append(calulatorCosts).append(")\"></input> \n");
                            sb.append("                              <input class=\"canBeDisabled calc-button calc-button-add\" style=\"display:none;\" type=\"button\" value=\"+50%\" onclick=\"fSumme('+',").append(calulatorCostsHalf).append(")\"></input> \n");
                            sb.append("                              <input class=\"canBeDisabled calc-button calc-button-subtract\" style=\"display:none;\" type=\"button\" value=\"-50%\" onclick=\"fSumme('-',").append(calulatorCostsHalf).append(")\"></input> \n");
                            sb.append("                              </td></tr>\n");
                            //sb.append(mountCosts+"\n<br>");
                        }
                    }
                }
            }
            /* print unitname, amount, options, costs and in new line description*/
            sb.append("                        </table>\n");

            if (showButtons && (mountCosts.equals("0") || mountType.toLowerCase().equals("cav"))) {
                String calulatorCosts = Double.toString(Double.parseDouble(unitCosts.trim()) - Double.parseDouble(mountCosts));
                if (mountType.toLowerCase().equals("cav")) {
                    calulatorCosts = unitCosts.trim();
                }
                String calulatorCostsHalf = Float.toString(Float.parseFloat(calulatorCosts) / 2);
                sb.append("                              <div class=\"dont-print\" style=\"margin-top: 2px; text-align:right;\">\n");
                sb.append("                              <input class=\"canBeDisabled calc-button calc-button-add\" style=\"display:none;\" type=\"button\" value=\"+100%\" onclick=\"fSumme('+',").append(calulatorCosts).append(")\"></input> \n");
                sb.append("                              <input class=\"canBeDisabled calc-button calc-button-subtract\" style=\"display:none;\" type=\"button\" value=\"-100%\" onclick=\"fSumme('-',").append(calulatorCosts).append(")\"></input> \n");
                sb.append("                              <input class=\"canBeDisabled calc-button calc-button-add\" style=\"display:none;\" type=\"button\" value=\"+50%\" onclick=\"fSumme('+',").append(calulatorCostsHalf).append(")\"></input> \n");
                sb.append("                              <input class=\"canBeDisabled calc-button calc-button-subtract\" style=\"display:none;\" type=\"button\" value=\"-50%\" onclick=\"fSumme('-',").append(calulatorCostsHalf).append(")\"></input> \n");
                sb.append("                              </div>\n");
            }

            sb.append("                     </td>\n");
            sb.append("                     <td class=\"unit-details\">\n");
            sb.append("                        <table style=\"border-bottom-style: hidden; border-top-style: hidden; border-left-style: hidden; width:100%; ").append(tableBorder).append("\">\n");
            sb.append("                           <tr class=\"stacked-columns\"><th class=\"row-name\">Unit</th><th class=\"row-amount\">#</th><th class=\"row-options\">Options</th><th class=\"row-costs\">Costs</th></tr>\n");
            sb.append("                           <tr>\n");
            if (!nickName.equals("")) {
                nickName = "<br><i>\"" + HTMLEntities.htmlAngleBrackets(HTMLEntities.htmlentities(nickName)) + "\"</i>";
            }
            sb.append("                              <td class=\"row-name\" style=\"text-align: left;\"><b>").append(preText).append(HTMLEntities.htmlentities(unitName)).append("</b> <small>(").append(unitType).append(")</small>").append(nickName).append("<br>").append(displayBasicCosts).append("</td>").append("\n");
            sb.append("                              <td class=\"row-amount\" style=\"text-align: center;\">").append(HTMLEntities.htmlentities(unitAmount)).append("</td>\n");

            //Create tooltip for items in HTML
            String tooltip = "";
            String onclick = "";
            String uuid = UUID.randomUUID().toString().replace("-", "");
            if (showItemTooltips) {
                tooltip = "<span id=\"" + uuid + "\" class=\"tooltip\">" + optionDesc.toString() + "</span>";
                if (optionDesc.length() == 0) {
                    tooltip = "";
                }
                if (!tooltip.isEmpty()) {
                    //button = "<button class=\"button\" onclick=\"openCloseSpan('" + uuid + "')\">Info</button>";
                    onclick = "onclick=\"openCloseSpan('" + uuid + "')\"";
                }
            }

            // Generate description for rules / items in unit description
            String tooltipGeneralDescription = "";
            String onclickGeneralDescription = "";
            String rulesGeneralDescritpion = Utils.getHtmlDescTooltip(description, "", xml);
            String uuidGeneralDescription = UUID.randomUUID().toString().replace("-", "");
            if (showItemTooltips) {
                tooltipGeneralDescription = "<span id=\"" + uuidGeneralDescription + "\" class=\"tooltip\">" + rulesGeneralDescritpion + "</span>";
            }
            if (rulesGeneralDescritpion.length() == 0) {
                tooltipGeneralDescription = "";
            }
            if (!tooltipGeneralDescription.isEmpty()) {
                //button = "<button class=\"button\" onclick=\"openCloseSpan('" + uuid + "')\">Info</button>";
                onclickGeneralDescription = "onclick=\"openCloseSpan('" + uuidGeneralDescription + "')\"";
            }
            //End of generate description for rules / items in unit description

            sb.append("                              <td ").append(onclick).append(" class=\"row-options\" style=\"text-align: left;\">").append(optionList.toString()).append("<br>").append(tooltip).append("</td>\n");
            if (!tooltip.isEmpty()) {
                sb.append("                              <script>document.getElementById('").append(uuid).append("').style.display = 'none';</script>\n");
            }
            sb.append("                              <td class=\"row-costs\" style=\"border-right-style: hidden; text-align: left;\">").append(HTMLEntities.htmlentities(unitCosts)).append("</td>\n");
            sb.append("                           </tr>\n");
            sb.append("                           <tr>\n");
            sb.append("                              <td ").append(onclickGeneralDescription).append(" class=\"row-description\" colspan=4>").append(description).append(tooltipGeneralDescription).append("</td>\n");
            if (!tooltipGeneralDescription.isEmpty()) {
                sb.append("                              <script>document.getElementById('").append(uuidGeneralDescription).append("').style.display = 'none';</script>\n");
            }
            sb.append("                           </tr>\n");
            sb.append("                        </table>\n");
            sb.append("                     </td>\n");
            sb.append("                  </tr>\n");

            oldId = id;
            oldRespId = respId;
            oldColor = bgcolor;
        }

        sb.append("                  <tr class=\"roster-tail\">\n");
        sb.append("                     <td colspan=2 style=\"width:100%; border-bottom-style: hidden;border-left-style: hidden;border-right-style: hidden;\">\n");
        sb.append("                     </td>\n");
        sb.append("                  </tr>\n");

        sb.append("      </table>\n");

        /* Calculation buttons for killed general, quarters, standards,... */
        sb.append("      </div>\n");
        if (showButtons) {
            sb.append("      <div class=\"dont-print calculation-adjustments\">");
            sb.append("      <label class=\"canBeDisabled label\"><br></label><br>\n");
            sb.append("      <input class=\"canBeDisabled calc-button calc-button-add\" style=\"display:none;\" type=\"button\" value=\"+100 points\" onclick=\"fSumme('+','100')\"></input> \n");
            sb.append("      <input class=\"canBeDisabled calc-button calc-button-subtract\" style=\"display:none;\" type=\"button\" value=\"-100 points\" onclick=\"fSumme('-','100')\"></input> <label class=\"canBeDisabled label calculation-note\" style=\"display: none;\">(e.g. for killed general, max. conquered standards, per held field quarter)<br></label>\n");
            sb.append("      </div>");
        }

        /* print item descriptions */
        Collections.sort(allOptions);
        if (showItemDescription) {
            if (allOptions.size() > 0) {
                sb.append("      <div class=\"description-heading\"><p class=\"section-title\">Item descriptions</p>\n");
                sb.append("         <input class=\"description-toggle\" type=\"button\" value=\"Show/Hide descriptions\" onclick=\"openCloseSpan('descriptionTable')\"></input></div>\n");
                sb.append("      <p id=\"descriptionStatus\" class=\"description-status\" style=\"display: none;\">Item descriptions are hidden</p>\n");
                sb.append("      <div id=\"descriptionTable\">\n");

                for (int o = 0; o < allOptions.size(); o++) {
                    String itemName = allOptions.get(o);
                    String desc = xml.getItemDescription(itemName);
                    if (!desc.isEmpty()) {
                        desc = Utils.fastReplace(desc, " - ", "<br>- ");
                        desc = Utils.fastReplace(desc, "\n", "<br>");

                        sb.append("         <table class=\"users\" style=\"table-layout: fixed; width: 100%; vertical-align: text-top; ").append("\"><tr><td style=\"width:20%; border-bottom-style: hidden;\">").append(itemName).append("</td><td style=\"width:80%; border-bottom-style: hidden;\">").append(desc).append("</td></tr></table>\n");
                    }
                }
                sb.append("         <table style=\"table-layout: fixed; width: 100%; vertical-align: text-top;\"><tr><td style=\"width:20%; border-bottom-style: hidden; border-left-style: hidden; border-right-style: hidden;\">").append("").append("</td><td style=\"width:80%; border-bottom-style: hidden; border-left-style: hidden; border-right-style: hidden;\">").append("").append("</td></tr></table>\n");
                sb.append("      </div>\n");
            }
        }

        /* print cost summary*/
        String htmlLogoString = "<img src=\"data:image/jpeg;base64," + b64ArmyLogo + "\" alt=\"Army logo\">";
        sb.append("      <br>\n");
        if (tableRooster.armyPoints > 0.0) {
            sb.append("      <p class=\"section-title\">Cost summary (<b>").append(tableRooster.armyPoints).append("p</b>):</p>\n");
        } else {
            sb.append("      <p class=\"section-title\">Cost summary:</p>\n");
        }
        sb.append("      <div class=\"summary-scroll\">\n");
        sb.append("      <table class=\"cost-summary\" style=\"page-break-inside: avoid; width:100%;").append("\">\n");
        sb.append("         <tr>\n");
        sb.append("            <th style=\"width:65px;\" rowspan=\"3\">").append(htmlLogoString).append("</th>");

        Vector<String> statistics = Utils.calculateCosts(tableRooster, xml);
        int lines = statistics.size();

        if (xml.getGameSystem().toLowerCase().equals("warhammerce")) {
            lines = lines - 2;
        } else {
            lines = lines - 1;
        }

        for (int i = 0; i < lines; i++) {
            sb.append("            <th>").append(xml.categoryDescription.categoryInfo.get(i).categoryName).append("</th>\n");
        }
        sb.append("            <th>Complete</th>\n");
        if (showButtons) {
            sb.append("            <th class=\"dont-print calculated-points-heading\">Sum of calculated unit points</th>\n");
        }
        sb.append("         </tr>\n");
        sb.append("         <tr>\n");

        for (int i = 0; i < lines; i++) {
            sb.append("            <td style=\"text-align: center;\">").append(statistics.get(i)).append("</td>\n");

        }

        Double completePoints;
        if (xml.getGameSystem().toLowerCase().equals("warhammerce")) {
            completePoints = Double.parseDouble(statistics.get(lines + 1));
            sb.append("            <td style=\"background-color: #E6E6E6; text-align: center;\">").append(statistics.get(lines + 1)).append("</td>\n");
        } else {
            completePoints = Double.parseDouble(statistics.get(lines));
            sb.append("            <td style=\"background-color: #E6E6E6; text-align: center;\">").append(statistics.get(lines)).append("</td>\n");
        }

        if (showButtons) {
            sb.append("            <td class=\"dont-print calculated-points-cell\">\n");
            sb.append("                 <form method=\"get\" name=\"Form1\">\n");
            sb.append("                   <input class=\"calculated-points-value\" type=\"text\" name=\"txtSumme\" value=\"0\" readonly></input>\n");
            sb.append("                 </form>	\n");
            sb.append("            </td>\n");
        }
        sb.append("         </tr>\n");
        sb.append("         <tr>\n");
//        sb.append("            <td colspan=" + (lines + 1) + " style=\"text-align:center;\">").append("").append("</td>\n");

        for (int i = 0; i < lines; i++) {
            Double points = Double.parseDouble(statistics.get(i));

            sb.append("            <td style=\"text-align: center;\"><i>").append(String.format("%.2f", points / completePoints * 100)).append("%</i></td>\n");

        }
        sb.append("<td></td>");

        if (showButtons) {
            sb.append("            <td class=\"dont-print\" style=\"text-align: center;\"><input class=\"calculation-reset\" type=\"button\" value=\"Reset\" onclick=\"resetCalculation()\"></input></td>\n");
        }
        sb.append("         </tr>\n");
        sb.append("      </table>\n");
        sb.append("      </div>\n");

        /* print slot count */
        //       sb.append("      <br>\n");
        if (xml.getGameSystem().toLowerCase().equals("warhammerce")) {
            sb.append("      <p style=\"").append("\">\n");
            sb.append("      Deployment slots: ").append(statistics.get(lines)).append("\n");
            sb.append("      </p>\n");
        }

        /* print version numbers */
        sb.append("      <p style=\"").append("\">\n");
        sb.append("         ArmyCreator version").append(versionAdditive).append(": ").append(Utils.VERSION).append("<br>\n");
        sb.append("         Version of datafile: ").append(xmlDataVersion).append("<br>\n");
        sb.append("         LRB version: ").append(xmlLrbVersion).append("<br>\n");
        sb.append("      </p>\n      <br>\n");

        sb.append("      <p style=\"").append("\">\n");

        StringBuilder sbErrors = new StringBuilder();
        String errors;
        if (globalErrors.equals("")) {
            errors = RosterChecks.checkRoosterForErrors(tableRooster, xml);
        } else {
            errors = globalErrors;
        }
        errors = Utils.fastReplace(errors, "\n", "<br>");
        sbErrors.append(errors);

        sb.append("      <table class=\"validation-summary\" style=\"page-break-inside: avoid; width:100%;").append("\">\n");
        sb.append("         <tr>\n");
        sb.append("            <td style=\"width: 80px; white-space: nowrap; text-align: center; padding: 0 5px;\">").append(htmlSrcImgACLogo).append("</td>\n");
        sb.append("            <td style=\"width: auto; \">");

        if (sbErrors.toString().isEmpty()) {
            sb.append("<b>Automatic error check:</b><br>No errors have been found!<br>");
        } else {
            sb.append("<b>Automatic error check:</b><br>").append(sbErrors);

        }

        sb.append("</td>\n");
        sb.append("         </tr>\n");
        sb.append("      </table>\n");

        sb.append("      </p>\n");

        sb.append("   <script>\n");
        sb.append("   	function openCloseSpan(uuid) {\n");
        sb.append("   		var span = document.getElementById(uuid);\n");
        sb.append("   		if (uuid === 'descriptionTable') {\n");
        sb.append("   			var status = document.getElementById('descriptionStatus');\n");
        sb.append("   			if (span.style.display === 'none') {\n");
        sb.append("   				span.style.display = 'block';\n");
        sb.append("   				status.style.display = 'none';\n");
        sb.append("   			} else {\n");
        sb.append("   				span.style.display = 'none';\n");
        sb.append("   				status.style.display = 'block';\n");
        sb.append("   			}\n");
        sb.append("   			return false;\n");
        sb.append("   		}\n");
        sb.append("   		if (span.style.display === 'none') {\n");
        sb.append("   			span.style.display = 'block';\n");
        sb.append("   			return false;\n");
        sb.append("   		} else {\n");
        sb.append("   			span.style.display = 'none';\n");
        sb.append("   			return false;\n");
        sb.append("   		}\n");
        sb.append("   	}\n");
        sb.append("     function disableAllButtons() {\n");
        sb.append("         var x = document.getElementsByClassName(\"canBeDisabled\");");
        sb.append("         var i;\n");
        sb.append("         for (i = 0; i < x.length; i++) {\n");
        sb.append("              if (x[i].style.display  == 'none') {x[i].style.display = 'inline';}\n");
        sb.append("              else if (x[i].style.display != 'none') {x[i].style.display = 'none';}\n");
        sb.append("         }\n");
        sb.append("     }\n");

        if (showButtons) {
            sb.append("	function resetCalculation() {\n");
            sb.append("		document.Form1.txtSumme.value = 0;\n");
            sb.append("	}\n");
            sb.append("	\n");
            sb.append("	function fSumme(operation1, value1)\n");
            sb.append("	{\n");
            sb.append("		if (operation1 == \"-\") {\n");
            sb.append("			document.Form1.txtSumme.value = parseFloat(document.Form1.txtSumme.value)-parseFloat(value1);\n");
            sb.append("			document.getElementById(\"snack\").innerHTML  = \"Removed \"+value1+\" from sum.\";\n");
            sb.append("		} else if (operation1 == \"+\") {\n");
            sb.append("			document.Form1.txtSumme.value = parseFloat(document.Form1.txtSumme.value)+parseFloat(value1);\n");
            sb.append("			document.getElementById(\"snack\").innerHTML  = \"Added \"+value1+\" to sum.\";\n");
            sb.append("		}\n");
            sb.append("		\n");
            sb.append("		if (document.Form1.txtSumme.value < 0 ) {\n");
            sb.append("			document.Form1.txtSumme.value = 0;\n");
            sb.append("		}\n");
            sb.append("		var x = document.getElementById(\"snackbar\");\n");
            sb.append("		x.className = \"show\";\n");
            sb.append("		setTimeout(function(){ x.className = x.className.replace(\"show\", \"\"); }, 3000);\n");
            sb.append("	}\n");
        }

        sb.append("   </script>\n");

        if (showButtons) {
            sb.append("   <div id=\"snackbar\"><label id=\"snack\">...</label></div>\n");
        }

        /*
        if (showButtons) {
            sb.append("      <div class=\"dont-print\"><input style=\"-webkit-appearance: none; -moz-appearance: none; appearance: none; border: 1px solid black;\" type=\"button\" value=\"Disable/Enable calculation buttons\" onclick=\"disableAllButtons()\"></input><br></div>\n");
        }
         */
        sb.append("   </body>\n");
        sb.append("</html>\n");

        return sb.toString();
    }

    /**
     * Runs the legacy command-line roster-to-HTML path for a roster file.
     * @param args command-line arguments; unused by this entry point
     */
    public static void main(String args[]) {
        try {
            if (args.length > 0) {
                HTMLRoster html = new HTMLRoster(args[0]);
            } /*else if (Files.exists(Paths.get("build/classes/ovaron/icons/icon.png"))) {
                HTMLRoster html = new HTMLRoster("versuch2.rst");
            } */ else {
                System.out.println("Use filename of RST file as parameter 1");
            }
        } catch (Exception ex) {
            //ex.printStackTrace();
            //System.out.println(ex.getMessage());
        }
    }

}
