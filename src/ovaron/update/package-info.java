/**
 * Internet connectivity checks and update/datafile download support.
 *
 * <p>{@link ovaron.update.GetUpdates} presents update information to the
 * desktop UI, while {@link ovaron.update.CheckInetConnection} and
 * {@link ovaron.update.ACFileBuffer} support remote checks and downloads.
 * Downloaded army data is subsequently read by {@link ovaron.model.XMLDatabase}.
 * This package uses the JDK URL and connection APIs rather than a separate
 * networking library.</p>
 */
package ovaron.update;
