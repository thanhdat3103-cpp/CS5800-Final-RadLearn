package edu.cs5800.radlearn;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LearningRulesTest {
    @Test void builderRejectsMissingAnswerOption() {
        assertThrows(IllegalArgumentException.class, () -> new CaseQuestion.Builder("test","Anatomy")
                .image("view","credit").ask("Question?", "A", "B").answer(2,"Why").build());
    }

    @Test void snapshotIsIndependentAndRestoresPositionAndAnswers() {
        var s = LearningSession.start(LearningMode.EXAM, List.of("R01","R02"));
        var flow = s.mode().newWorkflow();
        flow.submit(s, s.current(), 0);
        s.go(1);
        var saved = s.snapshot();
        flow.submit(s, s.current(), 1);
        var restored = new LearningSession(saved);
        assertEquals("R02", restored.current().id());
        assertEquals(1, restored.score());
        assertFalse(restored.answers().containsKey("R02"));
    }

    @Test void studyLocksAnswerAndExamAllowsRevisionUntilFinish() {
        var study = LearningSession.start(LearningMode.STUDY, List.of("R01"));
        var practice = study.mode().newWorkflow();
        practice.submit(study, study.current(), 1);
        assertThrows(IllegalStateException.class, () -> practice.submit(study, study.current(), 0));
        var exam = LearningSession.start(LearningMode.EXAM, List.of("R01","R02"));
        var flow = exam.mode().newWorkflow();
        flow.submit(exam, exam.current(), 1);
        flow.submit(exam, exam.current(), 0);
        exam.finish();
        exam.finish();
        assertEquals(1, exam.score());
        assertThrows(IllegalStateException.class, () -> flow.submit(exam, exam.current(), 1));
    }

    @Test void adaptiveRanksUnseenCasesByWeaknessWithStableTies() {
        var past = LearningSession.start(LearningMode.STUDY, List.of("R01","R03"));
        var flow = past.mode().newWorkflow();
        flow.submit(past, past.current(), 0);
        past.go(1);
        flow.submit(past, past.current(), 0);
        var strategy = new WeakTopicFirst();
        var ranked = strategy.select(List.of(past.snapshot()));
        assertEquals("R04", ranked.get(0));
        assertTrue(ranked.indexOf("R02") < ranked.indexOf("R03"));
        assertTrue(ranked.indexOf("R03") < ranked.indexOf("R01"));
        assertEquals(Catalogue.ALL.stream().map(CaseQuestion::id).sorted().toList(), strategy.select(List.of()));
    }

    @Test void everyCaseHasABundledImageAndSource() {
        assertEquals(22, Catalogue.ALL.size());
        assertEquals(20, Catalogue.ALL.stream().map(CaseQuestion::image).distinct().count());
        for (var q : Catalogue.ALL) {
            assertNotNull(getClass().getResource("/static" + q.image()));
            assertFalse(q.credit().isBlank());
            assertTrue(q.source().startsWith("https://commons.wikimedia.org/"));
        }
    }
}
