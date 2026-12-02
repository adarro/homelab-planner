package io.truthencode.homelab.persistence;

import io.truthencode.homelab.domain.LabEntity;
import io.truthencode.homelab.domain.LabEntityRepository;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class JdbcLabEntityRepository implements LabEntityRepository {
    private final DataSource dataSource;
    private final ObjectMapper objectMapper;

    public JdbcLabEntityRepository(DataSource dataSource, ObjectMapper objectMapper) {
        this.dataSource = dataSource;
        this.objectMapper = objectMapper;
    }

    @Override
    public List<LabEntity> findAll() {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement("select payload from lab_entities order by id");
             ResultSet resultSet = statement.executeQuery()) {
            List<LabEntity> entities = new ArrayList<>();
            while (resultSet.next()) {
                entities.add(decode(resultSet.getString("payload")));
            }
            return entities;
        } catch (SQLException exception) {
            throw new IllegalStateException("Unable to read homelab entities.", exception);
        }
    }

    @Override
    public LabEntity findById(String id) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement("select payload from lab_entities where id = ?")) {
            statement.setString(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? decode(resultSet.getString("payload")) : null;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Unable to read homelab entity.", exception);
        }
    }

    @Override
    public LabEntity save(LabEntity entity) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                 "merge into lab_entities (id, payload) key (id) values (?, ?)")) {
            statement.setString(1, entity.getId());
            statement.setString(2, encode(entity));
            statement.executeUpdate();
            return entity;
        } catch (SQLException exception) {
            throw new IllegalStateException("Unable to save homelab entity.", exception);
        }
    }

    @Override
    public void deleteById(String id) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement("delete from lab_entities where id = ?")) {
            statement.setString(1, id);
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new IllegalStateException("Unable to delete homelab entity.", exception);
        }
    }

    private LabEntity decode(String payload) {
        try {
            return objectMapper.readValue(payload, LabEntity.class);
        } catch (JacksonException exception) {
            throw new IllegalStateException("Stored homelab entity data is invalid.", exception);
        }
    }

    private String encode(LabEntity entity) {
        try {
            return objectMapper.writeValueAsString(entity);
        } catch (JacksonException exception) {
            throw new IllegalStateException("Unable to serialize homelab entity.", exception);
        }
    }
}
