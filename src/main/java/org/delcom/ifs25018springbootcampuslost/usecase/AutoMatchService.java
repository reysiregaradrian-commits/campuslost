package org.delcom.ifs25018springbootcampuslost.usecase;

import org.delcom.ifs25018springbootcampuslost.domain.entity.MatchAlert;
import org.delcom.ifs25018springbootcampuslost.domain.entity.Report;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportMatch;
import org.delcom.ifs25018springbootcampuslost.domain.exception.AiException;
import org.delcom.ifs25018springbootcampuslost.domain.exception.EntityNotFoundException;
import org.delcom.ifs25018springbootcampuslost.domain.exception.ValidationException;
import org.delcom.ifs25018springbootcampuslost.domain.repository.IAlertRepository;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executor;

/**
 * Mencocokkan laporan yang baru dibuat dengan laporan lawannya di latar belakang, lalu memberi
 * pemberitahuan kepada kedua pemilik laporan bila skornya cukup tinggi.
 *
 * <p>Bila layanan AI utama gagal (jaringan atau kuota), dipakai pencocokan cadangan supaya
 * pemberitahuan tidak hilang begitu saja.
 */
public class AutoMatchService {

    public static final int DEFAULT_MIN_SCORE = 50;

    private static final System.Logger LOG = System.getLogger(AutoMatchService.class.getName());

    private final ReportUseCase primary;
    private final ReportUseCase fallback;
    private final IAlertRepository alerts;
    private final int minScore;
    private final Executor executor;

    public AutoMatchService(
            ReportUseCase primary,
            ReportUseCase fallback,
            IAlertRepository alerts,
            int minScore,
            Executor executor
    ) {
        this.primary = primary;
        this.fallback = fallback;
        this.alerts = alerts;
        this.minScore = minScore;
        this.executor = executor;
    }

    /** Dijalankan di latar belakang; tidak pernah melempar ke pemanggil. */
    public void onReportCreated(int reportId) {
        try {
            executor.execute(() -> {
                try {
                    process(reportId);
                } catch (Exception e) {
                    LOG.log(System.Logger.Level.WARNING, "Pencocokan otomatis gagal untuk laporan " + reportId, e);
                }
            });
        } catch (RuntimeException e) {
            LOG.log(System.Logger.Level.WARNING, "Pencocokan otomatis tidak dapat dijadwalkan", e);
        }
    }

    /**
     * Versi sinkron (dipakai tes dan {@link #onReportCreated}).
     *
     * @return jumlah pemberitahuan baru yang tersimpan
     */
    public int process(int reportId) throws EntityNotFoundException, ValidationException, AiException {
        Report source = primary.getAllReports().stream()
                .filter(r -> r.getId() == reportId)
                .findFirst()
                .orElseThrow(() -> new EntityNotFoundException(reportId));

        int created = 0;
        for (ReportMatch match : findMatches(reportId)) {
            Report other = match.report();
            if (match.score() < minScore || other.getUserId() == source.getUserId()) {
                continue;
            }
            if (alerts.saveIfAbsent(MatchAlert.create(source.getUserId(), source.getId(), other.getId(),
                    match.score(), messageForNewReportOwner(source, other)))) {
                created++;
            }
            if (alerts.saveIfAbsent(MatchAlert.create(other.getUserId(), other.getId(), source.getId(),
                    match.score(), messageForExistingReportOwner(source, other)))) {
                created++;
            }
        }
        return created;
    }

    /** Menghentikan pekerja latar belakang saat aplikasi berhenti. */
    public void shutdown() {
        if (executor instanceof ExecutorService service) {
            service.shutdown();
        }
    }

    private List<ReportMatch> findMatches(int reportId)
            throws EntityNotFoundException, ValidationException, AiException {
        try {
            return primary.findMatches(reportId);
        } catch (AiException e) {
            if (fallback == null) {
                throw e;
            }
            LOG.log(System.Logger.Level.WARNING,
                    "AI utama gagal, memakai pencocokan cadangan: " + e.getMessage());
            return fallback.findMatches(reportId);
        }
    }

    private static String describe(Report report) {
        return (report.isLost() ? "barang hilang" : "barang temuan")
                + " \"" + report.getItemName() + "\" di " + report.getLocation();
    }

    private static String messageForNewReportOwner(Report source, Report other) {
        return "Ada kemungkinan cocok untuk laporanmu \"" + source.getItemName() + "\": "
                + describe(other) + ".";
    }

    private static String messageForExistingReportOwner(Report source, Report other) {
        return "Laporan baru, " + describe(source) + ", mungkin cocok dengan laporanmu \""
                + other.getItemName() + "\".";
    }
}
