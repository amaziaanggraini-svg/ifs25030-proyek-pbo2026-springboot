package org.delcom.ifs25030springbootartchallenge.adapter.repository;

import org.delcom.ifs25030springbootartchallenge.domain.entity.Difficulty;
import org.delcom.ifs25030springbootartchallenge.domain.entity.GenerationSource;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Medium;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Semua repository membungkus SQLException sebagai IllegalStateException. */
class JdbcFailureTest {

    private static DataSource broken() throws SQLException {
        DataSource dataSource = mock(DataSource.class);
        when(dataSource.getConnection()).thenThrow(new SQLException("mati"));
        return dataSource;
    }

    @Test
    void schemaInitializer() throws Exception {
        DataSource dataSource = broken();
        assertThrows(IllegalStateException.class, () -> SchemaInitializer.initialize(dataSource));
    }

    @Test
    void challengeRepository() throws Exception {
        JdbcChallengeRepository repository = new JdbcChallengeRepository(broken());
        assertThrows(IllegalStateException.class, repository::findAll);
        assertThrows(IllegalStateException.class, () -> repository.findByUserId(1));
        assertThrows(IllegalStateException.class, () -> repository.findById(1));
        assertThrows(IllegalStateException.class, () -> repository.deleteById(1));
        assertThrows(IllegalStateException.class, () -> repository.save(1, "t", "x", Medium.ANY,
                Difficulty.EASY, 1, GenerationSource.AI, LocalDate.now()));
    }

    @Test
    void promptRepository() throws Exception {
        JdbcPromptRepository repository = new JdbcPromptRepository(broken());
        assertThrows(IllegalStateException.class, repository::findAll);
        assertThrows(IllegalStateException.class, () -> repository.findByChallengeId(1));
        assertThrows(IllegalStateException.class, () -> repository.findById(1));
        assertThrows(IllegalStateException.class, () -> repository.deleteById(1));
        assertThrows(IllegalStateException.class, () -> repository.saveAll(1, List.of()));
        assertThrows(IllegalStateException.class, () -> repository.update(
                new org.delcom.ifs25030springbootartchallenge.domain.entity.Prompt(1, 1, 1, "t", List.of(), null, false, null, null)));
    }
}
