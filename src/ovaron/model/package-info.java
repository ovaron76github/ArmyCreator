/**
 * Army-data access and shared army, roster, profile and rule model types.
 *
 * <p>{@link ovaron.model.XMLDatabase} reads the XML army datafiles maintained
 * in {@code src/ovaron/data} (or their deployed runtime copy), evaluates
 * XPath-backed queries, and exposes the results used by the desktop UI,
 * roster validation and HTTP services. The XML schema and names are therefore
 * shared data contracts for those consumers. XML processing uses the JDK DOM
 * and XPath APIs, Apache Xalan 2.7.3 XPath support and Apache Commons Lang
 * 3.14.0.</p>
 *
 * <p>Roster records in this package are consumed by {@link ovaron.roster} and
 * the services in {@link ovaron.server}; this package does not depend on the
 * user-interface package.</p>
 */
package ovaron.model;
