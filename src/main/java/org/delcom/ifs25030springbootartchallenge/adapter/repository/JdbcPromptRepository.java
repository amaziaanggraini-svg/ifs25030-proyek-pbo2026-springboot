package org.delcom.ifs25030springbootartchallenge.adapter.repository;

import org.delcom.ifs25030springbootartchallenge.domain.entity.Palette;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Prompt;
import org.delcom.ifs25030springbootartchallenge.domain.generation.GeneratedPrompt;
import org.delcom.ifs25030springbootartchallenge.domain.repository.IPromptRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/** Repository prompt berbasis JDBC. */
public class JdbcPromptRepository implements IPromptRepository {

    private static final String COLUMNS =
            "id, challenge_id, day_number, prompt_text, mood, medium, composition, palette, twist, locked, "
                    + "done, artwork_path, done_at";

    private final DataSource dataSource;

    public JdbcPromptRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<Prompt> findAll() {
        return query("SELECT " + COLUMNS + " FROM prompts ORDER BY id", null, "Gagal membaca daftar prompt");
    }

    @Override
    public List<Prompt> findByChallengeId(int challengeId) {
        return query("SELECT " + COLUMNS + " FROM prompts WHERE challenge_id = ? ORDER BY day_number",
                challengeId, "Gagal membaca prompt challenge");
    }

    @Override
    public Optional<Prompt> findById(Integer id) {
        return query("SELECT " + COLUMNS + " FROM prompts WHERE id = ?", id, "Gagal membaca prompt")
                .stream().findFirst();
    }

    @Override
    public Prompt save(Prompt entity) {
        saveAll(entity.getChallengeId(), List.of(new GeneratedPrompt(
                entity.getDayNumber(), entity.getText(), entity.getMood(), entity.getMedium(),
                entity.getComposition(), entity.getPalette(), entity.getTwist())));
        return findByChallengeId(entity.getChallengeId()).stream()
                .filter(p -> p.getDayNumber() == entity.getDayNumber())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Gagal membaca prompt yang baru disimpan"));
    }

    @Override
    public void saveAll(int challengeId, List<GeneratedPrompt> prompts) {
        String sql = """
                INSERT INTO prompts (challenge_id, day_number, prompt_text, mood, medium, composition,
                                     palette, twist, done, locked)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, FALSE, FALSE)
                """;
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                for (GeneratedPrompt prompt : prompts) {
                    statement.setInt(1, challengeId);
                    statement.setInt(2, prompt.day());
                    statement.setString(3, prompt.text());
                    statement.setString(4, prompt.mood());
                    statement.setString(5, prompt.medium());
                    statement.setString(6, prompt.composition());
                    statement.setString(7, Palette.format(prompt.palette()));
                    statement.setString(8, prompt.twist());
                    statement.addBatch();
                }
                statement.executeBatch();
                connection.commit();
            } catch (SQLException ex) {
                connection.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal menyimpan prompt", ex);
        }
    }

    @Override
    public boolean deleteById(Integer id) {
        String sql = "DELETE FROM prompts WHERE id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            return statement.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal menghapus prompt", ex);
        }
    }

    @Override
    public void update(Prompt entity) {
        String sql = """
                UPDATE prompts
                SET prompt_text = ?, mood = ?, medium = ?, composition = ?, palette = ?, twist = ?,
                    locked = ?, done = ?, artwork_path = ?, done_at = ?
                WHERE id = ?
                """;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, entity.getText());
            statement.setString(2, entity.getMood());
            statement.setString(3, entity.getMedium());
            statement.setString(4, entity.getComposition());
            statement.setString(5, Palette.format(entity.getPalette()));
            statement.setString(6, entity.getTwist());
            statement.setBoolean(7, entity.isLocked());
            statement.setBoolean(8, entity.isDone());
            statement.setString(9, entity.getArtworkPath());
            if (entity.getDoneAt() == null) {
                statement.setNull(10, Types.TIMESTAMP);
            } else {
                statement.setTimestamp(10, Timestamp.valueOf(entity.getDoneAt()));
            }
            statement.setInt(11, entity.getId());
            statement.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal mengubah prompt", ex);
        }
    }

    @Override
    public List<Prompt> findBy(Predicate<Prompt> predicate) {
        return findAll().stream().filter(predicate).toList();
    }

    private List<Prompt> query(String sql, Integer param, String errorMessage) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (param != null) {
                statement.setInt(1, param);
            }
            try (ResultSet rs = statement.executeQuery()) {
                List<Prompt> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(mapRow(rs));
                }
                return result;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException(errorMessage, ex);
        }
    }

    private static Prompt mapRow(ResultSet rs) throws SQLException {
        Timestamp doneAt = rs.getTimestamp("done_at");
        LocalDateTime doneTime = doneAt == null ? null : doneAt.toLocalDateTime();
        return new Prompt(
                rs.getInt("id"),
                rs.getInt("challenge_id"),
                rs.getInt("day_number"),
                rs.getString("prompt_text"),
                rs.getString("mood"),
                rs.getString("medium"),
                rs.getString("composition"),
                Palette.parse(rs.getString("palette")),
                rs.getString("twist"),
                rs.getBoolean("locked"),
                rs.getBoolean("done"),
                rs.getString("artwork_path"),
                doneTime);
    }
}
