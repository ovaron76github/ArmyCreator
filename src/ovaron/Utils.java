package ovaron;

import javax.swing.ImageIcon;

/** Entry points used by existing ACWebStarter binaries. */
public final class Utils {
    /** Prevents construction of this compatibility-only utility class. */
    private Utils() {
    }

    /**
     * Resizes an icon through the shared utility implementation.
     *
     * @param icon source icon
     * @param width target width in pixels
     * @param height target height in pixels
     * @return resized icon
     */
    public static ImageIcon resizeIcon(ImageIcon icon, int width, int height) {
        return ovaron.util.Utils.resizeIcon(icon, width, height);
    }

    /**
     * Wraps text so that lines do not exceed the requested character count.
     *
     * @param text source text
     * @param maxLineLength maximum number of characters per line
     * @return text formatted with line breaks
     */
    public static String formatStringWithMaxLineLength(String text, int maxLineLength) {
        return ovaron.util.Utils.formatStringWithMaxLineLength(text, maxLineLength);
    }
}
