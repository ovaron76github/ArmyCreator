/**
 * CreatorCloud dialogs, credential handling and HTTP upload support.
 *
 * <p>The upload, roster-list, comments, deletion and mail actions call the
 * CreatorCloud {@code ac_*.php} endpoints using the request fields and response
 * formats expected by existing ArmyCreator installations. These endpoints
 * form an integration contract; changes to their names, fields or payloads can
 * break the desktop application even when the Java code still compiles.
 * User-interface forms are maintained alongside their implementation
 * classes.</p>
 *
 * <p>This package depends on the desktop UI and shared path helpers in
 * {@link ovaron.ui} and {@link ovaron.util}. Multipart HTTP transport uses
 * {@link ovaron.cloud.MultipartUtility} and the JDK networking APIs.</p>
 */
package ovaron.cloud;
