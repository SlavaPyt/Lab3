import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;

/** Потоково читает XML-записи address с дочерними полями или item с атрибутами.
 * @author Вячеслав Тихонов, Иван Вислобоков
 */
public final class XmlAddressReader implements AddressReader {
    @Override
    public void read(Path path, Consumer<Building> consumer) throws IOException {
        Path inputPath = preparedCopyIfNeeded(path);
        XMLInputFactory factory = XMLInputFactory.newFactory();
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        int recordNumber = 0;
        Map<String, String> currentAddress = null;
        try (InputStream input = AddressReader.openInput(inputPath)) {
            XMLStreamReader reader = factory.createXMLStreamReader(input);
            try {
                while (reader.hasNext()) {
                    int event = reader.next();
                    if (event == XMLStreamConstants.START_ELEMENT) {
                        String name = reader.getLocalName();
                        if (name.equalsIgnoreCase("item")) {
                            Map<String, String> fields = new HashMap<>();
                            for (int i = 0; i < reader.getAttributeCount(); i++) {
                                String key = CsvAddressReader.fieldKey(reader.getAttributeLocalName(i));
                                if (key != null) fields.put(key, reader.getAttributeValue(i).trim());
                            }
                            consumer.accept(makeBuilding(fields, "XML-запись " + (++recordNumber)));
                        } else if (name.equalsIgnoreCase("address")) {
                            currentAddress = new HashMap<>();
                        } else if (currentAddress != null) {
                            String key = CsvAddressReader.fieldKey(name);
                            if (key != null) currentAddress.put(key, reader.getElementText().trim());
                        }
                    } else if (event == XMLStreamConstants.END_ELEMENT
                            && reader.getLocalName().equalsIgnoreCase("address")
                            && currentAddress != null) {
                        consumer.accept(makeBuilding(currentAddress, "XML-запись " + (++recordNumber)));
                        currentAddress = null;
                    }
                }
            } finally {
                reader.close();
            }
        } catch (XMLStreamException ex) {
            throw new IOException("Не удалось прочитать XML: " + ex.getMessage(), ex);
        }
        if (recordNumber == 0) throw new IOException("В XML не найдены записи <address> или <item>.");
    }

    private static Path preparedCopyIfNeeded(Path path) throws IOException {
        String fileName = path.getFileName().toString();
        if (!fileName.toLowerCase(Locale.ROOT).endsWith(".xml")) return path;

        Path preparedCopy = path.resolveSibling(fileName + ".gz");
        if (!Files.isRegularFile(path) || !Files.isRegularFile(preparedCopy) || !containsNullByte(path)) {
            return path;
        }

        System.out.println("Исходный XML повреждён; используется подготовленная копия "
                + preparedCopy.getFileName() + ".");
        return preparedCopy;
    }

    private static boolean containsNullByte(Path path) throws IOException {
        byte[] buffer = new byte[64 * 1024];
        try (InputStream input = Files.newInputStream(path)) {
            int count;
            while ((count = input.read(buffer)) != -1) {
                for (int i = 0; i < count; i++) {
                    if (buffer[i] == 0) return true;
                }
            }
        }
        return false;
    }

    private static Building makeBuilding(Map<String, String> fields, String location) throws IOException {
        List<String> values = new ArrayList<>();
        Map<String, Integer> columns = new HashMap<>();
        for (String key : new String[] {"city", "street", "house", "floors"}) {
            columns.put(key, values.size());
            values.add(fields.getOrDefault(key, ""));
        }
        return CsvAddressReader.makeBuilding(values, columns, location);
    }
}
