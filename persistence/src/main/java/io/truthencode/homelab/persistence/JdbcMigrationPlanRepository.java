package io.truthencode.homelab.persistence;

import io.truthencode.homelab.domain.MigrationPlan;
import io.truthencode.homelab.domain.MigrationPlanRepository;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class JdbcMigrationPlanRepository implements MigrationPlanRepository {
    private final DataSource dataSource;
    private final ObjectMapper objectMapper;

    public JdbcMigrationPlanRepository(DataSource dataSource, ObjectMapper objectMapper) {
        this.dataSource = dataSource;
        this.objectMapper = objectMapper;
    }

    @Override
    public List<MigrationPlan> findAll() {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement("select payload from migration_plans order by id");
             ResultSet resultSet = statement.executeQuery()) {
            List<MigrationPlan> plans = new ArrayList<>();
            while (resultSet.next()) {
                plans.add(decode(resultSet.getString("payload")));
            }
            return plans;
        } catch (SQLException exception) {
            throw new IllegalStateException("Unable to read migration plans.", exception);
        }
    }

    @Override
    public MigrationPlan findById(String id) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement("select payload from migration_plans where id = ?")) {
            statement.setString(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? decode(resultSet.getString("payload")) : null;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Unable to read migration plan.", exception);
        }
    }

    @Override
    public MigrationPlan save(MigrationPlan plan) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                 "merge into migration_plans (id, payload) key (id) values (?, ?)")) {
            statement.setString(1, plan.getId());
            statement.setString(2, encode(plan));
            statement.executeUpdate();
            return plan;
        } catch (SQLException exception) {
            throw new IllegalStateException("Unable to save migration plan.", exception);
        }
    }

    @Override
    public void deleteById(String id) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement("delete from migration_plans where id = ?")) {
            statement.setString(1, id);
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new IllegalStateException("Unable to delete migration plan.", exception);
        }
    }

    private MigrationPlan decode(String payload) {
        try {
            return objectMapper.readValue(payload, MigrationPlan.class);
        } catch (JacksonException exception) {
            throw new IllegalStateException("Stored migration plan data is invalid.", exception);
        }
    }

    private String encode(MigrationPlan plan) {
        try {
            return objectMapper.writeValueAsString(plan);
        } catch (JacksonException exception) {
            throw new IllegalStateException("Unable to serialize migration plan.", exception);
        }
    }
}
