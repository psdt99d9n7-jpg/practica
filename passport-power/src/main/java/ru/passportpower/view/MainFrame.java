package ru.passportpower.view;

import com.formdev.flatlaf.FlatClientProperties;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Optional;
import javax.swing.Box;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import ru.passportpower.controller.RuleController;
import ru.passportpower.controller.RulesView;
import ru.passportpower.map.MapShape;
import ru.passportpower.model.Country;
import ru.passportpower.model.PageResult;
import ru.passportpower.model.PassportRank;
import ru.passportpower.model.VisaRule;
import ru.passportpower.model.VisaStatus;
import ru.passportpower.service.RuleService;

/** Главное окно: вкладки «Правила», «Карта», «Рейтинг». */
public class MainFrame extends JFrame implements RulesView {
    private static final List<String> TABS = List.of("Правила", "Карта", "Рейтинг");
    private static final String ALL_COUNTRIES = "Все паспорта";
    private static final String ALL_STATUSES = "Все типы въезда";

    private final transient RuleService service;
    private transient RuleController controller;

    private final RuleTableModel tableModel;
    private final JTable table;
    private final JTextField search = new JTextField(18);
    private final JComboBox<Object> passportFilter = new JComboBox<>();
    private final JComboBox<Object> statusFilter = new JComboBox<>();
    private final JComboBox<Integer> pageSize = new JComboBox<>(new Integer[] {25, 50, 100});
    private final JLabel pageLabel = new JLabel();
    private final JButton first = new JButton("«");
    private final JButton previous = new JButton("‹");
    private final JButton next = new JButton("›");
    private final JButton last = new JButton("»");
    private int currentPage;
    private int pageCount = 1;

    private final MapPanel map;
    private final JComboBox<Country> mapPassport;
    private final JLabel mapSummary = new JLabel();
    private final DefaultTableModel rankingModel = new DefaultTableModel(
            new String[] {"Место", "Паспорт", "Без визы", "По прибытии", "eTA", "Всего без визы заранее"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }

        @Override
        public Class<?> getColumnClass(int column) {
            return column == 1 ? String.class : Integer.class;
        }
    };

    public MainFrame(RuleService service, List<MapShape> shapes, String initialPassport) {
        super("Сила паспорта");
        this.service = service;
        tableModel = new RuleTableModel(service::countryName);
        table = new JTable(tableModel);
        map = new MapPanel(shapes, service::countryName, this::openForm);
        mapPassport = new JComboBox<>(service.countries().toArray(new Country[0]));
        service.countries().stream().filter(c -> c.code().equals(initialPassport))
                .findFirst().ifPresent(mapPassport::setSelectedItem);

        CardLayout cards = new CardLayout();
        JPanel pages = new JPanel(cards);
        pages.add(rulesTab(), TABS.get(0));
        pages.add(mapTab(), TABS.get(1));
        pages.add(rankingTab(), TABS.get(2));

        JPanel tabs = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        tabs.add(new SegmentedControl(TABS, title -> cards.show(pages, title)));
        JButton themeButton = themeButton();
        JPanel header = new JPanel(new BorderLayout());
        header.add(Box.createHorizontalStrut(themeButton.getPreferredSize().width), BorderLayout.WEST);
        header.add(tabs, BorderLayout.CENTER);
        header.add(themeButton, BorderLayout.EAST);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBorder(BorderFactory.createEmptyBorder(14, 18, 18, 18));
        root.add(header, BorderLayout.NORTH);
        root.add(pages, BorderLayout.CENTER);
        setContentPane(root);
        getRootPane().putClientProperty("apple.awt.transparentTitleBar", true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(900, 560));
        setSize(1200, 760);
        setLocationRelativeTo(null);
    }

    public void bind(RuleController ruleController) {
        this.controller = ruleController;
        Timer debounce = new Timer(250, e -> applyFilter());
        debounce.setRepeats(false);
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                debounce.restart();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                debounce.restart();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                debounce.restart();
            }
        });
        passportFilter.addActionListener(e -> applyFilter());
        statusFilter.addActionListener(e -> applyFilter());
        pageSize.addActionListener(e -> controller.pageSize((Integer) pageSize.getSelectedItem()));
        first.addActionListener(e -> controller.goToPage(0));
        previous.addActionListener(e -> controller.goToPage(currentPage - 1));
        next.addActionListener(e -> controller.goToPage(currentPage + 1));
        last.addActionListener(e -> controller.goToPage(pageCount - 1));
        mapPassport.addActionListener(e -> controller.mapPassport(selectedMapPassport()));
    }

    private static JButton themeButton() {
        JButton button = new JButton("Светлая тема");
        button.setPreferredSize(button.getPreferredSize()); // ширина не прыгает при смене подписи
        button.setText(Theme.isDark() ? "Светлая тема" : "Тёмная тема");
        button.addActionListener(e -> {
            Theme.toggle();
            button.setText(Theme.isDark() ? "Светлая тема" : "Тёмная тема");
        });
        return button;
    }

    private JPanel rulesTab() {
        search.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Поиск по названию");
        search.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        passportFilter.addItem(ALL_COUNTRIES);
        service.countries().forEach(passportFilter::addItem);
        statusFilter.addItem(ALL_STATUSES);
        for (VisaStatus status : VisaStatus.values()) {
            statusFilter.addItem(status);
        }

        JButton reset = new JButton("Сбросить");
        reset.addActionListener(e -> {
            search.setText("");
            passportFilter.setSelectedIndex(0);
            statusFilter.setSelectedIndex(0);
        });
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filters.add(search);
        filters.add(passportFilter);
        filters.add(statusFilter);
        filters.add(reset);

        JButton create = new JButton("Создать");
        create.addActionListener(e -> openForm(null));
        JButton edit = new JButton("Редактировать");
        edit.addActionListener(e -> selectedRule().ifPresentOrElse(this::openForm,
                () -> showError("Сначала выберите запись в таблице")));
        JButton delete = new JButton("Удалить");
        delete.addActionListener(e -> controller.deleteSelected());
        Theme.primary(create);
        Theme.destructive(delete);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.add(create);
        actions.add(edit);
        actions.add(delete);

        JPanel top = new JPanel(new GridLayout(2, 1, 0, 10));
        top.add(filters);
        top.add(actions);
        filters.setBorder(BorderFactory.createEmptyBorder(0, -8, 0, 0));
        actions.setBorder(BorderFactory.createEmptyBorder(0, -8, 0, 0));

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(36);
        table.getTableHeader().setReorderingAllowed(false);
        int[] widths = {170, 170, 215, 55, 185, 130, 130};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        table.getColumnModel().getColumn(2).setCellRenderer(new StatusRenderer());
        table.getTableHeader().addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                sortBy(table.columnAtPoint(e.getPoint()));
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    selectedRule().ifPresent(MainFrame.this::openForm);
                }
            }
        });

        JPanel pager = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        pager.add(new JLabel("На странице:"));
        pager.add(pageSize);
        pager.add(first);
        pager.add(previous);
        pager.add(pageLabel);
        pager.add(next);
        pager.add(last);

        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.add(top, BorderLayout.NORTH);
        panel.add(new CardPanel(scroll(table)), BorderLayout.CENTER);
        panel.add(pager, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel mapTab() {
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        top.setBorder(BorderFactory.createEmptyBorder(0, -8, 0, 0));
        top.add(new JLabel("Паспорт:"));
        top.add(mapPassport);
        mapSummary.putClientProperty(FlatClientProperties.STYLE, "foreground: $Secondary.foreground");
        top.add(mapSummary);

        JPanel legend = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 4));
        legend.add(legendItem("Ваша страна", UiColors.HOME));
        for (VisaStatus status : VisaStatus.values()) {
            legend.add(legendItem(status.toString(), UiColors.of(status)));
        }
        JLabel noData = new JLabel("Нет данных", new ColorIcon(null), JLabel.LEFT);
        legend.add(noData);

        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.add(top, BorderLayout.NORTH);
        panel.add(new CardPanel(map), BorderLayout.CENTER);
        panel.add(legend, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel rankingTab() {
        JTable ranking = new JTable(rankingModel);
        ranking.setRowHeight(34);
        ranking.setAutoCreateRowSorter(true);
        ranking.getTableHeader().setReorderingAllowed(false);
        return new CardPanel(scroll(ranking));
    }

    private static JScrollPane scroll(JTable content) {
        JScrollPane pane = new JScrollPane(content);
        pane.setBorder(BorderFactory.createEmptyBorder());
        content.setFillsViewportHeight(true);
        return pane;
    }

    private static JLabel legendItem(String text, Color color) {
        return new JLabel(text, new ColorIcon(color), JLabel.LEFT);
    }

    private void applyFilter() {
        Object passport = passportFilter.getSelectedItem();
        Object status = statusFilter.getSelectedItem();
        controller.filter(search.getText(),
                passport instanceof Country c ? c.code() : null,
                status instanceof VisaStatus s ? s : null);
    }

    private void sortBy(int column) {
        if (column < 0) {
            return;
        }
        boolean ascending = controller.query().sort() != RuleTableModel.SORT[column]
                || !controller.query().ascending();
        for (int i = 0; i < table.getColumnCount(); i++) {
            String mark = i == column ? (ascending ? " ▲" : " ▼") : "";
            table.getColumnModel().getColumn(i).setHeaderValue(RuleTableModel.TITLES[i] + mark);
        }
        table.getTableHeader().repaint();
        controller.sort(RuleTableModel.SORT[column], ascending);
    }

    private String selectedMapPassport() {
        return ((Country) mapPassport.getSelectedItem()).code();
    }

    private void openForm(VisaRule rule) {
        String defaultPassport = controller.query().passport() != null
                ? controller.query().passport() : selectedMapPassport();
        new RuleFormDialog(this, service.countries(), rule, defaultPassport,
                data -> controller.save(rule == null ? null : rule.id(), data)).setVisible(true);
    }

    @Override
    public void showPage(PageResult<VisaRule> page) {
        currentPage = page.page();
        pageCount = page.pageCount();
        tableModel.setRows(page.items());
        pageLabel.setText("Стр. " + (currentPage + 1) + " из " + pageCount + " · записей: " + page.total());
        first.setEnabled(currentPage > 0);
        previous.setEnabled(currentPage > 0);
        next.setEnabled(currentPage < pageCount - 1);
        last.setEnabled(currentPage < pageCount - 1);
    }

    @Override
    public void showMap(String passport, List<VisaRule> rules) {
        map.show(passport, rules);
        long open = rules.stream().filter(r -> r.status().isWithoutPriorVisa()).count();
        mapSummary.setText("Без визы заранее: " + open + " из " + rules.size() + " стран");
    }

    @Override
    public void showRanking(List<PassportRank> ranking) {
        rankingModel.setRowCount(0);
        ranking.forEach(r -> rankingModel.addRow(new Object[] {
            r.place(), r.passport().name(), r.visaFree(), r.onArrival(), r.eta(), r.score()}));
    }

    @Override
    public Optional<VisaRule> selectedRule() {
        int row = table.getSelectedRow();
        return row < 0 ? Optional.empty() : Optional.of(tableModel.row(row));
    }

    @Override
    public boolean confirm(String message) {
        Object[] options = {"Удалить", "Отмена"};
        return JOptionPane.showOptionDialog(this, message, "Подтверждение", JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE, null, options, options[1]) == 0;
    }

    @Override
    public void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Внимание", JOptionPane.WARNING_MESSAGE);
    }

    private static final class StatusRenderer extends DefaultTableCellRenderer {
        private Color tint;

        @Override
        public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                                                       boolean focus, int row, int column) {
            super.getTableCellRendererComponent(t, value, selected, false, row, column);
            tint = value instanceof VisaStatus s ? UiColors.of(s) : null;
            setIcon(tint == null ? null : new ColorIcon(tint));
            setBorder(BorderFactory.createEmptyBorder(0, 18, 0, 8));
            setIconTextGap(8);
            return this;
        }

        @Override
        protected void paintComponent(java.awt.Graphics g) {
            if (tint == null) {
                super.paintComponent(g);
                return;
            }
            g.setColor(getBackground());
            g.fillRect(0, 0, getWidth(), getHeight() - 1);
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
            g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                    java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(tint.getRed(), tint.getGreen(), tint.getBlue(), 40));
            int width = Math.min(getPreferredSize().width, getWidth() - 12);
            g2.fillRoundRect(8, 6, width, getHeight() - 12, getHeight() - 12, getHeight() - 12);
            g2.dispose();
            setOpaque(false);
            super.paintComponent(g);
            setOpaque(true);
        }
    }

    private record ColorIcon(Color color) implements Icon {
        @Override
        public void paintIcon(Component c, java.awt.Graphics g, int x, int y) {
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
            g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                    java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color == null ? UiColors.noData() : color);
            g2.fillOval(x + 1, y + 1, 10, 10);
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return 12;
        }

        @Override
        public int getIconHeight() {
            return 12;
        }
    }
}
