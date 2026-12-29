package ovaron.server;

import java.util.ArrayList;
import java.util.List;
import org.eclipse.jetty.server.Connector;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.server.ServerConnector;
import org.eclipse.jetty.servlet.ServletContextHandler;
import org.eclipse.jetty.util.thread.QueuedThreadPool;
import ovaron.util.Utils;
import ovaron.model.XMLDatabase;

/**
 * Starts the embedded Jetty server that hosts {@link ovaron.server.ACHttpServlet}.
 *
 * <p>By default it binds to {@code 0.0.0.0:7070}; optional first and second
 * arguments select the bind host and port. The server requires the Jetty and
 * Servlet libraries on the runtime classpath and an available army-data
 * directory.</p>
 */
public class WebServer {

    /**
     * Starts Jetty with the servlet API mounted at {@code /}.
     *
     * <p>With no arguments the server binds to {@code 0.0.0.0:7070}; argument
     * zero overrides the bind host and argument one overrides the port. The
     * process resolves army XML and web assets from the application's runtime
     * data and {@code www} paths.</p>
     *
     * @param args optional bind host and port, in that order
     * @throws Exception if Jetty cannot be configured or started
     */
    public static void main(String[] args) throws Exception {
        int maxThreads = 10;
        int minThreads = 1;
        int idleTimeout = 120;
        String bindingHost = "0.0.0.0";
        String port = "7070";

        if (args.length > 0) {
            bindingHost = args[0];
            if (args.length > 1) {
                port = args[1];
            }
        }

        /*
        List<XMLDatabase> xmlDBs = new ArrayList<>();
        List<String> databaseFiles = Utils.getArmyFiles();
        for (int i=0, len=databaseFiles.size();i<len;i++) {
            XMLDatabase db = new XMLDatabase(Utils.getDataDirectory(), databaseFiles.get(i), true, true);
            db.useGUI = false;
            db.datafileName =  databaseFiles.get(i);
            System.out.println("Load XMLDB "+databaseFiles.get(i)+"...");
            xmlDBs.add(db);
        }
        */
        
        QueuedThreadPool threadPool = new QueuedThreadPool(maxThreads, minThreads, idleTimeout);

        Server server = new Server(threadPool);
        ServerConnector connector = new ServerConnector(server);
        connector.setPort(Integer.parseInt(port.trim()));
        connector.setHost(bindingHost.trim());

        server.setConnectors(new Connector[]{connector});

        ServletContextHandler handler = new ServletContextHandler(server, "/");
        handler.setContextPath("/");
        //handler.setAttribute("xmldb", xmlDBs);
        handler.addServlet(ACHttpServlet.class, "/");

        server.start();
    }

}
