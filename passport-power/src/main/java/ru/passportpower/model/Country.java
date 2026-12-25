package ru.passportpower.model;

/** Страна: код ISO 3166-1 alpha-2 и русское название. */
public record Country(String code, String name) {
    @Override
    public String toString() {
        return name;
    }
}
