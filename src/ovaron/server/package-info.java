/**
 * Jetty-hosted HTTP API and the services used to implement it.
 *
 * <p>{@link ovaron.server.WebServer} starts the embedded Jetty server and
 * registers {@link ovaron.server.ACHttpServlet}. The servlet delegates army
 * data, roster exports, validation and unit-cost calculations to package-local
 * services. Army data is loaded from the runtime data directory resolved by
 * the server; do not assume that the source directory
 * {@code src/ovaron/data} is the deployed directory.</p>
 *
 * <p>The HTTP routes, parameter names, encodings, response content types and
 * response formats are integration contracts for AConline and CreatorCloud.
 * In particular, AConline calls the army-information, option, live-check,
 * available-options, roster-check, cost, statistics and export routes, while
 * CreatorCloud uses the HTML export route. Preserve those contracts when
 * changing this package and run the server compatibility checks. ACWebStarter
 * contains a separate copy of the server implementation; changes here are not
 * propagated to that project automatically.</p>
 *
 * <p>This package depends on the Jetty distribution in
 * {@code lib/jetty-all.jar} and its Servlet API, plus Apache Commons Lang and
 * the model, roster, rules and utility packages.</p>
 */
package ovaron.server;
