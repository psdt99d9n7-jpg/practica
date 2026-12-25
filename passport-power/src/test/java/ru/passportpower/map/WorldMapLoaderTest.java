package ru.passportpower.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class WorldMapLoaderTest {

    @Test
    void loadsCountriesWithCodes() {
        List<MapShape> shapes = WorldMapLoader.load();
        Set<String> codes = shapes.stream().map(MapShape::code).collect(Collectors.toSet());
        assertTrue(codes.containsAll(Set.of("RU", "FR", "NO", "XK", "US", "JP")));
        assertTrue(shapes.stream().noneMatch(s -> "Antarctica".equals(s.englishName())));
    }

    @Test
    void shapeContainsItsInterior() {
        MapShape france = WorldMapLoader.load().stream()
                .filter(s -> s.code().equals("FR")).findFirst().orElseThrow();
        // Центр Франции: долгота 2, широта 47 (ось Y перевёрнута).
        assertEquals(true, france.path().contains(2, -47));
    }
}
