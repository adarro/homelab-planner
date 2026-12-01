package dev.homelab.persistence;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.homelab.domain.MigrationPlan;
import dev.homelab.domain.MigrationPlanRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class JdbcMigrationPlanRepository implements MigrationPlanRepository {
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public JdbcMigrationPlanRepository(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public List<MigrationPlan> findAll() {
        return jdbcTemplate.query(
            "select payload from migration_plans order by id",
            (resultSet, rowNumber) -> decode(resultSet.getString("payload"))
        );
    }

    @Override
    public MigrationPlan findById(String id) {
        return jdbcTemplate.query(
            "select payload from migration_plans where id = ?",
            (resultSet, rowNumber) -> decode(resultSet.getString("payload")),
            id
        ).stream().findFirst().orElse(null);
    }

    @Override
    public MigrationPlan save(MigrationPlan plan) {
        jdbcTemplate.update(
            "merge into migration_plans (id, payload) key (id) values (?, ?)",
            plan.getId(),
            encode(plan)
        );
        return plan;
    }

    @Override
    public void deleteById(String id) {
        jdbcTemplate.update("delete from migration_plans where id = ?", id);
    }

    private MigrationPlan decode(String payload) {
        try {
            return objectMapper.readValue(payload, MigrationPlan.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Stored migration plan data is invalid.", exception);
        }
    }

    private String encode(MigrationPlan plan) {
        try {
            return objectMapper.writeValueAsString(plan);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to serialize migration plan.", exception);
        }
    }
}
