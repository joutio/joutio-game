package com.joutio.game.infrastructure.out.persistence.adapter;

import com.joutio.game.domain.port.out.ListVersionPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class ListVersionAdapter implements ListVersionPort {

    private final JdbcTemplate jdbc;

    public ListVersionAdapter(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional
    public long increment(String list, String ownerId) {
        Long version = jdbc.queryForObject("""
                INSERT INTO list_version (list, owner_id, version) VALUES (?, ?, 1)
                ON CONFLICT (list, owner_id) DO UPDATE SET version = list_version.version + 1
                RETURNING version""", Long.class, list, ownerId);
        return version == null ? 0 : version;
    }

    @Override
    @Transactional(readOnly = true)
    public long current(String list, String ownerId) {
        List<Long> rows = jdbc.queryForList("SELECT version FROM list_version WHERE list = ? AND owner_id = ?",
                Long.class, list, ownerId);
        return rows.isEmpty() ? 0 : rows.getFirst();
    }
}
