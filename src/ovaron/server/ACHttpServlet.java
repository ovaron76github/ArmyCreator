package ovaron.server;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.FileNameMap;
import java.net.URLConnection;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Date;
import java.util.Hashtable;
import java.util.Vector;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.apache.commons.lang3.StringUtils;
import ovaron.roster.RosterChecks;
import ovaron.model.RosterData;
import ovaron.util.Utils;
import ovaron.model.XMLDatabase;
import ovaron.rules.LiveCheckRules;
import ovaron.roster.ValidationIssue;
import ovaron.roster.ValidationResult;

/**
 * HTTP API servlet used by the embedded ArmyCreator Jetty server.
 *
 * <p>Routes expose army metadata and options, roster validation and costs,
 * live checks, statistics and HTML/PDF exports. Existing AConline and
 * CreatorCloud clients depend on the route names, request encodings, response
 * content types and payload formats; consult the package documentation and
 * compatibility checks before changing them.</p>
 *
 * <p>Request handling delegates to package-local services so that data access,
 * validation and export logic can also be exercised independently of the
 * servlet container.</p>
 */
public class ACHttpServlet extends HttpServlet {

    private final RosterExportService rosterExport = new RosterExportService();
    private final RosterExportHandler exportHandler = new RosterExportHandler(rosterExport);
    private final UnitCostService unitCosts = new UnitCostService();
    private final RosterValidationService validation = new RosterValidationService();
    String directory = "./";
    String iconPath = "./";
    String mainDirectory = "./";

    /**
     * Initializes the servlet's runtime data and icon paths from the deployed layout.
     *
     * <p>When classes are run from a build output directory, data is resolved
     * below {@code build/classes/ovaron}; otherwise the working directory is
     * expected to contain {@code icons/} and {@code data/}.</p>
     */
    public ACHttpServlet() {
        if (Files.exists(Paths.get("build/classes/ovaron/icons/icon.png"))) {
            iconPath = "build/classes/ovaron/icons/";
            directory = "build/classes/ovaron/data/";
            mainDirectory = "./build/classes/ovaron/";
        } else if (Files.exists(Paths.get("icons/icon.png"))) {
            iconPath = "icons/";
            directory = "data/";
            mainDirectory = "./";
        }
    }

    /**
     * Escapes a string value for safe inclusion inside a JSON string literal.
     *
     * @param text unquoted text to escape
     * @return text with quotes, backslashes, controls, and low control characters escaped
     */
    private static String escapeJson(String text) {
        StringBuilder escaped = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char character = text.charAt(i);
            switch (character) {
                case '"': escaped.append("\\\""); break;
                case '\\': escaped.append("\\\\"); break;
                case '\b': escaped.append("\\b"); break;
                case '\f': escaped.append("\\f"); break;
                case '\n': escaped.append("\\n"); break;
                case '\r': escaped.append("\\r"); break;
                case '\t': escaped.append("\\t"); break;
                default:
                    if (character < 0x20) {
                        escaped.append(String.format("\\u%04x", (int) character));
                    } else {
                        escaped.append(character);
                    }
            }
        }
        return escaped.toString();
    }

    /**
     * Creates a data-access service bound to this servlet's configured data directory.
     *
     * @return army metadata and XML database service for the current deployment
     */
    private ArmyDataService armyData() {
        return new ArmyDataService(directory);
    }

    /**
     * Retrieves the legacy formatted list of installed armies.
     *
     * @return sorted semicolon-delimited army records
     */
    private String getArmyList() {
        return armyData().getArmyList();
    }

    /**
     * Loads a named army database through the path-validating data service.
     *
     * @param datadir directory containing army datafiles
     * @param datafile army XML filename or stem
     * @param loadDataFileRules legacy loader option retained for compatibility
     * @return loaded army database
     */
    private XMLDatabase getXMLdb(String datadir, String datafile, Boolean loadDataFileRules) {
        return armyData().getXMLdb(datadir, datafile, loadDataFileRules);
    }

    /**
     * Exposes the category metadata used by the legacy army-category endpoint.
     *
     * @param army installed army datafile stem
     * @return category names and descriptions in the legacy API format
     */
    public String getCategories(String army) {
        return armyData().getCategories(army);
    }

    /**
     * Exposes the unit records for one army category.
     *
     * @param army installed army datafile stem
     * @param category category name in that army
     * @return the category's unit records in the legacy semicolon-delimited format
     */
    public String getCategoryUnits(String army, String category) {
        return armyData().getCategoryUnits(army, category);
    }

    /**
     * Returns the model-count limits used by the unit-size endpoint.
     *
     * @param army installed army datafile stem
     * @param unitname unit name in that army
     * @return minimum and maximum model counts in the established API format
     */
    public String getMinMax(String army, String unitname) {
        return armyData().getMinMax(army, unitname);
    }

    /**
     * Formats the selected army's display name and version for the API.
     *
     * @param army installed army datafile stem
     * @return army display name and version
     */
    public String getArmyInfo(String army) {
        return armyData().getArmyInfo(army);
    }

    /**
     * Exposes equipment choices and their costs for one army unit.
     *
     * @param army installed army datafile stem
     * @param unitname unit name in that army
     * @return equipment records including type, cost, and default-selection state
     */
    public String getUnitOptions(String army, String unitname) {
        return armyData().getUnitOptions(army, unitname);
    }

    /**
     * Combines the selected unit's profile and description for HTTP clients.
     *
     * @param army installed army datafile stem
     * @param unitname unit name in that army
     * @return HTML profile and unit description
     */
    public String getUnitDescription(String army, String unitname) {
        return armyData().getUnitDescription(army, unitname);
    }

    /**
     * Exposes profiles and descriptions for every unit in the selected army.
     *
     * @param army installed army datafile stem
     * @return HTML profiles and descriptions for all units in the API's record format
     */
    public String getAllUnitsDescriptions(String army) {
        return armyData().getAllUnitsDescriptions(army);
    }

    /**
     * Looks up an equipment or mount description for the API.
     *
     * @param army installed army datafile stem
     * @param optionname equipment or mount name
     * @return HTML description and, when applicable, mount profile
     */
    public String getOptionDescription(String army, String optionname) {
        return armyData().getOptionDescription(army, optionname);
    }

    /**
     * Exposes descriptions for all equipment and mounts in the selected army.
     *
     * @param army installed army datafile stem
     * @return unique equipment and mount descriptions in the legacy record format
     */
    public String getAllOptionDescriptions(String army) {
        return armyData().getAllOptionDescriptions(army);
    }

    /**
     * Returns the icon reference configured for an army.
     *
     * @param army installed army datafile stem
     * @return icon reference stored in the army database
     */
    public String getArmyIcon(String army) {
        return armyData().getArmyIcon(army);
    }

    /**
     * Resolves an army's display name to its installed XML filename.
     *
     * @param armyName exact army display name from roster data
     * @return matching filename, or an empty string when no army is installed
     */
    private String searchArmy(String armyName) {
        return armyData().searchArmy(armyName);
    }

    /**
     * Extracts the displayed cost component from a legacy option descriptor.
     *
     * @param option descriptor containing an {@code @} separator
     * @return cost text after removing embedded HTML
     */
    public String getCostFromString(String option) {
        String[] opt = option.split("@");

        String costs = Utils.removeHtmlParts(opt[1].trim());
        int nxIndex = costs.indexOf("+ Nx ");
        if (nxIndex < -1) {
            costs = costs.substring(0, nxIndex).trim();
        }

        return costs;
    }

    /**
     * Delegates a request's unit-cost calculation to the server cost service.
     *
     * @param unitName unit being costed
     * @param amount model count
     * @param options semicolon-delimited selected equipment
     * @param replace whether the unit replaces an existing roster row
     * @param rstRoster current serialized roster for repeat-count adjustments
     * @param xml army data and cost rules
     * @return total cost formatted as text
     */
    private String calculateCostValue(String unitName, String amount, String options, Boolean replace, String rstRoster, XMLDatabase xml) {
        return unitCosts.calculateCostValue(unitName, amount, options, replace, rstRoster, xml);
    }

    /**
     * Calculates the selected equipment's magic-item cost for validation.
     *
     * @param unitName unit whose options are being checked
     * @param options semicolon-delimited selected options
     * @param xml army rules and equipment database
     * @return total cost of selected magical options
     */
    public Double getOptionlistMagicCosts(String unitName, String options, XMLDatabase xml) {
        return validation.getOptionlistMagicCosts(unitName, options, xml);
    }

    /**
     * Identifies whether the loaded rules require WarhammerCE-specific checks.
     *
     * @param xml army rules database
     * @return whether the database identifies the WarhammerCE ruleset
     */
    public boolean isWarhammerCE(XMLDatabase xml) {
        return validation.isWarhammerCE(xml);
    }

    /**
     * Counts selected options by their rules category.
     *
     * @param unitName unit whose selected equipment is counted
     * @param options semicolon-delimited selected option names
     * @param xml army equipment database
     * @return map of equipment types to their occurrence counts
     */
    public Hashtable getOptionlistCategoryCount(String unitName, String options, XMLDatabase xml) {
        return validation.getOptionlistCategoryCount(unitName, options, xml);
    }

    /**
     * Formats warnings for repeated selections of restricted option types.
     *
     * @param unitName unit name used in any warning
     * @param options semicolon-delimited selected option names
     * @param xml army rules database
     * @return HTML warnings for restricted equipment-type duplicates
     */
    public String checkTypeCount(String unitName, String options, XMLDatabase xml) {
        return validation.checkTypeCount(unitName, options, xml);
    }

    /**
     * Checks whether another roster row already contains the requested item.
     *
     * @param itemName item to search for
     * @param actualUUID current roster row identifier to exclude
     * @param roster roster whose other rows are searched
     * @param xml army database providing alternate item names
     * @return whether another roster row already uses the item
     */
    public boolean isItemAlreadyUsed(String itemName, String actualUUID, RosterData roster, XMLDatabase xml) {
        return validation.isItemAlreadyUsed(itemName, actualUUID, roster, xml);
    }

    /**
     * Checks for the army-language standard-bearer option in the selection.
     *
     * @param options semicolon-delimited selected options
     * @param xml army database providing its language
     * @return whether the localized standard option is selected
     */
    public boolean isStandardSelected(String options, XMLDatabase xml) {
        return validation.isStandardSelected(options, xml);
    }

    /**
     * Determines whether the current unit or mount profile permits barding.
     *
     * @param options semicolon-delimited selected options
     * @param unitName unit whose profile and mounts are inspected
     * @param xml army rules database
     * @return whether the unit or a selected mount has cavalry type
     */
    public boolean isBardingAllowed(String options, String unitName, XMLDatabase xml) {
        return validation.isBardingAllowed(options, unitName, xml);
    }

    /**
     * Applies the army's battle-standard equipment restriction.
     *
     * @param unitName unit name used to identify a battle-standard bearer
     * @param options semicolon-delimited selected options
     * @param xml army rules database
     * @return rule violation text, or an empty string when the restriction passes
     */
    public String checkBattleStandardRulesOkay(String unitName, String options, XMLDatabase xml) {
        return validation.checkBattleStandardRulesOkay(unitName, options, xml);
    }

    /**
     * Runs the live checks and returns their findings using the legacy HTML response format.
     *
     * @param liveRules rules loaded for the current army
     * @param amount requested unit count
     * @param unitCost unit cost supplied by the editor
     * @param item option currently being tested
     * @param unitName unit being edited
     * @param actualUUID row identifier used to exclude the current roster entry
     * @param options semicolon-delimited selected options
     * @param rstRoster current roster used for cross-row checks
     * @param xml army rules and cost database
     * @return trimmed HTML validation response for legacy clients
     */
    public String doLiveCheck(LiveCheckRules liveRules, String amount, String unitCost, String item, String unitName, String actualUUID, String options, RosterData rstRoster, XMLDatabase xml) {
        return validation.doLiveCheck(liveRules, amount, unitCost, item, unitName, actualUUID, options, rstRoster, xml);
    }

    /**
     * Returns structured live-check results for the servlet's JSON response path.
     *
     * @param liveRules rules loaded for the current army
     * @param amount requested unit count
     * @param unitCost unit cost supplied by the editor
     * @param item option currently being tested
     * @param unitName unit being edited
     * @param actualUUID row identifier used to exclude the current roster entry
     * @param options semicolon-delimited selected options
     * @param rstRoster current roster used for cross-row checks
     * @param xml army rules and cost database
     * @return structured validation issues and blocking-error state
     */
    public ValidationResult doLiveValidation(LiveCheckRules liveRules, String amount, String unitCost, String item, String unitName, String actualUUID, String options, RosterData rstRoster, XMLDatabase xml) {
        return validation.doLiveValidation(liveRules, amount, unitCost, item, unitName, actualUUID, options, rstRoster, xml);
    }

    /**
     * Tests a candidate selection using the short-circuit validation path.
     *
     * @param liveRules rules loaded for the current army
     * @param amount requested unit count
     * @param unitCost unit cost supplied by the editor
     * @param item option currently being tested
     * @param unitName unit being edited
     * @param actualUUID row identifier used to exclude the current roster entry
     * @param options proposed semicolon-delimited selections
     * @param rstRoster current roster used for cross-row checks
     * @param xml army rules and cost database
     * @return whether the proposed selection has no blocking live-check error
     */
    public boolean doFastLiveCheck(LiveCheckRules liveRules, String amount, String unitCost, String item, String unitName, String actualUUID, String options, RosterData rstRoster, XMLDatabase xml) {
        return validation.doFastLiveCheck(liveRules, amount, unitCost, item, unitName, actualUUID, options, rstRoster, xml);
    }

    /**
     * Filters the unit's available options through fast live validation.
     *
     * @param xml army rules and equipment database
     * @param unitName unit whose available options are requested
     * @param selectedOptions semicolon-delimited options already selected
     * @param amount current model count
     * @return options passing fast validation, separated and terminated by semicolons
     */
    public String choosableOptions(XMLDatabase xml, String unitName, String selectedOptions, String amount) {
        return validation.choosableOptions(xml, unitName, selectedOptions, amount);
    }

    @FunctionalInterface
    private interface RouteAction {
        /**
         * Processes a request after its route has matched.
         *
         * @param context request, response, route path, and output buffers
         * @throws IOException if endpoint processing cannot write its response
         */
        void handle(RequestContext context) throws IOException;
    }

    private static final class Route {
        final String path;
        final boolean exact;
        final RouteAction action;

        /**
         * Defines a route matcher and the action to execute for a match.
         *
         * @param path exact route or prefix to match
         * @param exact whether matching requires the entire path to equal {@code path}
         * @param action request handler to invoke
         */
        private Route(String path, boolean exact, RouteAction action) {
            this.path = path;
            this.exact = exact;
            this.action = action;
        }

        /**
         * Creates a route that matches only the supplied path.
         *
         * @param path complete route path
         * @param action handler for matching requests
         * @return exact-path route
         */
        static Route exact(String path, RouteAction action) {
            return new Route(path, true, action);
        }

        /**
         * Creates a route that matches paths beginning with the supplied prefix.
         *
         * @param path route prefix
         * @param action handler for matching requests
         * @return prefix route
         */
        static Route prefix(String path, RouteAction action) {
            return new Route(path, false, action);
        }

        /**
         * Tests a path using this route's exact or prefix matching mode.
         *
         * @param page normalized request path
         * @return whether the path matches
         */
        boolean matches(String page) {
            return exact ? page.equals(path) : page.startsWith(path);
        }
    }

    private static final class RequestContext {
        final HttpServletRequest request;
        final HttpServletResponse response;
        final String page;
        final String routePage;
        final StringBuilder output;
        final StringBuilder log;

        /**
         * Groups servlet objects and per-request buffers used by route handlers.
         *
         * @param request inbound HTTP request
         * @param response outbound HTTP response
         * @param page decoded request path
         * @param routePage normalized path used for route lookup
         * @param output response body accumulator
         * @param log request log accumulator
         */
        RequestContext(HttpServletRequest request, HttpServletResponse response, String page,
                String routePage, StringBuilder output, StringBuilder log) {
            this.request = request;
            this.response = response;
            this.page = page;
            this.routePage = routePage;
            this.output = output;
            this.log = log;
        }
    }

    // Order and prefix matching preserve the legacy API's routing behavior.
    private final List<Route> postRoutes = Arrays.asList(
            Route.prefix("/createhtml", this::postExport),
            Route.prefix("/createpdf", this::postExport),
            Route.prefix("/checkroster", this::checkRoster),
            Route.prefix("/unitcost/", this::unitCost),
            Route.prefix("/statistics", this::statistics),
            Route.prefix("/livecheck", this::liveCheck),
            Route.prefix("/availableoptions", this::availableOptions));

    private final List<Route> getRoutes = Arrays.asList(
            Route.exact("/armylist", this::armyList),
            Route.prefix("/categorylist/", this::categoryList),
            Route.prefix("/armyinfo/", this::armyInfo),
            Route.prefix("/unitlist/", this::unitList),
            Route.prefix("/unitdescription/", this::unitDescription),
            Route.prefix("/allunitsdescriptions/", this::allUnitDescriptions),
            Route.prefix("/unitsize/", this::unitSize),
            Route.prefix("/optionlist/", this::optionList),
            Route.prefix("/optiondescription/", this::optionDescription),
            Route.prefix("/alloptiondescriptions/", this::allOptionDescriptions),
            Route.prefix("/armyicon/", this::armyIcon),
            Route.prefix("/html/", this::getExport),
            Route.prefix("/pdf/", this::getExport),
            Route.prefix("/text/", this::getExport),
            Route.prefix("/bbcode/", this::getExport));

    /**
     * Runs the first registered handler matching a request path.
     *
     * @param routes ordered route table for the HTTP method
     * @param context request state passed to the selected handler
     * @return {@code true} when a route handled the request
     * @throws IOException if the selected handler cannot write its response
     */
    private boolean dispatch(List<Route> routes, RequestContext context) throws IOException {
        for (Route route : routes) {
            if (route.matches(context.routePage)) {
                route.action.handle(context);
                return true;
            }
        }
        return false;
    }

    /**
     * Adapts the POST roster-export route to the export handler.
     *
     * @param context current request state
     * @throws IOException if PDF response output fails
     */
    private void postExport(RequestContext context) throws IOException {
        exportHandler.post(context.routePage, context.request, context.response, armyData(), context.output, context.log);
    }

    /**
     * Adapts a GET roster-export route to the export handler.
     *
     * @param context current request state
     * @throws IOException if PDF response output fails
     */
    private void getExport(RequestContext context) throws IOException {
        exportHandler.get(context.page, context.response, armyData(), context.output, context.log);
    }

    /**
     * Handles {@code POST /checkroster}: validates the Base64 RST {@code roster} parameter.
     *
     * @param context request state with servlet objects and response buffers
     * @throws IOException if the servlet response cannot be written
     */
    private void checkRoster(RequestContext context) throws IOException {
        HttpServletRequest req = context.request;
        HttpServletResponse resp = context.response;
        StringBuilder output = context.output;
        StringBuilder logOutput = context.log;
        String roster = new String(Base64.getDecoder().decode(req.getParameter("roster")));
        RosterData rosterData = Utils.getRosterDataRST(roster);
        String army = rosterData.armyName;
        logOutput.append(" / " + army);
        String datafile = searchArmy(army);
        XMLDatabase xml = getXMLdb(directory, datafile.replace(".xml", ""), true);
        xml.useGUI = false;
        String errors = RosterChecks.checkRoosterForErrors(rosterData, xml);
        output.append("<html>").append(errors).append("</html>");
        resp.setContentType("text/html");
        xml = null;
    }

    /**
     * Handles {@code POST /unitcost/}: reads roster, unit, amount, options, and datafile parameters.
     *
     * @param context request state with servlet objects and response buffers
     * @throws IOException if the servlet response cannot be written
     */
    private void unitCost(RequestContext context) throws IOException {
        HttpServletRequest req = context.request;
        HttpServletResponse resp = context.response;
        StringBuilder output = context.output;
        StringBuilder logOutput = context.log;
        String roster = new String(Base64.getDecoder().decode(req.getParameter("roster")));
        String unitName = req.getParameter("unitname");
        String amount = req.getParameter("amount");
        String selectedOptions = req.getParameter("selectedoptions");
        String datafile = req.getParameter("datafile");
        logOutput.append(" / " + datafile + " / " + unitName);
        boolean replace = Boolean.parseBoolean(req.getParameter("replace"));
        XMLDatabase xml = getXMLdb(directory, datafile.replace(".xml", ""), true);
        xml.useGUI = false;

        output.append(calculateCostValue(unitName, amount, selectedOptions, replace, roster, xml));
        resp.setContentType("text/plain;");
        xml = null;
    }

    /**
     * Handles the roster-statistics POST contract and appends the recalculated roster.
     *
     * <p>The inbound {@code roster} parameter is Base64-encoded RST; the plain-text
     * response consists of category-cost records and a Base64-encoded calculated roster.</p>
     *
     * @param context request state with servlet objects and response buffers
     * @throws IOException if the servlet response cannot be written
     */
    private void statistics(RequestContext context) throws IOException {
        HttpServletRequest req = context.request;
        HttpServletResponse resp = context.response;
        StringBuilder output = context.output;
        StringBuilder logOutput = context.log;
        String roster = new String(Base64.getDecoder().decode(req.getParameter("roster")));
        RosterData rosterData = Utils.getRosterDataRST(roster);
        String army = rosterData.armyName;
        if (!army.isEmpty()) {
            logOutput.append(" / " + army);
            String datafile = searchArmy(army);
            XMLDatabase xml = getXMLdb(directory, datafile.replace(".xml", ""), true);
            xml.useGUI = false;
            RosterChecks.recalculateRooster(rosterData, xml);
            Vector<String> statistics = Utils.calculateCosts(rosterData, xml);
            StringBuilder sb = new StringBuilder();
            int lines = statistics.size();
            if (StringUtils.lowerCase(xml.getGameSystem()).equals("warhammerce")) {
                lines = lines - 2;
            } else {
                lines = lines - 1;
            }
            for (int i = 0; i < lines; i++) {
                sb.append(xml.categoryDescription.categoryInfo.get(i).categoryName);
                sb.append(";");
                sb.append(statistics.get(i)).append("\n");
            }

            String calculatedRoster = Utils.createRST(rosterData);
            sb.append("calculatedRoster;").append(Base64.getEncoder().encodeToString(calculatedRoster.getBytes()));

            output.append(sb.toString());
            resp.setContentType("text/plain;");
            xml = null;
        } else {
            resp.setContentType("text/plain;");
        }
    }

    /**
     * Handles live-check POSTs whose roster and selection fields are Base64-encoded.
     *
     * <p>Returns legacy HTML by default; {@code format=json-v1} requests receive
     * structured JSON containing HTML, blocking state, and issue codes.</p>
     *
     * @param context request state with servlet objects and response buffers
     * @throws IOException if the servlet response cannot be written
     */
    private void liveCheck(RequestContext context) throws IOException {
        HttpServletRequest req = context.request;
        HttpServletResponse resp = context.response;
        StringBuilder output = context.output;
        StringBuilder logOutput = context.log;
        String roster = new String(Base64.getDecoder().decode(req.getParameter("roster")));
        String amount = new String(Base64.getDecoder().decode(req.getParameter("amount")));
        String unitCost = new String(Base64.getDecoder().decode(req.getParameter("unitcost")));
        String item = new String(Base64.getDecoder().decode(req.getParameter("item")));
        String unitName = new String(Base64.getDecoder().decode(req.getParameter("unitname")));
        String actualUUID = new String(Base64.getDecoder().decode(req.getParameter("actualuuid")));
        String options = new String(Base64.getDecoder().decode(req.getParameter("options")));

        RosterData rosterData = Utils.getRosterDataRST(roster);
        String army = rosterData.armyName;
        logOutput.append(" / " + army);
        String datafile = searchArmy(army);
        XMLDatabase xml = getXMLdb(directory, datafile.replace(".xml", ""), true);
        xml.useGUI = false;
        LiveCheckRules liveRules = new LiveCheckRules(xml);
        ValidationResult validation = doLiveValidation(liveRules, amount, unitCost, item, unitName, actualUUID, options, rosterData, xml);
        // Legacy clients receive the unchanged HTML response unless JSON is requested.
        if ("json-v1".equals(req.getParameter("format"))) {
            output.append("{\"html\":\"").append(escapeJson(validation.toHtml().trim()))
                    .append("\",\"hasBlockingErrors\":").append(validation.hasBlockingLiveErrors())
                    .append(",\"issues\":[");
            boolean first = true;
            for (ValidationIssue issue : validation.getIssues()) {
                if (!first) {
                    output.append(",");
                }
                first = false;
                output.append("{\"code\":\"").append(issue.getCode().name())
                        .append("\",\"html\":\"").append(escapeJson(issue.getHtml())).append("\"}");
            }
            output.append("]}");
            resp.setContentType("application/json");
            resp.setCharacterEncoding("UTF-8");
        } else {
            output.append(validation.toHtml().trim());
            resp.setContentType("text/html");
        }
        xml = null;
    }

    /**
     * Handles the available-options POST contract with Base64 army, unit, options, and amount fields.
     *
     * @param context request state with servlet objects and response buffers
     * @throws IOException if the servlet response cannot be written
     */
    private void availableOptions(RequestContext context) throws IOException {
        HttpServletRequest req = context.request;
        HttpServletResponse resp = context.response;
        StringBuilder output = context.output;
        String army = new String(Base64.getDecoder().decode(req.getParameter("armyname")));
        String unitName = new String(Base64.getDecoder().decode(req.getParameter("unitname")));
        String options = new String(Base64.getDecoder().decode(req.getParameter("options")));
        String amount = new String(Base64.getDecoder().decode(req.getParameter("amount")));
        if (!army.isEmpty()) {
            String datafile = searchArmy(army);
            XMLDatabase xml = getXMLdb(directory, datafile.replace(".xml", ""), true);
            xml.useGUI = false;
            String result = choosableOptions(xml, unitName, options, amount);
            output.append(result);
            resp.setContentType("text/plain");
            xml = null;
        }
    }

    /**
     * Handles {@code GET /armylist} using the legacy semicolon-delimited list response.
     *
     * @param context current request state
     * @throws IOException if the servlet response cannot be written
     */
    private void armyList(RequestContext context) throws IOException {
        StringBuilder output = context.output;
        output.append(getArmyList());
    }

    /**
     * Handles {@code GET /categorylist/{army.xml}}.
     *
     * @param context current request state
     * @throws IOException if the servlet response cannot be written
     */
    private void categoryList(RequestContext context) throws IOException {
        String page = context.page;
        StringBuilder output = context.output;
        StringBuilder logOutput = context.log;
        String army = page.substring(14).replace(".xml", "");
        logOutput.append(" / " + army);
        output.append(getCategories(army));
    }

    /**
     * Handles {@code GET /armyinfo/{army.xml}}.
     *
     * @param context current request state
     * @throws IOException if the servlet response cannot be written
     */
    private void armyInfo(RequestContext context) throws IOException {
        String page = context.page;
        StringBuilder output = context.output;
        StringBuilder logOutput = context.log;
        String army = page.substring(10).replace(".xml", "");
        logOutput.append(" / " + army);
        output.append(getArmyInfo(army));
    }

    /**
     * Handles a unit-list GET for one army category.
     *
     * @param context current request state
     * @throws IOException if the servlet response cannot be written
     */
    private void unitList(RequestContext context) throws IOException {
        String page = context.page;
        StringBuilder output = context.output;
        StringBuilder logOutput = context.log;
        String army = page.substring(10).replace(".xml", "");
        String category = army.substring(army.indexOf("/") + 1);
        army = army.substring(0, army.indexOf("/"));
        logOutput.append(" / " + army + " / " + category);
        output.append(getCategoryUnits(army, category));
    }

    /**
     * Handles a unit-description GET, decoding the unit name from its path component.
     *
     * @param context current request state
     * @throws IOException if the servlet response cannot be written
     */
    private void unitDescription(RequestContext context) throws IOException {
        String page = context.page;
        StringBuilder output = context.output;
        StringBuilder logOutput = context.log;
        String army = page.substring(17).replace(".xml", "");
        String unitname = army.substring(army.indexOf("/") + 1);
        unitname = URLDecoder.decode(unitname, StandardCharsets.UTF_8.toString());
        army = army.substring(0, army.indexOf("/"));
        logOutput.append(" / " + army + " / " + unitname);
        output.append(getUnitDescription(army, unitname));
    }

    /**
     * Handles the GET endpoint returning all unit descriptions for an army.
     *
     * @param context current request state
     * @throws IOException if the servlet response cannot be written
     */
    private void allUnitDescriptions(RequestContext context) throws IOException {
        String page = context.page;
        StringBuilder output = context.output;
        String army = page.substring(22).replace(".xml", "");
        output.append(getAllUnitsDescriptions(army));
    }

    /**
     * Handles the unit-size GET endpoint and returns the army's min/max model counts.
     *
     * @param context current request state
     * @throws IOException if the servlet response cannot be written
     */
    private void unitSize(RequestContext context) throws IOException {
        String page = context.page;
        StringBuilder output = context.output;
        StringBuilder logOutput = context.log;
        String army = page.substring(10).replace(".xml", "");
        String unitname = army.substring(army.indexOf("/") + 1);
        unitname = URLDecoder.decode(unitname, StandardCharsets.UTF_8.toString());
        army = army.substring(0, army.indexOf("/"));
        logOutput.append(" / " + army + " / " + unitname);
        output.append(getMinMax(army, unitname));
    }

    /**
     * Handles the GET endpoint listing a unit's equipment choices.
     *
     * @param context current request state
     * @throws IOException if the servlet response cannot be written
     */
    private void optionList(RequestContext context) throws IOException {
        String page = context.page;
        StringBuilder output = context.output;
        StringBuilder logOutput = context.log;
        String army = page.substring(12).replace(".xml", "");
        String unitname = army.substring(army.indexOf("/") + 1);
        unitname = URLDecoder.decode(unitname, StandardCharsets.UTF_8.toString());
        army = army.substring(0, army.indexOf("/"));
        logOutput.append(" / " + army + " / " + unitname);
        output.append(getUnitOptions(army, unitname));
    }

    /**
     * Handles a GET option-description request whose option name is Base64-encoded in the path.
     *
     * @param context current request state
     * @throws IOException if the servlet response cannot be written
     */
    private void optionDescription(RequestContext context) throws IOException {
        String page = context.page;
        StringBuilder output = context.output;
        StringBuilder logOutput = context.log;
        String army = page.substring(19).replace(".xml", "");
        String optionname = army.substring(army.indexOf("/") + 1);
        optionname = new String(Base64.getDecoder().decode(optionname));
        army = army.substring(0, army.indexOf("/"));
        logOutput.append(" / " + army + " / " + optionname);
        output.append(getOptionDescription(army, optionname));
    }

    /**
     * Handles the GET endpoint returning all option and mount descriptions for an army.
     *
     * @param context current request state
     * @throws IOException if the servlet response cannot be written
     */
    private void allOptionDescriptions(RequestContext context) throws IOException {
        String page = context.page;
        StringBuilder output = context.output;
        String army = page.substring(23).replace(".xml", "");
        output.append(getAllOptionDescriptions(army));
    }

    /**
     * Handles the GET endpoint returning an army's configured icon reference.
     *
     * @param context current request state
     * @throws IOException if the servlet response cannot be written
     */
    private void armyIcon(RequestContext context) throws IOException {
        String page = context.page;
        StringBuilder output = context.output;
        StringBuilder logOutput = context.log;
        String army = page.substring(10).replace(".xml", "");
        logOutput.append(" / " + army);
        output.append(getArmyIcon(army));
    }

    /**
     * Serves a static asset from the runtime {@code www} directory for unmatched GET paths.
     *
     * @param context current request state
     * @throws IOException if copying an existing asset to the response fails
     */
    private void serveFile(RequestContext context) throws IOException {
        HttpServletRequest req = context.request;
        HttpServletResponse resp = context.response;
        String page = context.page;
        StringBuilder logOutput = context.log;
        String pageSecure = page.replace("..", "").replace("~", "").replace("@", "");

        File serveFile = new File(Utils.getMainDirectory() + "/www" + pageSecure);
        if (serveFile.isDirectory()) {
            serveFile = new File(Utils.getMainDirectory() + "/www" + pageSecure + "/index.html");
        }

        //"[" + new SimpleDateFormat("yyyy/MM/dd HH:mm:ss").format(new Date()) + " " + req.getRemoteAddr() + "]
        logOutput.append("\n[").append(new SimpleDateFormat("yyyy/MM/dd HH:mm:ss").format(new Date())).append(" ").append(req.getRemoteAddr()).append("] Serving ").append(serveFile.getPath()).append(" / Found: ").append(serveFile.exists());

        if (serveFile.exists()) {
            FileNameMap fileNameMap = URLConnection.getFileNameMap();
            String mimeType = fileNameMap.getContentTypeFor(serveFile.getName());
            resp.setContentType(mimeType);
            OutputStream os = resp.getOutputStream();
            Files.copy(serveFile.toPath(), os);

        }
    }

    /**
     * Dispatches legacy POST API routes and preserves their response/body conventions.
     *
     * @param req servlet request; API parameters and optional {@code url} override are read from it
     * @param resp servlet response receiving the status, CORS header, content type, and body
     * @throws ServletException if servlet processing fails
     * @throws IOException if request decoding or response writing fails
     */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setStatus(HttpServletResponse.SC_OK);
        String page = req.getRequestURI();
        String tmpUrl = req.getParameter("url");
        if (page.contains("/api.php") && tmpUrl != null && !tmpUrl.trim().isEmpty()) {
            page = tmpUrl;
        }
        page = URLDecoder.decode(page, StandardCharsets.UTF_8.name());
        String pageLowerCase = StringUtils.lowerCase(page).trim();
        StringBuilder output = new StringBuilder();
        StringBuilder logOutput = new StringBuilder();
        resp.addHeader("Access-Control-Allow-Origin", "*");

        if (!page.equals("/favicon.ico")) {
            logOutput.append("[" + new SimpleDateFormat("yyyy/MM/dd HH:mm:ss").format(new Date()) + " " + req.getRemoteAddr() + "] URL: " + page);
        }
        RequestContext context = new RequestContext(req, resp, page, pageLowerCase, output, logOutput);
        dispatch(postRoutes, context);

        System.out.println(logOutput.toString());
        if (!output.toString().trim().isEmpty()) {
            resp.getWriter().println(output.toString());
        }

    }

    /**
     * Dispatches legacy GET API routes, falling back to static files under {@code www}.
     *
     * @param req servlet request; the optional {@code url} parameter supports legacy proxy paths
     * @param resp servlet response receiving the status, CORS header, content type, and body
     * @throws ServletException if servlet processing fails
     * @throws IOException if request decoding, asset copying, or response writing fails
     */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        resp.setStatus(HttpServletResponse.SC_OK);
        String page = req.getRequestURI();
        String tmpUrl = req.getParameter("url");
        if (page.contains("/api.php") && tmpUrl != null && !tmpUrl.trim().isEmpty()) {
            page = tmpUrl;
        }
        page = URLDecoder.decode(page, StandardCharsets.UTF_8.name());

        String pageLowerCase = page.trim();

        StringBuilder output = new StringBuilder();
        StringBuilder logOutput = new StringBuilder();
        resp.addHeader("Access-Control-Allow-Origin", "*");
        resp.setContentType("text/plain");

        if (!page.equals("/favicon.ico")) {
            logOutput.append("[" + new SimpleDateFormat("yyyy/MM/dd HH:mm:ss").format(new Date()) + " " + req.getRemoteAddr() + "] URL: " + page);
        }

        RequestContext context = new RequestContext(req, resp, page, pageLowerCase, output, logOutput);
        if (!dispatch(getRoutes, context)) {
            serveFile(context);
        }

        System.out.println(logOutput.toString());
        if (!output.toString().trim().isEmpty()) {
            resp.getWriter().println(output.toString());
        }
    }

    /*
    public void doTest() {
        String army = "T9A Beast Herds";
        String unitName = "Wildhorn Herd";
        String options = "Shield;";
        if (!army.isEmpty()) {
            String datafile = searchArmy(army).replace(".xml", "");
            XMLDatabase xml = getXMLdb(directory, datafile, true);
            xml.useGUI = false;
            String result = choosableOptions(xml, unitName, options, "25");
            xml = null;
            System.out.println(result);
        }
    }

    public static void main(String[] args) throws Exception {
        ACHttpServlet ac = new ACHttpServlet();
        ac.doTest();

    }
     */
}
