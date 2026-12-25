package ru.passportpower.view;

import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import ru.passportpower.model.Country;
import ru.passportpower.model.VisaRule;
import ru.passportpower.model.VisaStatus;
import ru.passportpower.service.RuleValidator;
import ru.passportpower.service.ValidationException;

/** Форма создания и редактирования записи. */
class RuleFormDialog extends JDialog {
    private final JComboBox<Country> passport;
    private final JComboBox<Country> destination;
    private final JTextField name = new JTextField(28);
    private final JComboBox<VisaStatus> status = new JComboBox<>(VisaStatus.values());
    private final JTextField days = new JTextField(6);
    private final JTextArea description = new JTextArea(4, 28);
    private final JLabel counter = new JLabel();

    /** @param existing null при создании */
    RuleFormDialog(Window owner, List<Country> countries, VisaRule existing, String defaultPassport,
                   Consumer<VisaRule> onSave) {
        super(owner, existing == null ? "Новое правило" : "Редактирование правила",
                ModalityType.APPLICATION_MODAL);
        passport = new JComboBox<>(countries.toArray(new Country[0]));
        destination = new JComboBox<>(countries.toArray(new Country[0]));
        description.setLineWrap(true);
        description.setWrapStyleWord(true);

        if (existing == null) {
            select(passport, defaultPassport);
            destination.setSelectedIndex(-1);
        } else {
            select(passport, existing.passport());
            select(destination, existing.destination());
            name.setText(existing.name());
            status.setSelectedItem(existing.status());
            days.setText(existing.maxDays() == null ? "" : existing.maxDays().toString());
            description.setText(existing.description());
        }
        destination.addActionListener(e -> {
            Country selected = (Country) destination.getSelectedItem();
            if (selected != null) {
                name.setText(selected.name());
            }
        });
        status.addActionListener(e -> syncDays());
        description.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                syncCounter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                syncCounter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                syncCounter();
            }
        });
        syncDays();
        syncCounter();

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(22, 24, 8, 24));
        int row = 0;
        add(form, row++, "Паспорт *", passport);
        add(form, row++, "Назначение *", destination);
        add(form, row++, "Название * (3–50)", name);
        add(form, row++, "Тип въезда *", status);
        add(form, row++, "Дней пребывания", days);
        add(form, row++, "Описание", new JScrollPane(description));
        add(form, row++, "", counter);
        if (existing != null) {
            add(form, row++, "ID", new JLabel(existing.id().toString()));
            add(form, row++, "Создано", new JLabel(RuleTableModel.DATE.format(existing.createdAt())));
            add(form, row, "Изменено", new JLabel(RuleTableModel.DATE.format(existing.updatedAt())));
        }

        JButton save = new JButton("Сохранить");
        save.addActionListener(e -> submit(onSave));
        JButton cancel = new JButton("Отмена");
        cancel.addActionListener(e -> dispose());
        Theme.primary(save);
        JPanel buttons = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 8, 0));
        buttons.setBorder(BorderFactory.createEmptyBorder(8, 24, 18, 16));
        buttons.add(cancel);
        buttons.add(save);

        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(save);
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        pack();
        setLocationRelativeTo(owner);
    }

    private void submit(Consumer<VisaRule> onSave) {
        Integer maxDays = null;
        String text = days.getText().trim();
        if (days.isEnabled() && !text.isEmpty()) {
            try {
                maxDays = Integer.valueOf(text);
            } catch (NumberFormatException e) {
                error("Дней пребывания: введите целое число");
                return;
            }
        }
        Country from = (Country) passport.getSelectedItem();
        Country to = (Country) destination.getSelectedItem();
        try {
            onSave.accept(VisaRule.draft(name.getText(), description.getText(),
                    from == null ? null : from.code(), to == null ? null : to.code(),
                    (VisaStatus) status.getSelectedItem(), maxDays));
            dispose();
        } catch (ValidationException e) {
            error(e.getMessage());
        } catch (RuntimeException e) {
            error("Не удалось сохранить: " + e.getMessage());
        }
    }

    private void error(String message) {
        JOptionPane.showMessageDialog(this, message, "Проверьте данные", JOptionPane.WARNING_MESSAGE);
    }

    private void syncDays() {
        VisaStatus selected = (VisaStatus) status.getSelectedItem();
        boolean allowed = selected != null && selected.isDaysAllowed();
        days.setEnabled(allowed);
        if (!allowed) {
            days.setText("");
        }
    }

    private void syncCounter() {
        String text = description.getText().trim();
        int length = text.codePointCount(0, text.length());
        counter.setText(length + " / " + RuleValidator.DESCRIPTION_MAX);
        counter.setForeground(length > RuleValidator.DESCRIPTION_MAX
                ? java.awt.Color.RED : java.awt.Color.GRAY);
    }

    private static void select(JComboBox<Country> box, String code) {
        for (int i = 0; i < box.getItemCount(); i++) {
            if (box.getItemAt(i).code().equals(code)) {
                box.setSelectedIndex(i);
                return;
            }
        }
    }

    private static void add(JPanel panel, int row, String label, JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.gridx = 0;
        c.anchor = GridBagConstraints.NORTHWEST;
        c.insets = new Insets(4, 0, 4, 12);
        panel.add(new JLabel(label), c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        panel.add(field, c);
    }
}
