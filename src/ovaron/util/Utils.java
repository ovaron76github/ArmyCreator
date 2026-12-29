package ovaron.util;

import ovaron.roster.RosterChecks;
import ovaron.model.RosterData;
import ovaron.model.XMLDatabase;

import ovaron.ArmyCreator;

import java.awt.Image;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Vector;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.ImageIcon;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import org.apache.commons.lang3.StringUtils;
import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import ovaron.roster.ProfileFormat;
import ovaron.roster.RosterCodec;
import ovaron.roster.RosterCostCalculator;
import ovaron.roster.RosterTextExport;

/**
 * Shared helpers for runtime paths, roster parsing, formatting and UI
 * resources.
 *
 * <p>This class is used across the desktop application, HTTP server, cloud
 * integration and update flow. In particular, its data-directory resolution
 * must agree with the way army XML data is deployed.</p>
 */
public class Utils {

    public static final String VERSION = "3.95";
    static final String VERSION_MARKER = "b"; //empty=stable b=beta

    /**
     * Combines the application's numeric version with its optional beta marker.
     *
     * @return version string displayed by the desktop and update manager
     */
    public static String getDisplayVersion() {
        return VERSION + VERSION_MARKER;
    }

    /**
     * Reports whether this build is marked as a beta release.
     *
     * @return {@code true} when the compile-time version marker is {@code b}
     */
    public static boolean isBetaVersion() {
        return "b".equalsIgnoreCase(VERSION_MARKER.trim());
    }

    /**
     * Adds the beta suffix to a version for user-facing update messages.
     *
     * @param version numeric version text
     * @param betaVersion whether the version belongs to the beta channel
     * @return version text with {@code b} appended only for beta releases
     */
    public static String formatVersionForDisplay(String version, boolean betaVersion) {
        return version + (betaVersion ? "b" : "");
    }

    //Define different html display options for unit selection
    public static final String HTML_UNIT_NORMAL_PREFIX = "<html>&ndash; ";
    public static final String HTML_UNIT_NORMAL_SUFIX = "</html>";
    public static final String HTML_UNIT_NX_PREFIX = "<html>&bull; ";
    public static final String HTML_UNIT_NX_SUFIX = "</html>";
    public static final String HTML_UNIT_ELEMENTS_TO_DELETE[] = {"<html>", "</html>", "<i>", "</i>", "&ndash; ", "&bull; ", "<u>", "</u>"};
    public static final String HTML_DESC_REMOVE_ELEMENTS[] = {"<br>", "<html>", "</html>", "<b>", "</b>", "<i>", "</i>", "<u>", "</u>"};
    public static final int TOOLTIP_DISMISS_TIME = 15000;

    private static Map<String, String> htmlItemDesc = new HashMap<>();

    /**
     * Appends an exception stack trace to {@code errors.log} when error logging is enabled.
     *
     * @param logErrors whether writing to the log is enabled
     * @param e exception to record
     */
    public static void logException(Boolean logErrors, Exception e) {
        if (logErrors) {
            try {
                FileWriter fstream = new FileWriter("errors.log", true);
                BufferedWriter out = new BufferedWriter(fstream);
                Date now = new Date();
                out.append("---------------------------------------------------\n" + now.toString() + ":\n");
                PrintWriter pWriter = new PrintWriter(out, true);
                e.printStackTrace(pWriter);
                out.close();
                fstream.close();
            } catch (Exception ie) {
            }
        }
    }

    /**
     * Replaces occurrences of one literal substring with another.
     *
     * @param source text to search; {@code null} is treated as empty text
     * @param os substring to replace
     * @param ns replacement text
     * @return text with matching occurrences replaced
     */
    public static String fastReplace(String source, String os, String ns) {
        if (source == null) {
            return "";
        }
        int i = 0;
        if ((i = source.indexOf(os, i)) >= 0) {
            char[] sourceArray = source.toCharArray();
            char[] nsArray = ns.toCharArray();
            int oLength = os.length();
            StringBuilder buf = new StringBuilder(sourceArray.length);
            buf.append(sourceArray, 0, i).append(nsArray);
            i += oLength;
            int j = i;
            // Replace all remaining instances of oldString with newString.
            while ((i = source.indexOf(os, i)) > 0) {
                buf.append(sourceArray, j, i - j).append(nsArray);
                i += oLength;
                j = i;
            }
            buf.append(sourceArray, j, sourceArray.length - j);
            source = buf.toString();
            buf.setLength(0);
        }

        return source;
    }

    /**
     * Smoothly scales an icon's image to the requested dimensions.
     *
     * @param icon source icon
     * @param width target width in pixels
     * @param height target height in pixels
     * @return a new icon wrapping the scaled image
     */
    public static ImageIcon resizeIcon(ImageIcon icon, int width, int height) {
        ImageIcon result;

        Image img = icon.getImage();
        Image newimg = img.getScaledInstance(width, height, java.awt.Image.SCALE_SMOOTH);
        result = new ImageIcon(newimg);

        return result;
    }

    /**
     * Removes each literal substring in sequence from the supplied text.
     *
     * @param source text to edit; {@code null} is treated as empty text
     * @param os substrings to remove
     * @return text with the listed substrings removed
     */
    public static String removeStrings(String source, String[] os) {
        if (source == null) {
            return "";
        }

        char[] nsArray = "".toCharArray();
        StringBuilder buf;
        for (String o : os) {
            int i = 0;
            if ((i = source.indexOf(o, i)) >= 0) {
                int oLength = o.length();
                char[] sourceArray = source.toCharArray();
                buf = new StringBuilder(sourceArray.length);
                buf.append(sourceArray, 0, i).append(nsArray);
                i += oLength;
                int j = i;
                // Replace all remaining instances of oldString with newString.
                while ((i = source.indexOf(o, i)) > 0) {
                    buf.append(sourceArray, j, i - j).append(nsArray);
                    i += oLength;
                    j = i;
                }
                buf.append(sourceArray, j, sourceArray.length - j);
                source = buf.toString();
                buf.setLength(0);
            }
        }

        return source;
    }

    /**
     * Replaces each listed literal substring with the same replacement text.
     *
     * @param source text to edit; {@code null} is treated as empty text
     * @param os substrings to replace, applied in array order
     * @param ns replacement text
     * @return text after all listed replacements
     */
    public static String replaceStrings(String source, String[] os, String ns) {
        if (source == null) {
            return "";
        }
        char[] nsArray = ns.toCharArray();
        StringBuilder buf;
        for (String o : os) {
            int i = 0;
            if ((i = source.indexOf(o, i)) >= 0) {
                int oLength = o.length();
                char[] sourceArray = source.toCharArray();
                buf = new StringBuilder(sourceArray.length);
                buf.append(sourceArray, 0, i).append(nsArray);
                i += oLength;
                int j = i;
                // Replace all remaining instances of oldString with newString.
                while ((i = source.indexOf(o, i)) > 0) {
                    buf.append(sourceArray, j, i - j).append(nsArray);
                    i += oLength;
                    j = i;
                }
                buf.append(sourceArray, j, sourceArray.length - j);
                source = buf.toString();
                buf.setLength(0);
            }
        }

        return source;
    }

    /**
     * Gets the localized roster label for a standard bearer.
     *
     * @param language three-letter army-data language code
     * @return {@code standarte} for German data and {@code standard} otherwise
     */
    public static String getTextForStandard(String language) {
        String result = "";

        switch (language.toLowerCase()) {
            case "eng":
                result = "standard";
                break;
            case "deu":
                result = "standarte";
                break;
            default:
                result = "standard";
                break;
        }

        return result;
    }

    /**
     * Gets the localized roster label for a champion.
     *
     * @param language three-letter army-data language code
     * @return champion label used by the roster format
     */
    public static String getTextForChampion(String language) {
        String result = "";

        switch (language.toLowerCase()) {
            case "eng":
                result = "champion";
                break;
            case "deu":
                result = "champion";
                break;
            default:
                result = "champion";
                break;
        }

        return result;
    }

    /**
     * Gets the localized roster label for a musician.
     *
     * @param language three-letter army-data language code
     * @return {@code musiker} for German data and {@code musician} otherwise
     */
    public static String getTextForMusician(String language) {
        String result = "";

        switch (language.toLowerCase()) {
            case "eng":
                result = "musician";
                break;
            case "deu":
                result = "musiker";
                break;
            default:
                result = "musician";
                break;
        }

        return result;
    }

    /**
     * Converts text to lowercase using the default locale.
     *
     * @param value text to convert
     * @return lowercase text
     */
    public static String toLowerCase(String value) {
        return value.toLowerCase();
    }

    /**
     * Converts text to uppercase using the default locale.
     *
     * @param pString text to convert
     * @return uppercase text
     */
    public static String toUpperString(String pString) {
        return pString.toUpperCase();
    }

    /**
     * Removes straight, curly, acute, and grave apostrophe characters from text.
     *
     * @param txt text to normalize for matching
     * @return text without the supported apostrophe characters
     */
    public static String removeSpecialCharacters(String txt) {
        String result = StringUtils.replace(txt, "’", "");
        result = StringUtils.replace(result, "'", "");
        result = StringUtils.replace(result, "´", "");
        result = StringUtils.replace(result, "`", "");

        return result;
    }

    /**
     * Reads a UTF-8 text file, returning empty text when the file cannot be read.
     *
     * @param filename file path to read
     * @return decoded file contents or an empty string after a read failure
     */
    public static String readFile(String filename) {
        byte[] encoded = "".getBytes(StandardCharsets.UTF_8);
        try {
            encoded = Files.readAllBytes(Paths.get(filename));
        } catch (Exception e) {
        }
        return new String(encoded, StandardCharsets.UTF_8);
    }

    /**
     * Splits one serialized roster line using the shared RST field codec.
     *
     * @param line RST line to parse
     * @return parsed field values in their serialized order
     */
    public static String[] parseRosterFields(String line) {
        return RosterCodec.parseFields(line);
    }

    /**
     * Parses a complete serialized RST document into roster rows and metadata.
     *
     * @param data RST text, commonly received Base64-encoded by the HTTP API
     * @return parsed roster model
     */
    public static RosterData getRosterDataRST(String data) {
        return RosterCodec.parse(data);
    }

    /**
     * Removes the configured HTML wrappers and emphasis elements used in unit labels.
     *
     * @param txt text containing presentation markup
     * @return text without the configured unit-label HTML fragments
     */
    public static String removeHtmlParts(String txt) {
        String newTxt = txt;

        for (String HTML_UNIT_ELEMENTS_TO_DELETE1 : HTML_UNIT_ELEMENTS_TO_DELETE) {
            newTxt = StringUtils.replace(newTxt, HTML_UNIT_ELEMENTS_TO_DELETE1, "");
        }

        return newTxt;
    }

    /**
     * Extracts an option's display name from its serialized roster representation.
     *
     * @param option roster option value, potentially including formatting or annotations
     * @return normalized option name used for army-database lookups
     */
    public static String getNameFromString(String option) {
        if (option == null) {
            option = "";
        }
        String[] opt = StringUtils.split(option, "@");

        try {
            return removeHtmlParts(opt[0].trim());
        } catch (Exception e) {
            return option;
        }
    }

    /**
     * Reads a roster file and parses its contents as RST.
     *
     * @param file path to the roster file
     * @return parsed roster data; unreadable files follow {@link #readFile(String)} behavior
     */
    public static RosterData getRosterData(String file) {
        RosterData result = new RosterData();

        String data = readFile(file);
        result = getRosterDataRST(data);
        return result;
    }

    /**
     * Finds the first selected mount in the supplied option objects.
     *
     * @param unitName unit whose equipment types are checked
     * @param options selected options represented as objects containing option strings
     * @param xml army equipment database
     * @return mount option name, or an empty string when none is selected
     */
    public static String getMountFromOptions(String unitName, List<Object> options, XMLDatabase xml) {
        for (Object obj : options) {
            String option = (String) obj;
            option = getNameFromString(option);
            if (RosterChecks.isTypeMount(xml.getEquipmentTypeforUnit(unitName, option))) {
                return option;
            }
        }
        return "";
    }

    /**
     * Finds the first selected mount in a list of option names.
     *
     * @param unitName unit whose equipment types are checked
     * @param options selected option names
     * @param xml army equipment database
     * @return mount option name, or an empty string when none is selected
     */
    public static String getMountFromOptionsList(String unitName, List<String> options, XMLDatabase xml) {
        for (String option : options) {
            option = getNameFromString(option);
            if (RosterChecks.isTypeMount(xml.getEquipmentTypeforUnit(unitName, option))) {
                return option;
            }
        }
        return "";
    }

    /**
     * Returns the repeat-count identifier for the selected mount, when present.
     *
     * @param unitName unit whose options are inspected
     * @param options selected options represented as option strings
     * @param xml army equipment database
     * @return mount Nx identifier, or an empty string if no mount is selected
     */
    public static String checkAndGetMountNxID(String unitName, List<Object> options, XMLDatabase xml) {
        String usedMount = getMountFromOptions(unitName, options, xml);
        String mountID = "";

        if (RosterChecks.isTypeMount(xml.getEquipmentTypeforUnit(unitName, usedMount))) {
            mountID = xml.getNxIDForMount(usedMount);
        }

        return mountID;
    }

    /**
     * Counts the unit slots used by a roster under the loaded army rules.
     *
     * @param tableRooster roster to inspect
     * @param xml army rules database
     * @return calculated slot count
     */
    public static int getUnitSlots(RosterData tableRooster, XMLDatabase xml) {
        return RosterCostCalculator.getUnitSlots(tableRooster, xml);
    }

    /**
     * Finds the ordinal number assigned to a category by the cost calculator.
     *
     * @param category category name to locate
     * @param xml army category and rules database
     * @return category index used by roster cost calculations
     */
    public static int getCategoryNo(String category, XMLDatabase xml) {
        return RosterCostCalculator.getCategoryNo(category, xml);
    }

    /**
     * Calculates the roster's category and total costs using shared rules.
     *
     * @param tableRooster roster to cost
     * @param xml army cost and category database
     * @return cost values in the category order expected by the UI and HTTP API
     */
    public static Vector<String> calculateCosts(RosterData tableRooster, XMLDatabase xml) {
        return RosterCostCalculator.calculateCosts(tableRooster, xml);
    }

    /**
     * Renders a mount profile as the full HTML table used in roster views.
     *
     * @param mountName mount name in the army database
     * @param xml army profile database
     * @param options selected options that may affect the profile
     * @return HTML profile table
     */
    public static String getMountHtmlProfile(String mountName, XMLDatabase xml, String options) {
        return ProfileFormat.mountHtml(mountName, xml, options);
    }

    /**
     * Renders a compact mount profile suitable for an HTML tooltip.
     *
     * @param mountName mount name in the army database
     * @param xml army profile database
     * @param options selected options that may affect the profile
     * @return tooltip HTML profile
     */
    public static String getMountHtmlProfileTooltip(String mountName, XMLDatabase xml, String options) {
        return ProfileFormat.mountTooltip(mountName, xml, options);
    }

    /**
     * Builds the localized column header for an army profile table.
     *
     * @param xml army database supplying profile labels
     * @return HTML profile header row
     */
    public static String getProfileHeader(XMLDatabase xml) {
        return ProfileFormat.header(xml);
    }

    /**
     * Renders the reduced HTML profile for a mount description.
     *
     * @param mountName mount name in the army database
     * @param xml army profile database
     * @param options selected options that may affect the profile
     * @return compact HTML mount profile
     */
    public static String getMountHtmlProfileSmall(String mountName, XMLDatabase xml, String options) {
        return ProfileFormat.mountHtmlSmall(mountName, xml, options);
    }

    /**
     * Renders the reduced HTML profile for a unit description.
     *
     * @param unitName unit name in the army database
     * @param xml army profile database
     * @param options selected options that may affect the profile
     * @return compact HTML unit profile
     */
    public static String getUnitHtmlProfileSmall(String unitName, XMLDatabase xml, String options) {
        return ProfileFormat.unitHtmlSmall(unitName, xml, options);
    }

    /**
     * Renders a mount profile as plain text.
     *
     * @param mountName mount name in the army database
     * @param xml army profile database
     * @param options selected options that may affect the profile
     * @return text mount profile
     */
    public static String getMountTextProfile(String mountName, XMLDatabase xml, String options) {
        return ProfileFormat.mountText(mountName, xml, options);
    }

    /**
     * Removes any prefix through the first colon and trims the remaining text.
     *
     * @param text value that may contain a label prefix
     * @return trimmed suffix after the first colon, or the trimmed input when none exists
     */
    public static String removeBeforeColon(String text) {
        String result = text;
        int position = result.indexOf(":");

        if (position > -1) {
            result = result.substring(position + 1);
        }

        return result.trim();
    }

    /**
     * Resolves item names mentioned in descriptive text and serializes them as option fields.
     *
     * @param description text potentially naming army equipment
     * @param xml army database used to resolve names
     * @return matched option names separated and terminated by semicolons
     */
    public static String parseDescriptionForOptionsAsString(String description, XMLDatabase xml) {
        List<String> options = parseDescriptionForOptions(description, xml);

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < options.size(); i++) {
            sb.append(options.get(i)).append(";");
        }

        return sb.toString();
    }

    /**
     * Extracts known equipment names from a free-form item description.
     *
     * <p>Common prose labels and punctuation are normalized before matching
     * names case-insensitively against the supplied army database.</p>
     *
     * @param description text potentially naming army equipment
     * @param xml army database used to resolve names
     * @return matched item names in their order of appearance
     */
    public static List<String> parseDescriptionForOptions(String description, XMLDatabase xml) {
        Vector<String> descriptionForOptions = new Vector<>();

        description = removeStrings(toLowerCase(description), new String[]{"special rules", "special rule", "equipment", "mount", "warmachine", "chariot", "",});
        description = StringUtils.replace(description, "  ", " ");
        description = StringUtils.replace(description, "(", ",(");
        description = StringUtils.replace(description, ")", "),");
        description = StringUtils.replace(description, ": ", ", ");
        description = replaceStrings(description, new String[]{".", ";", " and ", " ,", ", "}, ",");

        description = description.trim();

        for (String option : StringUtils.split(description, ",")) {
            String itemName = xml.getItemNameCaseInsensitive(removeBeforeColon(option));
            if (!itemName.isEmpty()) {
                descriptionForOptions.add(itemName);
            }
        }

        return descriptionForOptions;
    }

    /**
     * Removes roster annotations from an option name before looking up its description.
     *
     * @param optionName serialized or display option name
     * @return cleaned item name without suffix metadata or the {@code (c)} marker
     */
    public static String getDescriptionFromOption(String optionName) {
        String option = getNameFromString(optionName);
        if (option.indexOf('#') > 0) {
            option = option.substring(0, option.indexOf('#'));
        }
        option = StringUtils.replace(option, "(c)", "").trim();

        return option;
    }

    /**
     * Forms a cache key that distinguishes descriptions rendered under different headers.
     *
     * @param description source description
     * @param htmlHeader HTML prefix included in the rendered tooltip
     * @return combined cache key
     */
    private static String generateHtmlItemDescHashKey(String description, String htmlHeader) {
        return description + "_" + htmlHeader;
    }

    /**
     * Looks up a previously rendered item-description tooltip.
     *
     * @param key cache key generated from the description and header
     * @return cached HTML, or an empty string when no entry exists
     */
    private static String getHtmlItemDescHashValue(String key) {
        String resultHashValue;
        resultHashValue = htmlItemDesc.get(key);

        if (resultHashValue == null) {
            resultHashValue = "";
        }

        return resultHashValue;
    }

    /**
     * Stores a rendered tooltip in the shared item-description cache.
     *
     * @param key cache key
     * @param value rendered HTML
     */
    private static void putHtmlItemDescKeyValue(String key, String value) {
        htmlItemDesc.put(key, value);
    }

    /**
     * Clears rendered item-description tooltips so later lookups rebuild them.
     */
    public static void clearHtmlItemDesc() {
        htmlItemDesc.clear();
    }

    /**
     * Builds an HTML tooltip from item names found in a description and their database entries.
     *
     * <p>Rendered values are cached by source description and header; callers
     * should clear the cache when the relevant army data changes.</p>
     *
     * @param description free-form description whose item references are expanded
     * @param htmlHeader HTML header prepended to the tooltip
     * @param xml army database supplying item and mount descriptions
     * @return cached or newly rendered tooltip HTML
     */
    public static String getHtmlDescTooltip(String description, String htmlHeader, XMLDatabase xml) {
        StringBuilder sb = new StringBuilder();

        String search = getHtmlItemDescHashValue(generateHtmlItemDescHashKey(description, htmlHeader));

        if (!search.equals("")) {
            sb.append(search);
        } else {
            String options = "";
            List<String> standardOptions = parseDescriptionForOptions(description, xml);

            sb.append(htmlHeader);

            StringBuilder sbOptions = new StringBuilder();

            for (String option : standardOptions) {
                sbOptions.append(option).append(";");
            }

            for (String option : StringUtils.split(sbOptions.toString(), ";")) {
                List<String> optionOptions = Utils.parseDescriptionForOptions(Utils.removeHtmlParts(xml.getItemDescription(option)), xml);
                for (String toCheck : optionOptions) {
                    if (!xml.getItemDescription(toCheck).isEmpty() && sbOptions.indexOf(toCheck) == -1) {
                        sbOptions.append(toCheck).append(";");
                    }
                }

            }

            options = sbOptions.toString();

            for (String part : StringUtils.split(options, ";")) {
                final String lowerCasePart = toLowerCase(part);
                if (!part.isEmpty() && !lowerCasePart.equals(Utils.getTextForChampion(xml.getLanguage())) && !lowerCasePart.equals(Utils.getTextForMusician(xml.getLanguage())) && !lowerCasePart.equals(Utils.getTextForStandard(xml.getLanguage())) && !lowerCasePart.equals("general")) {
                    String option = getDescriptionFromOption(part);
                    String desc = xml.getItemDescription(option);
                    boolean containsTable = false;

                    if (desc.isEmpty()) {
                        String mountProfile = Utils.getMountHtmlProfile(option, xml, options);
                        if (mountProfile.length() > 0) {
                            desc = mountProfile;
                            String mountDesc = xml.getDescriptionForMount(option);
                            desc = desc + mountDesc;
                            containsTable = true;
                        }
                    }

                    if (!desc.trim().isEmpty()) {

                        desc = StringUtils.replace(desc, " - ", "<br>- ");
                        desc = StringUtils.replace(desc, "\n", "<br>");

                        StringBuilder sbDesc = new StringBuilder();
                        int i = 0;

                        if (!containsTable) {
                            for (String partDesc : StringUtils.split(desc, " ")) {
                                i = i + partDesc.length();
                                if (toLowerCase(partDesc).contains("<br>")) {
                                    int o = toLowerCase(partDesc).indexOf("<br>");
                                    i = partDesc.length() - o - 4;
                                    if (i < 0) {
                                        i = 0;
                                    }
                                }
                                sbDesc.append(partDesc).append(" ");
                                if (i > 80) {
                                    sbDesc.append("<br>");
                                    i = 0;
                                }
                            }
                        } else {
                            sbDesc.append(desc);
                        }

                        String tooltip = "<b><u>" + option + "</u></b><br>";

                        if (!sb.toString().equals(htmlHeader)) {
                            sb.append("<br>");
                        }
                        sb.append(tooltip);

                        if (!desc.isEmpty()) {
                            sb.append("").append(sbDesc).append("<br>");
                        }
                    }
                }
            }
            if (htmlHeader.length() > 0) {
                sb.append("</html>");
            }

            putHtmlItemDescKeyValue(generateHtmlItemDescHashKey(description, htmlHeader), sb.toString());
        }
        return sb.toString().replace("<br><br><br>", "<br><br>");
    }

    /**
     * Reads a property while substituting a caller-provided default for absent or empty values.
     *
     * @param prop properties object to query
     * @param initialValue fallback value
     * @param key property name
     * @return configured nonempty value, or {@code initialValue}
     */
    public static String getProperty(Properties prop, String initialValue, String key) {
        String returnValue;

        try {
            returnValue = prop.getProperty(key);
        } catch (Exception e) {
            returnValue = initialValue;
        }

        if (returnValue == null || returnValue.isEmpty()) {
            returnValue = initialValue;
        }
        return returnValue;
    }

    /**
     * Loads CreatorCloud settings from the application runtime directory.
     *
     * @return loaded properties, empty when {@code CreatorCloud.properties} is unavailable
     */
    public static Properties getCloudProperties() {
        Properties prop = new Properties();
        InputStream input = null;

        try {
            input = new FileInputStream(Utils.getMainDirectory() + "CreatorCloud.properties");
            prop.load(input);
        } catch (Exception ex) {
        } finally {
            if (input != null) {
                try {
                    input.close();
                } catch (IOException e) {
                }
            }
        }

        return prop;
    }

    /**
     * Serializes roster rows and metadata using the shared RST codec.
     *
     * @param rst roster model to serialize
     * @return complete RST document text
     */
    public static String createRST(RosterData rst) {
        return RosterCodec.format(rst);
    }

    /**
     * Renames a file within the supplied application data directory.
     *
     * @param oldFilename existing filename relative to {@code path}
     * @param newFilename destination filename relative to {@code path}
     * @param path runtime directory prefix containing the datafile
     * @return whether the source existed and the platform rename operation succeeded
     */
    public static boolean renameFile(String oldFilename, String newFilename, String path) {
        boolean result = false;
        try {
            File file = new File(path + oldFilename);
            if (file.exists()) {
                File newFile = new File(path + newFilename);
                result = file.renameTo(newFile);
            }
        } catch (Exception e) {
        }

        return result;
    }

    /**
     * Rewrites the general-item-rules reference in an army XML datafile.
     *
     * <p>The document is read and written in place. Parse and transform failures
     * are ignored to preserve the legacy maintenance workflow.</p>
     *
     * @param fileName path to the army XML file to update
     * @param oldGeneralItemsRules retained legacy argument; the current implementation replaces the reference element
     * @param newGeneralItemsRules new general-items rules datafile reference
     */
    public static void replaceGeneralItemsRulesInXML(String fileName, String oldGeneralItemsRules, String newGeneralItemsRules) {
        try {
            DocumentBuilderFactory docFactory = DocumentBuilderFactory.newInstance();
            docFactory.setNamespaceAware(false);
            docFactory.setValidating(false);

            docFactory.setFeature("http://xml.org/sax/features/namespaces", false);
            docFactory.setFeature("http://xml.org/sax/features/validation", false);
            docFactory.setFeature("http://apache.org/xml/features/nonvalidating/load-dtd-grammar", false);
            docFactory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);

            DocumentBuilder docBuilder = docFactory.newDocumentBuilder();
            Document doc = docBuilder.parse(new File(fileName));

            Node units = doc.getFirstChild();
            Node army = units.getFirstChild();
            NodeList list = army.getChildNodes();
            for (int i = 0; i < list.getLength(); i++) {
                Node node = list.item(i);
                if ("generalItemsRulesDatafile".equals(node.getNodeName())) {
                    node.setTextContent(newGeneralItemsRules);
                    break;
                }
            }

            TransformerFactory transformerFactory = TransformerFactory.newInstance();
            Transformer transformer = transformerFactory.newTransformer();
            DOMSource source = new DOMSource(doc);
            StreamResult result = new StreamResult(new File(fileName));
            transformer.transform(source, result);

        } catch (Exception e) {
        }
    }

    /**
     * Applies one-time datafile renames and reference migrations in the runtime army-data directory.
     *
     * <p>This operation modifies installed XML files under {@link #getDataDirectory()}.</p>
     */
    public static void doMaintenanceWork() {
        String dataPath = getDataDirectory();

        renameFile("general_items_rules.xml", "whce_general_items_rules.xml", dataPath);

        if (renameFile("araby.xml", "whce_araby.xml", dataPath)) {
            replaceGeneralItemsRulesInXML(dataPath + "whce_araby.xml", "general_items_rules", "whce_general_items_rules");
        }

        if (renameFile("beasts_of_chaos.xml", "whce_beasts_of_chaos.xml", dataPath)) {
            replaceGeneralItemsRulesInXML(dataPath + "whce_beasts_of_chaos.xml", "general_items_rules", "whce_general_items_rules");
        }

        if (renameFile("bretonnia.xml", "whce_bretonnia.xml", dataPath)) {
            replaceGeneralItemsRulesInXML(dataPath + "whce_bretonnia.xml", "general_items_rules", "whce_general_items_rules");
        }

        if (renameFile("chaos_dwarfs.xml", "whce_chaos_dwarfs.xml", dataPath)) {
            replaceGeneralItemsRulesInXML(dataPath + "whce_chaos_dwarfs.xml", "general_items_rules", "whce_general_items_rules");
        }

        if (renameFile("chaos_trinity.xml", "whce_chaos_trinity.xml", dataPath)) {
            replaceGeneralItemsRulesInXML(dataPath + "whce_chaos_trinity.xml", "general_items_rules", "whce_general_items_rules");
        }

        if (renameFile("dark_elves.xml", "whce_dark_elves.xml", dataPath)) {
            replaceGeneralItemsRulesInXML(dataPath + "whce_dark_elves.xml", "general_items_rules", "whce_general_items_rules");
        }

        if (renameFile("deamons_of_chaos.xml", "whce_deamons_of_chaos.xml", dataPath)) {
            replaceGeneralItemsRulesInXML(dataPath + "whce_deamons_of_chaos.xml", "general_items_rules", "whce_general_items_rules");
        }

        if (renameFile("dogs_of_war.xml", "whce_dogs_of_war.xml", dataPath)) {
            replaceGeneralItemsRulesInXML(dataPath + "whce_dogs_of_war.xml", "general_items_rules", "whce_general_items_rules");
        }

        if (renameFile("dwarfs.xml", "whce_dwarfs.xml", dataPath)) {
            replaceGeneralItemsRulesInXML(dataPath + "whce_dwarfs.xml", "general_items_rules", "whce_general_items_rules");
        }

        if (renameFile("empire.xml", "whce_empire.xml", dataPath)) {
            replaceGeneralItemsRulesInXML(dataPath + "whce_empire.xml", "general_items_rules", "whce_general_items_rules");
        }

        if (renameFile("high_elves.xml", "whce_high_elves.xml", dataPath)) {
            replaceGeneralItemsRulesInXML(dataPath + "whce_high_elves.xml", "general_items_rules", "whce_general_items_rules");
        }

        if (renameFile("kislev.xml", "whce_kislev.xml", dataPath)) {
            replaceGeneralItemsRulesInXML(dataPath + "whce_kislev.xml", "general_items_rules", "whce_general_items_rules");
        }

        if (renameFile("lizardmen.xml", "whce_lizardmen.xml", dataPath)) {
            replaceGeneralItemsRulesInXML(dataPath + "whce_lizardmen.xml", "general_items_rules", "whce_general_items_rules");
        }

        if (renameFile("norsca.xml", "whce_norsca.xml", dataPath)) {
            replaceGeneralItemsRulesInXML(dataPath + "whce_norsca.xml", "general_items_rules", "whce_general_items_rules");
        }

        if (renameFile("ogre_kingdoms.xml", "whce_ogre_kingdoms.xml", dataPath)) {
            replaceGeneralItemsRulesInXML(dataPath + "whce_ogre_kingdoms.xml", "general_items_rules", "whce_general_items_rules");
        }

        if (renameFile("orks_and_goblins.xml", "whce_orks_and_goblins.xml", dataPath)) {
            replaceGeneralItemsRulesInXML(dataPath + "whce_orks_and_goblins.xml", "general_items_rules", "whce_general_items_rules");
        }

        if (renameFile("skaven.xml", "whce_skaven.xml", dataPath)) {
            replaceGeneralItemsRulesInXML(dataPath + "whce_skaven.xml", "general_items_rules", "whce_general_items_rules");
        }

        if (renameFile("slayercult.xml", "whce_slayercult.xml", dataPath)) {
            replaceGeneralItemsRulesInXML(dataPath + "whce_slayercult.xml", "general_items_rules", "whce_general_items_rules");
        }

        if (renameFile("tomb_kings.xml", "whce_tomb_kings.xml", dataPath)) {
            replaceGeneralItemsRulesInXML(dataPath + "whce_tomb_kings.xml", "general_items_rules", "whce_general_items_rules");
        }

        if (renameFile("vampire_counts.xml", "whce_vampire_counts.xml", dataPath)) {
            replaceGeneralItemsRulesInXML(dataPath + "whce_vampire_counts.xml", "general_items_rules", "whce_general_items_rules");
        }

        if (renameFile("warriors_of_chaos.xml", "whce_warriors_of_chaos.xml", dataPath)) {
            replaceGeneralItemsRulesInXML(dataPath + "whce_warriors_of_chaos.xml", "general_items_rules", "whce_general_items_rules");
        }

        if (renameFile("wood_elves.xml", "whce_wood_elves.xml", dataPath)) {
            replaceGeneralItemsRulesInXML(dataPath + "whce_wood_elves.xml", "general_items_rules", "whce_general_items_rules");
        }

        if (renameFile("general_t9a_ir.xml", "t9a_general_items_rules.xml", dataPath)) {
            replaceGeneralItemsRulesInXML(dataPath + "t9a_beast_herds.xml", "general_t9a_ir", "t9a_general_items_rules");
            replaceGeneralItemsRulesInXML(dataPath + "t9a_deamon_legions.xml", "general_t9a_ir", "t9a_general_items_rules");
            replaceGeneralItemsRulesInXML(dataPath + "t9a_dread_elves.xml", "general_t9a_ir", "t9a_general_items_rules");
            replaceGeneralItemsRulesInXML(dataPath + "t9a_dwarven_holds.xml", "general_t9a_ir", "t9a_general_items_rules");
            replaceGeneralItemsRulesInXML(dataPath + "t9a_empire_of_sonnstahl.xml", "general_t9a_ir", "t9a_general_items_rules");
            replaceGeneralItemsRulesInXML(dataPath + "t9a_highborn_elves.xml", "general_t9a_ir", "t9a_general_items_rules");
            replaceGeneralItemsRulesInXML(dataPath + "t9a_infernal_dwarves.xml", "general_t9a_ir", "t9a_general_items_rules");
            replaceGeneralItemsRulesInXML(dataPath + "t9a_kingdom_of_equitaine.xml", "general_t9a_ir", "t9a_general_items_rules");
            replaceGeneralItemsRulesInXML(dataPath + "t9a_ogre_kahns.xml", "general_t9a_ir", "t9a_general_items_rules");
            replaceGeneralItemsRulesInXML(dataPath + "t9a_orcs_and_goblins.xml", "general_t9a_ir", "t9a_general_items_rules");
            replaceGeneralItemsRulesInXML(dataPath + "t9a_saurian_ancients.xml", "general_t9a_ir", "t9a_general_items_rules");
            replaceGeneralItemsRulesInXML(dataPath + "t9a_sylvan_elves.xml", "general_t9a_ir", "t9a_general_items_rules");
            replaceGeneralItemsRulesInXML(dataPath + "t9a_the_vermin_swarm.xml", "general_t9a_ir", "t9a_general_items_rules");
            replaceGeneralItemsRulesInXML(dataPath + "t9a_undying_dynasties.xml", "general_t9a_ir", "t9a_general_items_rules");
            replaceGeneralItemsRulesInXML(dataPath + "t9a_vampire_covenant.xml", "general_t9a_ir", "t9a_general_items_rules");
            replaceGeneralItemsRulesInXML(dataPath + "t9a_warriors_dark_gods.xml", "general_t9a_ir", "t9a_general_items_rules");
        }

    }

    /**
     * Resolves the installation root used for runtime configuration and resources.
     *
     * <p>The result depends on the application's code-source location; callers
     * use it to find {@code CreatorCloud.properties}, icons, libraries, and data.</p>
     *
     * @return application root path with the separator convention expected by callers
     */
    public static String getMainDirectory() {
        String result = "./";

        try {
            String jarLocation = ArmyCreator.class
                    .getProtectionDomain().getCodeSource().getLocation().toURI().getPath();
            if (jarLocation.endsWith("classes/")) {
                jarLocation = jarLocation + "ovaron/";
            } else {
                jarLocation = jarLocation + "/";
            }

            result = jarLocation.replace("ArmyCreator.jar/", "").replace("file:", "/").replace("\\", "/").trim();

            if (ArmyCreator.isWindows()) {
                if (result.startsWith(("/"))) {
                    result = result.substring(1);
                }
            }

        } catch (Exception e) {
        }

        return result;
    }

    /**
     * Resolves the runtime directory containing application icons.
     *
     * @return icon directory beneath the detected application root
     */
    public static String getIconDirectory() {
        return getMainDirectory() + "icons/";
    }

    /**
     * Resolves the runtime directory containing army XML datafiles.
     *
     * <p>Server and desktop database loading both rely on this deployed path.</p>
     *
     * @return army-data directory beneath the detected application root
     */
    public static String getDataDirectory() {
        return getMainDirectory() + "data/";
    }

    /**
     * Resolves the directory in which the updater stores application libraries.
     *
     * @return library directory beneath the detected application root
     */
    public static String getLibDirectory() {
        return getMainDirectory() + "lib/";
    }

    /**
     * Exports a roster as the current plain-text chart format.
     *
     * @param xml army data and rules used for profiles and costs
     * @param rst roster to render
     * @return formatted plain-text roster chart
     */
    public static String getTextChart(XMLDatabase xml, RosterData rst) {
        return RosterTextExport.text(xml, rst);
    }

    /**
     * Exports a roster with the older text-chart layout retained for compatibility.
     *
     * @param xml army data and rules used for profiles and costs
     * @param rst roster to render
     * @param useNick whether row nicknames should be used in the rendered names
     * @return legacy plain-text roster chart
     */
    public static String getTextChartOld(XMLDatabase xml, RosterData rst, boolean useNick) {
        return RosterTextExport.oldText(xml, rst, useNick);
    }

    /**
     * Exports a roster as BBCode for legacy forum clients.
     *
     * @param xml army data and rules used for profiles and costs
     * @param rst roster to render
     * @return formatted BBCode roster
     */
    public static String getBBcode(XMLDatabase xml, RosterData rst) {
        return RosterTextExport.bbcode(xml, rst);
    }

    /**
     * Calculates the maximum unit-name width required by the current roster layout.
     *
     * @param attachmendLength width occupied by appended unit details
     * @param rst roster whose unit names are measured
     * @return maximum display width used when formatting roster rows
     */
    public static int getMaxUnitnameLength(int attachmendLength, RosterData rst) {
        return RosterTextExport.maxUnitnameLength(attachmendLength, rst);
    }

    /**
     * Removes roster annotations following {@code #} or {@code @} from an option name.
     *
     * @param option option string to normalize
     * @return option name without its first annotation suffix
     */
    public static String removeExtentionFromOption(String option) {
        String result = option;

        if (option.indexOf("#") > -1) {
            result = option.substring(0, option.indexOf("#"));
        }
        if (result.indexOf("@") > -1) {
            result = result.substring(0, result.indexOf("@"));
        }

        return result;
    }

    /**
     * Wraps long text lines at the requested character limit for dialogs and logs.
     *
     * @param text source text to wrap
     * @param maxLineLength maximum target line width
     * @return text with line breaks inserted around the specified width
     */
    public static String formatStringWithMaxLineLength(String text, int maxLineLength) {
        String pattern = ".{1," + maxLineLength + "}(?!\\S)";
        Pattern r = Pattern.compile(pattern);
        Matcher m = r.matcher(text);
        StringBuilder sb = new StringBuilder();

        while (m.find()) {
            sb.append(m.group(0).trim() + "\n");
        }

        return sb.toString();
    }

    /**
     * Computes the roster's complete formatted cost summary.
     *
     * @param tableRooster roster to cost
     * @param xml army rules and cost database
     * @return summary string used by roster presentation code
     */
    public static String getCompleteCosts(RosterData tableRooster, XMLDatabase xml) {
        return RosterCostCalculator.getCompleteCosts(tableRooster, xml);
    }

    /**
     * Lists local army datafile names from the deployed runtime data directory.
     *
     * @return discovered army XML filenames, excluding shared general-rules files
     */
    public static List<String> getArmyFiles() {
        File folder = new File(Utils.getDataDirectory());
        File[] listOfFiles = folder.listFiles();
        List<String> result = new ArrayList<>();

        for (File listOfFile : listOfFiles) {
            if (listOfFile.isFile()) {
                String fileName = listOfFile.getName();
                String fileNameLowerCase = fileName.toLowerCase();
                if (fileNameLowerCase.endsWith(".xml") && !fileNameLowerCase.contains("_general_")) {
                    result.add(fileName.substring(0, fileName.length() - 4));
                }
            }
        }
        return result;
    }

    /**
     * Runs a legacy option-name parsing diagnostic using the installed
     * {@code tow_empire_of_man} army datafile and prints the resolved options.
     *
     * @param args unused command-line arguments; the diagnostic reads army data from {@link #getDataDirectory()}
     */
    public static void main(String[] args) {

        String tmp = Utils.parseDescriptionForOptions("Wicked claws (see below) serrated maw (see below) and griffonic pelt (counts as heavy armour)", new XMLDatabase(Utils.getDataDirectory(), "tow_empire_of_man", true)).toString();
        System.out.println(tmp);
    }
}
