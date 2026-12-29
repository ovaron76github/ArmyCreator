package ovaron.server;

import java.io.IOException;
import ovaron.roster.HTMLRoster;
import ovaron.roster.PDFRoster;
import ovaron.model.RosterData;
import ovaron.util.Utils;
import ovaron.model.XMLDatabase;

/**
 * Coordinates HTML, PDF, plain-text and BBCode roster export implementations.
 *
 * <p>HTML and PDF rendering use the shared roster generators; PDF generation
 * additionally depends on OpenHTMLtoPDF and PDFBox.</p>
 */
final class RosterExportService {
    /**
     * Renders an RST roster as the HTML representation used by the web client.
     *
     * @param xml army data and rules for the roster
     * @param roster serialized RST roster
     * @return complete HTML roster document
     */
    String html(XMLDatabase xml, String roster) {
        return new HTMLRoster(xml, roster, true, true, true, true).htmlRoster;
    }

    /**
     * Converts the rendered roster HTML into a PDF byte stream.
     *
     * @param xml army data and rules for the roster
     * @param roster serialized RST roster
     * @return generated PDF bytes
     * @throws IOException if the PDF renderer fails to generate its output
     */
    byte[] pdf(XMLDatabase xml, String roster) throws IOException {
        String html = new HTMLRoster(xml, roster, true, false, true, false).htmlRoster;
        return new PDFRoster().generateHtmlToPdf(html);
    }

    /**
     * Formats roster data as the plain-text chart consumed by export clients.
     *
     * @param xml army data and rules for the roster
     * @param roster parsed roster data
     * @return plain-text roster chart
     */
    String text(XMLDatabase xml, RosterData roster) {
        return Utils.getTextChart(xml, roster);
    }

    /**
     * Formats roster data as BBCode for legacy forum and web clients.
     *
     * @param xml army data and rules for the roster
     * @param roster parsed roster data
     * @return BBCode roster text
     */
    String bbcode(XMLDatabase xml, RosterData roster) {
        return Utils.getBBcode(xml, roster);
    }
}
