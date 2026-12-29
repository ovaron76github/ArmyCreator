package ovaron.server;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.List;
import java.util.Vector;
import org.apache.commons.lang3.StringUtils;
import ovaron.model.Armies;
import ovaron.model.CategoryDescription;
import ovaron.model.CategoryInfo;
import ovaron.util.Utils;
import ovaron.model.XMLDatabase;

/**
 * Loads army datafiles and derives the metadata and option responses used by
 * the HTTP API.
 *
 * <p>Instances are scoped to a runtime data directory; the caller is
 * responsible for selecting the deployed data path.</p>
 */
final class ArmyDataService {
    private final String directory;

    /**
     * Creates a data service rooted at the directory containing army XML files.
     *
     * @param directory runtime data directory, including any required separator
     */
    ArmyDataService(String directory) {
        this.directory = directory;
    }

    /**
     * Returns the data directory selected for this service.
     *
     * @return configured army-data directory
     */
    String directory() {
        return directory;
    }

    /**
     * Extracts and trims the text between the first matching XML tag pair.
     *
     * @param xml XML text to inspect
     * @param tag unqualified tag name to find
     * @return tag contents, or an empty string when no matching content exists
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
     * Reads the identifying metadata used to present an army in the API.
     *
     * @param fileName path to an army XML datafile
     * @return parsed army metadata; unreadable files yield the default metadata
     */
    private Armies readArmy(String fileName) {
        Armies army = new Armies();

        try {
            String content = new String(Files.readAllBytes(Paths.get(fileName)));
            String armyString = extractXmlTag(content, "army");
            String armyName = extractXmlTag(armyString, "name");
            String gameSystem = extractXmlTag(armyString, "gamesystem");
            String language = extractXmlTag(armyString, "language");
            String lrbversion = extractXmlTag(armyString, "lrbversion");

            army.armyName = armyName;
            army.gameSystem = gameSystem;
            army.language = language;
            army.lrb = lrbversion;
        } catch (IOException ex) {
            Utils.logException(true, ex);
        }

        return army;
    }

    /**
     * Lists installed army XML files in the legacy semicolon-delimited format.
     *
     * <p>Files are discovered from this service's runtime data directory;
     * general-rules XML files are excluded.</p>
     *
     * @return sorted army metadata records, one per line
     */
    String getArmyList() {
        class ArmyInfo {

            String armyName;
            String filename;
            String gamesystem;
            String language;
            String lrb;
        }
        List<ArmyInfo> result = new Vector();
        File folder = new File(directory);
        File[] listOfFiles = folder.listFiles();

        for (File listOfFile : listOfFiles) {
            if (listOfFile.isFile()) {
                String fileName = listOfFile.getName();
                String fileNameLowerCase = StringUtils.lowerCase(fileName);
                if (fileNameLowerCase.endsWith(".xml") && !fileNameLowerCase.startsWith("general_")) {
                    Armies army = readArmy(directory + fileName);
                    ArmyInfo armyinfo = new ArmyInfo();
                    armyinfo.armyName = army.armyName;
                    armyinfo.gamesystem = army.gameSystem;
                    armyinfo.language = army.language;
                    armyinfo.lrb = army.lrb;
                    armyinfo.filename = fileName;
                    result.add(armyinfo);
                }
            }
        }

        List<String> resultString = new Vector();

        for (ArmyInfo armyinfo : result) {
            StringBuilder sb = new StringBuilder();
            sb.append(armyinfo.gamesystem).append(";").append(armyinfo.armyName).append("; ").append(armyinfo.language).append(";").append(armyinfo.lrb).append(";").append(armyinfo.filename).append(";\n");
            resultString.add(sb.toString());
        }

        Collections.sort(resultString);

        StringBuilder resultSorted = new StringBuilder();
        for (int i = 0; i < resultString.size(); i++) {
            resultSorted.append(resultString.get(i));
        }

        return resultSorted.toString();
    }

    /**
     * Opens an installed army datafile after constraining its name to the data directory.
     *
     * @param datadir directory containing the requested army XML
     * @param datafile filename stem, optionally ending in {@code .xml}
     * @param loadDataFileRules retained for the historical API; the loader uses its default rules behavior
     * @return database loaded from the resolved XML datafile
     * @throws IllegalArgumentException if the name is invalid, missing, or the directory cannot be resolved
     */
    XMLDatabase getXMLdb(String datadir, String datafile, Boolean loadDataFileRules) {
        if (datafile != null && datafile.toLowerCase().endsWith(".xml")) {
            datafile = datafile.substring(0, datafile.length() - 4);
        }
        if (datafile == null || datafile.trim().isEmpty()
                || datafile.contains("/") || datafile.contains("\\")
                || datafile.equals(".") || datafile.equals("..")) {
            throw new IllegalArgumentException("Invalid army datafile: '" + datafile + "'");
        }

        try {
            Path dataDirectory = Paths.get(datadir).toRealPath();
            Path dataFile = dataDirectory.resolve(datafile + ".xml").normalize();
            if (!dataFile.startsWith(dataDirectory)) {
                throw new IllegalArgumentException("Invalid army datafile: '" + datafile + "'");
            }

            String resolvedDatafile = null;
            if (Files.isRegularFile(dataFile)) {
                resolvedDatafile = datafile;
            } else {
                // Fallback for datafiles whose extension differs in case, e.g. ".XML"
                File[] candidates = dataDirectory.toFile().listFiles();
                if (candidates != null) {
                    for (File candidate : candidates) {
                        String name = candidate.getName();
                        if (candidate.isFile() && name.equalsIgnoreCase(datafile + ".xml")) {
                            resolvedDatafile = name.substring(0, name.length() - 4);
                            break;
                        }
                    }
                }
            }
            if (resolvedDatafile == null) {
                throw new IllegalArgumentException("Invalid army datafile: '" + datafile + "' not found in " + dataDirectory);
            }

            return new XMLDatabase(dataDirectory.toString() + File.separator, resolvedDatafile, true);
        } catch (IOException e) {
            throw new IllegalArgumentException("Army datafile not found: '" + datafile + "' in " + datadir, e);
        }
    }

    /**
     * Formats an army's categories and descriptions for the category-list endpoint.
     *
     * @param army installed army datafile stem
     * @return one semicolon-delimited category record per line
     */
    public String getCategories(String army) {
        StringBuilder sb = new StringBuilder();
        XMLDatabase xml = getXMLdb(directory, army, false);
        xml.useGUI = false;
        CategoryDescription cd = xml.getCategoryDescription();
        for (CategoryInfo ci : cd.categoryInfo) {
            sb.append(ci.categoryName + ";" + ci.categoryDescription + ";\n");
        }
        xml = null;

        return sb.toString();
    }

    /**
     * Lists units in a category with their costs and permitted model counts.
     *
     * @param army installed army datafile stem
     * @param category category name as stored in the army database
     * @return one legacy semicolon-delimited unit record per line
     */
    public String getCategoryUnits(String army, String category) {
        StringBuilder sb = new StringBuilder();
        XMLDatabase xml = getXMLdb(directory, army, false);
        xml.useGUI = false;

        Vector<String> units = xml.getTypeUnits(category);
        for (String unitname : units) {
            String minModels = xml.getMinModelsForUnit(unitname);
            String maxModels = xml.getMaxModelsForUnit(unitname);
            if (Integer.parseInt(maxModels) < Integer.parseInt(minModels)) {
                maxModels = minModels;
            }

            sb.append(unitname).append(";").append(xml.getBasicCostsForUnit(unitname)).append(";").append(xml.getNxCostForUnit(unitname)).append(";").append(minModels).append(";").append(maxModels).append(";\n");
        }

        xml = null;
        return sb.toString();
    }

    /**
     * Returns the minimum and maximum model count used by the unit-size endpoint.
     *
     * @param army installed army datafile stem
     * @param unitname unit name in that army
     * @return minimum and maximum counts in the legacy semicolon-delimited format
     */
    public String getMinMax(String army, String unitname) {
        StringBuilder sb = new StringBuilder();
        XMLDatabase xml = getXMLdb(directory, army, false);
        xml.useGUI = false;

        String minModels = xml.getMinModelsForUnit(unitname);
        String maxModels = xml.getMaxModelsForUnit(unitname);
        if (Integer.parseInt(maxModels) < Integer.parseInt(minModels)) {
            maxModels = minModels;
        }

        sb.append(minModels).append(";").append(maxModels).append(";\n");

        xml = null;
        return sb.toString();
    }

    /**
     * Formats the selected army's display name and datafile version.
     *
     * @param army installed army datafile stem
     * @return army name followed by its version
     */
    public String getArmyInfo(String army) {
        StringBuilder sb = new StringBuilder();
        XMLDatabase xml = getXMLdb(directory, army, false);
        xml.useGUI = false;

        sb.append(xml.getArmyName()).append(" (v").append(xml.getArmyVersion()).append(")");

        xml = null;
        return sb.toString();
    }

    /**
     * Lists a unit's equipment choices, costs, types, and default-selection flags.
     *
     * @param army installed army datafile stem
     * @param unitname unit name in that army
     * @return option records in the semicolon-delimited format expected by clients
     */
    public String getUnitOptions(String army, String unitname) {
        StringBuilder sb = new StringBuilder();
        XMLDatabase xml = getXMLdb(directory, army, false);
        xml.useGUI = false;

        //Get possible equipment
        Vector<String> equipment = xml.getEquipmentNameForUnit(unitname);
        Vector<String> ecosts = xml.getEquipmentCostsForUnit(unitname);
        Vector<String> etype = xml.getEquipmentTypeForUnit(unitname);

        for (int i = 0; i < etype.size(); i++) {
            String desc = xml.getItemDescription(etype.get(i));
            if (!desc.isEmpty()) {
                etype.set(i, desc);
            }
        }

        for (int k = 0; k < equipment.size(); k++) {
            sb.append(etype.get(k)).append(";").append(equipment.get(k)).append(";").append(ecosts.get(k)).append(";").append(xml.isEquipmentSelectedForUnit(unitname, equipment.get(k))).append(";\n");
        }

        xml = null;
        return sb.toString();
    }

    /**
     * Combines a unit's compact profile and descriptive text for the API response.
     *
     * @param army installed army datafile stem
     * @param unitname unit name in that army
     * @return HTML profile and description
     */
    public String getUnitDescription(String army, String unitname) {
        StringBuilder sb = new StringBuilder();
        XMLDatabase xml = getXMLdb(directory, army, false);
        xml.useGUI = false;

        String hmlProfile = Utils.getUnitHtmlProfileSmall(unitname, xml, "");

        sb.append(hmlProfile).append("<br>").append(xml.getDescriptionForUnit(unitname));

        xml = null;
        return sb.toString();
    }

    /**
     * Formats profiles and descriptions for every unit in an army.
     *
     * @param army installed army datafile stem
     * @return one {@code name###HTML###} record per line
     */
    public String getAllUnitsDescriptions(String army) {
        StringBuilder sb = new StringBuilder();
        XMLDatabase xml = getXMLdb(directory, army, false);
        xml.useGUI = false;

        List<String> units = xml.getAllUnitNames();

        for (String unit : units) {
            String hmlProfile = Utils.getUnitHtmlProfileSmall(unit, xml, "");
            String desc = xml.getDescriptionForUnit(unit);
            sb.append(unit).append("###").append(hmlProfile).append("<br>").append(desc).append("###\n");
        }

        xml = null;
        return sb.toString();
    }

    /**
     * Returns an equipment or mount description, including a compact mount profile when available.
     *
     * @param army installed army datafile stem
     * @param optionname equipment or mount name supplied by the client
     * @return HTML description, possibly including profile and mount cost information
     */
    public String getOptionDescription(String army, String optionname) {
        XMLDatabase xml = getXMLdb(directory, army, false);
        xml.useGUI = false;

        String option = Utils.getDescriptionFromOption(optionname);
        String desc = xml.getItemDescription(option);
        if (desc.isEmpty()) {
            desc = xml.getDescriptionForMount(option);
        }

        String mount = Utils.getMountHtmlProfileSmall(option, xml, "");

        if (!mount.isEmpty()) {
            String nxCost = xml.getNxCostForMount(option);
            if (!nxCost.equals("0")) {
                mount = "<b>Nx:</b> <u>" + nxCost + "</u><br>" + mount;
            }
            desc = mount + "<br>" + desc;
        }
        xml = null;
        return desc;
    }

    /**
     * Formats descriptions for all equipment and mounts in an army.
     *
     * @param army installed army datafile stem
     * @return unique {@code name###description###} records separated by line breaks
     */
    public String getAllOptionDescriptions(String army) {
        StringBuilder sb = new StringBuilder();
        XMLDatabase xml = getXMLdb(directory, army, false);
        xml.useGUI = false;

        List<String> items = xml.getItems();
        List<String> mountlist = xml.getMounts();
        items.addAll(mountlist);
        for (String optionname : items) {
            String option = Utils.getDescriptionFromOption(optionname);
            String desc = xml.getItemDescription(option);
            if (desc.isEmpty()) {
                desc = xml.getDescriptionForMount(option);
            }

            String mount = Utils.getMountHtmlProfileSmall(option, xml, "");

            if (!mount.isEmpty()) {
                String nxCost = xml.getNxCostForMount(option);
                if (!nxCost.equals("0")) {
                    mount = "<b>Nx:</b> <u>" + nxCost + "</u><br>" + mount;
                }
                desc = mount + "<br>" + desc;
            }
            if (desc.isEmpty()) {
                desc = "N/A";
            }
            String line = optionname + "###" + desc + "###" + "\n";
            if (sb.indexOf(line) == -1) {
                sb.append(line);
            }
        }

        xml = null;
        return sb.toString().trim();
    }

    /**
     * Retrieves the icon reference stored in the selected army datafile.
     *
     * @param army installed army datafile stem
     * @return army icon value from the XML database
     */
    public String getArmyIcon(String army) {
        XMLDatabase xml = getXMLdb(directory, army, false);
        xml.useGUI = false;

        String icon = xml.getArmyIcon();

        xml = null;
        return icon;
    }

    /**
     * Finds the installed XML filename associated with an exact army display name.
     *
     * @param armyName display name stored in an army datafile
     * @return matching filename, or an empty string if no installed army matches
     */
    String searchArmy(String armyName) {
        File folder = new File(directory);
        File[] listOfFiles = folder.listFiles();
        String result = "";

        for (File listOfFile : listOfFiles) {
            if (listOfFile.isFile()) {
                String fileName = listOfFile.getName();
                String fileNameLowerCase = StringUtils.lowerCase(fileName);
                if (fileNameLowerCase.endsWith(".xml") && !fileNameLowerCase.startsWith("general_")) {
                    String name = Utils.fastReplace(fileNameLowerCase, ".xml", "");
                    Armies army = readArmy(directory + fileName);
                    if (army.armyName.equals(armyName)) {
                        result = fileName;
                        break;
                    }
                }
            }
        }

        return result;
    }

}
