package ru.passportpower.service;

import java.util.List;

/** Введённые данные не прошли проверку. */
public class ValidationException extends RuntimeException {
    private final transient List<String> errors;

    public ValidationException(List<String> errors) {
        super(String.join("\n", errors));
        this.errors = List.copyOf(errors);
    }

    public List<String> errors() {
        return errors;
    }
}
