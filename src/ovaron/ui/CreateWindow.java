package ovaron.ui;

import ovaron.ArmyCreator;
import ovaron.ArmySelection;
import ovaron.GetUpdates;
import ovaron.roster.HTMLRoster;
import ovaron.update.CheckInetConnection;
import ovaron.cloud.CreatorCloudDownload;
import ovaron.cloud.CreatorCloudMessages;
import ovaron.cloud.CreatorCloudUpload;
import ovaron.rules.LiveCheckRules;
import ovaron.roster.PDFRoster;
import ovaron.roster.RosterChecks;
import ovaron.model.RosterData;
import ovaron.model.Row;
import ovaron.model.Rule;
import ovaron.cloud.SaveCloudUserData;
import ovaron.util.Utils;
import ovaron.roster.ValidationIssue;
import ovaron.roster.ValidationResult;
import ovaron.model.XMLDatabase;

import ovaron.roster.RosterCostDisplay;
import ovaron.roster.RosterTableFormat;
import ovaron.ui.RosterToolTipTable;
import ovaron.ui.RosterToolTipTable.RosterTooltipController;
import java.awt.AlphaComposite;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Frame;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.HeadlessException;
import java.awt.Image;
import java.awt.MenuItem;
import java.awt.MultipleGradientPaint.CycleMethod;
import java.awt.Point;
import java.awt.PopupMenu;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.SystemTray;
import java.awt.Toolkit;
import java.awt.TrayIcon;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ItemEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.awt.image.FilteredImageSource;
import java.awt.image.ImageFilter;
import java.awt.image.ImageProducer;
import java.awt.image.RGBImageFilter;
import java.awt.image.WritableRaster;
import java.io.BufferedWriter;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.ParseException;
import java.text.ParsePosition;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Hashtable;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.Vector;
import java.util.concurrent.ExecutionException;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import javax.swing.ActionMap;
import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.InputMap;
import javax.swing.JButton;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JSeparator;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.ListCellRenderer;
import javax.swing.ListSelectionModel;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.SpinnerNumberModel;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.event.PopupMenuEvent;
import javax.swing.event.PopupMenuListener;
import javax.swing.event.TableModelEvent;
import javax.swing.event.TableModelListener;
import javax.swing.filechooser.FileFilter;
import javax.swing.text.DefaultFormatterFactory;
import javax.swing.text.NumberFormatter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumnModel;
import javax.swing.table.TableModel;
import org.apache.commons.lang3.StringUtils;
import static ovaron.roster.RosterChecks.optionsToList;

/**
 * Main roster editor window.
 *
 * <p>The window loads army definitions through
 * {@link ovaron.model.XMLDatabase}, maintains roster rows in
 * {@link ovaron.model.RosterData}, and delegates shared parsing, validation,
 * cost and export work to {@link ovaron.roster}. Cloud and update actions are
 * delegated to their respective packages. Changes to RST serialization or
 * generated HTML must preserve the formats consumed by existing CreatorCloud
 * and server clients.</p>
 *
 * @author Stefan.Dietzel
 */
public class CreateWindow extends javax.swing.JFrame {

    XMLDatabase xml;
    static final String COPYRIGHT = "";
    //static final String SERVER_HTTPS = "https://localhost/armycreator/upload/";
    //static final String SERVER_HTTP = "http://localhost/armycreator/upload/";
    static final String SERVER_HTTPS = "https://cloud.armycreator.de/";
    static final String SERVER_HTTP = "http://cloud.armycreator.de/";

    public int result = 0;

    //Colors for unit jtable
    static final Color COLOR_ROW_1 = new Color(204, 255, 204);
    static final Color COLOR_ROW_2 = new Color(255, 255, 204);
    static final Color COLOR_ROW_SELECTED = new Color(80, 143, 244);

    //Initial window size
    static final int WINDOW_WIDTH = 1048;
    static final int WINDOW_HEIGHT = 750;

    private int roosterTableMinWidth = 60;

    private boolean rosterChanged = false;
    private boolean checksEnabled = true;
    public boolean logErrors = false;

    String iconPath = Utils.getIconDirectory();

    String mainDirectory = Utils.getMainDirectory();
    String lastLoadSaveDirectory = "./";

    private boolean rosterTableTooptip = true;
    private RosterTooltipController rosterTooltipController;
    private FrmPopUpInfo warningPopup;
    private boolean rosterTableComments = false;
    private int roosterColumnCommentsMinWidth = 0;
    private int roosterColumnCommentsMaxWidth = 0;
    private int roosterColumnCommentsPrefferedWidth = 0;

    public String errorText = "";
    public String lastOpenedFile = "";

    private boolean runListener = false;
    private Timer tableResizeTimer;

    static final String HTML_HEADER = "<html><head><style>tr, th, td{border: 1px solid orange;}</style></head>";

    private Map<String, String> htmlItemDesc = new HashMap<>();
    private CreatorCloudMessages ccm = new CreatorCloudMessages();
    private JFrame frame = this;

    private boolean select_default_options = true;

    TrayIcon trayIcon;

    public double maxRosterPoints = 0.0;

    /**
     * Selects the configured HTTP or HTTPS CreatorCloud endpoint.
     * @param useHttps whether to select the HTTPS endpoint
     * @return the endpoint URL selected for the requested transport security
     */
    public static final String getCloudServer(boolean useHttps) {
        if (useHttps) {
            return SERVER_HTTPS;
        } else {
            return SERVER_HTTP;
        }
    }

    /**
     * Loads the selected army datafile and initializes the roster editor.
     * @param datafile army datafile name without its extension
     */
    public CreateWindow(String datafile) {
        //Show loading/wait screen
        final JDialog loading = new JDialog(this);
        JPanel p1 = new JPanel(new BorderLayout());
        Icon icon = new ImageIcon(iconPath + "wait.gif");
        JLabel label = new JLabel(icon);
        p1.add(label, BorderLayout.CENTER);

        loading.setName("");
        loading.setUndecorated(true);
        loading.getContentPane().add(p1);
        loading.pack();
        loading.setLocationRelativeTo(this);
        loading.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
        loading.setModal(true);
        try {
            label.setOpaque(true);
            p1.setOpaque(true);
            loading.setOpacity(new Float("0.7"));
        } catch (Exception e) {
            Utils.logException(logErrors, e);
        }
        if (!(new File(Utils.getDataDirectory() + datafile + ".xml")).exists()) {
            loading.dispose();
            JOptionPane.showMessageDialog(frame, Utils.getDataDirectory() + datafile + ".xml not found!", "Dialog", JOptionPane.ERROR_MESSAGE);
            System.exit(0);
        }

        SwingWorker<XMLDatabase, Void> databaseLoader = new SwingWorker<XMLDatabase, Void>() {
            /**
             * Loads the army XML database away from the Swing event thread.
             * @return the parsed army XML database
             */
            @Override
            protected XMLDatabase doInBackground() {
                return new XMLDatabase(Utils.getDataDirectory(), datafile, true);
            }

            /**
             * Installs the XML database loaded by the background worker and handles load failures.
             */
            @Override
            protected void done() {
                try {
                    xml = get();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    Utils.logException(logErrors, e);
                    JOptionPane.showMessageDialog(CreateWindow.this, e.getMessage(), "Unable to load army", JOptionPane.ERROR_MESSAGE);
                    System.exit(1);
                } catch (ExecutionException e) {
                    Utils.logException(logErrors, e);
                    Throwable cause = e.getCause();
                    String message = cause == null ? e.getMessage() : cause.getMessage();
                    JOptionPane.showMessageDialog(CreateWindow.this, message, "Unable to load army", JOptionPane.ERROR_MESSAGE);
                    System.exit(1);
                } finally {
                    loading.dispose();
                }
            }
        };
        databaseLoader.execute();
        loading.setVisible(true);

        ArmyCreator.setUI();
        this.setTitle("ArmyCreator v" + Utils.getDisplayVersion() + " " + COPYRIGHT);

        initComponents();
        rosterTooltipController = new RosterTooltipController(
                tableRooster,
                this,
                () -> rosterTableTooptip,
                this::getRosterTooltipText);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        configureKeyboardAccess();
        tableResizeTimer = new Timer(150, e -> {
            resizeColumnWidth(tableRooster, roosterTableMinWidth, true);
            updateRowHeights();
        });
        tableResizeTimer.setRepeats(false);

        Rectangle usableBounds = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int initialWidth = Math.min(WINDOW_WIDTH, usableBounds.width);
        int initialHeight = Math.min(WINDOW_HEIGHT, usableBounds.height);
        this.setSize(new Dimension(initialWidth, initialHeight));
        this.setMinimumSize(new Dimension(Math.min(800, initialWidth), Math.min(600, initialHeight)));
        this.setLocationRelativeTo(null);

        //Make id and refid column insivible
        tableRooster.getColumn("id").setMinWidth(0);
        tableRooster.getColumn("id").setMaxWidth(0);
        tableRooster.getColumn("id").setWidth(0);
        tableRooster.getColumn("refid").setMinWidth(0);
        tableRooster.getColumn("refid").setMaxWidth(0);
        tableRooster.getColumn("refid").setWidth(0);
        tableRooster.getColumn("inactive").setMinWidth(0);
        tableRooster.getColumn("inactive").setMaxWidth(0);
        tableRooster.getColumn("inactive").setWidth(0);
        jLbError.setText("");
        jLbError.setText("");
        jBtError.setVisible(false);
        jLbError.setVisible(false);
        jScrollPane4.setBorder(new EmptyBorder(2, 0, 0, 0));

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < xml.categoryDescription.categoryInfo.size(); i++) {
            StringBuilder name = new StringBuilder(xml.categoryDescription.categoryInfo.get(i).categoryName).append(" ");
            while (name.length() < 30) {
                name.append(".");
            }
            sb.append(String.format("  %-30s %-6s\n", name.toString(), "0"));
        }
        jTACosts.setText(sb.toString());

        //if usable screen size is smaller than 1024x768 open window in maximized state
        Rectangle availableScreenBounds = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        if (availableScreenBounds.width < WINDOW_WIDTH || availableScreenBounds.height < WINDOW_HEIGHT) {
            this.setExtendedState(JFrame.MAXIMIZED_BOTH);
        }

        try {
            //Set window icon
            ArmyCreator.setIcon(this);

            //Set button icons
            jCbArmySelection.setIcon(Utils.resizeIcon(new ImageIcon(iconPath + "ac_logo.png"), 20, 16));
            jBtnClose.setIcon(Utils.resizeIcon(new ImageIcon(iconPath + "application-exit.png"), 16, 16));

            addHoverToButton(jCbArmySelection);
            addHoverToButton(jBtnClose);
            addHoverToButton(jBtnPoints);
            addHoverToButtonAndIcon(jBtChangeOptions);

            addIconToButton(new ImageIcon(iconPath + "arrow-up.png"), jBtnUp);
            addIconToButton(new ImageIcon(iconPath + "arrow-down.png"), jBtnDown);
            addIconToButton(new ImageIcon(iconPath + "document-save.png"), jBtnSave);
            addIconToButton(new ImageIcon(iconPath + "document-open.png"), jBtnLoad);
            addIconToButton(Utils.resizeIcon(new ImageIcon(iconPath + "cloud_link_view.png"), 16, 16), jBtnViewRoster);
            addIconToButton(Utils.resizeIcon(new ImageIcon(iconPath + "icon_html.png"), 16, 16), jBtnHTML);
            addIconToButton(Utils.resizeIcon(new ImageIcon(iconPath + "pdf.png"), 16, 16), jBtnPDF);
            addIconToButton(Utils.resizeIcon(new ImageIcon(iconPath + "icon_text.png"), 16, 16), jBtnText);
            addIconToButton(Utils.resizeIcon(new ImageIcon(iconPath + "icon_bbcode.png"), 16, 16), jBtnBBcode);
            addIconToButton(new ImageIcon(iconPath + "calculator-edit.png"), btnRecaltulateRooster);
            btnRecaltulateRooster.setVisible(false);
            addIconToButton(new ImageIcon(iconPath + "unit-add.png"), jBtnNewUnit);
            addIconToButton(Utils.resizeIcon(new ImageIcon(iconPath + "undo.png"), 15, 15), jBtnUndo);
            addIconToButton(new ImageIcon(iconPath + "unit-delete.png"), jBtnRemove);
            addIconToButton(Utils.resizeIcon(new ImageIcon(iconPath + "switch.png"), 16, 16), jBtnCreatorCloudSettings);
            addIconToButton(Utils.resizeIcon(new ImageIcon(iconPath + "cloud_upload.png"), 16, 16), jBtnCloudUpload);
            addIconToButton(Utils.resizeIcon(new ImageIcon(iconPath + "cloud_download.png"), 16, 16), jBtnCloudDownload);
            addIconToButton(Utils.resizeIcon(new ImageIcon(iconPath + "mail.png"), 16, 16), jBtnCreatorCloudMessage);

            addIconToButton(Utils.resizeIcon(new ImageIcon(iconPath + "add.png"), 16, 16), jBtnAdd);
            addIconToButton(Utils.resizeIcon(new ImageIcon(iconPath + "replace.png"), 16, 16), jBtnReplace);

            jBtChangeOptions.setIcon(Utils.resizeIcon(new ImageIcon(iconPath + "option.png"), 16, 16));
            jBtChangeOptions.setText("");
            jBtChangeOptions.setIconTextGap(0);

            if (SystemTray.isSupported()) {
                SystemTray tray = SystemTray.getSystemTray();
                trayIcon = new TrayIcon(iconToImage(jCbArmySelection.getIcon()), "ArmyCreator v" + Utils.getDisplayVersion());
                trayIcon.setImageAutoSize(true);
                trayIcon.setToolTip("ArmyCreator v" + Utils.getDisplayVersion());
                trayIcon.setPopupMenu(createPopupSystemTray());
                try {
                    tray.add(trayIcon);
                } catch (Exception ex) {
                }
            }

            if (xml.getGameSystem().trim().toLowerCase().equals("warhammerce")) {
                lbSlots.setVisible(true);
                jLbSlotsName.setVisible(true);
                jBtnCloudUpload.setEnabled(true);
                jBtnCloudDownload.setEnabled(true);
            } else if (xml.getGameSystem().trim().toLowerCase().equals("warhammer the old world")) {
                lbSlots.setVisible(false);
                jLbSlotsName.setVisible(false);
                jBtnCloudUpload.setEnabled(true);
                jBtnCloudDownload.setEnabled(true);
            } else {
                lbSlots.setVisible(false);
                jLbSlotsName.setVisible(false);
                jBtnCloudUpload.setEnabled(false);
                jBtnCloudDownload.setEnabled(false);
            }

            jComboType.setPreferredSize(new Dimension(100, 26));
            jComboType.setMaximumRowCount(5);
            ((JLabel) jComboType.getRenderer()).setHorizontalAlignment(JLabel.LEFT);
            BoundsPopupMenuListener listener = new BoundsPopupMenuListener(true, false);
            jComboType.addPopupMenuListener(listener);
            jComboType.setPrototypeDisplayValue("XXXXXXXXXXXXXXXX");

        } catch (Exception e) {
            JOptionPane.showMessageDialog(frame, e.getMessage(), "Dialog", JOptionPane.ERROR_MESSAGE);
            Utils.logException(logErrors, e);
        }

        jLbArmy.setText(xml.getArmyName() + " v" + xml.getArmyVersion());
        jLbGameSystem.setText(xml.getGameSystem());
        jLbLRB.setText("LRB " + xml.getLrbVersion());

        jBtnReplace.setEnabled(false);

        loadSettings();
        xml.logErrors = logErrors;

        cbAutomaticChecks.setSelected(xml.getCheckState("ChecksEnabled"));
        cbAutomaticChecks.setEnabled(xml.getCheckState("ChecksEnabled"));
        cbAutomaticChecks.setVisible(false);

        cbRuleBasedChecks.setSelected(xml.getCheckState("RuleBasedChecks"));
        cbRuleBasedChecks.setEnabled(xml.getCheckState("RuleBasedChecks"));
        cbRuleBasedChecks.setVisible(false);

        DefaultTableModel dtm = new DefaultTableModel(0, 0);

        tableProfile.setModel(dtm);

        dtm.addColumn("Name");
        for (int i = 0;
                i < xml.profileDescription.profileInfo.size();
                i++) {
            dtm.addColumn(xml.profileDescription.profileInfo.get(i).getName());
        }

        tableProfile.getColumnModel().getColumn(0).setPreferredWidth(200);
        tableProfile.getColumnModel().getColumn(0).setMinWidth(200);

        jComboType.removeAllItems();

        jComboType.setMaximumRowCount(xml.categoryDescription.categoryInfo.size());
        for (int i = 0; i < xml.categoryDescription.categoryInfo.size(); i++) {
            jComboType.addItem(xml.categoryDescription.categoryInfo.get(i).categoryName);
        }

        jComboType.setSelectedIndex(1);
        jComboType.setSelectedIndex(0);

        //ActionListener for unit table popup
        ActionListener menuListener;
        menuListener = (ActionEvent event) -> {
            setMenuListenerActions(event);
        };

        //Popup for unit table
        JPopupMenu popupMenu = new JPopupMenu();

        JMenuItem menuItemMoveUp = addMenuEntry("Move up", jBtnUp.getIcon(), menuListener);
        menuItemMoveUp.setIcon(new ImageIcon(iconPath + "arrow-up.png"));
        JMenuItem menuItemMoveDown = addMenuEntry("Move down", jBtnDown.getIcon(), menuListener);
        menuItemMoveDown.setIcon(new ImageIcon(iconPath + "arrow-down.png"));
        JMenuItem menuItemRemoveUnit = addMenuEntry("Remove unit", jBtnRemove.getIcon(), menuListener);
        menuItemRemoveUnit.setIcon(new ImageIcon(iconPath + "unit-delete.png"));
        JMenuItem menuItemAttachUnit = addMenuEntry("Attach to other unit", new ImageIcon(iconPath + "unit-add.png"), menuListener);
        JMenuItem menuItemDropAttachUnit = addMenuEntry("Drop unit attachment", new ImageIcon(iconPath + "unit-delete.png"), menuListener);
        JMenuItem menuItemShowInfo = addMenuEntry("Item description", jBtnHTML.getIcon(), menuListener);
        menuItemShowInfo.setIcon(Utils.resizeIcon(new ImageIcon(iconPath + "add.png"), 16, 16));

        JMenuItem menuEnableTooltips = new JCheckBoxMenuItem("Disable tooltips", !rosterTableTooptip);

        menuEnableTooltips.setIcon(jCbArmySelection.getIcon());
        menuEnableTooltips.addActionListener(menuListener);

        JMenuItem menuEnableComments = new JCheckBoxMenuItem("Disable comments", !rosterTableComments);

        menuEnableComments.setIcon(jCbArmySelection.getIcon());
        menuEnableComments.addActionListener(menuListener);

        JMenuItem menuItemSort = addMenuEntry("Sort items", new ImageIcon(iconPath + "application-go.png"), menuListener);

        JMenuItem copyUnit = addMenuEntry("Copy selected unit to clipboard", new ImageIcon(iconPath + "document-open.png"), menuListener);
        JMenuItem pasteUnit = addMenuEntry("Paste unit from clipboard", new ImageIcon(iconPath + "document-save.png"), menuListener);
        JMenuItem disableUnit = addMenuEntry("Disable Unit", jBtnSave.getIcon(), menuListener);
        disableUnit.setIcon(Utils.resizeIcon(new ImageIcon(iconPath + "unavailable.png"), 16, 16));
        JMenuItem enableUnit = addMenuEntry("Enable Unit", jBtnSave.getIcon(), menuListener);
        enableUnit.setIcon(Utils.resizeIcon(new ImageIcon(iconPath + "available.png"), 16, 16));

        popupMenu.add(menuItemShowInfo);

        popupMenu.add(menuItemSort);

        popupMenu.add(menuEnableTooltips);

        popupMenu.add(menuEnableComments);

        popupMenu.add(new JSeparator());
        popupMenu.add(menuItemMoveUp);

        popupMenu.add(menuItemMoveDown);

        popupMenu.add(new JSeparator());
        popupMenu.add(menuItemRemoveUnit);

        popupMenu.add(new JSeparator());
        popupMenu.add(menuItemAttachUnit);

        popupMenu.add(menuItemDropAttachUnit);

        popupMenu.add(new JSeparator());
        popupMenu.add(copyUnit);
        popupMenu.add(pasteUnit);

        popupMenu.add(new JSeparator());
        popupMenu.add(disableUnit);
        popupMenu.add(enableUnit);

        //select unit table row also with right click
        popupMenu.addPopupMenuListener(new PopupMenuListener() {
            /**
             * Hides roster tooltips and selects the row under the context menu.
             * @param e event that triggered the callback
             */
            @Override
            public void popupMenuWillBecomeVisible(PopupMenuEvent e) {
                rosterTooltipController.hideImmediately();
                try {
                    Point p = tableRooster.getMousePosition();
                    int rowNumber = p == null ? -1 : tableRooster.rowAtPoint(p);
                    ListSelectionModel model = tableRooster.getSelectionModel();
                    if (rowNumber >= 0) {
                        model.setSelectionInterval(rowNumber, rowNumber);
                    } else {
                        model.clearSelection();
                    }
                } catch (HeadlessException ex) {
                    Utils.logException(logErrors, ex);
                }
            }

            /**
             * Handles the context menu closing; no additional cleanup is needed.
             * @param e event that triggered the callback
             */
            @Override
            public void popupMenuWillBecomeInvisible(PopupMenuEvent e) {
            }

            /**
             * Handles context-menu cancellation; no additional action is required.
             * @param e event that triggered the callback
             */
            @Override
            public void popupMenuCanceled(PopupMenuEvent e) {
            }
        });

        tableRooster.setComponentPopupMenu(popupMenu);

        //set smooth scrolling speed for unit table
        jScrollPane2.getVerticalScrollBar().setUnitIncrement(5);

        setListeners();

        checkStatus();
        runListener = true;

        updateUnitCombobox((String) jComboType.getSelectedItem());

        jTACosts.getDocument().addDocumentListener(new DocumentListener() {
            /**
             * Resizes the cost text area after text is inserted.
             * @param e event that triggered the callback
             */
            @Override
            public void insertUpdate(DocumentEvent e) {
                resizeTextArea();
            }

            /**
             * Resizes the cost text area after text is removed.
             * @param e event that triggered the callback
             */
            @Override
            public void removeUpdate(DocumentEvent e) {
                resizeTextArea();
            }

            /**
             * Resizes the cost text area after its document attributes change.
             * @param e event that triggered the callback
             */
            @Override
            public void changedUpdate(DocumentEvent e) {
                resizeTextArea();
            }

            /**
             * Adjusts the cost text area preferred height to fit its lines.
             */
            private void resizeTextArea() {
                int lines = jTACosts.getLineCount();
                int height = jTACosts.getFontMetrics(jTACosts.getFont()).getHeight() * lines;
                jTACosts.setPreferredSize(new Dimension(jTACosts.getWidth(), height));
                jTACosts.revalidate();
                jTACosts.repaint();
            }
        });

        //disable loading/wait screen
        loading.setVisible(false);
        loading.dispose();
    }

    /**
     * Adds red-on-hover foreground feedback to a button.
     * @param btn button whose hover appearance is updated
     */
    public static void addHoverToButton(JButton btn) {
        btn.addMouseListener(new MouseAdapter() {
            /**
             * Applies the hover appearance when the pointer enters the button.
             * @param evt event that triggered the callback
             */
            @Override
            public void mouseEntered(MouseEvent evt) {
                btn.setForeground(Color.RED);
            }

            /**
             * Restores the normal button appearance when the pointer leaves.
             * @param evt event that triggered the callback
             */
            @Override
            public void mouseExited(MouseEvent evt) {
                btn.setForeground(Color.BLACK);
            }
        });
    }

    /**
     * Assigns mnemonics and keyboard shortcuts to the editor controls.
     */
    private void configureKeyboardAccess() {
        jLabel1.setLabelFor(jComboType);
        jLabel1.setDisplayedMnemonic('T');
        jLabel2.setLabelFor(jComboUnit);
        jLabel2.setDisplayedMnemonic('U');
        jLabel3.setLabelFor(jTextAmount);
        jLabel3.setDisplayedMnemonic('M');
        jLabel4.setLabelFor(jTFSelectedOptions);
        jLabel4.setDisplayedMnemonic('O');

        jBtnLoad.setMnemonic('L');
        jBtnSave.setMnemonic('S');
        jBtnAdd.setMnemonic('A');
        jBtnReplace.setMnemonic('R');
        jBtnRemove.setMnemonic('D');
        jBtnUp.setMnemonic('P');
        jBtnDown.setMnemonic('W');
        jBtnClose.setMnemonic('C');
        jLabel7.setLabelFor(jBtnPoints);
        jLabel7.setDisplayedMnemonic('I');

        InputMap inputMap = getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap actionMap = getRootPane().getActionMap();
        bindButtonShortcut(inputMap, actionMap, "control S", "save-roster", jBtnSave);
        bindButtonShortcut(inputMap, actionMap, "control O", "load-roster", jBtnLoad);
        bindButtonShortcut(inputMap, actionMap, "meta S", "save-roster-command", jBtnSave);
        bindButtonShortcut(inputMap, actionMap, "meta O", "load-roster-command", jBtnLoad);
        bindButtonShortcut(inputMap, actionMap, "DELETE", "remove-unit", jBtnRemove);
        bindButtonShortcut(inputMap, actionMap, "control alt UP", "move-unit-up", jBtnUp);
        bindButtonShortcut(inputMap, actionMap, "control alt DOWN", "move-unit-down", jBtnDown);
    }

    /**
     * Binds a keystroke to activate a button when that control is enabled.
     * @param inputMap input map that receives the keystroke binding
     * @param actionMap action map that receives the associated action
     * @param keyStroke keystroke to bind
     * @param actionName key used to identify the action
     * @param button button to configure
     */
    private void bindButtonShortcut(InputMap inputMap, ActionMap actionMap, String keyStroke,
            String actionName, JButton button) {
        inputMap.put(KeyStroke.getKeyStroke(keyStroke), actionName);
        actionMap.put(actionName, new javax.swing.AbstractAction() {
            /**
             * Performs the action associated with the selected system-tray item or shortcut.
             * @param event event that triggered the action
             */
            @Override
            public void actionPerformed(ActionEvent event) {
                if (button.isEnabled()) {
                    button.doClick();
                }
            }
        });
    }

    /**
     * Adds hover feedback that recolors both a button label and its icon.
     * @param btn button whose hover appearance is updated
     */
    public static void addHoverToButtonAndIcon(JButton btn) {
        btn.addMouseListener(new MouseAdapter() {
            /**
             * Applies the hover appearance when the pointer enters the button.
             * @param evt event that triggered the callback
             */
            @Override
            public void mouseEntered(MouseEvent evt) {
                btn.setForeground(Color.RED);
                btn.setIcon(recolorIcon((ImageIcon) btn.getIcon(), Color.RED));
            }

            /**
             * Restores the normal button appearance when the pointer leaves.
             * @param evt event that triggered the callback
             */
            @Override
            public void mouseExited(MouseEvent evt) {
                btn.setForeground(Color.BLACK);
                btn.setIcon(recolorIcon((ImageIcon) btn.getIcon(), Color.BLACK));
            }
        });
    }

    /**
     * Creates a tinted copy of an icon using the requested foreground color.
     *
     * @param icon source icon
     * @param newColor color to apply to the icon
     * @return tinted copy of the icon
     */
    public static ImageIcon recolorIcon(ImageIcon icon, Color newColor) {
        int w = icon.getIconWidth();
        int h = icon.getIconHeight();

        // Create a new buffered image with transparency
        BufferedImage coloredImage = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = coloredImage.createGraphics();

        // Draw the original icon in grayscale
        g2d.drawImage(icon.getImage(), 0, 0, null);

        // Apply color overlay
        g2d.setComposite(AlphaComposite.SrcAtop);
        g2d.setColor(newColor);
        g2d.fillRect(0, 0, w, h);

        g2d.dispose();
        return new ImageIcon(coloredImage);
    }

    /**
     * Builds the system-tray menu for application, website, and exit commands.
     *
     * @return configured system-tray popup menu
     */
    private PopupMenu createPopupSystemTray() {
        final PopupMenu popup = new PopupMenu();
        MenuItem aboutItem = new MenuItem("About ArmyCreator");
        aboutItem.addActionListener(new ActionListener() {
            /**
             * Performs the action associated with the selected system-tray item or shortcut.
             * @param e event that triggered the callback
             */
            @Override
            public void actionPerformed(ActionEvent e) {
                AboutForm about = new AboutForm(null, true);
                about.setVisible(true);
            }
        });

        MenuItem cloudItem = new MenuItem("CreatorCloud Website");
        cloudItem.addActionListener(new ActionListener() {
            /**
             * Performs the action associated with the selected system-tray item or shortcut.
             * @param e event that triggered the callback
             */
            @Override
            public void actionPerformed(ActionEvent e) {
                try {
                    Desktop.getDesktop().browse(new URL("https://cloud.armycreator.de").toURI());
                } catch (URISyntaxException | IOException ex) {
                }
            }
        });

        MenuItem acWebItem = new MenuItem("ArmyCreator Website");
        acWebItem.addActionListener(new ActionListener() {
            /**
             * Performs the action associated with the selected system-tray item or shortcut.
             * @param e event that triggered the callback
             */
            @Override
            public void actionPerformed(ActionEvent e) {
                try {
                    Desktop.getDesktop().browse(new URL("https://www.armycreator.de").toURI());
                } catch (URISyntaxException | IOException ex) {
                }
            }
        });

        MenuItem exitItem = new MenuItem("Exit");
        exitItem.addActionListener(new ActionListener() {
            /**
             * Performs the action associated with the selected system-tray item or shortcut.
             * @param e event that triggered the callback
             */
            @Override
            public void actionPerformed(ActionEvent e) {
                jBtnClose.doClick();
            }
        });
        popup.add(aboutItem);
        popup.addSeparator();
        popup.add(acWebItem);
        popup.add(cloudItem);
        popup.addSeparator();
        popup.add(exitItem);

        return popup;
    }

    /**
     * Adds an icon to a button and adjusts its layout to accommodate it.
     * @param icon source icon
     * @param button button to configure
     */
    public static void addIconToButton(ImageIcon icon, JButton button) {
        String name = button.getText();
        Dimension prefSize = button.getPreferredSize();
        Dimension minSize = button.getMinimumSize();
        Dimension maxSize = button.getMaximumSize();

        JLabel iconLabel = new JLabel(icon);
        iconLabel.setIconTextGap(3);
        JLabel clickMe = new JLabel(name, SwingConstants.CENTER);

        button.setText("");
        button.setIcon(null);

        BorderLayout bl = new BorderLayout();
        button.setLayout(bl);
        button.add(iconLabel, BorderLayout.WEST);
        button.add(clickMe, BorderLayout.CENTER);

        button.setMinimumSize(minSize);
        button.setMaximumSize(maxSize);
        button.setPreferredSize(prefSize);

        button.addMouseListener(new MouseAdapter() {
            /**
             * Applies the hover appearance when the pointer enters the button.
             * @param evt event that triggered the callback
             */
            public void mouseEntered(MouseEvent evt) {
                clickMe.setForeground(Color.RED);
            }

            /**
             * Restores the normal button appearance when the pointer leaves.
             * @param evt event that triggered the callback
             */
            public void mouseExited(MouseEvent evt) {
                clickMe.setForeground(Color.BLACK);
            }
        });

    }

    /**
     * Selects the configured CreatorCloud server address.
     *
     * @return configured cloud server base address
     */
    private String getWebserverAddress() {
        if (Boolean.valueOf(Utils.getProperty(Utils.getCloudProperties(), "false", "useHTTPS"))) {
            return GetUpdates.WEBSERVER_ADRESS_HTTPS;
        } else {
            return GetUpdates.WEBSERVER_ADRESS;
        }
    }

    /**
     * Checks for unread CreatorCloud messages and refreshes the mail indicator.
     */
    public void doMailCheck() {
        if (CheckInetConnection.shouldVersionBeChecked(ArmyCreator.mainDirectory)) {
            Thread thread = new Thread(() -> {
                try {
                    CheckInetConnection checkInet = new CheckInetConnection();
                    if (!checkInet.isInetAvailable(getWebserverAddress())) {
                        return;
                    }

                    String newMails = ccm.checkForNewMails();
                    if (Integer.parseInt(newMails) > 0) {
                        SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
                                frame,
                                "There are " + newMails + " unread messages available for you.",
                                "New private messages on CreatorCloud",
                                JOptionPane.INFORMATION_MESSAGE));
                    }
                } catch (RuntimeException e) {
                    Utils.logException(logErrors, e);
                }
            }, "ArmyCreator-mail-check");
            thread.start();
        }
    }

    /**
     * Dispatches a menu command to the matching editor action.
     * @param event event that triggered the action
     */
    public void setMenuListenerActions(ActionEvent event) {
        switch (event.getActionCommand()) {
            case "Move up":
                jBtnUp.doClick();
                break;
            case "Move down":
                jBtnDown.doClick();
                break;
            case "Remove unit":
                jBtnRemove.doClick();
                break;
            case "Disable tooltips":
                rosterTableTooptip = !rosterTableTooptip;
                if (!rosterTableTooptip && rosterTooltipController != null) {
                    rosterTooltipController.hideImmediately();
                }
                break;
            case "Disable comments":
                rosterTableComments = !rosterTableComments;
                if (rosterTableComments) {
                    tableRooster.getColumn("Comment").setMinWidth(roosterColumnCommentsMinWidth);
                    tableRooster.getColumn("Comment").setMaxWidth(roosterColumnCommentsMaxWidth);
                    tableRooster.getColumn("Comment").setPreferredWidth(roosterColumnCommentsPrefferedWidth);
                    resizeColumnWidth(tableRooster, roosterTableMinWidth, true);
                    updateRowHeights();
                } else {
                    roosterColumnCommentsMaxWidth = tableRooster.getColumn("Comment").getMaxWidth();
                    roosterColumnCommentsMinWidth = tableRooster.getColumn("Comment").getMinWidth();
                    roosterColumnCommentsPrefferedWidth = tableRooster.getColumn("Comment").getPreferredWidth();

                    tableRooster.getColumn("Comment").setMinWidth(0);
                    tableRooster.getColumn("Comment").setMaxWidth(0);
                    resizeColumnWidth(tableRooster, roosterTableMinWidth, true);
                    updateRowHeights();
                }

                break;
            case "Attach to other unit":
                String id = "";
                String respid = "";
                try {
                    id = RosterChecks.multilineToOptions((String) ((DefaultTableModel) tableRooster.getModel()).getValueAt(tableRooster.getSelectedRow(), 5));
                    respid = RosterChecks.multilineToOptions((String) ((DefaultTableModel) tableRooster.getModel()).getValueAt(tableRooster.getSelectedRow(), 6));
                } catch (Exception e) {
                    Utils.logException(logErrors, e);
                }
                if (respid.isEmpty() && getUnitGroupRecursive(id).size() == 1) {
                    AttachUnit au = new AttachUnit(null, true);
                    au.setTableData(tableRooster);
                    au.setLocationRelativeTo(this);
                    au.setVisible(true);
                    if (au.result == AttachUnit.RES_OK) {
                        int selectedItem = au.selectedItem;
                        String uuid = RosterChecks.multilineToOptions((String) ((DefaultTableModel) tableRooster.getModel()).getValueAt(selectedItem, 5));
                        tableRooster.getModel().setValueAt(uuid, tableRooster.getSelectedRow(), 6);
                        if (selectedItem > tableRooster.getSelectedRow()) {
                            selectedItem--;
                        }
                        ((DefaultTableModel) tableRooster.getModel()).moveRow(tableRooster.getSelectedRow(), tableRooster.getSelectedRow(), selectedItem + 1);
                        updateRowHeights();
                        recalculateRooster();
                    }
                }
                break;
            case "Drop unit attachment":
                try {
                    if (!((String) tableRooster.getModel().getValueAt(tableRooster.getSelectedRow(), 6)).isEmpty()) {
                        tableRooster.getModel().setValueAt("", tableRooster.getSelectedRow(), 6);
                        ((DefaultTableModel) tableRooster.getModel()).moveRow(tableRooster.getSelectedRow(), tableRooster.getSelectedRow(), 0);
                        updateRowHeights();
                        recalculateRooster();
                    }
                } catch (Exception e) {
                    Utils.logException(logErrors, e);
                }
                break;
            case "Item description":
                if (tableRooster.getSelectedRow() > -1) {
                    String options = RosterChecks.multilineToOptions((String) ((DefaultTableModel) tableRooster.getModel()).getValueAt(tableRooster.getSelectedRow(), 3));
                    String unitname = RosterChecks.multilineToOptions((String) ((DefaultTableModel) tableRooster.getModel()).getValueAt(tableRooster.getSelectedRow(), 1));
                    if (!options.isEmpty() || Utils.parseDescriptionForOptions(xml.getDescriptionForUnit(unitname), xml).size() > 0) {
                        ShowMessages sm = new ShowMessages(this, true);
                        sm.setWindowTitle("Item description");
                        sm.setTitle("Item description");
                        sm.setTitleLabel("Item description");
                        sm.setMessage(getHtmlItemDesc(options, unitname));
                        sm.setLocationRelativeTo(this);
                        sm.setVisible(true);
                        sm.dispose();
                    }
                }
                break;
            case "Sort items":
                if (tableRooster.getSelectedRow() > -1) {
                    String options = RosterChecks.multilineToOptions((String) ((DefaultTableModel) tableRooster.getModel()).getValueAt(tableRooster.getSelectedRow(), 3));
                    if (!options.isEmpty()) {
                        SortItems si = new SortItems(null, true);
                        si.setList(options);
                        si.setLocationRelativeTo(this);
                        si.setVisible(true);
                        if (si.result == SortItems.RES_OK) {
                            String tmp = optionsToMultiline(si.getList());
                            ((DefaultTableModel) tableRooster.getModel()).setValueAt(tmp, tableRooster.getSelectedRow(), 3);
                            rosterChanged = true;
                        }
                    }
                }
                break;
            case "Copy selected unit to clipboard":
                if (tableRooster.getSelectedRow() > -1) {
                    StringBuilder clipboardBuilder = new StringBuilder();
                    clipboardBuilder.append("ACUnitData#").append(xml.getArmyName());
                    for (int i = 0; i < tableRooster.getColumnCount(); i++) {
                        clipboardBuilder.append("#").append((String) ((DefaultTableModel) tableRooster.getModel()).getValueAt(tableRooster.getSelectedRow(), i));
                    }
                    Clipboard clpbrd = Toolkit.getDefaultToolkit().getSystemClipboard();
                    StringSelection stringSelection = new StringSelection(clipboardBuilder.toString());
                    clpbrd.setContents(stringSelection, null);
                }
                break;
            case "Paste unit from clipboard":
                Clipboard clpbrd = Toolkit.getDefaultToolkit().getSystemClipboard();
                String data = "";
                try {
                    data = (String) clpbrd.getData(DataFlavor.stringFlavor);
                } catch (UnsupportedFlavorException | IOException e) {
                    Utils.logException(logErrors, e);
                }

                if (data.startsWith("ACUnitData")) {
                    Vector<String> roosterRow = new Vector<>();
                    String indicator = "";
                    String armyName = "";
                    int vCount = 0;
                    for (String value : data.split("#")) {
                        vCount++;
                        if (value.equals("null")) {
                            value = "";
                        }
                        switch (vCount) {
                            case 1:
                                indicator = value;
                                break;
                            case 2:
                                armyName = value;
                                break;
                            case 8:
                                roosterRow.add(UUID.randomUUID().toString());
                                break;
                            case 9:
                                roosterRow.add(null);
                                break;
                            default:
                                roosterRow.add(value);
                                break;
                        }
                    }

                    if (armyName.equals(xml.getArmyName())) {
                        ((DefaultTableModel) tableRooster.getModel()).addRow(roosterRow);
                        tableRooster.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
                        resizeColumnWidth(tableRooster, roosterTableMinWidth, true);
                        recalculateRooster();
                        updateRowHeights();
                        tableRooster.setVisible(true);
                        rosterChanged = true;
                    } else {
                        JOptionPane.showMessageDialog(frame, "Unit was for army '" + armyName + "' and you have opened '" + xml.getArmyName() + "'.\nUnit cannot be pasted!", "Dialog", JOptionPane.ERROR_MESSAGE);
                    }
                }

                break;
            case "Disable Unit":
                ((DefaultTableModel) tableRooster.getModel()).setValueAt("X", tableRooster.getSelectedRow(), 8);
                String uuidDisable = (String) tableRooster.getModel().getValueAt(tableRooster.getSelectedRow(), 5);
                String refIdDisable = "";
                try {
                    refIdDisable = (String) tableRooster.getModel().getValueAt(tableRooster.getSelectedRow(), 6);
                } catch (Exception exx) {
                }

                //disable main unit
                if (refIdDisable == null || refIdDisable.isEmpty()) {
                    //Main unit (refid == none)
                    setInactiveStatusForID(uuidDisable, "X");
                    //Detachments (refid = main unit id)
                    setInactiveStatusForRefID(uuidDisable, "X");
                } //disable attachment
                else {
                    //Detechment unit (refid != none)
                    setInactiveStatusForID(uuidDisable, "X");
                    //Main unit (id = detechment refid)
                }

                recalculateRooster();
                break;
            case "Enable Unit":
                ((DefaultTableModel) tableRooster.getModel()).setValueAt("X", tableRooster.getSelectedRow(), 8);
                String uuidEnable = (String) tableRooster.getModel().getValueAt(tableRooster.getSelectedRow(), 5);
                String refIdEnable = "";
                try {
                    refIdEnable = (String) tableRooster.getModel().getValueAt(tableRooster.getSelectedRow(), 6);
                } catch (Exception exx) {
                }

                //enable main unit
                if (refIdEnable == null || refIdEnable.isEmpty()) {
                    //Main unit (refid == none)
                    setInactiveStatusForID(uuidEnable, "");
                    //Detachments (refid = main unit id)
                    setInactiveStatusForRefID(uuidEnable, "");
                } //enable attachment
                else {
                    //Detechment unit (refid != none)
                    setInactiveStatusForID(uuidEnable, "");
                    //Main unit (id = detechment refid)
                    setInactiveStatusForID(refIdEnable, "");
                }

                recalculateRooster();
                break;
            default:
                break;
        }
    }

    /**
     * Creates a menu item with its icon and action listener.
     *
     * @param menuText text shown in the menu item
     * @param menuIcon icon shown in the menu item
     * @param ac action listener invoked by the menu item
     * @return configured menu item
     */
    final public JMenuItem addMenuEntry(String menuText, Icon menuIcon, ActionListener ac) {
        JMenuItem mItem = new JMenuItem(menuText);
        mItem.setIcon(menuIcon);
        mItem.addActionListener(ac);

        return mItem;
    }

    //free ressources and prepare window for new army (reuse it)
    /**
     * Loads another army datafile into this editor and resets its roster state.
     * @param datafile army datafile name without its extension
     */
    public void resetWindow(String datafile) {
        final JDialog loading = new JDialog(this);
        JPanel p1 = new JPanel(new BorderLayout());
        Icon icon = new ImageIcon(iconPath + "wait.gif");
        JLabel label = new JLabel(icon);
        p1.add(label, BorderLayout.CENTER);

        loading.setName("");
        loading.setUndecorated(true);
        loading.getContentPane().add(p1);
        loading.pack();
        loading.setLocationRelativeTo(this);
        loading.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
        loading.setModal(true);
        try {
            label.setOpaque(true);
            p1.setOpaque(true);
            loading.setOpacity(new Float("0.7"));
        } catch (Exception e) {
            Utils.logException(logErrors, e);
        }

        SwingWorker<XMLDatabase, Void> worker = new SwingWorker<XMLDatabase, Void>() {
            /**
             * Loads the army XML database away from the Swing event thread.
             * @return the parsed army XML database
             */
            @Override
            protected XMLDatabase doInBackground() {
                return new XMLDatabase(Utils.getDataDirectory(), datafile, true);
            }

            /**
             * Installs the XML database loaded by the background worker and handles load failures.
             */
            @Override
            protected void done() {
                try {
                    XMLDatabase newXml = get();
                    runListener = false;
                    ((DefaultTableModel) tableRooster.getModel()).setRowCount(0);
                    xml.makeReadyForGC();
                    xml = newXml;
                    jBtError.setVisible(false);
                    jLbError.setVisible(false);
                    closeWarningMsg();
                    htmlItemDesc.clear();
                    Utils.clearHtmlItemDesc();

                    jLbArmy.setText(xml.getArmyName() + " v" + xml.getArmyVersion());
                    jLbLRB.setText("LRB " + xml.getLrbVersion());
                    jLbGameSystem.setText(xml.getGameSystem());
                    cbAutomaticChecks.setSelected(xml.getCheckState("ChecksEnabled"));
                    cbAutomaticChecks.setEnabled(xml.getCheckState("ChecksEnabled"));
                    cbRuleBasedChecks.setSelected(xml.getCheckState("RuleBasedChecks"));
                    cbRuleBasedChecks.setEnabled(xml.getCheckState("RuleBasedChecks"));
                    rosterChanged = false;
                    jBtnReplace.setEnabled(false);

                    jComboType.removeAllItems();
                    for (int i = 0; i < xml.categoryDescription.categoryInfo.size(); i++) {
                        jComboType.addItem(xml.categoryDescription.categoryInfo.get(i).categoryName);
                    }
                    if (jComboType.getItemCount() > 0) {
                        jComboType.setSelectedIndex(0);
                    }

                    DefaultTableModel dtm = new DefaultTableModel(0, 0);
                    tableProfile.setModel(dtm);
                    dtm.addColumn("Name");
                    for (int i = 0; i < xml.profileDescription.profileInfo.size(); i++) {
                        dtm.addColumn(xml.profileDescription.profileInfo.get(i).getName());
                    }

                    tableProfile.getColumnModel().getColumn(0).setPreferredWidth(200);
                    tableProfile.getColumnModel().getColumn(0).setMinWidth(200);

                    jTaDescription.setText("");
                    jTaDescription.setToolTipText(null);
                    jBtnAdd.setEnabled(false);
                    runListener = true;
                    updateUnitCombobox((String) jComboType.getSelectedItem());
                    calculateCosts();
                    checkStatus();

                    if (xml.getGameSystem().trim().toLowerCase().equals("warhammerce")) {
                        lbSlots.setVisible(true);
                        jLbSlotsName.setVisible(true);
                        jBtnCloudUpload.setEnabled(true);
                        jBtnCloudDownload.setEnabled(true);
                    } else if (xml.getGameSystem().trim().toLowerCase().equals("warhammer the old world")) {
                        lbSlots.setVisible(false);
                        jLbSlotsName.setVisible(false);
                        jBtnCloudUpload.setEnabled(true);
                        jBtnCloudDownload.setEnabled(true);
                    } else {
                        lbSlots.setVisible(false);
                        jLbSlotsName.setVisible(false);
                        jBtnCloudUpload.setEnabled(false);
                        jBtnCloudDownload.setEnabled(false);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    Utils.logException(logErrors, e);
                    JOptionPane.showMessageDialog(CreateWindow.this, e.getMessage(), "Unable to load army", JOptionPane.ERROR_MESSAGE);
                } catch (ExecutionException e) {
                    Utils.logException(logErrors, e);
                    Throwable cause = e.getCause();
                    String message = cause == null ? e.getMessage() : cause.getMessage();
                    JOptionPane.showMessageDialog(CreateWindow.this, message, "Unable to load army", JOptionPane.ERROR_MESSAGE);
                } catch (RuntimeException e) {
                    Utils.logException(logErrors, e);
                    JOptionPane.showMessageDialog(CreateWindow.this, e.getMessage(), "Unable to initialize army", JOptionPane.ERROR_MESSAGE);
                } finally {
                    runListener = true;
                    loading.dispose();
                }
            }
        };

        worker.execute();
        loading.setVisible(true);
    }

    //get units related to one unit uuid
    /**
     * Finds the selected unit and the related attached units in the roster.
     * @param uuid unit identifier used to find its roster row or group
     * @return unit identifiers for the selected unit and its related attachments
     */
    public ArrayList<String> getUnitGroupRecursive(String uuid) {
        ArrayList<String> unitGroupRecursive = new ArrayList<>();
        DefaultTableModel model = (DefaultTableModel) tableRooster.getModel();
        int rowCount = model.getRowCount();
        String[] ids = new String[rowCount];
        String[] refids = new String[rowCount];
        Map<String, List<String>> idsByRefId = new HashMap<>();

        for (int i = 0; i < rowCount; i++) {
            String id = "";
            String refid = "";
            try {
                id = RosterChecks.multilineToOptions((String) model.getValueAt(i, 5));
                refid = RosterChecks.multilineToOptions((String) model.getValueAt(i, 6));
            } catch (Exception e) {
                Utils.logException(logErrors, e);
            }
            ids[i] = id;
            refids[i] = refid;
            idsByRefId.computeIfAbsent(refid, key -> new ArrayList<>()).add(id);
        }

        for (int i = 0; i < rowCount; i++) {
            String id = ids[i];
            String respid = refids[i];
            if (id.equals(uuid)) {
                if (respid.isEmpty()) {
                    unitGroupRecursive.add(id);
                    unitGroupRecursive.addAll(idsByRefId.getOrDefault(id, Collections.emptyList()));
                } else {
                    unitGroupRecursive.addAll(idsByRefId.getOrDefault(respid, Collections.emptyList()));
                    unitGroupRecursive.add(respid);
                }
            }
        }

        return unitGroupRecursive;
    }

    /**
     * Returns the roster row indexes belonging to the selected unit group.
     * @param uuid unit identifier used to find its roster row or group
     * @return table row indexes for the selected unit group
     */
    public ArrayList<Integer> getUnitGroup(String uuid) {
        ArrayList<Integer> unitGroup = new ArrayList<>();

        for (int i = 0; i < ((DefaultTableModel) tableRooster.getModel()).getRowCount(); i++) {
            String id = "";
            String respid = "";
            try {
                id = RosterChecks.multilineToOptions((String) ((DefaultTableModel) tableRooster.getModel()).getValueAt(i, 5));
                respid = RosterChecks.multilineToOptions((String) ((DefaultTableModel) tableRooster.getModel()).getValueAt(i, 6));
            } catch (Exception e) {
                Utils.logException(logErrors, e);
            }

            if (id.equals(uuid) || respid.equals(uuid)) {
                unitGroup.add(i);
            }
        }

        return unitGroup;
    }

    /**
     * Refreshes the unit chooser for the selected category and preserves a valid selection.
     * @param selectedType unit category to show in the chooser
     */
    public final void updateUnitCombobox(String selectedType) {
        jComboUnit.removeAllItems();
        jTFSelectedOptions.setText("");
        jTFSelectedOptions.setToolTipText("");
        if (selectedType == null) {
            return;
        }
        Vector<String> units = xml.getTypeUnits(selectedType);
        if (jCbSortUnits.isSelected()) {
            Collections.sort(units);
        }
        for (int i = 0; i < units.size(); i++) {
            if (Double.parseDouble(xml.getNxCostForUnit(units.get(i))) > 0.0) {
                jComboUnit.addItem(Utils.HTML_UNIT_NX_PREFIX + units.get(i) + " @ " + xml.getBasicCostsForUnit(units.get(i)) + " + Nx " + (xml.getNxCostForUnit(units.get(i))) + Utils.HTML_UNIT_NX_SUFIX);
            } else {
                jComboUnit.addItem(Utils.HTML_UNIT_NORMAL_PREFIX + units.get(i) + " @ " + xml.getBasicCostsForUnit(units.get(i)) + Utils.HTML_UNIT_NORMAL_SUFIX);
            }
        }
    }

    /**
     * Checks whether the loaded datafile uses the Warhammer CE game system.
     *
     * @return {@code true} when Warhammer CE is the active system
     */
    public boolean isWarhammerCE() {
        return xml.getGameSystem().toLowerCase().contains("warhammerce");
    }

    /**
     * Connects roster table and selection listeners to their editor updates.
     */
    public final void setListeners() {
        jComboType.addItemListener((ItemEvent arg0) -> {
            if (arg0.getStateChange() == ItemEvent.SELECTED && runListener) {
                updateUnitCombobox(arg0.getItem().toString());
            }
        });

        jComboUnit.addItemListener((ItemEvent arg0) -> {
            if (arg0.getStateChange() == ItemEvent.SELECTED && runListener) {
                String unitName = Utils.getNameFromString(arg0.getItem().toString());
                String models = xml.getBasicModelsForUnit(unitName);
                jTextAmount.setValue(Integer.parseInt(models));

                boolean automatic = cbAutomaticChecks.isSelected();
                cbAutomaticChecks.setSelected(false);
                //isEquipmentSelectedForUnit(String unitName, String equipmentName) öööööööööö

                StringBuilder selectedOptions = new StringBuilder();
                List<String> equipment = xml.getEquipmentNameForUnit(unitName);
                for (int i = 0; i < equipment.size(); i++) {
                    Boolean isSelected = xml.isEquipmentSelectedForUnit(unitName, equipment.get(i));
                    if (isSelected) {
                        selectedOptions.append(Utils.getNameFromString(equipment.get(i))).append(";");
                    }
                }

                jTFSelectedOptions.setText(selectedOptions.toString());
                jTFSelectedOptions.setToolTipText(optionsToMultiline(selectedOptions.toString()));
                cbAutomaticChecks.setSelected(automatic);
                jTaDescription.setText(xml.getDescriptionForUnit(unitName));
                jTaDescription.setToolTipText(Utils.getHtmlDescTooltip(jTaDescription.getText(), HTML_HEADER, xml));
                updateProfileTable();
                jBtnReplace.setEnabled(false);
                jBtnAdd.setEnabled(true);
                calculateAndFixAmount();
            }
        });

        jComboUnit.setRenderer(new UnitComboBoxRenderer());

        RowRenderer rowRenderer = new RowRenderer();
        tableRooster.setDefaultRenderer(RowRenderer.class, rowRenderer);
        TableColumnModel colModel = tableRooster.getColumnModel();
        for (int j = 0; j < colModel.getColumnCount(); j++) {
            colModel.getColumn(j).setCellRenderer(rowRenderer);
        }

        tableRooster.setShowGrid(false);
        tableRooster.setShowHorizontalLines(true);

        tableRooster.getSelectionModel().addListSelectionListener(new ListSelectionListener() {
            /**
             * Refreshes unit details when the roster table selection changes.
             * @param e event that triggered the callback
             */
            @Override
            public void valueChanged(ListSelectionEvent e) {
                if (!e.getValueIsAdjusting() && runListener) {
                    editSelectedUnit();
                }
            }
        });

    }

    /**
     * Runs live equipment rules for an option and optionally updates the error display.
     * @param liveRules rules used to validate the current selection
     * @param item option being checked
     * @param setErrorText whether to refresh the visible validation message
     * @return validation messages, or an empty string when no rule violation is found
     */
    public String doLiveCheck(LiveCheckRules liveRules, String item, Boolean setErrorText) {
        StringBuilder errorMessage = new StringBuilder();
        if (xml.getCheckState("CheckDirectChecks") && cbAutomaticChecks.isSelected() && checksEnabled) {

            String unitName = Utils.getNameFromString((String) jComboUnit.getSelectedItem());
            String itemName = Utils.getNameFromString(item);
            String options = getSelectedOption();

            String costs = RosterChecks.checkMagicOptionsCosts(unitName, options, getOptionlistMagicCosts(), xml);
            if (!costs.isEmpty()) {
                errorMessage.append("&bull; ").append(costs).append("<br>");
            }

            if (isWarhammerCE()) {
                String errors = checkTypeCount();
                if (!errors.isEmpty()) {
                    errorMessage.append("&bull; ").append(errors).append("<br>");
                }

                String type = xml.getEquipmentTypeforUnit(unitName, itemName);
                if (!RosterChecks.allowMultibleItemAppearances(type, xml)) {
                    if (isItemAlreadyUsed(itemName)) {
                        errorMessage.append("&bull; ").append("Item \"<b>" + itemName + "</b>\" already occurs in roster!").append("<br>");
                    }
                }

                if (RosterChecks.needsUnitStandardBearer(unitName, xml) && !isStandardSelected(jTFSelectedOptions.getText()) && StringUtils.lowerCase(type).equals("b")) {
                    errorMessage.append("&bull; ").append("Magical Banner \"<b>" + itemName + "</b>\" needs a Standard Bearer in unit!").append("<br>");
                }

                if (!isBardingAllowed(jTFSelectedOptions.getText(), unitName) && StringUtils.lowerCase(itemName).equals("barding")) {
                    errorMessage.append("&bull; ").append("<b>" + itemName + "</b>\" is only allowed for a selected mount of type \"Cav\" !").append("<br>");
                }

                String bsbErrors = checkBattleStandardRulesOkay(unitName, "");
                if (bsbErrors.length() > 0) {
                    errorMessage.append("&bull; ").append(bsbErrors).append("<br>");
                }
            }

            RosterData tableRooster = new RosterData();
            tableRooster.armyName = xml.getArmyName();
            Row dataRow = new Row();

            dataRow.unitName = unitName;
            dataRow.unitAmount = jTextAmount.getValue().toString().trim();
            dataRow.unitOptions = options;
            dataRow.unitCosts = lbCosts.getText().trim();
            dataRow.id = "";
            dataRow.respId = "";
            dataRow.nickName = "";
            tableRooster.data.add(dataRow);

            String errorRosterChecks = RosterChecks.doRulesLiveCheck(liveRules, tableRooster, xml);

            if (!errorRosterChecks.isEmpty()) {
                errorMessage.append(errorRosterChecks);
            }

            if (setErrorText) {
                if (!errorMessage.toString().trim().isEmpty()) {
                    errorText = errorMessage.toString();
                    jLbError.setText("Unit contains errors");
                    jLbError.setVisible(true);
                    jBtError.setVisible(true);
                    setWarningMsg(errorText);
                    vibrate(this);

                } else {
                    errorText = "";
                    jLbError.setText("");
                    jLbError.setVisible(false);
                    jBtError.setVisible(false);
                    closeWarningMsg();
                }
            }
        }

        return errorMessage.toString().trim();
    }

    /**
     * Returns the normalized operating-system name.
     *
     * @return lower-case operating-system name
     */
    private String getOSversion() {
        String os = System.getProperty("os.name");

        return os.trim().toLowerCase();
    }

    /**
     * Shows or updates the non-modal warning popup.
     * @param text warning message text
     */
    public void setWarningMsg(String text) {
        String message = "<html>" + text + "</html>";
        if (warningPopup == null || !warningPopup.isDisplayable()) {
            warningPopup = new FrmPopUpInfo(this, message,
                    Utils.resizeIcon(new ImageIcon(iconPath + "ac_logo.png"), 20, 16), 8000);
            warningPopup.setVisible(true);
        } else {
            warningPopup.setMessage(message);
        }
    }

    /**
     * Closes and clears the current warning popup, if one is open.
     */
    private void closeWarningMsg() {
        if (warningPopup != null) {
            warningPopup.dispose();
            warningPopup = null;
        }
    }

    /**
     * Briefly moves a frame to draw attention to it.
     * @param frame frame to animate
     */
    public static void vibrate(Frame frame) {
        try {
            final int VIBRATION_LENGTH = 10;
            final int VIBRATION_VELOCITY = 5;
            final int SLEEP_TIME = 4;
            final int originalX = frame.getLocationOnScreen().x;
            final int originalY = frame.getLocationOnScreen().y;
            for (int i = 0; i < VIBRATION_LENGTH; i++) {
                Thread.sleep(SLEEP_TIME);
                frame.setLocation(originalX, originalY + VIBRATION_VELOCITY);
                Thread.sleep(SLEEP_TIME);
                frame.setLocation(originalX, originalY - VIBRATION_VELOCITY);
                Thread.sleep(SLEEP_TIME);
                frame.setLocation(originalX + VIBRATION_VELOCITY, originalY);
                Thread.sleep(SLEEP_TIME);
                frame.setLocation(originalX, originalY);
            }
        } catch (Exception err) {
        }
    }

    /**
     * Converts an icon to an AWT image for display or processing.
     * @param icon source icon
     * @return the image represented by the icon
     */
    public static Image iconToImage(Icon icon) {
        if (icon instanceof ImageIcon) {
            return ((ImageIcon) icon).getImage();
        } else {
            int w = icon.getIconWidth();
            int h = icon.getIconHeight();
            GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
            GraphicsDevice gd = ge.getDefaultScreenDevice();
            GraphicsConfiguration gc = gd.getDefaultConfiguration();
            BufferedImage image = gc.createCompatibleImage(w, h);
            Graphics2D g = image.createGraphics();
            icon.paintIcon(null, g, 0, 0);
            g.dispose();
            return image;
        }
    }

    /**
     * Renders an icon into an RGB buffered image.
     * @param icon source icon
     * @return an RGB buffered image containing the icon
     */
    private static BufferedImage iconToBufferedImage(Icon icon) {
        BufferedImage bf = new BufferedImage(icon.getIconWidth(), icon.getIconHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D bGr = bf.createGraphics();
        bGr.drawImage(iconToImage(icon), 0, 0, null);
        bGr.dispose();

        return bf;
    }

    /**
     * Creates an icon with pixels matching the specified color made transparent.
     * @param icon source icon
     * @param color icon color to make transparent
     * @return an icon whose pixels of the selected color are transparent
     */
    public static Icon makeColorTransparent(Icon icon, final Color color) {
        BufferedImage im = iconToBufferedImage(icon);
        final ImageFilter filter;
        filter = new RGBImageFilter() {
            // the color we are looking for (white)... Alpha bits are set to opaque
            public int markerRGB = color.getRGB() | 0xFFFFFFFF;

            /**
             * Makes matching pixels transparent while preserving other image pixels.
             * @param x pixel x-coordinate
             * @param y pixel y-coordinate
             * @param rgb pixel color value
             * @return the original pixel or a transparent version when it matches the configured color
             */
            @Override
            public final int filterRGB(final int x, final int y, final int rgb) {
                if ((rgb | 0xFF000000) == markerRGB) {
                    // Mark the alpha bits as zero - transparent
                    return 0x00FFFFFF & rgb;
                } else {
                    // nothing to do
                    return rgb;
                }
            }
        };

        final ImageProducer ip = new FilteredImageSource(im.getSource(), filter);
        return new ImageIcon(Toolkit.getDefaultToolkit().createImage(ip));
    }

    /**
     * Removes typographic and straight apostrophes from roster text.
     * @param txt roster text to normalize
     * @return text with apostrophe characters removed
     */
    public static String removeSpecialCharacters(String txt) {
        String result = Utils.fastReplace(txt, "’", "");
        result = Utils.fastReplace(result, "'", "");
        result = Utils.fastReplace(result, "´", "");
        result = Utils.fastReplace(result, "`", "");

        return result;
    }

    /**
     * Checks whether the selected unit has duplicate options of restricted types.
     * @return HTML-formatted warnings for restricted duplicate option types
     */
    public String checkTypeCount() {
        StringBuilder sb = new StringBuilder();

        if (cbAutomaticChecks.isSelected()) {
            Hashtable hash = getOptionlistCategoryCount();
            hash.keySet().stream().forEach((type) -> {
                String sType = (String) type;
                int count = (int) hash.get(type);
                if ((count > 1) && (RosterChecks.shouldBeCheckedOptionType(sType, xml))) {
                    String desc = xml.getItemDescription(sType);
                    if (desc.isEmpty()) {
                        desc = sType;
                    }
                    sb.append("Unit <b>").append(Utils.getNameFromString((String) jComboUnit.getSelectedItem())).append("</b>: Too many options with type ").append(sType).append(" (").append(count).append(").<br>");
                }
            });
        }

        return sb.toString();
    }

    /**
     * Checks magical equipment restrictions for a battle-standard bearer.
     * @param unitName name of the unit being checked or described
     * @param options selected equipment options
     * @return a warning message when the battle-standard equipment rules are violated
     */
    public String checkBattleStandardRulesOkay(String unitName, String options) {
        StringBuilder checkResult = new StringBuilder();
        if (cbAutomaticChecks.isSelected() && xml.getCheckState("CheckBattleStandardRules")) {
            if (StringUtils.lowerCase(unitName.trim()).indexOf("battle standard") != -1 || StringUtils.lowerCase(unitName.trim()).indexOf("bsb") != -1) {
                Hashtable hash;
                if (options.length() > 0) {
                    hash = RosterChecks.getOptionlistCategoryCount(unitName, options, xml);
                } else {
                    hash = getOptionlistCategoryCount();
                }
                int cntBanner = 0;
                try {
                    if (hash.get("B") != null) {
                        cntBanner = (int) hash.get("B");
                    }
                } catch (Exception e) {
                    Utils.logException(logErrors, e);
                }
                int cntRunicBanner = 0;
                try {
                    if (hash.get("RB") != null) {
                        cntRunicBanner = (int) hash.get("RB");
                    }
                } catch (Exception e) {
                    Utils.logException(logErrors, e);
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
     * Counts the selected options by equipment type.
     * @return a mapping from equipment type to selected-option count
     */
    public Hashtable getOptionlistCategoryCount() {
        Hashtable hash = new Hashtable();

        for (String option : jTFSelectedOptions.getText().split(";")) {
            option = Utils.getNameFromString(option);
            String type = xml.getEquipmentTypeforUnit(Utils.getNameFromString((String) jComboUnit.getSelectedItem()), option);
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
     * Calculates the points cost of selected magical options.
     * @return total cost of the selected magical options
     */
    public Double getOptionlistMagicCosts() {
        double optionCosts = 0;
        String unitName = Utils.getNameFromString((String) jComboUnit.getSelectedItem());

        boolean magicSelected = RosterChecks.isMagicItemSelected(unitName, jTFSelectedOptions.getText(), xml);
        for (String option : jTFSelectedOptions.getText().split(";")) {
            String type = xml.getEquipmentTypeforUnit(Utils.getNameFromString(unitName), option);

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
     * Checks whether an equipment option is already present in the selected list.
     * @param itemName equipment option name to look up
     * @return whether the named item is already selected
     */
    public boolean isItemAlreadyUsed(String itemName) {
        boolean checkResult = false;
        int selectedRow = tableRooster.getSelectedRow();

        for (int i = 0; i < tableRooster.getModel().getRowCount(); i++) {
            if (i != selectedRow) {
                String options = RosterChecks.multilineToOptions((String) tableRooster.getModel().getValueAt(i, 3));

                for (String option : StringUtils.split(options, ";")) {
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
     * Checks whether the selected options include a standard or banner.
     * @param options selected equipment options
     * @return whether a standard or banner is present in the selection
     */
    public boolean isStandardSelected(String options) {
        boolean checkResult = false;

        for (String option : StringUtils.split(options, ";")) {
            option = Utils.getNameFromString(option);
            if (StringUtils.lowerCase(option).trim().equals(Utils.getTextForStandard(xml.getLanguage()))) {
                checkResult = true;
                break;
            }

        }

        return checkResult;
    }

    /**
     * Checks whether the selected unit and options permit barding.
     * @param options selected equipment options
     * @param unitName name of the unit being checked or described
     * @return whether barding is permitted by the unit and its current options
     */
    public boolean isBardingAllowed(String options, String unitName) {
        boolean checkResult = false;

        Vector<Vector<String>> tmp = xml.getProfileForUnit(unitName, options);
        String unitIsType = tmp.get(0).get(11).toLowerCase().trim();

        if (unitIsType.equals("cav")) {
            checkResult = true;
        } else {
            for (String option : StringUtils.split(options, ";")) {
                option = Utils.getNameFromString(option);
                String type = xml.getEquipmentTypeforUnit(unitName, option);
                if (RosterChecks.isTypeMount(type)) {
                    String mountType = new String();
                    try {
                        Vector<Vector<String>> mntInfo = xml.getProfileForMount(option, options);
                        mountType = mntInfo.get(0).get(11);
                    } catch (Exception e) {
                        Utils.logException(logErrors, e);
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
     * Sizes roster table columns to their contents, respecting the configured minimum.
     * @param table table whose rows or columns are processed
     * @param minWidth minimum column width in pixels
     * @param fixWidthToTable whether column widths are constrained to the table viewport
     */
    public void resizeColumnWidth(JTable table, int minWidth, boolean fixWidthToTable) {
        boolean tmpRosterTableTooptip = rosterTableTooptip;
        rosterTableTooptip = false;

        final TableColumnModel columnModel = table.getColumnModel();
        int tableWidth = table.getWidth();
        int addWidth = 0;
        for (int column = 0; column < table.getColumnCount(); column++) {
            if (!table.getColumnName(column).equals("id") && !table.getColumnName(column).equals("respid")) {
                int width = minWidth; // Min width
                for (int row = 0; row < table.getRowCount(); row++) {
                    TableCellRenderer renderer = table.getCellRenderer(row, column);
                    Component comp = table.prepareRenderer(renderer, row, column);
                    width = Math.max(comp.getPreferredSize().width + 1, width);
                }
                columnModel.getColumn(column).setPreferredWidth(width);
                addWidth = addWidth + width;
            }
        }

        if ((addWidth < tableWidth) && fixWidthToTable) {
            int toAdd = ((tableWidth - addWidth) / 2);
            columnModel.getColumn(1).setPreferredWidth(columnModel.getColumn(1).getWidth() + toAdd);
            columnModel.getColumn(3).setPreferredWidth(columnModel.getColumn(3).getWidth() + toAdd);
        }

        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);

        rosterTableTooptip = tmpRosterTableTooptip;
    }

    /**
     * Extracts the numeric cost from an option display string.
     * @param option option display text
     * @return the extracted cost as text
     */
    public String getCostFromString(String option) {
        String[] opt = option.split("@");

        String costs = Utils.removeHtmlParts(opt[1].trim());
        int nxIndex = costs.indexOf("+ Nx ");
        if (nxIndex < -1) {
            costs = costs.substring(0, nxIndex).trim();
        }

        return costs;
    }

    /**
     * Rebuilds the profile table for the currently selected unit and options.
     */
    public void updateProfileTable() {
        String unitName = Utils.getNameFromString((String) jComboUnit.getSelectedItem());
        String usedMount = Utils.getMountFromOptions(unitName, RosterChecks.optionsToObjectList(jTFSelectedOptions.getText()), xml);

        if (RosterChecks.isTypeMount(xml.getEquipmentTypeforUnit(unitName, usedMount))) {
            Vector<Vector<String>> profiles = xml.getProfileForUnit(unitName, jTFSelectedOptions.getText().trim());
            Vector<Vector<String>> profilesMount = xml.getProfileForMount(usedMount, jTFSelectedOptions.getText().trim());
            try {
                ((DefaultTableModel) tableProfile.getModel()).setRowCount(0);
            } catch (Exception e) {
                Utils.logException(logErrors, e);
            }
            for (int r = 0; r < profiles.size(); r++) {
                ((DefaultTableModel) tableProfile.getModel()).addRow(profiles.get(r));
            }
            for (int r = 0; r < profilesMount.size(); r++) {
                ((DefaultTableModel) tableProfile.getModel()).addRow(profilesMount.get(r));
            }
            tableProfile.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
            resizeColumnWidth(tableProfile, 50, false);

            String description = xml.getDescriptionForUnit(unitName);
            if (!description.trim().endsWith(".")) {
                description = description + ".";
            }

            description = description + " " + usedMount + ": " + xml.getDescriptionForMount(usedMount);

            jTaDescription.setText(description);
            jTaDescription.setToolTipText(Utils.getHtmlDescTooltip(jTaDescription.getText(), HTML_HEADER, xml));
        } else {
            Vector<Vector<String>> profiles = xml.getProfileForUnit(unitName, jTFSelectedOptions.getText().trim());
            try {
                ((DefaultTableModel) tableProfile.getModel()).setRowCount(0);
            } catch (Exception e) {
                Utils.logException(logErrors, e);
            }
            for (int r = 0; r < profiles.size(); r++) {
                ((DefaultTableModel) tableProfile.getModel()).addRow(profiles.get(r));
            }
            tableProfile.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
            resizeColumnWidth(tableProfile, 50, false);
            jTaDescription.setText(xml.getDescriptionForUnit(unitName));
            jTaDescription.setToolTipText(Utils.getHtmlDescTooltip(jTaDescription.getText(), HTML_HEADER, xml));
        }
    }

    /**
     * Converts the selected-option field into a list of option names.
     * @return selected option names
     */
    private ArrayList<String> selectedOptionsToList() {
        ArrayList<String> selectedList = new ArrayList<>();

        String options = jTFSelectedOptions.getText();

        for (String part : StringUtils.split(options, ";")) {
            if (!part.isEmpty()) {
                selectedList.add(part);
            }
        }

        return selectedList;
    }

    /**
     * Returns the currently selected option name without its display cost.
     * @return selected option name, or an empty string when none is selected
     */
    private String getSelectedOption() {
        StringBuilder sb = new StringBuilder();
        for (String option : jTFSelectedOptions.getText().split(";")) {
            option = Utils.getNameFromString(option);
            sb.append(option).append(";");
        }

        return sb.toString();
    }

    /**
     * Calculates the current unit cost from its selected options and model count.
     * @return the calculated unit cost as text
     */
    private String calculateCostsForSelectedOptions() {

        if (!this.runListener) {
            return "0.0";
        }

        String unitName;
        try {
            String originalName = (String) jComboUnit.getSelectedItem();
            unitName = Utils.getNameFromString(originalName);
        } catch (Exception e) {
            return "0.0";
        }

        Double costs = 0.0;
        StringBuilder sb = new StringBuilder();
        try {
            if (!jTFSelectedOptions.getText().trim().isEmpty()) {
                for (String option : jTFSelectedOptions.getText().split(";")) {
                    option = Utils.getNameFromString(option);
                    sb.append(option).append(";");
                    String actCost = xml.getEquipmentCostForUnitEquipment(unitName, option);
                    Boolean perModel = xml.isEquipmentCostPerModel(unitName, option);
                    if (perModel) {
                        costs = costs + (Double.parseDouble(actCost) * Double.parseDouble(jTextAmount.getValue().toString()));
                    } else {
                        costs = costs + Double.parseDouble(actCost);
                    }
                }
            }

        } catch (Exception e) {
            return xml.getBasicCostsFromCount(unitName, jTextAmount.getValue().toString(), "1");
        }

        updateProfileTable();
        String nxmount = "1";
        Double mountNxCosts = 0.0;

        try {

            String mountID = Utils.checkAndGetMountNxID(unitName, RosterChecks.optionsToObjectList(jTFSelectedOptions.getText()), xml);

            if (!mountID.isEmpty()) {
                Hashtable hash = RosterChecks.getActualNxIDsInTable(Utils.getRosterDataRST(createRST()), xml);
                int mNx = 1;
                try {
                    mNx = (int) hash.get(mountID) + 1;
                } catch (Exception xxx) {
                    Utils.logException(logErrors, xxx);
                }
                String mountName = Utils.getMountFromOptions(unitName, RosterChecks.optionsToObjectList(jTFSelectedOptions.getText()), xml);

                String mNxCosts = xml.getNxCostForMount(mountName);
                mountNxCosts = mNx * Double.parseDouble(mNxCosts);
            }

            String nxid = xml.getNxIDForUnit(unitName);

            if (jBtnReplace.isEnabled()) {
                nxmount = String.valueOf(((int) RosterChecks.getActualNxIDsInTable(Utils.getRosterDataRST(createRST()), xml).get(nxid)));
            } else {
                nxmount = String.valueOf(((int) RosterChecks.getActualNxIDsInTable(Utils.getRosterDataRST(createRST()), xml).get(nxid) + 1));
            }
        } catch (Exception e) {
        }

        String calc = xml.getBasicCostsFromCount(unitName, jTextAmount.getValue().toString(), nxmount);

        lbCosts.setText(String.valueOf(costs + Double.parseDouble(calc) + mountNxCosts));
        return sb.toString();
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jPanel3 =         new javax.swing.JPanel() {
            @Override
            protected void paintComponent(Graphics grphcs) {
                super.paintComponent(grphcs);
                CreateWindow.doBackground(grphcs, getWidth(), getHeight());
            }
        };
        jBtError = new javax.swing.JButton();
        jLbError = new javax.swing.JLabel();
        jScrollPane2 = new javax.swing.JScrollPane();
        tableRooster = new RosterToolTipTable();
        jPanel5 = new javax.swing.JPanel();
        jBtnClose = new javax.swing.JButton();
        jCbArmySelection = new javax.swing.JButton();
        jBtnCloudUpload = new javax.swing.JButton();
        jBtnLoad = new javax.swing.JButton();
        jBtnSave = new javax.swing.JButton();
        jBtnBBcode = new javax.swing.JButton();
        jBtnText = new javax.swing.JButton();
        jBtnHTML = new javax.swing.JButton();
        jBtnRemove = new javax.swing.JButton();
        jBtnUndo = new javax.swing.JButton();
        jBtnUp = new javax.swing.JButton();
        jBtnDown = new javax.swing.JButton();
        jBtnCreatorCloudSettings = new javax.swing.JButton();
        jBtnCreatorCloudMessage = new javax.swing.JButton();
        jBtnCloudDownload = new javax.swing.JButton();
        jBtnPDF = new javax.swing.JButton();
        jBtnViewRoster = new javax.swing.JButton();
        jBtnNewUnit = new javax.swing.JButton();
        jComboType = new javax.swing.JComboBox();
        jComboUnit = new javax.swing.JComboBox();
        jTextAmount = new javax.swing.JSpinner();
        jTFSelectedOptions = new javax.swing.JTextField();
        jLabel1 = new javax.swing.JLabel();
        jLabel2 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        jBtChangeOptions = new javax.swing.JButton();
        jBtnAdd = new javax.swing.JButton();
        jBtnReplace = new javax.swing.JButton();
        jLbGameSystem = new javax.swing.JLabel();
        jLbLRB = new javax.swing.JLabel();
        jLbArmy = new javax.swing.JLabel();
        btnRecaltulateRooster = new javax.swing.JButton();
        cbAutomaticChecks = new javax.swing.JCheckBox();
        cbRuleBasedChecks = new javax.swing.JCheckBox();
        jLabel5 = new javax.swing.JLabel();
        lbCosts = new javax.swing.JLabel();
        jCbSortUnits = new javax.swing.JCheckBox();
        jScrollPane3 = new javax.swing.JScrollPane();
        jTaDescription = new javax.swing.JTextArea();
        jScrollPane1 = new javax.swing.JScrollPane();
        tableProfile = new javax.swing.JTable();
        jPanel4 = new javax.swing.JPanel();
        jLabel11 = new javax.swing.JLabel();
        lbPoComplete = new javax.swing.JLabel();
        jSeparator1 = new javax.swing.JSeparator();
        jLbSlotsName = new javax.swing.JLabel();
        lbSlots = new javax.swing.JLabel();
        jScrollPane4 = new javax.swing.JScrollPane();
        jTACosts = new javax.swing.JTextArea();
        jLabel6 = new javax.swing.JLabel();
        jBtnPoints = new javax.swing.JButton();
        jLabel7 = new javax.swing.JLabel();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setSize(new java.awt.Dimension(1024, 780));
        addComponentListener(new java.awt.event.ComponentAdapter() {
            public void componentResized(java.awt.event.ComponentEvent evt) {
                formComponentResized(evt);
            }
        });
        addWindowListener(new java.awt.event.WindowAdapter() {
            public void windowClosing(java.awt.event.WindowEvent evt) {
                formWindowClosing(evt);
            }
        });

        jBtError.setBackground(new java.awt.Color(255, 204, 204));
        jBtError.setFont(new java.awt.Font("sansserif", 1, 12)); // NOI18N
        jBtError.setForeground(new java.awt.Color(204, 0, 51));
        jBtError.setText("Show errors");
        jBtError.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtErrorActionPerformed(evt);
            }
        });

        jLbError.setFont(new java.awt.Font("sansserif", 3, 14)); // NOI18N
        jLbError.setForeground(new java.awt.Color(255, 0, 0));
        jLbError.setText("Errortext");
        jLbError.setToolTipText("");

        jScrollPane2.setOpaque(true);

        tableRooster.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Type", "Unitname", "Amount", "Options", "Costs", "id", "refid", "Comment", "inactive"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class
            };
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false, false, false
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tableRooster.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tableRooster.getTableHeader().setReorderingAllowed(false);
        tableRooster.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mousePressed(java.awt.event.MouseEvent evt) {
                tableRoosterMousePressed(evt);
            }
        });
        jScrollPane2.setViewportView(tableRooster);
        if (tableRooster.getColumnModel().getColumnCount() > 0) {
            tableRooster.getColumnModel().getColumn(0).setMinWidth(65);
            tableRooster.getColumnModel().getColumn(0).setPreferredWidth(65);
            tableRooster.getColumnModel().getColumn(2).setMinWidth(50);
            tableRooster.getColumnModel().getColumn(2).setPreferredWidth(50);
            tableRooster.getColumnModel().getColumn(4).setMinWidth(50);
            tableRooster.getColumnModel().getColumn(4).setPreferredWidth(50);
            tableRooster.getColumnModel().getColumn(5).setResizable(false);
            tableRooster.getColumnModel().getColumn(5).setPreferredWidth(0);
            tableRooster.getColumnModel().getColumn(6).setResizable(false);
            tableRooster.getColumnModel().getColumn(6).setPreferredWidth(0);
            tableRooster.getColumnModel().getColumn(7).setPreferredWidth(150);
            tableRooster.getColumnModel().getColumn(8).setResizable(false);
        }

        jPanel5.setOpaque(false);
        jPanel5.setPreferredSize(new java.awt.Dimension(307, 342));

        jBtnClose.setBackground(new java.awt.Color(252, 138, 161));
        jBtnClose.setText("Exit");
        jBtnClose.setToolTipText("Close ArmyCreator");
        jBtnClose.setBorder(null);
        jBtnClose.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnCloseActionPerformed(evt);
            }
        });

        jCbArmySelection.setBackground(new java.awt.Color(255, 204, 153));
        jCbArmySelection.setText("Army selection");
        jCbArmySelection.setToolTipText("Select new army");
        jCbArmySelection.setBorder(null);
        jCbArmySelection.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jCbArmySelectionActionPerformed(evt);
            }
        });

        jBtnCloudUpload.setBackground(new java.awt.Color(204, 204, 255));
        jBtnCloudUpload.setText("Cloud Upload");
        jBtnCloudUpload.setToolTipText("Upload roster to CreatorCloud");
        jBtnCloudUpload.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnCloudUploadActionPerformed(evt);
            }
        });

        jBtnLoad.setBackground(new java.awt.Color(255, 204, 204));
        jBtnLoad.setText("Load roster");
        jBtnLoad.setToolTipText("Load roster from file");
        jBtnLoad.setMaximumSize(new java.awt.Dimension(97, 29));
        jBtnLoad.setMinimumSize(new java.awt.Dimension(97, 29));
        jBtnLoad.setPreferredSize(new java.awt.Dimension(97, 29));
        jBtnLoad.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnLoadActionPerformed(evt);
            }
        });

        jBtnSave.setBackground(new java.awt.Color(255, 204, 204));
        jBtnSave.setText("Save roster");
        jBtnSave.setToolTipText("Save roster to file");
        jBtnSave.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnSaveActionPerformed(evt);
            }
        });

        jBtnBBcode.setBackground(new java.awt.Color(204, 255, 255));
        jBtnBBcode.setText("Create BBcode");
        jBtnBBcode.setToolTipText("Copy roster as BBcode to clipboard");
        jBtnBBcode.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnBBcodeActionPerformed(evt);
            }
        });

        jBtnText.setBackground(new java.awt.Color(204, 255, 255));
        jBtnText.setText("Create Text file");
        jBtnText.setToolTipText("Save roster as text file");
        jBtnText.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnTextActionPerformed(evt);
            }
        });

        jBtnHTML.setBackground(new java.awt.Color(204, 255, 255));
        jBtnHTML.setText("Create HTML file");
        jBtnHTML.setToolTipText("Save roster as HTML file (for example for printing it)");
        jBtnHTML.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnHTMLActionPerformed(evt);
            }
        });

        jBtnRemove.setBackground(new java.awt.Color(204, 255, 204));
        jBtnRemove.setText("Remove unit");
        jBtnRemove.setToolTipText("Remove selected unit from roster");
        jBtnRemove.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnRemoveActionPerformed(evt);
            }
        });

        jBtnUndo.setBackground(new java.awt.Color(204, 255, 204));
        jBtnUndo.setText("Undo last change");
        jBtnUndo.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnUndoActionPerformed(evt);
            }
        });

        jBtnUp.setBackground(new java.awt.Color(255, 255, 204));
        jBtnUp.setText("Move up");
        jBtnUp.setToolTipText("Move marked unit one line up");
        jBtnUp.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnUpActionPerformed(evt);
            }
        });

        jBtnDown.setBackground(new java.awt.Color(255, 255, 204));
        jBtnDown.setText("Move down");
        jBtnDown.setToolTipText("Move marked unit one line down");
        jBtnDown.setMaximumSize(new java.awt.Dimension(97, 29));
        jBtnDown.setMinimumSize(new java.awt.Dimension(97, 29));
        jBtnDown.setPreferredSize(new java.awt.Dimension(97, 29));
        jBtnDown.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnDownActionPerformed(evt);
            }
        });

        jBtnCreatorCloudSettings.setBackground(new java.awt.Color(204, 204, 255));
        jBtnCreatorCloudSettings.setText("Cloud Settings");
        jBtnCreatorCloudSettings.setToolTipText("Save your login settings for the CreatorCloud");
        jBtnCreatorCloudSettings.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnCreatorCloudSettingsActionPerformed(evt);
            }
        });

        jBtnCreatorCloudMessage.setBackground(new java.awt.Color(204, 204, 255));
        jBtnCreatorCloudMessage.setText("Cloud Messages");
        jBtnCreatorCloudMessage.setToolTipText("Save your login settings for the CreatorCloud");
        jBtnCreatorCloudMessage.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnCreatorCloudMessageActionPerformed(evt);
            }
        });

        jBtnCloudDownload.setBackground(new java.awt.Color(204, 204, 255));
        jBtnCloudDownload.setText("Cloud Download");
        jBtnCloudDownload.setToolTipText("Download roster from CreatorCloud");
        jBtnCloudDownload.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnCloudDownloadActionPerformed(evt);
            }
        });

        jBtnPDF.setBackground(new java.awt.Color(204, 255, 255));
        jBtnPDF.setText("Create PDF file");
        jBtnPDF.setToolTipText("Save roster as HTML file (for example for printing it)");
        jBtnPDF.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnPDFActionPerformed(evt);
            }
        });

        jBtnViewRoster.setBackground(new java.awt.Color(204, 255, 255));
        jBtnViewRoster.setText("View roster");
        jBtnViewRoster.setToolTipText("View roster in browser");
        jBtnViewRoster.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnViewRosterActionPerformed(evt);
            }
        });

        jBtnNewUnit.setBackground(new java.awt.Color(204, 255, 204));
        jBtnNewUnit.setText("New unit");
        jBtnNewUnit.setToolTipText("Toggle replace button to add button for appending new unit");
        jBtnNewUnit.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnNewUnitActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout jPanel5Layout = new javax.swing.GroupLayout(jPanel5);
        jPanel5.setLayout(jPanel5Layout);
        jPanel5Layout.setHorizontalGroup(
            jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jBtnUndo, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addGroup(jPanel5Layout.createSequentialGroup()
                .addGroup(jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                    .addComponent(jBtnCreatorCloudSettings, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jBtnCloudUpload, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jBtnCreatorCloudMessage, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jBtnCloudDownload, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)))
            .addGroup(jPanel5Layout.createSequentialGroup()
                .addGroup(jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                    .addComponent(jBtnText, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.DEFAULT_SIZE, 150, Short.MAX_VALUE)
                    .addComponent(jCbArmySelection, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jBtnHTML, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.DEFAULT_SIZE, 150, Short.MAX_VALUE)
                    .addComponent(jBtnLoad, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jBtnBBcode, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jBtnSave, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jBtnClose, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jBtnPDF, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)))
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel5Layout.createSequentialGroup()
                .addGroup(jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jBtnUp, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jBtnNewUnit, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 9, Short.MAX_VALUE)
                .addGroup(jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jBtnDown, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jBtnRemove, javax.swing.GroupLayout.DEFAULT_SIZE, 150, Short.MAX_VALUE)))
            .addComponent(jBtnViewRoster, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );
        jPanel5Layout.setVerticalGroup(
            jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel5Layout.createSequentialGroup()
                .addGroup(jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jBtnUp, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jBtnDown, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jBtnRemove, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jBtnNewUnit, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jBtnUndo, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jBtnViewRoster)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jBtnHTML, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jBtnPDF, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jBtnText, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jBtnBBcode, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jBtnLoad, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jBtnSave, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jBtnCreatorCloudSettings, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jBtnCreatorCloudMessage, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jBtnCloudUpload, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jBtnCloudDownload, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 41, Short.MAX_VALUE)
                .addGroup(jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jCbArmySelection, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jBtnClose, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(0, 0, 0))
        );

        jComboType.setMaximumRowCount(20);
        jComboType.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "lord", "hero", "core", "special", "rare" }));
        jComboType.setToolTipText("Select type of unit");

        jComboUnit.setMaximumRowCount(33);
        jComboUnit.setToolTipText("Select unit");

        jTextAmount.setModel(new javax.swing.SpinnerNumberModel(1, 1, null, 1));
        jTextAmount.addChangeListener(new javax.swing.event.ChangeListener() {
            public void stateChanged(javax.swing.event.ChangeEvent evt) {
                jTextAmountStateChanged(evt);
            }
        });

        jTFSelectedOptions.setEditable(false);
        jTFSelectedOptions.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jTFSelectedOptionsMouseClicked(evt);
            }
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                jPanel4MouseEntered(evt);
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                jPanel4MouseExited(evt);
            }
        });

        jLabel1.setFont(new java.awt.Font("sansserif", 1, 12)); // NOI18N
        jLabel1.setText("Type");

        jLabel2.setFont(new java.awt.Font("sansserif", 1, 12)); // NOI18N
        jLabel2.setText("Unit");

        jLabel3.setFont(new java.awt.Font("sansserif", 1, 12)); // NOI18N
        jLabel3.setText("Amount");

        jLabel4.setFont(new java.awt.Font("sansserif", 1, 12)); // NOI18N
        jLabel4.setText("Options");

        jBtChangeOptions.setBackground(new java.awt.Color(204, 255, 204));
        jBtChangeOptions.setText("+");
        jBtChangeOptions.setToolTipText("Add / Modify options");
        jBtChangeOptions.setHorizontalTextPosition(javax.swing.SwingConstants.CENTER);
        jBtChangeOptions.setIconTextGap(0);
        jBtChangeOptions.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtChangeOptionsActionPerformed(evt);
            }
        });

        jBtnAdd.setBackground(new java.awt.Color(204, 255, 204));
        jBtnAdd.setText("Add");
        jBtnAdd.setToolTipText("Add unit to roster");
        jBtnAdd.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnAddActionPerformed(evt);
            }
        });

        jBtnReplace.setBackground(new java.awt.Color(204, 255, 204));
        jBtnReplace.setText("Replace");
        jBtnReplace.setToolTipText("Replace unit in roster");
        jBtnReplace.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnReplaceActionPerformed(evt);
            }
        });

        jLbGameSystem.setForeground(new java.awt.Color(102, 102, 102));
        jLbGameSystem.setText("Gamesystem");

        jLbLRB.setForeground(new java.awt.Color(102, 102, 102));
        jLbLRB.setText("LRB version");

        jLbArmy.setForeground(new java.awt.Color(102, 102, 102));
        jLbArmy.setText("Armyname");

        btnRecaltulateRooster.setText("Recalculate");
        btnRecaltulateRooster.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRecaltulateRoosterActionPerformed(evt);
            }
        });

        cbAutomaticChecks.setSelected(true);
        cbAutomaticChecks.setText("Internal checks");
        cbAutomaticChecks.setToolTipText("Enable hardcoded checks for roster");

        cbRuleBasedChecks.setSelected(true);
        cbRuleBasedChecks.setText("Rule based checks");
        cbRuleBasedChecks.setToolTipText("Enable rule based checks (defined by datafile)");

        jLabel5.setFont(new java.awt.Font("sansserif", 1, 12)); // NOI18N
        jLabel5.setText("Unitcost:");

        lbCosts.setText("0");

        jCbSortUnits.setSelected(true);
        jCbSortUnits.setText("Sort units");
        jCbSortUnits.addItemListener(new java.awt.event.ItemListener() {
            public void itemStateChanged(java.awt.event.ItemEvent evt) {
                jCbSortUnitsItemStateChanged(evt);
            }
        });

        jTaDescription.setEditable(false);
        jTaDescription.setBackground(new java.awt.Color(245, 245, 245));
        jTaDescription.setColumns(20);
        jTaDescription.setLineWrap(true);
        jTaDescription.setRows(1);
        jTaDescription.setWrapStyleWord(true);
        jTaDescription.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                jTaDescriptionMouseEntered(evt);
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                jTaDescriptionMouseExited(evt);
            }
        });
        jScrollPane3.setViewportView(jTaDescription);

        tableProfile.setBackground(new java.awt.Color(245, 245, 245));
        tableProfile.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Name", "M", "WS", "BS", "S", "T", "W", "I", "A", "LD", "US", "Type"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.Object.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class
            };
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false, false, false, false, false, false
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tableProfile.setFocusable(false);
        tableProfile.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        jScrollPane1.setViewportView(tableProfile);
        if (tableProfile.getColumnModel().getColumnCount() > 0) {
            tableProfile.getColumnModel().getColumn(0).setMinWidth(200);
            tableProfile.getColumnModel().getColumn(0).setPreferredWidth(200);
            tableProfile.getColumnModel().getColumn(11).setMinWidth(50);
        }

        jPanel4.setBackground(new java.awt.Color(204, 255, 204));
        jPanel4.setBorder(javax.swing.BorderFactory.createEtchedBorder());
        jPanel4.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                jPanel4MouseEntered(evt);
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                jPanel4MouseExited(evt);
            }
        });

        jLabel11.setText("Complete costs:");

        lbPoComplete.setFont(new java.awt.Font("Tahoma", 1, 11)); // NOI18N
        lbPoComplete.setText("0.0");

        jLbSlotsName.setText("Slots");

        lbSlots.setText("0");

        jTACosts.setEditable(false);
        jTACosts.setBackground(new java.awt.Color(204, 255, 204));
        jTACosts.setColumns(20);
        jTACosts.setFont(new java.awt.Font("Monospaced", 0, 12)); // NOI18N
        jTACosts.setRows(5);
        jTACosts.setBorder(javax.swing.BorderFactory.createEmptyBorder(1, 1, 1, 1));
        jTACosts.setFocusable(false);
        jTACosts.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jTACostsMouseClicked(evt);
            }
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                jPanel4MouseEntered(evt);
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                jPanel4MouseExited(evt);
            }
        });
        jScrollPane4.setViewportView(jTACosts);

        jLabel6.setFont(new java.awt.Font("sansserif", 1, 12)); // NOI18N
        jLabel6.setText("Costs");

        javax.swing.GroupLayout jPanel4Layout = new javax.swing.GroupLayout(jPanel4);
        jPanel4.setLayout(jPanel4Layout);
        jPanel4Layout.setHorizontalGroup(
            jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jSeparator1)
            .addGroup(jPanel4Layout.createSequentialGroup()
                .addGroup(jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel4Layout.createSequentialGroup()
                        .addComponent(jLabel11)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(lbPoComplete, javax.swing.GroupLayout.PREFERRED_SIZE, 66, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(jLbSlotsName)
                        .addGap(31, 31, 31)
                        .addComponent(lbSlots))
                    .addGroup(jPanel4Layout.createSequentialGroup()
                        .addComponent(jLabel6)
                        .addGap(0, 0, Short.MAX_VALUE))
                    .addGroup(jPanel4Layout.createSequentialGroup()
                        .addContainerGap()
                        .addComponent(jScrollPane4)))
                .addContainerGap())
        );
        jPanel4Layout.setVerticalGroup(
            jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel4Layout.createSequentialGroup()
                .addComponent(jLabel6)
                .addGap(0, 0, 0)
                .addComponent(jScrollPane4, javax.swing.GroupLayout.DEFAULT_SIZE, 108, Short.MAX_VALUE)
                .addGap(0, 0, 0)
                .addComponent(jSeparator1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel11)
                    .addComponent(lbPoComplete)
                    .addComponent(jLbSlotsName)
                    .addComponent(lbSlots))
                .addContainerGap())
        );

        jBtnPoints.setBackground(new java.awt.Color(255, 204, 153));
        jBtnPoints.setText("0.0 p");
        jBtnPoints.setToolTipText("<html>\n<b>Cost Limit</b><br>\n<br>\nThis is the maximum number of points that may be used in the roster.<br>\n<i>0 means that there is no limit.</i>\n</html>");
        jBtnPoints.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnPointsActionPerformed(evt);
            }
        });

        jLabel7.setText("Cost Limit:");

        javax.swing.GroupLayout jPanel3Layout = new javax.swing.GroupLayout(jPanel3);
        jPanel3.setLayout(jPanel3Layout);
        jPanel3Layout.setHorizontalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel3Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel3Layout.createSequentialGroup()
                        .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabel1, javax.swing.GroupLayout.PREFERRED_SIZE, 70, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jComboType, javax.swing.GroupLayout.PREFERRED_SIZE, 113, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabel2, javax.swing.GroupLayout.PREFERRED_SIZE, 31, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jComboUnit, javax.swing.GroupLayout.PREFERRED_SIZE, 306, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel3Layout.createSequentialGroup()
                                .addComponent(btnRecaltulateRooster, javax.swing.GroupLayout.PREFERRED_SIZE, 29, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(28, 28, 28)
                                .addComponent(cbAutomaticChecks, javax.swing.GroupLayout.PREFERRED_SIZE, 50, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(cbRuleBasedChecks, javax.swing.GroupLayout.PREFERRED_SIZE, 43, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(33, 33, 33)
                                .addComponent(jCbSortUnits)))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(jPanel3Layout.createSequentialGroup()
                                .addComponent(jLabel3)
                                .addGap(0, 0, Short.MAX_VALUE))
                            .addGroup(jPanel3Layout.createSequentialGroup()
                                .addComponent(jTextAmount, javax.swing.GroupLayout.PREFERRED_SIZE, 71, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addGroup(jPanel3Layout.createSequentialGroup()
                                        .addComponent(jLabel4, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                        .addGap(52, 52, 52)
                                        .addComponent(jLbGameSystem)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(jLbLRB)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(jLbArmy))
                                    .addGroup(jPanel3Layout.createSequentialGroup()
                                        .addComponent(jTFSelectedOptions)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(jBtChangeOptions, javax.swing.GroupLayout.PREFERRED_SIZE, 41, javax.swing.GroupLayout.PREFERRED_SIZE))
                                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel3Layout.createSequentialGroup()
                                        .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                            .addGroup(jPanel3Layout.createSequentialGroup()
                                                .addComponent(jLabel5, javax.swing.GroupLayout.PREFERRED_SIZE, 60, javax.swing.GroupLayout.PREFERRED_SIZE)
                                                .addGap(0, 0, 0)
                                                .addComponent(lbCosts, javax.swing.GroupLayout.PREFERRED_SIZE, 79, javax.swing.GroupLayout.PREFERRED_SIZE)
                                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 74, Short.MAX_VALUE)
                                                .addComponent(jLabel7)
                                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                                .addComponent(jBtnPoints)
                                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                                .addComponent(jBtnReplace, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE))
                                            .addGroup(jPanel3Layout.createSequentialGroup()
                                                .addGap(0, 0, Short.MAX_VALUE)
                                                .addComponent(jLbError, javax.swing.GroupLayout.PREFERRED_SIZE, 200, javax.swing.GroupLayout.PREFERRED_SIZE)))
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                            .addComponent(jBtError, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                            .addComponent(jBtnAdd, javax.swing.GroupLayout.PREFERRED_SIZE, 102, javax.swing.GroupLayout.PREFERRED_SIZE))))
                                .addContainerGap())))
                    .addGroup(jPanel3Layout.createSequentialGroup()
                        .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jScrollPane1, javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(jScrollPane3)
                            .addComponent(jScrollPane2))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addComponent(jPanel5, javax.swing.GroupLayout.PREFERRED_SIZE, 309, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jPanel4, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                        .addGap(6, 6, 6))))
        );
        jPanel3Layout.setVerticalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel3Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel3)
                    .addComponent(jLabel4)
                    .addComponent(jLabel1)
                    .addComponent(jLabel2)
                    .addComponent(jLbArmy)
                    .addComponent(jLbLRB)
                    .addComponent(jLbGameSystem))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jComboType, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jComboUnit, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jTFSelectedOptions, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jBtChangeOptions, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jTextAmount, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jBtnReplace)
                    .addComponent(cbAutomaticChecks)
                    .addComponent(cbRuleBasedChecks)
                    .addComponent(btnRecaltulateRooster, javax.swing.GroupLayout.PREFERRED_SIZE, 22, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel5)
                    .addComponent(lbCosts)
                    .addComponent(jCbSortUnits)
                    .addComponent(jBtnAdd)
                    .addComponent(jBtnPoints)
                    .addComponent(jLabel7))
                .addGap(3, 3, 3)
                .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel3Layout.createSequentialGroup()
                        .addComponent(jScrollPane3, javax.swing.GroupLayout.PREFERRED_SIZE, 74, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 112, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel3Layout.createSequentialGroup()
                        .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jBtError)
                            .addComponent(jLbError, javax.swing.GroupLayout.PREFERRED_SIZE, 27, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jPanel4, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addGap(5, 5, 5)
                .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel3Layout.createSequentialGroup()
                        .addGap(1, 1, 1)
                        .addComponent(jPanel5, javax.swing.GroupLayout.DEFAULT_SIZE, 393, Short.MAX_VALUE))
                    .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 0, Short.MAX_VALUE))
                .addGap(4, 4, 4))
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jPanel3, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(0, 0, 0)
                .addComponent(jPanel3, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(3, 3, 3))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    /**
     * Recalculates roster costs and updates the displayed totals.
     */
    private void calculateCosts() {
        RosterData tableRooster = Utils.getRosterDataRST(createRST());
        RosterChecks.recalculateRooster(tableRooster, xml);
        calculateCosts(tableRooster);
    }

    /**
     * Recalculates roster costs and updates the displayed totals.
     * @param tableRooster parsed roster data or roster table being updated
     */
    private void calculateCosts(RosterData tableRooster) {
        Vector<String> calculation = Utils.calculateCosts(tableRooster, xml);

        int lines = calculation.size();

        if (xml.getGameSystem().toLowerCase().equals("warhammerce")) {
            lines = lines - 2;
        } else {
            lines = lines - 1;
        }

        if (xml.getGameSystem().toLowerCase().equals("warhammerce")) {
            lbSlots.setVisible(true);
            jLbSlotsName.setVisible(true);
            lbSlots.setText(calculation.get(lines));
            lbPoComplete.setText(calculation.get(lines + 1));
        } else {
            lbSlots.setVisible(false);
            jLbSlotsName.setVisible(false);
            lbPoComplete.setText(calculation.get(lines));
        }

        Double completeCosts = Double.parseDouble(lbPoComplete.getText());

        jTACosts.setText(RosterCostDisplay.categoryCosts(calculation, xml.categoryDescription.categoryInfo, lines));
        String percentages = RosterCostDisplay.percentages(calculation,
                xml.categoryDescription.categoryInfo, lines, completeCosts);
        jTACosts.setToolTipText(percentages);
        jPanel4.setToolTipText(percentages);
    }

    /**
     * Formats semicolon-separated options for a wrapped tooltip or text field.
     * @param options selected equipment options
     * @return the options formatted for display
     */
    private String optionsToMultiline(String options) {
        return RosterTableFormat.optionsToMultiline(options);
    }

    /**
     * Adjusts roster table rows to fit their wrapped cell content.
     */
    private void updateRowHeights() {
        boolean tmpRosterTableTooptip = rosterTableTooptip;
        rosterTableTooptip = false;
        for (int row = 0; row < tableRooster.getRowCount(); row++) {
            int rowHeight = tableRooster.getRowHeight();

            for (int column = 0; column < tableRooster.getColumnCount(); column++) {
                Component comp = tableRooster.prepareRenderer(tableRooster.getCellRenderer(row, column), row, column);
                rowHeight = Math.max(rowHeight, comp.getPreferredSize().height);

            }

            if (rowHeight != tableRooster.getRowHeight(row)) {
                tableRooster.setRowHeight(row, rowHeight);
            }
        }
        rosterTableTooptip = tmpRosterTableTooptip;
    }

    /**
     * Reads a text file into a string using the application file-reading convention.
     * @param filename file path to read
     * @return file contents as text
     */
    public static String readFile(String filename) {
        byte[] encoded = "".getBytes(StandardCharsets.UTF_8);
        try {
            encoded = Files.readAllBytes(Paths.get(filename));
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, e.getMessage(), "Dialog", JOptionPane.ERROR_MESSAGE);
            Utils.logException(true, e);
        }
        return new String(encoded, StandardCharsets.UTF_8);
    }

    /**
     * Normalizes the selected unit count and recalculates its cost.
     */
    private void calculateAndFixAmount() {
        String min = xml.getMinModelsForUnit(Utils.getNameFromString((String) jComboUnit.getSelectedItem()));
        String max = xml.getMaxModelsForUnit(Utils.getNameFromString((String) jComboUnit.getSelectedItem()));
        if (Integer.parseInt(max) < Integer.parseInt(min)) {
            max = min;
        }

        jTextAmount.setValue(Integer.parseInt(jTextAmount.getValue().toString().replaceAll("[^0-9+-]", "")));

        if (Integer.parseInt(jTextAmount.getValue().toString()) > Integer.parseInt(max)) {
            jTextAmount.setValue(Integer.parseInt(max));
        } else if (Integer.parseInt(jTextAmount.getValue().toString()) < Integer.parseInt(min)) {
            jTextAmount.setValue(Integer.parseInt(min));
        }
        calculateCostsForSelectedOptions();
    }

    /**
     * Recalculates roster-derived values and refreshes related editor state.
     */
    private void recalculateRooster() {
        RosterData tableRoster = Utils.getRosterDataRST(createRST());
        if (cbAutomaticChecks.isSelected() || xml.getCheckState("RuleBasedChecks")) {
            ValidationResult validation = RosterChecks.checkRosterValidation(tableRoster, xml);
            String errors = validation.toHtml();
            if (!errors.isEmpty()) {
                jLbError.setText("Roster contains errors!");
                errorText = errors;
                if (!validation.only(ValidationIssue.Code.MISSING_GENERAL)) {
                    setWarningMsg(errorText);
                } else {
                    closeWarningMsg();
                }
                jLbError.setVisible(true);
                jBtError.setVisible(true);
            } else {
                jLbError.setText("");
                errorText = "";
                jLbError.setVisible(false);
                jBtError.setVisible(false);
                closeWarningMsg();
            }
        } else {
            jLbError.setVisible(false);
            jBtError.setVisible(false);
            closeWarningMsg();
        }
        RosterChecks.recalculateRooster(tableRoster, xml);
        rosterDataToTable(tableRoster);
        calculateCosts(tableRoster);
    }

    /**
     * Finds the roster row containing the specified unit identifier.
     * @param uuid unit identifier used to find its roster row or group
     * @return the matching table row index, or the method not-found value
     */
    public Integer getRowNo(String uuid) {
        Integer result = -1;
        for (int i = 0; i < tableRooster.getModel().getRowCount(); i++) {
            String rowUuid = (String) tableRooster.getModel().getValueAt(i, 5);
            if (rowUuid.equals(uuid)) {
                result = i;
                break;
            }

        }
        return result;
    }

    /**
     * Sets the inactive status for the unit with the given identifier.
     * @param uuid unit identifier used to find its roster row or group
     * @param status inactive status value
     */
    public void setInactiveStatusForID(String uuid, String status) {
        for (int i = 0; i < tableRooster.getModel().getRowCount(); i++) {
            String rowUuid = (String) tableRooster.getModel().getValueAt(i, 5);
            if (rowUuid != null && rowUuid.equals(uuid)) {
                tableRooster.getModel().setValueAt(status, i, 8);
            }
        }
    }

    /**
     * Sets the inactive status for the unit attached to the given reference identifier.
     * @param refid reference identifier of the parent unit
     * @param status inactive status value
     */
    public void setInactiveStatusForRefID(String refid, String status) {
        for (int i = 0; i < tableRooster.getModel().getRowCount(); i++) {
            String rowRefID = (String) tableRooster.getModel().getValueAt(i, 6);
            if (rowRefID != null && rowRefID.equals(refid)) {
                tableRooster.getModel().setValueAt(status, i, 8);
            }
        }
    }

    /**
     * Copies parsed roster data into the editor table.
     * @param tableRoster parsed roster rows to display
     */
    public void rosterDataToTable(RosterData tableRoster) {
        for (int i = 0; i < tableRoster.data.size(); i++) {
            try {
                Integer row = getRowNo(tableRoster.data.get(i).id);
                tableRooster.getModel().setValueAt(tableRoster.data.get(i).unitCosts, row, 4);
                tableRooster.getModel().setValueAt(optionsToMultiline(tableRoster.data.get(row).unitOptions), i, 3);
            } catch (Exception e) {
            }
        }
    }

    /**
     * Reads an image file into a byte array.
     * @param ImageName image file path
     * @return contents of the named image file
     * @throws IOException if the file or output stream cannot be accessed
     */
    public byte[] extractBytes(String ImageName) throws IOException {
        // open image
        File imgPath = new File(ImageName);
        BufferedImage bufferedImage = ImageIO.read(imgPath);

        // get DataBufferBytes from Raster
        WritableRaster raster = bufferedImage.getRaster();
        DataBufferByte data = (DataBufferByte) raster.getDataBuffer();

        return (data.getData());
    }

    /**
     * Encodes an AWT image as image bytes for roster output.
     * @param image image to encode
     * @return encoded image bytes
     */
    private byte[] getImgBytes(Image image) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try {
            ImageIO.write(getBufferedImage(image), "JPEG", baos);
        } catch (IOException ex) {
            Utils.logException(logErrors, ex);
        }
        return baos.toByteArray();
    }

    /**
     * Renders an AWT image into a buffered image.
     * @param image image to encode
     * @return a buffered representation of the image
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
     * Generates roster HTML with the requested description, tooltip, and calculation features.
     * @param showItemDescription whether item descriptions should be included
     * @param showItemTooltips whether item tooltips should be generated
     * @param showCalculationButtons whether calculation controls should be included
     * @return generated HTML for the roster
     */
    public String getNewHTMLContent(Boolean showItemDescription, Boolean showItemTooltips, Boolean showCalculationButtons) {
        HTMLRoster html = new HTMLRoster(xml, createRST(), showItemDescription, showItemTooltips, rosterTableComments, showCalculationButtons);
        return html.htmlRoster;
    }

//check if javafx is installed/avaiable
    /**
     * Checks whether JavaFX classes are available to the running application.
     *
     * @return {@code true} when JavaFX can be loaded
     */
    public boolean isJavaFxAvailable() {
        boolean resultFX;
        try {
            Class<?> loadClass = ClassLoader.getSystemClassLoader().loadClass("javafx.embed.swing.JFXPanel");
            resultFX = true;
        } catch (ClassNotFoundException e) {
            resultFX = false;
        }

        return resultFX;
    }

    /**
     * Calculates the roster-name width needed for the specified attachment depth.
     * @param attachmendLength attachment indentation depth in the rendered roster
     * @return maximum display width required for the name and attachment indentation
     */
    private int getMaxUnitnameLength(int attachmendLength) {
        int maxUnitnameLength = 0;
        for (int i = 0; i < ((DefaultTableModel) tableRooster.getModel()).getRowCount(); i++) {
            String unitName = RosterChecks.multilineToOptions((String) ((DefaultTableModel) tableRooster.getModel()).getValueAt(i, 1));
            String respid = "";
            try {
                respid = RosterChecks.multilineToOptions((String) ((DefaultTableModel) tableRooster.getModel()).getValueAt(i, 6));
            } catch (Exception e) {
                Utils.logException(logErrors, e);
            }
            int length = unitName.length();
            if (!respid.isEmpty()) {
                length = length + attachmendLength;
            }
            if (length > maxUnitnameLength) {
                maxUnitnameLength = length;
            }
        }
        return maxUnitnameLength;
    }

    /**
     * Asks before replacing an existing output file.
     *
     * @param file destination or candidate file
     * @return {@code true} when the file may be replaced
     */
    private boolean confirmOverwrite(File file) {
        if (!file.exists()) {
            return true;
        }
        return JOptionPane.showConfirmDialog(
                this,
                file.getPath() + "\n\nFile already exists. Overwrite it?",
                "Confirm overwrite",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    /**
     * Writes output through a sibling temporary file before replacing the destination.
     * @param file destination or candidate file
     * @param contents bytes to write to the destination
     * @throws IOException if the file or output stream cannot be accessed
     */
    private void writeFileAtomically(File file, byte[] contents) throws IOException {
        java.nio.file.Path target = file.toPath().toAbsolutePath();
        java.nio.file.Path parent = target.getParent();
        java.nio.file.Path temporaryFile = Files.createTempFile(parent, ".armycreator-", ".tmp");
        try {
            Files.write(temporaryFile, contents, StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING);
            try {
                Files.move(temporaryFile, target,
                        StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporaryFile, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporaryFile);
        }
    }

    /**
     * Copies a text roster chart to the clipboard and optionally saves it as a text file.
     * @return the generated text chart
     */
    private String getTextChart() {
        String txtChart = Utils.getTextChart(xml, Utils.getRosterDataRST(createRST()));

        Clipboard clpbrd = Toolkit.getDefaultToolkit().getSystemClipboard();
        StringSelection stringSelection = new StringSelection(txtChart);
        clpbrd.setContents(stringSelection, null);

        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setCurrentDirectory(new File("."));
        fileChooser.setFileFilter(new FileFilter() {

            /**
             * Allows directories and files with this chooser file extension.
             * @param f file being tested by the chooser
             * @return whether the chooser accepts the file
             */
            @Override
            public boolean accept(File f) {
                if (f.isDirectory()) {
                    return true;
                } else {
                    return StringUtils.lowerCase(f.getName()).endsWith(".txt");
                }
            }

            /**
             * Returns the file-format label shown by this chooser.
             * @return the user-facing file-format description
             */
            @Override
            public String getDescription() {
                return "Text Documents (*.txt)";
            }
        });
        if (fileChooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            //File file = fileChooser.getSelectedFile();
            try {
                String fileName = fileChooser.getSelectedFile().getPath();
                if (!StringUtils.lowerCase(fileName).endsWith(".txt")) {
                    fileName = fileName + ".txt";
                }

                File save = new File(fileName);
                if (!confirmOverwrite(save)) {
                    return txtChart;
                }

                writeFileAtomically(save, txtChart.getBytes(StandardCharsets.UTF_8));
            } catch (Exception eee) {
                JOptionPane.showMessageDialog(frame, eee.getMessage(), "Dialog", JOptionPane.ERROR_MESSAGE);
                Utils.logException(logErrors, eee);
            }

        }

        return txtChart;
    }

    /**
     * Copies the generated roster BBCode to the clipboard.
     * @return the generated roster BBCode
     */
    private String getBBcode() {
        String bbCode = Utils.getBBcode(xml, Utils.getRosterDataRST(createRST()));

        Clipboard clpbrd = Toolkit.getDefaultToolkit().getSystemClipboard();
        StringSelection stringSelection = new StringSelection(bbCode);
        clpbrd.setContents(stringSelection, null);

        JOptionPane.showMessageDialog(frame, "BBcode has been copied to clipboard. \nYou can use \n\nCTRL+V or\nSTRG+V or\nCMD+V\n\nto paste it in your application.", "Dialog", JOptionPane.INFORMATION_MESSAGE);

        return bbCode;
    }


    private void formWindowClosing(java.awt.event.WindowEvent evt) {//GEN-FIRST:event_formWindowClosing
        closeApplication();
    }//GEN-LAST:event_formWindowClosing

    /**
     * Asks whether to save unsaved roster changes before continuing.
     *
     * @return {@code true} when it is safe to continue
     */
    private boolean confirmRosterSave() {
        if (!rosterChanged) {
            return true;
        }

        int answer = JOptionPane.showConfirmDialog(
                this,
                "Roster has been changed.\nDo you want to save it before continuing?",
                "Unsaved roster",
                JOptionPane.YES_NO_CANCEL_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (answer == JOptionPane.CANCEL_OPTION || answer == JOptionPane.CLOSED_OPTION) {
            return false;
        }
        if (answer == JOptionPane.YES_OPTION) {
            jBtnSave.doClick();
            return !rosterChanged || tableRooster.getModel().getRowCount() == 0;
        }
        return true;
    }

    /**
     * Confirms pending roster changes, then closes the editor and releases resources.
     */
    private void closeApplication() {
        if (!confirmRosterSave()) {
            return;
        }
        saveSettings();
        deleteStatus();
        dispose();
        System.exit(0);
    }

    /**
     * Opens the supplied URL using the macOS browser integration.
     * @param url URL to open in the browser
     */
    private void openUrlInBrowserOSX(String url) {
        Runtime runtime = Runtime.getRuntime();
        String[] args = {"osascript", "-e", "open location \"" + url + "\""};
        try {
            Process process = runtime.exec(args);
        } catch (Exception e) {
            Utils.logException(logErrors, e);
        }
    }

    /**
     * Serializes the current roster table and settings into RST text.
     * @return serialized roster content
     */
    public String createRST() {
        if (tableRooster.getModel().getRowCount() == 0) {
            return "";
        }

        return RosterTableFormat.createRST(tableRooster.getModel(), xml.getArmyName(), maxRosterPoints, logErrors);
    }

    /**
     * Persists the editor current user preferences.
     */
    private void saveSettings() {
        Properties prop = new Properties();
        try {
            InputStream is = new FileInputStream(mainDirectory + "config.properties");
            prop.load(is);
            is.close();
        } catch (Exception e) {
        }

        OutputStream output = null;
        try {

            output = new FileOutputStream(mainDirectory + "config.properties");

            // set the properties value
            prop.setProperty("rosterTableTooptip", Boolean.toString(rosterTableTooptip));
            prop.setProperty("windowHeight", Integer.toString(this.getHeight()));
            prop.setProperty("windowWidth", Integer.toString(this.getWidth()));
            prop.setProperty("windowPosX", Integer.toString(this.getLocation().x));
            prop.setProperty("windowPosY", Integer.toString(this.getLocation().y));
            prop.setProperty("windowState", Integer.toString(this.getExtendedState()));
            prop.setProperty("dataFile", xml.getArmyName());
            prop.setProperty("automaticChecks", Boolean.toString(cbAutomaticChecks.isSelected()));
            prop.setProperty("lastLoadSaveDirectory", lastLoadSaveDirectory);
            prop.setProperty("rosterTableComments", Boolean.toString(rosterTableComments));
            prop.setProperty("logErrors", Boolean.toString(logErrors));
            prop.setProperty("checkVersionOnStartup", Boolean.toString(CheckInetConnection.shouldVersionBeChecked(mainDirectory)));
            prop.setProperty("sortUnits", Boolean.toString(jCbSortUnits.isSelected()));

            // save properties to project root folder
            prop.store(output, null);

        } catch (IOException io) {
            Utils.logException(logErrors, io);
        } finally {
            if (output != null) {
                try {
                    output.close();
                } catch (IOException e) {
                    Utils.logException(logErrors, e);
                }
            }
        }

    }

    /**
     * Loads saved editor preferences from the application configuration.
     * @return the loaded configuration properties
     */
    private Properties loadSettings() {
        Properties prop = new Properties();
        InputStream input = null;

        try {
            input = new FileInputStream(mainDirectory + "config.properties");

            // load a properties file
            prop.load(input);
        } catch (IOException ex) {
            Utils.logException(logErrors, ex);
        } finally {
            if (input != null) {
                try {
                    input.close();
                } catch (IOException e) {
                    Utils.logException(logErrors, e);
                }
            }
        }
        rosterTableTooptip = Boolean.valueOf(Utils.getProperty(prop, "true", "rosterTableTooptip"));
        rosterTableComments = Boolean.valueOf(Utils.getProperty(prop, "false", "rosterTableComments"));
        logErrors = Boolean.valueOf(Utils.getProperty(prop, "false", "logErrors"));

        Rectangle usableBounds = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int width = Math.max(getMinimumSize().width,
                Math.min(usableBounds.width, getIntProperty(prop, "windowWidth", WINDOW_WIDTH)));
        int height = Math.max(getMinimumSize().height,
                Math.min(usableBounds.height, getIntProperty(prop, "windowHeight", WINDOW_HEIGHT)));
        this.setSize(width, height);

        int x = getIntProperty(prop, "windowPosX", -1);
        int y = getIntProperty(prop, "windowPosY", -1);
        if (x != -1 || y != -1) {
            int maxX = usableBounds.x + usableBounds.width - width;
            int maxY = usableBounds.y + usableBounds.height - height;
            this.setLocation(
                    Math.max(usableBounds.x, Math.min(x, maxX)),
                    Math.max(usableBounds.y, Math.min(y, maxY)));
        } else {
            this.setLocationRelativeTo(null);
        }

        int windowState = getIntProperty(prop, "windowState", JFrame.NORMAL);
        this.setExtendedState(windowState & (JFrame.ICONIFIED | JFrame.MAXIMIZED_BOTH));
        cbAutomaticChecks.setSelected(Boolean.parseBoolean(Utils.getProperty(prop, "true", "automaticChecks")));
        lastLoadSaveDirectory = Utils.getProperty(prop, "./", "lastLoadSaveDirectory");
        jCbSortUnits.setSelected(Boolean.parseBoolean(Utils.getProperty(prop, "false", "sortUnits")));

        if (!rosterTableComments) {
            roosterColumnCommentsMaxWidth = tableRooster.getColumn("Comment").getMaxWidth();
            roosterColumnCommentsMinWidth = tableRooster.getColumn("Comment").getMinWidth();
            roosterColumnCommentsPrefferedWidth = tableRooster.getColumn("Comment").getPreferredWidth();

            tableRooster.getColumn("Comment").setMinWidth(0);
            tableRooster.getColumn("Comment").setMaxWidth(0);
        }

        return prop;
    }

    /**
     * Parses an integer preference, falling back when it is absent or invalid.
     * @param properties configuration properties to search
     * @param key cache or property key
     * @param defaultValue value returned when the property is missing or invalid
     * @return the parsed integer value or the supplied default
     */
    private int getIntProperty(Properties properties, String key, int defaultValue) {
        try {
            return Integer.parseInt(Utils.getProperty(properties, Integer.toString(defaultValue), key));
        } catch (NumberFormatException e) {
            Utils.logException(logErrors, e);
            return defaultValue;
        }
    }

    private void formComponentResized(java.awt.event.ComponentEvent evt) {//GEN-FIRST:event_formComponentResized
        if (tableResizeTimer == null) {
            resizeColumnWidth(tableRooster, roosterTableMinWidth, true);
            updateRowHeights();
        } else {
            tableResizeTimer.restart();
        }
    }//GEN-LAST:event_formComponentResized

    private void jTACostsMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jTACostsMouseClicked
        if (evt.getClickCount() == 2 && !evt.isConsumed()) {
            evt.consume();
            if (jTACosts.getToolTipText() != null) {
                ShowMessages sm = new ShowMessages(this, true);
                sm.setWindowTitle("Category persentage usage");
                sm.setTitle("Category persentage usage");
                sm.setTitleLabel("Category persentage usage");
                sm.setMessage(jTACosts.getToolTipText());
                sm.setVisible(true);
                sm.dispose();
            }
        }
    }//GEN-LAST:event_jTACostsMouseClicked

    private void jTaDescriptionMouseExited(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jTaDescriptionMouseExited
    }//GEN-LAST:event_jTaDescriptionMouseExited

    private void jTaDescriptionMouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jTaDescriptionMouseEntered
    }//GEN-LAST:event_jTaDescriptionMouseEntered

    private void jCbSortUnitsItemStateChanged(java.awt.event.ItemEvent evt) {//GEN-FIRST:event_jCbSortUnitsItemStateChanged
        updateUnitCombobox((String) jComboType.getSelectedItem());
    }//GEN-LAST:event_jCbSortUnitsItemStateChanged

    private void btnRecaltulateRoosterActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRecaltulateRoosterActionPerformed
        recalculateRooster();
    }//GEN-LAST:event_btnRecaltulateRoosterActionPerformed

    private void jBtnReplaceActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnReplaceActionPerformed
        String options = jTFSelectedOptions.getText();
        if (tableRooster.getSelectedRow() > -1) {
            saveStatus();
            Vector<String> roosterRow = new Vector<>();
            roosterRow.add(jComboType.getItemAt(jComboType.getSelectedIndex()).toString());
            roosterRow.add(optionsToMultiline("<b>" + Utils.getNameFromString(jComboUnit.getItemAt(jComboUnit.getSelectedIndex()).toString() + "</b>")));
            roosterRow.add(jTextAmount.getValue().toString());
            roosterRow.add(optionsToMultiline(options));
            roosterRow.add(lbCosts.getText());

            ((DefaultTableModel) tableRooster.getModel()).setValueAt(roosterRow.get(0), tableRooster.getSelectedRow(), 0);
            ((DefaultTableModel) tableRooster.getModel()).setValueAt(roosterRow.get(1), tableRooster.getSelectedRow(), 1);
            ((DefaultTableModel) tableRooster.getModel()).setValueAt(roosterRow.get(2), tableRooster.getSelectedRow(), 2);
            ((DefaultTableModel) tableRooster.getModel()).setValueAt(roosterRow.get(3), tableRooster.getSelectedRow(), 3);
            ((DefaultTableModel) tableRooster.getModel()).setValueAt(roosterRow.get(4), tableRooster.getSelectedRow(), 4);

            tableRooster.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
            resizeColumnWidth(tableRooster, roosterTableMinWidth, true);
            updateRowHeights();
            calculateCosts();
            updateProfileTable();
            rosterChanged = true;
        }
        recalculateRooster();
        calculateCostsForSelectedOptions();
    }//GEN-LAST:event_jBtnReplaceActionPerformed

    private void jBtnAddActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnAddActionPerformed
        if (jComboUnit.getModel().getSize() > 0) {
            saveStatus();
            String options = jTFSelectedOptions.getText();
            Vector<String> roosterRow = new Vector<>();
            roosterRow.add(jComboType.getItemAt(jComboType.getSelectedIndex()).toString());
            roosterRow.add(optionsToMultiline("<b>" + Utils.getNameFromString(jComboUnit.getItemAt(jComboUnit.getSelectedIndex()).toString()) + "</b>"));
            roosterRow.add(jTextAmount.getValue().toString());
            roosterRow.add(optionsToMultiline(options));
            roosterRow.add(lbCosts.getText());
            roosterRow.add(UUID.randomUUID().toString());
            roosterRow.add("");
            roosterRow.add("");

            ((DefaultTableModel) tableRooster.getModel()).addRow(roosterRow);

            tableRooster.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
            resizeColumnWidth(tableRooster, roosterTableMinWidth, true);
            recalculateRooster();
            calculateCostsForSelectedOptions();
            updateProfileTable();

            updateRowHeights();
            rosterChanged = true;
        }
    }//GEN-LAST:event_jBtnAddActionPerformed

    private void jBtChangeOptionsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtChangeOptionsActionPerformed
        String oldCosts = lbCosts.getText();
        String unitname = Utils.getNameFromString((String) jComboUnit.getSelectedItem());
        OptionSelection os = new OptionSelection(xml, unitname, this);

        os.setModal(true);
        Point position = jTFSelectedOptions.getLocationOnScreen();
        position.x = (position.x + jTFSelectedOptions.getWidth()) - os.getWidth();
        position.y = (position.y + jTFSelectedOptions.getHeight());
        os.setSelectedOptions(jTFSelectedOptions.getText());

        os.setLocation(position);
        os.setVisible(true);
        if (os.apply) {
            jTFSelectedOptions.setText(os.getSelectedOptions());
            jTFSelectedOptions.setToolTipText(optionsToMultiline(os.getSelectedOptions()));
        } else {
            lbCosts.setText(oldCosts);
        }
        jTFSelectedOptions.setCaretPosition(0);
    }//GEN-LAST:event_jBtChangeOptionsActionPerformed

    private void jTFSelectedOptionsMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jTFSelectedOptionsMouseClicked
        if (evt.getClickCount() == 2) {
            jBtChangeOptions.doClick();
        }
    }//GEN-LAST:event_jTFSelectedOptionsMouseClicked

    private void jTextAmountStateChanged(javax.swing.event.ChangeEvent evt) {//GEN-FIRST:event_jTextAmountStateChanged
        calculateAndFixAmount();
    }//GEN-LAST:event_jTextAmountStateChanged

    private void tableRoosterMousePressed(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_tableRoosterMousePressed
        if (SwingUtilities.isRightMouseButton(evt)) {
            // get the coordinates of the mouse click
            Point p = evt.getPoint();

            // get the row index that contains that coordinate
            int rowNumber = tableRooster.rowAtPoint(p);

            // Get the ListSelectionModel of the JTable
            ListSelectionModel model = tableRooster.getSelectionModel();

            // set the selected interval of rows. Using the "rowNumber"
            // variable for the beginning and end selects only that one row.
            model.clearSelection();
            if (rowNumber >= 0) {
                model.setSelectionInterval(rowNumber, rowNumber);
            }
        } else if (SwingUtilities.isLeftMouseButton(evt)) {
            //do something on double click to one cell
            JTable table = (JTable) evt.getSource();
            Point p = evt.getPoint();
            int row = table.rowAtPoint(p);
            int column = table.columnAtPoint(p);
            if (evt.getClickCount() == 2 && row >= 0 && column == 7) {
                String nickname = RosterChecks.multilineToOptions((String) ((DefaultTableModel) table.getModel()).getValueAt(row, column));
                String resultComment = (String) JOptionPane.showInputDialog(this, "Comment", "Enter comment", JOptionPane.OK_CANCEL_OPTION, null, null, nickname);
                if (resultComment != null) {
                    table.getModel().setValueAt("<html><i>" + resultComment + "</i></html>", row, column);
                    rosterChanged = true;
                }
            }
        }
    }//GEN-LAST:event_tableRoosterMousePressed

    private void jBtErrorActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtErrorActionPerformed
        ShowMessages sm = new ShowMessages(this, true);
        sm.setTitle("Rostercheck errors");
        sm.setWindowTitle("Rostercheck errors");
        sm.setTitleLabel("Errors on roster validation:");
        sm.setMessage(Utils.fastReplace(errorText.toString(), "\n", "<br>"));
        sm.setLocationRelativeTo(this);
        sm.setVisible(true);
        sm.dispose();
    }//GEN-LAST:event_jBtErrorActionPerformed

    private void jPanel4MouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jPanel4MouseEntered
    }//GEN-LAST:event_jPanel4MouseEntered

    private void jPanel4MouseExited(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jPanel4MouseExited
    }//GEN-LAST:event_jPanel4MouseExited

    private void jBtnPointsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnPointsActionPerformed
        JSpinner pointsSpinner = new JSpinner(
                new SpinnerNumberModel(maxRosterPoints, 0.0, Double.MAX_VALUE, 100.0));
        DecimalFormat pointsFormat = new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.US));
        pointsFormat.setGroupingUsed(false);
        NumberFormatter pointsFormatter = new NumberFormatter(pointsFormat) {
            @Override
            public Object stringToValue(String text) throws ParseException {
                String normalized = text.trim();
                if (normalized.indexOf(',') >= 0 && normalized.indexOf('.') >= 0) {
                    throw new ParseException("Use either a comma or a period as the decimal separator.", 0);
                }
                normalized = normalized.replace(',', '.');
                ParsePosition position = new ParsePosition(0);
                Number parsed = pointsFormat.parse(normalized, position);
                if (parsed == null || position.getIndex() != normalized.length()) {
                    throw new ParseException("Invalid cost limit.", Math.max(position.getErrorIndex(), position.getIndex()));
                }
                return parsed.doubleValue();
            }
        };
        pointsFormatter.setValueClass(Double.class);
        pointsFormatter.setAllowsInvalid(true);
        JSpinner.NumberEditor pointsEditor = new JSpinner.NumberEditor(pointsSpinner);
        pointsEditor.getTextField().setFormatterFactory(new DefaultFormatterFactory(pointsFormatter));
        pointsEditor.getTextField().setColumns(10);
        pointsSpinner.setEditor(pointsEditor);
        int answer = JOptionPane.showConfirmDialog(
                this,
                new Object[]{"Maximum roster points (0 means no limit):", pointsSpinner},
                "Cost limit",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.QUESTION_MESSAGE);
        if (answer == JOptionPane.OK_OPTION) {
            try {
                pointsSpinner.commitEdit();
                double newLimit = ((Number) pointsSpinner.getValue()).doubleValue();
                if (!Double.isFinite(newLimit) || newLimit < 0.0) {
                    throw new IllegalArgumentException("Enter a finite, non-negative number.");
                }
                maxRosterPoints = newLimit;
                jBtnPoints.setText(Double.toString(newLimit) + " p");
                recalculateRooster();
            } catch (java.text.ParseException | IllegalArgumentException e) {
                JOptionPane.showMessageDialog(
                        this,
                        "Please enter a valid, non-negative number.",
                        "Invalid cost limit",
                        JOptionPane.WARNING_MESSAGE);
            }
        }
    }//GEN-LAST:event_jBtnPointsActionPerformed

    private void jBtnViewRosterActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnViewRosterActionPerformed
        if (tableRooster.getModel().getRowCount() > 0) {
            try {
                String html = "";
                html = getNewHTMLContent(true, true, true);

                File tempFile = File.createTempFile("ac_html_", ".html");
                tempFile.deleteOnExit();
                try (BufferedWriter writer = new BufferedWriter(new FileWriter(tempFile))) {
                    writer.write(html);
                    writer.close();
                }

                if (Desktop.isDesktopSupported()) {
                    Desktop.getDesktop().browse(tempFile.toURI());
                } else {
                    JOptionPane.showMessageDialog(frame, "Desktop API is not supported on your system.\n\nPlease save roster as HTML and open it in a browser.", "Dialog", JOptionPane.INFORMATION_MESSAGE);
                }

            } catch (IOException ex) {
            }
        }
    }//GEN-LAST:event_jBtnViewRosterActionPerformed

    private void jBtnPDFActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnPDFActionPerformed
        if (tableRooster.getModel().getRowCount() > 0) {
            String html = getNewHTMLContent(true, false, false);

            JFileChooser fileChooser = new JFileChooser();
            fileChooser.setCurrentDirectory(new File("."));
            fileChooser.setFileFilter(new FileFilter() {

                @Override
                public boolean accept(File f) {
                    if (f.isDirectory()) {
                        return true;
                    } else {
                        return StringUtils.lowerCase(f.getName()).endsWith(".pdf");
                    }
                }

                @Override
                public String getDescription() {
                    return "PDF Documents (*.pdf)";
                }
            });
            if (fileChooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                try {
                    String fileName = fileChooser.getSelectedFile().getPath();
                    if (!StringUtils.lowerCase(fileName).endsWith(".pdf")) {
                        fileName = fileName + ".pdf";
                    }

                    File save = new File(fileName);
                    if (!confirmOverwrite(save)) {
                        return;
                    }

                    PDFRoster pdf = new PDFRoster();
                    byte[] pdfDocument = pdf.generateHtmlToPdf(html);

                    writeFileAtomically(save, pdfDocument);
                    if (Desktop.isDesktopSupported()) {
                        Desktop desktop = Desktop.getDesktop();
                        if (desktop.isSupported​(Desktop.Action.BROWSE)) {
                            int ask = JOptionPane.showConfirmDialog(this, "Should PDF-Roster now be opened on your system?", "Display PDF-Roster", JOptionPane.YES_NO_OPTION);
                            if (ask == JOptionPane.YES_OPTION) {
                                desktop.browse(save.toURI());
                            }
                        }
                    }
                } catch (Exception eee) {
                    JOptionPane.showMessageDialog(frame, eee.getMessage(), "Dialog", JOptionPane.ERROR_MESSAGE);
                    Utils.logException(logErrors, eee);
                }

            }

        }
    }//GEN-LAST:event_jBtnPDFActionPerformed

    private void jBtnCloudDownloadActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnCloudDownloadActionPerformed
        CreatorCloudDownload ccd = new CreatorCloudDownload(xml.getArmyName());
        ccd.setModal(true);
        ccd.setVisible(true);
        String downloadedFile = ccd.downloadedFile;
        ccd.dispose();
        System.gc();

        if (!downloadedFile.isEmpty()) {
            loadFile(downloadedFile);
        }
    }//GEN-LAST:event_jBtnCloudDownloadActionPerformed

    private void jBtnCreatorCloudMessageActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnCreatorCloudMessageActionPerformed
        ccm.loadSettings();
        ccm.setVisible(true);
    }//GEN-LAST:event_jBtnCreatorCloudMessageActionPerformed

    private void jBtnCreatorCloudSettingsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnCreatorCloudSettingsActionPerformed
        SaveCloudUserData scud = new SaveCloudUserData(this, true);
        scud.setVisible(true);
    }//GEN-LAST:event_jBtnCreatorCloudSettingsActionPerformed

    private void jBtnDownActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnDownActionPerformed
        if (tableRooster.getSelectedRow() > -1) {
            if (tableRooster.getModel().getRowCount() > 0) {
                try {
                    DefaultTableModel model = (DefaultTableModel) tableRooster.getModel();
                    int[] rows = tableRooster.getSelectedRows();
                    String uuid = RosterChecks.multilineToOptions((String) ((DefaultTableModel) tableRooster.getModel()).getValueAt(rows[0], 5));
                    String respid = "";
                    try {
                        respid = RosterChecks.multilineToOptions((String) ((DefaultTableModel) tableRooster.getModel()).getValueAt(rows[0], 6));
                    } catch (Exception ex) {
                        Utils.logException(logErrors, ex);
                    }
                    if (!respid.isEmpty()) {
                        uuid = respid;
                    }
                    ArrayList<Integer> units = getUnitGroup(uuid);
                    String ruid = RosterChecks.multilineToOptions((String) ((DefaultTableModel) tableRooster.getModel()).getValueAt(units.get(units.size() - 1) + 1, 5));
                    ArrayList<String> targetUnitgroup = getUnitGroupRecursive(ruid);

                    model.moveRow(units.get(0), units.get(units.size() - 1), units.get(0) + targetUnitgroup.size());
                    tableRooster.setRowSelectionInterval(units.get(0) + 1, units.get(0) + targetUnitgroup.size());
                    updateRowHeights();
                    rosterChanged = true;
                } catch (Exception e) {
                    Utils.logException(logErrors, e);
                }
            }
        }
    }//GEN-LAST:event_jBtnDownActionPerformed

    private void jBtnUpActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnUpActionPerformed
        if (tableRooster.getSelectedRow() > -1) {
            if (tableRooster.getModel().getRowCount() > 0) {
                try {
                    DefaultTableModel model = (DefaultTableModel) tableRooster.getModel();
                    int[] rows = tableRooster.getSelectedRows();
                    String uuid = RosterChecks.multilineToOptions((String) ((DefaultTableModel) tableRooster.getModel()).getValueAt(rows[0], 5));
                    String respid = "";
                    try {
                        respid = RosterChecks.multilineToOptions((String) ((DefaultTableModel) tableRooster.getModel()).getValueAt(rows[0], 6));
                    } catch (Exception ex) {
                        Utils.logException(logErrors, ex);
                    }
                    if (!respid.isEmpty()) {
                        uuid = respid;
                    }
                    ArrayList<Integer> units = getUnitGroup(uuid);
                    String ruid = RosterChecks.multilineToOptions((String) ((DefaultTableModel) tableRooster.getModel()).getValueAt(units.get(0) - 1, 5));
                    ArrayList<String> targetUnitgroup = getUnitGroupRecursive(ruid);

                    model.moveRow(units.get(0), units.get(units.size() - 1), units.get(0) - targetUnitgroup.size());
                    tableRooster.setRowSelectionInterval(units.get(0) - 1, units.get(0) - targetUnitgroup.size());
                    updateRowHeights();
                    rosterChanged = true;
                } catch (Exception e) {
                }
            }
        }
    }//GEN-LAST:event_jBtnUpActionPerformed

    private void jBtnNewUnitActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnNewUnitActionPerformed
        jBtnAdd.setEnabled(true);
        jBtnReplace.setEnabled(false);
        tableRooster.clearSelection();
        if (jComboUnit.getModel().getSize() > 0) {
            calculateCostsForSelectedOptions();
        }
    }//GEN-LAST:event_jBtnNewUnitActionPerformed

    private void jBtnUndoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnUndoActionPerformed
        loadStatus();
    }//GEN-LAST:event_jBtnUndoActionPerformed

    private void jBtnRemoveActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnRemoveActionPerformed
        int firstSelected = -1;
        if (tableRooster.getSelectedRow() > -1) {
            saveStatus();
            String id;
            String respid = "";
            id = RosterChecks.multilineToOptions((String) ((DefaultTableModel) tableRooster.getModel()).getValueAt(tableRooster.getSelectedRow(), 5));
            try {
                respid = RosterChecks.multilineToOptions((String) ((DefaultTableModel) tableRooster.getModel()).getValueAt(tableRooster.getSelectedRow(), 6));
            } catch (Exception e) {
                Utils.logException(logErrors, e);
            }

            ArrayList<String> targetUnitgroup;
            if (respid.isEmpty()) {
                targetUnitgroup = getUnitGroupRecursive(id);
            } else {
                targetUnitgroup = getUnitGroupRecursive(respid);
            }

            tableRooster.getSelectionModel().setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);

            firstSelected = tableRooster.getSelectedRow();
            for (int i = 0; i < ((DefaultTableModel) tableRooster.getModel()).getRowCount(); i++) {
                String uuid = RosterChecks.multilineToOptions((String) ((DefaultTableModel) tableRooster.getModel()).getValueAt(i, 5));
                if (targetUnitgroup.indexOf(uuid) != -1) {
                    if (i < firstSelected) {
                        firstSelected = i;
                    }
                    tableRooster.getSelectionModel().addSelectionInterval(i, i);
                }
            }

        }

        boolean doDelete = true;
        if (tableRooster.getSelectedRowCount() > 1) {
            int ask = JOptionPane.showConfirmDialog(new JFrame(), "You have selected a unit group with attachments.\nComplete group (" + tableRooster.getSelectedRowCount() + " units) will be deleted.\n\nAre you sure?", "Dialog", JOptionPane.YES_NO_OPTION);
            if (ask == JOptionPane.NO_OPTION) {
                doDelete = false;
            }
        }

        while (tableRooster.getSelectedRow() > -1 && doDelete) {
            ((DefaultTableModel) tableRooster.getModel()).removeRow(tableRooster.getSelectedRow());
        }

        if (firstSelected > -1) {
            tableRooster.getSelectionModel().setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            tableRooster.getSelectionModel().clearSelection();
        }

        if (tableRooster.getRowCount() == 0) {
            jBtError.setVisible(false);
            jLbError.setVisible(false);
        }

        recalculateRooster();
        jBtnNewUnit.doClick();
        rosterChanged = true;
    }//GEN-LAST:event_jBtnRemoveActionPerformed

    private void jBtnHTMLActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnHTMLActionPerformed
        if (tableRooster.getModel().getRowCount() > 0) {
            String html = "";

            html = getNewHTMLContent(true, true, true);

            JFileChooser fileChooser = new JFileChooser();
            fileChooser.setCurrentDirectory(new File("."));
            fileChooser.setFileFilter(new FileFilter() {

                @Override
                public boolean accept(File f) {
                    if (f.isDirectory()) {
                        return true;
                    } else {
                        return StringUtils.lowerCase(f.getName()).endsWith(".html");
                    }
                }

                @Override
                public String getDescription() {
                    return "HTML Documents (*.html)";
                }
            });
            if (fileChooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                try {
                    String fileName = fileChooser.getSelectedFile().getPath();
                    if (!StringUtils.lowerCase(fileName).endsWith(".html")) {
                        fileName = fileName + ".html";
                    }

                    File save = new File(fileName);
                    if (!confirmOverwrite(save)) {
                        return;
                    }

                    writeFileAtomically(save, html.getBytes(StandardCharsets.UTF_8));
                    if (Desktop.isDesktopSupported()) {
                        Desktop desktop = Desktop.getDesktop();
                        if (desktop.isSupported​(Desktop.Action.BROWSE)) {
                            int ask = JOptionPane.showConfirmDialog(this, "Should HTML-Roster now be opened in your web browser?", "Display HTML-Roster", JOptionPane.YES_NO_OPTION);
                            if (ask == JOptionPane.YES_OPTION) {
                                desktop.browse(save.toURI());
                            }
                        }
                    }
                } catch (Exception eee) {
                    JOptionPane.showMessageDialog(frame, eee.getMessage(), "Dialog", JOptionPane.ERROR_MESSAGE);
                    Utils.logException(logErrors, eee);
                }

            }
        }
    }//GEN-LAST:event_jBtnHTMLActionPerformed

    private void jBtnTextActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnTextActionPerformed
        if (tableRooster.getModel().getRowCount() > 0) {
            getTextChart();
        }
    }//GEN-LAST:event_jBtnTextActionPerformed

    private void jBtnBBcodeActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnBBcodeActionPerformed
        if (tableRooster.getModel().getRowCount() > 0) {
            getBBcode();
        }
    }//GEN-LAST:event_jBtnBBcodeActionPerformed

    private void jBtnSaveActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnSaveActionPerformed
        if (tableRooster.getModel().getRowCount() > 0) {
            JFileChooser fc = new JFileChooser();
            fc.setSelectedFile(new File(lastOpenedFile));
            fc.setCurrentDirectory(new File(lastLoadSaveDirectory));
            fc.setFileFilter(new FileFilter() {

                @Override
                public boolean accept(File f) {
                    if (f.isDirectory()) {
                        return true;
                    } else {
                        return StringUtils.lowerCase(f.getName()).endsWith(".rst");
                    }
                }

                @Override
                public String getDescription() {
                    return "ArmyCreator Documents (*.rst)";
                }
            });

            int returnVal = fc.showSaveDialog(this);
            if (returnVal == JFileChooser.APPROVE_OPTION) {
                lastLoadSaveDirectory = fc.getCurrentDirectory().getPath();
                try {
                    String fileName = fc.getSelectedFile().getPath();
                    if (!StringUtils.lowerCase(fileName).endsWith(".rst")) {
                        fileName = fileName + ".rst";
                    }

                    File save = new File(fileName);
                    if (!confirmOverwrite(save)) {
                        return;
                    }
                    writeFileAtomically(save, createRST().getBytes(StandardCharsets.UTF_8));
                    rosterChanged = false;
                    deleteStatus();
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(frame, e.getMessage(), "Dialog", JOptionPane.ERROR_MESSAGE);
                    Utils.logException(logErrors, e);
                }
            }
        }
    }//GEN-LAST:event_jBtnSaveActionPerformed

    private void jBtnLoadActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnLoadActionPerformed
        if (!confirmRosterSave()) {
            return;
        }

        JFileChooser fc = new JFileChooser();
        fc.setCurrentDirectory(new File(lastLoadSaveDirectory));
        fc.setFileFilter(new FileFilter() {

            @Override
            public boolean accept(File f) {
                if (f.isDirectory()) {
                    return true;
                } else {
                    return StringUtils.lowerCase(f.getName()).endsWith(".rst");
                }
            }

            @Override
            public String getDescription() {
                return "ArmyCreator Documents (*.rst)";
            }
        });

        int returnVal = fc.showOpenDialog(this);
        if (returnVal == JFileChooser.APPROVE_OPTION) {
            lastLoadSaveDirectory = fc.getCurrentDirectory().getPath();
            final String fileName = fc.getSelectedFile().getPath();

            final JDialog loading = new JDialog(this);
            JPanel p1 = new JPanel(new BorderLayout());
            Icon icon = new ImageIcon(iconPath + "wait.gif");

            //JLabel label = new JLabel(new ImageIcon(iconPath + "wait.gif"));
            JLabel label = new JLabel(icon);

            p1.add(label, BorderLayout.CENTER);

            loading.setName(fileName);
            loading.setUndecorated(true);
            loading.getContentPane().add(p1);
            loading.pack();
            loading.setLocationRelativeTo(this);
            loading.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
            loading.setModal(true);
            try {
                label.setOpaque(true);
                p1.setOpaque(true);
                loading.setOpacity(new Float("0.7"));
            } catch (Exception e) {
                Utils.logException(logErrors, e);
            }

            SwingWorker<String, Void> worker = new SwingWorker<String, Void>() {
                @Override
                protected String doInBackground() throws IOException {
                    return new String(Files.readAllBytes(Paths.get(fileName)), StandardCharsets.UTF_8);
                }

                @Override
                protected void done() {
                    try {
                        String data = get();
                        runListener = false;
                        lastOpenedFile = fileName;
                        loadFile(data);
                        updateRowHeights();
                        saveStatus();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        Utils.logException(logErrors, e);
                        JOptionPane.showMessageDialog(CreateWindow.this, e.getMessage(), "Unable to load roster", JOptionPane.ERROR_MESSAGE);
                    } catch (ExecutionException e) {
                        Utils.logException(logErrors, e);
                        Throwable cause = e.getCause();
                        String message = cause == null ? e.getMessage() : cause.getMessage();
                        JOptionPane.showMessageDialog(CreateWindow.this, message, "Unable to load roster", JOptionPane.ERROR_MESSAGE);
                    } catch (RuntimeException e) {
                        Utils.logException(logErrors, e);
                        JOptionPane.showMessageDialog(CreateWindow.this, e.getMessage(), "Unable to load roster", JOptionPane.ERROR_MESSAGE);
                    } finally {
                        runListener = true;
                        loading.dispose();
                    }
                }
            };
            worker.execute();
            try {
                loading.setVisible(true);
            } catch (Exception e) {
                //Utils.logException(logErrors, e);
            }
        }
    }//GEN-LAST:event_jBtnLoadActionPerformed

    private void jBtnCloudUploadActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnCloudUploadActionPerformed
        CreatorCloudUpload cc = new CreatorCloudUpload();
        cc.setContentHTML(getNewHTMLContent(true, true, true));
        cc.setContentRST(createRST());
        cc.setModal(true);
        cc.setVisible(true);
    }//GEN-LAST:event_jBtnCloudUploadActionPerformed

    private void jCbArmySelectionActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jCbArmySelectionActionPerformed
        if (!confirmRosterSave()) {
            return;
        }

        saveStatus();
        this.setVisible(false);

        ArmySelection sa = new ArmySelection(null, true);
        sa.setVisible(true);
        String selectedArmy = sa.result;
        sa.dispose();
        System.gc();

        if (!selectedArmy.isEmpty()) {
            //reuse old window instead of creating new one
            lastOpenedFile = "";
            resetWindow(selectedArmy);
            this.setVisible(true);
            doMailCheck();
        } else {
            this.setVisible(true);
            doMailCheck();
        }
    }//GEN-LAST:event_jCbArmySelectionActionPerformed

    private void jBtnCloseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnCloseActionPerformed
        closeApplication();
    }//GEN-LAST:event_jBtnCloseActionPerformed

    /**
     * Loads roster text into the editor after checking its datafile identity.
     * @param data serialized roster text
     * @return an empty string on success or a message indicating why loading stopped
     */
    public String loadFile(String data) {
        boolean tmpRosterTableTooptip = rosterTableTooptip;
        rosterTableTooptip = false;

        ((DefaultTableModel) tableRooster.getModel()).setRowCount(0);
        tableRooster.setVisible(false);
        for (String line : data.split("\n")) {
            if (!line.trim().isEmpty() && !line.startsWith("###") && !line.startsWith("$$$")) {
                line = removeSpecialCharacters(line);
                String[] fields = Utils.parseRosterFields(line);
                String unitName = fields[1];
                Vector<String> roosterRow = RosterTableFormat.importRow(fields);

                if (!xml.getBasicModelsForUnit(unitName).equals("0")) {
                    ((DefaultTableModel) tableRooster.getModel()).addRow(roosterRow);
                }
            } else if (line.startsWith("###")) {
                String armyName = Utils.fastReplace(line, "###", "").trim();
                if (!armyName.equals(xml.getArmyName())) {
                    int ask = JOptionPane.showConfirmDialog(new JFrame(), "You are trying to open a \"" + armyName + "\" roster with \"" + xml.getArmyName() + "\" datafile!\nLoad anyway?", "Warning", JOptionPane.YES_NO_OPTION);
                    if (ask == JOptionPane.NO_OPTION) {
                        return "";
                    }
                }
            } else if (line.startsWith("$$$")) {
                maxRosterPoints = Double.parseDouble(StringUtils.replace(line, "$$$", "").trim());
                //jBtnPoints.setText("Cost limit: " + maxRosterPoints + "p");
                jBtnPoints.setText(maxRosterPoints + " p");
            }

        }
        tableRooster.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        resizeColumnWidth(tableRooster, roosterTableMinWidth, true);
        recalculateRooster();
        updateRowHeights();
        tableRooster.setVisible(true);
        rosterChanged = false;

        rosterTableTooptip = tmpRosterTableTooptip;
        return "";

    }

    /**
     * Loads the selected roster row into the unit and option editing controls.
     */
    public void editSelectedUnit() {
        if (tableRooster.getSelectedRow() > -1) {
            checksEnabled = false;
            String type = RosterChecks.multilineToOptions((String) ((DefaultTableModel) tableRooster.getModel()).getValueAt(tableRooster.getSelectedRow(), 0));
            String unitname = RosterChecks.multilineToOptions((String) ((DefaultTableModel) tableRooster.getModel()).getValueAt(tableRooster.getSelectedRow(), 1));
            String amount = RosterChecks.multilineToOptions((String) ((DefaultTableModel) tableRooster.getModel()).getValueAt(tableRooster.getSelectedRow(), 2));
            String options = RosterChecks.multilineToOptions((String) ((DefaultTableModel) tableRooster.getModel()).getValueAt(tableRooster.getSelectedRow(), 3));
            String costs = RosterChecks.multilineToOptions((String) ((DefaultTableModel) tableRooster.getModel()).getValueAt(tableRooster.getSelectedRow(), 4));

            String comboName;

            if (Double.parseDouble(xml.getNxCostForUnit(unitname)) > 0.0) {
                comboName = Utils.HTML_UNIT_NX_PREFIX + unitname + " @ " + xml.getBasicCostsForUnit(unitname) + " + Nx " + xml.getNxCostForUnit(unitname) + Utils.HTML_UNIT_NX_SUFIX;
            } else {
                comboName = Utils.HTML_UNIT_NORMAL_PREFIX + unitname + " @ " + xml.getBasicCostsForUnit(unitname) + Utils.HTML_UNIT_NORMAL_SUFIX;
            }

            select_default_options = false;
            jTFSelectedOptions.setText("");
            jTFSelectedOptions.setToolTipText("");

            jComboType.setSelectedIndex(((DefaultComboBoxModel) jComboType.getModel()).getIndexOf(type));
            jComboUnit.setSelectedIndex(((DefaultComboBoxModel) jComboUnit.getModel()).getIndexOf(comboName));

            boolean checks = cbAutomaticChecks.isSelected();
            boolean ruleChecks = cbRuleBasedChecks.isSelected();
            cbAutomaticChecks.setSelected(false);
            cbRuleBasedChecks.setSelected(false);

            jTFSelectedOptions.setText(options);
            jTFSelectedOptions.setToolTipText(optionsToMultiline(options));
            jTFSelectedOptions.setCaretPosition(0);
            updateProfileTable();

            cbAutomaticChecks.setSelected(checks);
            cbRuleBasedChecks.setSelected(ruleChecks);

            jTextAmount.setValue(Integer.parseInt(amount));
            lbCosts.setText(costs);

            jBtnAdd.setEnabled(false);
            jBtnReplace.setEnabled(true);
            select_default_options = true;
            checksEnabled = true;
        }
    }

    /**
     * Starts the roster editor with the default army datafile.
     *
     * Starts the roster editor with the default army datafile.
     * @param args command-line arguments (unused)
     */
    public static void main(String args[]) {
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;

                }
            }
        } catch (ClassNotFoundException | InstantiationException | IllegalAccessException | javax.swing.UnsupportedLookAndFeelException ex) {
            Utils.logException(true, ex);
        }

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(() -> {
            new CreateWindow("whce_empire").setVisible(true);
        });
    }

    /**
     * Parses an army unit description into its displayable options.
     * @param unitName name of the unit being checked or described
     * @return parsed option descriptions
     */
    public List<String> parseUnitDescription(String unitName) {
        String description = xml.getDescriptionForUnit(unitName);

        return Utils.parseDescriptionForOptions(description, xml);
    }

    /**
     * Checks whether the supplied path names an existing directory.
     * @param directoryPath path to check
     * @return whether the path exists and is a directory
     */
    public boolean isDirectoryExists(String directoryPath) {
        return Paths.get(directoryPath).toFile().isDirectory();
    }

    /**
     * Removes temporary roster backups created during the previous session.
     */
    public void deleteStatus() {
        try {
            File[] contents = new File("tmpRstBackup").listFiles();
            if (contents != null) {
                for (File f : contents) {
                    if (!Files.isSymbolicLink(f.toPath())) {
                        f.delete();
                    }
                }
            }
            Paths.get("tmpRstBackup").toFile().delete();
        } catch (Exception e) {
        }
    }

    /**
     * Writes the current roster to a temporary recovery backup.
     */
    public void saveStatus() {
        String armyName = xml.getArmyName();
        if (!isDirectoryExists("tmpRstBackup")) {
            new File("tmpRstBackup").mkdirs();
        }

        if (Paths.get("tmpRstBackup/" + armyName + ".rst").toFile().exists()) {
            Paths.get("tmpRstBackup/" + armyName + ".rst").toFile().delete();
        }

        try {
            Files.write(Paths.get("tmpRstBackup/" + armyName + ".rst"), createRST().getBytes(StandardCharsets.UTF_8), StandardOpenOption.CREATE);
        } catch (Exception e) {
        }

    }

    /**
     * Restores a saved temporary roster backup when one exists.
     */
    public void loadStatus() {
        String armyName = xml.getArmyName();
        if (Paths.get("tmpRstBackup/" + armyName + ".rst").toFile().exists()) {
            String data = readFile("tmpRstBackup/" + armyName + ".rst");
            loadFile(data);
            updateRowHeights();
        }

    }

    /**
     * Offers to restore a roster backup left by an earlier application session.
     */
    public final void checkStatus() {
        String armyName = xml.getArmyName();
        if (Paths.get("tmpRstBackup/" + armyName + ".rst").toFile().exists()) {

            int ask = JOptionPane.showConfirmDialog(new JFrame(), "Old backup from last ArmyCreator session found.\nDo you want to load now?", "Dialog", JOptionPane.YES_NO_OPTION);
            if (ask == JOptionPane.YES_OPTION) {
                String data = readFile("tmpRstBackup/" + armyName + ".rst");
                loadFile(data);
                updateRowHeights();
            }
        }
    }

    /**
     * Builds the cache key for an option description in the specified unit.
     * @param options selected equipment options
     * @param unitName name of the unit being checked or described
     * @return cache key for the option description
     */
    public String generateHtmlItemDescHashKey(String options, String unitName) {
        return options + "_" + unitName;
    }

    /**
     * Looks up a cached HTML item description by key.
     * @param key cache or property key
     * @return cached HTML value, or {@code null} if absent
     */
    public String getHtmlItemDescHashValue(String key) {
        String resultHashValue;
        resultHashValue = htmlItemDesc.get(key);

        if (resultHashValue == null) {
            resultHashValue = "";
        }

        return resultHashValue;
    }

    /**
     * Stores an HTML item description in the editor cache.
     * @param key cache or property key
     * @param value HTML value to store
     */
    public void putHtmlItemDescKeyValue(String key, String value) {
        htmlItemDesc.put(key, value);
    }

    /**
     * Returns cached or generated HTML descriptions for the supplied options.
     * @param options selected equipment options
     * @param unitName name of the unit being checked or described
     * @return HTML-formatted item description
     */
    public String getHtmlItemDesc(String options, String unitName) {
        StringBuilder sb = new StringBuilder();
        String cacheKey = generateHtmlItemDescHashKey(options, unitName);
        String search = getHtmlItemDescHashValue(cacheKey);

        if (!search.isEmpty()) {
            sb.append(search);
        } else {
            List<String> standardOptions = Utils.parseDescriptionForOptions(xml.getDescriptionForUnit(unitName), xml);
            Set<String> knownStandardOptions = new HashSet<>(standardOptions);

            String mount = Utils.getMountFromOptionsList(unitName, optionsToList(options), xml);
            if (!mount.isEmpty()) {
                List<String> mountOptions = Utils.parseDescriptionForOptions(xml.getDescriptionForMount(mount), xml);
                for (String mOption : mountOptions) {
                    if (knownStandardOptions.add(mOption)) {
                        standardOptions.add(mOption);
                    }
                }
            }

            final String htmlHeader = "<html><head><style>tr, th, td{border: 1px solid orange;}</style></head>";
            sb.append(htmlHeader);

            StringBuilder sbOptions = new StringBuilder(options);
            Set<String> knownOptions = new HashSet<>();
            Map<String, String> itemDescriptions = new HashMap<>();
            Map<String, List<String>> parsedItemOptions = new HashMap<>();
            for (String option : StringUtils.split(options, ";")) {
                knownOptions.add(option);
            }
            for (String sOption : standardOptions) {
                sbOptions.append(sOption).append(";");
                knownOptions.add(sOption);
            }

            for (String option : StringUtils.split(sbOptions.toString(), ";")) {
                String itemDescription = itemDescriptions.computeIfAbsent(option, xml::getItemDescription);
                List<String> optionOptions = parsedItemOptions.computeIfAbsent(
                        option,
                        key -> Utils.parseDescriptionForOptions(Utils.removeHtmlParts(itemDescription), xml));
                for (String toCheck : optionOptions) {
                    if (!itemDescriptions.computeIfAbsent(toCheck, xml::getItemDescription).isEmpty()
                            && knownOptions.add(toCheck)
                            && sbOptions.indexOf(toCheck) == -1) {
                        sbOptions.append(toCheck).append(";");
                    }
                }

            }

            options = sbOptions.toString();

            for (String part : StringUtils.split(options, ";")) {
                final String lowerCasePart = StringUtils.lowerCase(part);
                if (!part.isEmpty() && !lowerCasePart.equals(Utils.getTextForChampion(xml.getLanguage())) && !lowerCasePart.equals(Utils.getTextForMusician(xml.getLanguage())) && !lowerCasePart.equals(Utils.getTextForStandard(xml.getLanguage())) && !lowerCasePart.equals("general")) {
                    String option = Utils.getDescriptionFromOption(part);
                    String desc = itemDescriptions.computeIfAbsent(option, xml::getItemDescription);
                    String mountProfile = "";

                    if (desc.isEmpty()) {
                        mountProfile = Utils.getMountHtmlProfileTooltip(option, xml, options);
                        if (mountProfile.length() > 0) {
                            desc = xml.getDescriptionForMount(option);
                        }
                    }

                    if (!desc.trim().isEmpty() || !mountProfile.isEmpty()) {
                        desc = Utils.fastReplace(desc, " - ", "<br>- ");
                        desc = Utils.fastReplace(desc, "\n", "<br>");

                        StringBuilder sbDesc = new StringBuilder();
                        int i = 0;

                        for (String partDesc : desc.split(" ")) {
                            i = i + partDesc.length();
                            if (StringUtils.lowerCase(partDesc).indexOf("<br>") != -1) {
                                int o = StringUtils.lowerCase(partDesc).indexOf("<br>");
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

                        String tooltip = "<b><u>" + option + "</u></b><br>";

                        if (!sb.toString().equals(htmlHeader)) {
                            sb.append("<br>");
                        }
                        sb.append(tooltip);

                        if (!mountProfile.isEmpty()) {
                            sb.append(mountProfile).append("<br>");
                        }
                        if (!desc.isEmpty()) {
                            sb.append("").append(sbDesc).append("<br>");
                        }
                    }
                }
            }
            sb.append("</html>");
            putHtmlItemDescKeyValue(cacheKey, sb.toString());
        }

        return sb.toString().replace("<br><br><br>", "<br><br>");
    }

    /**
     * Builds the HTML tooltip text for the hovered roster cell.
     * @param cell hovered table cell coordinates
     * @return tooltip HTML, or {@code null} when the cell has no tooltip
     */
    private String getRosterTooltipText(Point cell) {
        int modelRow = tableRooster.convertRowIndexToModel(cell.x);
        String unitName = RosterChecks.multilineToOptions(
                (String) tableRooster.getModel().getValueAt(modelRow, 1));
        String options = RosterChecks.multilineToOptions(
                (String) tableRooster.getModel().getValueAt(modelRow, 3));
        String tooltip = getHtmlItemDesc(options, unitName).trim();
        return !options.isEmpty() || tooltip.length() > 13 ? tooltip : "";
    }

    /**
     * Paints the editor background using the shared application background style.
     * @param grphcs graphics context used for painting
     * @param width component width in pixels
     * @param height component height in pixels
     */
    public static void doBackground(Graphics grphcs, int width, int height) {
        Point2D center = new Point2D.Float(50, 50);
        float radius = 35;
        Point2D focus = new Point2D.Float(40, 40);
        float[] dist = {0.0f, 0.2f, 1.0f};
        Color[] colors = {new Color(214, 217, 223), new Color(235, 235, 235), new Color(214, 217, 223)};
        RadialGradientPaint p = new RadialGradientPaint(center, radius, focus, dist, colors, CycleMethod.REFLECT);
        Graphics2D g2d = (Graphics2D) grphcs;
        g2d.setPaint(p);
        g2d.fillRect(0, 0, width, height);
        g2d.fillRect(0, 0, width, height);
    }

    class RowRenderer extends DefaultTableCellRenderer {

        final Color lightRed = new Color(250, 41, 41);
        final Color lightRedSelected = new Color(250, 204, 204);
        final Color colorForegroundSelected = new Color(255, 255, 255);
        final Color colortBackgroundSelected = new Color(57, 105, 138);
        private TableModel metadataModel;
        private volatile boolean metadataDirty = true;
        private Color[] rowColors = new Color[0];
        private boolean[] rowsWithAttachments = new boolean[0];
        private final TableModelListener metadataListener = (TableModelEvent event) -> metadataDirty = true;

        /**
         * Refreshes metadata used to render the roster table rows.
         * @param table table whose rows or columns are processed
         */
        private void updateRowMetadata(JTable table) {
            TableModel model = table.getModel();
            if (metadataModel != model) {
                if (metadataModel != null) {
                    metadataModel.removeTableModelListener(metadataListener);
                }
                metadataModel = model;
                metadataModel.addTableModelListener(metadataListener);
                metadataDirty = true;
            }

            int rowCount = table.getRowCount();
            if (!metadataDirty && rowColors.length == rowCount && rowsWithAttachments.length == rowCount) {
                return;
            }

            rowColors = new Color[rowCount];
            rowsWithAttachments = new boolean[rowCount];
            String[] ids = new String[rowCount];
            String[] refids = new String[rowCount];
            int idColumn = -1;
            int refidColumn = -1;
            try {
                idColumn = table.getColumnModel().getColumnIndex("id");
                refidColumn = table.getColumnModel().getColumnIndex("refid");
            } catch (Exception e) {
                Utils.logException(logErrors, e);
            }

            Set<String> attachmentRefIds = new HashSet<>();
            for (int row = 0; row < rowCount; row++) {
                ids[row] = idColumn < 0 ? "" : getCellOptions(table, row, idColumn);
                refids[row] = refidColumn < 0 ? "" : getCellOptions(table, row, refidColumn);
                if (!refids[row].isEmpty()) {
                    attachmentRefIds.add(refids[row]);
                }
            }

            Color rowColor = COLOR_ROW_2;
            for (int row = 0; row < rowCount; row++) {
                if (refids[row].isEmpty()) {
                    rowColor = rowColor == COLOR_ROW_2 ? COLOR_ROW_1 : COLOR_ROW_2;
                }
                rowColors[row] = rowColor;
                rowsWithAttachments[row] = !ids[row].isEmpty() && attachmentRefIds.contains(ids[row]);
            }
            metadataDirty = false;
        }

        /**
         * Extracts option text from a roster-table cell.
         * @param table table whose rows or columns are processed
         * @param row row index
         * @param column column index
         * @return option text stored in the specified cell
         */
        private String getCellOptions(JTable table, int row, int column) {
            try {
                return RosterChecks.multilineToOptions((String) table.getValueAt(row, column));
            } catch (Exception e) {
                Utils.logException(logErrors, e);
                return "";
            }
        }

        /**
         * Chooses the row color associated with the selected unit identifier.
         * @param table table whose rows or columns are processed
         * @param rowNo roster table row index
         * @return display color assigned to the specified roster row
         */
        public Color getColorForId(JTable table, int rowNo) {
            updateRowMetadata(table);
            return rowNo >= 0 && rowNo < rowColors.length ? rowColors[rowNo] : COLOR_ROW_2;
        }

        /**
         * Checks whether the specified roster row has attached units.
         * @param table table whose rows or columns are processed
         * @param rowNo roster table row index
         * @return whether the row has attached units
         */
        public boolean hasAttachments(JTable table, int rowNo) {
            updateRowMetadata(table);
            return rowNo >= 0 && rowNo < rowsWithAttachments.length && rowsWithAttachments[rowNo];
        }

        /**
         * Renders a roster cell with row status and attachment styling.
         * @param table table whose rows or columns are processed
         * @param value HTML value to store
         * @param isSelected whether the cell is selected
         * @param hasFocus whether the cell has focus
         * @param row row index
         * @param column column index
         * @return configured renderer component for the table cell
         */
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            JComponent comp = (JComponent) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            setVerticalAlignment(DefaultTableCellRenderer.TOP);

            boolean disabled = false;

            String respid = "";
            try {
                respid = RosterChecks.multilineToOptions((String) table.getModel().getValueAt(row, 6));
            } catch (Exception e) {
                Utils.logException(logErrors, e);
            }

            Color bgOld = getColorForId(table, row);

            if (isSelected) {
                setForeground(colorForegroundSelected);
                setBackground(colortBackgroundSelected);
            } else {
                setForeground(Color.BLACK);
                setBackground(bgOld);
            }

            String inactive = (String) table.getValueAt(row, 8);
            if (inactive != null && inactive.equals("X")) {
                disabled = true;
            }

            int lastColumn;
            if (table.getColumn("Comment").getWidth() == 0) {
                lastColumn = 4;
            } else {
                lastColumn = 7;
            }

            if (!respid.isEmpty()) {
                if (column == 0) {
                    comp.setBorder(BorderFactory.createMatteBorder(0, 3, 0, 0, lightRed));
                } else if (column == lastColumn) {
                    comp.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 3, lightRed));
                }
            } else if (hasAttachments(table, row)) {
                if (isSelected) {
                    setForeground(lightRedSelected);
                } else {
                    setForeground(lightRed);
                }
            } else {
                comp.setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));
            }

            if (disabled) {
                setForeground(Color.LIGHT_GRAY);
            }

            setToolTipText(null);
            return this;
        }
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnRecaltulateRooster;
    private javax.swing.JCheckBox cbAutomaticChecks;
    private javax.swing.JCheckBox cbRuleBasedChecks;
    private javax.swing.JButton jBtChangeOptions;
    public javax.swing.JButton jBtError;
    private javax.swing.JButton jBtnAdd;
    private javax.swing.JButton jBtnBBcode;
    private javax.swing.JButton jBtnClose;
    private javax.swing.JButton jBtnCloudDownload;
    private javax.swing.JButton jBtnCloudUpload;
    private javax.swing.JButton jBtnCreatorCloudMessage;
    private javax.swing.JButton jBtnCreatorCloudSettings;
    private javax.swing.JButton jBtnDown;
    private javax.swing.JButton jBtnHTML;
    private javax.swing.JButton jBtnLoad;
    private javax.swing.JButton jBtnNewUnit;
    private javax.swing.JButton jBtnPDF;
    private javax.swing.JButton jBtnPoints;
    private javax.swing.JButton jBtnRemove;
    public javax.swing.JButton jBtnReplace;
    private javax.swing.JButton jBtnSave;
    private javax.swing.JButton jBtnText;
    private javax.swing.JButton jBtnUndo;
    private javax.swing.JButton jBtnUp;
    private javax.swing.JButton jBtnViewRoster;
    private javax.swing.JButton jCbArmySelection;
    private javax.swing.JCheckBox jCbSortUnits;
    private javax.swing.JComboBox jComboType;
    private javax.swing.JComboBox jComboUnit;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel11;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JLabel jLbArmy;
    public javax.swing.JLabel jLbError;
    private javax.swing.JLabel jLbGameSystem;
    private javax.swing.JLabel jLbLRB;
    private javax.swing.JLabel jLbSlotsName;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JPanel jPanel4;
    private javax.swing.JPanel jPanel5;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JScrollPane jScrollPane3;
    private javax.swing.JScrollPane jScrollPane4;
    private javax.swing.JSeparator jSeparator1;
    private javax.swing.JTextArea jTACosts;
    public javax.swing.JTextField jTFSelectedOptions;
    private javax.swing.JTextArea jTaDescription;
    public javax.swing.JSpinner jTextAmount;
    public javax.swing.JLabel lbCosts;
    private javax.swing.JLabel lbPoComplete;
    private javax.swing.JLabel lbSlots;
    private javax.swing.JTable tableProfile;
    private javax.swing.JTable tableRooster;
    // End of variables declaration//GEN-END:variables

    class ComboBoxRenderer extends JLabel
            implements ListCellRenderer {

        private Font uhOhFont;

        /**
         * Creates the renderer used to display unit choices with their associated presentation.
         */
        public ComboBoxRenderer() {
            setOpaque(true);
            setHorizontalAlignment(CENTER);
            setVerticalAlignment(CENTER);
        }

        /**
         * Renders a unit chooser entry with its display text and status styling.
         * @param list list receiving the renderer
         * @param value HTML value to store
         * @param index entry index
         * @param isSelected whether the cell is selected
         * @param cellHasFocus whether the entry has focus
         * @return configured renderer component for the unit choice
         */
        @Override
        public Component getListCellRendererComponent(
                JList list,
                Object value,
                int index,
                boolean isSelected,
                boolean cellHasFocus) {
            //Get the selected index. (The index param isn't
            //always valid, so just use the value.)

            if (isSelected) {
                setBackground(new Color(57, 105, 138));
                setForeground(new Color(255, 255, 255));
            } else {
                //setBackground(new Color(255, 255, 255));
                setBackground(new Color(245, 245, 245));
                setForeground(new Color(0, 0, 0));
            }
            setFont(list.getFont());
            setText((String) value);
            return this;
        }
    }

    class UnitComboBoxRenderer extends DefaultListCellRenderer {

        /**
         * Renders a unit chooser entry with its display text and status styling.
         * @param list list receiving the renderer
         * @param value HTML value to store
         * @param index entry index
         * @param isSelected whether the cell is selected
         * @param cellHasFocus whether the entry has focus
         * @return configured renderer component for the unit choice
         */
        @Override
        public Component getListCellRendererComponent(JList list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
            JComponent cmp = (JComponent) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            //setBackground(new Color(255, 255, 255));
            setBackground(new Color(245, 245, 245));
            setForeground(new Color(0, 0, 0));
            if (isSelected) {
                setBackground(new Color(57, 105, 138));
                setForeground(new Color(255, 255, 255));
                if (-1 < index) {
                    list.setToolTipText(xml.getDescriptionForUnit(Utils.getNameFromString((String) value)));
                } else {
                    list.setToolTipText(null);
                }
            }
            return cmp;
        }
    }

}
