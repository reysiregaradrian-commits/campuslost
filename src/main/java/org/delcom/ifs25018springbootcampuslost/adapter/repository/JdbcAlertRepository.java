package org.delcom.ifs25018springbootcampuslost.adapter.repository;

import org.delcom.ifs25018springbootcampuslost.domain.entity.MatchAlert;
import org.delcom.ifs25018springbootcampuslost.domain.repository.IAlertRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class JdbcAlertRepository implements IAlertRepository {

    private static final String COLUMNS =
            "id, user_id, report_id, matched_report_id, score, message, created_at, is_read";

    private final DataSource dataSource;

    public JdbcAlertRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public boolean saveIfAbsent(MatchAlert alert) {
        String sql = "INSERT INTO match_alerts (user_id, report_id, matched_report_id, score, message, created_at, is_read) "
                + "VALUES (?, ?, ?, ?, ?, ?, FALSE)";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, alert.userId());
            ps.setInt(2, alert.reportId());
            ps.setInt(3, alert.matchedReportId());
            ps.setInt(4, alert.score());
            ps.setString(5, alert.message());
            ps.setTimestamp(6, Timestamp.valueOf(alert.createdAt()));
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            // 23xxx = pelanggaran constraint: pasangan sudah ada, atau laporan sudah dihapus. Aman dilewati.
            if (e.getSQLState() != null && e.getSQLState().startsWith("23")) {
                return false;
            }
            throw new IllegalStateException("Gagal menyimpan pemberitahuan", e);
        }
    }

    @Override
    public List<MatchAlert> findByUserId(int userId, int limit) {
        String sql = "SELECT " + COLUMNS + " FROM match_alerts WHERE user_id = ? "
                + "ORDER BY created_at DESC, id DESC LIMIT ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                List<MatchAlert> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(mapRow(rs));
                }
                return result;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal membaca pemberitahuan", e);
        }
    }

    @Override
    public int countUnread(int userId) {
        String sql = "SELECT COUNT(*) FROM match_alerts WHERE user_id = ? AND is_read = FALSE";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal menghitung pemberitahuan", e);
        }
    }

    @Override
    public void markAllRead(int userId) {
        String sql = "UPDATE match_alerts SET is_read = TRUE WHERE user_id = ? AND is_read = FALSE";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal menandai pemberitahuan", e);
        }
    }

    private static MatchAlert mapRow(ResultSet rs) throws SQLException {
        return new MatchAlert(
                rs.getInt("id"),
                rs.getInt("user_id"),
                rs.getInt("report_id"),
                rs.getInt("matched_report_id"),
                rs.getInt("score"),
                rs.getString("message"),
                rs.getTimestamp("created_at").toLocalDateTime(),
                rs.getBoolean("is_read")
        );
    }
}
