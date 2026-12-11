package org.delcom.ifs25018springbootcampuslost.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.OptionalParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25018springbootcampuslost.adapter.presenter.ReportPresenter;
import org.delcom.ifs25018springbootcampuslost.domain.entity.Report;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportType;
import org.delcom.ifs25018springbootcampuslost.domain.entity.User;
import org.delcom.ifs25018springbootcampuslost.domain.exception.EntityNotFoundException;
import org.delcom.ifs25018springbootcampuslost.domain.repository.IUserRepository;
import org.delcom.ifs25018springbootcampuslost.framework.auth.AuthSession;
import org.delcom.ifs25018springbootcampuslost.usecase.ReportUseCase;
import org.delcom.ifs25018springbootcampuslost.usecase.UserUseCase;

import java.util.List;
import java.util.Optional;

@Route(value = "user-reports", layout = MainLayout.class)
@PageTitle("Laporan Pengguna | CampusLost")
public class UserReportsView extends VerticalLayout implements HasUrlParameter<Integer>, BeforeEnterObserver {

    private final ReportUseCase reportUseCase;
    private final UserUseCase userUseCase;
    private final IUserRepository userRepository;
    private final ReportPresenter presenter;
    private final H1 header = new H1();
    private final Paragraph statusMessage = new Paragraph();
    private final Grid<Report> grid = new Grid<>(Report.class, false);

    public UserReportsView(
            ReportUseCase reportUseCase,
            UserUseCase userUseCase,
            IUserRepository userRepository,
            ReportPresenter presenter
    ) {
        this.reportUseCase = reportUseCase;
        this.userUseCase = userUseCase;
        this.userRepository = userRepository;
        this.presenter = presenter;

        getElement().setAttribute("role", "main");
        getElement().setAttribute("aria-label", "Laporan Pengguna");
        setWidthFull();
        setPadding(true);
        setSpacing(false);

        Div card = PageCard.create();

        Button backBtn = new Button("← Kembali ke Daftar Pengguna",
                e -> UI.getCurrent().navigate(UsersView.class));
        backBtn.setWidth("fit-content");

        header.addClassName("page-title");

        statusMessage.addClassName("status-note");

        grid.setAllRowsVisible(true);
        grid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES);
        GridStyles.apply(grid);
        grid.addComponentColumn(report -> ReportThumbnail.create(report, 48, 36))
                .setHeader("Foto").setWidth("80px").setFlexGrow(0);
        grid.addColumn(Report::getId).setHeader("ID").setWidth("80px").setFlexGrow(0).setSortable(true);
        grid.addColumn(Report::getItemName).setHeader("Barang").setSortable(true);
        grid.addColumn(Report::getLocation).setHeader("Lokasi").setSortable(true);
        grid.addComponentColumn(ReportThumbnail::typeBadge)
                .setHeader("Tipe").setWidth("120px").setFlexGrow(0);
        grid.addComponentColumn(ReportThumbnail::statusBadge)
                .setHeader("Status").setWidth("140px").setFlexGrow(0);
        grid.addColumn(report -> presenter.formatDateTime(report.getCreatedAt()))
                .setHeader("Dibuat")
                .setWidth("180px")
                .setFlexGrow(0);

        card.add(backBtn, header, statusMessage, grid);
        add(card);
    }

    @Override
    public void setParameter(BeforeEvent event, @OptionalParameter Integer userId) {
        if (userId == null) {
            userId = AuthSession.getUser().map(User::getId).orElse(1);
        }
        try {
            User target = userUseCase.getUser(userId);
            header.setText("Laporan Milik: " + target.getFullName() + " (@" + target.getUsername() + ")");
            List<Report> reports = reportUseCase.getReportsByUser(userId);
            grid.setItems(reports);
            if (reports.isEmpty()) {
                statusMessage.setText(presenter.emptyMessage());
            } else {
                long lost = reports.stream().filter(r -> r.getType() == ReportType.LOST && r.isOpen()).count();
                long found = reports.stream().filter(r -> r.getType() == ReportType.FOUND && r.isOpen()).count();
                long returned = reports.stream().filter(r -> !r.isOpen()).count();
                statusMessage.setText(presenter.renderSummary(lost, found, returned));
            }
        } catch (EntityNotFoundException e) {
            header.setText("Pengguna tidak ditemukan");
            statusMessage.setText(e.getMessage());
        }
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        Optional<User> current = AuthSession.resolveUser(userRepository);
        if (current.isEmpty() || !current.get().isAdmin()) {
            event.forwardTo(ReportView.class);
        }
    }
}
