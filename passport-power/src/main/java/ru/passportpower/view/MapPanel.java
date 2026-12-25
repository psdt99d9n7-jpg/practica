package ru.passportpower.view;

import java.awt.BasicStroke;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.NoninvertibleTransformException;
import java.awt.geom.Point2D;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import javax.swing.JPanel;
import javax.swing.ToolTipManager;
import ru.passportpower.map.MapShape;
import ru.passportpower.model.VisaRule;

/** Карта мира: колесо мыши — масштаб, перетаскивание — сдвиг, двойной щелчок — правка. */
class MapPanel extends JPanel {
    private static final double WORLD_WIDTH = 360;
    private static final double TOP = -85;
    private static final double WORLD_HEIGHT = 143;

    private final transient List<MapShape> shapes;
    private final transient Function<String, String> countryName;
    private transient Map<String, VisaRule> rules = new HashMap<>();
    private String passport = "";
    private double zoom = 1;
    private double panX;
    private double panY;
    private transient Point drag;

    MapPanel(List<MapShape> shapes, Function<String, String> countryName, Consumer<VisaRule> onOpen) {
        this.shapes = shapes;
        this.countryName = countryName;
        setOpaque(false); // фон рисует карточка
        setPreferredSize(new Dimension(900, 480));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        ToolTipManager.sharedInstance().registerComponent(this);
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                drag = e.getPoint();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                panX += e.getX() - drag.x;
                panY += e.getY() - drag.y;
                drag = e.getPoint();
                repaint();
            }

            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                double next = Math.max(1, Math.min(12, zoom * Math.pow(1.2, -e.getPreciseWheelRotation())));
                double factor = next / zoom;
                double cx = e.getX() - getWidth() / 2.0;
                double cy = e.getY() - getHeight() / 2.0;
                panX = cx - (cx - panX) * factor;
                panY = cy - (cy - panY) * factor;
                zoom = next;
                if (zoom == 1) {
                    panX = 0;
                    panY = 0;
                }
                repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    MapShape shape = shapeAt(e.getPoint());
                    if (shape != null && rules.containsKey(shape.code())) {
                        onOpen.accept(rules.get(shape.code()));
                    }
                }
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addMouseWheelListener(mouse);
    }

    void show(String passportCode, List<VisaRule> passportRules) {
        passport = passportCode;
        rules = new HashMap<>();
        passportRules.forEach(rule -> rules.put(rule.destination(), rule));
        repaint();
    }

    private AffineTransform transform() {
        double scale = Math.min(getWidth() / WORLD_WIDTH, getHeight() / WORLD_HEIGHT) * zoom;
        AffineTransform t = new AffineTransform();
        t.translate(getWidth() / 2.0 + panX, getHeight() / 2.0 + panY);
        t.scale(scale, scale);
        t.translate(0, -(TOP + WORLD_HEIGHT / 2));
        return t;
    }

    private MapShape shapeAt(Point point) {
        try {
            Point2D world = transform().inverseTransform(point, null);
            return shapes.stream().filter(s -> s.path().contains(world)).findFirst().orElse(null);
        } catch (NoninvertibleTransformException e) {
            return null;
        }
    }

    @Override
    public String getToolTipText(MouseEvent event) {
        MapShape shape = shapeAt(event.getPoint());
        if (shape == null) {
            return null;
        }
        if (shape.code().equals(passport)) {
            return countryName.apply(passport) + " — страна паспорта";
        }
        VisaRule rule = rules.get(shape.code());
        if (rule == null) {
            String title = shape.code().isEmpty() ? shape.englishName() : countryName.apply(shape.code());
            return title + " — нет данных";
        }
        String days = rule.maxDays() == null ? "" : ", до " + rule.maxDays() + " дн.";
        return rule.name() + " — " + rule.status() + days;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        AffineTransform t = transform();
        g2.setStroke(new BasicStroke(0.8f));
        for (MapShape shape : shapes) {
            Shape outline = t.createTransformedShape(shape.path());
            VisaRule rule = rules.get(shape.code());
            if (shape.code().equals(passport)) {
                g2.setColor(UiColors.HOME);
            } else {
                g2.setColor(rule == null ? UiColors.noData() : UiColors.of(rule.status()));
            }
            g2.fill(outline);
            g2.setColor(Theme.card());
            g2.draw(outline);
        }
        g2.dispose();
    }
}
