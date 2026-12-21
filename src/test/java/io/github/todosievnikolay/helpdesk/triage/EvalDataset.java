package io.github.todosievnikolay.helpdesk.triage;

import io.github.todosievnikolay.helpdesk.ticket.Category;
import io.github.todosievnikolay.helpdesk.ticket.Priority;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;

/** Loads the labelled tickets and scores a classifier against them. Shared by the offline and the LLM evaluation. */
final class EvalDataset {

    record Example(Category category, Priority priority, TicketContent ticket) {
    }

    record Report(int total, int categoryHits, int priorityHits, List<String> misses) {

        double categoryAccuracy() {
            return (double) categoryHits / total;
        }

        double priorityAccuracy() {
            return (double) priorityHits / total;
        }

        String describe(String name) {
            StringBuilder out = new StringBuilder("%n=== %s: category %.0f%%, priority %.0f%% on %d tickets ===%n"
                    .formatted(name, 100 * categoryAccuracy(), 100 * priorityAccuracy(), total));
            misses.forEach(miss -> out.append("  ").append(miss).append(System.lineSeparator()));
            return out.toString();
        }
    }

    private EvalDataset() {
    }

    static List<Example> load() {
        var stream = EvalDataset.class.getResourceAsStream("/eval/triage-eval.csv");
        if (stream == null) {
            throw new IllegalStateException("eval/triage-eval.csv not found on the test classpath");
        }
        List<Example> examples = new ArrayList<>();
        try (var reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                String[] columns = line.split("\\|", 4);
                examples.add(new Example(Category.valueOf(columns[0]), Priority.valueOf(columns[1]),
                        new TicketContent(columns[2], columns[3])));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return examples;
    }

    static Report evaluate(List<Example> examples, Function<TicketContent, TriageResult> classifier) {
        int categoryHits = 0;
        int priorityHits = 0;
        List<String> misses = new ArrayList<>();
        Map<String, Integer> confusion = new TreeMap<>();
        for (Example example : examples) {
            TriageResult result = classifier.apply(example.ticket());
            boolean categoryOk = result.category() == example.category();
            boolean priorityOk = result.priority() == example.priority();
            categoryHits += categoryOk ? 1 : 0;
            priorityHits += priorityOk ? 1 : 0;
            if (!categoryOk) {
                confusion.merge(example.category() + " -> " + result.category(), 1, Integer::sum);
                misses.add("category %s, expected %s: %s".formatted(result.category(), example.category(), example.ticket().subject()));
            }
        }
        confusion.forEach((pair, count) -> misses.add("confusion " + pair + ": " + count));
        return new Report(examples.size(), categoryHits, priorityHits, misses);
    }
}
