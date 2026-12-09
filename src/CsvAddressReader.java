import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/** Читает CSV с запятыми или точками с запятой и заголовками полей.
 * @author Вячеслав Тихонов, Иван Вислобоков
 */
public final class CsvAddressReader implements AddressReader {
    @Override
    public void read(Path path, Consumer<Building> consumer) throws IOException {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(AddressReader.openInput(path), StandardCharsets.UTF_8))) {
            String line;
            int lineNumber = 0;
            Map<String, Integer> columns = null;
            char delimiter = ',';
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (lineNumber == 1 && line.startsWith("\uFEFF")) line = line.substring(1);
                if (line.trim().isEmpty()) continue;
                if (columns == null) {
                    delimiter = detectDelimiter(line);
                    List<String> cells = parseLine(line, lineNumber, delimiter);
                    columns = mapColumns(cells);
                    continue;
                }
                List<String> cells = parseLine(line, lineNumber, delimiter);
                consumer.accept(makeBuilding(cells, columns, "строка " + lineNumber));
            }
            if (columns == null) throw new IOException("CSV-файл пуст или не содержит заголовков.");
        }
    }

    private static char detectDelimiter(String line) {
        int commas = 0;
        int semicolons = 0;
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                if (quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') i++;
                else quoted = !quoted;
            } else if (!quoted && ch == ',') commas++;
            else if (!quoted && ch == ';') semicolons++;
        }
        return semicolons > commas ? ';' : ',';
    }

    private static List<String> parseLine(String line, int lineNumber, char delimiter) throws IOException {
        List<String> cells = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                if (quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    cell.append('"');
                    i++;
                } else {
                    quoted = !quoted;
                }
            } else if (ch == delimiter && !quoted) {
                cells.add(cell.toString().trim());
                cell.setLength(0);
            } else {
                cell.append(ch);
            }
        }
        if (quoted) throw new IOException("Незакрытая кавычка в строке " + lineNumber + ".");
        cells.add(cell.toString().trim());
        return cells;
    }

    private static Map<String, Integer> mapColumns(List<String> headers) throws IOException {
        Map<String, Integer> columns = new HashMap<>();
        for (int i = 0; i < headers.size(); i++) {
            String key = fieldKey(headers.get(i));
            if (key != null) columns.put(key, i);
        }
        for (String required : new String[] {"city", "street", "house", "floors"}) {
            if (!columns.containsKey(required)) {
                throw new IOException("В CSV не найден обязательный столбец: " + required + ".");
            }
        }
        return columns;
    }

    static Building makeBuilding(List<String> cells, Map<String, Integer> columns, String location)
            throws IOException {
        String city = value(cells, columns.get("city"));
        String street = value(cells, columns.get("street"));
        String house = value(cells, columns.get("house"));
        String rawFloors = value(cells, columns.get("floors"));
        if (city.isEmpty() || street.isEmpty() || house.isEmpty() || rawFloors.isEmpty()) {
            throw new IOException("Не заполнено одно из полей (" + location + ").");
        }
        try {
            int floors = Integer.parseInt(rawFloors);
            if (floors < 1) throw new NumberFormatException();
            return new Building(city, street, house, floors);
        } catch (NumberFormatException ex) {
            throw new IOException("Этажность должна быть положительным целым числом (" + location + ").");
        }
    }

    private static String value(List<String> cells, int index) throws IOException {
        if (index >= cells.size()) throw new IOException("В строке меньше столбцов, чем в заголовке.");
        return cells.get(index).trim();
    }

    static String fieldKey(String name) {
        String normalized = name.toLowerCase(Locale.ROOT).replace("ё", "е").replaceAll("[^\\p{L}\\p{N}]", "");
        if (normalized.equals("city") || normalized.equals("город") || normalized.equals("town")) return "city";
        if (normalized.equals("street") || normalized.equals("улица")) return "street";
        if (normalized.equals("house") || normalized.equals("дом") || normalized.equals("номердома")) return "house";
        if (normalized.equals("floors") || normalized.equals("floor") || normalized.equals("этажность")
                || normalized.equals("этажей") || normalized.equals("количествоэтажей")) return "floors";
        return null;
    }
}
