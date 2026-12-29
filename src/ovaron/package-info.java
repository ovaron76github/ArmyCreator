/**
 * Entry points and compatibility facades for the ArmyCreator desktop application.
 *
 * <p>{@link ovaron.ArmyCreator} starts the Swing application and
 * {@link ovaron.ArmySelection} loads army data before handing the selected
 * {@link ovaron.model.XMLDatabase} to the editor in {@link ovaron.ui}. Data,
 * icon and configuration paths are resolved by {@link ovaron.util.Utils}; the
 * XML army files themselves are maintained under {@code src/ovaron/data}.
 * Runtime data is resolved separately by
 * {@link ovaron.util.Utils#getDataDirectory()} and deployment configuration;
 * do not assume that the source and runtime directories are interchangeable.</p>
 *
 * <p>Classes kept in this package also include compatibility facades used by
 * existing ArmyCreator and ACWebStarter integrations. In particular,
 * {@link ovaron.HTMLRoster} preserves the original class name used by the
 * CreatorCloud upload flow. The HTTP API is implemented separately in
 * {@link ovaron.server}.</p>
 *
 * <p>The NetBeans project requests Java 8 source and bytecode levels, but the
 * application entry point uses {@code java.awt.desktop} APIs introduced in
 * Java 9. A JDK 9 or newer is therefore required to document the complete
 * source tree and to run code that loads those APIs.</p>
 */
package ovaron;
