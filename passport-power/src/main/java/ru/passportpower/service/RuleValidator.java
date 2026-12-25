package ru.passportpower.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import ru.passportpower.model.VisaRule;

/** Проверка полей визового правила. */
public class RuleValidator {
    public static final int NAME_MIN = 3;
    public static final int NAME_MAX = 50;
    public static final int DESCRIPTION_MAX = 255;
    public static final int DAYS_MAX = 999;

    private final Set<String> countryCodes;

    public RuleValidator(Set<String> countryCodes) {
        this.countryCodes = Set.copyOf(countryCodes);
    }

    public List<String> validate(VisaRule rule) {
        List<String> errors = new ArrayList<>();
        String name = rule.name() == null ? "" : rule.name().trim();
        int length = name.codePointCount(0, name.length());
        if (length < NAME_MIN || length > NAME_MAX) {
            errors.add("Название: от " + NAME_MIN + " до " + NAME_MAX + " символов");
        }
        String description = rule.description() == null ? "" : rule.description().trim();
        if (description.codePointCount(0, description.length()) > DESCRIPTION_MAX) {
            errors.add("Описание: не более " + DESCRIPTION_MAX + " символов");
        }
        boolean passportOk = rule.passport() != null && countryCodes.contains(rule.passport());
        boolean destinationOk = rule.destination() != null && countryCodes.contains(rule.destination());
        if (!passportOk) {
            errors.add("Выберите страну паспорта");
        }
        if (!destinationOk) {
            errors.add("Выберите страну назначения");
        }
        if (passportOk && rule.passport().equals(rule.destination())) {
            errors.add("Страна назначения должна отличаться от страны паспорта");
        }
        if (rule.status() == null) {
            errors.add("Выберите тип въезда");
        }
        Integer days = rule.maxDays();
        if (days != null) {
            if (days < 1 || days > DAYS_MAX) {
                errors.add("Срок пребывания: от 1 до " + DAYS_MAX + " дней");
            } else if (rule.status() != null && !rule.status().isDaysAllowed()) {
                errors.add("Для типа «" + rule.status() + "» срок пребывания не указывается");
            }
        }
        return errors;
    }
}
