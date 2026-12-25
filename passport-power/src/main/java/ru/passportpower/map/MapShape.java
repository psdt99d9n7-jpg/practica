package ru.passportpower.map;

import java.awt.geom.Path2D;

/** Контур страны в координатах долгота / минус широта. code может быть пустым. */
public record MapShape(String code, String englishName, Path2D.Double path) {
}
