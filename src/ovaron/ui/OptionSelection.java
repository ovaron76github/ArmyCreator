/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package ovaron.ui;

import ovaron.rules.LiveCheckRules;
import ovaron.roster.RosterChecks;
import ovaron.util.Utils;
import ovaron.model.XMLDatabase;

import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.util.Hashtable;
import java.util.List;
import javax.swing.DefaultListModel;
import javax.swing.ImageIcon;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.JTree;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.TreeSelectionEvent;
import javax.swing.event.TreeSelectionListener;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import javax.swing.tree.TreeSelectionModel;
import org.apache.commons.lang3.StringUtils;
import static ovaron.ui.CreateWindow.addHoverToButton;

/**
 * Dialog for editing a unit's selected options.
 *
 * <p>Options and live validation rules are loaded from the selected
 * {@link ovaron.model.XMLDatabase}; updates are applied to the owning
 * {@link ovaron.ui.CreateWindow}. The dialog participates in the same live
 * validation behavior exposed by the HTTP API.</p>
 */
public class OptionSelection extends javax.swing.JDialog {

    XMLDatabase xml = null;
    String unitName = null;
    public boolean apply = false;
    CreateWindow cw = null;
    String originalOptions = "";
    LiveCheckRules liveRules;

    /**
     * Builds the option chooser from the selected army and unit and initializes its live rules.
     *
     * @param xmlDB datafile used to populate and validate unit equipment
     * @param unitName unit whose options are being edited
     * @param cw roster editor that owns the dialog and receives the updated costs
     */
    public OptionSelection(XMLDatabase xmlDB, String unitName, CreateWindow cw) {
        initComponents();

        LineBorder lineRed = new LineBorder(new Color(255, 204, 204), 2, true);
        LineBorder lineGreen = new LineBorder(new Color(204, 255, 204), 2, true);
        LineBorder lineGrey = new LineBorder(Color.GRAY, 2, true);
        jScrollPane1.setBorder(lineRed);
        jScrollPane2.setBorder(lineGreen);
        jScrollPane3.setBorder(lineGrey);

        jLbOptionDescription.setBorder(new EmptyBorder(4, 4, 4, 4));

        //setLocationRelativeTo(null);
        this.xml = xmlDB;
        this.unitName = unitName;
        this.cw = cw;
        liveRules = new LiveCheckRules(xml);
        fillOptions();
        lbUnitCosts.setText(cw.lbCosts.getText());
        originalOptions = cw.jTFSelectedOptions.getText();
        this.setIconImage(Utils.resizeIcon(new ImageIcon(Utils.getIconDirectory() + "ac_logo.png"), 20, 16).getImage());
        this.setTitle("Option selection: " + unitName);
        jBtApply.setIcon(new ImageIcon(Utils.getIconDirectory() + "application-go.png"));
        jBtCancel.setIcon(Utils.resizeIcon(new ImageIcon(Utils.getIconDirectory() + "undo.png"), 15, 15));

        CreateWindow.addHoverToButton(jBtApply);
        CreateWindow.addHoverToButton(jBtCancel);
        CreateWindow.addHoverToButton(jBtSelectOption);
        CreateWindow.addHoverToButton(jBtDeselectOption);
        CreateWindow.addHoverToButton(jBtError);

        ((DefaultTreeCellRenderer) jTreeOptions.getCellRenderer()).setBackgroundSelectionColor(Color.yellow);
        //renderer.setBorderSelectionColor(Color.black);

// Renderer mit Hover-Unterstützung
        HoverTreeCellRenderer renderer = new HoverTreeCellRenderer();
        jTreeOptions.setCellRenderer(renderer);

        jTreeOptions.addMouseMotionListener(new MouseMotionAdapter() {
            /**
             * Updates the tree renderer's hover path as the pointer moves.
             *
             * @param e pointer movement over the options tree
             */
            @Override
            public void mouseMoved(MouseEvent e) {
                TreePath path = jTreeOptions.getPathForLocation(e.getX(), e.getY());
                if (path != null) {
                    renderer.setHoverPath(path);
                } else {
                    renderer.setHoverPath(null);
                }
                jTreeOptions.repaint();
            }
        });

        jTreeOptions.addMouseListener(new MouseAdapter() {
            /**
             * Selects the highlighted tree option when it is double-clicked.
             *
             * @param e mouse click on the options tree
             */
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    jBtSelectOption.doClick();
                }
            }
        });

        jListSelectedOptions.addMouseListener(new MouseAdapter() {
            /**
             * Removes the highlighted option when it is double-clicked.
             *
             * @param e mouse click on the selected-options list
             */
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    jBtDeselectOption.doClick();
                }
            }
        });

        updateErrorStatus();

    }

    /**
     * Loads a semicolon-separated selection into the dialog without duplicating entries.
     *
     * @param options equipment names selected for the unit
     */
    public void setSelectedOptions(String options) {
        if (!options.trim().isEmpty()) {
            for (String part : StringUtils.split(options, ";")) {
                String costs = xml.getEquipmentCostForUnitEquipment(unitName, part);
                String equipmentLine = part + " @ " + costs;
                if (!((DefaultListModel) jListSelectedOptions.getModel()).contains(equipmentLine)) {
                    ((DefaultListModel) jListSelectedOptions.getModel()).addElement(equipmentLine);
                }
            }
        }

        lbUnitCosts.setText(cw.lbCosts.getText());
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
        jBtDeselectOption = new javax.swing.JButton();
        jScrollPane3 = new javax.swing.JScrollPane();
        jLbOptionDescription = new javax.swing.JLabel();
        jLabel1 = new javax.swing.JLabel();
        jBtApply = new javax.swing.JButton();
        jScrollPane1 = new javax.swing.JScrollPane();
        jTreeOptions = new javax.swing.JTree();
        lbUnitCosts = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        jBtCancel = new javax.swing.JButton();
        jLabel2 = new javax.swing.JLabel();
        jScrollPane2 = new javax.swing.JScrollPane();
        jListSelectedOptions = new javax.swing.JList<>();
        jBtSelectOption = new javax.swing.JButton();
        jBtError = new javax.swing.JButton();
        jLbError = new javax.swing.JLabel();

        addWindowListener(new java.awt.event.WindowAdapter() {
            public void windowClosing(java.awt.event.WindowEvent evt) {
                formWindowClosing(evt);
            }
        });

        jPanel1.setBorder(javax.swing.BorderFactory.createEtchedBorder());

        jBtDeselectOption.setBackground(new java.awt.Color(255, 204, 204));
        jBtDeselectOption.setText("<html>&larr;</html>");
        jBtDeselectOption.setToolTipText("Remove option");
        jBtDeselectOption.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtDeselectOptionActionPerformed(evt);
            }
        });

        jScrollPane3.setBackground(new java.awt.Color(255, 255, 204));

        jLbOptionDescription.setBackground(new java.awt.Color(245, 245, 245));
        jLbOptionDescription.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jLbOptionDescription.setVerticalAlignment(javax.swing.SwingConstants.TOP);
        jLbOptionDescription.setOpaque(true);
        jScrollPane3.setViewportView(jLbOptionDescription);

        jLabel1.setFont(new java.awt.Font("sansserif", 1, 12)); // NOI18N
        jLabel1.setText("Available options:");

        jBtApply.setBackground(new java.awt.Color(204, 255, 204));
        jBtApply.setText("Apply");
        jBtApply.setToolTipText("Apply option to unit");
        jBtApply.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtApplyActionPerformed(evt);
            }
        });

        jTreeOptions.setBackground(new java.awt.Color(245, 245, 245));
        jTreeOptions.setToolTipText(null);
        jTreeOptions.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                jTreeOptionsKeyPressed(evt);
            }
        });
        jScrollPane1.setViewportView(jTreeOptions);

        lbUnitCosts.setText("0");

        jLabel3.setFont(new java.awt.Font("sansserif", 1, 12)); // NOI18N
        jLabel3.setText("Unitcosts:");

        jBtCancel.setBackground(new java.awt.Color(255, 204, 204));
        jBtCancel.setText("Cancel");
        jBtCancel.setToolTipText("Ignore option changes");
        jBtCancel.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtCancelActionPerformed(evt);
            }
        });

        jLabel2.setFont(new java.awt.Font("sansserif", 1, 12)); // NOI18N
        jLabel2.setText("Selected options:");

        jListSelectedOptions.setBackground(new java.awt.Color(245, 245, 245));
        jListSelectedOptions.setModel(new DefaultListModel<String>());
        jListSelectedOptions.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        jListSelectedOptions.setToolTipText(null);
        jListSelectedOptions.setMaximumSize(new java.awt.Dimension(95, 76));
        jListSelectedOptions.setPreferredSize(new java.awt.Dimension(95, 76));
        jListSelectedOptions.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                jListSelectedOptionsKeyPressed(evt);
            }
        });
        jListSelectedOptions.addListSelectionListener(new javax.swing.event.ListSelectionListener() {
            public void valueChanged(javax.swing.event.ListSelectionEvent evt) {
                jListSelectedOptionsValueChanged(evt);
            }
        });
        jScrollPane2.setViewportView(jListSelectedOptions);

        jBtSelectOption.setBackground(new java.awt.Color(204, 255, 204));
        jBtSelectOption.setText("<html>&rarr;</html>");
        jBtSelectOption.setToolTipText("Add option");
        jBtSelectOption.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtSelectOptionActionPerformed(evt);
            }
        });

        jBtError.setBackground(new java.awt.Color(255, 204, 204));
        jBtError.setText("Show errors");
        jBtError.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jBtErrorActionPerformed(evt);
            }
        });

        jLbError.setFont(new java.awt.Font("sansserif", 3, 12)); // NOI18N
        jLbError.setForeground(new java.awt.Color(255, 0, 0));
        jLbError.setText("Errortext");
        jLbError.setToolTipText("");
        jLbError.setBorder(null);

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jScrollPane3)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel1Layout.createSequentialGroup()
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabel1, javax.swing.GroupLayout.PREFERRED_SIZE, 182, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGroup(jPanel1Layout.createSequentialGroup()
                                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 311, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                    .addComponent(jBtSelectOption)
                                    .addComponent(jBtDeselectOption, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jScrollPane2, javax.swing.GroupLayout.DEFAULT_SIZE, 365, Short.MAX_VALUE)
                            .addGroup(jPanel1Layout.createSequentialGroup()
                                .addComponent(jLabel2)
                                .addGap(0, 0, Short.MAX_VALUE))))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel1Layout.createSequentialGroup()
                        .addComponent(jBtError)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jLbError, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addGap(18, 18, 18)
                        .addComponent(jLabel3)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(lbUnitCosts, javax.swing.GroupLayout.PREFERRED_SIZE, 58, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jBtApply)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jBtCancel)))
                .addContainerGap())
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel1)
                    .addComponent(jLabel2))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 314, Short.MAX_VALUE)
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addGap(114, 114, 114)
                        .addComponent(jBtSelectOption, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jBtDeselectOption, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(0, 0, Short.MAX_VALUE))
                    .addComponent(jScrollPane2))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane3, javax.swing.GroupLayout.DEFAULT_SIZE, 101, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(jBtApply)
                        .addComponent(jBtCancel)
                        .addComponent(lbUnitCosts)
                        .addComponent(jLabel3))
                    .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(jBtError, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(jLbError)))
                .addContainerGap())
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    /**
     * Returns the selected equipment names in the semicolon-delimited roster format.
     *
     * @return selected option names, each followed by a semicolon
     */
    public String getSelectedOptions() {
        StringBuilder result = new StringBuilder();
        DefaultListModel<String> list = (DefaultListModel<String>) jListSelectedOptions.getModel();
        for (int i = 0; i < list.size(); i++) {
            result.append(Utils.getNameFromString(list.get(i))).append(";");
        }

        return result.toString();
    }

    /** Copies the roster editor's current option-validation warning into this dialog. */
    private void updateErrorStatus() {
        jBtError.setVisible(cw.jBtError.isVisible());
        jLbError.setText(cw.jLbError.getText());
        jLbError.setVisible(cw.jLbError.isVisible());
    }

    private void jBtSelectOptionActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtSelectOptionActionPerformed
        if (jTreeOptions.getSelectionCount() > 0) {
            TreePath[] treePaths = jTreeOptions.getSelectionModel().getSelectionPaths();
            for (TreePath treePath : treePaths) {
                DefaultMutableTreeNode selectedElement = (DefaultMutableTreeNode) treePath.getLastPathComponent();
                String selecedValue = (String) selectedElement.getUserObject();
                if (!selecedValue.contains("Type: ") && !selecedValue.contains("</b>") && !selecedValue.equals(unitName)) {
                    if (!((DefaultListModel) jListSelectedOptions.getModel()).contains(selecedValue)) {
                        ((DefaultListModel) jListSelectedOptions.getModel()).addElement(selecedValue);
                        cw.jTFSelectedOptions.setText(getSelectedOptions());
                        cw.doLiveCheck(liveRules, selecedValue, true);
                        updateErrorStatus();
                    }
                }
            }
            calculateCostValue();
            jTreeOptions.repaint();
        }


    }//GEN-LAST:event_jBtSelectOptionActionPerformed

    private void jBtDeselectOptionActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtDeselectOptionActionPerformed
        if (jListSelectedOptions.getSelectedIndex() > -1) {
            ((DefaultListModel) jListSelectedOptions.getModel()).remove(jListSelectedOptions.getSelectedIndex());
            cw.jTFSelectedOptions.setText(getSelectedOptions());
            if (jListSelectedOptions.getModel().getSize() > 0) {
                cw.doLiveCheck(liveRules, ((DefaultListModel) jListSelectedOptions.getModel()).lastElement().toString(), true);
                updateErrorStatus();
            }
            calculateCostValue();
            jTreeOptions.repaint();
        }
    }//GEN-LAST:event_jBtDeselectOptionActionPerformed

    private void jBtApplyActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtApplyActionPerformed
        apply = true;
        this.setVisible(false);
    }//GEN-LAST:event_jBtApplyActionPerformed

    private void jBtCancelActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtCancelActionPerformed
        apply = false;
        cw.jTFSelectedOptions.setText(originalOptions);
        cw.updateProfileTable();
        this.setVisible(false);
    }//GEN-LAST:event_jBtCancelActionPerformed

    private void jTreeOptionsKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_jTreeOptionsKeyPressed
        if (evt.getKeyCode() == KeyEvent.VK_SPACE) {
            jBtSelectOption.doClick();
        }
    }//GEN-LAST:event_jTreeOptionsKeyPressed

    private void jListSelectedOptionsKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_jListSelectedOptionsKeyPressed
        if (evt.getKeyCode() == KeyEvent.VK_SPACE) {
            jBtDeselectOption.doClick();
        }
    }//GEN-LAST:event_jListSelectedOptionsKeyPressed

    private void jBtErrorActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jBtErrorActionPerformed
        ShowMessages sm = new ShowMessages(this, true);
        sm.setTitle("Rostercheck errors");
        sm.setWindowTitle("Rostercheck errors");
        sm.setTitleLabel("Errors on roster validation:");
        sm.setMessage(Utils.fastReplace(cw.errorText.toString(), "\n", "<br>"));
        sm.setLocationRelativeTo(this);
        sm.setVisible(true);
        sm.dispose();
    }//GEN-LAST:event_jBtErrorActionPerformed

    private void jListSelectedOptionsValueChanged(javax.swing.event.ListSelectionEvent evt) {//GEN-FIRST:event_jListSelectedOptionsValueChanged
        JList list = (JList) evt.getSource();
        boolean adjust = evt.getValueIsAdjusting();
        if (!adjust) {
            String optionName = (String) list.getSelectedValue();
            if (optionName == null) {
                return;
            }
            jTreeOptions.clearSelection();

            String option = Utils.getDescriptionFromOption(optionName);
            String htmlTitle = "";//"<u>" + option + "</u><br><br>";

            if (!xml.getDescriptionForMount(option).isEmpty()) {
                String desc = xml.getDescriptionForMount(option);
                StringBuilder sb = new StringBuilder();
                sb.append("<html>");
                String profile = Utils.getMountHtmlProfile(option, xml, "") + "<br>";
                int i = 1;
                for (String part : desc.split(" ")) {
                    sb.append(part).append(" ");
                    if (sb.length() > (80 * i)) {
                        sb.append("<br>");
                        i++;
                    }
                }
                sb.insert(6, "<head><style>tr, th, td{border: 1px solid orange;}</style></head>" + htmlTitle + profile);
                sb.append("</html>");
                jLbOptionDescription.setText(sb.toString());
            } else {
                String desc = xml.getItemDescription(option);
                desc = Utils.fastReplace(desc, " - ", "<br>- ");
                desc = Utils.fastReplace(desc, "\n", "<br>");
                if (!desc.isEmpty()) {
                    StringBuilder sb = new StringBuilder();
                    sb.append("<html>");
                    int i = 0;
                    for (String part : desc.split(" ")) {
                        i = i + part.length();

                        if (StringUtils.lowerCase(part).indexOf("<br>") != -1) {
                            int o;
                            o = StringUtils.lowerCase(part).indexOf("<br>");
                            i = part.length() - o - 4;
                            if (i < 0) {
                                i = 0;
                            }
                        }

                        sb.append(part).append(" ");
                        if (i > 80) {
                            sb.append("<br>");
                            i = 0;
                        }
                    }
                    if (StringUtils.lowerCase(option.trim()).equals("parent unit")) {
                        sb.append("<br><br><b><font color=\"red\">You can add detachments by adding them as new units.<br>");
                        sb.append("Then do a right click on that unit in the unit table and choose \"Attach to other unit\"<br>");
                        sb.append("(now you have to select the parent unit)</font></b><br>");
                    }
                    sb.insert(6, htmlTitle);
                    sb.append("</html>");
                    jLbOptionDescription.setText(sb.toString());

                }

            }

        }
    }//GEN-LAST:event_jListSelectedOptionsValueChanged

    private void formWindowClosing(java.awt.event.WindowEvent evt) {//GEN-FIRST:event_formWindowClosing
        jBtCancel.doClick();
    }//GEN-LAST:event_formWindowClosing

    /**
     * Recalculates the unit's option, model-count, and mount costs and updates the editor.
     *
     * @return recalculated total cost as text
     */
    private String calculateCostValue() {
        Double costs = 0.0;
        StringBuilder sb = new StringBuilder();
        try {
            DefaultListModel<String> list = (DefaultListModel<String>) jListSelectedOptions.getModel();

            for (int i = 0; i < list.size(); i++) {
                String option = list.get(i);
                option = Utils.getNameFromString(option);
                sb.append(option).append(";");
                String actCost = Utils.fastReplace(cw.getCostFromString(list.get(i)), ",", ".");
                Boolean perModel = xml.isEquipmentCostPerModel(unitName, option);
                if (perModel) {
                    costs = costs + (Double.parseDouble(actCost) * Double.parseDouble(cw.jTextAmount.getValue().toString()));
                } else {
                    costs = costs + Double.parseDouble(actCost);
                }
            }
        } catch (Exception e) {
            return xml.getBasicCostsFromCount(unitName, cw.jTextAmount.getValue().toString(), "1");
        }

        cw.updateProfileTable();
        String nxmount = "1";
        Double mountNxCosts = 0.0;

        try {

            String mountID = Utils.checkAndGetMountNxID(unitName, RosterChecks.optionsToObjectList(cw.jTFSelectedOptions.getText()), xml);

            if (!mountID.isEmpty()) {
                Hashtable hash = RosterChecks.getActualNxIDsInTable(Utils.getRosterDataRST(cw.createRST()), xml);
                int mNx = 1;
                try {
                    mNx = (int) hash.get(mountID) + 1;
                } catch (Exception xxx) {
                }
                String mountName = Utils.getMountFromOptions(unitName, RosterChecks.optionsToObjectList(cw.jTFSelectedOptions.getText()), xml);

                String mNxCosts = xml.getNxCostForMount(mountName);
                mountNxCosts = mNx * Double.parseDouble(mNxCosts);
            }

            String nxid = xml.getNxIDForUnit(unitName);

            if (cw.jBtnReplace.isEnabled()) {
                nxmount = String.valueOf(((int) RosterChecks.getActualNxIDsInTable(Utils.getRosterDataRST(cw.createRST()), xml).get(nxid)));
            } else {
                nxmount = String.valueOf(((int) RosterChecks.getActualNxIDsInTable(Utils.getRosterDataRST(cw.createRST()), xml).get(nxid) + 1));
            }
        } catch (Exception e) {
        }

        String calc = xml.getBasicCostsFromCount(unitName, cw.jTextAmount.getValue().toString(), nxmount);

        cw.lbCosts.setText(String.valueOf(costs + Double.parseDouble(calc) + mountNxCosts));
        lbUnitCosts.setText(cw.lbCosts.getText());

        return String.valueOf(costs + Double.parseDouble(calc) + mountNxCosts);
    }

    /** Builds the equipment tree and updates its description when a node is selected. */
    private void fillOptions() {
        jScrollPane3.getVerticalScrollBar().setUnitIncrement(5);
        jTreeOptions.setModel(null);
        jTreeOptions.getSelectionModel().setSelectionMode(TreeSelectionModel.SINGLE_TREE_SELECTION);

        jTreeOptions.addTreeSelectionListener(new TreeSelectionListener() {
            /**
             * Updates the option description when the selected tree node changes.
             *
             * @param e tree selection event
             */
            @Override
            public void valueChanged(TreeSelectionEvent e) {
                DefaultMutableTreeNode node = (DefaultMutableTreeNode) jTreeOptions.getLastSelectedPathComponent();
                /* if nothing is selected */
                if (node == null) {
                    return;
                }

                /* retrieve the node that was selected */
                String nodeInfo = (String) node.getUserObject();

                if (nodeInfo.equals(unitName) || (nodeInfo.contains("Type: ") && nodeInfo.contains("</b>"))) {
                    jLbOptionDescription.setText("");
                    return;
                }

                String option = Utils.getDescriptionFromOption(nodeInfo);
                String htmlTitle = "";//"<u>" + option + "</u><br><br>";
                jListSelectedOptions.clearSelection();

                if (!xml.getDescriptionForMount(option).isEmpty()) {
                    String desc = xml.getDescriptionForMount(option);
                    StringBuilder sb = new StringBuilder();
                    sb.append("<html>");
                    String profile = Utils.getMountHtmlProfile(option, xml, "") + "<br>";
                    int i = 1;
                    for (String part : desc.split(" ")) {
                        sb.append(part).append(" ");
                        if (sb.length() > (80 * i)) {
                            sb.append("<br>");
                            i++;
                        }
                    }
                    sb.insert(6, "<head><style>tr, th, td{border: 1px solid orange;}</style></head>" + htmlTitle + profile);
                    sb.append("</html>");
                    jLbOptionDescription.setText(sb.toString());
                } else {
                    String desc = xml.getItemDescription(option);
                    desc = Utils.fastReplace(desc, " - ", "<br>- ");
                    desc = Utils.fastReplace(desc, "\n", "<br>");
                    if (!desc.isEmpty()) {
                        StringBuilder sb = new StringBuilder();
                        sb.append("<html>");
                        int i = 0;
                        for (String part : desc.split(" ")) {
                            i = i + part.length();

                            if (StringUtils.lowerCase(part).indexOf("<br>") != -1) {
                                int o;
                                o = StringUtils.lowerCase(part).indexOf("<br>");
                                i = part.length() - o - 4;
                                if (i < 0) {
                                    i = 0;
                                }
                            }

                            sb.append(part).append(" ");
                            if (i > 80) {
                                sb.append("<br>");
                                i = 0;
                            }
                        }
                        if (StringUtils.lowerCase(option.trim()).equals("parent unit")) {
                            sb.append("<br><br><b><font color=\"red\">You can add detachments by adding them as new units.<br>");
                            sb.append("Then do a right click on that unit in the unit table and choose \"Attach to other unit\"<br>");
                            sb.append("(now you have to select the parent unit)</font></b><br>");
                        }
                        sb.insert(6, htmlTitle);
                        sb.append("</html>");
                        jLbOptionDescription.setText(sb.toString());

                    }

                }

            }
        });

        DefaultMutableTreeNode root = new DefaultMutableTreeNode(unitName);
        jTreeOptions.setModel(new DefaultTreeModel(root));
        List<String> equipment = xml.getEquipmentNameForUnit(unitName);
        List<String> equipmentType = xml.getEquipmentTypeForUnit(unitName);
        String lastType = "";
        DefaultMutableTreeNode lastNode = root;
        for (int i = 0; i < equipment.size(); i++) {
            String type = equipmentType.get(i);
            String equipmentName = equipment.get(i);
            String costs = xml.getEquipmentCostForUnitEquipment(unitName, equipmentName);
            if (type.equals(lastType)) {
                DefaultMutableTreeNode tn = new DefaultMutableTreeNode(equipmentName + " @ " + costs);

                lastNode.add(tn);
            } else {

                String desc = xml.getItemDescription(type);
                if (desc.isEmpty()) {
                    desc = type;
                }
                DefaultMutableTreeNode nodeType = new DefaultMutableTreeNode("<html><b>Type: " + desc + "</b></html>");

                lastNode = nodeType;
                DefaultMutableTreeNode tn = new DefaultMutableTreeNode(equipmentName + " @ " + costs);
                lastNode.add(tn);
                root.add(lastNode);

            }

            lastType = type;
        }
        for (int r = 0; r < jTreeOptions.getRowCount(); r++) {
            jTreeOptions.expandRow(r);
        }
    }

    /**
     * Opens the option chooser as a standalone Swing application.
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
        } catch (ClassNotFoundException ex) {
            java.util.logging.Logger.getLogger(OptionSelection.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (InstantiationException ex) {
            java.util.logging.Logger.getLogger(OptionSelection.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (IllegalAccessException ex) {
            java.util.logging.Logger.getLogger(OptionSelection.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (javax.swing.UnsupportedLookAndFeelException ex) {
            java.util.logging.Logger.getLogger(OptionSelection.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

    }

    class HoverTreeCellRenderer extends DefaultTreeCellRenderer {

        private TreePath hoverPath;

        /**
         * Sets the tree path currently under the pointer for hover highlighting.
         *
         * @param path hovered tree path, or {@code null} when no path is hovered
         */
        public void setHoverPath(TreePath path) {
            this.hoverPath = path;
        }

        /**
         * Renders an option with availability and hover styling.
         *
         * @param tree tree whose row is being rendered
         * @param value tree node value
         * @param sel whether the row is selected
         * @param expanded whether the node is expanded
         * @param leaf whether the node is a leaf
         * @param row row index
         * @param hasFocus whether the row has focus
         * @return configured renderer component
         */
        @Override
        public Component getTreeCellRendererComponent(
                JTree tree, Object value, boolean sel, boolean expanded,
                boolean leaf, int row, boolean hasFocus) {

            Component c = super.getTreeCellRendererComponent(
                    tree, value, sel, expanded, leaf, row, hasFocus);

            String nodeText = (String) ((DefaultMutableTreeNode) value).getUserObject();
            boolean unavailable = false;
            if (nodeText.contains(" @ ")) {
                setIcon(Utils.resizeIcon(new ImageIcon(Utils.getIconDirectory() + "available.png"), 12, 12));
            }

            if (leaf) {
                DefaultListModel model = (DefaultListModel) jListSelectedOptions.getModel();
                if (!model.contains(nodeText)) {
                    String item = Utils.getNameFromString(nodeText);
                    String options = cw.jTFSelectedOptions.getText();
                    cw.jTFSelectedOptions.setText(options + item + ";");
                    try {
                        unavailable = !cw.doLiveCheck(liveRules, nodeText, false).isEmpty();
                    } finally {
                        cw.jTFSelectedOptions.setText(options);
                    }
                    if (unavailable) {
                        setIcon(Utils.resizeIcon(new ImageIcon(Utils.getIconDirectory() + "unavailable.png"), 12, 12));
                    }
                } else {
                    setIcon(Utils.resizeIcon(new ImageIcon(Utils.getIconDirectory() + "available.png"), 12, 12));
                }
            }

            boolean hovered = hoverPath != null && tree.getPathForRow(row) != null
                    && hoverPath.equals(tree.getPathForRow(row)) && !sel;
            if (c instanceof JComponent) {
                ((JComponent) c).setOpaque(false);
            }
            c.setForeground(unavailable ? (sel ? Color.WHITE : Color.GRAY)
                    : hovered ? Color.RED : sel ? Color.WHITE : Color.BLACK);
            return c;
        }
    }


    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton jBtApply;
    private javax.swing.JButton jBtCancel;
    private javax.swing.JButton jBtDeselectOption;
    private javax.swing.JButton jBtError;
    private javax.swing.JButton jBtSelectOption;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLbError;
    private javax.swing.JLabel jLbOptionDescription;
    private javax.swing.JList<String> jListSelectedOptions;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JScrollPane jScrollPane3;
    private javax.swing.JTree jTreeOptions;
    private javax.swing.JLabel lbUnitCosts;
    // End of variables declaration//GEN-END:variables

}
