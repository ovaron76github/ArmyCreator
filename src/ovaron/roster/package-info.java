/**
 * Roster parsing, calculations, validation, formatting and export.
 *
 * <p>Implementations consume {@link ovaron.model.RosterData} and
 * {@link ovaron.model.XMLDatabase}; the same validation and cost logic is used
 * by both the desktop editor and the HTTP services. {@link
 * ovaron.roster.RosterCodec} reads and writes the line-based RST roster format,
 * while {@link ovaron.roster.HTMLRoster} produces browser and print HTML.
 * CreatorCloud parses generated HTML using fixed text markers for roster
 * points and validation results, so those markers are an external
 * compatibility contract.</p>
 *
 * <p>PDF export is implemented by {@link ovaron.roster.PDFRoster} and depends
 * on OpenHTMLtoPDF 1.0.10, PDFBox 2.0.28 and jsoup 1.16.1. The legacy
 * CreatorCloud entry point remains {@link ovaron.HTMLRoster} in the parent
 * package.</p>
 */
package ovaron.roster;
