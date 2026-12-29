package ovaron.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GraphicsConfiguration;
import java.awt.Insets;
import java.awt.MouseInfo;
import java.awt.Point;
import java.awt.PointerInfo;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.Window;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JEditorPane;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JWindow;
import javax.swing.ScrollPaneConstants;
import javax.swing.Timer;

/** A timed, scrollable information popup positioned near the pointer. */
public class FrmPopUpInfo extends JWindow {

    private static final int WIDTH = 600;
    private static final int MAX_HEIGHT = 600;
    private static final int TIMER_INTERVAL = 100;

    private final JEditorPane messagePane = new JEditorPane();
    private final JLabel iconLabel;
    private final JPanel buttonPanel = new JPanel(new BorderLayout());
    private final JScrollPane scrollPane;
    private final Timer timer;
    private final int waitTime;
    private long remainingNanos;
    private long lastTick;

    /**
     * Creates a non-focus-stealing notification window that closes after its visible timeout.
     *
     * @param owner owner window used to select the display
     * @param message HTML or plain text to display
     * @param image icon shown beside the message
     * @param waitTime timeout in milliseconds, paused while the pointer is over the window
     */
    public FrmPopUpInfo(Window owner, String message, ImageIcon image, int waitTime) {
        super(owner);
        this.waitTime = waitTime;
        setFocusableWindowState(false);
        setAutoRequestFocus(false);
        setAlwaysOnTop(true);
        getRootPane().setBorder(BorderFactory.createMatteBorder(4, 4, 4, 4, Color.RED));

        messagePane.setContentType("text/html");
        messagePane.setEditable(false);
        scrollPane = new JScrollPane(messagePane,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        JPanel content = new JPanel(new BorderLayout(4, 0));
        content.setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));
        iconLabel = new JLabel(image);
        iconLabel.setVerticalAlignment(JLabel.TOP);
        content.add(iconLabel, BorderLayout.WEST);
        content.add(scrollPane, BorderLayout.CENTER);

        JButton closeButton = new JButton("x");
        closeButton.setMargin(new Insets(1, 4, 1, 4));
        closeButton.setFocusable(false);
        closeButton.addActionListener(event -> dispose());
        buttonPanel.add(closeButton, BorderLayout.NORTH);
        content.add(buttonPanel, BorderLayout.EAST);
        setContentPane(content);

        timer = new Timer(TIMER_INTERVAL, event -> updateTimeout());
        setMessage(message);
    }

    /**
     * Replaces the notification text, lays out the window, and restarts its timeout.
     *
     * @param message new message text
     */
    public void setMessage(String message) {
        messagePane.setText(message);
        messagePane.setCaretPosition(0);
        messagePane.setPreferredSize(null);

        Rectangle bounds = usableScreenBounds();
        int width = Math.min(WIDTH, bounds.width);
        int maxHeight = Math.min(MAX_HEIGHT, Math.max(1, bounds.height * 3 / 4));
        Insets frameInsets = getRootPane().getInsets();
        Insets contentInsets = getContentPane().getInsets();
        int extraWidth = frameInsets.left + frameInsets.right
                + contentInsets.left + contentInsets.right
                + iconLabel.getPreferredSize().width + buttonPanel.getPreferredSize().width + 8;
        int textWidth = Math.max(1, width - extraWidth
                - scrollPane.getVerticalScrollBar().getPreferredSize().width);
        messagePane.setSize(textWidth, Short.MAX_VALUE);
        Dimension textSize = messagePane.getPreferredSize();
        messagePane.setPreferredSize(new Dimension(Math.max(textWidth, textSize.width), textSize.height));
        int extraHeight = frameInsets.top + frameInsets.bottom + contentInsets.top + contentInsets.bottom;
        int height = Math.min(maxHeight, Math.max(60, textSize.height + extraHeight));
        setSize(width, height);
        setLocation(bounds.x + bounds.width - width, bounds.y + bounds.height - height);
        revalidate();

        remainingNanos = waitTime * 1_000_000L;
        lastTick = System.nanoTime();
        timer.restart();
    }

    /**
     * Returns the usable screen bounds excluding system-reserved insets.
     *
     * @return usable bounds for the owner window's screen
     */
    private Rectangle usableScreenBounds() {
        Window owner = getOwner();
        GraphicsConfiguration configuration = owner != null && owner.getGraphicsConfiguration() != null
                ? owner.getGraphicsConfiguration() : getGraphicsConfiguration();
        Rectangle bounds = new Rectangle(configuration.getBounds());
        Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(configuration);
        bounds.x += insets.left;
        bounds.y += insets.top;
        bounds.width -= insets.left + insets.right;
        bounds.height -= insets.top + insets.bottom;
        return bounds;
    }

    /** Advances the notification timeout unless the pointer is inside the window. */
    private void updateTimeout() {
        long now = System.nanoTime();
        PointerInfo pointer = MouseInfo.getPointerInfo();
        Point location = pointer == null ? null : pointer.getLocation();
        if (location == null || !getBounds().contains(location)) {
            remainingNanos -= now - lastTick;
        }
        lastTick = now;
        if (remainingNanos <= 0) {
            dispose();
        }
    }

    /** Stops the timeout timer before disposing of the notification window. */
    @Override
    public void dispose() {
        timer.stop();
        super.dispose();
    }
}
