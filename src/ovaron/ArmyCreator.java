package ovaron;

import ovaron.ui.AboutForm;
import ovaron.update.CheckInetConnection;
import ovaron.ui.CreateWindow;
import ovaron.ui.SplashScreen;
import ovaron.util.Utils;

import java.awt.Desktop;
import java.awt.Image;
import java.awt.desktop.AboutEvent;
import java.awt.desktop.AboutHandler;
import java.awt.desktop.PreferencesEvent;
import java.awt.desktop.PreferencesHandler;
import java.awt.desktop.QuitEvent;
import java.awt.desktop.QuitHandler;
import java.awt.desktop.QuitResponse;
import java.awt.event.KeyEvent;
import java.io.File;
import java.lang.reflect.InvocationTargetException;
import java.util.EventObject;
import javax.swing.ImageIcon;
import javax.swing.InputMap;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.KeyStroke;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import javax.swing.text.DefaultEditorKit;

/**
 * Bootstrap and shared desktop-application helpers for ArmyCreator.
 *
 * <p>The main method configures the Swing look and feel, optional
 * platform-specific desktop integration and the initial application window.
 * The application uses {@link ovaron.util.Utils} to locate runtime resources
 * and delegates editing to the UI package. The HTTP server has a separate
 * entry point in {@link ovaron.server.WebServer}.</p>
 */
public class ArmyCreator {

    public static String mainDirectory = Utils.getMainDirectory();

    /**
     * Finds the preferred application icon, falling back to the default icon.
     *
     * @return the path to the application icon
     */
    public static String findIcon() {
        String iconPath = "";
        String result;

        iconPath = Utils.getIconDirectory();

        if ((new File(iconPath + "ArmyCreator.png").exists())) {
            result = iconPath + "ArmyCreator.png";
        } else {
            result = iconPath + "icon.png";
        }

        return result;
    }

    /**
     * Finds a named icon in the application icon directory.
     *
     * @param filename icon filename to look up
     * @return the requested icon path, or the default icon path if it is absent
     */
    public static String getIcon(String filename) {
        String iconPath = "";
        String result;

        iconPath = Utils.getIconDirectory();

        if ((new File(iconPath + filename)).exists()) {
            result = iconPath + filename;
        } else {
            result = iconPath + "icon.png";
        }

        return result;
    }

    /**
     * Sets the application taskbar or dock icon using the available platform API.
     *
     * @param icon image to display as the application icon
     */
    public static void setTaskbarIcon(Image icon) {

        //later for Java 9 but at the moment this is to buggy in Java 9
        //and we will use the normal/old way instead
        try {
            Class.forName("java.awt.Taskbar");
            java.awt.Taskbar.getTaskbar().setIconImage(icon);
        } catch (Exception e) {
            setOSXIcon(icon);
        }

        setOSXIcon(icon);
    }

    /**
     * Applies the application icon through the legacy macOS dock API when available.
     *
     * @param icon image to display in the dock
     */
    private static void setOSXIcon(Image icon) {
        if (isMac()) {
            try {
                Class util = Class.forName("com.apple.eawt.Application");
                java.lang.reflect.Method getApplication = util.getMethod("getApplication", new Class[0]);
                Object application = getApplication.invoke(util);
                Class params[] = new Class[1];
                params[0] = Image.class;
                java.lang.reflect.Method setDockIconImage = util.getMethod("setDockIconImage", params);
                setDockIconImage.invoke(application, icon);
            } catch (ClassNotFoundException | IllegalAccessException | IllegalArgumentException | NoSuchMethodException | SecurityException | InvocationTargetException ex) {
            }
        }

    }

    /**
     * Sets a frame's window icon and updates the platform taskbar icon.
     *
     * @param frame window whose icon should be changed
     */
    public static void setIcon(javax.swing.JFrame frame) {
        Image icon = new ImageIcon(ArmyCreator.findIcon()).getImage();
        frame.setIconImage(icon);
        setTaskbarIcon(icon);
    }

    /**
     * Sets a dialog's window icon and updates the platform taskbar icon.
     *
     * @param frame dialog whose icon should be changed
     */
    public static void setIcon(javax.swing.JDialog frame) {
        Image icon = new ImageIcon(ArmyCreator.findIcon()).getImage();
        frame.setIconImage(icon);
        setTaskbarIcon(icon);
    }

    /**
     * Selects Nimbus when installed and configures familiar Command-key text
     * editing shortcuts on macOS.
     */
    public static void setUI() {
        try {
            //UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    if (isMac()) {
                        InputMap im = (InputMap) UIManager.get("TextField.focusInputMap");
                        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_C, KeyEvent.META_DOWN_MASK), DefaultEditorKit.copyAction);
                        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_V, KeyEvent.META_DOWN_MASK), DefaultEditorKit.pasteAction);
                        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_X, KeyEvent.META_DOWN_MASK), DefaultEditorKit.cutAction);
                        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_A, KeyEvent.META_DOWN_MASK), DefaultEditorKit.selectAllAction);

                        im = (InputMap) UIManager.get("TextArea.focusInputMap");
                        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_C, KeyEvent.META_DOWN_MASK), DefaultEditorKit.copyAction);
                        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_V, KeyEvent.META_DOWN_MASK), DefaultEditorKit.pasteAction);
                        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_X, KeyEvent.META_DOWN_MASK), DefaultEditorKit.cutAction);
                        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_A, KeyEvent.META_DOWN_MASK), DefaultEditorKit.selectAllAction);
                    }
                    break;
                }
            }
        } catch (ClassNotFoundException | InstantiationException | IllegalAccessException | UnsupportedLookAndFeelException e) {
        }

    }

    /**
     * Checks whether the current operating system identifies itself as macOS.
     *
     * @return {@code true} when the operating-system name contains "Mac"
     */
    public static boolean isMac() {
        return System.getProperty("os.name").contains("Mac");
    }

    /**
     * Checks whether the current operating system identifies itself as Windows.
     *
     * @return {@code true} when the operating-system name contains "windows"
     */
    public static boolean isWindows() {
        return System.getProperty("os.name").toLowerCase().contains("windows");
    }

    /**
     * Registers the macOS About, Preferences, and Quit menu handlers when supported.
     */
    public void setOSX() {
        if (isMac()) {
            new MacImpl();
        }
    }

    /**
     * Displays the application's About dialog in response to a desktop event.
     *
     * @param event desktop event that requested the dialog
     */
    public void about(EventObject event) {
        AboutForm about = new AboutForm(null, true);
        about.setVisible(true);
    }

    /**
     * Opens the update/preferences dialog in response to a desktop event.
     *
     * @param event desktop event that requested the dialog
     */
    public void preferences(EventObject event) {
        GetUpdates updates = new GetUpdates(null, true);
        updates.setVisible(true);
        updates.dispose();
    }

    /**
     * Configures the application environment and opens the army selection workflow.
     *
     * @param args the command line arguments
     * @throws java.lang.InterruptedException if application startup is interrupted
     */
    public static void main(String[] args) throws InterruptedException {
        System.setProperty("user.dir", Utils.getMainDirectory()); 
        
        //For reflection in Java 9
        /*
        if (isMac()) {
            System.setProperty("add-exports", "java.desktop/com.apple.eawt=ALL-UNNAMED");
            System.setProperty("com.apple.mrj.application.apple.menu.about.name", "ArmyCreator");
            System.setProperty("apple.awt.application.name", "ArmyCreator");
            System.setProperty("com.apple.macos.useScreenMenuBar", "true");
            System.setProperty("apple.laf.useScreenMenuBar", "true");
        }
        */

        ArmyCreator.setUI();

        if (!(new File(Utils.getIconDirectory()).exists())) {
            JOptionPane.showMessageDialog(null, "<html>Folder <b>icons</b> not found.<br>Stopping ArmyCreator!</html>", "Error: Folder not found", JOptionPane.ERROR_MESSAGE);
            System.exit(0);
        } else if (!(new File(Utils.getDataDirectory()).exists())) {
            JOptionPane.showMessageDialog(null, "<html>Folder <b>data</b> not found.<br>Stopping ArmyCreator!</html>", "Error: Folder not found", JOptionPane.ERROR_MESSAGE);
            System.exit(0);
        } else if (!(new File(Utils.getLibDirectory()).exists()) && !Utils.getMainDirectory().contains("classes")) {
            JOptionPane.showMessageDialog(null, "<html>Folder <b>lib</b> not found.<br>Stopping ArmyCreator!</html>", "Error: Folder not found", JOptionPane.ERROR_MESSAGE);
            System.exit(0);
        }

        
        SplashScreen splash = new SplashScreen();
        splash.show(4000);
        Utils.doMaintenanceWork();

        splash.hide();

        SwingUtilities.invokeLater(() -> {
            ArmyCreator ac = new ArmyCreator();
            ac.setOSX();

            ArmySelection sa = new ArmySelection(null, true);
            if (CheckInetConnection.shouldVersionBeChecked(ArmyCreator.mainDirectory)) {
                sa.checkVersion();
            }

            sa.setVisible(true);
            sa.toFront();
            String result = sa.result;
            sa.dispose();

            if (!result.isEmpty()) {
                CreateWindow cw = new CreateWindow(result);
                cw.setVisible(true);
                cw.toFront();
                cw.doMailCheck();
                System.gc();
            } else {
                System.exit(0);
            }
        });
    }

    class MacImpl implements AboutHandler, PreferencesHandler,
            QuitHandler {

    /**
     * Installs this instance as the desktop's macOS application handler.
     */
        public MacImpl() {
            handleOS();
        }

        /**
         * Registers handlers for the macOS About, Preferences, and Quit commands.
         */
        public void handleOS() {
            try {
                final Desktop desktop = Desktop.getDesktop();
                desktop.setAboutHandler(this);
                desktop.setPreferencesHandler(this);
                desktop.setQuitHandler(this);
            } catch (Throwable e) {
                e.printStackTrace();
            }
        }

        /**
         * Opens the About dialog for a macOS application-menu request.
         *
         * @param arg0 request from the macOS desktop
         */
        @Override
        public void handleAbout(AboutEvent arg0) {
            AboutForm about = new AboutForm(null, true);
            about.setVisible(true);
        }

        /**
         * Opens update preferences for a macOS application-menu request.
         *
         * @param arg0 request from the macOS desktop
         */
        @Override
        public void handlePreferences(PreferencesEvent arg0) {
            GetUpdates updates = new GetUpdates(null, true);
            updates.setVisible(true);
            updates.dispose();
        }

        /**
         * Exits the application after the macOS desktop requests it to quit.
         *
         * @param arg0 quit request from the macOS desktop
         * @param arg1 response object supplied by the desktop
         */
        @Override
        public void handleQuitRequestWith(QuitEvent arg0, QuitResponse arg1) {
            System.exit(0);
        }
    }

}
