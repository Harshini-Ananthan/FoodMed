package com.example.foodmed.service;

import com.example.foodmed.dto.IngredientAnalysis;
import com.example.foodmed.dto.IngredientAnalysis.Match;
import com.example.foodmed.repository.AllergenTermRepository;
import java.text.Normalizer;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;

import static com.example.foodmed.dto.IngredientAnalysis.Status.*;

@Service
public class IngredientAnalysisService {
    public static final int MAX_LENGTH = 5000;
    private static final Pattern ENTRY_SEPARATOR = Pattern.compile("[,;()\\[\\]]|\\R");
    private static final Pattern SPACE = Pattern.compile("(?U)\\s+");
    private static final Pattern EDGE_PUNCTUATION = Pattern.compile("^\\p{P}+|\\p{P}+$");
    // These whole phrases must retain their existing no-match behavior.
    private static final Set<String> UNMAPPED_PHRASES = Set.of(
            "coconut milk", "oat milk", "rice milk", "cocoa butter", "peanut brittle");

    private static final String LIMITATIONS = "Results are informational. Ingredient labels can be incomplete or unclear, "
            + "and FoodMed does not assess cross-contact. Check the complete product label and the manufacturer's allergen statement.";

    private final AllergenTermRepository terms;

    public IngredientAnalysisService(AllergenTermRepository terms) {
        this.terms = terms;
    }

    public IngredientAnalysis analyze(Long userId, String ingredients) {
        if (ingredients == null) {
            return unable(null, "Enter the ingredient list as text.");
        }
        if (ingredients.length() > MAX_LENGTH) {
            return unable(null, "Enter no more than " + MAX_LENGTH + " characters.");
        }

        String text = normalizeText(ingredients)
                .replaceFirst("(?U)^\\s*ingredients\\s*:", "");
        List<List<String>> entries = Arrays.stream(ENTRY_SEPARATOR.split(text))
                .map(entry -> Arrays.stream(SPACE.split(entry))
                        .map(word -> EDGE_PUNCTUATION.matcher(word).replaceAll(""))
                        .filter(word -> !word.isEmpty())
                        .toList())
                .filter(words -> words.stream().anyMatch(word -> word.codePoints().anyMatch(Character::isLetter)))
                .toList();
        if (entries.isEmpty()) {
            return unable(ingredients, "Enter at least one ingredient name.");
        }

        Set<String> detectedTerms = detectTerms(entries);
        Map<String, Set<String>> matchesByAllergy = new LinkedHashMap<>();
        for (var term : terms.findTermsForUser(userId)) {
            if (detectedTerms.contains(term.getNormalizedTerm())) {
                matchesByAllergy.computeIfAbsent(term.getAllergy().getName(), name -> new LinkedHashSet<>())
                        .add(term.getTerm());
            }
        }

        List<Match> matches = matchesByAllergy.entrySet().stream()
                .map(entry -> new Match(entry.getKey(), List.copyOf(entry.getValue())))
                .toList();
        if (matches.isEmpty()) {
            return new IngredientAnalysis(NO_MATCH_DETECTED, ingredients, matches,
                    "No matching terms for your saved allergies were detected. This does not establish food safety. " + LIMITATIONS);
        }
        return new IngredientAnalysis(POTENTIAL_MATCH, ingredients, matches,
                "Potential allergen-related terms were found for your saved allergies. A match can depend on the ingredient's source. "
                + LIMITATIONS);
    }

    static String normalizeTerm(String term) {
        return normalizeSpaces(normalizeText(term));
    }

    static String normalizeSpaces(String term) {
        return SPACE.matcher(Normalizer.normalize(term, Normalizer.Form.NFKC)).replaceAll(" ").strip();
    }

    private static String normalizeText(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT).replace('’', '\'');
    }

    private Set<String> detectTerms(List<List<String>> entries) {
        Set<String> dictionary = new HashSet<>(terms.findNormalizedTerms());
        Set<String> phrases = new HashSet<>(dictionary);
        phrases.addAll(UNMAPPED_PHRASES);
        int maxWords = phrases.stream().mapToInt(phrase -> phrase.split(" ").length).max().orElse(1);
        Set<String> detected = new HashSet<>();

        for (List<String> words : entries) {
            int start = 0;
            while (start < words.size()) {
                int length = Math.min(maxWords, words.size() - start);
                while (length > 0) {
                    String phrase = String.join(" ", words.subList(start, start + length));
                    if (phrases.contains(phrase)) {
                        if (dictionary.contains(phrase)) {
                            detected.add(phrase);
                        }
                        break;
                    }
                    length--;
                }
                start += Math.max(1, length);
            }
        }
        return detected;
    }

    private IngredientAnalysis unable(String ingredients, String reason) {
        return new IngredientAnalysis(UNABLE_TO_DETERMINE, ingredients, List.of(), reason + " " + LIMITATIONS);
    }
}
