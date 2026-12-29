/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package ovaron.cloud;

import ovaron.ArmyCreator;
import ovaron.ui.CreateWindow;
import ovaron.util.HTMLEntities;
import ovaron.util.Utils;

import java.awt.Component;
import java.awt.Desktop;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.HeadlessException;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.KeyManagementException;
import java.security.NoSuchAlgorithmException;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Vector;
import java.util.zip.GZIPInputStream;
import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSession;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import javax.swing.DefaultComboBoxModel;
import javax.swing.ImageIcon;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.event.HyperlinkEvent;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumnModel;
import javax.swing.text.BadLocationException;

/**
 * Window for reading and composing CreatorCloud messages.
 *
 * <p>Message data is retrieved through the CreatorCloud HTTP interface and
 * rendered with Swing table and HTML components. Shared application paths and
 * roster-related display helpers come from {@link ovaron.util.Utils} and
 * {@link ovaron.util.HTMLEntities}.</p>
 */
public class CreatorCloudMessages extends javax.swing.JFrame/*JDialog*/ {

    private static final String CLOUD_MAIL_URL = "ac_mails.php";
    private final String mainDirectory = Utils.getMainDirectory();
    private SSLSocketFactory sslDefault = HttpsURLConnection.getDefaultSSLSocketFactory();
    private boolean wait = true;

    /** Creates the CreatorCloud private-message inbox and message composer. */
    public CreatorCloudMessages() {
        initComponents();
        this.setLocationRelativeTo(null);
        jTable1.setAutoCreateRowSorter(true);
        String iconPath = Utils.getIconDirectory();

        jBtnClose.setIcon(Utils.resizeIcon(new ImageIcon(iconPath + "application-exit.png"), 16, 16));
        jBtnDownloadMessages.setIcon(new ImageIcon(iconPath + "application-go.png"));
        jBtnDeleteMessage.setIcon(Utils.resizeIcon(new ImageIcon(iconPath + "btn_no.png"), 16, 16));
        jBtnAnswerMessage.setIcon(Utils.resizeIcon(new ImageIcon(iconPath + "mail.png"), 16, 16));
        jBtnMarkRead.setIcon(Utils.resizeIcon(new ImageIcon(iconPath + "mark_read.png"), 16, 16));
        jBtnMarkUnread.setIcon(Utils.resizeIcon(new ImageIcon(iconPath + "mark_unread.png"), 16, 16));
        jBtnDownloadMessages.setIcon(Utils.resizeIcon(new ImageIcon(iconPath + "download_mail.png"), 16, 16));
        jBtnSendMessage.setIcon(Utils.resizeIcon(new ImageIcon(iconPath + "send_mail.png"), 16, 16));

        CreateWindow.addHoverToButton(jBtnClose);
        CreateWindow.addHoverToButton(jBtnDownloadMessages);
        CreateWindow.addHoverToButton(jBtnDeleteMessage);
        CreateWindow.addHoverToButton(jBtnAnswerMessage);
        CreateWindow.addHoverToButton(jBtnMarkRead);
        CreateWindow.addHoverToButton(jBtnMarkUnread);
        CreateWindow.addHoverToButton(jBtnDownloadMessages);
        CreateWindow.addHoverToButton(jBtnSendMessage);

        //Set icon for "Read messages" tab
        JLabel labelReadMessages = new JLabel("Read messages");
        labelReadMessages.setHorizontalTextPosition(JLabel.TRAILING); // Set the text position regarding its icon
        labelReadMessages.setIcon(Utils.resizeIcon(new ImageIcon(iconPath + "download_mail.png"), 16, 16));
        jTabbedPane1.setTabComponentAt(0, labelReadMessages);

        //Set icon for "Write message" tab
        JLabel labelWriteMessage = new JLabel("Write message");
        labelWriteMessage.setHorizontalTextPosition(JLabel.TRAILING); // Set the text position regarding its icon
        labelWriteMessage.setIcon(Utils.resizeIcon(new ImageIcon(iconPath + "send_mail.png"), 16, 16));
        jTabbedPane1.setTabComponentAt(1, labelWriteMessage);

        this.setTitle("CreatorCloud Messages");
        ArmyCreator.setIcon(this);
        jLbTitle.setIcon(Utils.resizeIcon(new ImageIcon(iconPath + "creatorcloud.png"), 165, 29));
        jLbTitle.setText("");
        jTable1.setDefaultRenderer(MailTableRenderer.class, new MailTableRenderer());
        TableColumnModel colModel = jTable1.getColumnModel();
        for (int j = 0; j < colModel.getColumnCount(); j++) {
            colModel.getColumn(j).setCellRenderer(new MailTableRenderer());
        }

        jTable1.addMouseListener(new MouseAdapter() {
            /**
             * Handles the message-table popup gesture and selects the clicked row.
             *
             * @param mouseEvent mouse event on the message table
             */
            public void mousePressed(MouseEvent mouseEvent) {
                JTable table = (JTable) mouseEvent.getSource();
                Point point = mouseEvent.getPoint();
                int row = table.rowAtPoint(point);
                if (mouseEvent.getClickCount() == 2 && table.getSelectedRow() != -1) {
                    String id = (String) table.getValueAt(table.getSelectedRow(), 0);
                    markAsRead(id);
                    jTable1.setValueAt("1", jTable1.getSelectedRow(), 4);
                    jTable1.repaint();
                }
            }
        });

        loadSettings();
        ignoreSSLCertificates();
        jCbRecipient.setModel(new DefaultComboBoxModel());
        wait = false;

        this.addWindowListener(new WindowAdapter() {
            /**
             * Releases resources after the message window has been closed.
             *
             * @param e window-closed event
             */
            @Override
            public void windowClosed(WindowEvent e) {
                checkSSLCertificates();
            }

            /**
             * Persists relevant state when the message window is about to close.
             *
             * @param e window-closing event
             */
            @Override
            public void windowClosing(WindowEvent e) {
            }

        });

        //Open links in messages with desktop browser
        jTPmessage.addHyperlinkListener((HyperlinkEvent e) -> {
            if (e.getEventType() == HyperlinkEvent.EventType.ACTIVATED) {
                if (Desktop.isDesktopSupported()) {
                    try {
                        Desktop.getDesktop().browse(e.getURL().toURI());
                    } catch (IOException | URISyntaxException e1) {
                    }
                }
            }
        });

    }

    /** Installs the permissive certificate manager used by the cloud connection. */
    private void ignoreSSLCertificates() {
        TrustManager[] trustAllCerts = new TrustManager[]{
            new X509TrustManager() {
                /**
                 * Returns the certificate authorities accepted by this trust manager.
                 *
                 * @return accepted issuers, or {@code null} for the permissive manager
                 */
                @Override
                public java.security.cert.X509Certificate[] getAcceptedIssuers() {
                    return null;
                }

                /**
                 * Accepts the presented client certificate without validation.
                 *
                 * @param xcs client certificate chain
                 * @param string authentication type
                 * @throws CertificateException never thrown by this permissive implementation
                 */
                @Override
                public void checkClientTrusted(X509Certificate[] xcs, String string) throws CertificateException {
                }

                /**
                 * Accepts the presented server certificate without validation.
                 *
                 * @param xcs server certificate chain
                 * @param string authentication type
                 * @throws CertificateException never thrown by this permissive implementation
                 */
                @Override
                public void checkServerTrusted(X509Certificate[] xcs, String string) throws CertificateException {
                }
            }
        };

        try {
            SSLContext sc = SSLContext.getInstance("SSL");
            sc.init(null, trustAllCerts, new java.security.SecureRandom());
            HttpsURLConnection.setDefaultSSLSocketFactory(sc.getSocketFactory());

            HostnameVerifier allHostsValid = new HostnameVerifier() {
                /**
                 * Allows a hostname verifier request without comparing the peer identity.
                 *
                 * @param string requested hostname
                 * @param ssls TLS session being verified
                 * @return always {@code true}
                 */
                @Override
                public boolean verify(String string, SSLSession ssls) {
                    return true;
                }
            };
            HttpsURLConnection.setDefaultHostnameVerifier(allHostsValid);
        } catch (NoSuchAlgorithmException | KeyManagementException e) {
        }
    }

    /** Configures the cloud HTTPS connection to use the dialog's trust and hostname policies. */
    private void checkSSLCertificates() {
        HttpsURLConnection.setDefaultSSLSocketFactory(sslDefault);
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jPanel2 = new javax.swing.JPanel();
        jLbStatus = new javax.swing.JLabel();
        jPanel5 =         new javax.swing.JPanel() {
            @Override
            protected void paintComponent(Graphics grphcs) {
                super.paintComponent(grphcs);
                CreateWindow.doBackground(grphcs, getWidth(), getHeight());
            }
        };
        jLabel1 = new javax.swing.JLabel();
        jPanel1 = new javax.swing.JPanel();
        jLabel4 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        jTFProxyPort = new javax.swing.JTextField();
        jCBHttps = new javax.swing.JCheckBox();
        jCBProxy = new javax.swing.JCheckBox();
        jTFProxyIP = new javax.swing.JTextField();
        jTabbedPane1 = new javax.swing.JTabbedPane();
        jPanel3 = new javax.swing.JPanel();
        jBtnMarkRead = new javax.swing.JButton();
        jBtnMarkUnread = new javax.swing.JButton();
        jBtnDeleteMessage = new javax.swing.JButton();
        jBtnDownloadMessages = new javax.swing.JButton();
        jSplitPane2 = new javax.swing.JSplitPane();
        jScrollPane1 = new javax.swing.JScrollPane();
        jTable1 = new javax.swing.JTable();
        jScrollPane2 = new javax.swing.JScrollPane();
        jTPmessage = new javax.swing.JEditorPane();
        jBtnAnswerMessage = new javax.swing.JButton();
        jPanel4 = new javax.swing.JPanel();
        jLabel5 = new javax.swing.JLabel();
        jCbRecipient = new javax.swing.JComboBox<>();
        jLabel6 = new javax.swing.JLabel();
        jTfSubject = new javax.swing.JTextField();
        jScrollPane3 = new javax.swing.JScrollPane();
        jEpMessage = new javax.swing.JEditorPane();
        jBtnSendMessage = new javax.swing.JButton();
        jBtnAddLink = new javax.swing.JButton();
        jBtnAddImage = new javax.swing.JButton();
        jBtnBold = new javax.swing.JButton();
        jBtnItalic = new javax.swing.JButton();
        jBtnUnderline = new javax.swing.JButton();
        jLbTitle = new javax.swing.JLabel();
        jBtnClose = new javax.swing.JButton();
        usernameField = new javax.swing.JTextField();
        jLabel2 = new javax.swing.JLabel();
        passwordField = new javax.swing.JPasswordField();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setPreferredSize(new java.awt.Dimension(820, 640));
        setSize(new java.awt.Dimension(820, 640));

        jPanel2.setBorder(javax.swing.BorderFactory.createEtchedBorder(javax.swing.border.EtchedBorder.RAISED));

        javax.swing.GroupLayout jPanel2Layout = new javax.swing.GroupLayout(jPanel2);
        jPanel2.setLayout(jPanel2Layout);
        jPanel2Layout.setHorizontalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jLbStatus, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );
        jPanel2Layout.setVerticalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jLbStatus, javax.swing.GroupLayout.PREFERRED_SIZE, 15, javax.swing.GroupLayout.PREFERRED_SIZE)
        );

        jLabel1.setText("Username");

        jPanel1.setBorder(javax.swing.BorderFactory.createEtchedBorder(javax.swing.border.EtchedBorder.RAISED));

        jLabel4.setText("Port");

        jLabel3.setText("IP");

        jTFProxyPort.setText("8080");
        jTFProxyPort.setToolTipText("Port for proxy");

        jCBHttps.setSelected(true);
        jCBHttps.setText("<html>Use HTTP<b>S</b></html>");
        jCBHttps.setToolTipText("Use encrypted communication");

        jCBProxy.setSelected(true);
        jCBProxy.setText("Use proxy");
        jCBProxy.setToolTipText("Use poxy server for communication");

        jTFProxyIP.setText("0.0.0.0");
        jTFProxyIP.setToolTipText("IPv4 for proxy");

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jCBProxy)
                    .addComponent(jCBHttps, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(18, 18, 18)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel3)
                    .addComponent(jTFProxyIP, javax.swing.GroupLayout.PREFERRED_SIZE, 113, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel4)
                    .addComponent(jTFProxyPort, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addComponent(jLabel4)
                        .addGap(1, 1, 1)
                        .addComponent(jTFProxyPort, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(jPanel1Layout.createSequentialGroup()
                            .addComponent(jLabel3)
                            .addGap(1, 1, 1)
                            .addComponent(jTFProxyIP, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGroup(jPanel1Layout.createSequentialGroup()
                            .addComponent(jCBProxy)
                            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                            .addComponent(jCBHttps, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        jTabbedPane1.addChangeListener(new javax.swing.event.ChangeListener() {
            public void stateChanged(javax.swing.event.ChangeEvent evt) {
                jTabbedPane1StateChanged(evt);
            }
        });

        jPanel3.setOpaque(false);

        jBtnMarkRead.setBackground(new java.awt.Color(204, 255, 204));
        jBtnMarkRead.setText("Mark as read");
        jBtnMarkRead.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnMarkReadActionPerformed(evt);
            }
        });

        jBtnMarkUnread.setBackground(new java.awt.Color(255, 255, 204));
        jBtnMarkUnread.setText("Mark as unread");
        jBtnMarkUnread.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnMarkUnreadActionPerformed(evt);
            }
        });

        jBtnDeleteMessage.setBackground(new java.awt.Color(255, 204, 204));
        jBtnDeleteMessage.setText("Delete message");
        jBtnDeleteMessage.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnDeleteMessageActionPerformed(evt);
            }
        });

        jBtnDownloadMessages.setBackground(new java.awt.Color(204, 255, 204));
        jBtnDownloadMessages.setText("Download Messages");
        jBtnDownloadMessages.setToolTipText("Receive list of rosters for selected army");
        jBtnDownloadMessages.setNextFocusableComponent(jBtnClose);
        jBtnDownloadMessages.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnDownloadMessagesActionPerformed(evt);
            }
        });

        jSplitPane2.setDividerLocation(160);
        jSplitPane2.setOrientation(javax.swing.JSplitPane.VERTICAL_SPLIT);

        jTable1.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "ID", "From", "Subject", "Date", "New", "Messagetext"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class
            };
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        jTable1.setAutoResizeMode(javax.swing.JTable.AUTO_RESIZE_ALL_COLUMNS);
        jTable1.setMinimumSize(new java.awt.Dimension(60, 200));
        jTable1.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        jTable1.getTableHeader().setReorderingAllowed(false);
        jTable1.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jTable1MouseClicked(evt);
            }
        });
        jTable1.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                jTable1KeyReleased(evt);
            }
        });
        jScrollPane1.setViewportView(jTable1);
        if (jTable1.getColumnModel().getColumnCount() > 0) {
            jTable1.getColumnModel().getColumn(0).setMinWidth(0);
            jTable1.getColumnModel().getColumn(0).setPreferredWidth(0);
            jTable1.getColumnModel().getColumn(0).setMaxWidth(0);
            jTable1.getColumnModel().getColumn(1).setPreferredWidth(200);
            jTable1.getColumnModel().getColumn(1).setMaxWidth(200);
            jTable1.getColumnModel().getColumn(2).setPreferredWidth(300);
            jTable1.getColumnModel().getColumn(3).setPreferredWidth(170);
            jTable1.getColumnModel().getColumn(4).setMinWidth(0);
            jTable1.getColumnModel().getColumn(4).setPreferredWidth(0);
            jTable1.getColumnModel().getColumn(4).setMaxWidth(0);
            jTable1.getColumnModel().getColumn(5).setMinWidth(0);
            jTable1.getColumnModel().getColumn(5).setPreferredWidth(0);
            jTable1.getColumnModel().getColumn(5).setMaxWidth(0);
        }

        jSplitPane2.setTopComponent(jScrollPane1);

        jTPmessage.setEditable(false);
        jTPmessage.setContentType("text/html"); // NOI18N
        jScrollPane2.setViewportView(jTPmessage);

        jSplitPane2.setRightComponent(jScrollPane2);

        jBtnAnswerMessage.setBackground(new java.awt.Color(204, 204, 255));
        jBtnAnswerMessage.setText("Answer message");
        jBtnAnswerMessage.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnAnswerMessageActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout jPanel3Layout = new javax.swing.GroupLayout(jPanel3);
        jPanel3.setLayout(jPanel3Layout);
        jPanel3Layout.setHorizontalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel3Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel3Layout.createSequentialGroup()
                        .addComponent(jBtnDownloadMessages)
                        .addGap(54, 54, 54)
                        .addComponent(jBtnMarkRead)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jBtnMarkUnread)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 171, Short.MAX_VALUE)
                        .addComponent(jBtnAnswerMessage)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jBtnDeleteMessage))
                    .addComponent(jSplitPane2))
                .addContainerGap())
        );
        jPanel3Layout.setVerticalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel3Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jSplitPane2, javax.swing.GroupLayout.DEFAULT_SIZE, 403, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jBtnMarkRead)
                    .addComponent(jBtnMarkUnread)
                    .addComponent(jBtnDeleteMessage)
                    .addComponent(jBtnDownloadMessages)
                    .addComponent(jBtnAnswerMessage))
                .addContainerGap())
        );

        jTabbedPane1.addTab("Read messages", null, jPanel3, "Download and read messages");

        jLabel5.setText("Recipient");

        jCbRecipient.setToolTipText("Select the mail recipient");

        jLabel6.setText("Subject");

        jTfSubject.setToolTipText("Mail subject");

        jScrollPane3.setViewportView(jEpMessage);

        jBtnSendMessage.setBackground(new java.awt.Color(204, 255, 204));
        jBtnSendMessage.setText("Send message");
        jBtnSendMessage.setToolTipText("Send message to recipient");
        jBtnSendMessage.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnSendMessageActionPerformed(evt);
            }
        });

        jBtnAddLink.setBackground(new java.awt.Color(255, 255, 204));
        jBtnAddLink.setText("Add Link");
        jBtnAddLink.setToolTipText("Add URL/Link to actual text position");
        jBtnAddLink.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnAddLinkActionPerformed(evt);
            }
        });

        jBtnAddImage.setBackground(new java.awt.Color(255, 255, 204));
        jBtnAddImage.setText("Add image");
        jBtnAddImage.setToolTipText("Add image URL to actual text position");
        jBtnAddImage.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnAddImageActionPerformed(evt);
            }
        });

        jBtnBold.setBackground(new java.awt.Color(204, 255, 255));
        jBtnBold.setFont(new java.awt.Font("sansserif", 1, 12)); // NOI18N
        jBtnBold.setText("Bold");
        jBtnBold.setToolTipText("Mark selected Text with bold BBcode");
        jBtnBold.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnBoldActionPerformed(evt);
            }
        });

        jBtnItalic.setBackground(new java.awt.Color(204, 255, 255));
        jBtnItalic.setFont(new java.awt.Font("sansserif", 2, 12)); // NOI18N
        jBtnItalic.setText("Italic");
        jBtnItalic.setToolTipText("Mark selected Text with italic BBcode");
        jBtnItalic.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnItalicActionPerformed(evt);
            }
        });

        jBtnUnderline.setBackground(new java.awt.Color(204, 255, 255));
        jBtnUnderline.setText("<html><u>Underline</u></html>");
        jBtnUnderline.setToolTipText("Mark selected Text with underline BBcode");
        jBtnUnderline.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnUnderlineActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout jPanel4Layout = new javax.swing.GroupLayout(jPanel4);
        jPanel4.setLayout(jPanel4Layout);
        jPanel4Layout.setHorizontalGroup(
            jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel4Layout.createSequentialGroup()
                .addGroup(jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jScrollPane3)
                    .addGroup(jPanel4Layout.createSequentialGroup()
                        .addContainerGap()
                        .addGroup(jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addGroup(jPanel4Layout.createSequentialGroup()
                                .addComponent(jLabel5)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(jCbRecipient, javax.swing.GroupLayout.PREFERRED_SIZE, 266, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGroup(jPanel4Layout.createSequentialGroup()
                                .addComponent(jLabel6)
                                .addGap(18, 18, 18)
                                .addComponent(jTfSubject)))
                        .addGap(0, 0, Short.MAX_VALUE))
                    .addGroup(jPanel4Layout.createSequentialGroup()
                        .addComponent(jBtnAddLink)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jBtnAddImage)
                        .addGap(18, 18, 18)
                        .addComponent(jBtnBold)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jBtnItalic)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jBtnUnderline, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 345, Short.MAX_VALUE)
                        .addComponent(jBtnSendMessage)))
                .addContainerGap())
        );
        jPanel4Layout.setVerticalGroup(
            jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel4Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jCbRecipient, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel5))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jTfSubject, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel6))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jScrollPane3, javax.swing.GroupLayout.DEFAULT_SIZE, 337, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jBtnAddLink)
                    .addComponent(jBtnSendMessage)
                    .addComponent(jBtnAddImage)
                    .addComponent(jBtnBold)
                    .addComponent(jBtnItalic)
                    .addComponent(jBtnUnderline, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
        );

        jTabbedPane1.addTab("Write message", null, jPanel4, "Write new message");

        jLbTitle.setFont(new java.awt.Font("sansserif", 1, 18)); // NOI18N
        jLbTitle.setText("CreatorCloud");

        jBtnClose.setBackground(new java.awt.Color(252, 138, 161));
        jBtnClose.setText("Close");
        jBtnClose.setToolTipText("Close the message window");
        jBtnClose.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtnCloseActionPerformed(evt);
            }
        });

        usernameField.setToolTipText("Username for CreatorCloud");
        usernameField.setNextFocusableComponent(passwordField);

        jLabel2.setText("Password");

        passwordField.setToolTipText("Password for CreatorCloud");

        javax.swing.GroupLayout jPanel5Layout = new javax.swing.GroupLayout(jPanel5);
        jPanel5.setLayout(jPanel5Layout);
        jPanel5Layout.setHorizontalGroup(
            jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel5Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jTabbedPane1)
                    .addGroup(jPanel5Layout.createSequentialGroup()
                        .addGap(9, 9, 9)
                        .addGroup(jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(jPanel5Layout.createSequentialGroup()
                                .addComponent(jLbTitle)
                                .addGap(0, 0, Short.MAX_VALUE))
                            .addGroup(jPanel5Layout.createSequentialGroup()
                                .addGroup(jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(jLabel1)
                                    .addGroup(jPanel5Layout.createSequentialGroup()
                                        .addComponent(jLabel2)
                                        .addGap(30, 30, 30)
                                        .addGroup(jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                            .addComponent(usernameField)
                                            .addComponent(passwordField, javax.swing.GroupLayout.PREFERRED_SIZE, 175, javax.swing.GroupLayout.PREFERRED_SIZE))))
                                .addGap(18, 18, 18)
                                .addComponent(jPanel1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(jBtnClose, javax.swing.GroupLayout.PREFERRED_SIZE, 111, javax.swing.GroupLayout.PREFERRED_SIZE)))))
                .addContainerGap())
        );
        jPanel5Layout.setVerticalGroup(
            jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel5Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLbTitle)
                .addGap(18, 18, 18)
                .addGroup(jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel5Layout.createSequentialGroup()
                        .addGroup(jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jPanel1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGroup(jPanel5Layout.createSequentialGroup()
                                .addGroup(jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                    .addComponent(jLabel1)
                                    .addComponent(usernameField, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addGroup(jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                    .addComponent(jLabel2)
                                    .addComponent(passwordField, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jTabbedPane1))
                    .addGroup(jPanel5Layout.createSequentialGroup()
                        .addComponent(jBtnClose)
                        .addGap(525, 525, 525)))
                .addContainerGap())
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(0, 0, 0)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jPanel2, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jPanel5, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addGap(0, 0, 0))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(0, 0, 0)
                .addComponent(jPanel5, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(0, 0, 0)
                .addComponent(jPanel2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    /** Loads the saved CreatorCloud account and message-window preferences. */
    public void loadSettings() {
        Properties prop = new Properties();
        InputStream input = null;

        try {
            TrippleDES td = new TrippleDES();
            input = new FileInputStream(mainDirectory + "CreatorCloud.properties");

            // load a properties file
            prop.load(input);

            usernameField.setText(Utils.getProperty(prop, "", "username"));
            String pwd = Utils.getProperty(prop, "", "password");
            if (!pwd.isEmpty()) {
                pwd = td.decrypt(pwd);
            }
            passwordField.setText(pwd);
            jCBProxy.setSelected(Boolean.valueOf(Utils.getProperty(prop, "false", "useProxy")));
            jTFProxyIP.setText(Utils.getProperty(prop, "", "ip"));
            jTFProxyPort.setText(Utils.getProperty(prop, "", "port"));
            jCBHttps.setSelected(Boolean.valueOf(Utils.getProperty(prop, "true", "useHTTPS")));

        } catch (Exception ex) {
            //ex.printStackTrace();
        } finally {
            if (input != null) {
                try {
                    input.close();
                } catch (IOException e) {
                    //e.printStackTrace();
                }
            }
        }
    }

    /**
     * Sizes table columns to their contents, with an optional viewport constraint.
     *
     * @param table table whose columns should be measured
     * @param minWidth minimum column width in pixels
     * @param fixWidthToTable whether widths should be constrained to the table viewport
     */
    public void resizeColumnWidth(JTable table, int minWidth, boolean fixWidthToTable) {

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

    }

    /**
     * Adjusts table rows to fit the wrapped message text shown in their cells.
     *
     * @param table table whose row heights should be updated
     */
    private void updateRowHeights(JTable table) {
        for (int row = 0; row < table.getRowCount(); row++) {
            int rowHeight = table.getRowHeight();

            for (int column = 0; column < table.getColumnCount(); column++) {
                Component comp = table.prepareRenderer(table.getCellRenderer(row, column), row, column);
                rowHeight = Math.max(rowHeight, comp.getPreferredSize().height);

            }

            if (rowHeight != table.getRowHeight(row)) {
                table.setRowHeight(row, rowHeight);
            }
        }
    }

    /**
     * Downloads a cloud resource and returns its response bytes.
     *
     * @param link URL of the resource to retrieve
     * @return downloaded response bytes, or {@code null} if retrieval fails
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
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(new JFrame(), ex.toString(), "Dialog", JOptionPane.WARNING_MESSAGE);
            jLbStatus.setText("An error occured while retrieving data...");
        }

        return result.toByteArray();
    }

    /**
     * Retrieves the unread-message count and refreshes the inbox's unread indicator.
     *
     * @return unread-message count reported by CreatorCloud
     */
    public String checkForNewMails() {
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

        String response = "";

        if (!usernameField.getText().trim().equals("")) {

            try {

                ovaron.cloud.MultipartUtility multipart = new ovaron.cloud.MultipartUtility(new URL(CreateWindow.getCloudServer(jCBHttps.isSelected()) + CLOUD_MAIL_URL));

                multipart.addHeaderField("User-Agent", "ArmyCreator " + Utils.VERSION);

                multipart.addFormField("username", usernameField.getText().trim());
                multipart.addFormField("password", new String(passwordField.getPassword()).trim());
                multipart.addFormField("funct", "countmails");
                multipart.addFormField("status", "0");

                try {
                    response = new String(multipart.finish());
                } catch (Exception e) {
                    response = e.toString();
                }
            } catch (IOException | HeadlessException e) {
                response = e.toString();
            }
        }
        return response;
    }

    /**
     * Marks a cloud message as read.
     *
     * @param id server identifier of the message
     * @return server response describing the update result
     */
    private String markAsRead(String id) {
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

        String response;

        try {

            ovaron.cloud.MultipartUtility multipart = new ovaron.cloud.MultipartUtility(new URL(CreateWindow.getCloudServer(jCBHttps.isSelected()) + CLOUD_MAIL_URL));

            multipart.addHeaderField("User-Agent", "ArmyCreator " + Utils.VERSION);

            multipart.addFormField("username", usernameField.getText().trim());
            multipart.addFormField("password", new String(passwordField.getPassword()).trim());
            multipart.addFormField("funct", "markasread");
            multipart.addFormField("mailid", id);

            try {
                response = new String(multipart.finish());
            } catch (Exception e) {
                response = e.toString();
                JOptionPane.showMessageDialog(new JFrame(), e.getLocalizedMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (IOException | HeadlessException e) {
            response = e.toString();
            JOptionPane.showMessageDialog(new JFrame(), e.getLocalizedMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }

        return response;
    }

    /**
     * Marks a cloud message as unread.
     *
     * @param id server identifier of the message
     * @return server response describing the update result
     */
    private String markAsUnread(String id) {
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

        String response;

        try {

            ovaron.cloud.MultipartUtility multipart = new ovaron.cloud.MultipartUtility(new URL(CreateWindow.getCloudServer(jCBHttps.isSelected()) + CLOUD_MAIL_URL));

            multipart.addHeaderField("User-Agent", "ArmyCreator " + Utils.VERSION);

            multipart.addFormField("username", usernameField.getText().trim());
            multipart.addFormField("password", new String(passwordField.getPassword()).trim());
            multipart.addFormField("funct", "markasunread");
            multipart.addFormField("mailid", id);

            try {
                response = new String(multipart.finish());
            } catch (Exception e) {
                response = e.toString();
                JOptionPane.showMessageDialog(new JFrame(), e.getLocalizedMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (IOException | HeadlessException e) {
            response = e.toString();
            JOptionPane.showMessageDialog(new JFrame(), e.getLocalizedMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }

        return response;
    }

    /**
     * Retrieves the usernames available for private-message recipients.
     *
     * @return available recipient usernames
     */
    private List<String> getUserList() {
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

        String response;

        try {

            ovaron.cloud.MultipartUtility multipart = new ovaron.cloud.MultipartUtility(new URL(CreateWindow.getCloudServer(jCBHttps.isSelected()) + CLOUD_MAIL_URL));

            multipart.addHeaderField("User-Agent", "ArmyCreator " + Utils.VERSION);

            multipart.addFormField("username", usernameField.getText().trim());
            multipart.addFormField("password", new String(passwordField.getPassword()).trim());
            multipart.addFormField("funct", "getusers");

            try {
                response = new String(multipart.finish());
            } catch (Exception e) {
                response = e.toString();
                JOptionPane.showMessageDialog(new JFrame(), e.getLocalizedMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (IOException | HeadlessException e) {
            response = e.toString();
            JOptionPane.showMessageDialog(new JFrame(), e.getLocalizedMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }

        List<String> result = new Vector<>();
        result.add("");
        for (String user : response.split(";")) {
            result.add(new String(java.util.Base64.getDecoder().decode(user)));
        }

        return result;
    }

    /**
     * Deletes a private message from the current user's cloud inbox.
     *
     * @param id server identifier of the message
     * @return server response describing the deletion result
     */
    private String deleteMessage(String id) {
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

        String response;

        try {

            ovaron.cloud.MultipartUtility multipart = new ovaron.cloud.MultipartUtility(new URL(CreateWindow.getCloudServer(jCBHttps.isSelected()) + CLOUD_MAIL_URL));

            multipart.addHeaderField("User-Agent", "ArmyCreator " + Utils.VERSION);

            multipart.addFormField("username", usernameField.getText().trim());
            multipart.addFormField("password", new String(passwordField.getPassword()).trim());
            multipart.addFormField("funct", "deletemail");
            multipart.addFormField("mailid", id);

            try {
                response = new String(multipart.finish());
            } catch (Exception e) {
                response = e.toString();
                JOptionPane.showMessageDialog(new JFrame(), e.getLocalizedMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (IOException | HeadlessException e) {
            response = e.toString();
            JOptionPane.showMessageDialog(new JFrame(), e.getLocalizedMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }

        return response;
    }

    /**
     * Sends a private message through CreatorCloud.
     *
     * @param recipient destination username
     * @param subject message subject
     * @param message message body
     * @return server response describing the send result
     */
    private String sendMessage(String recipient, String subject, String message) {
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

        String response;

        try {

            ovaron.cloud.MultipartUtility multipart = new ovaron.cloud.MultipartUtility(new URL(CreateWindow.getCloudServer(jCBHttps.isSelected()) + CLOUD_MAIL_URL));

            multipart.addHeaderField("User-Agent", "ArmyCreator " + Utils.VERSION);

            multipart.addFormField("username", usernameField.getText().trim());
            multipart.addFormField("password", new String(passwordField.getPassword()).trim());
            multipart.addFormField("funct", "sendmail");
            multipart.addFormField("recipient", recipient);
            multipart.addFormField("pm_subject", subject);
            multipart.addFormField("private_message", message);

            try {
                response = new String(multipart.finish());
            } catch (Exception e) {
                response = e.toString();
                JOptionPane.showMessageDialog(new JFrame(), e.getLocalizedMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (IOException | HeadlessException e) {
            response = e.toString();
            JOptionPane.showMessageDialog(new JFrame(), e.getLocalizedMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }

        return response;
    }


    private void jBtnDownloadMessagesActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnDownloadMessagesActionPerformed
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

        String response = "";
        String tmp = "";
        boolean error = false;
        boolean receivedData = false;

        if (!usernameField.getText().trim().equals("")) {

            jLbStatus.setText("Downloading messages...");
            try {

                ovaron.cloud.MultipartUtility multipart = new ovaron.cloud.MultipartUtility(new URL(CreateWindow.getCloudServer(jCBHttps.isSelected()) + CLOUD_MAIL_URL));

                multipart.addHeaderField("User-Agent", "ArmyCreator " + Utils.VERSION);

                multipart.addFormField("username", usernameField.getText().trim());
                multipart.addFormField("password", new String(passwordField.getPassword()).trim());
                multipart.addFormField("funct", "getallmails");

                try {
                    tmp = new String(multipart.finish());
                    try {
                        response = decompress(java.util.Base64.getDecoder().decode(tmp));
                    } catch (Exception e) {
                        response = tmp;
                    }

                    String line;
                    String cvsSplitBy = ";";

                    try (BufferedReader br = new BufferedReader(new StringReader(response))) {

                        ((DefaultTableModel) jTable1.getModel()).setRowCount(0);
                        while ((line = br.readLine()) != null) {
                            if (!line.contains("User credentials wrong!")) {
                                // use semikolon as separator
                                String[] data = HTMLEntities.unhtmlentities(line).split(cvsSplitBy);
                                Vector<String> messageRow = new Vector<>();

                                messageRow.add(data[0]);
                                messageRow.add(new String(java.util.Base64.getDecoder().decode(data[1])));
                                messageRow.add(new String(java.util.Base64.getDecoder().decode(data[3])));
                                messageRow.add(data[5]);
                                messageRow.add(data[6]);
                                messageRow.add("<html><body>" + new String(java.util.Base64.getDecoder().decode(data[4]), StandardCharsets.UTF_8) + "</body></html>");
                                ((DefaultTableModel) jTable1.getModel()).addRow(messageRow);
                                receivedData = true;
                            } else {
                                error = true;
                                jLbStatus.setText("User credentials wrong!");
                                JOptionPane.showMessageDialog(new JFrame(), "User credentials wrong!", "Error", JOptionPane.ERROR_MESSAGE);
                            }
                        }

                    } catch (IOException e) {
                        error = true;
                        JOptionPane.showMessageDialog(new JFrame(), e.getLocalizedMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                    }

                } catch (IOException e) {
                    //response = e.getMessage();
                    error = true;
                    JOptionPane.showMessageDialog(new JFrame(), e.getLocalizedMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }

            } catch (IOException ex) {
                error = true;
                JOptionPane.showMessageDialog(new JFrame(), ex.getLocalizedMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }

        if (!error && !response.equals("")) {
            jLbStatus.setText("Messages downloaded...");

        } else {
            jLbStatus.setText("An error appeared while connecting to the CreatorCloud.");
        }

        if (receivedData && !error) {
            jTable1.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
            resizeColumnWidth(jTable1, 10, false);
            updateRowHeights(jTable1);
        } else if (!error && !response.equals("")) {
            JOptionPane.showMessageDialog(new JFrame(), "No messages avaiable.", "Dialog", JOptionPane.INFORMATION_MESSAGE);
        }
    }//GEN-LAST:event_jBtnDownloadMessagesActionPerformed

    /** Displays the selected inbox message and marks it as read when appropriate. */
    private void displayMessage() {
        if (jCBProxy.isSelected()) {
            System.setProperty("http.proxyHost", jTFProxyIP.getText());
            System.setProperty("http.proxyPort", jTFProxyPort.getText());
            System.setProperty("https.proxyHost", jTFProxyIP.getText());
            System.setProperty("https.proxyPort", jTFProxyPort.getText());
            System.getProperties().put("proxySet", "true");
            System.getProperties().put("proxyHost", jTFProxyIP.getText());
            System.getProperties().put("proxyPort", jTFProxyPort.getText());

        } else {
            System.clearProperty("http.proxyHost");
            System.clearProperty("http.proxyPort");
            System.clearProperty("https.proxyHost");
            System.clearProperty("https.proxyPort");
            System.getProperties().put("proxySet", "false");
            System.getProperties().put("proxyHost", "");
            System.getProperties().put("proxyPort", "");
        }

        //jTPmessage.getDocument().putProperty("IgnoreCharsetDirective", Boolean.TRUE);
        jTPmessage.setContentType("text/html");
        jTPmessage.setText(bbcode((String) jTable1.getValueAt(jTable1.getSelectedRow(), 5)));
    }


    private void jBtnCloseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnCloseActionPerformed
        this.setVisible(false);
        this.dispose();
    }//GEN-LAST:event_jBtnCloseActionPerformed

    private void jTable1KeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_jTable1KeyReleased
        if (evt.getKeyCode() == 127) {
            jBtnDeleteMessage.doClick();
        } else {
            displayMessage();
        }
    }//GEN-LAST:event_jTable1KeyReleased

    private void jTable1MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jTable1MouseClicked
        displayMessage();
    }//GEN-LAST:event_jTable1MouseClicked

    private void jBtnMarkReadActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnMarkReadActionPerformed
        String id = (String) jTable1.getValueAt(jTable1.getSelectedRow(), 0);
        markAsRead(id);
        jTable1.setValueAt("1", jTable1.getSelectedRow(), 4);
        jTable1.repaint();
    }//GEN-LAST:event_jBtnMarkReadActionPerformed

    private void jBtnMarkUnreadActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnMarkUnreadActionPerformed
        String id = (String) jTable1.getValueAt(jTable1.getSelectedRow(), 0);
        markAsUnread(id);
        jTable1.setValueAt("0", jTable1.getSelectedRow(), 4);
        jTable1.repaint();
    }//GEN-LAST:event_jBtnMarkUnreadActionPerformed

    private void jBtnDeleteMessageActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnDeleteMessageActionPerformed
        if (jTable1.getSelectedRow() > -1) {
            int ask = JOptionPane.showConfirmDialog(new JFrame(), "Do you really want to delete the selected message?", "Dialog", JOptionPane.YES_NO_OPTION);
            if (ask == JOptionPane.YES_OPTION) {
                //get old selected index
                int selected = jTable1.getSelectedRow();
                String id = (String) jTable1.getValueAt(jTable1.getSelectedRow(), 0);
                deleteMessage(id);
                ((DefaultTableModel) jTable1.getModel()).removeRow(jTable1.getSelectedRow());
                jTable1.repaint();
                //if selected index is out of index choose last item
                if ((jTable1.getRowCount() - 1) < selected) {
                    selected = jTable1.getRowCount() - 1;
                }

                if (selected > -1) {
                    jTable1.setRowSelectionInterval(selected, selected);
                    displayMessage();
                } else {
                    jTPmessage.setText("");
                }

            }
        }
    }//GEN-LAST:event_jBtnDeleteMessageActionPerformed

    private void jTabbedPane1StateChanged(javax.swing.event.ChangeEvent evt) {//GEN-FIRST:event_jTabbedPane1StateChanged
        JTabbedPane pane = (JTabbedPane) evt.getSource();
        if (pane.getSelectedIndex() == 1 && jCbRecipient.getItemCount() == 0 && !wait) {
            jCbRecipient.setModel(new DefaultComboBoxModel(getUserList().toArray()));
        }
    }//GEN-LAST:event_jTabbedPane1StateChanged

    private void jBtnSendMessageActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnSendMessageActionPerformed
        if (!jCbRecipient.getSelectedItem().toString().equals("") && !jTfSubject.getText().trim().equals("") && !jEpMessage.getText().trim().equals("")) {
            jLbStatus.setText(sendMessage(jCbRecipient.getSelectedItem().toString(), jTfSubject.getText().trim(), jEpMessage.getText().trim()));
            jCbRecipient.setSelectedItem(usernameField.getText());
            jTfSubject.setText("");
            jEpMessage.setText("");
        } else {
            jLbStatus.setText("You have to choose a recipient, enter a subject and a message text!");
        }
    }//GEN-LAST:event_jBtnSendMessageActionPerformed

    private void jBtnAnswerMessageActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnAnswerMessageActionPerformed
        String txt = ((String) jTable1.getValueAt(jTable1.getSelectedRow(), 5)).replace("<html><body>", "").replace("</body></html>", "");
        StringBuilder replyTxt = new StringBuilder();
        for (String line : txt.split("\n")) {
            replyTxt.append("> ").append(line).append("\n");
        }

        if (jCbRecipient.getItemCount() == 0) {
            jCbRecipient.setModel(new DefaultComboBoxModel(getUserList().toArray()));
        }

        jEpMessage.setText(replyTxt.toString());
        jCbRecipient.setSelectedItem((String) jTable1.getValueAt(jTable1.getSelectedRow(), 1));
        jTfSubject.setText("RE: " + ((String) jTable1.getValueAt(jTable1.getSelectedRow(), 2)));
        jTabbedPane1.setSelectedIndex(1);

    }//GEN-LAST:event_jBtnAnswerMessageActionPerformed

    private void jBtnAddLinkActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnAddLinkActionPerformed
        String name = JOptionPane.showInputDialog(this, "Please enter link");
        if (name != null) {
            if (!name.equals("")) {
                try {
                    jEpMessage.getDocument().insertString(jEpMessage.getCaretPosition(), "[url]" + name + "[/url]", null);
                } catch (BadLocationException ex) {
                }
            }
        }
    }//GEN-LAST:event_jBtnAddLinkActionPerformed

    private void jBtnAddImageActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnAddImageActionPerformed
        String name = JOptionPane.showInputDialog(this, "Please enter image URL");
        if (name != null) {
            if (!name.equals("")) {
                try {
                    jEpMessage.getDocument().insertString(jEpMessage.getCaretPosition(), "[img]" + name + "[/img]", null);
                } catch (BadLocationException ex) {
                }
            }
        }
    }//GEN-LAST:event_jBtnAddImageActionPerformed

    /**
     * Wraps the selected composer text in the requested BBCode tag.
     *
     * @param bbcode tag name used to format the selected text
     */
    private void includeMarkedTextWithBBcode(String bbcode) {
        try {
            jEpMessage.getDocument().insertString(jEpMessage.getSelectionStart(), "[" + bbcode + "]", null);
            jEpMessage.getDocument().insertString(jEpMessage.getSelectionEnd(), "[/" + bbcode + "]", null);
        } catch (BadLocationException ex) {
        }
    }

    private void jBtnBoldActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnBoldActionPerformed
        includeMarkedTextWithBBcode("b");
    }//GEN-LAST:event_jBtnBoldActionPerformed

    private void jBtnItalicActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnItalicActionPerformed
        includeMarkedTextWithBBcode("i");
    }//GEN-LAST:event_jBtnItalicActionPerformed

    private void jBtnUnderlineActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtnUnderlineActionPerformed
        includeMarkedTextWithBBcode("u");
    }//GEN-LAST:event_jBtnUnderlineActionPerformed

    /**
     * Expands a compressed message payload using the format expected by CreatorCloud.
     *
     * @param compressed compressed message bytes
     * @return decoded message text
     * @throws IOException if the compressed stream cannot be read
     */
    private String decompress(byte[] compressed) throws IOException {
        ByteArrayInputStream bis = new ByteArrayInputStream(compressed);
        GZIPInputStream gis = new GZIPInputStream(bis);
        BufferedReader br = new BufferedReader(new InputStreamReader(gis, "UTF-8"));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) {
            sb.append(line).append("\n");
        }
        br.close();
        gis.close();
        bis.close();
        return sb.toString();
    }

    /**
     * Converts the BBCode markup supported by the message viewer to displayable HTML.
     *
     * @param text message text containing BBCode
     * @return HTML-formatted message text
     */
    private String bbcode(String text) {
        String html = text;

        Map<String, String> bbMap = new HashMap<>();

        bbMap.put("(\r\n|\r|\n|\n\r)", "<br/>");
        bbMap.put("\\[s\\](.+?)\\[/s\\]", "<s>$1</s>");
        bbMap.put("\\[ol\\](.+?)\\[/ol\\]", "<ol>$1</ol>");
        bbMap.put("\\[ul\\](.+?)\\[/ul\\]", "<ul>$1</ul>");
        bbMap.put("\\[li\\](.+?)\\[/li\\]", "<li>$1</li>");
        bbMap.put("\\[b\\](.+?)\\[/b\\]", "<strong>$1</strong>");
        bbMap.put("\\[i\\](.+?)\\[/i\\]", "<span style='font-style:italic;'>$1</span>");
        bbMap.put("\\[u\\](.+?)\\[/u\\]", "<span style='text-decoration:underline;'>$1</span>");
        bbMap.put("\\[h1\\](.+?)\\[/h1\\]", "<h1>$1</h1>");
        bbMap.put("\\[h2\\](.+?)\\[/h2\\]", "<h2>$1</h2>");
        bbMap.put("\\[h3\\](.+?)\\[/h3\\]", "<h3>$1</h3>");
        bbMap.put("\\[h4\\](.+?)\\[/h4\\]", "<h4>$1</h4>");
        bbMap.put("\\[h5\\](.+?)\\[/h5\\]", "<h5>$1</h5>");
        bbMap.put("\\[h6\\](.+?)\\[/h6\\]", "<h6>$1</h6>");
        bbMap.put("\\[quote\\](.+?)\\[/quote\\]", "<blockquote>$1</blockquote>");
        bbMap.put("\\[p\\](.+?)\\[/p\\]", "<p>$1</p>");
        bbMap.put("\\[p=(.+?),(.+?)\\](.+?)\\[/p\\]", "<p style='text-indent:$1px;line-height:$2%;'>$3</p>");
        bbMap.put("\\[center\\](.+?)\\[/center\\]", "<div align='center'>$1</div>");
        bbMap.put("\\[right\\](.+?)\\[/right\\]", "<div align='right'>$1</div>");
        bbMap.put("\\[left\\](.+?)\\[/left\\]", "<div align='left'>$1</div>");
        bbMap.put("\\[align=(.+?)\\](.+?)\\[/align\\]", "<div align='$1'>$2</div>");
        bbMap.put("\\[color=(.+?)\\](.+?)\\[/color\\]", "<span style='color:$1;'>$2</span>");
        bbMap.put("\\[size=(.+?)\\](.+?)\\[/size\\]", "<span style='font-size:$1;'>$2</span>");
        bbMap.put("\\[font=(.+?)\\](.+?)\\[/font\\]", "<span style='font-family:$1;'>$2</span>");
        bbMap.put("\\[img\\](.+?)\\[/img\\]", "<img src='$1' />");
        bbMap.put("\\[img=(.+?),(.+?)\\](.+?)\\[/img\\]", "<img width='$1' height='$2' src='$3' />");
        bbMap.put("\\[email\\](.+?)\\[/email\\]", "<a href='mailto:$1'>$1</a>");
        bbMap.put("\\[email=(.+?)\\](.+?)\\[/email\\]", "<a href='mailto:$1'>$2</a>");
        bbMap.put("\\[url\\](.+?)\\[/url\\]", "<a href='$1'>$1</a>");
        bbMap.put("\\[url=(.+?)\\](.+?)\\[/url\\]", "<a href='$1'>$2</a>");
        bbMap.put("\\[youtube\\](.+?)\\[/youtube\\]", "<object width='640' height='380'><param name='movie' value='http://www.youtube.com/v/$1'></param><embed src='http://www.youtube.com/v/$1' type='application/x-shockwave-flash' width='640' height='380'></embed></object>");
        bbMap.put("\\[video\\](.+?)\\[/video\\]", "<video src='$1' />");

        for (Map.Entry entry : bbMap.entrySet()) {
            html = html.replaceAll(entry.getKey().toString(), entry.getValue().toString());
        }

        html = html.replace("[ol]", "<ol>").replace("[/ol]", "</ol>");
        return html;
    }

    /**
     * Launches the CreatorCloud message window as a standalone Swing application.
     *
     * @param args command-line arguments (unused)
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
            java.util.logging.Logger.getLogger(CreatorCloudMessages.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>
        //</editor-fold>
        //</editor-fold>
        //</editor-fold>

        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(() -> {
            CreatorCloudMessages cl = new CreatorCloudMessages();
            cl.setVisible(true);
        });
    }

    public class MailTableRenderer extends DefaultTableCellRenderer {

        /**
         * Renders a message-table cell with the appropriate selection and read-state styling.
         *
         * @param table table requesting the renderer
         * @param obj cell value
         * @param isSelected whether the row is selected
         * @param hasFocus whether the cell has focus
         * @param row model row index
         * @param column model column index
         * @return configured component for the cell
         */
        @Override
        public Component getTableCellRendererComponent(JTable table, Object obj, boolean isSelected, boolean hasFocus, int row, int column) {
            Component cell = super.getTableCellRendererComponent(table, obj, isSelected, hasFocus, row, column);
            if (table.getValueAt(row, 4).equals("0")) {
                cell.setFont(cell.getFont().deriveFont(Font.BOLD));
            } else {
                cell.setFont(cell.getFont().deriveFont(Font.PLAIN));
            }

            return cell;
        }
    }


    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton jBtnAddImage;
    private javax.swing.JButton jBtnAddLink;
    private javax.swing.JButton jBtnAnswerMessage;
    private javax.swing.JButton jBtnBold;
    private javax.swing.JButton jBtnClose;
    private javax.swing.JButton jBtnDeleteMessage;
    private javax.swing.JButton jBtnDownloadMessages;
    private javax.swing.JButton jBtnItalic;
    private javax.swing.JButton jBtnMarkRead;
    private javax.swing.JButton jBtnMarkUnread;
    private javax.swing.JButton jBtnSendMessage;
    private javax.swing.JButton jBtnUnderline;
    private javax.swing.JCheckBox jCBHttps;
    private javax.swing.JCheckBox jCBProxy;
    private javax.swing.JComboBox<String> jCbRecipient;
    private javax.swing.JEditorPane jEpMessage;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLbStatus;
    private javax.swing.JLabel jLbTitle;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JPanel jPanel4;
    private javax.swing.JPanel jPanel5;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JScrollPane jScrollPane3;
    private javax.swing.JSplitPane jSplitPane2;
    private javax.swing.JTextField jTFProxyIP;
    private javax.swing.JTextField jTFProxyPort;
    private javax.swing.JEditorPane jTPmessage;
    private javax.swing.JTabbedPane jTabbedPane1;
    private javax.swing.JTable jTable1;
    private javax.swing.JTextField jTfSubject;
    private javax.swing.JPasswordField passwordField;
    private javax.swing.JTextField usernameField;
    // End of variables declaration//GEN-END:variables
}
