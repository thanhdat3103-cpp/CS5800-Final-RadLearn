package edu.cs5800.radlearn;

import java.util.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class LearningController {
    private final LearningFacade learning;
    LearningController(LearningFacade learning) { this.learning = learning; }

    @GetMapping("/")
    String home(Model model) {
        model.addAttribute("history", learning.history());
        model.addAttribute("count", Catalogue.ALL.size());
        model.addAttribute("images", Catalogue.ALL.stream().map(CaseQuestion::image).distinct().count());
        return "home";
    }

    @PostMapping("/sessions")
    String start(@RequestParam LearningMode mode, @RequestParam(defaultValue="2") int size) {
        return redirect(learning.start(mode, size));
    }

    public record Review(String id, String prompt, String choice, String correct, String why, String source, boolean right) {}

    @GetMapping("/sessions/{id}")
    String session(@PathVariable UUID id, Model model) {
        var session = learning.resume(id);
        var saved = session.snapshot();
        var question = session.current();
        var choice = saved.answers().get(question.id());
        boolean done = saved.phase() == LearningSession.Phase.COMPLETED;
        model.addAttribute("s", saved);
        model.addAttribute("q", question);
        model.addAttribute("choice", choice);
        model.addAttribute("done", done);
        model.addAttribute("feedback", choice != null && saved.mode().newWorkflow().immediateFeedback());
        if (done) {
            model.addAttribute("score", session.score());
            model.addAttribute("reviews", saved.order().stream().map(key -> {
                var q = Catalogue.get(key);
                Integer a = saved.answers().get(key);
                return new Review(key, q.prompt(), a == null ? "Unanswered" : q.options().get(a),
                        q.options().get(q.key()), q.explanation(), q.source(), q.isCorrect(a));
            }).toList());
        }
        return "session";
    }

    @PostMapping("/sessions/{id}/answers")
    String answer(@PathVariable UUID id, @RequestParam String question, @RequestParam int choice) {
        learning.answer(id, question, choice); return redirect(id);
    }
    @PostMapping("/sessions/{id}/position")
    String go(@PathVariable UUID id, @RequestParam int index) { learning.go(id, index); return redirect(id); }

    @PostMapping("/sessions/{id}/finish")
    String finish(@PathVariable UUID id) { learning.finish(id); return redirect(id); }

    private String redirect(UUID id) { return "redirect:/sessions/" + id; }

    @ExceptionHandler(IllegalStateException.class)
    @ResponseStatus(org.springframework.http.HttpStatus.CONFLICT)
    @ResponseBody String conflict(IllegalStateException e) { return e.getMessage(); }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(org.springframework.http.HttpStatus.BAD_REQUEST)
    @ResponseBody String invalid(IllegalArgumentException e) { return e.getMessage(); }
}
