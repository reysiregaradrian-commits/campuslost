package org.delcom.ifs25018springbootcampuslost.usecase;

import org.delcom.ifs25018springbootcampuslost.domain.repository.IReportAiService;
import org.delcom.ifs25018springbootcampuslost.domain.entity.MatchScore;
import org.delcom.ifs25018springbootcampuslost.domain.entity.Report;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportCategory;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportMatch;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportStatus;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportType;
import org.delcom.ifs25018springbootcampuslost.domain.entity.SortOption;
import org.delcom.ifs25018springbootcampuslost.domain.exception.AiException;
import org.delcom.ifs25018springbootcampuslost.domain.exception.EntityNotFoundException;
import org.delcom.ifs25018springbootcampuslost.domain.exception.ValidationException;
import org.delcom.ifs25018springbootcampuslost.domain.repository.IReportRepository;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class ReportUseCase {

    public static final int MAX_MATCHES = 3;

    // Penyesuaian skor pencocokan berdasarkan kategori dan tanggal kejadian.
    public static final int CATEGORY_BONUS = 10;
    public static final int CATEGORY_PENALTY = 25;
    public static final int DATE_FAR_PENALTY = 10;
    public static final int DATE_REVERSED_PENALTY = 30;
    public static final int FAR_DAYS = 60;

    private final IReportRepository repository;
    private final IReportAiService assistant;

    public ReportUseCase(IReportRepository repository, IReportAiService assistant) {
        this.repository = repository;
        this.assistant = assistant;
    }

    public String assistantName() {
        return assistant.getName();
    }

    public List<Report> getAllReports() {
        return repository.findAll();
    }

    public List<Report> getReportsByUser(int userId) {
        return repository.findByUserId(userId);
    }

    public Report addReport(
            int userId,
            String itemName,
            String description,
            String location,
            ReportType type
    ) throws ValidationException {
        return addReport(userId, itemName, description, location, type, null, null);
    }

    /** Versi lengkap: kategori kosong menjadi "Lainnya", tanggal kejadian kosong menjadi hari ini. */
    public Report addReport(
            int userId,
            String itemName,
            String description,
            String location,
            ReportType type,
            ReportCategory category,
            LocalDate incidentDate
    ) throws ValidationException {
        if (itemName == null || itemName.isBlank()) {
            throw new ValidationException("Nama barang tidak boleh kosong.");
        }
        if (location == null || location.isBlank()) {
            throw new ValidationException("Lokasi tidak boleh kosong.");
        }
        if (type == null) {
            throw new ValidationException("Tipe laporan wajib dipilih.");
        }
        requireNotFuture(incidentDate);
        String cleanDescription = description == null ? "" : description.trim();
        return repository.save(
                userId,
                itemName.trim(),
                cleanDescription,
                location.trim(),
                type,
                category == null ? ReportCategory.OTHER : category,
                incidentDate == null ? LocalDate.now() : incidentDate
        );
    }

    private static void requireNotFuture(LocalDate date) throws ValidationException {
        if (date != null && date.isAfter(LocalDate.now())) {
            throw new ValidationException("Tanggal kejadian tidak boleh di masa depan.");
        }
    }

    public void removeReport(int id) throws EntityNotFoundException {
        boolean deleted = repository.deleteById(id);
        if (!deleted) {
            throw new EntityNotFoundException(id);
        }
    }

    public void removeReportForUser(int userId, int id)
            throws EntityNotFoundException, ValidationException {
        Report report = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(id));
        if (report.getUserId() != userId) {
            throw new ValidationException("Laporan bukan milik pengguna ini.");
        }
        repository.deleteById(id);
    }

    public void updateReport(
            int id,
            String newItemName,
            String newDescription,
            String newLocation,
            ReportType newType,
            ReportStatus newStatus,
            String newPhotoPath,
            boolean clearPhoto
    ) throws EntityNotFoundException, ValidationException {
        updateReport(id, newItemName, newDescription, newLocation, newType, newStatus,
                newPhotoPath, clearPhoto, null, null);
    }

    public void updateReport(
            int id,
            String newItemName,
            String newDescription,
            String newLocation,
            ReportType newType,
            ReportStatus newStatus,
            String newPhotoPath,
            boolean clearPhoto,
            ReportCategory newCategory,
            LocalDate newIncidentDate
    ) throws EntityNotFoundException, ValidationException {
        Report report = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(id));
        applyUpdates(report, newItemName, newDescription, newLocation, newType, newStatus,
                newPhotoPath, clearPhoto, newCategory, newIncidentDate);
        repository.save(report);
    }

    public void updateReportForUser(
            int userId,
            int id,
            String newItemName,
            String newDescription,
            String newLocation,
            ReportType newType,
            ReportStatus newStatus,
            String newPhotoPath,
            boolean clearPhoto
    ) throws EntityNotFoundException, ValidationException {
        updateReportForUser(userId, id, newItemName, newDescription, newLocation, newType, newStatus,
                newPhotoPath, clearPhoto, null, null);
    }

    public void updateReportForUser(
            int userId,
            int id,
            String newItemName,
            String newDescription,
            String newLocation,
            ReportType newType,
            ReportStatus newStatus,
            String newPhotoPath,
            boolean clearPhoto,
            ReportCategory newCategory,
            LocalDate newIncidentDate
    ) throws EntityNotFoundException, ValidationException {
        Report report = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(id));
        if (report.getUserId() != userId) {
            throw new ValidationException("Laporan bukan milik pengguna ini.");
        }
        applyUpdates(report, newItemName, newDescription, newLocation, newType, newStatus,
                newPhotoPath, clearPhoto, newCategory, newIncidentDate);
        repository.save(report);
    }

    private void applyUpdates(
            Report report,
            String newItemName,
            String newDescription,
            String newLocation,
            ReportType newType,
            ReportStatus newStatus,
            String newPhotoPath,
            boolean clearPhoto,
            ReportCategory newCategory,
            LocalDate newIncidentDate
    ) throws ValidationException {
        if (newItemName != null) {
            if (newItemName.isBlank()) {
                throw new ValidationException("Nama barang tidak boleh kosong.");
            }
            report.changeItemName(newItemName.trim());
        }
        if (newLocation != null) {
            if (newLocation.isBlank()) {
                throw new ValidationException("Lokasi tidak boleh kosong.");
            }
            report.changeLocation(newLocation.trim());
        }
        if (newDescription != null) {
            report.changeDescription(newDescription.trim());
        }
        if (newType != null) {
            report.changeType(newType);
        }
        if (newStatus != null) {
            report.changeStatus(newStatus);
        }
        if (newCategory != null) {
            report.changeCategory(newCategory);
        }
        if (newIncidentDate != null) {
            requireNotFuture(newIncidentDate);
            report.changeIncidentDate(newIncidentDate);
        }
        if (clearPhoto) {
            report.changePhotoPath(null);
        } else if (newPhotoPath != null) {
            report.changePhotoPath(newPhotoPath);
        }
    }

    /** Pencarian pada papan bersama: nama barang, deskripsi, atau lokasi. */
    public List<Report> searchReports(String keyword) {
        String lowerKeyword = keyword.toLowerCase();
        return repository.findAll().stream()
                .filter(r -> r.getItemName().toLowerCase().contains(lowerKeyword)
                        || r.getDescription().toLowerCase().contains(lowerKeyword)
                        || r.getLocation().toLowerCase().contains(lowerKeyword)
                        || r.getCategory().getLabel().toLowerCase().contains(lowerKeyword))
                .collect(Collectors.toList());
    }

    public List<Report> sortReports(SortOption option) {
        return repository.findAll().stream()
                .sorted(option.comparator())
                .collect(Collectors.toList());
    }

    public long countOpen(ReportType type) {
        return repository.findAll().stream()
                .filter(r -> r.getType() == type && r.isOpen())
                .count();
    }

    public long countReturned() {
        return repository.findAll().stream()
                .filter(r -> !r.isOpen())
                .count();
    }

    /**
     * Mencari laporan lawan tipe yang masih terbuka dan paling mirip dengan laporan ini.
     * Skor dan alasan berasal dari {@link IReportAiService}; use case menyaring ID tak dikenal,
     * skor tidak positif, lalu mengurutkan dan membatasi hasil.
     */
    public List<ReportMatch> findMatches(int reportId)
            throws EntityNotFoundException, ValidationException, AiException {
        Report source = repository.findById(reportId)
                .orElseThrow(() -> new EntityNotFoundException(reportId));
        if (!source.isOpen()) {
            throw new ValidationException("Laporan ini sudah dikembalikan, tidak perlu dicocokkan lagi.");
        }
        Map<Integer, Report> candidates = repository.findAll().stream()
                .filter(r -> r.getType() != source.getType() && r.isOpen())
                .collect(Collectors.toMap(Report::getId, Function.identity()));
        if (candidates.isEmpty()) {
            return List.of();
        }
        List<MatchScore> scores = assistant.rankMatches(source, List.copyOf(candidates.values()));
        return scores.stream()
                .filter(s -> candidates.containsKey(s.reportId()) && s.score() > 0)
                .map(s -> refineScore(source, candidates.get(s.reportId()), s))
                .filter(s -> s.score() > 0)
                .sorted(Comparator.comparingInt(MatchScore::score).reversed())
                .limit(MAX_MATCHES)
                .map(s -> new ReportMatch(candidates.get(s.reportId()), Math.min(100, s.score()), s.reason()))
                .toList();
    }

    /**
     * Menyesuaikan skor dari asisten dengan dua fakta pasti: kategori barang dan tanggal kejadian.
     * Kategori sama menaikkan skor; kategori berbeda menurunkannya (kategori "Lainnya" netral).
     * Tanggal hanya menjadi penyaring ketidakcocokan: barang "ditemukan" sebelum "hilang", atau
     * selisih lebih dari {@value #FAR_DAYS} hari, menurunkan skor. Tanggal yang berdekatan tidak diberi
     * bonus karena tanggal bawaan form adalah hari ini. Laporan lama tanpa kategori dinilai persis
     * seperti sebelumnya. Skor 0 dari asisten tidak diubah.
     */
    public static MatchScore refineScore(Report source, Report candidate, MatchScore raw) {
        if (raw.score() <= 0) {
            return raw;
        }
        int score = raw.score();
        List<String> notes = new ArrayList<>();

        ReportCategory a = source.getCategory();
        ReportCategory b = candidate.getCategory();
        if (a != ReportCategory.OTHER && b != ReportCategory.OTHER) {
            if (a == b) {
                score += CATEGORY_BONUS;
                notes.add("kategori sama (" + a.getLabel() + ")");
            } else {
                score -= CATEGORY_PENALTY;
                notes.add("kategori berbeda");
            }
        }

        Report lost = source.isLost() ? source : candidate;
        Report found = source.isLost() ? candidate : source;
        long gapDays = ChronoUnit.DAYS.between(lost.getIncidentDate(), found.getIncidentDate());
        if (gapDays < 0) {
            score -= DATE_REVERSED_PENALTY;
            notes.add("tanggal temuan lebih awal dari tanggal hilang");
        } else if (gapDays > FAR_DAYS) {
            score -= DATE_FAR_PENALTY;
            notes.add("tanggal kejadian berjauhan");
        }

        score = Math.max(0, Math.min(100, score));
        String baseReason = raw.reason() == null ? "" : raw.reason().trim();
        String reason = notes.isEmpty()
                ? baseReason
                : (baseReason.isEmpty() ? "" : baseReason + " ") + "Faktor tambahan: " + String.join(", ", notes) + ".";
        return new MatchScore(raw.reportId(), score, reason);
    }

    public String improveDescription(String itemName, String roughDescription)
            throws ValidationException, AiException {
        if (roughDescription == null || roughDescription.isBlank()) {
            throw new ValidationException("Tulis deskripsi singkat terlebih dahulu sebelum dirapikan.");
        }
        String cleanName = itemName == null ? "" : itemName.trim();
        return assistant.improveDescription(cleanName, roughDescription.trim());
    }

    /**
     * Mengisi data contoh (lima laporan, termasuk pasangan hilang/temuan yang mirip agar fitur
     * pencocokan AI bisa didemokan) hanya bila belum ada laporan sama sekali.
     *
     * @return jumlah laporan yang dibuat; 0 bila data sudah ada
     */
    public int seedSamples(int ownerId) throws ValidationException {
        if (!repository.findAll().isEmpty()) {
            return 0;
        }
        LocalDate today = LocalDate.now();
        addReport(ownerId, "Dompet kulit hitam", "Dompet kulit hitam berisi KTM dan beberapa kartu.",
                "Kantin Gedung 7", ReportType.LOST, ReportCategory.WALLET_CARD, today.minusDays(4));
        addReport(ownerId, "Dompet hitam", "Ditemukan di bangku dekat kasir, bahan kulit.",
                "Kantin Gedung 7", ReportType.FOUND, ReportCategory.WALLET_CARD, today.minusDays(3));
        addReport(ownerId, "Kunci motor Honda", "Gantungan kunci biru berbentuk bola.",
                "Parkiran Gedung 9", ReportType.LOST, ReportCategory.KEYS, today.minusDays(2));
        addReport(ownerId, "Botol minum biru", "Botol Tupperware biru dengan tutup putih.",
                "Perpustakaan lantai 2", ReportType.FOUND, ReportCategory.BOTTLE, today.minusDays(1));
        addReport(ownerId, "Charger laptop ASUS", "Charger 65 watt, kabel dililit selotip hitam.",
                "Laboratorium Komputer 3", ReportType.LOST, ReportCategory.ELECTRONICS, today);
        return 5;
    }
}
