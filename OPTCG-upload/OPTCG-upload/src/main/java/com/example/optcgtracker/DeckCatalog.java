package com.example.optcgtracker;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Component
public class DeckCatalog {

    private final Set<String> decks = new LinkedHashSet<>();

    public DeckCatalog() {
        try (BufferedReader r = new BufferedReader(new InputStreamReader(
                new ClassPathResource("decks.txt").getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                line = line.trim();
                if (!line.isEmpty()) decks.add(line);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read decks.txt", e);
        }
    }

    public List<String> all() { return List.copyOf(decks); }

    public boolean contains(String deck) { return decks.contains(deck); }
}
