package org.delcom.ifs25018springbootcampuslost.adapter.repository;

import org.delcom.ifs25018springbootcampuslost.domain.entity.Report;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportCategory;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportStatus;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportType;
import org.delcom.ifs25018springbootcampuslost.domain.repository.IReportRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcReportRepository implements IReportRepository {

    private static final String COLUMNS =
            "id, user_id, item_name, description, location, type, status, photo_path, created_at, category, incident_date";

    private final DataSource dataSource;

    public JdbcReportRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Report save(int userId, String itemName, String description, String location, ReportType type) {
        LocalDateTime now = LocalDateTime.now();
        String sql = "INSERT INTO reports (user_id, item_name, description, location, type, status, photo_path, created_at, category, incident_date) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, userId);
            ps.setString(2, itemName);
            ps.setString(3, description);
            ps.setString(4, location);
            ps.setString(5, type.name());
            ps.setString(6, ReportStatus.OPEN.name());
            ps.setString(7, null);
            ps.setTimestamp(8, Timestamp.valueOf(now));
            ps.setString(9, ReportCategory.OTHER.name());
            ps.setDate(10, java.sql.Date.valueOf(now.toLocalDate()));
            ps.executeUpdate();
            int id = readGeneratedId(ps);
            return new Report(id, userId, itemName, description, location, type, ReportStatus.OPEN, null, now,
                    ReportCategory.OTHER, now.toLocalDate());
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal menyimpan laporan baru", e);
        }
    }

    @Override
    public Report save(Report entity) {
        Optional<Report> existing = findById(entity.getId());
        if (existing.isPresent()) {
            update(entity);
            return entity;
        }
        return insertWithId(entity);
    }

    private void update(Report entity) {
        String sql = "UPDATE reports SET item_name = ?, description = ?, location = ?, type = ?, status = ?, photo_path = ?, category = ?, incident_date = ? WHERE id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, entity.getItemName());
            ps.setString(2, entity.getDescription());
            ps.setString(3, entity.getLocation());
            ps.setString(4, entity.getType().name());
            ps.setString(5, entity.getStatus().name());
            ps.setString(6, entity.getPhotoPath());
            ps.setString(7, entity.getCategory().name());
            ps.setDate(8, java.sql.Date.valueOf(entity.getIncidentDate()));
            ps.setInt(9, entity.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal memperbarui laporan", e);
        }
    }

    private Report insertWithId(Report entity) {
        String sql = "INSERT INTO reports (id, user_id, item_name, description, location, type, status, photo_path, created_at, category, incident_date) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, entity.getId());
            ps.setInt(2, entity.getUserId());
            ps.setString(3, entity.getItemName());
            ps.setString(4, entity.getDescription());
            ps.setString(5, entity.getLocation());
            ps.setString(6, entity.getType().name());
            ps.setString(7, entity.getStatus().name());
            ps.setString(8, entity.getPhotoPath());
            ps.setTimestamp(9, Timestamp.valueOf(entity.getCreatedAt()));
            ps.setString(10, entity.getCategory().name());
            ps.setDate(11, java.sql.Date.valueOf(entity.getIncidentDate()));
            ps.executeUpdate();
            return entity;
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal menyisipkan laporan", e);
        }
    }

    @Override
    public boolean deleteById(Integer id) {
        String sql = "DELETE FROM reports WHERE id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal menghapus laporan", e);
        }
    }

    @Override
    public Optional<Report> findById(Integer id) {
        String sql = "SELECT " + COLUMNS + " FROM reports WHERE id = ?";
        Connection connection = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            connection = dataSource.getConnection();
            ps = connection.prepareStatement(sql);
            ps.setInt(1, id);
            rs = ps.executeQuery();
            if (rs.next()) {
                return Optional.of(mapRow(rs));
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal mencari laporan", e);
        } finally {
            closeQuietly(rs);
            closeQuietly(ps);
            closeQuietly(connection);
        }
    }

    @Override
    public List<Report> findAll() {
        String sql = "SELECT " + COLUMNS + " FROM reports ORDER BY id";
        List<Report> result = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(mapRow(rs));
            }
            return result;
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal mengambil semua laporan", e);
        }
    }

    @Override
    public List<Report> findByUserId(int userId) {
        String sql = "SELECT " + COLUMNS + " FROM reports WHERE user_id = ? ORDER BY id";
        List<Report> result = new ArrayList<>();
        Connection connection = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            connection = dataSource.getConnection();
            ps = connection.prepareStatement(sql);
            ps.setInt(1, userId);
            rs = ps.executeQuery();
            while (rs.next()) {
                result.add(mapRow(rs));
            }
            return result;
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal mengambil laporan pengguna", e);
        } finally {
            closeQuietly(rs);
            closeQuietly(ps);
            closeQuietly(connection);
        }
    }

    public static int readGeneratedId(PreparedStatement ps) throws SQLException {
        ResultSet keys = ps.getGeneratedKeys();
        try {
            if (!keys.next()) {
                throw new SQLException("ID baru tidak dikembalikan database");
            }
            return keys.getInt(1);
        } finally {
            keys.close();
        }
    }

    public static void closeQuietly(AutoCloseable resource) {
        if (resource == null) {
            return;
        }
        try {
            resource.close();
        } catch (Exception ignored) {
        }
    }

    private Report mapRow(ResultSet rs) throws SQLException {
        Timestamp createdTs = rs.getTimestamp("created_at");
        java.sql.Date incident = rs.getDate("incident_date");
        LocalDate incidentDate = incident == null ? null : incident.toLocalDate();
        return new Report(
                rs.getInt("id"),
                rs.getInt("user_id"),
                rs.getString("item_name"),
                rs.getString("description"),
                rs.getString("location"),
                ReportType.valueOf(rs.getString("type")),
                ReportStatus.valueOf(rs.getString("status")),
                rs.getString("photo_path"),
                createdTs.toLocalDateTime(),
                ReportCategory.fromName(rs.getString("category")),
                incidentDate
        );
    }
}
