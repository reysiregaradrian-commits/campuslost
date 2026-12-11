package org.delcom.ifs25018springbootcampuslost.domain.repository;

import org.delcom.ifs25018springbootcampuslost.domain.entity.MatchScore;
import org.delcom.ifs25018springbootcampuslost.domain.entity.Report;
import org.delcom.ifs25018springbootcampuslost.domain.exception.AiException;

import java.util.List;

/**
 * Port untuk fitur AI. Implementasinya boleh memakai layanan eksternal (API OpenAI-compatible)
 * ataupun algoritme lokal; lapisan use case tidak perlu tahu bedanya.
 */
public interface IReportAiService {

    String getName();

    /**
     * Menilai kemiripan {@code source} dengan tiap kandidat. Hasil boleh tidak berurutan
     * dan boleh memuat ID tak dikenal; penyaringan dilakukan oleh use case.
     */
    List<MatchScore> rankMatches(Report source, List<Report> candidates) throws AiException;

    String improveDescription(String itemName, String roughDescription) throws AiException;
}
