import java.util.concurrent.Semaphore;

// Dedicated Utility Class as requested in Part (c)
class MathUtils {
    // Computes the sum using a loop
    public static int sum(int n) {
        int total = 0;
        for (int i = 0; i <= n; i++) {
            total += i;
        }
        return total;
    }
}

public class ThreadSynchronizationApp {

    // Shared integer variables
    private static int A1, A2, A3;
    private static int B1, B2, B3;

    // Synchronization Semaphores initialized to 0 permits
    private static Semaphore semA1toB2 = new Semaphore(0);
    private static Semaphore semB2toA2 = new Semaphore(0);
    private static Semaphore semA2toB3 = new Semaphore(0);
    private static Semaphore semB3toA3 = new Semaphore(0);

    public static void main(String[] args) throws InterruptedException {
        // High number of iterations to verify thread-safety and correctness (Part d)
        int totalIterations = 1000;
        System.out.println("Starting verification for " + totalIterations + " iterations...\n");

        boolean allPassed = true;

        for (int iteration = 1; iteration <= totalIterations; iteration++) {
            // Reset shared variables and semaphores for each iteration run
            A1 = A2 = A3 = B1 = B2 = B3 = 0;
            semA1toB2 = new Semaphore(0);
            semB2toA2 = new Semaphore(0);
            semA2toB3 = new Semaphore(0);
            semB3toA3 = new Semaphore(0);

            // Define Thread A Synchronization flow
            Thread threadA = new Thread(() -> {
                try {
                    // FuncA1
                    A1 = MathUtils.sum(500);
                    semA1toB2.release(); // Signal Thread B that A1 is ready

                    // FuncA2
                    semB2toA2.acquire(); // Wait for Thread B's B2
                    A2 = B2 + MathUtils.sum(300);
                    semA2toB3.release(); // Signal Thread B that A2 is ready

                    // FuncA3
                    semB3toA3.acquire(); // Wait for Thread B's B3
                    A3 = B3 + MathUtils.sum(400);

                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });

            // Define Thread B Synchronization Flow
            Thread threadB = new Thread(() -> {
                try {
                    // FuncB1 runs independently or sequentially before B2
                    B1 = MathUtils.sum(250);

                    // FuncB2
                    semA1toB2.acquire(); // Wait for Thread A's A1
                    B2 = A1 + MathUtils.sum(200);
                    semB2toA2.release(); // Signal Thread A that B2 is ready

                    // FuncB3
                    semA2toB3.acquire(); // Wait for Thread A's A2
                    B3 = A2 + MathUtils.sum(400);
                    semB3toA3.release(); // Signal Thread A that B3 is ready

                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });

            // Start both threads executing concurrently
            threadA.start();
            threadB.start();

            // Wait for both threads to finish the current iteration cycle
            threadA.join();
            threadB.join();

            // Verify outputs match the calculated mathematical values
            boolean isCorrect = (A1 == 125250 && B1 == 31375 && B2 == 145350 &&
                    A2 == 190500 && B3 == 270700 && A3 == 350900);

            if (!isCorrect) {
                allPassed = false;
                System.out.printf("Iteration %d FAILED! Current Values -> A3: %d, B3: %d%n", iteration, A3, B3);
                break;
            }
        }

        if (allPassed) {
            System.out.println("=================================================");
            System.out.println(" SUCCESS: All 1,000 iterations passed perfectly!");
            System.out.println("=================================================");
            System.out.println("Final state validation checks:");
            System.out.println("FuncA1 (A1) Target: 125250 | Actual: " + A1);
            System.out.println("FuncB1 (B1) Target: 31375  | Actual: " + B1);
            System.out.println("FuncB2 (B2) Target: 145350 | Actual: " + B2);
            System.out.println("FuncA2 (A2) Target: 190500 | Actual: " + A2);
            System.out.println("FuncB3 (B3) Target: 270700 | Actual: " + B3);
            System.out.println("FuncA3 (A3) Target: 350900 | Actual: " + A3);
        }
    }
}