package edu.cs5800.radlearn;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;
import java.util.function.Consumer;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
public class LearningFacade {
    private final JdbcTemplate db;
    private final ObjectMapper json;

    LearningFacade(JdbcTemplate db, ObjectMapper json) { this.db = db; this.json = json; }

    private String encode(LearningSession session) {
        try { return json.writeValueAsString(session.snapshot()); }
        catch (JsonProcessingException e) { throw new IllegalStateException("Could not save session", e); }
    }
    private LearningSession decode(String payload) {
        try { return new LearningSession(json.readValue(payload, LearningSession.Snapshot.class)); }
        catch (JsonProcessingException e) { throw new IllegalStateException("Could not restore session", e); }
    }

    List<LearningSession.Snapshot> history() {
        return db.query("select payload from sessions order by created_at desc, id",
                (rs, n) -> decode(rs.getString(1)).snapshot());
    }

    @Transactional
    public UUID start(LearningMode mode) { return start(mode, 2); }

    @Transactional
    public UUID start(LearningMode mode, int size) {
        if (mode == LearningMode.EXAM && (size < 1 || size > Catalogue.ALL.size())) {
            throw new IllegalArgumentException("Choose an exam length within the case bank.");
        }
        CaseSelection selection = switch (mode) {
            case ADAPTIVE -> new WeakTopicFirst();
            case EXAM -> new SequentialSelection(size);
            case STUDY -> new SequentialSelection(Catalogue.ALL.size());
        };
        var session = LearningSession.start(mode, selection.select(mode == LearningMode.ADAPTIVE ? history() : List.of()));
        db.update("insert into sessions(id,payload) values (?,?)", session.id(), encode(session));
        return session.id();
    }

    private LearningSession fetch(UUID id, boolean lock) {
        return db.query("select payload from sessions where id=?" + (lock ? " for update" : ""),
                (rs, n) -> decode(rs.getString(1)), id).stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Unknown session"));
    }
    LearningSession resume(UUID id) { return fetch(id, false); }
    private void change(UUID id, Consumer<LearningSession> operation) {
        var session = fetch(id, true);
        operation.accept(session);
        db.update("update sessions set payload=? where id=?", encode(session), id);
    }

    @Transactional
    public void answer(UUID id, String questionId, int choice) {
        change(id, s -> {
            if (!s.current().id().equals(questionId)) throw new IllegalStateException("The open question has changed.");
            s.mode().newWorkflow().submit(s, s.current(), choice);
        });
    }
    @Transactional
    public void go(UUID id, int index) { change(id, s -> s.go(index)); }
    @Transactional
    public void finish(UUID id) { change(id, LearningSession::finish); }
}
