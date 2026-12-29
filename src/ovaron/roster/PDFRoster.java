package ovaron.roster;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import com.openhtmltopdf.util.XRLog;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import org.jsoup.Jsoup;
import org.jsoup.helper.W3CDom;
import org.jsoup.nodes.Document;

/**
 * Converts roster HTML into PDF bytes.
 *
 * <p>HTML is normalized with jsoup and rendered by OpenHTMLtoPDF using PDFBox.
 * The server export service uses this class for PDF responses.</p>
 */
public class PDFRoster {

    /**
     * Runs a small standalone PDF conversion smoke example and suppresses renderer logging.
     * @param args command-line arguments; unused by this standalone example
     */
    public static void main(String[] args) {
        System.setProperty("org.apache.commons.logging.Log", "org.apache.commons.logging.impl.NoOpLog");
        XRLog.listRegisteredLoggers().forEach(logger -> XRLog.setLevel(logger, java.util.logging.Level.OFF));
        try {
            PDFRoster htmlToPdf = new PDFRoster();
            byte[] result = htmlToPdf.generateHtmlToPdf("<html><body>Hallo</body></html>");
            System.out.println(new String(result, "UTF-8"));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Normalizes the supplied markup and renders it to PDF bytes for HTTP or desktop export.
     * @param html the HTML source to convert
     * @return normalizes the supplied markup and renders it to PDF bytes for HTTP or desktop export.
     * @throws IOException if PDF rendering fails
     */
    public byte[] generateHtmlToPdf(String html) throws IOException {
        System.setProperty("org.apache.commons.logging.Log", "org.apache.commons.logging.impl.NoOpLog");
        XRLog.listRegisteredLoggers().forEach(logger -> XRLog.setLevel(logger, java.util.logging.Level.OFF));
        return xhtmlToPdf(createWellFormedHtml(html));
    }

    /**
     * Parses input markup with jsoup and switches serialization to XML syntax required by the PDF renderer.
     * @param inputHTML markup to normalize before PDF rendering
     * @return parses input markup with jsoup and switches serialization to XML syntax required by the PDF renderer.
    */
    private Document createWellFormedHtml(String inputHTML) throws IOException {
        Document document = Jsoup.parse(inputHTML);
        document.outputSettings().syntax(Document.OutputSettings.Syntax.xml);
        return document;
    }

    /**
     * Renders a normalized DOM through OpenHTMLtoPDF and returns the resulting in-memory PDF.
     * @param doc the normalized W3C DOM to render
     * @return renders a normalized DOM through OpenHTMLtoPDF and returns the resulting in-memory PDF.
     * @throws IOException if PDF rendering fails
     */
    private byte[] xhtmlToPdf(Document doc) throws IOException {
        byte[] result = null;
        try (ByteArrayOutputStream os = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.toStream(os);
            builder.withW3cDocument(new W3CDom().fromJsoup(doc), "/");
            builder.run();
            result = os.toByteArray();
        }
        return result;
    }

}
