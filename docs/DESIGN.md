# RadLearn design
A learner uses one computer to practise chest radiography. A browser sends forms to one Spring Boot application. That JVM owns the catalogue, image files, session rules, HTML rendering and a local H2 file. There is no remote dependency when a prebuilt JAR runs.

| Use case | User action | Required outcome |
|---|---|---|
| Study | Select an image, choose an answer and check it | Show an explanation and credit. Count one attempt per question. |
| Exam | Save or revise answers, close the program, reopen and submit | Restore the same draft and question. Suppress feedback while active. Grade blanks as zero and lock the terminal score. |
| Adaptive | Start practice after graded attempts | Select unseen items first. Within that group, weaker topics precede stronger ones. Break ties by case ID. |
| Review | Open a completed session | Show the submitted answer, key, explanation and image source. |

## Class diagram
```mermaid
classDiagram
    LearningController --> LearningFacade
    LearningFacade --> LearningSession
    LearningFacade --> CaseSelection
    SequentialSelection ..|> CaseSelection
    WeakTopicFirst ..|> CaseSelection
    LearningSession --> Snapshot
    LearningSession --> Phase
    LearningMode ..> AnswerWorkflow
    PracticeWorkflow --|> AnswerWorkflow
    ExamWorkflow --|> AnswerWorkflow
    AnswerWorkflow --> LearningSession
    AnswerWorkflow --> CaseQuestion
```

## Request sequence
```mermaid
sequenceDiagram
    actor Learner
    participant Web as LearningController
    participant F as LearningFacade
    participant S as LearningSession
    participant DB as H2
    Learner->>Web: Save answer
    Web->>F: answer
    F->>DB: Lock row and read snapshot
    F->>S: Restore session and submit via mode workflow
    S-->>F: Updated session
    F->>DB: Save snapshot and commit
    Web-->>Learner: Redirect to session
    Learner->>Web: Reload saved question
    Web-->>Learner: HTML with feedback when permitted
```

An exam created before the catalogue expansion retains its saved case order. The grade uses the question identifiers in that session. The case bank JSON is a server-side resource. Each question is validated before use. See the README pattern table and IMAGE_CREDITS.md.
