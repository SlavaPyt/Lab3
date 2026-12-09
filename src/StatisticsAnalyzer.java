import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Потоково считает повторы и этажность уникальных зданий по городам.
 * @author Вячеслав Тихонов, Иван Вислобоков
 */
public final class StatisticsAnalyzer {
    private final Map<String, Frequency> frequencies = new LinkedHashMap<>();
    private final Map<String, int[]> floorsByCity = new HashMap<>();
    private final Map<String, String> cityNames = new HashMap<>();
    private int recordCount;

    /** Принимает очередную запись, не сохраняя весь файл в памяти. */
    public void accept(Building building) {
        recordCount++;
        String key = building.duplicateKey();
        Frequency frequency = frequencies.get(key);
        if (frequency == null) {
            frequencies.put(key, new Frequency(building));
            String cityKey = Building.normalize(building.getCity());
            cityNames.putIfAbsent(cityKey, building.getCity());
            int[] counts = floorsByCity.computeIfAbsent(cityKey, unused -> new int[5]);
            if (building.getFloors() >= 1 && building.getFloors() <= 5) {
                counts[building.getFloors() - 1]++;
            }
        } else {
            frequency.count++;
        }
    }

    public Result result() {
        List<Duplicate> duplicates = new ArrayList<>();
        for (Frequency frequency : frequencies.values()) {
            if (frequency.count > 1) duplicates.add(new Duplicate(frequency.building, frequency.count));
        }
        return new Result(recordCount, frequencies.size(), duplicates, cityNames, floorsByCity);
    }

    private static final class Frequency {
        private final Building building;
        private int count = 1;

        private Frequency(Building building) {
            this.building = building;
        }
    }

    public static final class Duplicate {
        public final Building building;
        public final int count;

        Duplicate(Building building, int count) {
            this.building = building;
            this.count = count;
        }
    }

    public static final class Result {
        public final int recordCount;
        public final int uniqueCount;
        public final List<Duplicate> duplicates;
        public final Map<String, String> cityNames;
        public final Map<String, int[]> floorsByCity;

        Result(int recordCount, int uniqueCount, List<Duplicate> duplicates,
               Map<String, String> cityNames, Map<String, int[]> floorsByCity) {
            this.recordCount = recordCount;
            this.uniqueCount = uniqueCount;
            this.duplicates = duplicates;
            this.cityNames = cityNames;
            this.floorsByCity = floorsByCity;
        }
    }
}
