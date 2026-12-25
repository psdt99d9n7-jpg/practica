package ru.passportpower.dao;

/** Ошибка доступа к данным. */
public class DaoException extends RuntimeException {
    public DaoException(String message, Throwable cause) {
        super(message, cause);
    }
}
