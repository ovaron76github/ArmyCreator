package ovaron.model;

/** Metadata and value for a single profile characteristic. */
public class ProfileInfo {

    String name;
    String description;
    String type;
    String value;

    /**
     * Returns the XML profile field name used to locate this characteristic in each unit profile.
     * @return the XML profile field name used to locate this characteristic in each unit profile.
     */
    public String getName() {
        return name;
    }
}
