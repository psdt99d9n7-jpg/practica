package ru.passportpower.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static ru.passportpower.TestData.draft;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import ru.passportpower.TestData;
import ru.passportpower.model.PageResult;
import ru.passportpower.model.PassportRank;
import ru.passportpower.model.RuleQuery;
import ru.passportpower.model.SortField;
import ru.passportpower.model.VisaRule;
import ru.passportpower.model.VisaStatus;
import ru.passportpower.service.RuleService;

class RuleDaoTest {
    private Database db;
    private RuleDao dao;
    private RuleService service;

    @BeforeEach
    void setUp() {
        db = TestData.database();
        dao = new RuleDao(db);
        service = TestData.service(db, new TestData.TestClock());
        service.create(draft("RU", "JP", "Япония", VisaStatus.E_VISA, null));
        service.create(draft("RU", "TR", "Турция", VisaStatus.VISA_FREE, 60));
        service.create(draft("RU", "HU", "Венгрия", VisaStatus.VISA_REQUIRED, null));
        service.create(draft("JP", "TR", "Турция 100%", VisaStatus.VISA_FREE, 90));
        service.create(draft("JP", "HU", "Венгрия", VisaStatus.ETA, null));
    }

    @AfterEach
    void tearDown() {
        db.close();
    }

    private static List<String> names(PageResult<VisaRule> page) {
        return page.items().stream().map(VisaRule::name).toList();
    }

    @Test
    void paginationClampsPageNumber() {
        PageResult<VisaRule> page = dao.search(RuleQuery.firstPage(2).withPage(99));
        assertEquals(5, page.total());
        assertEquals(3, page.pageCount());
        assertEquals(2, page.page());
        assertEquals(1, page.items().size());
    }

    @Test
    void searchIgnoresCaseAndTreatsWildcardsLiterally() {
        RuleQuery base = RuleQuery.firstPage(10);
        assertEquals(2, dao.search(base.withFilter("  ТУРЦ ", null, null)).total());
        assertEquals(1, dao.search(base.withFilter("100%", null, null)).total());
        assertEquals(0, dao.search(base.withFilter("_", null, null)).total());
        assertEquals(0, dao.search(base.withFilter("' OR 1=1 --", null, null)).total());
    }

    @Test
    void filtersCombine() {
        RuleQuery base = RuleQuery.firstPage(10);
        assertEquals(3, dao.search(base.withFilter("", "RU", null)).total());
        assertEquals(2, dao.search(base.withFilter("", null, VisaStatus.VISA_FREE)).total());
        assertEquals(List.of("Турция"),
                names(dao.search(base.withFilter("тур", "RU", VisaStatus.VISA_FREE))));
    }

    @Test
    void sortsInBothDirections() {
        RuleQuery byName = RuleQuery.firstPage(10).withFilter("", "RU", null);
        assertEquals(List.of("Венгрия", "Турция", "Япония"), names(dao.search(byName)));
        assertEquals(List.of("Япония", "Турция", "Венгрия"),
                names(dao.search(byName.withSort(SortField.NAME, false))));
    }

    @ParameterizedTest
    @EnumSource(SortField.class)
    void everySortFieldWorks(SortField field) {
        assertEquals(5, dao.search(RuleQuery.firstPage(10).withSort(field, true)).items().size());
    }

    @Test
    void rankingCountsAccessWithoutPriorVisa() {
        List<PassportRank> ranking = dao.ranking();
        assertEquals("JP", ranking.get(0).passport().code());
        assertEquals(2, ranking.get(0).score());
        assertEquals(1, ranking.get(0).place());
        assertEquals(1, ranking.get(1).score());
        assertEquals(2, ranking.get(1).place());
        assertEquals(3, ranking.get(2).place());
        assertEquals(3, ranking.get(3).place());
    }

    @Test
    void findsByPassportAndPair() {
        assertEquals(3, dao.findByPassport("RU").size());
        assertEquals("Япония", dao.findByPair("RU", "JP").orElseThrow().name());
        assertFalse(dao.findByPair("TR", "JP").isPresent());
        assertFalse(dao.findById(UUID.randomUUID()).isPresent());
        assertFalse(dao.delete(UUID.randomUUID()));
    }

    @Test
    void databaseConstraintsProtectData() {
        VisaRule existing = dao.findByPair("RU", "JP").orElseThrow();
        VisaRule duplicate = new VisaRule(UUID.randomUUID(), existing.name(), "", "RU", "JP",
                existing.status(), null, existing.createdAt(), existing.updatedAt());
        assertThrows(DaoException.class, () -> dao.insert(duplicate));
        assertThrows(IllegalArgumentException.class, () -> RuleQuery.firstPage(0));
    }

    @Test
    void closedDatabaseReportsDaoException() {
        VisaRule existing = dao.findByPair("RU", "JP").orElseThrow();
        CountryDao countries = new CountryDao(db);
        db.close();
        assertThrows(DaoException.class, () -> dao.search(RuleQuery.firstPage(1)));
        assertThrows(DaoException.class, dao::ranking);
        assertThrows(DaoException.class, () -> dao.update(existing));
        assertThrows(DaoException.class, () -> dao.delete(existing.id()));
        assertThrows(DaoException.class, () -> dao.findByPassport("RU"));
        assertThrows(DaoException.class, countries::findAll);
        assertThrows(DaoException.class, db::isSeeded);
    }
}
