package ovaron.ui;

import ovaron.ArmyCreator;

import javax.swing.*;
import java.awt.*;

/** Displays the application splash image for a minimum duration. */
public class SplashScreen {

    private final JWindow window;
    private long startTime;
    private int minimumMilliseconds;

    /** Creates and centers the application splash window. */
    public SplashScreen() {        
        window = new JWindow();  
        ImageIcon image = new ImageIcon(ArmyCreator.getIcon("splashlogo.gif"));
        window.getContentPane().add(new JLabel("", image, SwingConstants.CENTER));
        Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
        window.setBounds((int) ((screenSize.getWidth() - image.getIconWidth()) / 2),
                (int) ((screenSize.getHeight() - image.getIconHeight()) / 2),
                image.getIconWidth(), image.getIconHeight());
    }

    /**
     * Shows the splash screen and records the minimum time it must remain visible.
     *
     * @param minimumMilliseconds minimum display duration in milliseconds
     */
    public void show(int minimumMilliseconds) {
        this.minimumMilliseconds = minimumMilliseconds;
        window.setVisible(true);
        startTime = System.currentTimeMillis();
    }

    /** Waits out the remaining minimum display duration and hides the splash screen. */
    public void hide() {
        long elapsedTime = System.currentTimeMillis() - startTime;
        try {
            Thread.sleep(Math.max(minimumMilliseconds - elapsedTime, 0));
        } catch (InterruptedException e) {
        }
        window.setVisible(false);
    }
}
