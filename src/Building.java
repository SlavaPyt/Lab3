import java.util.Locale;
import java.util.Objects;

/** Одна запись справочника: город, улица, номер дома и этажность.
 * @author Вячеслав Тихонов, Иван Вислобоков
 */
public final class Building {
    private final String city;
    private final String street;
    private final String house;
    private final int floors;

    public Building(String city, String street, String house, int floors) {
        this.city = city.trim();
        this.street = street.trim();
        this.house = house.trim();
        this.floors = floors;
    }

    public String getCity() { return city; }
    public String getStreet() { return street; }
    public String getHouse() { return house; }
    public int getFloors() { return floors; }

    String duplicateKey() {
        return normalize(city) + "|" + normalize(street) + "|" + normalize(house) + "|" + floors;
    }

    static String normalize(String value) {
        return value.trim().toLowerCase(Locale.ROOT);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof Building)) return false;
        Building that = (Building) other;
        return floors == that.floors
                && normalize(city).equals(normalize(that.city))
                && normalize(street).equals(normalize(that.street))
                && normalize(house).equals(normalize(that.house));
    }

    @Override
    public int hashCode() {
        return Objects.hash(normalize(city), normalize(street), normalize(house), floors);
    }
}
