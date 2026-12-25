package ru.passportpower.view;

import java.awt.Color;
import ru.passportpower.model.VisaStatus;

/** Единые цвета статусов для таблицы и карты. */
final class UiColors {
    static final Color HOME = new Color(0x007AFF);

    private UiColors() {
    }

    static Color noData() {
        return Theme.isDark() ? new Color(0x55555A) : new Color(0xD8D8DD);
    }

    static Color of(VisaStatus status) {
        return switch (status) {
            case VISA_FREE -> new Color(0x34C759);
            case VISA_ON_ARRIVAL -> new Color(0xA8DB5A);
            case ETA -> new Color(0x5AC8FA);
            case E_VISA -> new Color(0xFFCC00);
            case VISA_REQUIRED -> new Color(0xFF6B5E);
            case NO_ADMISSION -> new Color(0x8E2C6E);
        };
    }
}
