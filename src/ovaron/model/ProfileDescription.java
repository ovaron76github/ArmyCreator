package ovaron.model;

import java.util.List;
import java.util.Vector;

/**
 * Ordered profile-field metadata for displaying unit and mount characteristics.
 *
 * <p>Field names, types and values are populated from an army datafile and
 * consumed by the roster renderers.</p>
 */
public class ProfileDescription {

    public List<ProfileInfo> profileInfo = new Vector<>();

    /**
     * Finds the zero-based profile column containing the Leadership characteristic, or reports that no Leadership field is defined.
     * @return finds the zero-based profile column containing the Leadership characteristic, or reports that no Leadership field is defined.
     */
    public int getLdNo() {
        int result = -1;
        for (int i = 0; i < profileInfo.size(); i++) {
            if (profileInfo.get(i).type.trim().toLowerCase().equals("ld")) {
                result = i;
                break;
            }
        }
        return result;
    }

    /**
     * Tests whether the profile field at the supplied zero-based position is Leadership.
     * @param elementNo zero-based profile field position
     * @return {@code true} when the profile field at the supplied zero-based position is Leadership.
     */
    public boolean isElementLD(int elementNo) {
        return profileInfo.get(elementNo).type.trim().toLowerCase().equals("ld");
    }
    
    /**
     * Finds a profile field by its type label; a found field is returned as a one-based index for profile vectors, while absence is reported as -1.
     * @param type the profile characteristic type label
     * @return finds a profile field by its type label; a found field is returned as a one-based index for profile vectors, while absence is reported as -1.
     */
    public int getTypeNo(String type) {
        int result = -1;
        String fType = type.trim().toLowerCase();
        for (int i = 0; i < profileInfo.size(); i++) {
            if (profileInfo.get(i).type.trim().toLowerCase().equals(fType)) {
                result = i+1;
                break;
            }
        }
        return result;
    }

    /**
     * Builds a profile row with the supplied unit or mount name first, followed by values in the configured XML profile order.
     * @param unitName the XML-defined unit name
     * @return a profile row with the supplied unit or mount name first, followed by values in configured profile order.
     */
    public Vector<String> getValueVector(String unitName) {
        Vector<String> result = new Vector<>();
        result.add(unitName);
        for (int i = 0; i < profileInfo.size(); i++) {
            result.add(profileInfo.get(i).value);
        }
        return result;
    }

    /**
     * Copies profile values from a row vector into this description, skipping element zero because that element is the profile name.
     * @param values profile row values, with the unit or mount label at index zero
     */
    public void setByValueVectorWithUnitName(Vector<String> values) {
        for (int i = 1; i < values.size(); i++) {
            profileInfo.get(i - 1).value = values.get(i);
        }
    }

    /**
     * Looks up the current profile value by field name, ignoring case and surrounding whitespace; returns an empty string when no matching field is available.
     * @param name the XML profile field name
     * @return looks up the current profile value by field name, ignoring case and surrounding whitespace; returns an empty string when no matching field is available.
     */
    public String getValueForName(String name) {
        String result = "";
        for (int i = 0; i < profileInfo.size(); i++) {
            try {
                if (profileInfo.get(i).name.trim().toLowerCase().equals(name.trim().toLowerCase())) {
                    result = profileInfo.get(i).value;
                }
            } catch (Exception e) {
            }
        }

        return result;
    }
}
