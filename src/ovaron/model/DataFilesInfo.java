package ovaron.model;

/**
 * Metadata describing an army datafile available for local use or update.
 *
 * <p>The semicolon-delimited {@link #toString()} representation is consumed by
 * existing datafile-listing and update flows.</p>
 */
public class DataFilesInfo {

    public String filename;
    public String downloadLink;
    public String armyName;
    public String language;
    public String lrbversion;
    public String version;
    public String size;
    public String gameSystem;
    public String updateURL;
    public String dfpURL;

    @Override
    /**
     * Serializes the datafile metadata in the legacy semicolon-delimited order consumed by datafile listing and update flows.
     * @return serializes the datafile metadata in the legacy semicolon-delimited order consumed by datafile listing and update flows.
     */
    public String toString() {
        return filename + ";" + downloadLink + ";" + armyName + ";" + language + ";" + lrbversion + ";" + version + ";" + size + ";" + gameSystem + ";" + updateURL;
    }
}
