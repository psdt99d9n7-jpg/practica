package ru.passportpower;

import java.nio.file.Path;
import java.time.Clock;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import ru.passportpower.controller.RuleController;
import ru.passportpower.dao.CountryDao;
import ru.passportpower.dao.Database;
import ru.passportpower.dao.RuleDao;
import ru.passportpower.map.WorldMapLoader;
import ru.passportpower.service.DataSeeder;
import ru.passportpower.service.RuleService;
import ru.passportpower.view.MainFrame;
import ru.passportpower.view.Theme;

/** Точка входа. Необязательный аргумент: путь к файлу базы. */
public final class Main {
    private static final String INITIAL_PASSPORT = "RU";

    private Main() {
    }

    public static void main(String[] args) {
        Path file = args.length > 0 ? Path.of(args[0])
                : Path.of(System.getProperty("user.home"), ".passport-power", "passports.db");
        SwingUtilities.invokeLater(() -> start(file));
    }

    private static void start(Path file) {
        Theme.install();
        try {
            Database db = Database.open(file);
            new DataSeeder(db, Clock.systemUTC()).seedIfNew();
            RuleService service = new RuleService(new RuleDao(db), new CountryDao(db), Clock.systemUTC());
            MainFrame frame = new MainFrame(service, WorldMapLoader.load(), INITIAL_PASSPORT);
            RuleController controller = new RuleController(service, frame, INITIAL_PASSPORT);
            frame.bind(controller);
            controller.start();
            frame.setVisible(true);
        } catch (RuntimeException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(null, "Не удалось запустить приложение:\n" + e.getMessage(),
                    "Ошибка", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
    }
}
