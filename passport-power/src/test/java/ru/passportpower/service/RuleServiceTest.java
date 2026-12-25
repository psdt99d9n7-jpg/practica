package ru.passportpower.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static ru.passportpower.TestData.draft;

import java.util.NoSuchElementException;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.passportpower.TestData;
import ru.passportpower.dao.Database;
import ru.passportpower.model.RuleQuery;
import ru.passportpower.model.VisaRule;
import ru.passportpower.model.VisaStatus;

class RuleServiceTest {
    private final TestData.TestClock clock = new TestData.TestClock();
    private Database db;
    private RuleService service;

    @BeforeEach
    void setUp() {
        db = TestData.database();
        service = TestData.service(db, clock);
    }

    @AfterEach
    void tearDown() {
        db.close();
    }

    @Test
    void createAssignsIdAndDatesAndTrims() {
        VisaRule created = service.create(
                VisaRule.draft("  Япония ", " заметка ", "RU", "JP", VisaStatus.E_VISA, 90));
        assertNotNull(created.id());
        assertEquals(clock.instant(), created.createdAt());
        assertEquals(clock.instant(), created.updatedAt());
        assertEquals("Япония", created.name());
        assertEquals("заметка", created.description());
        assertEquals(created, service.get(created.id()));
    }

    @Test
    void updateKeepsCreatedAtAndMovesUpdatedAt() {
        VisaRule created = service.create(draft("RU", "JP", "Япония", VisaStatus.E_VISA, null));
        clock.advanceSeconds(60);
        VisaRule updated = service.update(created.id(),
                draft("RU", "JP", "Япония", VisaStatus.VISA_FREE, 30));
        assertEquals(created.createdAt(), updated.createdAt());
        assertEquals(created.createdAt().plusSeconds(60), updated.updatedAt());
        assertEquals(VisaStatus.VISA_FREE, service.get(created.id()).status());
        assertEquals(30, service.get(created.id()).maxDays());
    }

    @Test
    void deleteRemovesRecordOnce() {
        VisaRule created = service.create(draft("RU", "JP", "Япония", VisaStatus.ETA, null));
        service.delete(created.id());
        assertThrows(NoSuchElementException.class, () -> service.get(created.id()));
        assertThrows(NoSuchElementException.class, () -> service.delete(created.id()));
    }

    @Test
    void duplicatePairIsRejectedButSameRecordCanBeSaved() {
        VisaRule first = service.create(draft("RU", "JP", "Япония", VisaStatus.ETA, null));
        VisaRule second = service.create(draft("RU", "TR", "Турция", VisaStatus.ETA, null));
        assertThrows(ValidationException.class,
                () -> service.create(draft("RU", "JP", "Япония", VisaStatus.ETA, null)));
        assertThrows(ValidationException.class,
                () -> service.update(second.id(), draft("RU", "JP", "Япония", VisaStatus.ETA, null)));
        service.update(first.id(), draft("RU", "JP", "Япония", VisaStatus.E_VISA, null));
    }

    @Test
    void invalidDataIsNotSaved() {
        ValidationException e = assertThrows(ValidationException.class,
                () -> service.create(draft("RU", "RU", "ab", null, 5)));
        assertEquals(3, e.errors().size());
        assertEquals(0, service.search(RuleQuery.firstPage(10)).total());
        assertThrows(NoSuchElementException.class,
                () -> service.update(UUID.randomUUID(), draft("RU", "JP", "Япония", VisaStatus.ETA, null)));
    }

    @Test
    void countriesAreSortedAndResolved() {
        assertEquals("Венгрия", service.countries().get(0).name());
        assertEquals("Япония", service.countryName("JP"));
        assertEquals("ZZ", service.countryName("ZZ"));
        assertTrue(service.ranking().size() == 4);
    }
}
