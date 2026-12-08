package edu.cs5800.radlearn;

import java.util.*;

interface CaseSelection {
    List<String> select(List<LearningSession.Snapshot> history);
}

final class SequentialSelection implements CaseSelection {
    private final int size;
    SequentialSelection(int size) { this.size = size; }
    public List<String> select(List<LearningSession.Snapshot> history) {
        return Catalogue.ALL.stream().limit(size).map(CaseQuestion::id).toList();
    }
}

final class WeakTopicFirst implements CaseSelection {
    public List<String> select(List<LearningSession.Snapshot> history) {
        Map<String,IntSummaryStatistics> accuracy = new HashMap<>();
        Set<String> seen = new HashSet<>();
        for (var session : history) {
            if (session.mode() == LearningMode.EXAM && session.phase() == LearningSession.Phase.ACTIVE) continue;
            session.answers().forEach((id, answer) -> {
                var question = Catalogue.get(id);
                seen.add(id);
                accuracy.computeIfAbsent(question.topic(), k -> new IntSummaryStatistics())
                        .accept(question.isCorrect(answer) ? 1 : 0);
            });
        }
        return Catalogue.ALL.stream()
                .sorted(Comparator.comparing((CaseQuestion q) -> seen.contains(q.id()))
                        .thenComparingDouble(q -> accuracy.containsKey(q.topic()) ? accuracy.get(q.topic()).getAverage() : 0.5)
                        .thenComparing(CaseQuestion::id))
                .map(CaseQuestion::id).toList();
    }
}
