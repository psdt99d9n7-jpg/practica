package ru.passportpower.dao;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import ru.passportpower.model.Country;
import ru.passportpower.model.PageResult;
import ru.passportpower.model.PassportRank;
import ru.passportpower.model.RuleQuery;
import ru.passportpower.model.VisaRule;
import ru.passportpower.model.VisaStatus;

/** CRUD и выборки визовых правил через JDBC. */
public class RuleDao {

    private static final String COLUMNS = "r.id, r.name, r.description, r.passport, r.destination, "
            + "r.status, r.max_days, r.created_at, r.updated_at";
    private static final String FROM = " FROM visa_rule r JOIN country p ON p.code = r.passport";

    private final Database db;

    public RuleDao(Database db) {
        this.db = db;
    }

    public void insert(VisaRule rule) {
        String sql = "INSERT INTO visa_rule(name, name_search, description, passport, destination, status, "
                + "max_days, created_at, updated_at, id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        write(sql, rule);
    }

    /** @return false, если записи с таким id нет */
    public boolean update(VisaRule rule) {
        String sql = "UPDATE visa_rule SET name = ?, name_search = ?, description = ?, passport = ?, "
                + "destination = ?, status = ?, max_days = ?, created_at = ?, updated_at = ? WHERE id = ?";
        return write(sql, rule) == 1;
    }

    private int write(String sql, VisaRule rule) {
        try (PreparedStatement ps = db.connection().prepareStatement(sql)) {
            ps.setString(1, rule.name());
            ps.setString(2, Text.normalize(rule.name()));
            ps.setString(3, rule.description());
            ps.setString(4, rule.passport());
            ps.setString(5, rule.destination());
            ps.setString(6, rule.status().name());
            if (rule.maxDays() == null) {
                ps.setNull(7, Types.INTEGER);
            } else {
                ps.setInt(7, rule.maxDays());
            }
            ps.setLong(8, rule.createdAt().toEpochMilli());
            ps.setLong(9, rule.updatedAt().toEpochMilli());
            ps.setString(10, rule.id().toString());
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Не удалось сохранить запись", e);
        }
    }

    public boolean delete(UUID id) {
        try (PreparedStatement ps = db.connection().prepareStatement("DELETE FROM visa_rule WHERE id = ?")) {
            ps.setString(1, id.toString());
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DaoException("Не удалось удалить запись", e);
        }
    }

    public Optional<VisaRule> findById(UUID id) {
        return list("SELECT " + COLUMNS + FROM + " WHERE r.id = ?", List.of(id.toString()))
                .stream().findFirst();
    }

    public Optional<VisaRule> findByPair(String passport, String destination) {
        return list("SELECT " + COLUMNS + FROM + " WHERE r.passport = ? AND r.destination = ?",
                List.of(passport, destination)).stream().findFirst();
    }

    public List<VisaRule> findByPassport(String passport) {
        return list("SELECT " + COLUMNS + FROM + " WHERE r.passport = ? ORDER BY r.name_search",
                List.of(passport));
    }

    public PageResult<VisaRule> search(RuleQuery query) {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        List<Object> params = new ArrayList<>();
        if (!query.search().isEmpty()) {
            where.append(" AND r.name_search LIKE ? ESCAPE '\\'");
            String escaped = Text.normalize(query.search())
                    .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
            params.add("%" + escaped + "%");
        }
        if (query.passport() != null) {
            where.append(" AND r.passport = ?");
            params.add(query.passport());
        }
        if (query.status() != null) {
            where.append(" AND r.status = ?");
            params.add(query.status().name());
        }

        int total = count("SELECT COUNT(*)" + FROM + where, params);
        int lastPage = Math.max(0, (total - 1) / query.pageSize());
        int page = Math.min(query.page(), lastPage);

        String direction = query.ascending() ? " ASC" : " DESC";
        String sql = "SELECT " + COLUMNS + FROM + where
                + " ORDER BY " + query.sort().column() + direction + ", p.sort_name, r.name_search, r.id"
                + " LIMIT ? OFFSET ?";
        List<Object> pageParams = new ArrayList<>(params);
        pageParams.add(query.pageSize());
        pageParams.add((long) page * query.pageSize());
        return new PageResult<>(list(sql, pageParams), total, page, query.pageSize());
    }

    /** Рейтинг паспортов; равные результаты получают одно место. */
    public List<PassportRank> ranking() {
        String sql = """
                SELECT p.code, p.name,
                       SUM(r.status = 'VISA_FREE') AS free,
                       SUM(r.status = 'VISA_ON_ARRIVAL') AS arrival,
                       SUM(r.status = 'ETA') AS eta
                FROM country p LEFT JOIN visa_rule r ON r.passport = p.code
                GROUP BY p.code
                ORDER BY COALESCE(SUM(r.status IN ('VISA_FREE','VISA_ON_ARRIVAL','ETA')), 0) DESC, p.sort_name
                """;
        try (PreparedStatement ps = db.connection().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<PassportRank> result = new ArrayList<>();
            int place = 0;
            int previous = -1;
            while (rs.next()) {
                int free = rs.getInt("free");
                int arrival = rs.getInt("arrival");
                int eta = rs.getInt("eta");
                int score = free + arrival + eta;
                if (score != previous) {
                    place = result.size() + 1;
                    previous = score;
                }
                Country country = new Country(rs.getString("code"), rs.getString("name"));
                result.add(new PassportRank(place, country, free, arrival, eta));
            }
            return result;
        } catch (SQLException e) {
            throw new DaoException("Не удалось построить рейтинг", e);
        }
    }

    private int count(String sql, List<Object> params) {
        try (PreparedStatement ps = prepare(sql, params); ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new DaoException("Не удалось посчитать записи", e);
        }
    }

    private List<VisaRule> list(String sql, List<?> params) {
        try (PreparedStatement ps = prepare(sql, params); ResultSet rs = ps.executeQuery()) {
            List<VisaRule> result = new ArrayList<>();
            while (rs.next()) {
                result.add(map(rs));
            }
            return result;
        } catch (SQLException e) {
            throw new DaoException("Не удалось прочитать записи", e);
        }
    }

    private PreparedStatement prepare(String sql, List<?> params) throws SQLException {
        PreparedStatement ps = db.connection().prepareStatement(sql);
        for (int i = 0; i < params.size(); i++) {
            ps.setObject(i + 1, params.get(i));
        }
        return ps;
    }

    private static VisaRule map(ResultSet rs) throws SQLException {
        int days = rs.getInt("max_days");
        Integer maxDays = rs.wasNull() ? null : days;
        return new VisaRule(
                UUID.fromString(rs.getString("id")),
                rs.getString("name"),
                rs.getString("description"),
                rs.getString("passport"),
                rs.getString("destination"),
                VisaStatus.valueOf(rs.getString("status")),
                maxDays,
                Instant.ofEpochMilli(rs.getLong("created_at")),
                Instant.ofEpochMilli(rs.getLong("updated_at")));
    }
}
