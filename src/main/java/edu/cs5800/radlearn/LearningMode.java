package edu.cs5800.radlearn;

public enum LearningMode {
    STUDY {
        AnswerWorkflow newWorkflow() { return new PracticeWorkflow(); }
    },
    EXAM {
        AnswerWorkflow newWorkflow() { return new ExamWorkflow(); }
    },
    ADAPTIVE {
        AnswerWorkflow newWorkflow() { return new PracticeWorkflow(); }
    };

    abstract AnswerWorkflow newWorkflow();
}
