package ovaron.model;

import java.util.List;
import java.util.Vector;


/**
 * Ordered category names and descriptions loaded from an army XML datafile.
 *
 * <p>The order is significant for roster validation, cost summaries and
 * presentation.</p>
 */
public class CategoryDescription {
    
    public List<CategoryInfo> categoryInfo = new Vector<>();
    
}
