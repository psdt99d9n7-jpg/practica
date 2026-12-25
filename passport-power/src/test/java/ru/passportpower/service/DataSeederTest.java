package ru.passportpower.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.StringReader;
import java.nio.file.Path;
import java.time.Clock;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.passportpower.dao.CountryDao;
import ru.passportpower.dao.Database;
import ru.passportpower.dao.RuleDao;
import ru.passportpower.model.RuleQuery;
import ru.passportpower.model.VisaStatus;

class DataSeederTest {

    @Test
    void parsesAllValueKinds() {
        assertEquals(VisaStatus.VISA_FREE, DataSeeder.parseStatus("90"));
        assertEquals(VisaStatus.VISA_FREE, DataSeeder.parseStatus("visa free"));
        assertEquals(VisaStatus.VISA_ON_ARRIVAL, DataSeeder.parseStatus("visa on arrival"));
        assertEquals(VisaStatus.ETA, DataSeeder.parseStatus("eta"));
        assertEquals(VisaStatus.E_VISA, DataSeeder.parseStatus("e-visa"));
        assertEquals(VisaStatus.VISA_REQUIRED, DataSeeder.parseStatus("visa required"));
        assertEquals(VisaStatus.NO_ADMISSION, DataSeeder.parseStatus("no admission"));
        assertThrows(IllegalArgumentException.class, () -> DataSeeder.parseStatus("?"));
        assertEquals(90, DataSeeder.parseDays("90"));
        assertNull(DataSeeder.parseDays("eta"));
    }

    @Test
    void bundledDataLoadsOnceAndSurvivesRestart(@TempDir Path dir) {
        Path file = dir.resolve("sub/test.db");
        int loaded;
        try (Database db = Database.open(file)) {
            DataSeeder seeder = new DataSeeder(db, Clock.systemUTC());
            loaded = seeder.seedIfNew();
            assertEquals(199 * 198, loaded);
            assertEquals(0, seeder.seedIfNew());
            RuleService service = new RuleService(new RuleDao(db), new CountryDao(db), Clock.systemUTC());
            assertEquals(199, service.countries().size());
            // все названия из встроенных данных должны проходить проверку 3–50 символов
            service.countries().forEach(c -> assertTrue(
                    c.name().length() >= RuleValidator.NAME_MIN && c.name().length() <= RuleValidator.NAME_MAX,
                    c.name()));
            service.delete(service.search(RuleQuery.firstPage(1)).items().get(0).id());
        }
        try (Database db = Database.open(file)) {
            assertEquals(0, new DataSeeder(db, Clock.systemUTC()).seedIfNew());
            assertEquals(loaded - 1, new RuleDao(db).search(RuleQuery.firstPage(1)).total());
        }
    }

    @Test
    void brokenDataRollsBack() {
        try (Database db = Database.inMemory()) {
            DataSeeder seeder = new DataSeeder(db, Clock.systemUTC());
            String csv = "Passport,Destination,Requirement\nRU,JP,eta\nRU,TR,wrong\n";
            assertThrows(IllegalArgumentException.class,
                    () -> seeder.seed(new BufferedReader(new StringReader(csv))));
            assertEquals(0, new CountryDao(db).findAll().size());
            assertEquals(false, db.isSeeded());
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }
}
