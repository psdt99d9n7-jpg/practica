package ru.passportpower;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import ru.passportpower.dao.CountryDao;
import ru.passportpower.dao.Database;
import ru.passportpower.dao.RuleDao;
import ru.passportpower.model.Country;
import ru.passportpower.model.VisaRule;
import ru.passportpower.model.VisaStatus;
import ru.passportpower.service.RuleService;

/** База в памяти с тремя странами и управляемые часы. */
public final class TestData {

    public static final class TestClock extends Clock {
        private Instant now = Instant.parse("2026-01-01T10:00:00Z");

        public void advanceSeconds(long seconds) {
            now = now.plusSeconds(seconds);
        }

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }

    private TestData() {
    }

    public static Database database() {
        Database db = Database.inMemory();
        CountryDao countries = new CountryDao(db);
        List.of(new Country("RU", "Россия"), new Country("JP", "Япония"),
                new Country("TR", "Турция"), new Country("HU", "Венгрия")).forEach(countries::insert);
        return db;
    }

    public static RuleService service(Database db, Clock clock) {
        return new RuleService(new RuleDao(db), new CountryDao(db), clock);
    }

    public static VisaRule draft(String passport, String destination, String name,
                                 VisaStatus status, Integer days) {
        return VisaRule.draft(name, "", passport, destination, status, days);
    }
}
