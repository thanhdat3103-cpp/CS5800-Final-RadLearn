package edu.cs5800.radlearn;

import java.util.*;

class LearningSession {
    enum Phase {
        ACTIVE { void requireActive() {} },
        COMPLETED { void requireActive() { throw new IllegalStateException("This session is complete."); } };
        abstract void requireActive();
    }

    record Snapshot(UUID id, LearningMode mode, List<String> order, int position, Map<String,Integer> answers, Phase phase) {
        Snapshot {
            order = List.copyOf(order);
            answers = Map.copyOf(answers);
        }
    }

    private final UUID id;
    private final LearningMode mode;
    private final List<String> order;
    private int position;
    private final Map<String,Integer> answers;
    private Phase phase;

    LearningSession(Snapshot saved) {
        id = saved.id(); mode = saved.mode(); order = saved.order(); position = saved.position();
        answers = new HashMap<>(saved.answers()); phase = saved.phase();
    }

    static LearningSession start(LearningMode mode, List<String> order) {
        return new LearningSession(new Snapshot(UUID.randomUUID(), mode, order, 0, Map.of(), Phase.ACTIVE));
    }

    Snapshot snapshot() { return new Snapshot(id, mode, order, position, answers, phase); }
    UUID id() { return id; }
    LearningMode mode() { return mode; }
    Phase phase() { return phase; }
    List<String> order() { return order; }
    Map<String,Integer> answers() { return Collections.unmodifiableMap(answers); }
    CaseQuestion current() { return Catalogue.get(order.get(position)); }
    void record(String question, int answer) { answers.put(question, answer); }
    void go(int index) {
        phase.requireActive();
        if (index < 0 || index >= order.size()) throw new IllegalArgumentException("Unknown question.");
        position = index;
    }
    void finish() { phase = Phase.COMPLETED; }

    int score() {
        return (int) order.stream().filter(id -> Objects.equals(answers.get(id), Catalogue.get(id).key())).count();
    }
}
