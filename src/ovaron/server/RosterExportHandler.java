package ovaron.server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.net.URLConnection;
import java.util.Base64;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import ovaron.model.RosterData;
import ovaron.util.Utils;
import ovaron.model.XMLDatabase;

/**
 * Adapts HTTP roster-export requests and responses to
 * {@link ovaron.server.RosterExportService}.
 *
 * <p>It decodes the roster request payload and preserves the response formats
 * expected by existing HTTP clients.</p>
 */
final class RosterExportHandler {
    private final RosterExportService export;

    /**
     * Creates an HTTP adapter backed by the supplied roster renderer.
     *
     * @param export renderer used to produce the requested format
     */
    RosterExportHandler(RosterExportService export) {
        this.export = export;
    }

    /**
     * Handles the legacy POST export contract: the {@code roster} parameter is Base64-encoded RST.
     *
     * @param page routed request path, used to distinguish HTML from PDF
     * @param request servlet request containing the encoded roster parameter
     * @param response servlet response whose content type and PDF stream are set here
     * @param armies data access service for locating the roster's army database
     * @param output response text accumulator for HTML or validation errors
     * @param log request log accumulator
     * @throws IOException if a PDF response stream cannot be written
     */
    void post(String page, HttpServletRequest request, HttpServletResponse response,
            ArmyDataService armies, StringBuilder output, StringBuilder log) throws IOException {
        String roster = new String(Base64.getDecoder().decode(request.getParameter("roster")));
        boolean pdf = page.startsWith("/createpdf");
        export(roster, pdf ? "pdf" : "html", true, response, armies, output, log);
    }

    /**
     * Handles a GET export path of the form {@code /{format}/{base64-roster}}.
     *
     * <p>Supported client formats are {@code html}, {@code pdf}, {@code text}, and
     * {@code bbcode}; unknown format names retain the historical BBCode fallback.</p>
     *
     * @param page full routed request path containing the format and encoded RST
     * @param response servlet response whose content type and PDF stream are set here
     * @param armies data access service for locating the roster's army database
     * @param output response text accumulator for textual formats or errors
     * @param log request log accumulator
     * @throws IOException if a PDF response stream cannot be written
     */
    void get(String page, HttpServletResponse response, ArmyDataService armies,
            StringBuilder output, StringBuilder log) throws IOException {
        int separator = page.indexOf('/', 1);
        String format = page.substring(1, separator);
        String roster = new String(Base64.getDecoder().decode(page.substring(separator + 1).trim()));
        export(roster, format, false, response, armies, output, log);
    }

    /**
     * Validates the RST header, resolves its army, and writes the selected export representation.
     *
     * @param roster decoded RST document
     * @param format requested output format
     * @param post whether the request uses the POST response convention for PDF
     * @param response servlet response for content type and binary output
     * @param armies data access service for the matching army XML
     * @param output accumulator for non-binary response content
     * @param log request log accumulator
     * @throws IOException if writing binary PDF content fails
     */
    private void export(String roster, String format, boolean post, HttpServletResponse response,
            ArmyDataService armies, StringBuilder output, StringBuilder log) throws IOException {
        BufferedReader firstLine = new BufferedReader(new StringReader(roster));
        String line = firstLine.readLine().trim();
        firstLine.close();
        if (!line.startsWith("###")) {
            log.append(" RST error: Not a valid RST file.");
            output.append("RST error: Not a valid RST file.");
            response.setContentType("text/plain");
            return;
        }

        RosterData data = Utils.getRosterDataRST(roster);
        String army = data.armyName;
        if (format.equals("html") || format.equals("pdf")) {
            log.append(" / ").append(army).append(" (Input size: ").append(roster.length()).append(")");
        }
        String datafile = armies.searchArmy(army);
        if (datafile.trim().isEmpty()) {
            log.append(" RST error: No datafile exists in CreatorCloud for this army.");
            output.append("RST error: No datafile exists in CreatorCloud for this army.");
            if (post || format.equals("html") || format.equals("pdf")) {
                response.setContentType("text/plain");
            }
            return;
        }
        XMLDatabase xml = armies.getXMLdb(armies.directory(), datafile.replace(".xml", ""), true);
        xml.useGUI = false;
        if (format.equals("html")) {
            String html = export.html(xml, roster);
            log.append(" (Output size: ").append(html.length()).append(")");
            output.append(html);
            response.setContentType("text/html");
        } else if (format.equals("pdf")) {
            byte[] pdf = export.pdf(xml, roster);
            log.append(" (Output size: ").append(pdf.length).append(")");
            if (post) {
                response.setContentType(URLConnection.getFileNameMap().getContentTypeFor("roster.pdf"));
                response.getOutputStream().write(Base64.getEncoder().encode(pdf));
            } else {
                response.setContentType("application/pdf");
                response.getOutputStream().write(pdf);
                response.setContentType("text/html");
            }
        } else {
            output.append(format.equals("text") ? export.text(xml, data) : export.bbcode(xml, data));
            response.setContentType("text/plain");
        }
    }
}
