package ru.passportpower.view;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Function;
import javax.swing.table.AbstractTableModel;
import ru.passportpower.model.SortField;
import ru.passportpower.model.VisaRule;

class RuleTableModel extends AbstractTableModel {
    static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").withZone(ZoneId.systemDefault());

    static final String[] TITLES =
            {"Паспорт", "Назначение", "Тип въезда", "Дней", "Описание", "Создано", "Изменено"};
    static final SortField[] SORT = {SortField.PASSPORT, SortField.NAME, SortField.STATUS,
            SortField.MAX_DAYS, SortField.DESCRIPTION, SortField.CREATED_AT, SortField.UPDATED_AT};

    private final transient Function<String, String> countryName;
    private transient List<VisaRule> rows = List.of();

    RuleTableModel(Function<String, String> countryName) {
        this.countryName = countryName;
    }

    void setRows(List<VisaRule> newRows) {
        rows = newRows;
        fireTableDataChanged();
    }

    VisaRule row(int index) {
        return rows.get(index);
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return TITLES.length;
    }

    @Override
    public String getColumnName(int column) {
        return TITLES[column];
    }

    @Override
    public Object getValueAt(int row, int column) {
        VisaRule rule = rows.get(row);
        return switch (column) {
            case 0 -> countryName.apply(rule.passport());
            case 1 -> rule.name();
            case 2 -> rule.status();
            case 3 -> rule.maxDays() == null ? "—" : rule.maxDays().toString();
            case 4 -> rule.description();
            case 5 -> DATE.format(rule.createdAt());
            default -> DATE.format(rule.updatedAt());
        };
    }
}
