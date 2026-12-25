package ru.passportpower.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Визовое правило «паспорт → страна назначения».
 * У ещё не сохранённой записи id, createdAt и updatedAt равны null.
 */
public record VisaRule(UUID id, String name, String description, String passport, String destination,
                       VisaStatus status, Integer maxDays, Instant createdAt, Instant updatedAt) {

    public static VisaRule draft(String name, String description, String passport, String destination,
                                 VisaStatus status, Integer maxDays) {
        return new VisaRule(null, name, description, passport, destination, status, maxDays, null, null);
    }
}
