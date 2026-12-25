package ru.passportpower.view;

import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JPanel;
import javax.swing.JToggleButton;

/** Переключатель разделов, как в macOS. */
class SegmentedControl extends JPanel {

    SegmentedControl(List<String> titles, Consumer<String> onSelect) {
        super(new FlowLayout(FlowLayout.CENTER, 0, 0));
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(3, 3, 3, 3));
        ButtonGroup group = new ButtonGroup();
        for (String title : titles) {
            Segment segment = new Segment(title);
            segment.addActionListener(e -> onSelect.accept(title));
            segment.setSelected(group.getButtonCount() == 0);
            group.add(segment);
            add(segment);
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = smooth(g);
        g2.setColor(Theme.segmentTrack());
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
        g2.dispose();
    }

    private static Graphics2D smooth(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        return g2;
    }

    private static final class Segment extends JToggleButton {
        Segment(String title) {
            super(title);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(6, 22, 6, 22));
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (isSelected()) {
                Graphics2D g2 = smooth(g);
                g2.setColor(new Color(0, 0, 0, 24));
                g2.fillRoundRect(0, 1, getWidth(), getHeight() - 1, 12, 12);
                g2.setColor(Theme.segmentThumb());
                g2.fillRoundRect(0, 0, getWidth(), getHeight() - 1, 12, 12);
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }
}
