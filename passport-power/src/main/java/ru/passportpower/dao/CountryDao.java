package ru.passportpower.dao;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import ru.passportpower.model.Country;

public class CountryDao {

    private final Database db;

    public CountryDao(Database db) {
        this.db = db;
    }

    public void insert(Country country) {
        String sql = "INSERT OR IGNORE INTO country(code, name, sort_name) VALUES (?, ?, ?)";
        try (PreparedStatement ps = db.connection().prepareStatement(sql)) {
            ps.setString(1, country.code());
            ps.setString(2, country.name());
            ps.setString(3, Text.normalize(country.name()));
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Не удалось сохранить страну " + country.code(), e);
        }
    }

    public List<Country> findAll() {
        try (PreparedStatement ps = db.connection()
                .prepareStatement("SELECT code, name FROM country ORDER BY sort_name");
             ResultSet rs = ps.executeQuery()) {
            List<Country> result = new ArrayList<>();
            while (rs.next()) {
                result.add(new Country(rs.getString(1), rs.getString(2)));
            }
            return result;
        } catch (SQLException e) {
            throw new DaoException("Не удалось прочитать список стран", e);
        }
    }
}
