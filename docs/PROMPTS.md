# RadLearn implementation instructions

The following project-specific instructions are reproduced from the December 8 design brief used for generation. The proposed names and diagrams below describe the starting design. See [the implemented design](DESIGN.md) for the resulting classes and [the development notes](DEVELOPMENT.md) for the refactor.

## Application brief

**User and goal.** A learner practices reading chest radiographs, takes a short exam and reviews missed questions. A single Java application owns the case catalogue, sessions, answers and progress. Use an initial target of 20–30 curated cases, with source, reuse terms and attribution recorded for every image. Each question needs a reviewed answer and teaching explanation. The case bank is educational and contains no patient identifiers.

**Proposed stack.** Java 17, Maven, Spring Boot, server-rendered pages, H2 file storage and JUnit 5. The image files ship with the application so a classroom demo can run offline.

**Use cases.** In Study, the learner answers once, sees the explanation and can review mistakes. In Exam, the learner saves and revises answers until submission, then sees one final score. In Adaptive practice, the next unseen case prioritizes the learner’s weakest topic using a documented tie rule. The learner can close and resume an unfinished session.

### UML component view

```mermaid
flowchart TB
    Learner["Learner browser"]
    subgraph App["RadLearn · one deployable application"]
        UI["Web controller and views"]
        Facade["LearningFacade"]
        Domain["Session, mode and grading rules"]
        Catalogue["Case catalogue and local images"]
        Store["Session and progress repository"]
        UI --> Facade
        Facade --> Domain
        Facade --> Catalogue
        Facade --> Store
    end
    Learner --> UI
    Store --> Db[("Local H2 file")]
```

### Proposed pattern-to-code map

| Pattern | Proposed implementation | Observable reason |
|---|---|---|
| Factory Method | The shared session-start flow calls a creator’s overridable createSession method. Study, Exam and Adaptive creators supply their respective session products. | Adding a mode can reuse the same case loading and persistence steps. |
| Builder | CaseQuestion.Builder sets image credit, options, answer and explanation, then validates the complete object. | An answer referencing a missing option is rejected before the catalogue is usable. |
| Facade | LearningFacade coordinates start, submitAnswer, finish and resume. | Web controllers call the same application operations as acceptance-test clients. |
| Strategy | SequentialSelection and WeakTopicFirst implement CaseSelection. | The next-case rule can change while recording and scoring stay the same. |
| Template Method | A final AnswerWorkflow.submit method validates, records and invokes the mode’s feedback hook. | Study releases feedback immediately. Exam defers it until final submission. |
| State | Active and Completed session states decide whether an answer can change. | An attempt to edit a completed exam has no effect on its score. |
| Memento | A SessionSnapshot captures ordered case IDs, position, answers, mode and state. The session restores itself from the snapshot. | Resume restores the same question and draft answers after restart. |

### Acceptance examples

| ID | Given / when | Expected observation |
|---|---|---|
| M1 | Open a Study case, view its image and answer incorrectly. | The teaching explanation and image credit appear. The attempt is counted once. |
| M2 | Answer one of two exam questions correctly, leave one blank, then finish. | The exam shows 1/2. Before submission the answer key is absent from both the page and response payload. A second finish preserves the same result. |
| M3 | Save a draft answer, close the app, restart using the same data directory and resume. | The same session, question order and draft answer are restored. |
| M4 | Seed unequal topic scores and start Adaptive practice with an unseen case in the weakest topic. | The first choice comes from that topic. An exhausted topic falls back to another unseen case. |

Unit targets include snapshot round-trips, tie-breaking, invalid catalogue entries, score calculation with an unanswered question, and transitions after submission. The browser acceptance test should use the normal web entry point and a fresh temporary data directory.

## Shared refactoring instruction

> Preserve a runnable generated version of each app. Pick a specific design weakness after inspecting the code. For example, moving feedback policy from a controller into an answer workflow would be worth documenting if the initial version actually contains that branch. Link the before/after methods and rerun the same observable scenario. Record the change that actually took place.

## Implementation outcome

The implemented factory is `LearningMode.newWorkflow()`. The restart scenario runs against a temporary H2 file in [WebAcceptanceTest](../src/test/java/edu/cs5800/radlearn/WebAcceptanceTest.java). After generation, the grading check moved to `CaseQuestion.isCorrect`.
