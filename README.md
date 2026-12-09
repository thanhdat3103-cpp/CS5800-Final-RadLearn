# RadLearn

A single-user chest radiography learning application for CS 5800 Part 1. One Spring Boot process serves HTML and image files, grades answers, and stores sessions in a local H2 file. The bank contains 22 teaching questions on 20 radiographs covering anatomy, projection, technique, devices, lung, chest wall and pleural findings.

## Run

Use a Java 17 or newer JDK and Maven 3.9. From this directory run `mvn test` or `mvn package`. Launch the build with `java -jar target/radlearn-0.1.0.jar` and open http://127.0.0.1:8080. A prebuilt JAR is included in the enclosing download. In IntelliJ, open this directory's pom.xml as a project, select JDK 17 and run the RadLearn main class. Use this directory as the working directory each time so the app finds the same data file.

## Use cases

- **Study.** Open a chest image, choose an answer, and check it once. Read the feedback and image credit. Finish practice to review each response.
- **Exam.** Choose a 2-question, 10-question or full-length exam, then save answers, revise it, or leave it blank. Submit to reveal the key and score. A blank scores zero. A completed exam can be viewed repeatedly. Return to the home page to find an earlier session.
- **Adaptive.** Start a practice session from the home page. Unanswered cases across the learner's history come first. Within each group, sort by rising topic accuracy, then case ID. A topic without scored attempts starts at 0.5. Active exam drafts are excluded. The order is fixed for the session and saved on disk.

## Architecture

```mermaid
flowchart TD
    Browser["Browser"] --> Controller
    subgraph App["RadLearn JVM"]
        Controller["LearningController"] --> Facade["LearningFacade"]
        Facade --> Rules["LearningSession and AnswerWorkflow"]
        Rules --> Catalog["Case catalogue"]
        Facade --> Store["Snapshot persistence"]
    end
    Store --> DB[("H2 file")]
```

The controller converts form submissions into calls to the facade. The facade locks the session row for edits, applies the requested change, and saves the updated snapshot in the same transaction. A redirect reloads the saved session for rendering. The active exam HTML contains the question, candidate answers and the user's draft. Feedback is rendered after submission. Practice releases feedback on the first saved answer.

## Design patterns

All Java paths below start at `src/main/java/edu/cs5800/radlearn/`.

| Pattern | Code | Design decision |
|---|---|---|
| Factory Method | LearningMode.newWorkflow() | Each enum constant creates its answer workflow. Study and Adaptive use practice rules, Exam permits draft revisions. |
| Builder | CaseQuestion.Builder | Catalogue entries group image, prompt and answer information, and validate answer indexes when built. |
| Facade | LearningFacade | The UI starts, resumes and edits a session through one application service. |
| Strategy | CaseSelection, SequentialSelection, WeakTopicFirst | Modes select cases sequentially or from the learner's topic history. |
| Template Method | AnswerWorkflow.submit() | Validation and recording follow a single sequence. The revision policy is a hook. |
| State | LearningSession.Phase | Active and completed states implement the edit guard. Completion locks answers and navigation. |
| Memento | LearningSession.Snapshot | The session exports and restores immutable snapshots containing its order, cursor, answers and phase. |

## Tests and refactoring

`mvn test` runs the domain tests and real HTTP acceptance tests. The latter launch an embedded server, submit forms, inspect rendered HTML, retrieve a bundled image and restart the app against the same temporary H2 file. Other cases exercise adaptive selection and final-score immutability.

At the `local-baseline` tag, score calculation, feedback, review and adaptive statistics each compared an answer to the key independently. The refactor moves the null-safe rule into `CaseQuestion.isCorrect` and uses it in all four places. Run `git diff local-baseline local-refactor -- src/main` to inspect the changes.

## Image credits

| Packaged image | Creator | Source and reuse terms |
|---|---|---|
| view-01.jpg | Stillwaterising | [Chest Xray PA 3-8-2010.png](https://commons.wikimedia.org/wiki/File:Chest_Xray_PA_3-8-2010.png) · [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/) |
| view-02.jpg | Stillwaterising | [Chest Xray Lateral 3-8-2010.png](https://commons.wikimedia.org/wiki/File:Chest_Xray_Lateral_3-8-2010.png) · [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/) |

The packaged images are resized grayscale JPEGs. Original pixel orientation is preserved. The images are bundled for offline use. [Image credits for the complete bank](IMAGE_CREDITS.md) give the source, author and reuse terms for every image. Teaching keys were checked against those descriptions.

## Development

The implementation and tests were generated with an LLM using the course assignment and project design brief.

## Project materials

[Requirements, use cases and UML](docs/DESIGN.md) and [AI-assisted development record](docs/DEVELOPMENT.md).
