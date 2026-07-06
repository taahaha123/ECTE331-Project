import java.io.IOException;

/**
 * Exception thrown when a sensor experiences a hardware or read failure.
 */
public class SensorReadException extends IOException {
    public SensorReadException(String message) {
        super(message);
    }
}