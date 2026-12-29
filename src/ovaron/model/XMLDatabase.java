package ovaron.model;

import ovaron.roster.RosterChecks;
import ovaron.util.Utils;

import java.awt.GraphicsEnvironment;
import org.apache.xpath.CachedXPathAPI;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.StringWriter;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Vector;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathFactory;
import org.apache.commons.lang3.StringUtils;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.w3c.dom.traversal.NodeIterator;
import org.xml.sax.SAXException;

/**
 * Loads an army XML datafile and provides cached queries over its content.
 *
 * <p>The schema is shared by {@code src/ovaron/data}, the desktop editor,
 * roster validation and HTTP services. This class uses JDK DOM and XPath,
 * Apache Xalan's cached XPath implementation and Apache Commons Lang. The
 * general rule file and army file are resolved relative to the runtime data
 * directory supplied to the constructor.</p>
 *
 * <p>Changes to XML element names or query behavior can affect both locally
 * edited rosters and the server API.</p>
 */
public class XMLDatabase {

    private Document xmlData = null;
    public Document generalItemsRules = null;
    private Map<String, NodeList> xpathQueries = new HashMap<>();
    private Map<String, String> xpathStringQueries = new HashMap<>();
    private CachedXPathAPI cachedXPathAPI = new CachedXPathAPI();
    private Vector<String> itemList = null;
    private String dataDir = "";
    public boolean useGUI = !GraphicsEnvironment.isHeadless();
    public boolean logErrors = false;
    public ProfileDescription profileDescription = dummyProfileDescription();
    public CategoryDescription categoryDescription = dummyCategoryDescription();
    public List<Rule> datafileRules = null;
    public List<String> namesForChampion = null;
    public String datafileName = "";
    Object cachedXPathAPILock = new Object();

    /**
     * Loads army XML, optional shared-item rules, profile/category metadata and, when requested, the combined rule set.
     * @param datadir directory containing army and shared-item XML files
     * @param datafile army XML filename to load
     * @param loadDataFileRules whether to retain parsed rules at construction
     */
    public XMLDatabase(String datadir, String datafile, Boolean loadDataFileRules) {
        this.dataDir = datadir;
        xmlData = getXmlData(datadir, datafile);
        generalItemsRules = getGeneralItemsRulesDocument(datadir);
        profileDescription = getProfileDescription();
        categoryDescription = getCategoryDescription();
        if (loadDataFileRules) {
            datafileRules = getRulesAllforXML();
        }
    }

    /**
     * Loads army XML, optional shared-item rules, profile/category metadata and, when requested, the combined rule set.
     * @param datadir directory containing army and shared-item XML files
     * @param datafile army XML filename to load
     * @param useGeneralItemsRules whether shared general-items XML should be loaded
     * @param loadDataFileRules whether to retain parsed rules at construction
     */
    public XMLDatabase(String datadir, String datafile, Boolean useGeneralItemsRules, Boolean loadDataFileRules) {
        this.dataDir = datadir;
        xmlData = getXmlData(datadir, datafile);
        if (useGeneralItemsRules) {
            generalItemsRules = getGeneralItemsRulesDocument(datadir);
        } else {
            generalItemsRules = null;
        }
        profileDescription = getProfileDescription();
        categoryDescription = getCategoryDescription();
        if (loadDataFileRules) {
            datafileRules = getRulesAllforXML();
        }
    }

    /**
     * Loads army XML, optional shared-item rules, profile/category metadata and, when requested, the combined rule set.
     * @param useGUI whether parsing problems may be shown through desktop dialogs
     * @param datadir directory containing army and shared-item XML files
     * @param datafile army XML filename to load
     * @param loadDataFileRules whether to retain parsed rules at construction
     */
    public XMLDatabase(boolean useGUI, String datadir, String datafile, boolean loadDataFileRules) {
        this.dataDir = datadir;
        this.useGUI = useGUI;
        xmlData = getXmlData(datadir, datafile);
        generalItemsRules = getGeneralItemsRulesDocument(datadir);
        profileDescription = getProfileDescription();
        categoryDescription = getCategoryDescription();
        if (loadDataFileRules) {
            datafileRules = getRulesAllforXML();
        }
    }

    /**
     * Creates a profile descriptor from its XML name, display description and rule-facing type.
     * @param name profile field name used by the army XML
     * @param description display description associated with the profile field
     * @param type profile characteristic type used by rule and renderer lookups
     * @return a profile descriptor from its XML name, display description and rule-facing type
     */
    private static ProfileInfo createProfileInfo(String name, String description, String type) {
        ProfileInfo pi = new ProfileInfo();
        pi.name = name;
        pi.description = description;
        pi.type = type;

        return pi;
    }

    /**
     * Builds standard fallback profile columns when an army file has no profile metadata.
     * @return the standard fallback profile columns when an army file has no profile metadata
     */
    private static ProfileDescription dummyProfileDescription() {

        ProfileDescription pd = new ProfileDescription();

        pd.profileInfo.add(createProfileInfo("M", "Movement Allowance", "M"));
        pd.profileInfo.add(createProfileInfo("WS", "Weapon Skill", "WS"));
        pd.profileInfo.add(createProfileInfo("BS", "Ballistic Skill", "BS"));
        pd.profileInfo.add(createProfileInfo("S", "Strength", "S"));
        pd.profileInfo.add(createProfileInfo("T", "Toughness", "T"));
        pd.profileInfo.add(createProfileInfo("W", "Wounds", "W"));
        pd.profileInfo.add(createProfileInfo("I", "Initiative", "I"));
        pd.profileInfo.add(createProfileInfo("A", "Attacks", "A"));
        pd.profileInfo.add(createProfileInfo("Ld", "Leadership", "LD"));
        pd.profileInfo.add(createProfileInfo("US", "Unit Strength", "US"));
        pd.profileInfo.add(createProfileInfo("Type", "Unit Type", "TYPE"));

        return pd;
    }

    /**
     * Reads profileCount/profileValue_N under /units/profile; falls back to standard columns when the schema data is absent or malformed.
     * @return XML profile fields in schema order, or standard fallback fields when metadata is missing or malformed.
     */
    public ProfileDescription getProfileDescription() {

        Vector<String> res;
        ProfileDescription pd = new ProfileDescription();

        try {
            int profileCount = 0;
            res = getNodeFromDoc("/units/profile", "profileCount");
            if (!res.isEmpty()) {
                profileCount = Integer.parseInt(res.get(0));
            }

            if (profileCount > 0) {
                for (int i = 0; i < profileCount; i++) {
                    Vector<String> description = getAttributeFromDoc("/units/profile/profileValue_" + i, "description");
                    Vector<String> type = getAttributeFromDoc("/units/profile/profileValue_" + i, "type");
                    Vector<String> value = getNodeFromDoc("/units/profile", "profileValue_" + i);
                    pd.profileInfo.add(createProfileInfo(value.get(0), description.get(0), type.get(0)));
                }

            } else {
                pd = dummyProfileDescription();
            }
        } catch (Exception e) {
            pd = dummyProfileDescription();
        }

        return pd;
    }

    /**
     * Creates a category descriptor from its XML name and display description.
     * @param name category name declared in the XML
     * @param description display description associated with the category
     * @return a category descriptor from its XML name and display description
     */
    private static CategoryInfo createCategoryInfo(String name, String description) {
        CategoryInfo ci = new CategoryInfo();
        ci.categoryName = name;
        ci.categoryDescription = description;

        return ci;
    }

    /**
     * Builds the legacy lord/hero/core/special/rare list used when category metadata is unavailable.
     * @return the the legacy lord/hero/core/special/rare list used when category metadata is unavailable
     */
    private static CategoryDescription dummyCategoryDescription() {

        CategoryDescription cd = new CategoryDescription();

        cd.categoryInfo.add(createCategoryInfo("lord", "Lord characters"));
        cd.categoryInfo.add(createCategoryInfo("hero", "Hero characters"));
        cd.categoryInfo.add(createCategoryInfo("core", "Core units"));
        cd.categoryInfo.add(createCategoryInfo("special", "Special units"));
        cd.categoryInfo.add(createCategoryInfo("rare", "Rare units"));

        return cd;
    }

    /**
     * Reads categoryCount/categoryValue_N under /units/categories in XML order, lowercases names, and falls back on missing or invalid data.
     * @return XML categories in schema order, or the legacy fallback list when metadata is missing or malformed.
     */
    public CategoryDescription getCategoryDescription() {

        Vector<String> res;
        CategoryDescription cd = new CategoryDescription();

        try {
            int categoryCount = 0;
            res = getNodeFromDoc("/units/categories", "categoryCount");
            if (!res.isEmpty()) {
                categoryCount = Integer.parseInt(res.get(0));
            }

            if (categoryCount > 0) {
                for (int i = 0; i < categoryCount; i++) {
                    Vector<String> description = getAttributeFromDoc("/units/categories/categoryValue_" + i, "description");
                    Vector<String> value = getNodeFromDoc("/units/categories", "categoryValue_" + i);
                    cd.categoryInfo.add(createCategoryInfo(value.get(0).toLowerCase(), description.get(0)));
                }

            } else {
                cd = dummyCategoryDescription();
            }
        } catch (Exception e) {
            cd = dummyCategoryDescription();
        }

        return cd;
    }

    /**
     * Releases XML documents and XPath caches held by this database so an unused army can be reclaimed.
     */
    public void makeReadyForGC() {
        xmlData = null;
        generalItemsRules = null;
        xpathQueries = null;
        xpathStringQueries = null;
        cachedXPathAPI = null;
    }

    /**
     * Loads shared general-items XML from the data directory with external DTD and validation loading disabled.
     * @param datadir directory containing army and shared-item XML files
     * @return loads shared general-items XML from the data directory with external DTD and validation loading disabled.
     */
    private Document getGeneralItemsRulesDocument(String datadir) {
        DocumentBuilderFactory builderFactory = DocumentBuilderFactory.newInstance();
        builderFactory.setNamespaceAware(false);
        builderFactory.setValidating(false);
        try {
            builderFactory.setFeature("http://xml.org/sax/features/namespaces", false);
            builderFactory.setFeature("http://xml.org/sax/features/validation", false);
            builderFactory.setFeature("http://apache.org/xml/features/nonvalidating/load-dtd-grammar", false);
            builderFactory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
        } catch (Exception e) {
            Utils.logException(logErrors, e);
        }

        DocumentBuilder builder = null;

        try {
            builder = builderFactory.newDocumentBuilder();
        } catch (ParserConfigurationException e) {
            if (useGUI) {
                JOptionPane.showMessageDialog(new JFrame(), e.getMessage(), "Dialog", JOptionPane.ERROR_MESSAGE);
                Utils.logException(logErrors, e);
            }
        }

        Document document = null;
        if (datadir.isEmpty()) {
            datadir = Utils.getDataDirectory();
        }
        try {
            document = builder.parse(new FileInputStream(datadir + this.getGeneralItemsRulesName() + ".xml"));
        } catch (SAXException | IOException e) {
            Utils.logException(logErrors, e);
        }

        if (document == null) {
            document = builder.newDocument();
        }
        return document;
    }

    /**
     * Replaces each source token with one replacement string in the supplied token order.
     * @param source text to transform
     * @param os tokens to replace or remove, in iteration order
     * @param ns replacement text
     * @return replaces each source token with one replacement string in the supplied token order.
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
     * Removes each supplied token from the source text in sequence.
     * @param source text to transform
     * @param os tokens to replace or remove, in iteration order
     * @return the source text with every supplied token removed.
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
     * Applies roster/XML input cleanup rules to the loaded army document text.
     */
    public void removeSpecialCharacters() {
        String xmlString = getStringFromDocument(xmlData);
        xmlString = removeStrings(xmlString, new String[]{"’", "'", "´", "`"});

        DocumentBuilderFactory builderFactory = DocumentBuilderFactory.newInstance();
        DocumentBuilder builder = null;
        try {
            builder = builderFactory.newDocumentBuilder();
        } catch (ParserConfigurationException e) {
            if (useGUI) {
                JOptionPane.showMessageDialog(new JFrame(), e.getMessage(), "Dialog", JOptionPane.ERROR_MESSAGE);
                Utils.logException(logErrors, e);
            }
        }

        Document document;
        try {
            document = builder.parse(new ByteArrayInputStream(xmlString.getBytes()));
            xmlData = document;
        } catch (SAXException e) {
            if (useGUI) {
                JOptionPane.showMessageDialog(new JFrame(), e.getMessage(), "Dialog", JOptionPane.ERROR_MESSAGE);
                Utils.logException(logErrors, e);
            }
        } catch (IOException e) {
            if (useGUI) {
                JOptionPane.showMessageDialog(new JFrame(), e.getMessage(), "Dialog", JOptionPane.ERROR_MESSAGE);
                Utils.logException(logErrors, e);
            }
        }
    }

    /**
     * Serializes a DOM document to its XML text representation.
     * @param doc DOM document to serialize
     * @return the serialized a DOM document to its XML text representation
     */
    public String getStringFromDocument(Document doc) {
        DOMSource domSource = new DOMSource(doc);
        StringWriter writer = new StringWriter();
        StreamResult result = new StreamResult(writer);
        TransformerFactory tf = TransformerFactory.newInstance();
        try {
            Transformer transformer = tf.newTransformer();
            transformer.transform(domSource, result);
        } catch (Exception e) {
            if (useGUI) {
                JOptionPane.showMessageDialog(new JFrame(), e.getMessage(), "Dialog", JOptionPane.ERROR_MESSAGE);
                Utils.logException(logErrors, e);
            }
        }
        return writer.toString();
    }

    /**
     * Parses an army XML file from the data directory into the DOM used by schema-backed queries.
     * @param datadir directory containing army and shared-item XML files
     * @param name army datafile stem, without the .xml suffix
     * @return the parsed army XML DOM, or null if loading or parsing fails.
     */
    public Document getXmlData(String datadir, String name) {
        String fileName = datadir + name + ".xml";
        File dataFile = new File(fileName);
        byte[] xml;
        try {
            xml = Files.readAllBytes(dataFile.toPath());
        } catch (Exception e) {
            if (useGUI) {
                JOptionPane.showMessageDialog(new JFrame(), e.getMessage(), "Dialog", JOptionPane.ERROR_MESSAGE);
                Utils.logException(logErrors, e);
            }
            return null;
        }
        String xmlString = new String(xml, java.nio.charset.StandardCharsets.UTF_8);
        xmlString = removeStrings(xmlString, new String[]{"’", "'", "´", "`"});
        xml = xmlString.getBytes(java.nio.charset.StandardCharsets.UTF_8);

        DocumentBuilderFactory builderFactory = DocumentBuilderFactory.newInstance();
        builderFactory.setNamespaceAware(false);
        builderFactory.setValidating(false);
        try {
            builderFactory.setFeature("http://xml.org/sax/features/namespaces", false);
            builderFactory.setFeature("http://xml.org/sax/features/validation", false);
            builderFactory.setFeature("http://apache.org/xml/features/nonvalidating/load-dtd-grammar", false);
            builderFactory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
        } catch (Exception e) {
            Utils.logException(logErrors, e);
        }

        DocumentBuilder builder;
        try {
            builder = builderFactory.newDocumentBuilder();
        } catch (ParserConfigurationException e) {
            if (useGUI) {
                JOptionPane.showMessageDialog(new JFrame(), e.getMessage(), "Dialog", JOptionPane.ERROR_MESSAGE);
                Utils.logException(logErrors, e);
            }
            return null;
        }

        try {
            return builder.parse(new ByteArrayInputStream(xml));
        } catch (SAXException e) {
            if (useGUI) {
                JOptionPane.showMessageDialog(new JFrame(), e.getMessage(), "Dialog", JOptionPane.ERROR_MESSAGE);
                Utils.logException(logErrors, e);
            }
        } catch (IOException e) {
            if (useGUI) {
                JOptionPane.showMessageDialog(new JFrame(), e.getMessage(), "Dialog", JOptionPane.ERROR_MESSAGE);
                Utils.logException(logErrors, e);
            }
        }

        return null;
    }

    /**
     * Evaluates XPath against the army document, falling back to shared rules only when there are no army matches; caches by expression.
     * @param expression XPath expression evaluated against the loaded army XML
     * @return the matching nodes, or null when XPath evaluation fails.
     */
    public NodeList getXPathFromDoc(String expression) {
        NodeList nodeList = null;
        if (xpathQueries.containsKey(expression)) {
            nodeList = xpathQueries.get(expression);
        } else {
            NodeIterator iterator = null;
            try {
                synchronized (cachedXPathAPILock) {
                    nodeList = cachedXPathAPI.selectNodeList(xmlData, expression);
                    if (nodeList.getLength() <= 0 && this.useGeneralItemsRules()) {
                        nodeList = cachedXPathAPI.selectNodeList(generalItemsRules, expression);
                    }
                }
                xpathQueries.put(expression, nodeList);
            } catch (TransformerException ex) {
                Utils.logException(logErrors, ex);
            }
            return nodeList;
        }

        return nodeList;
    }

    /**
     * Evaluates XPath against the army and eligible shared-items documents without using a cached result.
     * @param expression XPath expression evaluated against the loaded army XML
     * @return the matching nodes, or null when XPath evaluation fails.
     */
    public NodeList getXPathFromDocWithoutCache(String expression) {
        NodeList nodeList = null;
        NodeIterator iterator = null;
        try {
            nodeList = cachedXPathAPI.selectNodeList(xmlData, expression);
            if (nodeList.getLength() <= 0 && this.useGeneralItemsRules()) {
                nodeList = cachedXPathAPI.selectNodeList(generalItemsRules, expression);
            }
            xpathQueries.put(expression, nodeList);
        } catch (TransformerException ex) {
            Utils.logException(logErrors, ex);
        }
        return nodeList;
    }

    /**
     * Returns matching element-child or text-node values; when a child tag is requested, only its first occurrence per selected element is included.
     * @param expression XPath expression evaluated against the loaded army XML
     * @param nodename XML child element name whose text should be collected
     * @return matching element-child or text-node values; when a child tag is requested, only its first occurrence per selected element is included.
     */
    public Vector<String> getNodeFromDoc(String expression, String nodename) {
        Vector<String> result = new Vector<>();

        try {
            NodeList nodeList = getXPathFromDoc(expression);
            for (int i = 0, len = nodeList.getLength(); i < len; i++) {
                Node nNode = nodeList.item(i);
                if (nNode.getNodeType() == Node.ELEMENT_NODE) {
                    Element eElement = (Element) nNode;
                    if (eElement.getElementsByTagName(nodename).getLength() > 0) {
                        result.add(eElement.getElementsByTagName(nodename).item(0).getTextContent());
                    }
                } else if (nNode.getNodeType() == Node.TEXT_NODE) {
                    result.add(nNode.getTextContent());
                }
            }
        } catch (Exception e) {
            //if (useGUI) JOptionPane.showMessageDialog(new JFrame(), e.getMessage(), "Dialog", JOptionPane.ERROR_MESSAGE);
            Utils.logException(logErrors, e);
        }

        return result;
    }

    /**
     * Looks up an item in army/shared-item XML and returns values from the requested child element.
     * @param itemName item name as declared in the army XML
     * @param valueName XML child element whose value is requested
     * @return looks up an item in army/shared-item XML and returns values from the requested child element.
     */
    public Vector<String> getItemsValue(String itemName, String valueName) {
        Vector<String> result = new Vector<String>();

        result = getItemsFromArmy("/units/items/item[name='" + itemName + "']", valueName);

        return result;
    }

    /**
     * Collects unique text values from selected XML elements in army then shared-item order.
     * @param expression XPath expression evaluated against the loaded army XML
     * @param nodename XML child element name whose text should be collected
     * @return unique matching text values in first-seen army-then-shared-item order.
     */
    public Vector<String> getItemsFromArmy(String expression, String nodename) {
        Vector<String> result = new Vector<>();
        Set<String> seen = new HashSet<>();

        try {
            NodeList nodeList1 = null;
            NodeList nodeList2 = null;

            NodeIterator iterator = null;
            try {
                nodeList1 = cachedXPathAPI.selectNodeList(xmlData, expression);
                if (generalItemsRules != null) {
                    nodeList2 = cachedXPathAPI.selectNodeList(generalItemsRules, expression);
                }
            } catch (TransformerException ex) {
                Utils.logException(logErrors, ex);
            }

            for (int i = 0, len = nodeList1.getLength(); i < len; i++) {
                Node nNode = nodeList1.item(i);
                if (nNode.getNodeType() == Node.ELEMENT_NODE) {
                    Element eElement = (Element) nNode;
                    NodeList values = eElement.getElementsByTagName(nodename);
                    for (int k = 0, tmp = values.getLength(); k < tmp; k++) {
                        String txt = values.item(k).getTextContent();
                        if (seen.add(txt)) {
                            result.add(txt);
                        }
                    }
                } else if (nNode.getNodeType() == Node.TEXT_NODE) {
                    String txt = nNode.getTextContent();
                    if (seen.add(txt)) {
                        result.add(txt);
                    }
                }
            }

            if (generalItemsRules != null) {
                for (int i = 0, len = nodeList2.getLength(); i < len; i++) {
                    Node nNode = nodeList2.item(i);
                    if (nNode.getNodeType() == Node.ELEMENT_NODE) {
                        Element eElement = (Element) nNode;
                        NodeList values = eElement.getElementsByTagName(nodename);
                        for (int k = 0, tmp = values.getLength(); k < tmp; k++) {
                            String txt = values.item(k).getTextContent();
                            if (seen.add(txt)) {
                                result.add(txt);
                            }
                        }
                    } else if (nNode.getNodeType() == Node.TEXT_NODE) {
                        String txt = nNode.getTextContent();
                        if (seen.add(txt)) {
                            result.add(txt);
                        }
                    }
                }
            }

        } catch (Exception e) {
            Utils.logException(logErrors, e);
        }

        return result;
    }

    /**
     * Evaluates an XPath string expression with caching and shared-item fallback for an empty army result.
     * @param expression XPath expression evaluated against the loaded army XML
     * @return the XPath string value, or an empty string if neither XML document has a value.
     */
    public String getStringFromDoc(String expression) {
        String result = "";

        if (xpathStringQueries.containsKey(expression)) {
            result = xpathStringQueries.get(expression);
        } else {

            try {
                XPath xpath = XPathFactory.newInstance().newXPath();
                result = (String) xpath.evaluate(expression, xmlData, XPathConstants.STRING);
                if (result.isEmpty() && this.useGeneralItemsRules()) {
                    result = (String) xpath.evaluate(expression, generalItemsRules, XPathConstants.STRING);
                }
                xpathStringQueries.put(expression, result);
            } catch (Exception e) {
                Utils.logException(logErrors, e);
            }
        }
        return result;
    }

    /**
     * Collects every descendant with the requested tag from each selected element.
     * @param expression XPath expression evaluated against the loaded army XML
     * @param nodename XML child element name whose text should be collected
     * @return text values for every matching descendant under the selected nodes.
     */
    public Vector<String> getNodeRecursiveFromDoc(String expression, String nodename) {
        Vector<String> result = new Vector<>();

        try {
            NodeList nodeList = getXPathFromDoc(expression);
            for (int i = 0, len = nodeList.getLength(); i < len; i++) {
                Node nNode = nodeList.item(i);
                if (nNode.getNodeType() == Node.ELEMENT_NODE) {
                    Element eElement = (Element) nNode;
                    for (int k = 0, lenE = eElement.getElementsByTagName(nodename).getLength(); k < lenE; k++) {
                        result.add(eElement.getElementsByTagName(nodename).item(k).getTextContent());
                    }
                }
            }
        } catch (Exception e) {
            if (useGUI) {
                JOptionPane.showMessageDialog(new JFrame(), e.getMessage(), "Dialog", JOptionPane.ERROR_MESSAGE);
                Utils.logException(logErrors, e);
            }
        }

        return result;
    }

    /**
     * Reads the requested XML attribute from each element selected by XPath.
     * @param expression XPath expression evaluated against the loaded army XML
     * @param attribute XML attribute name to read
     * @return the requested attribute value from each matching XML element.
     */
    public Vector<String> getAttributeFromDoc(String expression, String attribute) {
        Vector<String> result = new Vector<>();

        try {
            NodeList nodeList = getXPathFromDoc(expression);
            for (int i = 0, len = nodeList.getLength(); i < len; i++) {
                Node nNode = nodeList.item(i);
                if (nNode.getNodeType() == Node.ELEMENT_NODE) {
                    Element eElement = (Element) nNode;
                    result.add(eElement.getAttribute(attribute));
                }
            }
        } catch (Exception e) {
            if (useGUI) {
                JOptionPane.showMessageDialog(new JFrame(), e.getMessage(), "Dialog", JOptionPane.ERROR_MESSAGE);
                Utils.logException(logErrors, e);
            }
        }

        return result;
    }

    /**
     * Reads the requested XML attribute from each element selected by XPath.
     * @param expression XPath expression evaluated against the loaded army XML
     * @param attribute XML attribute name to read
     * @param useCache the use cache
     * @return the requested attribute value from each matching XML element.
     */
    public Vector<String> getAttributeFromDoc(String expression, String attribute, boolean useCache) {
        Vector<String> result = new Vector<>();

        try {
            NodeList nodeList = null;
            if (useCache) {
                nodeList = getXPathFromDoc(expression);
            } else {
                nodeList = getXPathFromDocWithoutCache(expression);
            }
            for (int i = 0, len = nodeList.getLength(); i < len; i++) {
                Node nNode = nodeList.item(i);
                if (nNode.getNodeType() == Node.ELEMENT_NODE) {
                    Element eElement = (Element) nNode;
                    result.add(eElement.getAttribute(attribute));
                }
            }
        } catch (Exception e) {
            if (useGUI) {
                JOptionPane.showMessageDialog(new JFrame(), e.getMessage(), "Dialog", JOptionPane.ERROR_MESSAGE);
                Utils.logException(logErrors, e);
            }
        }

        return result;
    }

    /**
     * Reports whether a shared general-items document is available for query fallback.
     * @return reports whether a shared general-items document is available for query fallback.
     */
    public Boolean useGeneralItemsRules() {
        Vector<String> res;

        res = getNodeFromDoc("/units/army", "generalitems");

        String result = "true";
        if (!res.isEmpty()) {
            result = res.get(0);
        }

        if (generalItemsRules == null) {
            result = "false";
        }

        return Boolean.valueOf(result);
    }

    /**
     * Returns the configured shared general-items rules filename stem.
     * @return the configured shared general-items rules filename stem.
     */
    public String getGeneralItemsRulesName() {
        Vector<String> res = new Vector<>();

        res = getNodeFromDoc("/units/army", "generalItemsRulesDatafile");

        String result = "";
        if (res.size() > 0) {
            result = res.get(0);
        }

        return result;
    }

    /**
     * Reads a named validation setting from army XML and returns its boolean value.
     * @param checkName XML validation setting name
     * @return the boolean value of the named XML validation setting.
     */
    public Boolean getCheckState(String checkName) {
        Vector<String> res = new Vector<>();

        res = getNodeFromDoc("/units/checks", checkName);

        String result = "true";
        if (res.size() > 0) {
            result = res.get(0);
        }

        return Boolean.valueOf(result);
    }

    /**
     * Returns the army name from XML army metadata.
     * @return the army name from XML army metadata.
     */
    public String getArmyName() {
        Vector<String> res;

        res = getNodeFromDoc("/units/army", "name");

        String result = "";
        if (!res.isEmpty()) {
            result = res.get(0);
        }

        return result;

    }

    /**
     * Returns the game-system identifier used to select roster-specific behavior.
     * @return the game-system identifier used to select roster-specific behavior.
     */
    public String getGameSystem() {
        Vector<String> res = new Vector<String>();

        res = getNodeFromDoc("/units/army", "gamesystem");

        String result = "";
        if (res.size() > 0) {
            result = res.get(0);
        }

        return result;
    }

    /**
     * Returns the language declared by the army XML.
     * @return the language declared by the army XML.
     */
    public String getLanguage() {
        Vector<String> res;

        res = getNodeFromDoc("/units/army", "language");

        String result = "";
        if (!res.isEmpty()) {
            result = res.get(0);
        }

        return result;
    }

    /**
     * Returns the army description from its XML metadata.
     * @return the army description from its XML metadata.
     */
    public String getArmyDescription() {
        Vector<String> res;

        res = getNodeFromDoc("/units/army", "description");

        String result = "";
        if (res.size() > 0) {
            result = res.get(0);
        }

        return result;
    }

    /**
     * Returns the army datafile version from XML metadata.
     * @return the army datafile version from XML metadata.
     */
    public String getArmyVersion() {
        Vector<String> res;

        res = getNodeFromDoc("/units/army", "version");

        String result = "0.0";

        if (!res.isEmpty()) {
            result = res.get(0);
        }

        return result;
    }

    /**
     * Returns the rules/reference version declared by the army datafile.
     * @return the rules/reference version declared by the army datafile.
     */
    public String getLrbVersion() {
        Vector<String> res;

        res = getNodeFromDoc("/units/army", "lrbversion");

        String result = "0.0";

        if (!res.isEmpty()) {
            result = res.get(0);
        }

        return result;
    }

    /**
     * Returns unit names whose XML type matches the requested value.
     * @param type XML characteristic or equipment type label
     * @return unit names whose XML type matches the requested value.
     */
    public Vector<String> getTypeUnits(String type) {
        Vector<String> result = getNodeFromDoc("/units/unit[category='" + type + "']", "name");

        return result;
    }

    /**
     * Returns unit names declared under /units/unit, in document order.
     * @return unit names declared under /units/unit, in document order.
     */
    public Vector<String> getAllUnitNames() {
        Vector<String> result = getNodeFromDoc("/units/unit", "name");

        return result;
    }

    /**
     * Returns item names used by the datafile cost-check flow.
     * @return item names used by the datafile cost-check flow.
     */
    public Vector<String> getItemsDC() {
        Vector<String> result = new Vector<String>();

        result = getNodeFromDoc("/units/items/item", "name");

        return result;
    }

    /**
     * Returns item names from army and enabled shared-items XML, without duplicates.
     * @return item names from army and enabled shared-items XML, without duplicates.
     */
    public Vector<String> getItems() {
        if (itemList == null || itemList.isEmpty()) {
            itemList = getItemsFromArmy("/units/items/item", "name");
        }

        return itemList;
    }

    /**
     * Returns mount names declared in the army XML.
     * @return mount names declared in the army XML.
     */
    public Vector<String> getMounts() {

        return getItemsFromArmy("/units/mounts/mount", "name");
    }

    /**
     * Looks up an item description without case sensitivity and supports the legacy Second/2nd trailing-period alias.
     * @param itemName item name as declared in the army XML
     * @return looks up an item description without case sensitivity and supports the legacy Second/2nd trailing-period alias.
     */
    public String getItemDescriptionCaseInsensitive(String itemName) {
        Vector<String> res;

        res = getNodeFromDoc("/units/items/item[translate(name,'ABCDEFGHIJKLMNOPQRSTUVWXYZ','abcdefghijklmnopqrstuvwxyz')='" + itemName.toLowerCase() + "']", "description");

        String result = "";

        if (!res.isEmpty()) {
            result = res.get(0);
        } else {
            String secondSearchName = replaceStrings(itemName, new String[]{"Second", "second"}, "2nd");

            if (secondSearchName.endsWith(".")) {
                secondSearchName = secondSearchName.substring(0, secondSearchName.length() - 1);
                String xpathString = "/units/items/item[contains(translate(name,'ABCDEFGHIJKLMNOPQRSTUVWXYZ','abcdefghijklmnopqrstuvwxyz'),'" + secondSearchName + "')]/description/text()";
                result = getStringFromDoc(xpathString);
            }
        }

        return result;
    }

    /**
     * Finds canonical item spelling by case-insensitive comparison with datafile item names.
     * @param itemName item name as declared in the army XML
     * @return the canonical item spelling, or an empty string when no item matches.
     */
    public String getItemNameCaseInsensitive(String itemName) {
        Vector<String> res;

        res = getItems();
        String result = "";
        for (int i = 0, len = res.size(); i < len; i++) {
            if (res.get(i).toLowerCase().trim().equals(itemName)) {
                result = res.get(i);
                return result;
            }
        }

        return result;
    }

    /**
     * Returns an exact-name item description, with the legacy Second/2nd alias fallback.
     * @param itemName item name as declared in the army XML
     * @return an exact-name item description, with the legacy Second/2nd alias fallback.
     */
    public String getItemDescription(String itemName) {
        String result = "";

        Vector<String> res;
        res = getNodeFromDoc("/units/items/item[name='" + itemName + "']", "description");

        if (!res.isEmpty()) {
            result = res.get(0);
        } else {
            String secondSearchName = replaceStrings(itemName, new String[]{"Second", "second"}, "2nd");

            if (secondSearchName.endsWith(".")) {
                secondSearchName = secondSearchName.substring(0, secondSearchName.length() - 1);
                String xpathString = "/units/items/item[contains(name,'" + secondSearchName + "')]/description/text()";
                result = getStringFromDoc(xpathString);
            }
        }

        return result;
    }

    /**
     * Returns names associated with the same XML item after removing roster suffixes such as # IDs and (c).
     * @param itemName item name as declared in the army XML
     * @return names associated with the same XML item after removing roster suffixes such as # IDs and (c).
     */
    public Vector<String> getItemAlternativeNames(String itemName) {
        Vector<String> result = new Vector<>();
        if (itemName.indexOf("#") != -1) {
            itemName = itemName.substring(0, itemName.indexOf("#"));
        }

        itemName = Utils.fastReplace(itemName, "(c)", "").trim();

        Vector<String> res;
        res = getNodeFromDoc("/units/items/item[name='" + itemName + "']/name/text()", "name");

        if (!res.isEmpty()) {
            result = res;
        }

        return result;
    }

    /**
     * Returns unit names whose XML nxid equals the requested identifier.
     * @param nxid occurrence identifier declared by an XML nxid field
     * @return unit names whose XML nxid equals the requested identifier.
     */
    public Vector<String> getNxIdUnits(String nxid) {
        Vector<String> result;

        result = getNodeFromDoc("/units/unit[nxid='" + nxid + "']", "name");

        return result;

    }

    /**
     * Returns mount names whose XML nxid equals the requested identifier.
     * @param nxid occurrence identifier declared by an XML nxid field
     * @return mount names whose XML nxid equals the requested identifier.
     */
    public Vector<String> getNxIdMounts(String nxid) {
        Vector<String> result;

        result = getNodeFromDoc("/units/mounts/mount[nxid='" + nxid + "']", "name");

        return result;

    }

    /**
     * Returns every unit nxid in XML order.
     * @return every unit nxid in XML order.
     */
    public Vector<String> getAllNxIdsUnit() {
        Vector<String> result;

        result = getNodeFromDoc("/units/unit", "nxid");

        return result;
    }

    /**
     * Returns every mount nxid in XML order.
     * @return every mount nxid in XML order.
     */
    public Vector<String> getAllNxIdsMount() {
        Vector<String> result;

        result = getNodeFromDoc("/units/mounts/mount", "nxid");

        return result;
    }

    /**
     * Returns the unit models value, defaulting to zero when it is absent.
     * @param unitName unit name as declared in the army XML
     * @return the unit models value, defaulting to zero when it is absent.
     */
    public String getBasicModelsForUnit(String unitName) {
        Vector<String> res;

        res = getNodeFromDoc("/units/unit[name='" + unitName + "']", "models");

        String result = "0";

        if (!res.isEmpty()) {
            result = res.get(0);
        }

        return result;

    }

    /**
     * Returns the unit nxid used for roster-wide occurrence checks.
     * @param unitName unit name as declared in the army XML
     * @return the unit nxid used for roster-wide occurrence checks.
     */
    public String getNxIDForUnit(String unitName) {
        Vector<String> res;

        res = getNodeFromDoc("/units/unit[name='" + unitName + "']", "nxid");

        String result = "";

        if (!res.isEmpty()) {
            result = res.get(0);
        }

        return result;
    }

    /**
     * Returns the mount nxid used for roster-wide occurrence checks.
     * @param mountName mount name as declared in the army XML
     * @return the mount nxid used for roster-wide occurrence checks.
     */
    public String getNxIDForMount(String mountName) {
        Vector<String> res;

        res = getNodeFromDoc("/units/mounts/mount[name='" + mountName + "']", "nxid");

        String result = "";

        if (!res.isEmpty()) {
            result = res.get(0);
        }

        return result;

    }

    /**
     * Returns the numeric-sign characters from unit nxcost, defaulting to zero.
     * @param unitName unit name as declared in the army XML
     * @return the unit nxcost stripped to numeric/sign characters, defaulting to zero.
     */
    public String getNxCostForUnit(String unitName) {
        Vector<String> res;

        res = getNodeFromDoc("/units/unit[name='" + unitName + "']", "nxcost");

        String result = "0";

        if (!res.isEmpty()) {
            result = res.get(0);
        }

        result = result.replaceAll("[^0-9+-]", "");
        return result;
    }

    /**
     * Returns the numeric-sign characters from mount nxcost, defaulting to zero.
     * @param mountName mount name as declared in the army XML
     * @return the mount nxcost stripped to numeric/sign characters, defaulting to zero.
     */
    public String getNxCostForMount(String mountName) {
        Vector<String> res;

        res = getNodeFromDoc("/units/mounts/mount[name='" + mountName + "']", "nxcost");

        String result = "0";

        if (!res.isEmpty()) {
            result = res.get(0);
        }

        result = result.replaceAll("[^0-9+-]", "");
        return result;
    }

    /**
     * Returns the unit costs XML value with non-numeric formatting removed; defaults to zero.
     * @param unitName unit name as declared in the army XML
     * @return the unit costs XML value with non-numeric formatting removed; defaults to zero.
     */
    public String getBasicCostsForUnit(String unitName) {
        Vector<String> res;

        res = getNodeFromDoc("/units/unit[name='" + unitName + "']", "costs");

        String result = "0";

        if (!res.isEmpty()) {
            result = res.get(0);
        }

        result = result.replaceAll("[^0-9+-]", "");
        return result;
    }

    /**
     * Returns maxmagiccost, defaulting to 9999 when the schema field is absent.
     * @param unitName unit name as declared in the army XML
     * @return maxmagiccost, defaulting to 9999 when the schema field is absent.
     */
    public String getMaxMagicCostsForUnit(String unitName) {
        Vector<String> res;

        res = getNodeFromDoc("/units/unit[name='" + unitName + "']", "maxmagiccost");

        String result = "9999";

        if (!res.isEmpty()) {
            result = res.get(0);
        }

        result = result.replaceAll("[^0-9+-]", "");
        return result;
    }

    /**
     * Returns the unit category used by cost totals and composition checks.
     * @param unitName unit name as declared in the army XML
     * @return the unit category used by cost totals and composition checks.
     */
    public String getCategoryForUnit(String unitName) {
        Vector<String> res;
        String result = "";

        res = getNodeFromDoc("/units/unit[name='" + unitName + "']", "category");
        if (!res.isEmpty()) {
            result = res.get(0);
        }

        return result;
    }

    /**
     * Returns the Type value from the mount profile.
     * @param mountName mount name as declared in the army XML
     * @return the Type value from the mount profile.
     */
    public String getCategoryForMount(String mountName) {
        Vector<String> res;
        String result = "";

        res = getNodeFromDoc("/units/mounts/mount[name='" + mountName + "']/profile", "Type");
        if (!res.isEmpty()) {
            result = res.get(0);
        }

        return result;
    }

    /**
     * Returns the unit description used to infer default options and profile changes.
     * @param unitName unit name as declared in the army XML
     * @return the unit description used to infer default options and profile changes.
     */
    public String getDescriptionForUnit(String unitName) {
        Vector<String> res;

        res = getNodeFromDoc("/units/unit[name='" + unitName + "']", "description");

        String result = "";

        if (!res.isEmpty()) {
            result = res.get(0);
        }

        return result;
    }

    /**
     * Returns the mount description used to infer mount options.
     * @param mountName mount name as declared in the army XML
     * @return the mount description used to infer mount options.
     */
    public String getDescriptionForMount(String mountName) {
        Vector<String> res;

        res = getNodeFromDoc("/units/mounts/mount[name='" + mountName + "']", "description");

        String result = "";

        if (!res.isEmpty()) {
            result = res.get(0);
        }

        return result;

    }

    /**
     * Returns equipment names listed for the specified unit.
     * @param unitName unit name as declared in the army XML
     * @return equipment names listed for the specified unit.
     */
    public Vector<String> getEquipmentNameForUnit(String unitName) {
        Vector<String> res;

        res = getNodeFromDoc("/units/unit[name='" + unitName + "']/equipments/equipment", "name");

        return res;

    }

    /**
     * Returns equipment costs in XML order, preserving original strings and annotations.
     * @param unitName unit name as declared in the army XML
     * @return equipment costs in XML order, preserving original strings and annotations.
     */
    public Vector<String> getEquipmentCostsForUnit(String unitName) {
        Vector<String> res;

        res = getNodeFromDoc("/units/unit[name='" + unitName + "']/equipments/equipment", "costs");
        for (int i = 0, len = res.size(); i < len; i++) {
            res.set(i, res.get(i));//.replaceAll("[^0-9+-]", ""));
        }

        return res;

    }

    /**
     * Returns the cost string for one unit/equipment pair, defaulting to zero when missing.
     * @param unitName unit name as declared in the army XML
     * @param equipmentName the equipment name
     * @return the cost string for one unit/equipment pair, defaulting to zero when missing.
     */
    public String getEquipmentCostForUnitEquipment(String unitName, String equipmentName) {
        Vector<String> res;

        res = getNodeFromDoc("/units/unit[name='" + unitName + "']/equipments/equipment[name='" + equipmentName + "']", "costs");
        for (int i = 0, len = res.size(); i < len; i++) {
            res.set(i, res.get(i));
        }

        String result = "0";

        try {
            if (!res.isEmpty()) {
                result = res.get(0);
            }
        } catch (Exception e) {
            Utils.logException(logErrors, e);
        }

        return result;
    }

    /**
     * Determines from equipment cost text whether the cost is charged per model.
     * @param unitName unit name as declared in the army XML
     * @param equipmentName the equipment name
     * @return {@code true} when the equipment cost text marks the charge as per model.
     */
    public boolean isEquipmentCostPerModel(String unitName, String equipmentName) {
        Vector<String> res;

        res = getNodeFromDoc("/units/unit[name='" + unitName + "']/equipments/equipment[name='" + equipmentName + "']", "permodel");

        String permodel = "";
        try {
            if (!res.isEmpty()) {
                permodel = res.get(0);
            }
        } catch (Exception e) {
            Utils.logException(logErrors, e);
        }

        return permodel.toLowerCase().equals("x");
    }

    /**
     * Checks whether an equipment option is selected in the unit options list.
     * @param unitName unit name as declared in the army XML
     * @param equipmentName the equipment name
     * @return {@code true} when an equipment option is selected in the unit options list.
     */
    public boolean isEquipmentSelectedForUnit(String unitName, String equipmentName) {
        Vector<String> res;

        res = getNodeFromDoc("/units/unit[name='" + unitName + "']/equipments/equipment[name='" + equipmentName + "']", "selected");

        String selected = "";
        try {
            if (!res.isEmpty()) {
                selected = res.get(0);
            }
        } catch (Exception e) {
            Utils.logException(logErrors, e);
        }

        return selected.toLowerCase().equals("x");
    }

    /**
     * Returns XML types of equipment options offered to the unit.
     * @param unitName unit name as declared in the army XML
     * @return XML types of equipment options offered to the unit.
     */
    public Vector<String> getEquipmentTypeForUnit(String unitName) {
        Vector<String> res;

        res = getNodeFromDoc("/units/unit[name='" + unitName + "']/equipments/equipment", "type");

        return res;

    }

    /**
     * Returns the type declared for one unit/equipment option pair.
     * @param unitName unit name as declared in the army XML
     * @param eqipmentName the eqipment name
     * @return the type declared for one unit/equipment option pair.
     */
    public String getEquipmentTypeforUnit(String unitName, String eqipmentName) {
        Vector<String> res;
        String result = "";

        res = getNodeFromDoc("/units/unit[name='" + unitName + "']/equipments/equipment[name='" + eqipmentName + "']", "type");

        try {
            if (!res.isEmpty()) {
                result = res.get(0);
            }
        } catch (Exception ex) {
            Utils.logException(logErrors, ex);
        }

        return result;
    }

    /**
     * Normalizes XML characteristic text for display and roster profile calculations.
     * @param txt characteristic text read from XML
     * @return the normalized  XML characteristic text for display and roster profile calculations
     */
    private String convertProfileValue(String txt) {
        String result = txt;

        try {
            if (result == null) {
                result = "-";
            } else if (result.trim().isEmpty()) {
                result = "-";
            }
        } catch (Exception e) {
        }

        return result;
    }

    /**
     * Returns option-name rules whose action changes a profile value.
     * @return option-name rules whose action changes a profile value.
     */
    public List<Rule> getProfileChangingRules() {
        List<Rule> rules = getRulesAll();
        List<Rule> rulesFiltered = new ArrayList<>();

        try {
            for (Rule rule : rules) {
                if (rule.type.toLowerCase().equals("option name") && rule.action.toLowerCase().equals("chg profile value")) {
                    rulesFiltered.add(rule);
                }

            }
        } catch (Exception e) {
        }

        return rulesFiltered;
    }

    /**
     * Returns selected description options matching profile-changing rules for this unit.
     * @param options selected options in the semicolon-delimited roster representation
     * @param unitName unit name as declared in the army XML
     * @param rules the rules
     * @return selected description options matching profile-changing rules for this unit.
     */
    public List<String> getChangingOptions(List<String> options, String unitName, List<Rule> rules) {
        List<String> resultOptions = new ArrayList<>();

        try {
            for (Rule rule : rules) {
                if ((rule.unit.isEmpty() || rule.unit.equals(unitName)) && options.contains(rule.leftTerm)) {
                    resultOptions.add(rule.leftTerm);
                }
            }
        } catch (Exception e) {
        }

        return resultOptions;
    }

    /**
     * Tests whether the supplied name occurs in the XML mount list.
     * @param mountName mount name as declared in the army XML
     * @return {@code true} when the supplied name occurs in the XML mount list.
     */
    public boolean isMount(String mountName) {
        return getMounts().contains(mountName);
    }

    /**
     * Applies selected and description-implied chg profile value rules; mount changes obey useProfileChangesOnMount.
     * @param profiles profile rows ordered by configured XML profile fields
     * @param usedOptions selected or description-implied options to apply
     * @param unitName unit name as declared in the army XML
     * @return the supplied profile rows, updated for applicable selected-option rules.
     */
    public Vector<Vector<String>> applyProfileRules(Vector<Vector<String>> profiles, String usedOptions, String unitName) {
        String desc = getDescriptionForUnit(unitName);
        int minModels = Integer.parseInt(getMinModelsForUnit(unitName));
        List<String> descOptions = Utils.parseDescriptionForOptions(desc, this);
        List<Rule> rules = getProfileChangingRules();
        List<String> changingOptions = getChangingOptions(descOptions, unitName, rules);

        for (String chgOption : changingOptions) {
            usedOptions += chgOption + ";";
        }

        //no options = no work
        if (!usedOptions.isEmpty()) {
            String options = RosterChecks.multilineToOptions(usedOptions).trim();
            ProfileDescription profileDescription = getProfileDescription();
            //loop over profiles / units
            int i = 0;
            for (Vector<String> profile : profiles) {
                i++;
                //loop over profile rules
                for (Rule rule : rules) {
                    //loop over options
                    for (String option : StringUtils.split(options, ";")) {
                        option = Utils.getDescriptionFromOption(option);
                        //option is part of rule
                        if (rule.leftTerm.toLowerCase().equals(option.toLowerCase())) {
                            //action is change provile value
                            if (rule.action.toLowerCase().equals("chg profile value")) {
                                //scope is for unit
                                if (rule.scope.toLowerCase().equals("unit")) {
                                    //rule is for profile unit or for all units
                                    boolean checkMount = isMount(profile.get(0));
                                    boolean applyChangesForMount = useProfileChangesOnMount(profile.get(0));
                                    if (rule.unit.isEmpty() || rule.unit.toLowerCase().equals(profile.get(0).toLowerCase())) {
                                        //If option is mount and apply changes for mount is not set then break
                                        if (checkMount && !applyChangesForMount) {
                                            break;
                                        }
                                        String valueRule = rule.rightTerm.toLowerCase();
                                        int equalChar = valueRule.indexOf("=");
                                        String profileEntry = valueRule.substring(0, equalChar);
                                        String profileChange = valueRule.substring(equalChar + 1).trim();
                                        if (!profileChange.startsWith("+") && !profileChange.startsWith("-")) {
                                            profileChange = "=" + profileChange;
                                        }

                                        int profileChangePosition = profileDescription.getTypeNo(profileEntry);
                                        try {
                                            String oldCompleteValue = profile.get(profileChangePosition);
                                            int marker = oldCompleteValue.indexOf("[");
                                            if (marker < 0) {
                                                marker = oldCompleteValue.length();
                                            }
                                            String oldValueString = oldCompleteValue.substring(0, marker).trim();
                                            int marker2 = oldCompleteValue.indexOf("[");
                                            if (marker2 < 0) {
                                                marker2 = oldCompleteValue.length();
                                            }
                                            String oldAddValueString = oldCompleteValue.substring(marker2).replace("[", "").replace("]", "").trim();
                                            if (oldAddValueString.isEmpty()) {
                                                oldAddValueString = "";
                                            }
                                            String newValue = oldValueString + "[" + oldAddValueString + profileChange + "]";
                                            profile.set(profileChangePosition, newValue);

                                        } catch (Exception e) {
                                            e.printStackTrace();
                                        }

                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        return profiles;
    }

    /**
     * Reads unit profile rows in configured column order, maps missing characteristics to -, then applies selected profile rules.
     * @param unitName unit name as declared in the army XML
     * @param options selected options in the semicolon-delimited roster representation
     * @return the unit profile rows after the selected profile-changing rules have been applied.
     */
    public Vector<Vector<String>> getProfileForUnit(String unitName, String options) {
        Vector<Vector<String>> res = new Vector<>();

        try {
            NodeList nodeList = getXPathFromDoc("/units/unit[name=\"" + unitName + "\"]/profile");
            for (int i = 0, len = nodeList.getLength(); i < len; i++) {
                Node nNode = nodeList.item(i);
                if (nNode.getNodeType() == Node.ELEMENT_NODE) {
                    Element eElement = (Element) nNode;
                    String name = eElement.getAttribute("name");
                    if (name.isEmpty()) {
                        name = unitName;
                    }

                    for (int p = 0, len2 = profileDescription.profileInfo.size(); p < len2; p++) {
                        try {
                            profileDescription.profileInfo.get(p).value = convertProfileValue(eElement.getElementsByTagName(profileDescription.profileInfo.get(p).name).item(0).getTextContent());
                        } catch (Exception ex) {
                            profileDescription.profileInfo.get(p).value = "-";
                        }
                    }
                    res.add(profileDescription.getValueVector(name));

                }
            }
        } catch (Exception e) {
            if (useGUI) {
                JOptionPane.showMessageDialog(new JFrame(), e.getMessage(), "Dialog", JOptionPane.ERROR_MESSAGE);
                Utils.logException(logErrors, e);
            }
        }
        return applyProfileRules(res, options, unitName);
    }

    /**
     * Gets a characteristic from the supplied profile, falling back to the maximum profile when the value is empty, -, or contains zero.
     * @param unitName unit name as declared in the army XML
     * @param key profile characteristic name to retrieve
     * @param profile profile row with its name at index zero
     * @param options selected options in the semicolon-delimited roster representation
     * @return gets a characteristic from the supplied profile, falling back to the maximum profile when the value is empty, -, or contains zero.
     */
    public String getProfileValue(String unitName, String key, Vector<String> profile, String options) {
        String result = "0";

        ProfileDescription pd = new ProfileDescription();
        for (int i = 0, len = profileDescription.profileInfo.size(); i < len; i++) {
            pd.profileInfo.add(createProfileInfo(profileDescription.profileInfo.get(i).name, profileDescription.profileInfo.get(i).description, profileDescription.profileInfo.get(i).type));
        }
        pd.setByValueVectorWithUnitName(getMaxProfile(unitName, options));

        profileDescription.setByValueVectorWithUnitName(profile);
        result = profileDescription.getValueForName(key);
        if (result.isEmpty() || result.indexOf("-") != -1 || result.indexOf("0") != -1) {
            result = pd.getValueForName(key);
        }

        return result;
    }

    /**
     * Extracts an integer-like characteristic from plain values or a parenthesized digit, defaulting to zero for unrecognized text.
     * @param value XML or roster text being interpreted
     * @return extracts an integer-like characteristic from plain values or a parenthesized digit, defaulting to zero for unrecognized text.
     */
    public String parseProfileValue(String value) {

        int tmpInt = 0;
        String result = "0";

        try {
            tmpInt = Integer.parseInt(value);
            result = value;
        } catch (Exception e) {
            Pattern p = Pattern.compile("\\([0-9]\\)");
            Matcher m = p.matcher(value);
            if (m.find()) {
                result = replaceStrings(m.group(), new String[]{"(", ")", " "}, "");
            } else {
                result = "0";
            }
        }

        return result;
    }

    /**
     * Combines profile rows by selecting the maximum numeric value per configured characteristic.
     * @param unitName unit name as declared in the army XML
     * @param options selected options in the semicolon-delimited roster representation
     * @return a profile vector containing each configured characteristic maximum.
     */
    public Vector<String> getMaxProfile(String unitName, String options) {
        Vector<String> row = new Vector<>();
        Vector<Vector<String>> profile = getProfileForUnit(unitName, options);

        ProfileDescription result = new ProfileDescription();
        for (int i = 0, len = profileDescription.profileInfo.size(); i < len; i++) {
            result.profileInfo.add(createProfileInfo(profileDescription.profileInfo.get(i).name, profileDescription.profileInfo.get(i).description, profileDescription.profileInfo.get(i).type));
            result.profileInfo.get(i).value = "0";
        }
        if (profile.size() > 0) {
            result.setByValueVectorWithUnitName(profile.get(0));
        }

        for (int i = 0, len = profile.size(); i < len; i++) {

            ProfileDescription tmpPD = new ProfileDescription();
            for (int p = 0; p < profileDescription.profileInfo.size(); p++) {
                tmpPD.profileInfo.add(createProfileInfo(profileDescription.profileInfo.get(p).name, profileDescription.profileInfo.get(p).description, profileDescription.profileInfo.get(p).type));
                tmpPD.profileInfo.get(p).value = "0";
            }

            tmpPD.setByValueVectorWithUnitName(profile.get(i));

            for (int k = 1, len2 = tmpPD.profileInfo.size(); k < len2; k++) {
                try {
                    if (!tmpPD.profileInfo.get(i).value.equals("-") && Integer.parseInt(tmpPD.profileInfo.get(i).value) > Integer.parseInt(result.profileInfo.get(i).value)) {
                        result.profileInfo.get(i).value = tmpPD.profileInfo.get(i).value;
                    }
                } catch (Exception e) {

                }
            }
        }

        row.addAll(result.getValueVector(unitName));
        return row;

    }

    /**
     * Reads mount profile rows in configured XML column order and represents missing characteristics as -.
     * @param mountName mount name as declared in the army XML
     * @param options selected options in the semicolon-delimited roster representation
     * @return mount profile rows in configured column order, with missing characteristics represented by a hyphen.
     */
    public Vector<Vector<String>> getProfileForMount(String mountName, String options) {
        Vector<Vector<String>> res = new Vector<>();

        try {
            NodeList nodeList = getXPathFromDoc("/units/mounts/mount[name=\"" + mountName + "\"]/profile");
            for (int i = 0, len = nodeList.getLength(); i < len; i++) {
                Node nNode = nodeList.item(i);
                if (nNode.getNodeType() == Node.ELEMENT_NODE) {
                    Element eElement = (Element) nNode;
                    String name = eElement.getAttribute("name");
                    if (name.isEmpty()) {
                        name = mountName;
                    }

                    for (int p = 0, len2 = profileDescription.profileInfo.size(); p < len2; p++) {
                        try {
                            profileDescription.profileInfo.get(p).value = convertProfileValue(eElement.getElementsByTagName(profileDescription.profileInfo.get(p).name).item(0).getTextContent());
                        } catch (Exception ex) {
                            profileDescription.profileInfo.get(p).value = "-";
                        }
                    }
                    res.add(profileDescription.getValueVector(name));

                }
            }
        } catch (Exception e) {
            if (useGUI) {
                JOptionPane.showMessageDialog(new JFrame(), e.getMessage(), "Dialog", JOptionPane.ERROR_MESSAGE);
                Utils.logException(logErrors, e);
            }
        }
        return res;

    }

    /**
     * Returns each additional-model cost band as [minimum size, maximum size, cost] from XML size attributes and text.
     * @param unitName unit name as declared in the army XML
     * @return each additional-model cost band as [minimum size, maximum size, cost] from XML size attributes and text.
     */
    public Vector<Vector<String>> getAdditionalModelsForUnit(String unitName) {
        Vector<String> costs = getNodeRecursiveFromDoc("/units/unit[name='" + unitName + "']/additionalmodels", "size");
        Vector<String> min = getAttributeFromDoc("/units/unit[name='" + unitName + "']/additionalmodels/size", "min");
        Vector<String> max = getAttributeFromDoc("/units/unit[name='" + unitName + "']/additionalmodels/size", "max");

        Vector<Vector<String>> result = new Vector<>();

        for (int i = 0, len = costs.size(); i < len; i++) {
            Vector<String> zz = new Vector<>();
            zz.add(min.get(i));
            zz.add(max.get(i));
            zz.add(costs.get(i));
            result.add(zz);
        }

        return result;

    }

    /**
     * Returns the unit base models count, defaulting to one if the XML field is missing.
     * @param unitName unit name as declared in the army XML
     * @return the unit base models count, defaulting to one if the XML field is missing.
     */
    public String getMinModelsForUnit(String unitName) {
        Vector<String> minModels = getNodeFromDoc("/units/unit[name='" + unitName + "']", "models");
        String result = "1";
        if (minModels.size() > 0) {
            result = minModels.get(0);
        }
        return result;
    }

    /**
     * Returns the largest additional-model size limit, with a default result of one.
     * @param unitName unit name as declared in the army XML
     * @return the largest additional-model size limit, with a default result of one.
     */
    public String getMaxModelsForUnit(String unitName) {
        Vector<String> maxModels = getAttributeFromDoc("/units/unit[name='" + unitName + "']/additionalmodels/size", "max");
        int result = 1;
        for (int i = 0, len = maxModels.size(); i < len; i++) {
            int actualMax = Integer.parseInt(maxModels.get(i));
            if (actualMax > result) {
                result = actualMax;
            }
        }
        return String.valueOf(result);
    }

    /**
     * Calculates base unit cost, additional-model bands and nxid cost for the specified row size.
     * @param unitName unit name as declared in the army XML
     * @param amount model or nxid occurrence count
     * @param nxamount selected nxid-bearing count
     * @return the calculated base, additional-model and nxid cost for the requested unit size.
     */
    public String getBasicCostsFromCount(String unitName, String amount, String nxamount) {
        Double basicCosts = Double.parseDouble(getBasicCostsForUnit(unitName));
        //Double dAmount = Double.parseDouble(amount);
        //Double additionalModels = Double.parseDouble(amount) - Double.parseDouble(getBasicModelsForUnit(unitName));
        Vector<Vector<String>> additionalCosts = getAdditionalModelsForUnit(unitName);
        Vector<Vector<Double>> fAdditionalCosts = new Vector<>();

        for (int i = 0, len = additionalCosts.size(); i < len; i++) {
            Vector<Double> zz = new Vector<>();
            zz.add(Double.parseDouble(additionalCosts.get(i).get(0)));
            zz.add(Double.parseDouble(additionalCosts.get(i).get(1)));
            zz.add(Double.parseDouble(additionalCosts.get(i).get(2)));
            fAdditionalCosts.add(zz);
        }

        Double addCost = 0.0;
        //Double amountDone = Double.parseDouble(getBasicModelsForUnit(unitName));

        for (int i = Integer.parseInt(getBasicModelsForUnit(unitName)), len = Integer.parseInt(amount); i <= len; i++) {
            for (int k = 0, len2 = fAdditionalCosts.size(); k < len2; k++) {
                Double min = fAdditionalCosts.get(k).get(0);
                Double max = fAdditionalCosts.get(k).get(1);
                Double cost = fAdditionalCosts.get(k).get(2);

                if (i >= min && i <= max) {
                    addCost = addCost + cost;
                }
            }
        }

        Double completeCosts = basicCosts + addCost;
        Double nx = Double.parseDouble(getNxCosts(unitName, nxamount));
        Double withNX = completeCosts + nx;

        return String.valueOf(withNX);
    }

    /**
     * Multiplies the unit nxcost by the supplied count; absent or zero nxcost contributes zero.
     * @param unitName unit name as declared in the army XML
     * @param amount model or nxid occurrence count
     * @return multiplies the unit nxcost by the supplied count; absent or zero nxcost contributes zero.
     */
    public String getNxCosts(String unitName, String amount) {
        String costs = getNxCostForUnit(unitName);
        Integer iCost;

        if (costs.trim().isEmpty() || costs.trim().equals("0")) {
            iCost = 0;
        } else {
            iCost = Integer.parseInt(costs) * Integer.parseInt(amount);
        }

        return iCost.toString();
    }

    /**
     * Returns the unit min-per-army restriction from its XML schema field.
     * @param unitName unit name as declared in the army XML
     * @return the unit min-per-army restriction from its XML schema field.
     */
    public String getUnitMinPM(String unitName) {
        Vector<String> res;

        res = getNodeFromDoc("/units/unit[name='" + unitName + "']/spells", "minPM");

        String result = "0";
        if (!res.isEmpty()) {
            result = res.get(0);
        }

        return result;
    }

    /**
     * Returns the unit max-per-army restriction from its XML schema field.
     * @param unitName unit name as declared in the army XML
     * @return the unit max-per-army restriction from its XML schema field.
     */
    public String getUnitMaxPM(String unitName) {
        Vector<String> res;

        res = getNodeFromDoc("/units/unit[name='" + unitName + "']/spells", "maxPM");

        String result = "0";
        if (!res.isEmpty()) {
            result = res.get(0);
        }

        return result;
    }

    /**
     * Returns the unit min-per-battle restriction from its XML schema field.
     * @param unitName unit name as declared in the army XML
     * @return the unit min-per-battle restriction from its XML schema field.
     */
    public String getUnitMinBM(String unitName) {
        Vector<String> res;

        res = getNodeFromDoc("/units/unit[name='" + unitName + "']/spells", "minBM");

        String result = "0";
        if (!res.isEmpty()) {
            result = res.get(0);
        }

        return result;
    }

    /**
     * Returns the unit max-per-battle restriction from its XML schema field.
     * @param unitName unit name as declared in the army XML
     * @return the unit max-per-battle restriction from its XML schema field.
     */
    public String getUnitMaxBM(String unitName) {
        Vector<String> res;

        res = getNodeFromDoc("/units/unit[name='" + unitName + "']/spells", "maxBM");

        String result = "0";
        if (!res.isEmpty()) {
            result = res.get(0);
        }

        return result;
    }

    /**
     * Returns item names from the loaded shared general-items XML document.
     * @return item names from the loaded shared general-items XML document.
     */
    public List<String> getGeneralItemsRules() {
        List<String> result = new Vector<String>();
        NodeList nodeList = null;
        try {
            nodeList = cachedXPathAPI.selectNodeList(generalItemsRules, "//units/items/item/name");
        } catch (TransformerException ex) {
            ex.printStackTrace();
        }

        for (int i = 0, len = nodeList.getLength(); i < len; i++) {
            result.add(nodeList.item(i).getTextContent());
        }

        return result;

    }

    /**
     * Returns alternate mount names sharing the selected XML definition, excluding the queried name.
     * @param mountName mount name as declared in the army XML
     * @return alternate mount names sharing the selected XML definition, excluding the queried name.
     */
    public List<String> getAllMountNames(String mountName) {
        Vector<String> names = new Vector<>();

        NodeList nodeList = getXPathFromDoc("/units/mounts/mount[name=\"" + mountName + "\"]/name");
        for (int i = 0, len = nodeList.getLength(); i < len; i++) {
            Node nNode = nodeList.item(i);
            if (nNode.getNodeType() == Node.ELEMENT_NODE) {
                String name = nNode.getTextContent();
                if (!name.equals(mountName)) {
                    names.add(name);
                }
            }
        }

        return names;
    }

    /**
     * Returns alternate item names sharing the selected XML definition, excluding the queried name.
     * @param itemName the item name
     * @return alternate item names sharing the selected XML definition, excluding the queried name.
     */
    public List<String> getAllItemNames(String itemName) {
        Vector<String> names = new Vector<>();

        NodeList nodeList = getXPathFromDoc("/units/items/item[name=\"" + itemName + "\"]/name");
        for (int i = 0, len = nodeList.getLength(); i < len; i++) {
            Node nNode = nodeList.item(i);
            if (nNode.getNodeType() == Node.ELEMENT_NODE) {
                String name = nNode.getTextContent();
                if (!name.equals(itemName)) {
                    names.add(name);
                }
            }
        }

        return names;
    }

    /**
     * Returns unit nxid maximum occurrence, defaulting to 9999.
     * @param unitName unit name as declared in the army XML
     * @return unit nxid maximum occurrence, defaulting to 9999.
     */
    public String getNxCostMaxOccurrenceUnit(String unitName) {
        Vector<String> res;

        res = getNodeFromDoc("/units/unit[name='" + unitName + "']", "nxmaxoccurrence");

        String result = "9999";

        if (!res.isEmpty()) {
            result = res.get(0);
        }

        result = result.replaceAll("[^0-9+-]", "");
        return result;
    }

    /**
     * Returns unit nxid minimum occurrence, defaulting to zero.
     * @param unitName unit name as declared in the army XML
     * @return unit nxid minimum occurrence, defaulting to zero.
     */
    public String getNxCostMinOccurrenceUnit(String unitName) {
        Vector<String> res;

        res = getNodeFromDoc("/units/unit[name='" + unitName + "']", "nxminoccurrence");

        String result = "0";

        if (!res.isEmpty()) {
            result = res.get(0);
        }

        result = result.replaceAll("[^0-9+-]", "");
        return result;
    }

    /**
     * Returns the roster-points interval for unit nxid occurrence limits, defaulting to 99999.
     * @param unitName unit name as declared in the army XML
     * @return the roster-points interval for unit nxid occurrence limits, defaulting to 99999.
     */
    public String getNxCostOccurrencePerPoints(String unitName) {
        Vector<String> res;

        res = getNodeFromDoc("/units/unit[name='" + unitName + "']", "nxoccurrenceperpoints");

        String result = "99999";

        if (!res.isEmpty()) {
            result = res.get(0);
        }

        result = result.replaceAll("[^0-9+-]", "");
        return result;
    }

    /**
     * Returns mount nxid maximum occurrence, defaulting to 9999.
     * @param mountName mount name as declared in the army XML
     * @return mount nxid maximum occurrence, defaulting to 9999.
     */
    public String getNxMaxOccurrenceMount(String mountName) {
        Vector<String> res;

        res = getNodeFromDoc("/units/mounts/mount[name='" + mountName + "']", "nxmaxoccurrence");

        String result = "9999";

        if (!res.isEmpty()) {
            result = res.get(0);
        }

        result = result.replaceAll("[^0-9+-]", "");
        return result;
    }

    /**
     * Returns mount nxid minimum occurrence, defaulting to zero.
     * @param mountName mount name as declared in the army XML
     * @return mount nxid minimum occurrence, defaulting to zero.
     */
    public String getNxMinOccurrenceMount(String mountName) {
        Vector<String> res;

        res = getNodeFromDoc("/units/mounts/mount[name='" + mountName + "']", "nxminoccurrence");

        String result = "0";

        if (!res.isEmpty()) {
            result = res.get(0);
        }

        result = result.replaceAll("[^0-9+-]", "");
        return result;
    }

    /**
     * Returns mount nxid points interval for occurrence limits, defaulting to 99999.
     * @param mountName mount name as declared in the army XML
     * @return mount nxid points interval for occurrence limits, defaulting to 99999.
     */
    public String getNxOccurrencePerPointsMount(String mountName) {
        Vector<String> res;

        res = getNodeFromDoc("/units/mounts[mount='" + mountName + "']", "nxoccurrenceperpoints");

        String result = "99999";

        if (!res.isEmpty()) {
            result = res.get(0);
        }

        result = result.replaceAll("[^0-9+-]", "");
        return result;
    }

    /**
     * Parses the datafile /units/rules entries and normalizes blank perPoints values to zero.
     * @return the datafile rule definitions with blank perPoints values normalized to zero.
     */
    public List<Rule> getRules() {
        List<Rule> rules = getRulesFromDoc();
        for (Rule rule : rules) {
            rule.perPoints = rule.perPoints.trim();
            if (rule.perPoints.isEmpty()) {
                rule.perPoints = "0";
            }
        }

        return rules;
    }

    /**
     * Returns the combined rules cached for this database; it may be null if rules were not requested at construction.
     * @return the cached combined rules, or null when rules were not loaded at construction.
     */
    public List<Rule> getRulesAll() {
        return this.datafileRules;
    }

    /**
     * Combines general-items and army-specific XML rules, assigning shared-rule names a stable source prefix.
     * @return shared general-item and army-specific Rule objects with source-qualified shared rule names.
     */
    public List<Rule> getRulesAllforXML() {
        List<Rule> rules = new Vector<>();

        if (useGeneralItemsRules() && generalItemsRules != null) {
            XMLDatabase xmlDBGenerlItemsRules = new XMLDatabase(dataDir, getGeneralItemsRulesName(), false);
            List<Rule> generalRuleNames = xmlDBGenerlItemsRules.getRules();
            for (int i = 0, len = generalRuleNames.size(); i < len; i++) {
                generalRuleNames.get(i).name = xmlDBGenerlItemsRules.getArmyName().hashCode() + "_" + generalRuleNames.get(i).name;
            }
            if (generalRuleNames.size() > 0) {
                rules.addAll(generalRuleNames);
            }
            xmlDBGenerlItemsRules = null;
        }

        rules.addAll(getRulesFromDoc());
        return rules;
    }

    /**
     * Builds Rule objects from each /units/rules/rule element and its child fields.
     * @return the Rule objects from each /units/rules/rule element and its child fields
     */
    private List<Rule> getRulesFromDoc() {
        List<Rule> rules = new Vector<>();
        NodeList ruleNodes = getXPathFromDoc("/units/rules/rule");
        if (ruleNodes == null) {
            return rules;
        }

        for (int i = 0, len = ruleNodes.getLength(); i < len; i++) {
            Node node = ruleNodes.item(i);
            if (node.getNodeType() != Node.ELEMENT_NODE) {
                continue;
            }
            Element ruleElement = (Element) node;
            Rule rule = new Rule();
            rule.name = ruleElement.getAttribute("name");
            rule.type = getRuleValue(ruleElement, "type");
            rule.leftTerm = getRuleValue(ruleElement, "leftTerm");
            rule.action = getRuleValue(ruleElement, "action");
            rule.rightTerm = getRuleValue(ruleElement, "rightTerm");
            rule.scope = getRuleValue(ruleElement, "scope");
            rule.unit = getRuleValue(ruleElement, "unit");
            rule.onlyForOption = getRuleValue(ruleElement, "onlyForOption");
            rule.checkAfterAdding = getRuleValue(ruleElement, "checkAfterAdding");
            rule.perPoints = getRuleValue(ruleElement, "perPoints");
            rules.add(rule);
        }

        return rules;
    }

    /**
     * Reads the first named child from one rule element, returning an empty string when the XML field is absent.
     * @param ruleElement one /units/rules/rule XML element
     * @param tagName child tag whose text is read from the rule
     * @return the first matching child text, or an empty string when that child is absent.
     */
    private String getRuleValue(Element ruleElement, String tagName) {
        NodeList values = ruleElement.getElementsByTagName(tagName);
        return values.getLength() == 0 ? "" : values.item(0).getTextContent();
    }

    /**
     * Finds an option-type is magical rule and returns its boolean rightTerm, or the caller-supplied default if no rule matches.
     * @param optionType XML equipment option type to classify
     * @param ifNotFoundReturnState value returned when no matching rule classifies the type
     * @return {@code true} or {@code false} from the matching rule, or the supplied default if no rule matches.
     */
    public boolean checkIfOptionTypeIsMagical(String optionType, boolean ifNotFoundReturnState) {
        List<Rule> rules = getRulesAll();
        boolean result = ifNotFoundReturnState;

        for (Rule rule : rules) {
            if (rule.type.toLowerCase().trim().equals("option type")) {
                if (rule.leftTerm.toLowerCase().trim().equals(optionType.toLowerCase().trim())) {
                    if (rule.action.toLowerCase().trim().equals("is magical")) {
                        result = Boolean.parseBoolean(rule.rightTerm.trim());
                    }
                }
            }
        }

        return result;
    }

    /**
     * Finds an option-type is magical rule and returns its boolean rightTerm, or the caller-supplied default if no rule matches.
     * @param optionType XML equipment option type to classify
     * @param ifNotFoundReturnState value returned when no matching rule classifies the type
     * @param shouldBeMagical additional type labels treated as magical by the caller
     * @return {@code true} or {@code false} from the matching rule, or the supplied default if no rule matches.
     */
    public boolean checkIfOptionTypeIsMagical(String optionType, boolean ifNotFoundReturnState, List<String> shouldBeMagical) {
        List<Rule> rules = getRulesAll();
        boolean result = checkIfOptionTypeIsMagical(optionType, ifNotFoundReturnState);

        if (result) {
            return result;
        }

        for (String sBM : shouldBeMagical) {
            if (optionType.toLowerCase().equals(sBM.toLowerCase())) {
                result = true;
                return result;
            }
        }

        return result;
    }

    /**
     * Returns the mount usemountcostcategory setting used by cost-affiliation logic.
     * @param mountName mount name as declared in the army XML
     * @return the mount usemountcostcategory setting used by cost-affiliation logic.
     */
    public String getUseMountCostCategory(String mountName) {
        Vector<String> res;

        res = getNodeFromDoc("/units/mounts/mount[name='" + mountName + "']", "usemountcostcategory");

        String result = "";

        if (!res.isEmpty()) {
            result = res.get(0);
        }

        return result;
    }

    /**
     * Returns the category named by the mountcostcategory XML field.
     * @param mountName mount name as declared in the army XML
     * @return the category named by the mountcostcategory XML field.
     */
    public String getMountCostCategory(String mountName) {
        Vector<String> res;

        res = getNodeFromDoc("/units/mounts/mount[name='" + mountName + "']", "mountcostcategory");

        String result = "";

        if (!res.isEmpty()) {
            result = res.get(0);
        }

        return result;
    }

    /**
     * Returns the mount alsoCountsToRidersCategory setting as text.
     * @param mountName mount name as declared in the army XML
     * @return the mount alsoCountsToRidersCategory setting as text.
     */
    public String getMountAlsoCountsToRidersCategory(String mountName) {
        Vector<String> res;

        res = getNodeFromDoc("/units/mounts/mount[name='" + mountName + "']", "alsoCountsToRidersCategory");

        String result = "";

        if (!res.isEmpty()) {
            result = res.get(0);
        }

        return result;
    }

    /**
     * Reports whether the mount XML explicitly enables profile changes from rider options.
     * @param mountName mount name as declared in the army XML
     * @return {@code true} when the mount XML explicitly enables profile changes from rider options.
     */
    public boolean useProfileChangesOnMount(String mountName) {
        Vector<String> res;

        res = getNodeFromDoc("/units/mounts/mount[name='" + mountName + "']", "useProfileChangesOnMount");

        String result = "";

        if (!res.isEmpty()) {
            result = res.get(0);
        }

        return result.equals("true");

    }

    /**
     * Returns maxModelsInArmy from XML, defaulting to 9999.
     * @param unitName unit name as declared in the army XML
     * @return maxModelsInArmy from XML, defaulting to 9999.
     */
    public String getMaxArmyModelsForUnit(String unitName) {
        Vector<String> res;

        res = getNodeFromDoc("/units/unit[name='" + unitName + "']", "maxModelsInArmy");

        String result = "9999";

        if (!res.isEmpty()) {
            result = res.get(0);
        }

        return result;
    }

    /**
     * Looks up a unit name by nxid and retains only numeric-sign characters for legacy callers.
     * @param nxId occurrence identifier declared by an XML nxid field
     * @return the legacy numeric/sign-filtered result of the unit-name lookup by nxid.
     */
    public String getUnitNameFromNxID(String nxId) {
        Vector<String> res;

        res = getNodeFromDoc("/units/unit[nxid='" + nxId + "']", "name");

        String result = "0";

        if (!res.isEmpty()) {
            result = res.get(0);
        }

        result = result.replaceAll("[^0-9+-]", "");
        return result;
    }

    /**
     * Looks up a mount name by nxid and retains only numeric-sign characters for legacy callers.
     * @param nxId occurrence identifier declared by an XML nxid field
     * @return the legacy numeric/sign-filtered result of the mount-name lookup by nxid.
     */
    public String getMountNameFromNxID(String nxId) {
        Vector<String> res;

        res = getNodeFromDoc("/units/mounts/mount[nxid='" + nxId + "']", "name");

        String result = "0";

        if (!res.isEmpty()) {
            result = res.get(0);
        }

        result = result.replaceAll("[^0-9+-]", "");
        return result;
    }

    /**
     * Returns armyicon from the XML army element, typically used as embedded image data.
     * @return armyicon from the XML army element, typically used as embedded image data.
     */
    public String getArmyIcon() {
        Vector<String> res;

        res = getNodeFromDoc("/units/army", "armyicon");

        String result = "";
        if (!res.isEmpty()) {
            result = res.get(0);
        }

        return result;
    }

    /**
     * Returns updateURL declared in XML army metadata.
     * @return updateURL declared in XML army metadata.
     */
    public String getUpdateUrl() {
        Vector<String> res;

        res = getNodeFromDoc("/units/army", "updateURL");

        String result = "";
        if (!res.isEmpty()) {
            result = res.get(0);
        }

        return result;
    }

    /**
     * Returns dfpURL declared in XML army metadata.
     * @return dfpURL declared in XML army metadata.
     */
    public String getDFPUrl() {
        Vector<String> res;

        res = getNodeFromDoc("/units/army", "dfpURL");

        String result = "";
        if (!res.isEmpty()) {
            result = res.get(0);
        }

        return result;
    }

    /**
     * Returns requested child values for item elements with the given XML id.
     * @param id XML item or roster identifier used by the query
     * @param valueName XML child element whose value is requested
     * @return requested child values for item elements with the given XML id.
     */
    public Vector<String> getItemsValueById(String id, String valueName) {
        Vector<String> result = new Vector<String>();

        result = getItemsFromArmy("/units/items/item[id='" + id + "']", valueName);

        return result;
    }

    /**
     * Returns names of item elements with the given XML id.
     * @param id XML item or roster identifier used by the query
     * @return names of item elements with the given XML id.
     */
    public Vector<String> getItemsByID(String id) {
        Vector<String> result = new Vector<String>();

        result = getItemsFromArmy("/units/items/item[id='" + id + "']", "name");

        return result;
    }

}
