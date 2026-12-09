import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;
import java.util.zip.GZIPInputStream;

/** Общий контракт потокового чтения записей из файлов справочника.
 * @author Вячеслав Тихонов, Иван Вислобоков
 */
public interface AddressReader {
    void read(Path path, Consumer<Building> consumer) throws IOException;

    static AddressReader forPath(Path path) {
        String name = path.getFileName().toString().toLowerCase();
        if (name.endsWith(".csv") || name.endsWith(".csv.gz")) return new CsvAddressReader();
        if (name.endsWith(".xml") || name.endsWith(".xml.gz")) return new XmlAddressReader();
        throw new IllegalArgumentException("Поддерживаются файлы .csv, .xml, .csv.gz и .xml.gz.");
    }

    static InputStream openInput(Path path) throws IOException {
        InputStream input = Files.newInputStream(path);
        if (path.getFileName().toString().toLowerCase().endsWith(".gz")) {
            return new GZIPInputStream(input);
        }
        return input;
    }
}
