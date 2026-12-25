package ru.passportpower.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import ru.passportpower.model.VisaRule;
import ru.passportpower.model.VisaStatus;

class RuleValidatorTest {
    private final RuleValidator validator = new RuleValidator(Set.of("RU", "JP"));

    @ParameterizedTest
    @CsvSource({"2,1", "3,0", "50,0", "51,1"})
    void nameLength(int length, int errors) {
        VisaRule rule = VisaRule.draft("я".repeat(length), "", "RU", "JP", VisaStatus.ETA, null);
        assertEquals(errors, validator.validate(rule).size());
    }

    @ParameterizedTest
    @CsvSource({"255,0", "256,1"})
    void descriptionLength(int length, int errors) {
        VisaRule rule = VisaRule.draft("Япония", "x".repeat(length), "RU", "JP", VisaStatus.ETA, null);
        assertEquals(errors, validator.validate(rule).size());
    }

    @ParameterizedTest
    @CsvSource({"VISA_FREE,0,1", "VISA_FREE,1,0", "VISA_FREE,999,0", "VISA_FREE,1000,1",
            "VISA_REQUIRED,10,1", "NO_ADMISSION,10,1"})
    void days(VisaStatus status, int days, int errors) {
        VisaRule rule = VisaRule.draft("Япония", "", "RU", "JP", status, days);
        assertEquals(errors, validator.validate(rule).size());
    }

    @Test
    void missingFields() {
        VisaRule rule = VisaRule.draft(null, null, null, "XX", null, null);
        assertEquals(4, validator.validate(rule).size());
    }

    @Test
    void sameCountry() {
        VisaRule rule = VisaRule.draft("Россия", "", "RU", "RU", VisaStatus.ETA, null);
        assertTrue(validator.validate(rule).get(0).contains("отличаться"));
    }
}
