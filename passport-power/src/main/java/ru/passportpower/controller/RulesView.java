package ru.passportpower.controller;

import java.util.List;
import java.util.Optional;
import ru.passportpower.model.PageResult;
import ru.passportpower.model.PassportRank;
import ru.passportpower.model.VisaRule;

/** Что контроллеру нужно от интерфейса (в тестах подменяется заглушкой). */
public interface RulesView {
    void showPage(PageResult<VisaRule> page);

    void showMap(String passport, List<VisaRule> rules);

    void showRanking(List<PassportRank> ranking);

    Optional<VisaRule> selectedRule();

    boolean confirm(String message);

    void showError(String message);
}
