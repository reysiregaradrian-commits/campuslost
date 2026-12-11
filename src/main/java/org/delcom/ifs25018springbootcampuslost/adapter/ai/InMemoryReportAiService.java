package org.delcom.ifs25018springbootcampuslost.adapter.ai;

import org.delcom.ifs25018springbootcampuslost.domain.repository.IReportAiService;
import org.delcom.ifs25018springbootcampuslost.domain.entity.MatchScore;
import org.delcom.ifs25018springbootcampuslost.domain.entity.Report;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * Asisten lokal tanpa jaringan: dipakai saat OPENAI_ENDPOINT/OPENAI_KEY/OPENAI_MODEL belum lengkap (juga untuk test).
 * Skor = kemiripan Jaccard antar kata bermakna pada nama, deskripsi, dan lokasi.
 */
public class InMemoryReportAiService implements IReportAiService {

    private static final Set<String> STOPWORDS = Set.of(
            "yang", "dan", "dari", "untuk", "dengan", "saya", "ada", "ini", "itu", "pada",
            "hilang", "ditemukan", "kehilangan", "barang", "the"
    );

    @Override
    public String getName() {
        return "Pencocokan kata kunci (lokal)";
    }

    @Override
    public List<MatchScore> rankMatches(Report source, List<Report> candidates) {
        Set<String> sourceWords = words(source);
        List<MatchScore> result = new ArrayList<>();
        for (Report candidate : candidates) {
            Set<String> candidateWords = words(candidate);
            Set<String> shared = new TreeSet<>(sourceWords);
            shared.retainAll(candidateWords);
            if (!shared.isEmpty()) {
                Set<String> union = new HashSet<>(sourceWords);
                union.addAll(candidateWords);
                int score = (int) Math.round(100.0 * shared.size() / union.size());
                result.add(new MatchScore(
                        candidate.getId(),
                        Math.max(1, score),
                        "Kata yang sama: " + String.join(", ", shared)
                ));
            }
        }
        return result;
    }

    @Override
    public String improveDescription(String itemName, String roughDescription) {
        String text = roughDescription.trim().replaceAll("\\s+", " ");
        String sentence = Character.toUpperCase(text.charAt(0)) + text.substring(1);
        boolean endsWithPunctuation = sentence.endsWith(".") || sentence.endsWith("!") || sentence.endsWith("?");
        return endsWithPunctuation ? sentence : sentence + ".";
    }

    private static Set<String> words(Report report) {
        String text = report.getItemName() + " " + report.getDescription() + " " + report.getLocation();
        return Arrays.stream(text.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{Nd}]+"))
                .filter(w -> w.length() >= 3 && !STOPWORDS.contains(w))
                .collect(Collectors.toSet());
    }
}
