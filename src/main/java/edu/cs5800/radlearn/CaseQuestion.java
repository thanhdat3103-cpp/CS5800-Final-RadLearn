package edu.cs5800.radlearn;

import java.util.List;
import java.util.Objects;

public record CaseQuestion(String id, String topic, String image, String prompt,
                           List<String> options, int key, String explanation, String source, String credit) {
    public CaseQuestion {
        options = List.copyOf(options);
        for (String value : List.of(id, topic, image, prompt, explanation, source, credit)) {
            if (value.isBlank()) throw new IllegalArgumentException("Empty case field");
        }
        if (options.size() < 2 || options.stream().anyMatch(String::isBlank)
                || options.stream().distinct().count() != options.size() || key < 0 || key >= options.size()) {
            throw new IllegalArgumentException("Invalid choices or answer key");
        }
    }

    public boolean isCorrect(Integer choice) { return choice != null && choice == key; }

    public static class Builder {
        private final String id, topic;
        private String image, source, prompt, explanation;
        private List<String> options;
        private String credit = "Stillwaterising, CC0 1.0";
        private int key = -1;

        public Builder(String id, String topic) { this.id = id; this.topic = topic; }
        public Builder image(String path, String credit) { image = path; source = credit; return this; }
        public Builder credit(String text) { credit = text; return this; }
        public Builder ask(String text, String... choices) {
            prompt = text; options = List.of(choices); return this;
        }
        public Builder answer(int index, String why) { key = index; explanation = why; return this; }
        public CaseQuestion build() {
            return new CaseQuestion(id, topic, image, prompt, Objects.requireNonNull(options), key, explanation, source, credit);
        }
    }
}
