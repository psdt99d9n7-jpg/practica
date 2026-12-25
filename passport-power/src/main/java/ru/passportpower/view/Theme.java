package ru.passportpower.view;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.themes.FlatMacDarkLaf;
import com.formdev.flatlaf.themes.FlatMacLightLaf;
import java.awt.Color;
import java.awt.Insets;
import java.util.Map;
import java.util.prefs.Preferences;
import javax.swing.JButton;
import javax.swing.UIManager;
import javax.swing.plaf.ColorUIResource;

/** Оформление в духе macOS. */
public final class Theme {
    private static final Preferences PREFS = Preferences.userNodeForPackage(Theme.class);
    private static final String DARK_KEY = "dark";
    private static boolean dark;

    private Theme() {
    }

    /** Вызывается до создания любых компонентов; применяет сохранённый выбор. */
    public static void install() {
        apply(PREFS.getBoolean(DARK_KEY, false));
    }

    static boolean isDark() {
        return dark;
    }

    /** Переключает тему в уже открытых окнах и запоминает выбор. */
    static void toggle() {
        apply(!dark);
        PREFS.putBoolean(DARK_KEY, dark);
        FlatLaf.updateUI();
    }

    static Color card() {
        return dark ? new Color(0x2C2C2E) : Color.WHITE;
    }

    static Color hairline() {
        return dark ? new Color(0x3A3A3C) : new Color(0xE5E5EA);
    }

    static Color segmentTrack() {
        return dark ? new Color(0x2C2C2E) : new Color(0xE6E6EB);
    }

    static Color segmentThumb() {
        return dark ? new Color(0x636366) : Color.WHITE;
    }

    private static void apply(boolean useDark) {
        dark = useDark;
        FlatLaf.setGlobalExtraDefaults(Map.of("@accentColor", dark ? "#0A84FF" : "#007AFF"));
        UIManager.put("defaultFont", null);
        if (dark) {
            FlatMacDarkLaf.setup();
        } else {
            FlatMacLightLaf.setup();
        }
        UIManager.put("defaultFont", UIManager.getFont("defaultFont").deriveFont(14f));

        Color window = dark ? new ColorUIResource(0x1C1C1E) : new ColorUIResource(0xF5F5F7);
        Color text = dark ? new ColorUIResource(0xF2F2F7) : new ColorUIResource(Color.BLACK);
        Color selection = dark ? new ColorUIResource(0x1F4A7A) : new ColorUIResource(0xDCEBFF);
        Color inactive = dark ? new ColorUIResource(0x48484A) : new ColorUIResource(0xE9E9EE);
        UIManager.put("Panel.background", window);
        UIManager.put("OptionPane.background", window);
        UIManager.put("Secondary.foreground", dark ? new ColorUIResource(0xA1A1A6) : new ColorUIResource(0x6E6E73));
        UIManager.put("Danger.foreground", resource(new Color(dark ? 0xFF8A80 : 0xE0281E)));
        UIManager.put("Component.arc", 12);
        UIManager.put("Button.arc", 12);
        UIManager.put("TextComponent.arc", 12);
        UIManager.put("Button.margin", new Insets(5, 16, 5, 16));
        UIManager.put("TextField.margin", new Insets(4, 8, 4, 8));
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.thumbInsets", new Insets(2, 2, 2, 2));
        UIManager.put("ScrollBar.track", resource(card()));
        UIManager.put("Table.background", resource(card()));
        UIManager.put("Table.foreground", text);
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("Table.gridColor", dark ? new ColorUIResource(0x3A3A3C) : new ColorUIResource(0xF0F0F2));
        UIManager.put("Table.selectionBackground", selection);
        UIManager.put("Table.selectionForeground", text);
        UIManager.put("Table.selectionInactiveBackground", inactive);
        UIManager.put("Table.selectionInactiveForeground", text);
        UIManager.put("Table.cellMargins", new Insets(2, 12, 2, 8));
        UIManager.put("TableHeader.background", resource(card()));
        UIManager.put("TableHeader.foreground", UIManager.getColor("Secondary.foreground"));
        UIManager.put("TableHeader.separatorColor", resource(card()));
        UIManager.put("TableHeader.bottomSeparatorColor", resource(hairline()));
        UIManager.put("TableHeader.height", 36);
        UIManager.put("TableHeader.cellMargins", new Insets(2, 12, 2, 8));
    }

    /** Только UIResource-цвета заменяются в открытых окнах при смене темы. */
    private static ColorUIResource resource(Color color) {
        return new ColorUIResource(color);
    }

    /** Синяя кнопка главного действия. */
    static void primary(JButton button) {
        button.putClientProperty("FlatLaf.style",
                "background: #007AFF; foreground: #FFFFFF; hoverBackground: #1A88FF; "
                        + "pressedBackground: #0062CC; borderWidth: 0; default.background: #007AFF; "
                        + "default.foreground: #FFFFFF; default.borderWidth: 0");
    }

    /** Красный текст для удаления. */
    static void destructive(JButton button) {
        button.putClientProperty("FlatLaf.style", "foreground: $Danger.foreground");
    }
}
