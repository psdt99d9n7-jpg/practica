package ru.passportpower.dao;

import java.util.Locale;

/**
 * SQLite не умеет сравнивать кириллицу без учёта регистра,
 * поэтому для поиска и сортировки храним нормализованную копию строки.
 */
final class Text {
    private Text() {
    }

    static String normalize(String value) {
        return value.toLowerCase(Locale.ROOT).replace('ё', 'е');
    }
}
