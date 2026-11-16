import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.Random;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

public class Play {
    private static final long TRIAL_NANOS = TimeUnit.SECONDS.toNanos(10);
    private static final String LICENSE_KEY = "JAVA-PLAY-2026";

    private static boolean licensed;
    private static long startedAt;
    private static volatile boolean inputClosed;

    public static boolean canPlay() {
        if (licensed) {
            return true;
        }
        return System.nanoTime() - startedAt < TRIAL_NANOS;
    }

    public static boolean checkLicense(String key) {
        return LICENSE_KEY.equals(key);
    }

    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== МИНИ-ИГРА: УСТНЫЙ СЧЁТ ===");
        System.out.println("Решай примеры: один правильный ответ = одно очко.");
        System.out.println("Пробный режим: 10 секунд, затем потребуется ключ.");
        System.out.println("Для выхода введи q, quit или выход.");
        System.out.println();

        BlockingQueue<String> input = new LinkedBlockingQueue<>();
        startInputReader(input);
        Random random = new Random();
        int first = random.nextInt(20) + 1;
        int second = random.nextInt(20) + 1;
        int score = 0;
        boolean waitingForLicense = false;

        startedAt = System.nanoTime();
        printQuestion(first, second);

        while (true) {
            if (!waitingForLicense && !canPlay()) {
                waitingForLicense = true;
                printLicenseRequest();
            }

            String line = input.poll(100, TimeUnit.MILLISECONDS);
            if (line == null) {
                if (inputClosed && input.isEmpty()) {
                    break;
                }
                continue;
            }

            line = line.trim();
            if (line.equalsIgnoreCase("q") || line.equalsIgnoreCase("quit")
                    || line.equalsIgnoreCase("выход")) {
                break;
            }

            if (!waitingForLicense && !canPlay()) {
                waitingForLicense = true;
                printLicenseRequest();
            }

            if (waitingForLicense) {
                if (checkLicense(line)) {
                    licensed = true;
                    waitingForLicense = false;
                    System.out.println("Ключ принят. Игра продолжается!");
                    printQuestion(first, second);
                } else {
                    System.out.println("Неверный ключ. Попробуй ещё раз или введи q.");
                    System.out.print("Ключ: ");
                    System.out.flush();
                }
                continue;
            }

            int answer;
            try {
                answer = Integer.parseInt(line);
            } catch (NumberFormatException exception) {
                System.out.println("Введи целое число или q для выхода.");
                printQuestion(first, second);
                continue;
            }

            if (answer == first + second) {
                score++;
                System.out.println("Верно! Очки: " + score);
            } else {
                System.out.println("Не угадал. Правильный ответ: " + (first + second)
                        + ". Очки: " + score);
            }

            first = random.nextInt(20) + 1;
            second = random.nextInt(20) + 1;
            printQuestion(first, second);
        }

        System.out.println("\nИгра окончена. Очки: " + score);
    }

    private static void printQuestion(int first, int second) {
        System.out.print(first + " + " + second + " = ");
        System.out.flush();
    }

    private static void printLicenseRequest() {
        System.out.println("\nПробные 10 секунд истекли. Игра приостановлена.");
        System.out.println("Введи лицензионный ключ или q для выхода.");
        System.out.print("Ключ: ");
        System.out.flush();
    }

    private static void startInputReader(BlockingQueue<String> input) {
        Thread reader = new Thread(() -> {
            try {
                BufferedReader console = new BufferedReader(new InputStreamReader(System.in));
                String line;
                while ((line = console.readLine()) != null) {
                    input.add(line);
                }
            } catch (IOException exception) {
                System.err.println("\nОшибка чтения ввода: " + exception.getMessage());
            } finally {
                inputClosed = true;
            }
        }, "console-input");
        reader.setDaemon(true);
        reader.start();
    }
}
