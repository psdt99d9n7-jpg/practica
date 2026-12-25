package ru.passportpower.model;

import java.util.List;

/** Одна страница результатов. */
public record PageResult<T>(List<T> items, int total, int page, int pageSize) {

    public int pageCount() {
        return Math.max(1, (total + pageSize - 1) / pageSize);
    }
}
