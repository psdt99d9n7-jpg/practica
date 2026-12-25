package ru.passportpower.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static ru.passportpower.TestData.draft;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.passportpower.TestData;
import ru.passportpower.dao.Database;
import ru.passportpower.model.PageResult;
import ru.passportpower.model.PassportRank;
import ru.passportpower.model.SortField;
import ru.passportpower.model.VisaRule;
import ru.passportpower.model.VisaStatus;
import ru.passportpower.service.RuleService;
import ru.passportpower.service.ValidationException;

class RuleControllerTest {

    private static final class FakeView implements RulesView {
        PageResult<VisaRule> page;
        List<VisaRule> map;
        List<PassportRank> ranking;
        VisaRule selected;
        boolean answer;
        final List<String> errors = new ArrayList<>();

        @Override
        public void showPage(PageResult<VisaRule> value) {
            page = value;
        }

        @Override
        public void showMap(String passport, List<VisaRule> rules) {
            map = rules;
        }

        @Override
        public void showRanking(List<PassportRank> value) {
            ranking = value;
        }

        @Override
        public Optional<VisaRule> selectedRule() {
            return Optional.ofNullable(selected);
        }

        @Override
        public boolean confirm(String message) {
            return answer;
        }

        @Override
        public void showError(String message) {
            errors.add(message);
        }
    }

    private Database db;
    private RuleService service;
    private final FakeView view = new FakeView();
    private RuleController controller;

    @BeforeEach
    void setUp() {
        db = TestData.database();
        service = TestData.service(db, new TestData.TestClock());
        controller = new RuleController(service, view, "RU");
        controller.start();
    }

    @AfterEach
    void tearDown() {
        db.close();
    }

    @Test
    void savingRefreshesEveryTab() {
        controller.save(null, draft("RU", "JP", "Япония", VisaStatus.ETA, null));
        assertEquals(1, view.page.total());
        assertEquals(1, view.map.size());
        assertEquals(1, view.ranking.get(0).score());

        controller.save(view.page.items().get(0).id(),
                draft("RU", "JP", "Япония", VisaStatus.VISA_REQUIRED, null));
        assertEquals(0, view.ranking.get(0).score());
        assertThrows(ValidationException.class,
                () -> controller.save(null, draft("RU", "JP", "Я", VisaStatus.ETA, null)));
    }

    @Test
    void deleteRequiresSelectionAndConfirmation() {
        controller.deleteSelected();
        assertEquals(1, view.errors.size());

        view.selected = service.create(draft("RU", "JP", "Япония", VisaStatus.ETA, null));
        view.answer = false;
        controller.deleteSelected();
        assertEquals(1, service.rulesForPassport("RU").size());

        view.answer = true;
        controller.deleteSelected();
        assertEquals(0, service.rulesForPassport("RU").size());

        controller.deleteSelected();
        assertEquals("Запись уже удалена", view.errors.get(1));
    }

    @Test
    void listStateIsKept() {
        service.create(draft("RU", "JP", "Япония", VisaStatus.ETA, null));
        service.create(draft("JP", "TR", "Турция", VisaStatus.ETA, null));
        controller.pageSize(1);
        controller.goToPage(1);
        assertEquals(1, view.page.page());
        controller.sort(SortField.NAME, false);
        assertEquals("Япония", view.page.items().get(0).name());
        controller.filter("тур", null, null);
        assertEquals(1, view.page.total());
        assertEquals(0, controller.query().page());
        controller.mapPassport("JP");
        assertEquals(1, view.map.size());
    }

    @Test
    void databaseErrorsAreShownToUser() {
        db.close();
        controller.goToPage(0);
        controller.mapPassport("JP");
        assertEquals(2, view.errors.size());
    }
}
