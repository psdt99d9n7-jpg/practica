package ru.passportpower.map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.geom.Path2D;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Чтение контуров стран из GeoJSON (Natural Earth). */
public final class WorldMapLoader {
    private static final String RESOURCE = "/data/ne_110m_admin_0_countries.geojson";

    private WorldMapLoader() {
    }

    public static List<MapShape> load() {
        try (InputStream in = WorldMapLoader.class.getResourceAsStream(RESOURCE);
             Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return parse(reader);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static List<MapShape> parse(Reader reader) {
        List<MapShape> shapes = new ArrayList<>();
        JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
        for (JsonElement element : root.getAsJsonArray("features")) {
            JsonObject feature = element.getAsJsonObject();
            JsonObject properties = feature.getAsJsonObject("properties");
            String name = properties.get("NAME").getAsString();
            if ("Antarctica".equals(name)) {
                continue;
            }
            JsonObject geometry = feature.getAsJsonObject("geometry");
            JsonArray coordinates = geometry.getAsJsonArray("coordinates");
            Path2D.Double path = new Path2D.Double(Path2D.WIND_EVEN_ODD);
            if ("Polygon".equals(geometry.get("type").getAsString())) {
                addPolygon(path, coordinates);
            } else {
                coordinates.forEach(polygon -> addPolygon(path, polygon.getAsJsonArray()));
            }
            shapes.add(new MapShape(code(properties), name, path));
        }
        return shapes;
    }

    /** ISO_A2 у части стран равен -99, поэтому берём уточнённое поле ISO_A2_EH. */
    private static String code(JsonObject properties) {
        if ("KOS".equals(properties.get("ADM0_A3").getAsString())) {
            return "XK";
        }
        String code = properties.get("ISO_A2_EH").getAsString();
        return code.matches("[A-Z]{2}") ? code : "";
    }

    private static void addPolygon(Path2D.Double path, JsonArray rings) {
        for (JsonElement ringElement : rings) {
            JsonArray ring = ringElement.getAsJsonArray();
            for (int i = 0; i < ring.size(); i++) {
                JsonArray point = ring.get(i).getAsJsonArray();
                double x = point.get(0).getAsDouble();
                double y = -point.get(1).getAsDouble();
                if (i == 0) {
                    path.moveTo(x, y);
                } else {
                    path.lineTo(x, y);
                }
            }
            path.closePath();
        }
    }
}
