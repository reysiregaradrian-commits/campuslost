package org.delcom.ifs25018springbootcampuslost.framework.view;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25018springbootcampuslost.domain.entity.Report;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportCategory;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportStatus;
import org.delcom.ifs25018springbootcampuslost.domain.entity.User;
import org.delcom.ifs25018springbootcampuslost.domain.repository.IUserRepository;
import org.delcom.ifs25018springbootcampuslost.framework.auth.AuthSession;
import org.delcom.ifs25018springbootcampuslost.usecase.ReportUseCase;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** Halaman statistik untuk admin: ringkasan, laporan per kategori, dan laporan per minggu. */
@Route(value = "statistics", layout = MainLayout.class)
@PageTitle("Statistik | CampusLost")
public class StatsView extends VerticalLayout implements BeforeEnterObserver {

    private static final int WEEKS = 8;
    private static final int MAX_COLUMN_PX = 170;
    private static final DateTimeFormatter WEEK_LABEL =
            DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("id-ID"));

    private final IUserRepository userRepository;

    public StatsView(ReportUseCase reportUseCase, IUserRepository userRepository) {
        this.userRepository = userRepository;

        getElement().setAttribute("role", "main");
        getElement().setAttribute("aria-label", "Statistik Laporan");
        setWidthFull();
        setPadding(true);
        setSpacing(false);

        List<Report> reports = reportUseCase.getAllReports();

        H1 title = new H1("Statistik Laporan");
        title.addClassName("page-title");
        Paragraph sub = new Paragraph("Gambaran seluruh laporan di CampusLost. Halaman ini hanya untuk admin.");
        sub.addClassName("stats-sub");

        Div card = PageCard.create();
        card.add(title, sub, buildSummary(reports), buildLegend(),
                new Div(buildCategoryChart(reports), buildWeeklyChart(reports)));
        card.getChildren().reduce((first, second) -> second)
                .ifPresent(last -> last.getElement().getClassList().add("chart-grid"));
        add(card);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        Optional<User> current = AuthSession.resolveUser(userRepository);
        if (current.isEmpty() || !current.get().isAdmin()) {
            event.forwardTo(ReportView.class);
        }
    }

    // ------------------------------------------------------------------ ringkasan

    private Div buildSummary(List<Report> reports) {
        long lost = reports.stream().filter(r -> r.isLost() && r.isOpen()).count();
        long found = reports.stream().filter(r -> !r.isLost() && r.isOpen()).count();
        long returned = reports.stream().filter(r -> r.getStatus() == ReportStatus.RETURNED).count();
        long rate = reports.isEmpty() ? 0 : Math.round(returned * 100.0 / reports.size());

        Div row = new Div(
                stub("Total Laporan", String.valueOf(reports.size()), "stub-total"),
                stub("Barang Hilang (terbuka)", String.valueOf(lost), "stub-lost"),
                stub("Barang Ditemukan (terbuka)", String.valueOf(found), "stub-found"),
                stub("Tingkat Dikembalikan", rate + "%", "stub-done")
        );
        row.addClassName("stub-row");
        return row;
    }

    private Div stub(String label, String value, String variant) {
        Span labelSpan = new Span(label);
        labelSpan.addClassName("stub-label");
        Span valueSpan = new Span(value);
        valueSpan.addClassName("stub-value");
        Div card = new Div(labelSpan, valueSpan);
        card.addClassNames("stub", variant);
        return card;
    }

    private Div buildLegend() {
        Span lost = new Span("Barang hilang");
        lost.addClassNames("legend-item", "legend-lost");
        Span found = new Span("Barang ditemukan");
        found.addClassNames("legend-item", "legend-found");
        Div legend = new Div(lost, found);
        legend.addClassName("chart-legend");
        return legend;
    }

    // ------------------------------------------------------------ per kategori

    private Div buildCategoryChart(List<Report> reports) {
        Map<ReportCategory, int[]> counts = new EnumMap<>(ReportCategory.class);
        for (ReportCategory category : ReportCategory.values()) {
            counts.put(category, new int[2]);
        }
        for (Report report : reports) {
            ReportCategory category = report.getCategory() == null ? ReportCategory.OTHER : report.getCategory();
            counts.get(category)[report.isLost() ? 0 : 1]++;
        }

        List<Map.Entry<ReportCategory, int[]>> entries = new ArrayList<>(counts.entrySet());
        entries.sort((a, b) -> Integer.compare(b.getValue()[0] + b.getValue()[1], a.getValue()[0] + a.getValue()[1]));
        int max = Math.max(1, entries.get(0).getValue()[0] + entries.get(0).getValue()[1]);

        H2 heading = new H2("Laporan per kategori");
        heading.addClassName("chart-title");
        Div rows = new Div();
        rows.addClassName("chart-rows");
        for (Map.Entry<ReportCategory, int[]> entry : entries) {
            int lost = entry.getValue()[0];
            int found = entry.getValue()[1];

            Span label = new Span(entry.getKey().getLabel());
            label.addClassName("chart-label");
            Div track = new Div();
            track.addClassName("chart-track");
            if (lost > 0) {
                track.add(segment("chart-seg-lost", "width", percent(lost, max)));
            }
            if (found > 0) {
                track.add(segment("chart-seg-found", "width", percent(found, max)));
            }
            Span value = new Span(String.valueOf(lost + found));
            value.addClassName("chart-value");

            Div row = new Div(label, track, value);
            row.addClassName("chart-row");
            row.getElement().setAttribute("title",
                    entry.getKey().getLabel() + ": " + lost + " hilang, " + found + " ditemukan");
            rows.add(row);
        }

        Div box = new Div(heading, rows);
        box.addClassName("chart-card");
        return box;
    }

    // ------------------------------------------------------------- per minggu

    private Div buildWeeklyChart(List<Report> reports) {
        LocalDate thisMonday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate firstMonday = thisMonday.minusWeeks(WEEKS - 1L);

        int[][] counts = new int[WEEKS][2];
        for (Report report : reports) {
            LocalDate created = report.getCreatedAt().toLocalDate()
                    .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            long index = ChronoUnit.WEEKS.between(firstMonday, created);
            if (index >= 0 && index < WEEKS) {
                counts[(int) index][report.isLost() ? 0 : 1]++;
            }
        }
        int max = 1;
        for (int[] week : counts) {
            max = Math.max(max, week[0] + week[1]);
        }

        H2 heading = new H2("Laporan per minggu (" + WEEKS + " minggu terakhir)");
        heading.addClassName("chart-title");
        Div columns = new Div();
        columns.addClassName("chart-cols");
        for (int i = 0; i < WEEKS; i++) {
            int lost = counts[i][0];
            int found = counts[i][1];
            int total = lost + found;

            Div stack = new Div();
            stack.addClassName("chart-stack");
            stack.getStyle().set("height", (total * MAX_COLUMN_PX / max) + "px");
            if (found > 0) {
                stack.add(segment("chart-seg-found", "flex-grow", String.valueOf(found)));
            }
            if (lost > 0) {
                stack.add(segment("chart-seg-lost", "flex-grow", String.valueOf(lost)));
            }

            Span number = new Span(total > 0 ? String.valueOf(total) : "");
            number.addClassName("chart-col-num");
            Div area = new Div(number, stack);
            area.addClassName("chart-col-area");

            Span label = new Span(firstMonday.plusWeeks(i).format(WEEK_LABEL));
            label.addClassName("chart-col-label");

            Div column = new Div(area, label);
            column.addClassName("chart-col");
            column.getElement().setAttribute("title",
                    "Minggu " + label.getText() + ": " + lost + " hilang, " + found + " ditemukan");
            columns.add(column);
        }

        Div box = new Div(heading, columns);
        box.addClassName("chart-card");
        return box;
    }

    // ----------------------------------------------------------------- bantu

    private static Div segment(String className, String property, String value) {
        Div seg = new Div();
        seg.addClassNames("chart-seg", className);
        seg.getStyle().set(property, value);
        return seg;
    }

    private static String percent(int part, int whole) {
        return String.format(Locale.ROOT, "%.1f%%", part * 100.0 / whole);
    }
}
