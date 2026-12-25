package ru.passportpower.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import ru.passportpower.dao.CountryDao;
import ru.passportpower.dao.Database;
import ru.passportpower.dao.RuleDao;
import ru.passportpower.model.Country;
import ru.passportpower.model.VisaRule;
import ru.passportpower.model.VisaStatus;

/** Первичное заполнение базы из CSV «Passport,Destination,Requirement». */
public class DataSeeder {

    public static final String RESOURCE = "/data/passport-index-tidy-iso2.csv";

    private final Database db;
    private final Clock clock;

    public DataSeeder(Database db, Clock clock) {
        this.db = db;
        this.clock = clock;
    }

    /** Загружает встроенные данные только в новую базу: удалённые пользователем записи не возвращаются. */
    public int seedIfNew() {
        if (db.isSeeded()) {
            return 0;
        }
        try (InputStream in = DataSeeder.class.getResourceAsStream(RESOURCE)) {
            return seed(new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    int seed(BufferedReader csv) throws IOException {
        List<String[]> rows = new ArrayList<>();
        csv.readLine(); // заголовок
        for (String line = csv.readLine(); line != null; line = csv.readLine()) {
            String[] parts = line.split(",", -1);
            if (parts.length == 3 && !parts[0].equals(parts[1]) && !parts[2].trim().equals("-1")) {
                rows.add(parts);
            }
        }
        Set<String> codes = new LinkedHashSet<>();
        rows.forEach(r -> {
            codes.add(r[0]);
            codes.add(r[1]);
        });

        CountryDao countries = new CountryDao(db);
        RuleDao rules = new RuleDao(db);
        Instant now = clock.instant().truncatedTo(ChronoUnit.MILLIS);
        db.inTransaction(() -> {
            codes.forEach(code -> countries.insert(new Country(code, russianName(code))));
            for (String[] row : rows) {
                String value = row[2].trim();
                rules.insert(new VisaRule(UUID.randomUUID(), russianName(row[1]), "", row[0], row[1],
                        parseStatus(value), parseDays(value), now, now));
            }
            db.markSeeded();
        });
        return rows.size();
    }

    static String russianName(String code) {
        return new Locale("", code).getDisplayCountry(new Locale("ru"));
    }

    /** Число в источнике означает безвизовый въезд на указанное количество дней. */
    static VisaStatus parseStatus(String value) {
        if (value.matches("\\d+")) {
            return VisaStatus.VISA_FREE;
        }
        return switch (value) {
            case "visa free" -> VisaStatus.VISA_FREE;
            case "visa on arrival" -> VisaStatus.VISA_ON_ARRIVAL;
            case "eta" -> VisaStatus.ETA;
            case "e-visa" -> VisaStatus.E_VISA;
            case "visa required" -> VisaStatus.VISA_REQUIRED;
            case "no admission" -> VisaStatus.NO_ADMISSION;
            default -> throw new IllegalArgumentException("Неизвестное значение в CSV: " + value);
        };
    }

    static Integer parseDays(String value) {
        return value.matches("\\d+") ? Integer.valueOf(value) : null;
    }
}
