package cc.noriac.check;

/**
 * Contract for an independently implemented detection module.
 * Implementations must run on the server thread unless explicitly documented otherwise.
 */
public interface Check {
    String getName();
    String getCategory();
    boolean isEnabled();
}
