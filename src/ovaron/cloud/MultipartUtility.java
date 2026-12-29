package ovaron.cloud;

import static java.lang.System.currentTimeMillis;
import static java.net.HttpURLConnection.HTTP_OK;
import static java.net.URLConnection.guessContentTypeFromName;
import static java.text.MessageFormat.format;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Builds and sends HTTP {@code multipart/form-data} requests.
 *
 * <p>This transport helper is used by cloud upload flows. It relies only on
 * the JDK networking and I/O APIs and does not define the CreatorCloud
 * endpoint-specific request fields.</p>
 */
public class MultipartUtility {

    private static final String CRLF = "\r\n";
    private static final String CHARSET = "UTF-8";

    private static final int CONNECT_TIMEOUT = 15000;
    private static final int READ_TIMEOUT = 10000;

    private final HttpURLConnection connection;
    private final OutputStream outputStream;
    private final PrintWriter writer;
    private final String boundary;
    private final static boolean DEBUG = false;

    // for log formatting only
    private final URL url;
    private final long start;

    /**
     * Opens an HTTP connection configured for a multipart/form-data request.
     *
     * @param url endpoint that receives the multipart request
     * @throws IOException if the connection cannot be opened
     */
    public MultipartUtility(final URL url) throws IOException {
        start = currentTimeMillis();
        this.url = url;

        boundary = "---------------------------" + currentTimeMillis();

        connection = (HttpURLConnection) url.openConnection();
        connection.setConnectTimeout(CONNECT_TIMEOUT);
        connection.setReadTimeout(READ_TIMEOUT);
        connection.setRequestMethod("POST");
        connection.setRequestProperty("Accept-Charset", CHARSET);
        connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
        connection.setUseCaches(false);
        connection.setDoInput(true);
        connection.setDoOutput(true);

        outputStream = connection.getOutputStream();
        writer = new PrintWriter(new OutputStreamWriter(outputStream, CHARSET),
                true);
    }

    /**
     * Adds a UTF-8 text field to the multipart request body.
     *
     * @param name form field name
     * @param value field value
     */
    public void addFormField(final String name, final String value) {
        writer.append("--").append(boundary).append(CRLF)
                .append("Content-Disposition: form-data; name=\"").append(name)
                .append("\"").append(CRLF)
                .append("Content-Type: text/plain; charset=").append(CHARSET)
                .append(CRLF).append(CRLF).append(value).append(CRLF);
    }

    /**
     * Adds a file part to the multipart request body.
     *
     * @param fieldName form field name for the file
     * @param uploadFile file to stream into the request
     * @throws IOException if the file cannot be read or written to the connection
     */
    public void addFilePart(final String fieldName, final File uploadFile)
            throws IOException {
        final String fileName = uploadFile.getName();
        String contentType = guessContentTypeFromName(fileName);
        if (contentType == null || contentType.isEmpty()) {
            contentType = "application/octet-stream";
        }
        writer.append("--").append(boundary).append(CRLF)
                .append("Content-Disposition: form-data; name=\"")
                .append(fieldName).append("\"; filename=\"").append(fileName)
                .append("\"").append(CRLF).append("Content-Type: ")
                .append(contentType).append(CRLF)
                .append("Content-Transfer-Encoding: binary").append(CRLF)
                .append(CRLF);

        writer.flush();
        outputStream.flush();
        try (final FileInputStream inputStream = new FileInputStream(uploadFile);) {
            final byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
            }
            outputStream.flush();
        }

        writer.append(CRLF);
    }

    /**
     * Adds a request header to the underlying HTTP connection.
     *
     * @param name header name
     * @param value header value
     */
    public void addHeaderField(String name, String value) {
        writer.append(name).append(": ").append(value).append(CRLF);
    }

    /**
     * Closes the multipart body and reads the server response.
     *
     * @return response bytes
     * @throws IOException if the request cannot be completed or its response read
     */
    public byte[] finish() throws IOException {
        writer.append(CRLF).append("--").append(boundary).append("--").append(CRLF);
        writer.close();

        final int status = connection.getResponseCode();
        if (status != HTTP_OK) {
            throw new IOException(format("{0} failed with HTTP status: {1}", url, status));
        }

        try (final InputStream is = connection.getInputStream()) {
            final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            final byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = is.read(buffer)) != -1) {
                bytes.write(buffer, 0, bytesRead);
            }

            if (DEBUG) {
                System.out.println(format("{0} took {1} ms", url, (currentTimeMillis() - start)));
            }
            return bytes.toByteArray();
        } finally {
            connection.disconnect();
        }
    }
}
