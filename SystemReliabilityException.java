/**
 * Exception thrown when the system encounters consecutive failures 
 * and must enter SAFE MODE.
 */
public class SystemReliabilityException extends Exception {
    public SystemReliabilityException(String message) {
        super(message);
    }
}