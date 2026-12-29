/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package ovaron.update;

import ovaron.ui.CreateWindow;
import ovaron.model.DataFilesInfo;
import ovaron.ui.JNewVersionDialog;
import ovaron.ui.ShowMessages;
import ovaron.cloud.TrippleDES;
import ovaron.util.Utils;

import ovaron.ArmyCreator;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.HeadlessException;
import java.awt.Image;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Properties;
import java.util.Vector;
import javax.swing.ImageIcon;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;
import static ovaron.ArmySelection.extractXmlTag;

/**
 * Dialog for reviewing and applying application datafile updates.
 *
 * <p>It coordinates remote version checks and downloads through
 * {@link ovaron.update.CheckInetConnection} and updates local data used by
 * {@link ovaron.model.XMLDatabase}.</p>
 */
public class GetUpdates extends javax.swing.JDialog {

    public static final String WEBSERVER_ADRESS = "http://www.armycreator.de/";
    public static final String WEBSERVER_ADRESS_HTTPS = "https://www.armycreator.de/";
    private static final int DOWNLOAD_SIZE_PARTIAL_XML = 2048;
    private static final int MAX_STRING_LENGTH = 100;
    private List<DataFilesInfo> datafiles;
    public boolean updateDone = false;
    String errorText = "";
    private boolean updatingChannelSelection;

    /**
     * Builds the updater dialog and initializes its application-specific controls.
     *
     * <p>Proxy and channel preferences are loaded from the runtime configuration
     * files; icon assets are resolved from the application's installed icon path.</p>
     *
     * @param parent owner window for this dialog
     * @param modal whether this dialog should block its owner
     */
    public GetUpdates(java.awt.Frame parent, boolean modal) {
        super(parent, modal);
        initComponents();
        ArmyCreator.setUI();
        ArmyCreator.setIcon(this);

        this.setLocationRelativeTo(null);
        this.setTitle("ArmyCreator v" + Utils.getDisplayVersion() + " Updatemanager");
        this.setResizable(false);
        jScrollPane2.getVerticalScrollBar().setUnitIncrement(5);

        ImageIcon iconAC;
        ImageIcon iconDataFile;
        ImageIcon iconExit;
        ImageIcon iconUpdateDataFile;
        ImageIcon iconAddDatafile;
        ImageIcon iconDeleteSelectedDatafiles;

        String iconPath = Utils.getIconDirectory();

        if ((new File(iconPath + "icon.png")).exists()) {
            iconAC = new ImageIcon(iconPath + "ArmyCreator.png");
            iconDataFile = new ImageIcon(iconPath + "create-chart.png");
            iconExit = new ImageIcon(iconPath + "application-exit.png");
            iconUpdateDataFile = new ImageIcon(iconPath + "document-save.png");
            iconAddDatafile = new ImageIcon(iconPath + "add.png");
            iconDeleteSelectedDatafiles = new ImageIcon(iconPath + "btn_no.png");
        } else {
            iconAC = new ImageIcon();
            iconDataFile = new ImageIcon();
            iconExit = new ImageIcon();
            iconUpdateDataFile = new ImageIcon();
            iconAddDatafile = new ImageIcon();
            iconDeleteSelectedDatafiles = new ImageIcon();
        }

        jBtnCheckUpdates.setIcon(CreateWindow.makeColorTransparent(Utils.resizeIcon(iconAC, 20, 16), Color.WHITE));
        jBtnCheckDataFiles.setIcon(Utils.resizeIcon(iconDataFile, 16, 16));
        jBtnclose.setIcon(Utils.resizeIcon(iconExit, 16, 16));
        jBtnUpdateSelectedDatafiles.setIcon(Utils.resizeIcon(iconUpdateDataFile, 16, 16));
        jBtnDeleteSelectedDatafiles.setIcon(Utils.resizeIcon(iconDeleteSelectedDatafiles, 16, 16));
        jBtnAddDatafile.setIcon(Utils.resizeIcon(iconAddDatafile, 16, 16));

        CreateWindow.addHoverToButton(jBtnCheckUpdates);
        CreateWindow.addHoverToButton(jBtnCheckDataFiles);
        CreateWindow.addHoverToButton(jBtnclose);
        CreateWindow.addHoverToButton(jBtnUpdateSelectedDatafiles);
        CreateWindow.addHoverToButton(jBtnDeleteSelectedDatafiles);
        CreateWindow.addHoverToButton(jBtnAddDatafile);

        loadSettings();
        jCBUpdateChannel.addActionListener(evt -> handleUpdateChannelSelection());
        updateChannelButtonText();

        if (isNewerACVersionAvaiable()) {
            jBtnCheckUpdates.setText("<html>Check for <b>ArmyCreator</b> updates -> <i><b>New Version available</i></b></html>");
        } else {
            jBtnCheckUpdates.setText("<html>Check for <b>ArmyCreator</b> updates</html>");
        }

        jScrollPane2.setVisible(false);
        jTbDatafiles.setVisible(false);
        jBtnUpdateSelectedDatafiles.setVisible(false);
        jBtnDeleteSelectedDatafiles.setVisible(false);
        this.setSize(856, 210);

    }

    /**
     * Selects the configured HTTP or HTTPS base URL for updater requests.
     *
     * @return server address selected by the HTTPS checkbox
     */
    private String getWebserverAddress() {
        if (jCBHttps.isSelected()) {
            return WEBSERVER_ADRESS_HTTPS;
        } else {
            return WEBSERVER_ADRESS;
        }
    }

    /**
     * Loads proxy and HTTPS preferences from {@code CreatorCloud.properties} under the runtime app path.
     */
    private void loadSettings() {
        Properties prop = new Properties();
        InputStream input = null;
        jCBUpdateChannel.setSelectedIndex(Utils.isBetaVersion() ? 1 : 0);

        try {
            TrippleDES td = new TrippleDES();
            input = new FileInputStream(Utils.getMainDirectory() + "CreatorCloud.properties");

            // load a properties file
            prop.load(input);

            jCBProxy.setSelected(Boolean.valueOf(Utils.getProperty(prop, "false", "useProxy")));
            jTFProxyIP.setText(Utils.getProperty(prop, "", "ip"));
            jTFProxyPort.setText(Utils.getProperty(prop, "", "port"));
            jCBHttps.setSelected(Boolean.valueOf(Utils.getProperty(prop, "true", "useHTTPS")));

        } catch (Exception ex) {
        } finally {
            if (input != null) {
                try {
                    input.close();
                } catch (IOException e) {
                }
            }
        }
    }

    /**
     * Sets the dialog's window icon and, when available, the macOS application dock icon.
     *
     * @param icon image to use for the dialog and supported desktop dock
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
        jBtnCheckUpdates = new javax.swing.JButton();
        jBtnCheckDataFiles = new javax.swing.JButton();
        jLabel1 = new javax.swing.JLabel();
        jTFProxyIP = new javax.swing.JTextField();
        jLabel2 = new javax.swing.JLabel();
        jTFProxyPort = new javax.swing.JTextField();
        jCBProxy = new javax.swing.JCheckBox();
        jSeparator1 = new javax.swing.JSeparator();
        jScrollPane2 = new javax.swing.JScrollPane();
        jTbDatafiles = new javax.swing.JTable();
        jBtnUpdateSelectedDatafiles = new javax.swing.JButton();
        jBtnclose = new javax.swing.JButton();
        jLBStatus = new javax.swing.JLabel();
        jSeparator2 = new javax.swing.JSeparator();
        jCBHttps = new javax.swing.JCheckBox();
        jBtnAddDatafile = new javax.swing.JButton();
        jBtnDeleteSelectedDatafiles = new javax.swing.JButton();
        jLabel3 = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        jLabelUpdateChannel = new javax.swing.JLabel();
        jCBUpdateChannel = new javax.swing.JComboBox<>();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);

        jBtnCheckUpdates.setBackground(new java.awt.Color(204, 255, 204));
        jBtnCheckUpdates.setText("<html>Check for <b>ArmyCreator</b> updates</html>");
        jBtnCheckUpdates.setToolTipText("");
        jBtnCheckUpdates.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnCheckUpdatesActionPerformed(evt);
            }
        });

        jBtnCheckDataFiles.setBackground(new java.awt.Color(255, 255, 204));
        jBtnCheckDataFiles.setText("<html>Check for <b>datafile</b> updates</html>");
        jBtnCheckDataFiles.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnCheckDataFilesActionPerformed(evt);
            }
        });

        jLabel1.setText("IP");

        jTFProxyIP.setText("0.0.0.0");
        jTFProxyIP.setToolTipText("IPv4 for proxy");

        jLabel2.setText("Port");

        jTFProxyPort.setText("8080");
        jTFProxyPort.setToolTipText("Port for proxy");

        jCBProxy.setText("Use proxy");
        jCBProxy.setToolTipText("Should a proxy be used");

        jTbDatafiles.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Datafile", "Gamesystem", "Local", "Server", "Lang", "Local LRB", "Server LRB", "url", "Source"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, java.lang.String.class, java.lang.Object.class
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
        jScrollPane2.setViewportView(jTbDatafiles);
        if (jTbDatafiles.getColumnModel().getColumnCount() > 0) {
            jTbDatafiles.getColumnModel().getColumn(0).setPreferredWidth(250);
            jTbDatafiles.getColumnModel().getColumn(1).setPreferredWidth(200);
            jTbDatafiles.getColumnModel().getColumn(2).setPreferredWidth(100);
            jTbDatafiles.getColumnModel().getColumn(3).setPreferredWidth(100);
            jTbDatafiles.getColumnModel().getColumn(4).setPreferredWidth(60);
            jTbDatafiles.getColumnModel().getColumn(5).setPreferredWidth(100);
            jTbDatafiles.getColumnModel().getColumn(6).setPreferredWidth(100);
            jTbDatafiles.getColumnModel().getColumn(7).setMinWidth(0);
            jTbDatafiles.getColumnModel().getColumn(7).setPreferredWidth(0);
            jTbDatafiles.getColumnModel().getColumn(7).setMaxWidth(0);
        }

        jBtnUpdateSelectedDatafiles.setBackground(new java.awt.Color(255, 255, 204));
        jBtnUpdateSelectedDatafiles.setText("Update / dowload selected datafiles");
        jBtnUpdateSelectedDatafiles.setEnabled(false);
        jBtnUpdateSelectedDatafiles.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnUpdateSelectedDatafilesActionPerformed(evt);
            }
        });

        jBtnclose.setBackground(new java.awt.Color(252, 138, 161));
        jBtnclose.setText("Close");
        jBtnclose.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtncloseActionPerformed(evt);
            }
        });

        jLBStatus.setText("Updatemanager for ArmyCreator and datafiles.");

        jCBHttps.setSelected(true);
        jCBHttps.setText("<html>Use HTTP<b>S</b></html>");
        jCBHttps.setToolTipText("Communicate encrypted via HTTPS");

        jBtnAddDatafile.setBackground(new java.awt.Color(255, 255, 204));
        jBtnAddDatafile.setText("Add datafile(s)");
        jBtnAddDatafile.setToolTipText("<html>\n<body>\nAdd new datafile(s) by URL<br>\n<br>\n<u>Filetypes:</u><br>\n<b>.xml</b> = Single datafile<br>\n<b>.dfp</b> = Datafile package\n</body>\n</html>");
        jBtnAddDatafile.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnAddDatafileActionPerformed(evt);
            }
        });

        jBtnDeleteSelectedDatafiles.setBackground(new java.awt.Color(252, 138, 161));
        jBtnDeleteSelectedDatafiles.setText("Delete selected datafiles");
        jBtnDeleteSelectedDatafiles.setEnabled(false);
        jBtnDeleteSelectedDatafiles.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnDeleteSelectedDatafilesActionPerformed(evt);
            }
        });

        jLabel3.setText("1.");

        jLabel4.setText("2.");
        jLabelUpdateChannel.setText("Update channel:");
        jCBUpdateChannel.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Stable", "Beta" }));
        jCBUpdateChannel.setToolTipText("Select whether to install stable or beta program updates");

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jScrollPane2, javax.swing.GroupLayout.DEFAULT_SIZE, 844, Short.MAX_VALUE)
                    .addComponent(jSeparator1)
                    .addComponent(jSeparator2, javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jLBStatus, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jCBProxy)
                            .addComponent(jCBHttps, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGap(18, 18, 18)
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabel1)
                            .addComponent(jTFProxyIP, javax.swing.GroupLayout.PREFERRED_SIZE, 113, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGap(38, 38, 38)
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabel2)
                            .addGroup(jPanel1Layout.createSequentialGroup()
                                .addComponent(jTFProxyPort, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(jBtnAddDatafile)))
                        .addGap(18, 18, 18)
                        .addComponent(jBtnclose))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel1Layout.createSequentialGroup()
                        .addComponent(jBtnUpdateSelectedDatafiles, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jBtnDeleteSelectedDatafiles, javax.swing.GroupLayout.PREFERRED_SIZE, 273, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addComponent(jLabel3)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jBtnCheckUpdates)
                        .addGap(18, 18, 18)
                        .addComponent(jLabelUpdateChannel)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jCBUpdateChannel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addComponent(jLabel4)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jBtnCheckDataFiles)))
                .addContainerGap())
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jBtnCheckUpdates, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel3)
                    .addComponent(jLabelUpdateChannel)
                    .addComponent(jCBUpdateChannel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jBtnCheckDataFiles, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel4))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane2, javax.swing.GroupLayout.DEFAULT_SIZE, 266, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jBtnUpdateSelectedDatafiles)
                    .addComponent(jBtnDeleteSelectedDatafiles))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jSeparator1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addComponent(jCBProxy)
                        .addGap(1, 1, 1)
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jBtnclose)
                            .addComponent(jCBHttps, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jBtnAddDatafile)))
                    .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(jPanel1Layout.createSequentialGroup()
                            .addComponent(jLabel1)
                            .addGap(1, 1, 1)
                            .addComponent(jTFProxyIP, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGroup(jPanel1Layout.createSequentialGroup()
                            .addComponent(jLabel2)
                            .addGap(1, 1, 1)
                            .addComponent(jTFProxyPort, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jSeparator2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jLBStatus, javax.swing.GroupLayout.PREFERRED_SIZE, 16, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap())
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jPanel1, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(0, 0, 0)
                .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(0, 0, 0))
        );

        jPanel1Layout.linkSize(javax.swing.SwingConstants.HORIZONTAL, jBtnCheckUpdates, jBtnCheckDataFiles);
        pack();
    }// </editor-fold>//GEN-END:initComponents

    /**
     * Downloads a complete URL into memory using the proxy controls in this dialog.
     *
     * @param link complete HTTP or HTTPS resource URL
     * @return response bytes, or an empty array after a connection failure
     */
    private byte[] getHttpFile(String link) {
        URL website;
        ByteArrayOutputStream result = new ByteArrayOutputStream();
        try {
            website = new URL(link);
            if (jCBProxy.isSelected()) {
                System.setProperty("http.proxyHost", jTFProxyIP.getText());
                System.setProperty("http.proxyPort", jTFProxyPort.getText());
                System.setProperty("https.proxyHost", jTFProxyIP.getText());
                System.setProperty("https.proxyPort", jTFProxyPort.getText());
            } else {
                System.clearProperty("http.proxyHost");
                System.clearProperty("http.proxyPort");
                System.clearProperty("https.proxyHost");
                System.clearProperty("https.proxyPort");
            }

            InputStream in = website.openStream();

            byte[] buffer = new byte[1024];
            int length;
            while ((length = in.read(buffer)) != -1) {
                result.write(buffer, 0, length);
            }

            if (jCBProxy.isSelected()) {
                System.clearProperty("http.proxyHost");
                System.clearProperty("http.proxyPort");
                System.clearProperty("https.proxyHost");
                System.clearProperty("https.proxyPort");
            }
        } catch (Exception ex) {
            String exp = Utils.formatStringWithMaxLineLength(ex.toString(), MAX_STRING_LENGTH);
            JOptionPane.showMessageDialog(new JFrame(), exp, "Connection error", JOptionPane.WARNING_MESSAGE);
            jLBStatus.setText("An error occured while retrieving data from ArmyCreator server...");
            if (jCBProxy.isSelected()) {
                System.clearProperty("http.proxyHost");
                System.clearProperty("http.proxyPort");
                System.clearProperty("https.proxyHost");
                System.clearProperty("https.proxyPort");
            }
        }

        return result.toByteArray();
    }

    /**
     * Fetches the version manifest from the currently selected program-update channel.
     *
     * @return version manifest text, or empty text if the response contains no bytes
     */
    private String getActualVersion() {
        jLBStatus.setText("Getting ArmyCreator version from server...");
        byte[] version = getHttpFile(getProgramDirectory() + "version");
        String result = "";

        if (version.length > 0) {
            result = new String(version);
        }

        return result;

    }

    /**
     * Retrieves update history and extracts entries newer than the installed version.
     *
     * @param actVersion currently installed numeric version
     * @param betaChannel whether to read history from the beta program feed
     * @return formatted changelog entries newer than {@code actVersion}
     */
    private String getLastHistory(Double actVersion, boolean betaChannel) {

        String historyUrl = betaChannel
                ? getProgramDirectory() + "history.txt"
                : getWebserverAddress() + "foren/history.txt";
        byte[] history = getHttpFile(historyUrl);
        String txtHistory = new String(history);

        StringBuilder sb = new StringBuilder();

        int i = 0;
        String dateOfUpdate = "";
        for (String part : txtHistory.split("=============================================================================================")) {
            i++;
            if (i == 1) {
                dateOfUpdate = part.trim();
            } else if (i > 1) {
                Double douVersion = 0.00;
                try {
                    String versionStringStart = "ArmyCreator (v";
                    int startVersion = part.indexOf(versionStringStart);
                    int endVersion = startVersion + versionStringStart.length() + 5;
                    String version = part.substring(startVersion + versionStringStart.length(), endVersion).replace(")", "").trim();
                    douVersion = Double.parseDouble(version);
                } catch (Exception e) {
                }
                if (douVersion > actVersion) {
                    String part2 = part.substring(0, part.length() - 11).trim() + "\n";

                    sb.append(dateOfUpdate + ":\n").append(part2).append("\n\n");
                    dateOfUpdate = part.replace(part2, "").trim();
                }
            }
        }

        return sb.toString().trim();
    }

    /**
     * Compares the selected channel's server version and channel with this installation.
     *
     * @return whether a newer version or a channel switch is available
     */
    private boolean isNewerACVersionAvaiable() {
        String versionline = getActualVersion();
        if (jLBStatus.getText().startsWith("Getting ArmyCreator version")) {
            jLBStatus.setText("Updatemanager for ArmyCreator and datafiles.");
        }
        try {
            String[] parts = versionline.trim().split(";");
            if (parts.length < 2 || parts[0].trim().isEmpty() || parts[1].trim().isEmpty()) {
                return false;
            }
            double actVersion = Double.parseDouble(Utils.VERSION);
            double serverVersion = Double.parseDouble(parts[0].trim());
            boolean installedBeta = Utils.isBetaVersion()
                    || "beta".equals(CheckInetConnection.getInstalledUpdateChannel(Utils.getMainDirectory()));
            return isBetaChannelSelected() != installedBeta || serverVersion > actVersion;
        } catch (NumberFormatException e) {
            Utils.logException(true, e);
            return false;
        }
    }

    /**
     * Checks whether the update-channel control currently selects beta.
     *
     * @return {@code true} when the beta channel is selected
     */
    private boolean isBetaChannelSelected() {
        return jCBUpdateChannel.getSelectedIndex() == 1;
    }

    /**
     * Builds the selected stable or beta program-update URL.
     *
     * @return URL of the selected program directory on the configured web server
     */
    private String getProgramDirectory() {
        return CheckInetConnection.getProgramDirectory(getWebserverAddress(), isBetaChannelSelected());
    }

    /**
     * Persists the channel selection in {@code config.properties} under the runtime application path.
     */
    private void saveSelectedUpdateChannel() {
        try {
            CheckInetConnection.saveUpdateChannels(Utils.getMainDirectory(),
                    isBetaChannelSelected() ? "beta" : "stable", null);
            updateChannelButtonText();
        } catch (IOException e) {
            Utils.logException(true, e);
            JOptionPane.showMessageDialog(this, "Could not save the selected update channel.\n" + e.getMessage(),
                    "Settings error", JOptionPane.WARNING_MESSAGE);
        }
    }

    /**
     * Saves channel changes and prompts beta installations before switching to stable.
     */
    private void handleUpdateChannelSelection() {
        if (updatingChannelSelection) {
            return;
        }

        updateChannelButtonText();
        boolean installedBeta = Utils.isBetaVersion()
                || "beta".equals(CheckInetConnection.getInstalledUpdateChannel(Utils.getMainDirectory()));
        if (installedBeta && !isBetaChannelSelected()) {
            int choice = JOptionPane.showConfirmDialog(this,
                    "You are using a Beta version. Do you want to switch to and install the latest stable version?",
                    "Switch to stable version", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (choice != JOptionPane.YES_OPTION) {
                updatingChannelSelection = true;
                jCBUpdateChannel.setSelectedIndex(1);
                updatingChannelSelection = false;
                updateChannelButtonText();
                return;
            }

            saveSelectedUpdateChannel();
            startProgramUpdateCheck(true);
            return;
        }

        saveSelectedUpdateChannel();
    }

    /**
     * Keeps the channel label synchronized with the currently selected channel.
     */
    private void updateChannelButtonText() {
        jLabelUpdateChannel.setText(isBetaChannelSelected() ? "Update channel (Beta):" : "Update channel:");
    }

    /**
     * Tests whether a server directory listing contains a file with the exact name.
     *
     * @param xmlFiles parsed remote file listing
     * @param fileName filename to locate
     * @return {@code true} if an entry has the same filename
     */
    private boolean isFileInList(Vector<FileList> xmlFiles, String fileName) {
        boolean result = false;

        for (int i = 0; i < xmlFiles.size(); i++) {
            if (xmlFiles.get(i).fileName.equals(fileName)) {
                result = true;
                break;
            }
        }

        return result;
    }

    /**
     * Synchronizes installed icons with the configured server's {@code icons/} listing.
     *
     * <p>Files are written beneath {@link Utils#getIconDirectory()}; stale local
     * files are offered for deletion after downloading current assets.</p>
     */
    private void getNewIcons() {
        byte[] files = getHttpFile(getWebserverAddress() + "icons/");
        try {
            Vector<FileList> xmlFiles = parseFilesList(files);
            String iconPath = Utils.getIconDirectory();
            new File(iconPath).mkdirs();
            this.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
            boolean libDownloaded = false;
            for (int i = 0; i < xmlFiles.size(); i++) {
                File check = new File(iconPath + xmlFiles.get(i).fileName);
                if (!check.exists() || check.lastModified() < xmlFiles.get(i).date.getTime() || check.length() == 0) {
                    jLBStatus.setText("Downloading iconfile " + xmlFiles.get(i).fileName + "...");
                    //Wait for 3 seconds every 40 downloaded files to prevent blocking by webserver
                    if (i > 1 && ((i % 40) == 0)) {
                        Thread.sleep(3000);
                    }
                    byte[] ac = getHttpFile(getWebserverAddress() + "icons/" + xmlFiles.get(i).fileName);
                    saveByteArrayToFile(ac, iconPath + xmlFiles.get(i).fileName);
                    libDownloaded = true;
                }
            }

            if (libDownloaded) {
                jLBStatus.setText("New icons downloaded...");
            } else {
                jLBStatus.setText("No new icons found...");
            }

            File f = new File(iconPath);
            File[] filenames = f.listFiles();

            List<String> notAvailale = new ArrayList<>();
            for (int i = 0; i < filenames.length; i++) {
                if (filenames[i].isFile() && !isFileInList(xmlFiles, filenames[i].getName())) {
                    notAvailale.add(filenames[i].getName());
                }
            }

            if (notAvailale.size() > 0) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < notAvailale.size(); i++) {
                    if (i % 3 == 0) {
                        sb.append("\n");
                    }
                    sb.append(notAvailale.get(i));
                    if (i < notAvailale.size() - 1) {
                        sb.append(", ");
                    }

                }
                int delete = JOptionPane.showConfirmDialog(this, "Your installation contains more icons than necessary.\nDo you want to delete the unnecessary icons?\n" + sb.toString(), "Cleanup detected", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
                if (delete == 0) {
                    for (int i = 0; i < notAvailale.size(); i++) {
                        new File(iconPath + notAvailale.get(i)).delete();
                    }
                }
            }

            this.setCursor(Cursor.getDefaultCursor());
        } catch (Exception e) {
            String exp = Utils.formatStringWithMaxLineLength(e.toString(), MAX_STRING_LENGTH);
            JOptionPane.showMessageDialog(new JFrame(), exp, "Dialog", JOptionPane.WARNING_MESSAGE);
        }
    }

    /**
     * Synchronizes installed libraries with the configured server's {@code lib/} listing.
     *
     * <p>Files are written beneath {@link Utils#getLibDirectory()}; stale local
     * files are offered for deletion after downloading current assets.</p>
     */
    private void getNewLibs() {
        byte[] files = getHttpFile(getWebserverAddress() + "lib/");
        try {
            Vector<FileList> xmlFiles = parseFilesList(files);
            String libPath = Utils.getLibDirectory();
            new File(libPath).mkdirs();
            this.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
            boolean libDownloaded = false;
            for (int i = 0; i < xmlFiles.size(); i++) {
                File check = new File(libPath + xmlFiles.get(i).fileName);
                if (!check.exists() || check.lastModified() < xmlFiles.get(i).date.getTime()) {
                    jLBStatus.setText("Downloading library " + xmlFiles.get(i).fileName + "...");
                    byte[] ac = getHttpFile(getWebserverAddress() + "lib/" + xmlFiles.get(i).fileName);
                    saveByteArrayToFile(ac, libPath + xmlFiles.get(i).fileName);
                    libDownloaded = true;
                }
            }

            if (libDownloaded) {
                jLBStatus.setText("New libraries downloaded...");
            } else {
                jLBStatus.setText("No new libraries found...");
            }

            File f = new File(libPath);
            File[] filenames = f.listFiles();
            //System.out.println(filenames.toString());

            List<String> notAvailale = new ArrayList<>();
            for (int i = 0; i < filenames.length; i++) {
                if (filenames[i].isFile() && !isFileInList(xmlFiles, filenames[i].getName())) {
                    notAvailale.add(filenames[i].getName());
                }
            }

            if (notAvailale.size() > 0) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < notAvailale.size(); i++) {
                    if (i % 3 == 0) {
                        sb.append("\n");
                    }
                    sb.append(notAvailale.get(i));
                    if (i < notAvailale.size() - 1) {
                        sb.append(", ");
                    }

                }
                int delete = JOptionPane.showConfirmDialog(this, "Your installation contains more libraries than necessary.\nDo you want to delete the unnecessary libraries?\n" + sb.toString(), "Cleanup detected", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
                if (delete == 0) {
                    for (int i = 0; i < notAvailale.size(); i++) {
                        new File(libPath + notAvailale.get(i)).delete();
                    }
                }
            }

            this.setCursor(Cursor.getDefaultCursor());
        } catch (Exception e) {
            String exp = Utils.formatStringWithMaxLineLength(e.toString(), MAX_STRING_LENGTH);
            JOptionPane.showMessageDialog(new JFrame(), exp, "Dialog", JOptionPane.WARNING_MESSAGE);
        }
    }


    /**
     * Starts the selected application update-channel check after the user activates the update button.
     *
     * @param evt button action event
     */
    private void jBtnCheckUpdatesActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnCheckUpdatesActionPerformed
        startProgramUpdateCheck(false);
    }//GEN-LAST:event_jBtnCheckUpdatesActionPerformed

    /**
     * Checks the selected channel and asynchronously offers or installs an application update.
     *
     * <p>Program files are fetched from the selected remote update directory and
     * written over the running JAR path. The updater also refreshes icons and
     * libraries beneath the runtime application directories.</p>
     *
     * @param installWithoutFurtherConfirmation whether to skip the version confirmation dialog
     */
    private void startProgramUpdateCheck(boolean installWithoutFurtherConfirmation) {
        boolean betaChannel = isBetaChannelSelected();
        Thread t1 = new Thread(() -> {
            String programDirectory = CheckInetConnection.getProgramDirectory(getWebserverAddress(), betaChannel);
            String versionline = new String(getHttpFile(programDirectory + "version"));
            String[] versionParts = versionline.trim().split(";");
            if (versionParts.length < 2 || versionParts[0].trim().isEmpty() || versionParts[1].trim().isEmpty()) {
                jLBStatus.setText("Update information is unavailable or invalid.");
                JOptionPane.showMessageDialog(this,
                        "The selected update channel did not provide valid version information.\n"
                        + programDirectory + "version",
                        "Update information unavailable", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String version = versionParts[0].trim();
            String file = programDirectory + versionParts[1].trim();

            double actVersion;
            double serverVersion;
            try {
                actVersion = Double.parseDouble(Utils.VERSION);
                serverVersion = Double.parseDouble(version);
            } catch (NumberFormatException e) {
                Utils.logException(true, e);
                jLBStatus.setText("Update information contains an invalid version number.");
                JOptionPane.showMessageDialog(this, "The selected update channel contains an invalid version number.",
                        "Invalid update information", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String selectedChannel = betaChannel ? "beta" : "stable";
            boolean installedBeta = Utils.isBetaVersion()
                    || "beta".equals(CheckInetConnection.getInstalledUpdateChannel(Utils.getMainDirectory()));
            boolean channelSwitch = betaChannel != installedBeta;

            ImageIcon icon = new ImageIcon(ArmyCreator.findIcon());
            new Thread(() -> {
                getNewIcons();
                getNewLibs();
            }).start();

            if (serverVersion > actVersion || channelSwitch) {
                boolean install = installWithoutFurtherConfirmation;
                if (!installWithoutFurtherConfirmation) {
                    JNewVersionDialog newVersionDialog = new JNewVersionDialog(null, true);
                    newVersionDialog.setValues(
                            Utils.formatVersionForDisplay(version, betaChannel),
                            Utils.getDisplayVersion(),
                            getLastHistory(actVersion, betaChannel));
                    newVersionDialog.setChannel(betaChannel, channelSwitch);
                    newVersionDialog.setAlwaysOnTop(true);
                    newVersionDialog.setVisible(true);
                    install = newVersionDialog.result == JNewVersionDialog.BTN_YES;
                }
                if (install) {
                    try {
                        File jar = new File(ArmyCreator.class.getProtectionDomain().getCodeSource().getLocation().toURI().getPath());
                        String jarPath = jar.getPath();
                        if (!jarPath.toLowerCase().endsWith(".jar")) {
                            jarPath = jarPath + "/ArmyCreator.jar";
                        }
                        jLBStatus.setText("Downloading " + (betaChannel ? "Beta " : "")
                                + "ArmyCreator version " + version + "...");
                        byte[] ac = getHttpFile(file);
                        if (ac.length == 0) {
                            jLBStatus.setText("Update download failed.");
                            return;
                        }
                        if (!saveByteArrayToFile(ac, jarPath)) {
                            jLBStatus.setText("Could not install the downloaded update.");
                            return;
                        }
                        try {
                            CheckInetConnection.saveUpdateChannels(Utils.getMainDirectory(), selectedChannel, selectedChannel);
                        } catch (IOException e) {
                            Utils.logException(true, e);
                            JOptionPane.showMessageDialog(this,
                                    "The update was installed, but the selected channel could not be saved.\n" + e.getMessage(),
                                    "Settings error", JOptionPane.WARNING_MESSAGE);
                        }
                        jLBStatus.setText("Download finished...");
                        JOptionPane.showMessageDialog(new JFrame(), (betaChannel ? "Beta update " : "Update ")
                                + "to v" + Utils.formatVersionForDisplay(version, betaChannel)
                                + " installed.\n\nArmyCreator will be closed now.\nPlease restart ArmyCreator.",
                                "Update finished", JOptionPane.WARNING_MESSAGE, CreateWindow.makeColorTransparent(icon, Color.WHITE));
                        System.exit(0);

                    } catch (URISyntaxException | HeadlessException ex) {
                        String exp = Utils.formatStringWithMaxLineLength(ex.toString(), MAX_STRING_LENGTH);
                        JOptionPane.showMessageDialog(new JFrame(), exp, "Dialog", JOptionPane.WARNING_MESSAGE);
                    }
                } else {
                    jLBStatus.setText("Update rejected by user.");
                }
            } else {
                jLBStatus.setText("No newer version avaiable.");
                JOptionPane.showMessageDialog(new JFrame(), "<html><i><b>You are using the latest "
                        + (betaChannel ? "Beta" : "stable") + " version.</b></i></html>",
                        "No update available", JOptionPane.INFORMATION_MESSAGE, CreateWindow.makeColorTransparent(icon, Color.WHITE));
            }
        });
        t1.setName("DownloadDatafiles");
        t1.start();
    }

    /**
     * Writes downloaded bytes to the requested installation path.
     *
     * @param data bytes to write
     * @param fileName destination path, commonly an application JAR or datafile
     * @return whether the file was written successfully
     */
    private boolean saveByteArrayToFile(byte[] data, String fileName) {
        try {
            try (FileOutputStream fos = new FileOutputStream(fileName)) {
                fos.write(data);
            }
            return true;
        } catch (Exception ex) {
            String exp = Utils.formatStringWithMaxLineLength(ex.toString(), 100);
            JOptionPane.showMessageDialog(new JFrame(), exp, "Dialog", JOptionPane.WARNING_MESSAGE);
            return false;
        }
    }

    private class FileList {

        String fileName = "";
        Date date;
    }

    /**
     * Parses filename and timestamp rows from the updater's HTML directory listing.
     *
     * @param fileHtml response bytes containing server directory-index HTML
     * @return parsed filenames and modification dates
     * @throws Exception if the listing is malformed or a timestamp cannot be parsed
     */
    private Vector<FileList> parseFilesList(byte[] fileHtml) throws Exception {
        Vector<FileList> result = new Vector<>();
        String html = new String(fileHtml);
        int start = html.indexOf("<tr>");
        int end = html.lastIndexOf("</tr>");

        String htmlCut = html.substring(start + 4, end);

        for (String tr : htmlCut.split("<tr>")) {
            String fileNameResult = "";
            String dateResult = "";
            for (String value : tr.split("<td")) {
                for (String value2 : value.split("</td>")) {
                    int startFilename = value2.indexOf("<a href=\"");
                    int endFilename = value2.indexOf("</a>");
                    if (startFilename >= 0 && endFilename >= 0) {
                        String fileName = value2.substring(startFilename, endFilename);
                        fileName = fileName.substring(fileName.indexOf(">") + 1);
                        if (!fileName.equals("Name") && !fileName.equals("Parent Directory")) {
                            fileNameResult = fileName.trim();
                        }
                    }

                    int startDate = value2.indexOf("align=\"right\">");
                    int endDate = value2.indexOf("  ");
                    if (startDate >= 0 && endDate >= 0) {
                        String date = value2.substring(startDate, endDate);
                        date = date.replace("align=\"right\">", "");
                        if (!date.equals("") && date.substring(4, 5).equals("-")) {
                            dateResult = date.trim();
                        }
                    }
                }
            }
            String resultString = fileNameResult.trim() + "#" + dateResult.trim();
            if (!resultString.trim().equals("#")) {
                FileList resultItem = new FileList();
                resultItem.fileName = fileNameResult.trim();
                resultItem.date = new SimpleDateFormat("yyyy-MM-dd HH:mm").parse(dateResult.trim());
                result.add(resultItem);
            }

        }

        return result;
    }

    /**
     * Resolves the installed army-data directory used for datafile updates.
     *
     * @return runtime data directory from {@link Utils#getDataDirectory()}
     */
    private String getActualDataPath() {
        return Utils.getDataDirectory();
    }

    /**
     * Reads one tag from the {@code army} element of an installed XML datafile.
     *
     * @param filename datafile name relative to the runtime army-data directory
     * @param field army metadata tag to read, such as {@code version} or {@code language}
     * @return tag value, defaulting to {@code 0.0} if the file cannot be read
     */
    private String getActualDatafileArmyData(String filename, String field) {
        File file = new File(Utils.getDataDirectory() + filename);
        String version = "0.0";
        try {
            String content = new String(Files.readAllBytes(file.toPath()));
            String armyString = extractXmlTag(content, "army");
            version = extractXmlTag(armyString, field);
        } catch (Exception e) {
        }

        return version;
    }

    /**
     * Downloads an ArmyCreator-hosted army XML datafile.
     *
     * @param filename remote datafile name under {@code datafiles/}
     * @return downloaded bytes, or an empty array after a failed request
     */
    private byte[] downloadDatafile(String filename) {
        byte[] xmlData = getHttpFile(getWebserverAddress() + "datafiles/" + filename);

        return xmlData;
    }

    /**
     * Fetches and parses the server's datafile catalogue for the selected webserver.
     *
     * @return remote datafile metadata with download links
     */
    private List<DataFilesInfo> getServerDatafileInfos() {
        List<DataFilesInfo> result = new Vector<>();

        byte[] data = getHttpFile(getWebserverAddress() + "getDatafileVersions2.php");
        String sData = new String(data);

        String[] tokens = sData.split("\n");
        for (String token : tokens) {
            String[] dataValue = token.split(";");
            DataFilesInfo dfi = new DataFilesInfo();
            for (int k = 0; k < dataValue.length; k++) {
                switch (k) {
                    case 0:
                        dfi.filename = dataValue[k].trim();
                    case 1:
                        dfi.gameSystem = dataValue[k].trim();
                    case 2:
                        dfi.armyName = dataValue[k].trim();
                    case 3:
                        dfi.language = dataValue[k].trim();
                    case 4:
                        dfi.lrbversion = dataValue[k].trim();
                    case 5:
                        dfi.version = dataValue[k].trim();
                    case 6:
                        dfi.size = dataValue[k].trim();
                }
            }
            dfi.downloadLink = getWebserverAddress() + "datafiles/" + dfi.filename;
            result.add(dfi);
        }

        return result;
    }

    /**
     * Finds a server catalogue record by its exact filename.
     *
     * @param filesInfo parsed server catalogue
     * @param fileName datafile name to find
     * @return matching record, or {@code null} if the catalogue has no such filename
     */
    private DataFilesInfo getServerFileInfo(List<DataFilesInfo> filesInfo, String fileName) {
        DataFilesInfo result = null;

        for (int i = 0; i < filesInfo.size(); i++) {
            if (filesInfo.get(i).filename.equals(fileName)) {
                result = filesInfo.get(i);
                break;
            }
        }

        return result;
    }

    /**
     * Refreshes the server datafile catalogue and compares it with installed and external XML data.
     *
     * @param evt button action event
     */
    private void jBtnCheckDataFilesActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnCheckDataFilesActionPerformed
        Thread t1 = new Thread(() -> {
            if (isNewerACVersionAvaiable()) {
                JOptionPane.showMessageDialog(new JFrame(), "A newer version of ArmyCreator is available.\nYou have to update ArmyCreator first.", "Warning", JOptionPane.WARNING_MESSAGE, Utils.resizeIcon(new ImageIcon(ArmyCreator.findIcon()), 36, 36));

            } else {
                this.setSize(856, 477);
                jScrollPane2.setVisible(true);
                jTbDatafiles.setVisible(true);
                jBtnUpdateSelectedDatafiles.setVisible(true);
                jBtnDeleteSelectedDatafiles.setVisible(true);
                try {
                    datafiles = getServerDatafileInfos();

                    ((DefaultTableModel) jTbDatafiles.getModel()).setRowCount(0);
                    for (int i = 0; i < datafiles.size(); i++) {
                        if (!datafiles.get(i).filename.trim().isEmpty()) {
                            jLBStatus.setText("Checking datafile " + datafiles.get(i).filename + "...");
                            String version = getActualDatafileArmyData(datafiles.get(i).filename, "version");
                            String language = getActualDatafileArmyData(datafiles.get(i).filename, "language");
                            String lrb = getActualDatafileArmyData(datafiles.get(i).filename, "lrbversion");

                            if (!lrb.isEmpty() && !language.isEmpty() && !version.isEmpty()) {
                                String serverVersion = datafiles.get(i).version;
                                String serverLanguage = datafiles.get(i).language;
                                if (serverLanguage.isEmpty()) {
                                    serverLanguage = language;
                                }
                                String serverLRBVersion = datafiles.get(i).lrbversion;

                                Vector<String> dataRow = new Vector<>();
                                dataRow.add(datafiles.get(i).filename);
                                dataRow.add(datafiles.get(i).gameSystem);
                                dataRow.add(version);
                                dataRow.add(serverVersion);
                                dataRow.add(serverLanguage);
                                dataRow.add(lrb);
                                dataRow.add(serverLRBVersion);
                                dataRow.add("");
                                dataRow.add("AC");

                                ((DefaultTableModel) jTbDatafiles.getModel()).addRow(dataRow);
                            }
                        }
                        jBtnUpdateSelectedDatafiles.setEnabled(true);
                        jBtnDeleteSelectedDatafiles.setEnabled(true);
                    }

                    List<ExternalUpdateFiles> ext = getExternalFiles();
                    String redStart = "<html><p style=\"color:red;\">";
                    String redEnd = "</p></html>";
                    StringBuilder errors = new StringBuilder();
                    List<String> dfpList = new ArrayList<>();

                    for (int i = 0; i < ext.size(); i++) {
                        ExternalUpdateFiles extData = ext.get(i);
                        if (!ext.get(i).dfpUrl.isEmpty()) {
                            if (!dfpList.contains(ext.get(i).dfpUrl)) {
                                dfpList.add(ext.get(i).dfpUrl);
                            }
                        }
                        Vector<String> dataRow = new Vector<>();
                        jLBStatus.setText("Checking external data " + extData.fileName + ".");
                        String errorTextOld = errorText;
                        errorText = "";
                        String xmlData = new String(getHttpPart(extData.url, DOWNLOAD_SIZE_PARTIAL_XML, extData.name));
                        if (!errorText.isEmpty()) {
                            errors.append(errorText).append("\n");
                        }
                        if (!xmlData.isEmpty()) {
                            String language = extractXmlTag(xmlData, "language");
                            String lrbversion = extractXmlTag(xmlData, "lrbversion");
                            String version = extractXmlTag(xmlData, "version");

                            dataRow.add(extData.fileName);
                            dataRow.add(extData.gamesystem);
                            dataRow.add(extData.version);
                            dataRow.add(version);
                            dataRow.add(language);
                            dataRow.add(extData.lrbversion);
                            dataRow.add(lrbversion);
                            dataRow.add(extData.url);
                            dataRow.add(redStart + "Ext." + redEnd);

                            ((DefaultTableModel) jTbDatafiles.getModel()).addRow(dataRow);
                        }
                    }

                    jLBStatus.setText("Checking for new datafiles...");
                    for (int d = 0; d < dfpList.size(); d++) {

                        byte[] datafilePackageFile = null;
                        datafilePackageFile = getHttpFile(dfpList.get(d));
                        String dataFilePackage = new String(datafilePackageFile);
                        String[] files = dataFilePackage.split("\n");

                        for (int f = 0; f < files.length; f++) {
                            String fileName = Paths.get(new URI(files[f]).getPath()).getFileName().toString().trim();
                            boolean newFile = true;
                            for (int t = 0; t < jTbDatafiles.getRowCount(); t++) {
                                String datafileName = jTbDatafiles.getModel().getValueAt(t, 0).toString().trim();
                                if (datafileName.equals(fileName)) {
                                    newFile = false;
                                }
                            }

                            if (newFile) {
                                Vector<String> dataRow = new Vector<>();
                                errorText = "";
                                String xmlData = new String(getHttpPart(files[f], DOWNLOAD_SIZE_PARTIAL_XML, fileName));
                                if (!errorText.isEmpty()) {
                                    errors.append(errorText).append("\n");
                                }
                                if (!xmlData.isEmpty()) {

                                    String language = extractXmlTag(xmlData, "language");
                                    String gamesystem = extractXmlTag(xmlData, "gamesystem");
                                    String lrbversion = extractXmlTag(xmlData, "lrbversion");
                                    String version = extractXmlTag(xmlData, "version");

                                    dataRow.add(fileName);
                                    dataRow.add(gamesystem);
                                    dataRow.add("0");
                                    dataRow.add(version);
                                    dataRow.add(language);
                                    dataRow.add("0");
                                    dataRow.add(lrbversion);
                                    dataRow.add(files[f]);
                                    dataRow.add(redStart + "Ext." + redEnd);

                                    ((DefaultTableModel) jTbDatafiles.getModel()).addRow(dataRow);

                                }
                            }
                        }

                    }

                    if (!errors.toString().isEmpty()) {
                        String errorMessage = Utils.formatStringWithMaxLineLength(errors.toString(), MAX_STRING_LENGTH);
                        JOptionPane.showMessageDialog(new JFrame(), errorMessage, "Errors appeared", JOptionPane.WARNING_MESSAGE);
                    }

                    jLBStatus.setText("Checking datafiles finished.");

                    DefaultTableModel dtm = ((DefaultTableModel) jTbDatafiles.getModel());
                    for (int i = 0; i < dtm.getRowCount(); i++) {
                        Double local = Double.parseDouble((String) dtm.getValueAt(i, 2));
                        Double server = Double.parseDouble((String) dtm.getValueAt(i, 3));
                        if (local < server) {
                            jTbDatafiles.addRowSelectionInterval(i, i);
                        }
                    }

                } catch (Exception e) {
                    String exp = Utils.formatStringWithMaxLineLength(e.toString(), MAX_STRING_LENGTH);
                    JOptionPane.showMessageDialog(new JFrame(), exp, "Dialog", JOptionPane.WARNING_MESSAGE);
                }
            }
        });
        t1.setName("DownloadDatafiles");
        t1.start();
    }//GEN-LAST:event_jBtnCheckDataFilesActionPerformed

    /**
     * Resolves a datafile's remote download URL from the currently loaded catalogue.
     *
     * @param fileName datafile name to find, compared without regard to case or surrounding whitespace
     * @return matching download URL, or an empty string when no entry matches
     */
    private String getDownloadLink(String fileName) {
        String result = "";

        for (int i = 0; i < datafiles.size(); i++) {
            if (datafiles.get(i).filename.toLowerCase().trim().equals(fileName.toLowerCase().trim())) {
                result = datafiles.get(i).downloadLink;
                break;
            }

        }

        return result;
    }

    /**
     * Downloads the selected datafile rows into the runtime army-data directory.
     *
     * @param evt button action event
     */
    private void jBtnUpdateSelectedDatafilesActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnUpdateSelectedDatafilesActionPerformed
        Thread t1 = new Thread(() -> {
            int count = 0;
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < jTbDatafiles.getSelectedRows().length; i++) {
                String fileName = (String) ((DefaultTableModel) jTbDatafiles.getModel()).getValueAt(jTbDatafiles.getSelectedRows()[i], 0);
                String url = (String) ((DefaultTableModel) jTbDatafiles.getModel()).getValueAt(jTbDatafiles.getSelectedRows()[i], 7);
                jLBStatus.setText("Downloading datafile " + fileName + "...");
                byte[] xmlFile = null;
                if (!url.isEmpty()) {
                    xmlFile = getHttpFile(url);
                    sb.append(fileName).append(" -> ").append(url).append("<br>");
                } else {
                    xmlFile = getHttpFile(getDownloadLink(fileName));
                    sb.append(fileName).append("<br>");
                }
                saveByteArrayToFile(xmlFile, getActualDataPath() + fileName);

                count++;
            }
            updateDone = true;
            final int downloaded = count;
            final String messageTxt = "<html><i><b>" + count + " datafiles have been downloaded.</b></i><br><br>" + sb.toString();
            javax.swing.SwingUtilities.invokeLater(() -> {
                jBtnCheckDataFiles.doClick();
                jLBStatus.setText(downloaded + " datafiles have been downloaded.");
                ShowMessages sm = new ShowMessages(this, true);
                sm.setWindowTitle("Information");
                sm.setTitle("Information");
                sm.setTitleLabel("Datafile updates");
                sm.setMessage(messageTxt);
                sm.setLocationRelativeTo(this);
                sm.setVisible(true);
                sm.dispose();
            });
        });
        t1.setName("DownloadDatafiles");
        t1.start();
    }//GEN-LAST:event_jBtnUpdateSelectedDatafilesActionPerformed

    /**
     * Hides this updater dialog after the close button is pressed.
     *
     * @param evt button action event
     */
    private void jBtncloseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtncloseActionPerformed
        this.setVisible(false);
    }//GEN-LAST:event_jBtncloseActionPerformed

    /**
     * Prompts for a remote XML or DFP package and saves accepted datafiles under the runtime data path.
     *
     * @param evt button action event
     */
    private void jBtnAddDatafileActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnAddDatafileActionPerformed
        String url = (String) JOptionPane.showInputDialog(
                this,
                "<html><body>Enter the URL (<b>http or https</b>) where the datafile can be downloaded:<br></body></html>",
                "Add custom datafile",
                JOptionPane.PLAIN_MESSAGE,
                null,
                null,
                "http://www.myurl.de/NewDatafile.xml");

        if ((url != null) && (url.length() > 0)) {
            if (!url.trim().toLowerCase().startsWith("http")) {
                JOptionPane.showMessageDialog(this, "<html><body><b>Only a http or https url is allowed!</b></body></html>", "URL error", JOptionPane.ERROR_MESSAGE);
            } else {
                String fileName = "";
                try {
                    fileName = Paths.get(new URI(url).getPath()).getFileName().toString();
                } catch (URISyntaxException ex) {
                }

                if (fileName.trim().toLowerCase().endsWith(".dfp")) {
                    byte[] datafilePackageFile = null;
                    datafilePackageFile = getHttpFile(url);

                    String dataFilePackage = new String(datafilePackageFile);
                    String[] files = dataFilePackage.split("\n");
                    StringBuilder ask = new StringBuilder();
                    ask.append("<html><body>");
                    ask.append("Should the  following files be added to your ArmyCreator?<br><br><hr>");
                    int cnt = 0;
                    for (int i = 0; i < files.length; i++) {
                        String subFileName = files[i].trim();
                        if (!subFileName.startsWith("#")) {
                            try {
                                subFileName = Paths.get(new URI(files[i].trim()).getPath()).getFileName().toString();
                                cnt++;
                            } catch (URISyntaxException ex) {
                            }
                            ask.append(subFileName + "<br>");
                        }
                    }
                    ask.append("<hr></body></html>");
                    int n = JOptionPane.NO_OPTION;
                    if (cnt > 0) {
                        n = JOptionPane.showConfirmDialog(this, ask.toString(), "Add datafile package (multible files)", JOptionPane.YES_NO_OPTION);
                    } else {
                        JOptionPane.showMessageDialog(this, "<html><body>The datafile package didn't contained any vaild file file information.</body></html>", "Nothing to do", JOptionPane.INFORMATION_MESSAGE);
                    }
                    if (n == JOptionPane.YES_OPTION) {
                        for (int i = 0; i < files.length; i++) {
                            String subFileName = files[i].trim();
                            if (!subFileName.startsWith("#")) {
                                try {
                                    subFileName = Paths.get(new URI(files[i].trim()).getPath()).getFileName().toString();
                                } catch (URISyntaxException ex) {
                                }
                                byte[] xmlFile = null;
                                xmlFile = getHttpFile(files[i].trim());
                                if (xmlFile.length > 0 && !subFileName.trim().isEmpty()) {
                                    saveByteArrayToFile(xmlFile, getActualDataPath() + subFileName);
                                    updateDone = true;
                                }
                            }
                        }
                        JOptionPane.showMessageDialog(this, "<html><body><b>The files from the datafile package were written to path:</b><br><br><i>" + getActualDataPath() + "</i></body></html>", "Datafiles added", JOptionPane.INFORMATION_MESSAGE);
                    }
                    return;

                } else if (fileName.trim().toLowerCase().endsWith(".xml")) {
                    byte[] xmlFile = null;
                    xmlFile = getHttpFile(url);
                    if (xmlFile.length > 0 && !fileName.trim().isEmpty()) {
                        saveByteArrayToFile(xmlFile, getActualDataPath() + fileName);
                        JOptionPane.showMessageDialog(this, "<html><body><b>Datafile written to path:</b><br><br><i>" + getActualDataPath() + fileName + "</i></body></html>", "Datafile added", JOptionPane.INFORMATION_MESSAGE);
                        updateDone = true;
                    }
                } else {
                    JOptionPane.showMessageDialog(this, "<html><body>Only <b>.xml</b> (<i>datafile</i>) or <b>.dfp</b> (<i>datafile package</i>) files are allowed.</body></html>", "Wrong URL", JOptionPane.WARNING_MESSAGE);
                }
            }
        } else {
            JOptionPane.showMessageDialog(this, "Datafile download canceled.", "Datafile not added", JOptionPane.INFORMATION_MESSAGE);
        }

    }//GEN-LAST:event_jBtnAddDatafileActionPerformed

    /**
     * Confirms and removes selected installed datafiles from the runtime army-data directory.
     *
     * @param evt button action event
     */
    private void jBtnDeleteSelectedDatafilesActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnDeleteSelectedDatafilesActionPerformed
        if (jTbDatafiles.getSelectedRows().length > 0) {
            StringBuilder ask = new StringBuilder();
            ask.append("Do you really want to delete ").append(jTbDatafiles.getSelectedRows().length).append(" datafiles?");
            int n = JOptionPane.showConfirmDialog(this, ask.toString(), "Delete datafile(s)", JOptionPane.YES_NO_OPTION);
            if (n == JOptionPane.YES_OPTION) {

                int count = 0;
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < jTbDatafiles.getSelectedRows().length; i++) {
                    String fileName = (String) ((DefaultTableModel) jTbDatafiles.getModel()).getValueAt(jTbDatafiles.getSelectedRows()[i], 0);
                    String url = (String) ((DefaultTableModel) jTbDatafiles.getModel()).getValueAt(jTbDatafiles.getSelectedRows()[i], 7);
                    jLBStatus.setText("Delete datafile " + fileName + "...");
                    new File(getActualDataPath() + fileName).delete();
                    count++;
                }
                updateDone = true;
                jBtnCheckDataFiles.doClick();
                jLBStatus.setText(count + " datafile(s) have been deleted.");

                JOptionPane.showMessageDialog(new JFrame(), "<html><i><b>" + count + " datafile(s) have been deleted.</b></i><br><br>" + sb.toString(), "Dialog", JOptionPane.INFORMATION_MESSAGE);
            }
        }
    }//GEN-LAST:event_jBtnDeleteSelectedDatafilesActionPerformed

    /**
     * Holds update metadata extracted from third-party army XML files.
     */
    private class ExternalUpdateFiles {

        String fileName = "";
        String url = "";
        String dfpUrl = "";
        String gamesystem = "";
        String name = "";
        String version = "";
        String lrbversion = "";
        String language = "";

        /**
         * Formats all external datafile metadata fields for diagnostics.
         *
         * @return slash-separated metadata followed by a line break
         */
        public String toString() {
            return fileName + " / " + gamesystem + " / " + name + " / " + version + " / " + lrbversion + " / " + language + " / " + url + " / " + dfpUrl + "\n";
        }

    }

    /**
     * Scans installed army XML files for externally hosted update URLs.
     *
     * <p>The scan uses {@link Utils#getDataDirectory()} and includes files with
     * a nonempty {@code updateURL} metadata field.</p>
     *
     * @return external update records from readable army XML files
     */
    private List<ExternalUpdateFiles> getExternalFiles() {
        List<ExternalUpdateFiles> result = new ArrayList<>();

        File folder = new File(Utils.getDataDirectory());
        File[] listOfFiles = folder.listFiles();
        for (File listOfFile : listOfFiles) {
            if (listOfFile.isFile()) {
                String fileName = listOfFile.getName();
                if (fileName.toLowerCase().endsWith(".xml")) {
                    try {
                        String content = new String(Files.readAllBytes(listOfFile.toPath()));
                        String armyString = extractXmlTag(content, "army");
                        String url = extractXmlTag(armyString, "updateURL");
                        String dfpUrl = extractXmlTag(armyString, "dfpURL");
                        String armyName = extractXmlTag(armyString, "name");
                        String gameSystem = extractXmlTag(armyString, "gamesystem");
                        String language = extractXmlTag(armyString, "language");
                        String lrbversion = extractXmlTag(armyString, "lrbversion");
                        String version = extractXmlTag(armyString, "version");

                        if (!url.trim().isEmpty()) {
                            ExternalUpdateFiles newFile = new ExternalUpdateFiles();
                            newFile.fileName = fileName;
                            newFile.url = url;
                            newFile.dfpUrl = dfpUrl;
                            newFile.gamesystem = gameSystem;
                            newFile.language = language;
                            newFile.lrbversion = lrbversion;
                            newFile.name = armyName;
                            newFile.version = version;
                            result.add(newFile);
                        }
                    } catch (Exception e) {
                    }
                }
            }
        }

        return result;
    }

    /**
     * Requests an initial byte range from an external datafile for metadata-only version checks.
     *
     * @param link external datafile URL
     * @param downloadSize requested byte-range length
     * @param armyName display name used in connection-error reporting
     * @return bytes returned by the server, or an empty array when the request fails
     */
    public byte[] getHttpPart(String link, int downloadSize, String armyName) {
        StringBuilder result = new StringBuilder();
        if (jCBProxy.isSelected()) {
            System.setProperty("http.proxyHost", jTFProxyIP.getText());
            System.setProperty("http.proxyPort", jTFProxyPort.getText());
            System.setProperty("https.proxyHost", jTFProxyIP.getText());
            System.setProperty("https.proxyPort", jTFProxyPort.getText());
        } else {
            System.clearProperty("http.proxyHost");
            System.clearProperty("http.proxyPort");
            System.clearProperty("https.proxyHost");
            System.clearProperty("https.proxyPort");
        }

        try {

            URL url = URI.create(link).toURL();
            HttpURLConnection urlConnection = (HttpURLConnection) url.openConnection();
            urlConnection.setRequestProperty("Range", "bytes=0-" + (downloadSize - 1));
            urlConnection.connect();

            InputStream inputStream = urlConnection.getInputStream();
            int chr = 1;
            while (chr != -1) {
                chr = inputStream.read();
                if (chr != -1) {
                    result.append((char) chr);
                }
            }

            if (jCBProxy.isSelected()) {
                System.clearProperty("http.proxyHost");
                System.clearProperty("http.proxyPort");
                System.clearProperty("https.proxyHost");
                System.clearProperty("https.proxyPort");
            }

        } catch (IOException ex) {
            errorText = armyName + " (" + link + "): URL not reachable...";
            jLBStatus.setText("An error occured while retrieving data from URL...");
            if (jCBProxy.isSelected()) {
                System.clearProperty("http.proxyHost");
                System.clearProperty("http.proxyPort");
                System.clearProperty("https.proxyHost");
                System.clearProperty("https.proxyPort");
            }
        }

        return result.toString().getBytes();
    }

    /**
     * Launches the update dialog as a standalone Swing window.
     *
     * @param args unused command-line arguments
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
            java.util.logging.Logger.getLogger(GetUpdates.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        }

        /* Create and display the dialog */
        java.awt.EventQueue.invokeLater(() -> {
            GetUpdates dialog = new GetUpdates(new javax.swing.JFrame(), true);
            dialog.addWindowListener(new java.awt.event.WindowAdapter() {
                @Override
                /**
                 * Hides the updater window when its window-closing event is received.
                 *
                 * @param e window event that triggered the close request
                 */
                public void windowClosing(java.awt.event.WindowEvent e) {
                    System.exit(0);
                }
            });
            //String tmp = new String(dialog.getHttpPart("http://armycreator.de/datafiles/chaos_trinity.xml", 2048));
            //System.out.println("Size: " + tmp.length() + "\n" + tmp);
            //System.exit(0);
            dialog.setVisible(true);
            // List<ExternalUpdateFiles> tmp = dialog.getExternalFiles();
            // System.out.println(tmp);
        });
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton jBtnAddDatafile;
    private javax.swing.JButton jBtnCheckDataFiles;
    private javax.swing.JButton jBtnCheckUpdates;
    private javax.swing.JButton jBtnDeleteSelectedDatafiles;
    private javax.swing.JButton jBtnUpdateSelectedDatafiles;
    private javax.swing.JButton jBtnclose;
    private javax.swing.JCheckBox jCBHttps;
    private javax.swing.JCheckBox jCBProxy;
    private javax.swing.JComboBox<String> jCBUpdateChannel;
    private javax.swing.JLabel jLBStatus;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabelUpdateChannel;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JSeparator jSeparator1;
    private javax.swing.JSeparator jSeparator2;
    private javax.swing.JTextField jTFProxyIP;
    private javax.swing.JTextField jTFProxyPort;
    private javax.swing.JTable jTbDatafiles;
    // End of variables declaration//GEN-END:variables

}
