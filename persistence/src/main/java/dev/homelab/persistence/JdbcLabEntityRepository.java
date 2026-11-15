package dev.homelab.persistence;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.homelab.domain.LabEntity;
import dev.homelab.domain.LabEntityRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class JdbcLabEntityRepository implements LabEntityRepository {
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public JdbcLabEntityRepository(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public List<LabEntity> findAll() {
        return jdbcTemplate.query(
            "select payload from lab_entities order by id",
            (resultSet, rowNumber) -> decode(resultSet.getString("payload"))
        );
    }

    @Override
    public LabEntity findById(String id) {
        return jdbcTemplate.query(
            "select payload from lab_entities where id = ?",
            (resultSet, rowNumber) -> decode(resultSet.getString("payload")),
            id
        ).stream().findFirst().orElse(null);
    }

    @Override
    public LabEntity save(LabEntity entity) {
        jdbcTemplate.update(
            "merge into lab_entities (id, payload) key (id) values (?, ?)",
            entity.getId(),
            encode(entity)
        );
        return entity;
    }

    @Override
    public void deleteById(String id) {
        jdbcTemplate.update("delete from lab_entities where id = ?", id);
    }

    private LabEntity decode(String payload) {
        try {
            return objectMapper.readValue(payload, LabEntity.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Stored homelab entity data is invalid.", exception);
        }
    }

    private String encode(LabEntity entity) {
        try {
            return objectMapper.writeValueAsString(entity);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to serialize homelab entity.", exception);
        }
    }
}
