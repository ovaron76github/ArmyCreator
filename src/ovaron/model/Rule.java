
package ovaron.model;

/**
 * Parsed rule definition used by army-composition and live roster checks.
 *
 * <p>Instances are populated from the XML datafile rules and interpreted by
 * {@link ovaron.rules.LiveCheckRules} and
 * {@link ovaron.roster.RosterChecks}.</p>
 */
public class Rule {
    public String name;
    public String scope;
    public String type;
    public String leftTerm;
    public String action;
    public String rightTerm;
    public String unit;
    public String onlyForOption = "";
    public String checkAfterAdding = "";
    public String perPoints = "";    
}
