package ru.passportpower.service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import ru.passportpower.dao.CountryDao;
import ru.passportpower.dao.RuleDao;
import ru.passportpower.model.Country;
import ru.passportpower.model.PageResult;
import ru.passportpower.model.PassportRank;
import ru.passportpower.model.RuleQuery;
import ru.passportpower.model.VisaRule;

/** Бизнес-логика: проверка данных, id и даты, выборки. */
public class RuleService {

    private final RuleDao rules;
    private final Clock clock;
    private final List<Country> countries;
    private final Map<String, Country> byCode;
    private final RuleValidator validator;

    public RuleService(RuleDao rules, CountryDao countryDao, Clock clock) {
        this.rules = rules;
        this.clock = clock;
        this.countries = List.copyOf(countryDao.findAll());
        this.byCode = countries.stream().collect(Collectors.toMap(Country::code, Function.identity()));
        this.validator = new RuleValidator(byCode.keySet());
    }

    public VisaRule create(VisaRule draft) {
        check(draft, null);
        Instant now = now();
        VisaRule rule = copy(draft, UUID.randomUUID(), now, now);
        rules.insert(rule);
        return rule;
    }

    public VisaRule update(UUID id, VisaRule changes) {
        VisaRule existing = get(id);
        check(changes, id);
        VisaRule rule = copy(changes, id, existing.createdAt(), now());
        rules.update(rule);
        return rule;
    }

    public void delete(UUID id) {
        if (!rules.delete(id)) {
            throw new NoSuchElementException("Запись уже удалена");
        }
    }

    public VisaRule get(UUID id) {
        return rules.findById(id).orElseThrow(() -> new NoSuchElementException("Запись не найдена"));
    }

    public PageResult<VisaRule> search(RuleQuery query) {
        return rules.search(query);
    }

    public List<VisaRule> rulesForPassport(String passport) {
        return rules.findByPassport(passport);
    }

    public List<PassportRank> ranking() {
        return rules.ranking();
    }

    public List<Country> countries() {
        return countries;
    }

    public String countryName(String code) {
        Country country = byCode.get(code);
        return country == null ? code : country.name();
    }

    private void check(VisaRule rule, UUID ownId) {
        List<String> errors = validator.validate(rule);
        if (errors.isEmpty()) {
            rules.findByPair(rule.passport(), rule.destination())
                    .filter(other -> !other.id().equals(ownId))
                    .ifPresent(other -> errors.add("Правило для этой пары стран уже есть: отредактируйте его"));
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    private static VisaRule copy(VisaRule source, UUID id, Instant created, Instant updated) {
        String description = source.description() == null ? "" : source.description().trim();
        return new VisaRule(id, source.name().trim(), description, source.passport(), source.destination(),
                source.status(), source.maxDays(), created, updated);
    }

    private Instant now() {
        return clock.instant().truncatedTo(ChronoUnit.MILLIS);
    }
}
