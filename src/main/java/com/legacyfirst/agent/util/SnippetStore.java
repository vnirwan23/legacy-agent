package com.legacyfirst.agent.util;

import com.legacyfirst.agent.model.MigrationReport;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe in-memory store for migration reports.
 * Replace with a database (e.g., H2/PostgreSQL) for production use.
 */
@Component
public class SnippetStore {

    private final ConcurrentHashMap<String, MigrationReport> store = new ConcurrentHashMap<>();

    public String generateId() {
        return UUID.randomUUID().toString();
    }

    public void save(String snippetId, MigrationReport report) {
        store.put(snippetId, report);
    }

    public Optional<MigrationReport> findById(String snippetId) {
        return Optional.ofNullable(store.get(snippetId));
    }

    public boolean exists(String snippetId) {
        return store.containsKey(snippetId);
    }
}
