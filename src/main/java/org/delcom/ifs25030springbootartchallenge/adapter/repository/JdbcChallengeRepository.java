package org.delcom.ifs25030springbootartchallenge.adapter.repository;

import org.delcom.ifs25030springbootartchallenge.domain.entity.Challenge;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Difficulty;
import org.delcom.ifs25030springbootartchallenge.domain.entity.GenerationSource;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Medium;
import org.delcom.ifs25030springbootartchallenge.domain.repository.IChallengeRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Date;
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
import java.util.function.Predicate;

/** Repository challenge berbasis JDBC. Progres dihitung lewat subquery, bukan disimpan. */
public class JdbcChallengeRepository implements IChallengeRepository {

    private static final String SELECT = """
            SELECT c.id, c.user_id, c.title, c.theme, c.medium, c.difficulty, c.duration_days,
                   c.source, c.start_date, c.created_at,
                   (SELECT COUNT(*) FROM prompts p WHERE p.challenge_id = c.id) AS total_prompts,
                   (SELECT COUNT(*) FROM prompts p WHERE p.challenge_id = c.id AND p.done) AS done_prompts
            FROM challenges c
            """;

    private final DataSource dataSource;

    public JdbcChallengeRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<Challenge> findAll() {
        return query(SELECT + " ORDER BY c.id", null, "Gagal membaca daftar challenge");
    }

    @Override
    public List<Challenge> findByUserId(int userId) {
        return query(SELECT + " WHERE c.user_id = ? ORDER BY c.id", userId, "Gagal membaca challenge pengguna");
    }

    @Override
    public Optional<Challenge> findById(Integer id) {
        return query(SELECT + " WHERE c.id = ?", id, "Gagal membaca challenge").stream().findFirst();
    }

    @Override
    public Challenge save(Challenge entity) {
        return save(entity.getUserId(), entity.getTitle(), entity.getTheme(), entity.getMedium(),
                entity.getDifficulty(), entity.getDurationDays(), entity.getSource(), entity.getStartDate());
    }

    @Override
    public Challenge save(int userId, String title, String theme, Medium medium, Difficulty difficulty,
                          int durationDays, GenerationSource source, LocalDate startDate) {
        String sql = """
                INSERT INTO challenges (user_id, title, theme, medium, difficulty, duration_days,
                                        source, start_date, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        LocalDateTime createdAt = LocalDateTime.now();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, userId);
            statement.setString(2, title);
            statement.setString(3, theme);
            statement.setString(4, medium.name());
            statement.setString(5, difficulty.name());
            statement.setInt(6, durationDays);
            statement.setString(7, source.name());
            statement.setDate(8, Date.valueOf(startDate));
            statement.setTimestamp(9, Timestamp.valueOf(createdAt));
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new IllegalStateException("Gagal mendapatkan ID challenge baru");
                }
                return new Challenge(keys.getInt(1), userId, title, theme, medium, difficulty,
                        durationDays, source, startDate, createdAt);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal menyimpan challenge", ex);
        }
    }

    @Override
    public boolean deleteById(Integer id) {
        String sql = "DELETE FROM challenges WHERE id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            return statement.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal menghapus challenge", ex);
        }
    }

    @Override
    public void update(Challenge entity) {
        // Kolom yang bisa berubah: judul (ganti nama) dan jumlah hari (tambah prompt).
        String sql = "UPDATE challenges SET title = ?, duration_days = ? WHERE id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, entity.getTitle());
            statement.setInt(2, entity.getDurationDays());
            statement.setInt(3, entity.getId());
            statement.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal mengubah challenge", ex);
        }
    }

    @Override
    public List<Challenge> findBy(Predicate<Challenge> predicate) {
        return findAll().stream().filter(predicate).toList();
    }

    private List<Challenge> query(String sql, Integer param, String errorMessage) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (param != null) {
                statement.setInt(1, param);
            }
            try (ResultSet rs = statement.executeQuery()) {
                List<Challenge> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(mapRow(rs));
                }
                return result;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException(errorMessage, ex);
        }
    }

    private static Challenge mapRow(ResultSet rs) throws SQLException {
        Challenge challenge = new Challenge(
                rs.getInt("id"),
                rs.getInt("user_id"),
                rs.getString("title"),
                rs.getString("theme"),
                Medium.valueOf(rs.getString("medium")),
                Difficulty.valueOf(rs.getString("difficulty")),
                rs.getInt("duration_days"),
                GenerationSource.valueOf(rs.getString("source")),
                rs.getDate("start_date").toLocalDate(),
                rs.getTimestamp("created_at").toLocalDateTime());
        challenge.setProgress(rs.getInt("total_prompts"), rs.getInt("done_prompts"));
        return challenge;
    }
}
