package ovaron;

/** Compatibility entry point for the original package name. */
public class GetUpdates extends ovaron.update.GetUpdates {
    /**
     * Creates the compatibility update dialog with the requested owner and modality.
     *
     * @param parent parent frame for the dialog
     * @param modal whether the dialog should be modal
     */
    public GetUpdates(java.awt.Frame parent, boolean modal) {
        super(parent, modal);
    }
}
