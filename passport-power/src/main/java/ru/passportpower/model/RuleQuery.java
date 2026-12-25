package ru.passportpower.model;

/**
 * Параметры выборки. null в passport и status означает «все».
 * Номера страниц начинаются с 0.
 */
public record RuleQuery(String search, String passport, VisaStatus status,
                        SortField sort, boolean ascending, int page, int pageSize) {

    public RuleQuery {
        search = search == null ? "" : search.trim();
        sort = sort == null ? SortField.NAME : sort;
        page = Math.max(0, page);
        if (pageSize < 1) {
            throw new IllegalArgumentException("pageSize должен быть положительным");
        }
    }

    public static RuleQuery firstPage(int pageSize) {
        return new RuleQuery("", null, null, SortField.NAME, true, 0, pageSize);
    }

    public RuleQuery withPage(int newPage) {
        return new RuleQuery(search, passport, status, sort, ascending, newPage, pageSize);
    }

    public RuleQuery withPageSize(int size) {
        return new RuleQuery(search, passport, status, sort, ascending, 0, size);
    }

    public RuleQuery withFilter(String newSearch, String newPassport, VisaStatus newStatus) {
        return new RuleQuery(newSearch, newPassport, newStatus, sort, ascending, 0, pageSize);
    }

    public RuleQuery withSort(SortField field, boolean asc) {
        return new RuleQuery(search, passport, status, field, asc, 0, pageSize);
    }
}
