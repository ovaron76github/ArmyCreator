package ovaron.model;

import java.util.Vector;

/**
 * In-memory representation of an RST roster and its selected army.
 *
 * <p>The desktop editor, roster processing helpers and HTTP API share this
 * structure. Its serialized representation is handled by
 * {@link ovaron.roster.RosterCodec}.</p>
 */
    public class RosterData {

        public String armyName;
        public Double armyPoints = 0.0;
        public Vector<Row> data = new Vector<>();

    }
