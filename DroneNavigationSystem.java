import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Random;

/**
 * Simulates a Fault-Tolerant Autonomous Drone Navigation System using
 * Triple Modular Redundancy (TMR) and reliability monitoring.
 */
public class DroneNavigationSystem {

    private static final String LOG_FILE_PREFIX = "log_";
    private static String logFileName;
    private static final Random random = new Random();

    // System state tracking
    private static int previousValidAltitude = 100; // Starting baseline altitude
    private static int consecutiveFailures = 0;

    public static void main(String[] args) {
        // Dynamically generate log file name with a random suffix as permitted
        logFileName = LOG_FILE_PREFIX + random.nextInt(1000) + ".txt";

        System.out.println(" Drone Navigation System Initialized ");
        System.out.println("Logging events to: " + logFileName + "\n");
        logEvent("System initialized. Baseline altitude: " + previousValidAltitude, "");

        try {
            // Simulation loop running for multiple iterations to test use cases
            for (int iteration = 1; iteration <= 20; iteration++) {
                System.out.println(" Iteration " + iteration);
                processNavigationStep();
                System.out.println();

                // Small delay to simulate real-time processing interval
                Thread.sleep(500);
            }
        } catch (SystemReliabilityException e) {
            System.out.println("\nCRITICAL: " + e.getMessage());
            System.out.println("STATUS: [SAFE MODE] Activated. Execution stopped.");
        } catch (InterruptedException e) {
            System.out.println("Simulation interrupted.");
        }
    }

    /**
     * Executes a single navigation cycle: reads 3 sensors, processes voting logic,
     * monitors reliability rules, and handles logging.
     * * @throws SystemReliabilityException if two consecutive failures occur.
     */
    private static void processNavigationStep() throws SystemReliabilityException {
        int baseline = 100; // Expected ideal reading baseline

        Integer[] readings = new Integer[3];
        String[] sensorIds = {"Sensor A", "Sensor B", "Sensor C"};
        boolean[] isValid = new boolean[3];
        int validCount = 0;

        // 1. Gather Sensor Readings & Handle SensorReadExceptions
        for (int i = 0; i < 3; i++) {
            try {
                readings[i] = readSensor(sensorIds[i], baseline);

                // 3. Corrupted Data Check
                if (readings[i] < 0 || readings[i] > 200) {
                    isValid[i] = false;
                    System.out.println(sensorIds[i] + ": Corrupted Reading (" + readings[i] + ")");
                    logEvent("Corrupted reading detected: " + readings[i], sensorIds[i]);
                } else {
                    isValid[i] = true;
                    validCount++;
                    System.out.println(sensorIds[i] + ": " + readings[i] + " m");
                }
            } catch (SensorReadException e) {
                readings[i] = null;
                isValid[i] = false;
                System.out.println(sensorIds[i] + ": FAILURE - " + e.getMessage());
                logEvent("Sensor failure: " + e.getMessage(), sensorIds[i]);
            }
        }

        // 6. Reliability Check: Rule A (Fewer than 2 valid sensor readings)
        if (validCount < 2) {
            System.out.println("Reliability Status: FAILURE (Fewer than 2 valid readings)");
            handleFailure("Fewer than 2 valid sensors available");
            return;
        }

        // 5. Majority Voting Rule Evaluation
        Integer chosenAltitude = null;
        boolean majorityFound = false;
        String outliers = "";

        // Collect valid indices
        int idx1 = -1, idx2 = -1, idx3 = -1;
        for (int i = 0; i < 3; i++) {
            if (isValid[i]) {
                if (idx1 == -1) idx1 = i;
                else if (idx2 == -1) idx2 = i;
                else idx3 = i;
            }
        }

        // Evaluate matches based on how many sensors are valid (we know validCount >= 2)
        if (validCount == 3) {
            if (readings[idx1].equals(readings[idx2])) {
                chosenAltitude = readings[idx1];
                majorityFound = true;
                if (!readings[idx1].equals(readings[idx3])) outliers = sensorIds[idx3];
            } else if (readings[idx1].equals(readings[idx3])) {
                chosenAltitude = readings[idx1];
                majorityFound = true;
                outliers = sensorIds[idx2];
            } else if (readings[idx2].equals(readings[idx3])) {
                chosenAltitude = readings[idx2];
                majorityFound = true;
                outliers = sensorIds[idx1];
            }
        } else if (validCount == 2) {
            // If only 2 are valid, they must match each other to establish a majority
            if (readings[idx1].equals(readings[idx2])) {
                chosenAltitude = readings[idx1];
                majorityFound = true;
                // The invalid/failed third sensor is inherently the outlier
                int missingIdx = 3 - idx1 - idx2;
                outliers = sensorIds[missingIdx];
            }
        }

        // Process outcomes based on voting decisions
        if (majorityFound) {
            previousValidAltitude = chosenAltitude;
            consecutiveFailures = 0; // Reset failure counter on success

            System.out.println("Voting Decision: Majority found -> " + chosenAltitude + " m");
            System.out.println("Reliability Status: OK");

            String logMsg = "Majority decision: Final altitude set to " + chosenAltitude + " m";
            if (!outliers.isEmpty()) {
                System.out.println("Outlier Detected: " + outliers);
                logEvent(logMsg + " | Outlier detected", outliers);
            } else {
                logEvent(logMsg, "None");
            }
        } else {
            // 6. Reliability Check: Rule B (No majority found among valid readings)
            System.out.println("Voting Decision: All sensor outputs differ. Falling back to: " + previousValidAltitude + " m");
            System.out.println("Reliability Status: FAILURE (No majority found)");

            logEvent("Fallback decision: No majority found. Used previous altitude: " + previousValidAltitude + " m", "All Sensors");
            handleFailure("No majority found among sensor readings");
        }
    }

    /**
     * Simulates a hardware sensor generation according to the random distribution rules.
     * * @param sensorId Name of the sensor generating the data.
     * @param baselineValue The ideal midpoint/expected value.
     * @return An integer representing the sensor output.
     * @throws SensorReadException if the randomized outcome triggers a failure mode.
     */
    private static int readSensor(String sensorId, int baselineValue) throws SensorReadException {
        int chance = random.nextInt(100); // 0 to 99 inclusive

        // 2. Fault Simulation Rules
        if (chance < 15) {
            throw new SensorReadException(sensorId + " hardware communication timed out.");
        } else if (chance < 30) {
            // Generate corrupted reading outside [0:200]
            return random.nextBoolean() ? -50 - random.nextInt(50) : 251 + random.nextInt(50);
        } else {
            // Generate valid reading inside [0:200]
            // Standard variance of up to +/- 5 meters around baseline for realism
            int variance = random.nextInt(11) - 5;
            int reading = baselineValue + variance;
            return Math.max(0, Math.min(200, reading));
        }
    }

    /**
     * Tracks failures and safely enters SAFE MODE if two consecutive failures happen.
     */
    private static void handleFailure(String reason) throws SystemReliabilityException {
        consecutiveFailures++;
        if (consecutiveFailures >= 2) {
            logEvent("SAFE MODE ACTIVATED: " + reason, "SYSTEM");
            throw new SystemReliabilityException("System entered SAFE MODE due to 2 consecutive failures: " + reason);
        }
    }

    /**
     * Appends a formatted log message prefixed with timestamps to the file.
     */
    private static void logEvent(String message, String outlierIds) {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        String formattedLog = String.format("[%s] [Outliers: %s] %s", timestamp, outlierIds.isEmpty() ? "None" : outlierIds, message);

        try (FileWriter fw = new FileWriter(logFileName, true);
             PrintWriter pw = new PrintWriter(fw)) {
            pw.println(formattedLog);
        } catch (IOException e) {
            System.err.println("Failed to write to log file: " + e.getMessage());
        }
    }
}