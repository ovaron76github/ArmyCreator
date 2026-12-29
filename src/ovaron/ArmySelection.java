package ovaron;

import ovaron.ui.AboutForm;
import ovaron.model.Armies;
import ovaron.update.CheckInetConnection;
import ovaron.ui.CreateWindow;
import ovaron.model.DataFilesInfo;
import ovaron.util.Utils;
import ovaron.model.XMLDatabase;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Image;
import java.awt.event.ActionEvent;
import java.awt.event.ItemEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Properties;
import java.util.Vector;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.DefaultListSelectionModel;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPopupMenu;
import javax.swing.ListModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

/**
 * Modal dialog for choosing an army datafile and opening its roster editor.
 *
 * <p>The dialog reads army metadata from the XML files managed by
 * {@link ovaron.model.XMLDatabase}, checks local datafile versions and then
 * opens {@link ovaron.ui.CreateWindow}. Runtime data and icon locations are
 * resolved through {@link ovaron.util.Utils}; update checks use
 * {@link ovaron.update.CheckInetConnection}.</p>
 */
public class ArmySelection extends javax.swing.JDialog {
    
    public String result = "";
    String directory = Utils.getDataDirectory();
    String iconPath = Utils.getIconDirectory();
    String mainDirectory = Utils.getMainDirectory();
    private HashMap xmlHash = new HashMap();
    private static final String HEADER = String.format("%-4s%-28s  %-5s %-4s", "", "Armyname", "LRB", "Lang");
    List<Armies> armies = new Vector<>();
    private HashMap gameSystems = new HashMap();
    List<DataFilesInfo> localDatafiles = null;

    /**
     * Creates the modal selector, loads army metadata, and initializes its game-system filters.
     *
     * @param parent legacy owner parameter; the dialog is centered on screen
     * @param modal legacy modality parameter; this dialog uses toolkit modality
     */
    public ArmySelection(java.awt.Frame parent, boolean modal) {
        //super(parent, modal);
        super(null, java.awt.Dialog.ModalityType.TOOLKIT_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        
        initComponents();
        
        this.setLocationRelativeTo(null);
        this.setTitle("Army Selection");
        this.setResizable(false);
        jLbVersion.setText("ArmyCreator v" + Utils.getDisplayVersion());
        
        ArmyCreator.setIcon(this);
        
        jButton1.setIcon(new ImageIcon(iconPath + "application-go.png"));
        jButton2.setIcon(new ImageIcon(iconPath + "application-exit.png"));
        jBtnUpdates.setIcon(Utils.resizeIcon(new ImageIcon(iconPath + "cloud_download_view.png"), 16, 16));
        jButton3.setIcon(Utils.resizeIcon(new ImageIcon(iconPath + "cloud_link_view.png"), 16, 16));
        jLogo.setIcon(Utils.resizeIcon(new ImageIcon(iconPath + "ac_logo.png"), 28, 28));
        iconUpdatesAvailable.setIcon(Utils.resizeIcon(new ImageIcon(iconPath + "attention.png"), 28, 28));
        iconUpdatesAvailable.setVisible(false);
        iconUpdatesAvailable.setToolTipText("New updates are available!");
        jListArmy.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        jTFHeader.setFont(new Font(Font.MONOSPACED, Font.BOLD, 12));
        jTFHeader.setHighlighter(null);
        
        CreateWindow.addHoverToButton(jButton1);
        CreateWindow.addHoverToButton(jButton2);
        CreateWindow.addHoverToButton(jBtnUpdates);
        CreateWindow.addHoverToButton(jButton3);
        
        jCBSystem.removeAllItems();
        jCBSystem.addItem("All gamesystems");
        
        for (int i = 0; i < armies.size(); i++) {
            if (((DefaultComboBoxModel) jCBSystem.getModel()).getIndexOf(armies.get(i).gameSystem) == -1) {
                jCBSystem.addItem(armies.get(i).gameSystem);
            }
        }
        
        jListArmy.setCellRenderer(new DefaultListCellRenderer() {
            /**
             * Builds a list cell with the army icon and selected-state styling.
             *
             * @param list list requesting a renderer component
             * @param value displayed army row
             * @param index row index
             * @param isSelected whether the row is selected
             * @param cellHasFocus whether the row has keyboard focus
             * @return configured renderer label for the row
             */
            @Override
            public Component getListCellRendererComponent(JList list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                // Get the renderer component from parent class
                JLabel label;
                label = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);

                // Get icon to use for the list item value
                String armyName = ((String) value).substring(0, 20).trim();
                String armyIcon = getArmIcon(armyName);
                //Set icon to local file if no icon is defined in XML
                if (armyIcon.trim().isEmpty()) {
                    try {
                        Icon icon = Utils.resizeIcon(new ImageIcon(iconPath + "logo_empty.png"), 24, 24);
                        // Set icon to display for value
                        label.setIcon(icon);
                    } catch (Exception e) {
                    }
                } else {
                    Icon icon = Utils.resizeIcon(new ImageIcon(Base64.getDecoder().decode(armyIcon)), 24, 24);
                    // Set icon to display for value
                    label.setIcon(icon);
                }
                
                if (isSelected) {
                    label.setBackground(Color.lightGray);
                }
                
                return label;
            }
        });
        
        final JPopupMenu popupMenu = new JPopupMenu();
        JMenuItem jmiInfo = new JMenuItem("Info");
        jmiInfo.setIcon(new ImageIcon(iconPath + "create-chart.png"));
        jmiInfo.addActionListener((ActionEvent e) -> {
            String datafile = (String) xmlHash.get(getSearchValue((String) jListArmy.getSelectedValue()));
            XMLDatabase xml = new XMLDatabase(directory, datafile, true);
            String armyName = xml.getArmyName();
            String armyVersion = xml.getArmyVersion();
            String armyDescription = xml.getArmyDescription();
            String lrbVersion = xml.getLrbVersion();
            String language = xml.getLanguage();
            String gameSystem = xml.getGameSystem();
            int units = 0;
            for (int i = 0; i < xml.categoryDescription.categoryInfo.size(); i++) {
                units += xml.getTypeUnits(xml.categoryDescription.categoryInfo.get(i).categoryName).size();
            }
            int items = xml.getItems().size();
            int cntRules = xml.getRulesAll().size();
            
            xml.makeReadyForGC();
            
            StringBuilder sb = new StringBuilder();
            sb.append("<html>");
            sb.append("<b>Gamesystem:</b> <i>").append(gameSystem).append("</i><br><br>");
            sb.append("<b>Armyname:</b> <i>").append(armyName).append("</i><br>");
            sb.append("<b>Description:</b> <i>").append(armyDescription).append("</i><br><br>");
            sb.append("<b>Datafile version:</b> <i>").append(armyVersion).append("</i><br>");
            sb.append("<b>LRB version:</b> <i>").append(lrbVersion).append("</i><br>");
            sb.append("<b>Language:</b> <i>").append(language).append("</i><br><br>");
            sb.append("<b>Unit count:</b> <i>").append(units).append("</i><br>");
            sb.append("<b>Item description count:</b> <i>").append(items).append("</i><br>");
            sb.append("<b>Datafile based rules:</b> <i>").append(cntRules).append("</i><br><br>");
            sb.append("<b>Filename:</b> <i>").append(datafile).append(".xml</i><br>");
            sb.append("</html>");
            
            JLabel label = (JLabel) jListArmy.getCellRenderer().getListCellRendererComponent(jListArmy, jListArmy.getSelectedValue(), jListArmy.getSelectedIndex(), true, false);
            JOptionPane.showMessageDialog(null, sb.toString(), "Information about '" + armyName + "'", JOptionPane.INFORMATION_MESSAGE, label.getIcon());
        });
        
        popupMenu.add(jmiInfo);
        
        popupMenu.add(new JPopupMenu.Separator());
        JMenuItem jmiDC = new JMenuItem("Start DataCreator");
        jmiDC.setToolTipText("Create or edit datafiles");
        jmiDC.setIcon(Utils.resizeIcon(new ImageIcon(iconPath + "comment.png"), 16, 16));
        jmiDC.addActionListener((ActionEvent e) -> {
            startDataCreator();
        });
        popupMenu.add(jmiDC);
        
        popupMenu.add(new JPopupMenu.Separator());
        JMenuItem jmiLoad = new JMenuItem("Load");
        jmiLoad.setIcon(new ImageIcon(iconPath + "application-go.png"));
        jmiLoad.addActionListener((ActionEvent e) -> {
            jButton1.doClick();
        });
        popupMenu.add(jmiLoad);
        
        popupMenu.add(new JPopupMenu.Separator());
        JMenuItem jmiClose = new JMenuItem("Close");
        jmiClose.setIcon(new ImageIcon(iconPath + "application-exit.png"));
        jmiClose.addActionListener((ActionEvent e) -> {
            jButton2.doClick();
        });
        popupMenu.add(jmiClose);
        
        jListArmy.addMouseListener(new MouseAdapter() {
            /**
             * Selects rows on right-click, opens the context menu, and accepts a
             * left-button double-click as the load action.
             *
             * @param me mouse event on the army list
             */
            @Override
            public void mouseClicked(MouseEvent me) {
                //select list element also with right click
                if (SwingUtilities.isRightMouseButton(me)) {
                    int rowNumber = jListArmy.locationToIndex(jListArmy.getMousePosition());
                    DefaultListSelectionModel lsm = (DefaultListSelectionModel) jListArmy.getSelectionModel();
                    lsm.setSelectionInterval(rowNumber, rowNumber);
                }
                if (SwingUtilities.isRightMouseButton(me) // if right mouse button clicked
                        && !jListArmy.isSelectionEmpty() // and list selection is not empty
                        && jListArmy.locationToIndex(me.getPoint()) // and clicked point is
                        == jListArmy.getSelectedIndex()) {       //   inside selected item bounds
                    popupMenu.show(jListArmy, me.getX(), me.getY());
                }
                //JList list = (JList) me.getSource();
                //load army at double click of left mouse button
                if (me.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(me)) {
                    // Double-click detected
                    jButton1.doClick();
                }
            }
        });
        
        jScrollPane1.getVerticalScrollBar().setUnitIncrement(5);
        
        if (getVersion() < 1.8) {
            StringBuilder sb = new StringBuilder();
            sb.append("You have installed Java ").append(getVersion()).append(".\n");
            sb.append("Recommended is a Java version 1.8 or greater!\n\n");
            sb.append("Be aware that not all parts of ArmyCreator might work with your Java version!\n");
            sb.append("For example \"automatic checks\" are known to have problems with java less than 1.8.\n");
            sb.append("\n");
            sb.append("We would recommend that you upgrade your Java installation.\n");
            sb.append("Java can be downloaded at http://java.sun.com.");
            JOptionPane.showMessageDialog(null, sb.toString(), "Warning about your Java version", JOptionPane.WARNING_MESSAGE);
        }
        
        String lastGameSystem = "";
        try {
            lastGameSystem = loadSettings(mainDirectory).get("selectedGameSystem").toString();
        } catch (Exception e) {
        }
        
        if (lastGameSystem != null && !lastGameSystem.isEmpty()) {
            jCBSystem.setSelectedItem(lastGameSystem);
        }
        String lastDatafile = getLastDatafile();
        if (lastDatafile == null) {
            lastDatafile = "";
        }
        if (!lastDatafile.isEmpty()) {
            for (int i = 0; i < jListArmy.getModel().getSize(); i++) {
                String line = String.valueOf(jListArmy.getModel().getElementAt(i));
                if (line.contains(lastDatafile)) {
                    if (i < jListArmy.getModel().getSize() - 1) {
                        jListArmy.setSelectedValue(jListArmy.getModel().getElementAt(i + 1), true);
                        jListArmy.setSelectedIndex(i);
                    } else {
                        jListArmy.setSelectedValue(jListArmy.getModel().getElementAt(i), true);
                    }
                }
            }
        }
        
        jLBUpdate.setVisible(false);
        iconUpdatesAvailable.setVisible(false);
        
        this.toFront();
    }
    
    /**
     * Looks up the icon encoded for the army whose name begins with the supplied text.
     *
     * @param armyName army name or identifying prefix
     * @return the army's encoded icon, or an empty string when no icon is found
     */
    public String getArmIcon(String armyName) {
        String result = "";
        for (int i = 0; i < armies.size(); i++) {
            if (armies.get(i).armyName.trim().toLowerCase().startsWith(armyName.trim().toLowerCase())) {
                result = armies.get(i).armyIcon;
                break;
            }
        }
        return result;
    }
    
    /**
     * Loads selection settings from the application's configuration file.
     *
     * @param mainDirectory directory containing {@code config.properties}
     * @return loaded settings, with the all-gamesystems default if loading fails
     */
    public Properties loadSettings(String mainDirectory) {
        Properties prop = new Properties();
        try {
            InputStream is = new FileInputStream(mainDirectory + "config.properties");
            prop.load(is);
            is.close();
        } catch (Exception e) {
            prop.setProperty("selectedGameSystem", "All gamesystems");
        }
        
        return prop;
    }
    
    /** Persists the currently selected game system to the application settings. */
    private void saveSettings() {
        Properties prop = loadSettings(mainDirectory);
        prop.setProperty("selectedGameSystem", jCBSystem.getSelectedItem().toString().trim());
        OutputStream output = null;
        try {
            output = new FileOutputStream(mainDirectory + "config.properties");
            prop.store(output, null);
            output.close();
        } catch (Exception e) {
        }
    }
    
    /**
     * Checks whether a newer server datafile or a package-listed file is available.
     *
     * @param serverFiles datafile versions reported by the server
     * @param localFiles datafiles installed locally
     * @param checkInet connection helper used to retrieve package files
     * @return {@code true} if an update or additional datafile is available
     */
    public boolean checkServerLocalDatafileVersion(List<DataFilesInfo> serverFiles, List<DataFilesInfo> localFiles, CheckInetConnection checkInet) {
        boolean result = false;
        List<String> dfpList = new ArrayList<>();
        for (int l = 0; l < localFiles.size(); l++) {
            if (!dfpList.contains(localFiles.get(l).dfpURL.trim()) && !localFiles.get(l).dfpURL.isEmpty() && !localFiles.get(l).dfpURL.trim().startsWith("#")) {
                dfpList.add(localFiles.get(l).dfpURL.trim());
            }
            if (localFiles.get(l).updateURL.trim().isEmpty()) {
                for (int s = 0; s < serverFiles.size(); s++) {
                    if (serverFiles.get(s).filename.equals(localFiles.get(l).filename)
                            && Double.parseDouble(serverFiles.get(s).version) > Double.parseDouble(localFiles.get(l).version)) {
                        result = true;
                    }
                }
            } else {
                DataFilesInfo local = localFiles.get(l);
                if (checkInet.useProxy) {
                    System.setProperty("http.proxyHost", checkInet.httpProxyHost);
                    System.setProperty("http.proxyPort", checkInet.httpProxyPort);
                    System.setProperty("https.proxyHost", checkInet.httpProxyHost);
                    System.setProperty("https.proxyPort", checkInet.httpProxyPort);
                } else {
                    System.clearProperty("http.proxyHost");
                    System.clearProperty("http.proxyPort");
                    System.clearProperty("https.proxyHost");
                    System.clearProperty("https.proxyPort");
                }
                
                try {
                    StringBuilder xmlData = new StringBuilder();
                    URL url = URI.create(local.updateURL).toURL();
                    HttpURLConnection urlConnection = (HttpURLConnection) url.openConnection();
                    urlConnection.setRequestProperty("Range", "bytes=0-" + (2048 - 1));
                    urlConnection.connect();
                    
                    InputStream inputStream = urlConnection.getInputStream();
                    int chr = 1;
                    while (chr != -1) {
                        chr = inputStream.read();
                        if (chr != -1) {
                            xmlData.append((char) chr);
                        }
                    }
                    
                    if (!xmlData.toString().isEmpty()) {
                        String version = extractXmlTag(xmlData.toString(), "version");
                        if (Double.parseDouble(version) > Double.parseDouble(local.version)) {
                            result = true;
                        }
                    }
                    
                } catch (Exception e) {
                }
                
                if (checkInet.useProxy) {
                    System.clearProperty("http.proxyHost");
                    System.clearProperty("http.proxyPort");
                    System.clearProperty("https.proxyHost");
                    System.clearProperty("https.proxyPort");
                }
                
            }
        }
        
        for (int d = 0; d < dfpList.size(); d++) {
            byte[] datafilePackageFile = null;
            datafilePackageFile = checkInet.getHttpFile(dfpList.get(d));
            String dataFilePackage = new String(datafilePackageFile);
            String[] files = dataFilePackage.split("\n");
            for (int f = 0; f < files.length; f++) {
                try {
                    String fileName = Paths.get(new URI(files[f]).getPath()).getFileName().toString().trim();
                    boolean newFile = true;
                    for (int t = 0; t < localFiles.size(); t++) {
                        String datafileName = localFiles.get(t).filename.trim();
                        if (datafileName.equals(fileName)) {
                            newFile = false;
                        }
                    }
                    if (newFile) {
                        result = true;
                        break;
                    }
                    
                } catch (Exception ex) {
                }
            }
        }
        
        return result;
    }
    
    /**
     * Chooses the configured HTTPS or HTTP update-server address.
     *
     * @return configured update-server base address
     */
    private String getWebserverAddress() {
        if (Boolean.valueOf(Utils.getProperty(Utils.getCloudProperties(), "false", "useHTTPS"))) {
            return GetUpdates.WEBSERVER_ADRESS_HTTPS;
        } else {
            return GetUpdates.WEBSERVER_ADRESS;
        }
    }
    
    /** Checks asynchronously for application and datafile updates and updates the dialog indicators. */
    public void checkVersion() {
        new SwingWorker<Boolean, Void>() {
            /**
             * Queries the update server and compares its versions with local files.
             *
             * @return whether any application or datafile update is available
             */
            @Override
            protected Boolean doInBackground() {
                CheckInetConnection checkInet = new CheckInetConnection();
                String serverAddress = getWebserverAddress();
                if (!checkInet.isInetAvailable(serverAddress)) {
                    return false;
                }

                boolean updateAvailable = checkInet.isNewerACVersionAvaiable(serverAddress);
                List<DataFilesInfo> serverFiles = checkInet.getServerDatafileInfos(serverAddress);
                List<DataFilesInfo> localFiles = checkInet.getLocalDatafileInfos(directory);
                return updateAvailable || checkServerLocalDatafileVersion(serverFiles, localFiles, checkInet);
            }

            /** Reflects the completed background update check in the dialog controls. */
            @Override
            protected void done() {
                try {
                    boolean updateAvailable = get();
                    jLBUpdate.setVisible(updateAvailable);
                    iconUpdatesAvailable.setVisible(updateAvailable);
                    jBtnUpdates.setText(updateAvailable
                            ? "<html><font color=red><b>Updates</b></font></html>"
                            : "Updates");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    Utils.logException(true, e);
                } catch (java.util.concurrent.ExecutionException e) {
                    Utils.logException(true, e);
                }
            }
        }.execute();
    }
    
    /**
     * Reads the previously selected datafile name from the application settings.
     *
     * @return saved datafile name, or an empty string when it is unavailable
     */
    private String getLastDatafile() {
        
        Properties prop = new Properties();
        InputStream input = null;
        String lastDatafile = "";
        
        try {
            input = new FileInputStream(mainDirectory + "config.properties");

            // load a properties file
            prop.load(input);
            
            lastDatafile = prop.getProperty("dataFile");
            
        } catch (IOException ex) {
        } finally {
            if (input != null) {
                try {
                    input.close();
                } catch (IOException e) {
                }
            }
        }
        
        return lastDatafile;
    }
    
    /** Launches the separate DataCreator process for the currently selected army. */
    private void startDataCreator() {
        try {
            String selectedArmy = (String) xmlHash.get(getSearchValue((String) jListArmy.getSelectedValue())) + ".xml";
            
            Process proc = Runtime.getRuntime().exec("java -jar DataCreator.jar " + selectedArmy);
            //InputStream in = proc.getInputStream();
            //InputStream err = proc.getErrorStream();
        } catch (IOException e) {
        }
    }
    
    /**
     * Returns the Java specification version as a number for the compatibility check.
     *
     * @return Java specification version
     */
    private double getVersion() {
        String version = System.getProperty("java.specification.version");
        double javaVersion = Double.parseDouble(version);
        
        return javaVersion;
    }
    
    /**
     * Returns the complete Java runtime version string.
     *
     * @return Java runtime version
     */
    private String getJavaRuntime() {
        String version = System.getProperty("java.runtime.version");
        return version;
    }
    
    /**
     * Sets this dialog's icon and attempts to apply the same image to the macOS dock.
     *
     * @param icon image to use for the dialog and dock
     */
    public void setIcon(Image icon) {
        this.setIconImage(icon);
        try {
            Class util = Class.forName("com.apple.eawt.Application");
            Method getApplication = util.getMethod("getApplication", new Class[0]);
            Object application = getApplication.invoke(util);
            Class params[] = new Class[1];
            params[0] = Image.class;
            Method setDockIconImage = util.getMethod("setDockIconImage", params);
            setDockIconImage.invoke(application, icon);
        } catch (ClassNotFoundException | NoSuchMethodException | SecurityException | IllegalAccessException | IllegalArgumentException | InvocationTargetException e) {
        }
    }
    
    /**
     * Extracts and trims the text between the first matching pair of simple XML tags.
     *
     * @param xml XML text to search
     * @param tag tag name without angle brackets
     * @return enclosed text, or an empty string if no complete value is present
     */
    public static String extractXmlTag(String xml, String tag) {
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
     * Reads the army name, game system, language, rulebook version, and icon from a datafile.
     *
     * @param fileName path to the army XML file
     * @return metadata extracted from the file (empty fields if it cannot be read)
     */
    private Armies readArmy(String fileName) {
        Armies army = new Armies();
        
        try {
            String content = new String(Files.readAllBytes(new File(fileName).toPath()));
            String armyString = extractXmlTag(content, "army");
            String armyName = extractXmlTag(armyString, "name");
            String gameSystem = extractXmlTag(armyString, "gamesystem");
            String language = extractXmlTag(armyString, "language");
            String lrbversion = extractXmlTag(armyString, "lrbversion");
            String armyIcon = extractXmlTag(armyString, "armyicon");
            
            army.armyName = armyName;
            army.gameSystem = gameSystem;
            army.language = language;
            army.lrb = lrbversion;
            army.armyIcon = armyIcon;
        } catch (IOException ex) {
        }
        
        return army;
    }
    
    /**
     * Scans the data directory, loading army metadata and rebuilding the search index.
     *
     * @return loaded army metadata
     */
    private List<Armies> loadArmies() {
        armies.clear();
        File folder = new File(directory);
        File[] listOfFiles = folder.listFiles();
        xmlHash.clear();
        
        for (File listOfFile : listOfFiles) {
            if (listOfFile.isFile()) {
                String fileName = listOfFile.getName();
                String fileNameLowerCase = fileName.toLowerCase();
                if (fileNameLowerCase.endsWith(".xml") && !fileNameLowerCase.contains("_general_")) {
                    String name = Utils.fastReplace(fileNameLowerCase, ".xml", "");
                    Armies army = readArmy(directory + fileName);
                    if (!army.armyName.isEmpty()) {
                        armies.add(army);
                        String searchLine = army.armyName + army.lrb + army.language;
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

        //System.gc();
        return armies;
    }
    
    /**
     * Rebuilds the visible army list using the supplied metadata filters.
     *
     * @param filterArmyName required army-name fragment, or empty for all names
     * @param filterLrb rulebook version filter, or empty for any version
     * @param filterLanguage language filter, or empty for any language
     * @param filterGameSystem game-system filter, or empty for all systems
     */
    private void loadDatafiles(String filterArmyName, String filterLrb, String filterLanguage, String filterGameSystem) {
        if (armies.isEmpty()) {
            loadArmies();
        }
        DefaultListModel dlm = new DefaultListModel();
        jListArmy.setModel(dlm);
        ((DefaultListModel) jListArmy.getModel()).removeAllElements();
        gameSystems.clear();
        
        for (int i = 0; i < armies.size(); i++) {
            Armies army = armies.get(i);
            Boolean addToList = false;
            if (filterArmyName.isEmpty() && filterLrb.isEmpty() && filterLanguage.isEmpty() && filterGameSystem.isEmpty()) {
                addToList = true;
            }
            
            if ((!filterArmyName.isEmpty() && army.armyName.contains(filterArmyName))
                    || (!filterLrb.isEmpty() && army.lrb.contains(filterLrb))
                    || (!filterLanguage.isEmpty() && army.language.contains(filterLanguage))
                    || (!filterGameSystem.isEmpty() && army.gameSystem.contains(filterGameSystem))) {
                addToList = true;
            }
            
            String armyName = String.format("%-28s  %-5s %-4s", army.armyName, army.lrb, army.language);
            if (addToList) {
                ((DefaultListModel) jListArmy.getModel()).addElement(armyName);
                gameSystems.put(armyName, army.gameSystem);
            }
            
        }
        
        ListModel model = jListArmy.getModel();
        String[] strings = new String[model.getSize()];
        for (int i = 0; i < strings.length; i++) {
            strings[i] = model.getElementAt(i).toString();
        }
        Arrays.sort(strings);
        
        jListArmy.setListData(strings);
        
        jTFHeader.setText(HEADER);
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jPanel1 =         new javax.swing.JPanel() {
            @Override
            protected void paintComponent(Graphics grphcs) {
                super.paintComponent(grphcs);
                CreateWindow.doBackground(grphcs, getWidth(), getHeight());
            }
        };
        jScrollPane1 = new javax.swing.JScrollPane();
        jListArmy = new javax.swing.JList();
        jButton1 = new javax.swing.JButton();
        jButton2 = new javax.swing.JButton();
        jButton3 = new javax.swing.JButton();
        jBtnUpdates = new javax.swing.JButton();
        jLbVersion = new javax.swing.JLabel();
        jTFHeader = new javax.swing.JTextField();
        jLBUpdate = new javax.swing.JLabel();
        jCBSystem = new javax.swing.JComboBox<>();
        jLogo = new javax.swing.JLabel();
        iconUpdatesAvailable = new javax.swing.JLabel();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Army Selection");
        setModalityType(java.awt.Dialog.ModalityType.APPLICATION_MODAL);

        jListArmy.setBackground(new java.awt.Color(245, 245, 245));
        jListArmy.setModel(new DefaultListModel());
        jListArmy.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        jScrollPane1.setViewportView(jListArmy);

        jButton1.setBackground(new java.awt.Color(204, 255, 204));
        jButton1.setText("Load");
        jButton1.setToolTipText("Load selected datafile");
        jButton1.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jButton1ActionPerformed(evt);
            }
        });

        jButton2.setBackground(new java.awt.Color(252, 138, 161));
        jButton2.setText("Close");
        jButton2.setToolTipText("Close");
        jButton2.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jButton2ActionPerformed(evt);
            }
        });

        jButton3.setText("Info");
        jButton3.setToolTipText("About ArmyCreator");
        jButton3.setMaximumSize(new java.awt.Dimension(75, 28));
        jButton3.setMinimumSize(new java.awt.Dimension(75, 28));
        jButton3.setPreferredSize(new java.awt.Dimension(75, 28));
        jButton3.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jButton3ActionPerformed(evt);
            }
        });

        jBtnUpdates.setText("Updates");
        jBtnUpdates.setToolTipText("Updates and add new datafiles");
        jBtnUpdates.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnUpdatesActionPerformed(evt);
            }
        });

        jLbVersion.setFont(new java.awt.Font("sansserif", 0, 10)); // NOI18N
        jLbVersion.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        jLbVersion.setText("ArmyCreator vX.XX");
        jLbVersion.setHorizontalTextPosition(javax.swing.SwingConstants.RIGHT);

        jTFHeader.setEditable(false);
        jTFHeader.setBackground(new java.awt.Color(255, 255, 204));
        jTFHeader.setFont(new java.awt.Font("sansserif", 1, 12)); // NOI18N
        jTFHeader.setText("Header");
        jTFHeader.setFocusable(false);

        jLBUpdate.setFont(new java.awt.Font("sansserif", 1, 10)); // NOI18N
        jLBUpdate.setForeground(new java.awt.Color(255, 0, 0));
        jLBUpdate.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        jLBUpdate.setText("New AC and/or datafile update available!");
        jLBUpdate.setHorizontalTextPosition(javax.swing.SwingConstants.RIGHT);
        jLBUpdate.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLBUpdateMouseClicked(evt);
            }
        });

        jCBSystem.setToolTipText("Select game system");
        jCBSystem.addItemListener(new java.awt.event.ItemListener() {
            public void itemStateChanged(java.awt.event.ItemEvent evt) {
                jCBSystemItemStateChanged(evt);
            }
        });

        jLogo.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);

        iconUpdatesAvailable.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jCBSystem, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jTFHeader)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel1Layout.createSequentialGroup()
                        .addComponent(jLBUpdate)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(jLbVersion))
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(iconUpdatesAvailable, javax.swing.GroupLayout.PREFERRED_SIZE, 85, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jBtnUpdates, javax.swing.GroupLayout.PREFERRED_SIZE, 110, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jButton3, javax.swing.GroupLayout.PREFERRED_SIZE, 110, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 348, Short.MAX_VALUE)
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addComponent(jButton1, javax.swing.GroupLayout.PREFERRED_SIZE, 125, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jLogo, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jButton2, javax.swing.GroupLayout.PREFERRED_SIZE, 125, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap())
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(iconUpdatesAvailable, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(jButton3, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(jBtnUpdates, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jTFHeader, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 354, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jCBSystem, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(jButton1)
                        .addComponent(jButton2))
                    .addComponent(jLogo, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLbVersion, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jLBUpdate, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addGap(0, 0, 0))
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(0, 0, 0)
                .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(0, 0, 0))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jPanel1, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    /**
     * Removes spaces from a displayed army row to produce its XML lookup key.
     *
     * @param txt displayed army row
     * @return normalized lookup key
     */
    private String getSearchValue(String txt) {
        String selected = txt;
        selected = Utils.fastReplace(selected, " ", "");
        
        return selected;
    }

    private void jButton1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton1ActionPerformed
        saveSettings();
        if (jListArmy.getSelectedIndex() > -1) {
            try {
                String selected = getSearchValue((String) jListArmy.getSelectedValue());
                result = (String) xmlHash.get(selected);
                this.dispose();
            } catch (Exception e) {
            }
        }
    }//GEN-LAST:event_jButton1ActionPerformed

    private void jButton2ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton2ActionPerformed
        saveSettings();
        result = "";
        this.dispose();
        //System.exit(0);
    }//GEN-LAST:event_jButton2ActionPerformed

    private void jButton3ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton3ActionPerformed
        ovaron.ui.AboutForm ab = new ovaron.ui.AboutForm(null, true);
        ab.setVisible(true);
    }//GEN-LAST:event_jButton3ActionPerformed

    private void jBtnUpdatesActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnUpdatesActionPerformed
        GetUpdates updates = new GetUpdates(null, true);
        updates.setVisible(true);
        boolean updatesDone = updates.updateDone;
        if (updatesDone) {
            if (CheckInetConnection.shouldVersionBeChecked(ArmyCreator.mainDirectory)) {
                checkVersion();
            }
        }
        
        updates.dispose();
        if (updatesDone) {
            loadArmies();
            
            jCBSystem.removeAllItems();
            jCBSystem.addItem("All gamesystems");
            
            for (int i = 0; i < armies.size(); i++) {
                if (((DefaultComboBoxModel) jCBSystem.getModel()).getIndexOf(armies.get(i).gameSystem) == -1) {
                    jCBSystem.addItem(armies.get(i).gameSystem);
                }
            }
            
            String gameSystem = jCBSystem.getSelectedItem().toString();
            if (gameSystem.equals("All gamesystems")) {
                loadDatafiles("", "", "", "");
            } else {
                loadDatafiles("", "", "", jCBSystem.getSelectedItem().toString());
            }
        }
    }//GEN-LAST:event_jBtnUpdatesActionPerformed

    private void jLBUpdateMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLBUpdateMouseClicked
        jBtnUpdates.doClick();
    }//GEN-LAST:event_jLBUpdateMouseClicked

    private void jCBSystemItemStateChanged(java.awt.event.ItemEvent evt) {//GEN-FIRST:event_jCBSystemItemStateChanged
        if (evt.getStateChange() == ItemEvent.SELECTED) {
            if (evt.getItem().toString().equals("All gamesystems")) {
                loadDatafiles("", "", "", "");
            } else {
                loadDatafiles("", "", "", evt.getItem().toString());
            }
        }
    }//GEN-LAST:event_jCBSystemItemStateChanged

    /**
     * Opens the selection dialog and starts the desktop application workflow.
     *
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        //<editor-fold defaultstate="collapsed" desc=" Look and feel setting code (optional) ">
        /* If Nimbus (introduced in Java SE 6) is not available, stay with the default look and feel.
         * For details see http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.html 
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ClassNotFoundException | InstantiationException | IllegalAccessException | javax.swing.UnsupportedLookAndFeelException ex) {
            java.util.logging.Logger.getLogger(ArmySelection.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

        //</editor-fold>

        /* Create and display the dialog */
        java.awt.EventQueue.invokeLater(() -> {
            ArmySelection dialog = new ArmySelection(new javax.swing.JFrame(), true);
            dialog.addWindowListener(new java.awt.event.WindowAdapter() {
                /**
                 * Exits the standalone dialog application when the window closes.
                 *
                 * @param e window-closing event
                 */
                @Override
                public void windowClosing(java.awt.event.WindowEvent e) {
                    System.exit(0);
                }
            });
            dialog.setVisible(true);
        });
    }


    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JLabel iconUpdatesAvailable;
    private javax.swing.JButton jBtnUpdates;
    private javax.swing.JButton jButton1;
    private javax.swing.JButton jButton2;
    private javax.swing.JButton jButton3;
    private javax.swing.JComboBox<String> jCBSystem;
    private javax.swing.JLabel jLBUpdate;
    private javax.swing.JLabel jLbVersion;
    private javax.swing.JList jListArmy;
    private javax.swing.JLabel jLogo;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JTextField jTFHeader;
    // End of variables declaration//GEN-END:variables
}
