package ovaron.model;

import java.util.List;

/**
 * One unit or entry in a roster, including selections and attachment IDs.
 *
 * <p>Field ordering and meaning correspond to columns in the RST roster
 * format handled by {@link ovaron.roster.RosterCodec}.</p>
 */
public class Row {

    public String unitType = "";
    public String unitName = "";
    public String unitAmount = "";
    public String unitOptions = "";
    public String unitCosts = "";
    public List<DetailCost> detailCosts;
    public String nickName = "";
    public String id = "";
    public String respId = "";
    public String inactive = "";
}
