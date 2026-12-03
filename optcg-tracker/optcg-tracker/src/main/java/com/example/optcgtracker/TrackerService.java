package com.example.optcgtracker;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class TrackerService {

    public record DeckCount(String deck, long count, double percent) {}
    public record Stats(int listCount, long totalEntries, List<DeckCount> decks) {}

    private final TournamentListRepository repo;
    private final DeckCatalog catalog;

    public TrackerService(TournamentListRepository repo, DeckCatalog catalog) {
        this.repo = repo;
        this.catalog = catalog;
    }

    @Transactional(readOnly = true)
    public List<TournamentList> lists() {
        return repo.findAllByOrderByDateDescCreatedAtDesc();
    }

    @Transactional
    public TournamentList create(String name, LocalDate date, List<String> decks) {
        if (date == null) throw new IllegalArgumentException("A date is required.");
        List<String> clean = decks == null ? List.of() : decks.stream()
                .filter(Objects::nonNull).map(String::trim).filter(s -> !s.isEmpty()).toList();
        if (clean.isEmpty() || clean.size() > 6) throw new IllegalArgumentException("Enter between 1 and 6 decks.");
        for (String d : clean) {
            if (!catalog.contains(d)) throw new IllegalArgumentException("Unknown deck: " + d);
        }
        String n = name == null ? "" : name.trim();
        if (n.length() > 120) n = n.substring(0, 120);

        TournamentList l = new TournamentList();
        l.setName(n);
        l.setDate(date);
        l.setDecks(clean);
        return repo.save(l);
    }

    @Transactional
    public void delete(Long id) {
        repo.deleteById(id);
    }

    @Transactional(readOnly = true)
    public Stats stats(Collection<Long> ids) {
        List<TournamentList> lists = repo.findAllById(ids);
        Map<String, Long> counts = new HashMap<>();
        for (TournamentList l : lists) {
            for (String d : l.getDecks()) counts.merge(d, 1L, Long::sum);
        }
        long total = counts.values().stream().mapToLong(Long::longValue).sum();
        List<DeckCount> out = counts.entrySet().stream()
                .sorted((a, b) -> {
                    int c = Long.compare(b.getValue(), a.getValue());
                    return c != 0 ? c : a.getKey().compareTo(b.getKey());
                })
                .map(e -> new DeckCount(e.getKey(), e.getValue(),
                        Math.round(e.getValue() * 1000.0 / total) / 10.0))
                .toList();
        return new Stats(lists.size(), total, out);
    }
}
