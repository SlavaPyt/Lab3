import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

/** Запускает интерактивную консольную программу.
 * @author Вячеслав Тихонов, Иван Вислобоков
 */
public final class Main {
    public static void main(String[] args) {
        new CatalogApplication().run();
    }
}

/** Консольный сценарий загрузки файла и вывода статистики.
 * @author Вячеслав Тихонов, Иван Вислобоков
 */
final class CatalogApplication {

    void run() {
        System.out.println("Справочник городов: анализ CSV и XML");
        System.out.println("Введите путь к файлу или q для выхода.");
        try (Scanner scanner = new Scanner(System.in, "UTF-8")) {
            while (true) {
                System.out.print("\nПуть к файлу: ");
                if (!scanner.hasNextLine()) {
                    System.out.println("\nРабота завершена.");
                    return;
                }
                String entered = scanner.nextLine().trim();
                if (entered.equalsIgnoreCase("q") || entered.equalsIgnoreCase("exit")
                        || entered.equalsIgnoreCase("выход")) {
                    System.out.println("Работа завершена.");
                    return;
                }
                if (entered.isEmpty()) {
                    System.out.println("Введите путь к файлу или q для выхода.");
                    continue;
                }
                if (entered.length() >= 2 && ((entered.startsWith("\"") && entered.endsWith("\""))
                        || (entered.startsWith("'") && entered.endsWith("'")))) {
                    entered = entered.substring(1, entered.length() - 1);
                }
                processFile(entered);
            }
        }
    }

    private void processFile(String entered) {
        long started = System.nanoTime();
        try {
            Path path = Paths.get(entered).toAbsolutePath().normalize();
            StatisticsAnalyzer analyzer = new StatisticsAnalyzer();
            AddressReader.forPath(path).read(path, analyzer::accept);
            StatisticsAnalyzer.Result result = analyzer.result();
            showResult(result, (System.nanoTime() - started) / 1_000_000_000.0);
        } catch (IOException | IllegalArgumentException ex) {
            System.out.println("Ошибка обработки файла: " + ex.getMessage());
        } catch (Exception ex) {
            System.out.println("Не удалось обработать файл: " + ex.getMessage());
        }
    }

    private void showResult(StatisticsAnalyzer.Result result, double seconds) {
        System.out.println("\nЗаписей в файле: " + result.recordCount);
        System.out.println("Уникальных записей: " + result.uniqueCount);
        System.out.println("\nДублирующиеся записи:");
        if (result.duplicates.isEmpty()) {
            System.out.println("  Не найдены.");
        } else {
            for (StatisticsAnalyzer.Duplicate duplicate : result.duplicates) {
                Building b = duplicate.building;
                System.out.println("  " + b.getCity() + ", ул. " + b.getStreet() + ", д. " + b.getHouse()
                        + ", этажей: " + b.getFloors() + " — " + duplicate.count + " повторения");
            }
        }
        System.out.println("\nКоличество зданий по городам (повторы учтены один раз):");
        List<String> cities = new ArrayList<>(result.cityNames.keySet());
        cities.sort(Comparator.comparing(key -> result.cityNames.get(key).toLowerCase(Locale.ROOT)));
        for (String key : cities) {
            int[] counts = result.floorsByCity.get(key);
            System.out.println("  " + result.cityNames.get(key) + ": 1 этаж — " + counts[0]
                    + ", 2 — " + counts[1] + ", 3 — " + counts[2]
                    + ", 4 — " + counts[3] + ", 5 — " + counts[4]);
        }
        System.out.printf("\nВремя обработки файла: %.6f с%n", seconds);
    }
}
