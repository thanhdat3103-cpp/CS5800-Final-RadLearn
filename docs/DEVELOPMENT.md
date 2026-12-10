# Development notes

## Exam and practice requirements

Codex generated the initial application and tests from the [implementation brief](PROMPTS.md). Two requirements shaped the grading and persistence code.

> In Exam, the learner saves and revises answers until submission, then sees one final score.

> Save a draft answer, close the app, restart using the same data directory and resume.

A draft stores the question order, current position and selected answers in H2. Exam feedback becomes available on submission. The restart test saves one correct answer in a two-question exam, reopens the same database and submits the exam with the other answer blank. The expected score is 1/2. [HTTP acceptance tests](../src/test/java/edu/cs5800/radlearn/WebAcceptanceTest.java)

## Grading change

The baseline checked an answer against its key in four places. The refactor moved that check into `CaseQuestion.isCorrect`, so feedback, review, scores and adaptive practice treat an unanswered question the same way. [Changes from baseline to refactor](https://github.com/thanhdat3103-cpp/CS5800-Final-RadLearn/compare/local-baseline...local-refactor)
