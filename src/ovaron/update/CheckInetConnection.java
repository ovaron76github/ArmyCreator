/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package ovaron.update;

import ovaron.model.DataFilesInfo;
import ovaron.cloud.TrippleDES;
import ovaron.util.Utils;

import ovaron.ArmySelection;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URL;
import java.util.Properties;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Vector;

/**
 * Checks remote datafile information and downloads updates using JDK
 * networking APIs.
 *
 * <p>Proxy settings are read from the local application properties file, and
 * downloaded metadata is represented by {@link ovaron.model.DataFilesInfo}.</p>
 */
public class CheckInetConnection {

    public String httpProxyHost = "";
    public String httpProxyPort = "";
    public boolean useProxy = false;

    /**
     * Loads the optional proxy configuration used by subsequent update requests.
     *
     * <p>Settings are read from {@code CreatorCloud.properties} under
     * {@link Utils#getMainDirectory()}.</p>
     */
    public CheckInetConnection() {
        loadSettings();
    }

    /**
     * Reads proxy host, port, and enabled state from the application properties file.
     */
    private void loadSettings() {
        Properties prop = new Properties();
        InputStream input = null;

        try {
            TrippleDES td = new TrippleDES();
            input = new FileInputStream(Utils.getMainDirectory() + "CreatorCloud.properties");

            // load a properties file
            prop.load(input);

            useProxy = Boolean.valueOf(Utils.getProperty(prop, "false", "useProxy"));
            httpProxyHost = Utils.getProperty(prop, "", "ip");
            httpProxyPort = Utils.getProperty(prop, "", "port");

        } catch (Exception ex) {
            //ex.printStackTrace();
        } finally {
            if (input != null) {
                try {
                    input.close();
                } catch (IOException e) {
                    //e.printStackTrace();
                }
            }
        }
    }

    /**
     * Reads the startup version-check preference from the runtime configuration file.
     *
     * @param mainDirectory application directory containing {@code config.properties}
     * @return configured {@code checkVersionOnStartup} value, defaulting to {@code true}
     */
    public static boolean shouldVersionBeChecked(String mainDirectory) {
        boolean result = true;
        Properties prop = new Properties();
        InputStream input = null;
        try {
            input = new FileInputStream(mainDirectory + "config.properties");
            // load a properties file
            prop.load(input);
            result = Boolean.valueOf(Utils.getProperty(prop, "true", "checkVersionOnStartup"));

        } catch (Exception ex) {
        } finally {
            if (input != null) {
                try {
                    input.close();
                } catch (IOException e) {
                }
            }
        }

        return result;
    }

    /**
     * Tests connectivity by requesting the server's {@code program/ping} resource.
     *
     * @param serverAdress server base URL, normally ending in a slash
     * @return whether the ping URL could be opened
     */
    public boolean isInetAvailable(String serverAdress) {
        String link = serverAdress + "program/ping";
        boolean result = false;
        System.setProperty("sun.net.client.defaultConnectTimeout", "300");
        try {
            if (useProxy) {
                System.setProperty("http.proxyHost", httpProxyHost);
                System.setProperty("http.proxyPort", httpProxyPort);
                System.setProperty("https.proxyHost", httpProxyHost);
                System.setProperty("https.proxyPort", httpProxyPort);
            } else {
                System.clearProperty("http.proxyHost");
                System.clearProperty("http.proxyPort");
                System.clearProperty("https.proxyHost");
                System.clearProperty("https.proxyPort");
            }

            URL website = new URL(link);
            InputStream in = website.openStream();
            result = true;

        } catch (Exception e) {
        }

        if (useProxy) {
            System.clearProperty("http.proxyHost");
            System.clearProperty("http.proxyPort");
            System.clearProperty("https.proxyHost");
            System.clearProperty("https.proxyPort");
        }

        System.clearProperty("sun.net.client.defaultConnectTimeout");
        return result;
    }

    /**
     * Downloads a URL into memory, applying the configured proxy when enabled.
     *
     * @param link complete URL to read
     * @return downloaded bytes, or an empty array when the request fails
     */
    public byte[] getHttpFile(String link) {
        URL website;
        ByteArrayOutputStream result = new ByteArrayOutputStream();
        try {
            website = new URL(link);
            if (useProxy) {
                System.setProperty("http.proxyHost", httpProxyHost);
                System.setProperty("http.proxyPort", httpProxyPort);
                System.setProperty("https.proxyHost", httpProxyHost);
                System.setProperty("https.proxyPort", httpProxyPort);
            } else {
                System.clearProperty("http.proxyHost");
                System.clearProperty("http.proxyPort");
                System.clearProperty("https.proxyHost");
                System.clearProperty("https.proxyPort");
            }

            InputStream in = website.openStream();

            byte[] buffer = new byte[1024];
            int length;
            while ((length = in.read(buffer)) != -1) {
                result.write(buffer, 0, length);
            }

            if (useProxy) {
                System.clearProperty("http.proxyHost");
                System.clearProperty("http.proxyPort");
                System.clearProperty("https.proxyHost");
                System.clearProperty("https.proxyPort");
            }
        } catch (Exception ex) {
            if (useProxy) {
                System.clearProperty("http.proxyHost");
                System.clearProperty("http.proxyPort");
                System.clearProperty("https.proxyHost");
                System.clearProperty("https.proxyPort");
            }
        }

        return result.toByteArray();
    }

    /**
     * Reads the legacy stable-channel version resource from the update server.
     *
     * @param serverAddress server base URL
     * @return version response text, or an empty string when no bytes are returned
     */
    private String getActualVersion(String serverAddress) {
        byte[] version = getHttpFile(serverAddress + "program/version");
        String result = "";

        if (version.length > 0) {
            result = new String(version);
        }

        return result;
    }

    /**
     * Extracts update metadata from each local XML datafile in a directory.
     *
     * @param directory runtime army-data directory to scan
     * @return metadata records for readable XML files containing army update fields
     */
    public List<DataFilesInfo> getLocalDatafileInfos(String directory) {
        List<DataFilesInfo> resultList = new Vector<>();
        File folder = new File(directory);
        File[] listOfFiles = folder.listFiles();

        for (File listOfFile : listOfFiles) {
            if (listOfFile.isFile()) {
                String fileName = listOfFile.getName();
                if (fileName.toLowerCase().endsWith(".xml")) {
                    try {
                        String content = new String(Files.readAllBytes(new File(directory+fileName).toPath()));
                        String armyString = ArmySelection.extractXmlTag(content, "army");
                        String version = ArmySelection.extractXmlTag(armyString, "version");
                        String updateURL = ArmySelection.extractXmlTag(armyString, "updateURL");
                        String dfpUrl = ArmySelection.extractXmlTag(armyString, "dfpURL");

                        DataFilesInfo dfi = new DataFilesInfo();
                        dfi.filename = fileName;
                        dfi.version = version;
                        dfi.updateURL = updateURL;
                        dfi.dfpURL = dfpUrl;
                        resultList.add(dfi);

                    } catch (Exception e) {
                    }

                }
            }
        }
        return resultList;
    }

    /**
     * Reads the server's semicolon-delimited datafile-version catalogue.
     *
     * @param webserverAdress base URL for the update service
     * @return parsed metadata records with download URLs for the remote datafiles
     */
    public List<DataFilesInfo> getServerDatafileInfos(String webserverAdress) {
        List<DataFilesInfo> result = new Vector<>();

        byte[] data = getHttpFile(webserverAdress + "getDatafileVersions2.php");
        String sData = new String(data);

        String[] tokens = sData.split("\n");
        for (String token : tokens) {
            String[] dataValue = token.split(";");
            DataFilesInfo dfi = new DataFilesInfo();
            for (int k = 0; k < dataValue.length; k++) {
                switch (k) {
                    case 0:
                        dfi.filename = dataValue[k].trim();
                    case 1:
                        dfi.gameSystem = dataValue[k].trim();
                    case 2:
                        dfi.armyName = dataValue[k].trim();
                    case 3:
                        dfi.language = dataValue[k].trim();
                    case 4:
                        dfi.lrbversion = dataValue[k].trim();
                    case 5:
                        dfi.version = dataValue[k].trim();
                    case 6:
                        dfi.size = dataValue[k].trim();
                }
            }
            dfi.downloadLink = webserverAdress + "datafiles/" + dfi.filename;
            result.add(dfi);
        }

        return result;
    }

    /**
     * Checks for a newer application version on the channel selected in local configuration.
     *
     * @param serverAddress update server base URL
     * @return whether the selected channel differs from the installed channel or has a newer version
     */
    public boolean isNewerACVersionAvaiable(String serverAddress) {
        String mainDirectory = Utils.getMainDirectory();
        return isNewerACVersionAvaiable(serverAddress,
                "beta".equals(getUpdateChannel(mainDirectory)),
                mainDirectory);
    }

    /**
     * Compares installed and remote versions for an explicitly selected update channel.
     *
     * @param serverAddress update server base URL
     * @param betaChannel whether the beta feed should be checked
     * @param mainDirectory application directory containing {@code config.properties}
     * @return whether the installed channel differs or the selected feed has a greater version
     */
    public boolean isNewerACVersionAvaiable(String serverAddress, boolean betaChannel, String mainDirectory) {
        String versionLine = getActualVersion(serverAddress, betaChannel);
        String[] versionParts = versionLine.trim().split(";");
        if (versionParts.length < 2 || versionParts[0].trim().isEmpty() || versionParts[1].trim().isEmpty()) {
            return false;
        }

        try {
            double installedVersion = Double.parseDouble(Utils.VERSION);
            double serverVersion = Double.parseDouble(versionParts[0].trim());
            boolean installedBeta = Utils.isBetaVersion()
                    || "beta".equals(getInstalledUpdateChannel(mainDirectory));
            return betaChannel != installedBeta || serverVersion > installedVersion;
        } catch (NumberFormatException e) {
            Utils.logException(true, e);
            return false;
        }
    }

    /**
     * Fetches the version manifest from the selected stable or beta program feed.
     *
     * @param serverAddress update server base URL
     * @param betaChannel whether to use the beta feed
     * @return manifest text, or an empty string if no response is available
     */
    private String getActualVersion(String serverAddress, boolean betaChannel) {
        byte[] version = getHttpFile(getProgramDirectory(serverAddress, betaChannel) + "version");
        return version.length > 0 ? new String(version) : "";
    }

    /**
     * Builds the base URL for the stable or beta application-update directory.
     *
     * @param serverAddress update server base URL
     * @param betaChannel whether to select {@code program/beta/} rather than {@code program/}
     * @return selected program directory URL
     */
    public static String getProgramDirectory(String serverAddress, boolean betaChannel) {
        return serverAddress + (betaChannel ? "program/beta/" : "program/");
    }

    /**
     * Reads the channel currently selected for future update checks.
     *
     * @param mainDirectory application directory containing {@code config.properties}
     * @return normalized {@code beta} or {@code stable} channel
     */
    public static String getUpdateChannel(String mainDirectory) {
        return getConfigProperty(mainDirectory, "updateChannel", Utils.isBetaVersion() ? "beta" : "stable");
    }

    /**
     * Reads the channel from which the installed application was last updated.
     *
     * @param mainDirectory application directory containing {@code config.properties}
     * @return normalized installed channel, defaulting to {@code stable}
     */
    public static String getInstalledUpdateChannel(String mainDirectory) {
        return getConfigProperty(mainDirectory, "installedUpdateChannel", "stable");
    }

    /**
     * Loads and normalizes a stable/beta value from {@code config.properties}.
     *
     * @param mainDirectory application directory containing the configuration
     * @param key property name to read
     * @param defaultValue fallback value when the file or property is absent
     * @return {@code beta} only for a case-insensitive beta value; otherwise {@code stable}
     */
    private static String getConfigProperty(String mainDirectory, String key, String defaultValue) {
        Properties properties = new Properties();
        File configFile = new File(mainDirectory + "config.properties");
        if (configFile.isFile()) {
            try (InputStream input = new FileInputStream(configFile)) {
                properties.load(input);
            } catch (IOException e) {
                Utils.logException(true, e);
            }
        }
        String value = properties.getProperty(key, defaultValue).trim();
        return "beta".equalsIgnoreCase(value) ? "beta" : "stable";
    }

    /**
     * Persists selected and/or installed update channels in {@code config.properties}.
     *
     * @param mainDirectory application directory in which configuration is stored
     * @param selectedChannel selected channel to save, or {@code null} to leave unchanged
     * @param installedChannel installed channel to save, or {@code null} to leave unchanged
     * @throws IOException if the configuration file cannot be read or written
     */
    public static void saveUpdateChannels(String mainDirectory, String selectedChannel, String installedChannel) throws IOException {
        Properties properties = new Properties();
        File configFile = new File(mainDirectory + "config.properties");
        if (configFile.isFile()) {
            try (InputStream input = new FileInputStream(configFile)) {
                properties.load(input);
            }
        }
        if (selectedChannel != null) {
            properties.setProperty("updateChannel", selectedChannel);
        }
        if (installedChannel != null) {
            properties.setProperty("installedUpdateChannel", installedChannel);
        }
        try (FileOutputStream output = new FileOutputStream(configFile)) {
            properties.store(output, null);
        }
    }

}
