package ru.passportpower.controller;

import java.util.NoSuchElementException;
import java.util.UUID;
import ru.passportpower.dao.DaoException;
import ru.passportpower.model.RuleQuery;
import ru.passportpower.model.SortField;
import ru.passportpower.model.VisaRule;
import ru.passportpower.model.VisaStatus;
import ru.passportpower.service.RuleService;

/** Связывает представление с сервисом и хранит состояние списка. */
public class RuleController {

    private final RuleService service;
    private final RulesView view;
    private RuleQuery query = RuleQuery.firstPage(25);
    private String mapPassport;

    public RuleController(RuleService service, RulesView view, String initialPassport) {
        this.service = service;
        this.view = view;
        this.mapPassport = initialPassport;
    }

    public RuleQuery query() {
        return query;
    }

    public void start() {
        refreshAll();
    }

    public void filter(String search, String passport, VisaStatus status) {
        apply(query.withFilter(search, passport, status));
    }

    public void sort(SortField field, boolean ascending) {
        apply(query.withSort(field, ascending));
    }

    public void goToPage(int page) {
        apply(query.withPage(page));
    }

    public void pageSize(int size) {
        apply(query.withPageSize(size));
    }

    public void mapPassport(String passport) {
        mapPassport = passport;
        guard(() -> view.showMap(mapPassport, service.rulesForPassport(mapPassport)));
    }

    /** Ошибки проверки пробрасываются в форму, чтобы она осталась открытой. */
    public void save(UUID id, VisaRule data) {
        if (id == null) {
            service.create(data);
        } else {
            service.update(id, data);
        }
        refreshAll();
    }

    public void deleteSelected() {
        view.selectedRule().ifPresentOrElse(rule -> {
            String message = "Удалить правило «" + service.countryName(rule.passport()) + " → "
                    + rule.name() + "»?";
            if (view.confirm(message)) {
                guard(() -> service.delete(rule.id()));
                refreshAll();
            }
        }, () -> view.showError("Сначала выберите запись в таблице"));
    }

    private void apply(RuleQuery next) {
        query = next;
        guard(this::refreshList);
    }

    private void refreshList() {
        var page = service.search(query);
        query = query.withPage(page.page());
        view.showPage(page);
    }

    private void refreshAll() {
        guard(() -> {
            refreshList();
            view.showMap(mapPassport, service.rulesForPassport(mapPassport));
            view.showRanking(service.ranking());
        });
    }

    private void guard(Runnable action) {
        try {
            action.run();
        } catch (DaoException | NoSuchElementException e) {
            view.showError(e.getMessage());
        }
    }
}
