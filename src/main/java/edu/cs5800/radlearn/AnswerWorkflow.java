package edu.cs5800.radlearn;

abstract class AnswerWorkflow {
    final void submit(LearningSession session, CaseQuestion question, int answer) {
        session.phase().requireActive();
        if (!session.order().contains(question.id()) || answer < 0 || answer >= question.options().size()) {
            throw new IllegalArgumentException("Choose one of the available answers.");
        }
        if (!mayRevise() && session.answers().containsKey(question.id())) {
            throw new IllegalStateException("This practice answer has already been graded.");
        }
        session.record(question.id(), answer);
    }

    abstract boolean mayRevise();
    abstract boolean immediateFeedback();
}

final class PracticeWorkflow extends AnswerWorkflow {
    boolean mayRevise() { return false; }
    boolean immediateFeedback() { return true; }
}

final class ExamWorkflow extends AnswerWorkflow {
    boolean mayRevise() { return true; }
    boolean immediateFeedback() { return false; }
}
