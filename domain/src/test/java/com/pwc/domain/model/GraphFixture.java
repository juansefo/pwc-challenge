package com.pwc.domain.model;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

class GraphFixture {

    private static final Pattern OBJECT_RE  = Pattern.compile("\\{[^{}]+\\}", Pattern.DOTALL);
    private static final Pattern CCA3_RE    = Pattern.compile("\"cca3\"\\s*:\\s*\"(\\w+)\"");
    private static final Pattern BORDERS_RE = Pattern.compile("\"borders\"\\s*:\\s*\\[([^\\]]*)\\]");

    static CountryGraph load() throws IOException {
        try (var stream = GraphFixture.class.getResourceAsStream("/graph-fixture.json")) {
            String json = new String(Objects.requireNonNull(stream).readAllBytes());
            return parse(json);
        }
    }

    private static CountryGraph parse(String json) {
        Map<CountryCode, List<CountryCode>> adjacency = new HashMap<>();
        var objectMatcher = OBJECT_RE.matcher(json);

        while (objectMatcher.find()) {
            String entry    = objectMatcher.group();
            var cca3Matcher = CCA3_RE.matcher(entry);
            var bordersMatcher = BORDERS_RE.matcher(entry);

            if (!cca3Matcher.find() || !bordersMatcher.find()) continue;

            var code    =CountryCode.of(cca3Matcher.group(1));
            var borders = parseBorders(bordersMatcher.group(1));
            adjacency.put(code, borders);
        }

        return new CountryGraph(adjacency);
    }

    private static List<CountryCode> parseBorders(String raw) {
        String trimmed = raw.strip();
        if (trimmed.isEmpty()) return List.of();
        return Arrays.stream(trimmed.split(","))
                .map(s -> s.strip().replace("\"", ""))
                .filter(s -> !s.isBlank())
                .map(CountryCode::new)
                .toList();
    }
}
