package ovaron;

import ovaron.model.XMLDatabase;

/** Compatibility entry point used by CreatorCloud and existing clients. */
public class HTMLRoster extends ovaron.roster.HTMLRoster {
    /** Creates an empty roster renderer. */
    public HTMLRoster() {
        super();
    }

    /**
     * Creates a roster renderer that loads data from the specified file.
     *
     * @param fileName roster data file to load
     */
    public HTMLRoster(String fileName) {
        super(fileName);
    }

    /**
     * Creates a roster renderer from prepared army and roster data.
     *
     * @param xml army data and metadata
     * @param rstData roster text to render
     * @param showItemDescription whether item descriptions should be displayed
     * @param showItemTooltips whether item tooltips should be generated
     * @param showComments whether roster comments should be displayed
     * @param showCalculationButtons whether calculation controls should be displayed
     */
    public HTMLRoster(XMLDatabase xml, String rstData, Boolean showItemDescription,
            Boolean showItemTooltips, Boolean showComments, Boolean showCalculationButtons) {
        super(xml, rstData, showItemDescription, showItemTooltips, showComments, showCalculationButtons);
    }
}
