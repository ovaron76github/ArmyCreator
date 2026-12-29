package ovaron.ui;

import java.awt.BorderLayout;
import java.awt.AWTEvent;
import java.awt.Component;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.MouseInfo;
import java.awt.Point;
import java.awt.PointerInfo;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.AWTEventListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import javax.swing.BorderFactory;
import javax.swing.JEditorPane;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JToolTip;
import javax.swing.JViewport;
import javax.swing.JWindow;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * Roster table with scrollable HTML tooltips and delayed tooltip management.
 *
 * <p>Tooltip content is supplied by the editor and reflects roster profiles
 * and descriptions.</p>
 */
public final class RosterToolTipTable extends JTable {

    /**
     * Creates the scrollable HTML tooltip used by roster cells.
     *
     * @return tooltip instance with HTML scrolling support
     */
    @Override
    public JToolTip createToolTip() {
        return new ScrollableHtmlToolTip();
    }
public static final class RosterTooltipController {

    private static final int SHOW_DELAY_MS = 2000;
    private static final int HIDE_DELAY_MS = 400;
    private static RosterTooltipController activeController;

    private final JTable table;
    private final Window owner;
    private final BooleanSupplier enabled;
    private final Function<Point, String> textProvider;
    private final Timer showTimer;
    private final Timer hideTimer;
    private Point pendingCell;
    private Point displayedCell;
    private JWindow window;
    private ScrollableHtmlToolTip toolTip;
    private boolean globalMouseListenerRegistered;
    private final AWTEventListener globalMouseListener = event -> handleGlobalMouseEvent(event);

    /**
     * Installs delayed tooltips for the roster's description column.
     *
     * @param table roster table receiving hover events
     * @param owner owner window for the tooltip popup
     * @param enabled condition checked before showing tooltip content
     * @param textProvider supplies HTML text for a hovered table cell
     */
    public RosterTooltipController(JTable table, Window owner, BooleanSupplier enabled,
            Function<Point, String> textProvider) {
        this.table = table;
        this.owner = owner;
        this.enabled = enabled;
        this.textProvider = textProvider;
        showTimer = new Timer(SHOW_DELAY_MS, event -> showPendingTooltip());
        showTimer.setRepeats(false);
        hideTimer = new Timer(HIDE_DELAY_MS, event -> hideIfPointerOutside());
        hideTimer.setRepeats(false);

        table.addMouseListener(new MouseAdapter() {
            /**
             * Hides any active tooltip when the user presses a mouse button.
             *
             * @param event mouse-press event on the roster table
             */
            @Override
            public void mousePressed(MouseEvent event) {
                hideImmediately();
            }

            /**
             * Starts or refreshes hover tracking when the pointer enters the table.
             *
             * @param event mouse-enter event
             */
            @Override
            public void mouseEntered(MouseEvent event) {
                updateHover(event.getPoint());
            }

            /**
             * Cancels pending display and schedules a hide as the pointer leaves the table.
             *
             * @param event mouse-exit event
             */
            @Override
            public void mouseExited(MouseEvent event) {
                pendingCell = null;
                showTimer.stop();
                scheduleHide();
            }
        });
        table.addMouseMotionListener(new MouseAdapter() {
            /**
             * Updates the delayed tooltip target while the pointer moves across the table.
             *
             * @param event mouse-move event
             */
            @Override
            public void mouseMoved(MouseEvent event) {
                updateHover(event.getPoint());
            }
        });
    }

    /** Cancels tooltip timers, removes the global listener, and hides the popup immediately. */
    public void hideImmediately() {
        pendingCell = null;
        showTimer.stop();
        hideTimer.stop();
        unregisterGlobalMouseListener();
        if (window != null) {
            window.setVisible(false);
        }
        displayedCell = null;
        if (activeController == this) {
            activeController = null;
        }
    }

    /**
     * Updates the pending tooltip target for a table-relative pointer location.
     *
     * @param point pointer location relative to the table
     */
    private void updateHover(Point point) {
        if (!enabled.getAsBoolean() || isPopupVisible()) {
            hideImmediately();
            return;
        }

        Point cell = getTooltipCell(point);
        if (cell == null) {
            pendingCell = null;
            showTimer.stop();
            scheduleHide();
            return;
        }

        hideTimer.stop();
        if (cell.equals(displayedCell) && window != null && window.isVisible()) {
            pendingCell = null;
            showTimer.stop();
            return;
        }
        if (!cell.equals(pendingCell)) {
            if (displayedCell != null && !cell.equals(displayedCell)) {
                hideImmediately();
            }
            pendingCell = cell;
            showTimer.restart();
        }
    }

    /**
     * Reports whether the table's context menu is currently open.
     *
     * @return {@code true} when the context menu is visible
     */
    private boolean isPopupVisible() {
        return table.getComponentPopupMenu() != null
                && table.getComponentPopupMenu().isVisible();
    }

    /**
     * Identifies a tooltip-enabled cell at the supplied table-relative location.
     *
     * @param point pointer location relative to the table
     * @return row and column coordinates, or {@code null} if this cell has no tooltip
     */
    private Point getTooltipCell(Point point) {
        int row = table.rowAtPoint(point);
        int column = table.columnAtPoint(point);
        if (row < 0 || column != 3) {
            return null;
        }
        return new Point(row, column);
    }

    /** Displays the pending cell's tooltip after rechecking hover and enablement state. */
    private void showPendingTooltip() {
        Point cell = pendingCell;
        pendingCell = null;
        if (!enabled.getAsBoolean() || isPopupVisible() || cell == null || !isPointerOverCell(cell)) {
            return;
        }

        String text = textProvider.apply(cell);
        if (text == null || text.trim().isEmpty()) {
            hideImmediately();
            return;
        }

        if (activeController != null && activeController != this) {
            activeController.hideImmediately();
        }
        activeController = this;

        if (window == null) {
            window = new JWindow(owner);
            window.setFocusableWindowState(false);
            window.setAutoRequestFocus(false);
            toolTip = new ScrollableHtmlToolTip();
            toolTip.setComponent(table);
            window.getContentPane().add(toolTip);
        }

        toolTip.setTipText(text);
        window.pack();
        positionWindow();
        displayedCell = cell;
        window.setVisible(true);
        registerGlobalMouseListener();
    }

    /**
     * Checks whether the screen pointer is still over the given table cell.
     *
     * @param cell row and column of the candidate cell
     * @return {@code true} when the pointer is over that cell
     */
    private boolean isPointerOverCell(Point cell) {
        Point pointer = getPointerLocation();
        if (pointer == null || !table.isShowing()) {
            return false;
        }
        Point tablePoint = new Point(pointer);
        SwingUtilities.convertPointFromScreen(tablePoint, table);
        return cell.equals(getTooltipCell(tablePoint));
    }

    /** Starts the hide delay when a tooltip is currently visible. */
    private void scheduleHide() {
        if (window != null && window.isVisible()) {
            hideTimer.restart();
        }
    }

    /** Hides the tooltip once the pointer is outside both the popup and eligible cells. */
    private void hideIfPointerOutside() {
        if (window == null || !window.isVisible()) {
            return;
        }
        Point pointer = getPointerLocation();
        if (pointer != null && window.getBounds().contains(pointer)) {
            return;
        }
        if (pointer != null && table.isShowing()) {
            Point tablePoint = new Point(pointer);
            SwingUtilities.convertPointFromScreen(tablePoint, table);
            if (getTooltipCell(tablePoint) != null) {
                return;
            }
        }
        hideImmediately();
    }

    /**
     * Keeps a tooltip open while the pointer is over its window or a tooltip-enabled cell.
     *
     * @param event global mouse event observed while a tooltip is displayed
     */
    private void handleGlobalMouseEvent(AWTEvent event) {
        if (!(event instanceof MouseEvent) || window == null || !window.isVisible()) {
            return;
        }

        MouseEvent mouseEvent = (MouseEvent) event;
        if (mouseEvent.getID() == MouseEvent.MOUSE_PRESSED) {
            Object source = mouseEvent.getSource();
            Window sourceWindow = source instanceof Component
                    ? SwingUtilities.getWindowAncestor((Component) source)
                    : null;
            if (sourceWindow != window) {
                hideImmediately();
            }
            return;
        }

        if (mouseEvent.getID() != MouseEvent.MOUSE_MOVED
                && mouseEvent.getID() != MouseEvent.MOUSE_DRAGGED
                && mouseEvent.getID() != MouseEvent.MOUSE_ENTERED
                && mouseEvent.getID() != MouseEvent.MOUSE_EXITED) {
            return;
        }

        Point pointer = getPointerLocation();
        if (pointer == null) {
            return;
        }
        if (window.getBounds().contains(pointer) || isPointerOverAnyTooltipCell(pointer)) {
            hideTimer.stop();
        } else {
            scheduleHide();
        }
    }

    /** Registers the global mouse listener once while a tooltip is displayed. */
    private void registerGlobalMouseListener() {
        if (!globalMouseListenerRegistered) {
            Toolkit.getDefaultToolkit().addAWTEventListener(globalMouseListener,
                    AWTEvent.MOUSE_EVENT_MASK | AWTEvent.MOUSE_MOTION_EVENT_MASK);
            globalMouseListenerRegistered = true;
        }
    }

    /** Removes the global mouse listener if it was registered. */
    private void unregisterGlobalMouseListener() {
        if (globalMouseListenerRegistered) {
            Toolkit.getDefaultToolkit().removeAWTEventListener(globalMouseListener);
            globalMouseListenerRegistered = false;
        }
    }

    /**
     * Determines whether the screen pointer is over any tooltip-enabled table cell.
     *
     * @param pointer pointer location in screen coordinates
     * @return {@code true} when the pointer is over an eligible cell
     */
    private boolean isPointerOverAnyTooltipCell(Point pointer) {
        if (!table.isShowing()) {
            return false;
        }
        Point tablePoint = new Point(pointer);
        SwingUtilities.convertPointFromScreen(tablePoint, table);
        return getTooltipCell(tablePoint) != null;
    }

    /**
     * Returns the current pointer location in screen coordinates, if available.
     *
     * @return pointer location, or {@code null} when the desktop has no pointer
     */
    private Point getPointerLocation() {
        PointerInfo pointerInfo = MouseInfo.getPointerInfo();
        return pointerInfo == null ? null : pointerInfo.getLocation();
    }

    /** Places the tooltip beside the pointer while keeping it within usable screen bounds. */
    private void positionWindow() {
        Point pointer = getPointerLocation();
        if (pointer == null) {
            return;
        }

        Rectangle bounds = GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getDefaultScreenDevice().getDefaultConfiguration().getBounds();
        Insets screenInsets = Toolkit.getDefaultToolkit().getScreenInsets(
                GraphicsEnvironment.getLocalGraphicsEnvironment()
                        .getDefaultScreenDevice().getDefaultConfiguration());
        bounds.x += screenInsets.left;
        bounds.y += screenInsets.top;
        bounds.width -= screenInsets.left + screenInsets.right;
        bounds.height -= screenInsets.top + screenInsets.bottom;

        Dimension size = window.getSize();
        int x = pointer.x + 14;
        int y = pointer.y + 18;
        if (x + size.width > bounds.x + bounds.width) {
            x = pointer.x - size.width - 14;
        }
        if (y + size.height > bounds.y + bounds.height) {
            y = bounds.y + bounds.height - size.height;
        }
        x = Math.max(bounds.x, Math.min(x, bounds.x + bounds.width - size.width));
        y = Math.max(bounds.y, Math.min(y, bounds.y + bounds.height - size.height));
        window.setLocation(x, y);
    }
}

public static final class ScrollableHtmlToolTip extends JToolTip {

    private static final Color TOOLTIP_BACKGROUND = new Color(235, 235, 235);
    private static final Color TOOLTIP_BORDER = new Color(214, 140, 70);

    private final JEditorPane editorPane;
    private final JScrollPane scrollPane;

    /** Creates a scrollable HTML tooltip with the roster's neutral tooltip styling. */
    public ScrollableHtmlToolTip() {
        setLayout(new BorderLayout());
        setOpaque(true);
        setBackground(TOOLTIP_BACKGROUND);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(TOOLTIP_BORDER),
                BorderFactory.createEmptyBorder(3, 3, 3, 3)));
        editorPane = new JEditorPane();
        editorPane.setContentType("text/html");
        editorPane.setEditable(false);
        editorPane.setOpaque(true);
        editorPane.setBackground(TOOLTIP_BACKGROUND);
        scrollPane = new JScrollPane(editorPane,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setScrollMode(JViewport.BLIT_SCROLL_MODE);
        scrollPane.getViewport().setBackground(TOOLTIP_BACKGROUND);
        scrollPane.setBackground(TOOLTIP_BACKGROUND);
        scrollPane.getVerticalScrollBar().setBackground(TOOLTIP_BACKGROUND);
        scrollPane.getHorizontalScrollBar().setBackground(TOOLTIP_BACKGROUND);
        add(scrollPane, BorderLayout.CENTER);
    }

    /**
     * Paints the tooltip background without allowing the base UI to draw duplicate text.
     *
     * @param graphics graphics context for this component
     */
    @Override
    protected void paintComponent(Graphics graphics) {
        // JToolTip's UI also paints tipText, which would show behind the scroll pane.
        graphics.setColor(getBackground());
        graphics.fillRect(0, 0, getWidth(), getHeight());
    }

    /**
     * Updates the HTML document and sizes the scroll pane for the new tooltip content.
     *
     * @param tipText HTML text to display
     */
    @Override
    public void setTipText(String tipText) {
        super.setTipText(tipText);
        editorPane.setText(tipText == null ? "" : tipText);
        editorPane.setCaretPosition(0);
        editorPane.setPreferredSize(null);

        Dimension screenSize = getScreenSize();
        int maxWidth = Math.max(180, Math.min(800, screenSize.width - 40));
        int maxHeight = Math.max(80, Math.min(600, (int) (screenSize.height * 0.75)));
        int width = Math.min(maxWidth, Math.max(180, editorPane.getPreferredSize().width + 20));
        editorPane.setSize(new Dimension(width - 20, 32767));
        Dimension contentSize = editorPane.getPreferredSize();
        int contentHeight = Math.max(80, contentSize.height + 10);
        editorPane.setPreferredSize(new Dimension(width - 20, contentHeight));

        scrollPane.setPreferredSize(new Dimension(width, Math.min(maxHeight, contentHeight)));
        revalidate();
    }

    /**
     * Returns the preferred size of the scroll pane and tooltip borders.
     *
     * @return preferred tooltip size
     */
    @Override
    public Dimension getPreferredSize() {
        Dimension size = scrollPane.getPreferredSize();
        Insets insets = getInsets();
        return new Dimension(size.width + insets.left + insets.right,
                size.height + insets.top + insets.bottom);
    }

    /**
     * Returns screen dimensions, using a safe fallback in headless environments.
     *
     * @return screen size in pixels
     */
    private Dimension getScreenSize() {
        return GraphicsEnvironment.isHeadless()
                ? new Dimension(1024, 768)
                : Toolkit.getDefaultToolkit().getScreenSize();
    }
}
}
