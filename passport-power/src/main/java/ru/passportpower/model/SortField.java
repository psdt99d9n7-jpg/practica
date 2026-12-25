package ru.passportpower.model;

/** Поля сортировки. SQL-выражения заданы только здесь, пользовательский ввод в них не попадает. */
public enum SortField {
    PASSPORT("p.sort_name"),
    NAME("r.name_search"),
    STATUS("r.status"),
    MAX_DAYS("r.max_days"),
    DESCRIPTION("r.description"),
    CREATED_AT("r.created_at"),
    UPDATED_AT("r.updated_at");

    private final String column;

    SortField(String column) {
        this.column = column;
    }

    public String column() {
        return column;
    }
}
