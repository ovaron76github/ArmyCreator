package ovaron.rules;

import ovaron.roster.RosterChecks;
import ovaron.model.Rule;
import ovaron.model.XMLDatabase;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Prepares and evaluates the rule groups used during interactive option
 * selection.
 *
 * <p>Rules are loaded from {@link ovaron.model.XMLDatabase} and represented
 * by {@link ovaron.model.Rule}. This evaluator is shared by the desktop
 * option dialog and server-side live checks, so rule behavior is part of the
 * existing HTTP API contract.</p>
 */
public class LiveCheckRules {

    public List<Rule> rulesOptionNameUnit;
    public List<Rule> rulesOptionTypeUnit;
    public List<Rule> rulesOptionGroupUnit;
    public List<Rule> rulesUnitUnit;
    public List<Rule> rules;
    private final Map<String, String> optionGroups;
    private final Map<List<Rule>, Map<String, List<Rule>>> summarizedRulesByRuleSet = new IdentityHashMap<>();

    /**
     * Loads the XML rule definitions, separates unit-scoped rules by selector type, and precomputes the option-group lookup used by live validation.
     * @param xml the loaded army datafile and its schema-backed metadata
     */
    public LiveCheckRules(XMLDatabase xml) {
        rules = xml.getRulesAll();
        rulesOptionNameUnit = new ArrayList<>();
        rulesOptionTypeUnit = new ArrayList<>();
        rulesOptionGroupUnit = new ArrayList<>();
        rulesUnitUnit = new ArrayList<>();
        for (Rule rule : rules) {
            String type = rule.type.toLowerCase();
            if (!rule.scope.toLowerCase().equals("unit")) {
                continue;
            }
            switch (type) {
                case "option name":
                    rulesOptionNameUnit.add(rule);
                    break;
                case "option type":
                    rulesOptionTypeUnit.add(rule);
                    break;
                case "option group":
                    rulesOptionGroupUnit.add(rule);
                    break;
                case "unit":
                    rulesUnitUnit.add(rule);
                    break;
            }
        }
        optionGroups = Collections.unmodifiableMap(RosterChecks.getOptionGroupItems(rules));
    }

    /**
     * Returns the immutable mapping from option names to their declared option-group names.
     * @return the immutable mapping from option names to their declared option-group names.
     */
    public Map<String, String> getOptionGroups() {
        return optionGroups;
    }

    /**
     * Returns the cached, immutable rules applicable to one unit for the supplied rule set; summaries are keyed by rule-set identity and unit name.
     * @param ruleSet the rule set
     * @param unitName the XML-defined unit name
     * @return the cached, immutable rules applicable to one unit for the supplied rule set; summaries are keyed by rule-set identity and unit name.
     */
    public synchronized List<Rule> getSummarizedRulesForUnit(List<Rule> ruleSet, String unitName) {
        Map<String, List<Rule>> summariesByUnit = summarizedRulesByRuleSet.computeIfAbsent(
                ruleSet, key -> new HashMap<>());
        List<Rule> summary = summariesByUnit.get(unitName);
        if (summary == null) {
            summary = Collections.unmodifiableList(
                    new ArrayList<>(RosterChecks.summarizeRulesForUnit(ruleSet, unitName)));
            summariesByUnit.put(unitName, summary);
        }
        return summary;
    }
}
