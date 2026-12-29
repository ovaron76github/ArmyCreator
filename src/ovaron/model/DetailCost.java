package ovaron.model;

/** Category and amount pair used to retain a unit's detailed roster costs. */
public class DetailCost {

    String category;
    String costs;

    /**
     * Returns the category to which this cost component is assigned.
     * @return the category to which this cost component is assigned.
     */
    public String getCategory() {
        return category;
    }

    /**
     * Returns the cost amount as retained from the roster data.
     * @return the cost amount as retained from the roster data.
     */
    public String getCosts() {
        return costs;
    }

    /**
     * Assigns the army-list category for this cost component.
     * @param category the army datafile category name
     */
    public void setCategory(String category) {
        this.category = category;
    }

    /**
     * Stores the cost amount without converting its roster-format text.
     * @param costs cost value represented as roster text
     */
    public void setCosts(String costs) {
        this.costs = costs;
    }
}
