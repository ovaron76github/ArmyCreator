/**
 * Rule evaluation shared by roster validation and server-side live checks.
 *
 * <p>Rule definitions originate in army XML data and are represented by
 * {@link ovaron.model.Rule}. {@link ovaron.rules.LiveCheckRules} interprets
 * these definitions for the live validation services; changing rule
 * semantics can therefore affect both the desktop roster checks and existing
 * HTTP API responses.</p>
 */
package ovaron.rules;

import ovaron.model.Rule;
