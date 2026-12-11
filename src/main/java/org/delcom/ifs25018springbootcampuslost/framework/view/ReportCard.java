package org.delcom.ifs25018springbootcampuslost.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.contextmenu.MenuItem;
import com.vaadin.flow.component.contextmenu.SubMenu;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.menubar.MenuBar;
import com.vaadin.flow.component.menubar.MenuBarVariant;
import org.delcom.ifs25018springbootcampuslost.adapter.presenter.ReportPresenter;
import org.delcom.ifs25018springbootcampuslost.domain.entity.Report;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportStatus;

/** Kartu satu laporan untuk tampilan papan: foto, label jenis, keterangan singkat, dan tombol aksi. */
final class ReportCard {

    /** Aksi yang dijalankan dari kartu; diisi oleh ReportView. */
    record Actions(Runnable detail, Runnable match, Runnable edit, Runnable returned, Runnable delete) {
    }

    private ReportCard() {
    }

    static Div create(
            Report report,
            ReportPresenter presenter,
            String reporterName,
            boolean ownReport,
            boolean canManage,
            Integer matchScore,
            Actions actions
    ) {
        Div card = new Div();
        card.addClassNames("rcard", report.isLost() ? "rcard-lost" : "rcard-found");
        if (report.getStatus() == ReportStatus.RETURNED) {
            card.addClassName("rcard-done");
        }

        card.add(buildMedia(report, ownReport, matchScore, actions), buildBody(report, presenter, reporterName, actions),
                buildFooter(report, canManage, actions));
        return card;
    }

    private static Div buildMedia(Report report, boolean ownReport, Integer matchScore, Actions actions) {
        Div media = new Div();
        media.addClassName("rcard-media");
        media.getElement().setAttribute("title", "Lihat detail");
        media.addClickListener(e -> actions.detail().run());

        if (report.getPhotoPath() != null && !report.getPhotoPath().isBlank()) {
            Image photo = new Image("/uploads/" + report.getPhotoPath(), report.getItemName());
            photo.addClassName("rcard-photo");
            media.add(photo);
        } else {
            Div placeholder = new Div(UiIcon.create(UiIcon.nameFor(report.getCategory())));
            placeholder.addClassName("rcard-ph");
            media.add(placeholder);
        }

        Span ribbon = new Span(report.getType().getLabel());
        ribbon.addClassName("rcard-ribbon");
        media.add(ribbon);

        if (report.getStatus() == ReportStatus.RETURNED) {
            Span done = new Span("Dikembalikan");
            done.addClassNames("pill", "pill-done", "rcard-badge");
            media.add(done);
        } else if (ownReport) {
            Span mine = new Span("Laporanmu");
            mine.addClassNames("pill", "pill-match", "rcard-badge");
            media.add(mine);
        }
        if (matchScore != null && report.getStatus() != ReportStatus.RETURNED) {
            Span suspect = new Span("Mungkin cocok (" + matchScore + "%)");
            suspect.addClassNames("pill", "rcard-match");
            suspect.getElement().setAttribute("title", "Ada kemungkinan cocok. Buka detail untuk melihatnya.");
            media.add(suspect);
        }
        return media;
    }

    private static Div buildBody(Report report, ReportPresenter presenter, String reporterName, Actions actions) {
        Span category = new Span(report.getCategory().getLabel());
        category.addClassName("rcard-cat");

        H3 title = new H3(report.getItemName());
        title.addClassName("rcard-title");
        title.addClickListener(e -> actions.detail().run());

        String who = WhatsAppLink.shortName(reporterName);
        Div meta = new Div(
                metaRow("pin", report.getLocation()),
                metaRow("calendar", (report.isLost() ? "Hilang " : "Ditemukan ")
                        + presenter.formatDate(report.getIncidentDate())),
                metaRow("user", who.isBlank() ? "Pelapor tidak diketahui" : who)
        );
        meta.addClassName("rcard-meta");

        Div body = new Div(category, title, meta);
        body.addClassName("rcard-body");
        return body;
    }

    private static Div metaRow(String iconName, String text) {
        Span label = new Span(text);
        label.addClassName("rcard-meta-text");
        Div row = new Div(UiIcon.create(iconName), label);
        row.addClassName("rcard-meta-row");
        return row;
    }

    private static Div buildFooter(Report report, boolean canManage, Actions actions) {
        Div footer = new Div();
        footer.addClassName("rcard-foot");

        Button detailBtn = new Button("Detail", e -> actions.detail().run());
        detailBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SMALL);
        footer.add(detailBtn);

        if (report.isOpen()) {
            Button matchBtn = new Button("Cocokkan AI", e -> actions.match().run());
            matchBtn.addThemeVariants(ButtonVariant.LUMO_SMALL);
            footer.add(matchBtn);
        }

        if (canManage) {
            MenuBar menu = new MenuBar();
            menu.addClassName("rcard-menu");
            menu.getElement().setAttribute("aria-label", "Aksi laporan " + report.getItemName());
            menu.addThemeVariants(MenuBarVariant.LUMO_TERTIARY_INLINE);

            MenuItem root = menu.addItem(UiIcon.create("more"));
            SubMenu sub = root.getSubMenu();
            sub.addItem("Ubah", e -> actions.edit().run());
            if (report.isOpen()) {
                sub.addItem("Tandai dikembalikan", e -> actions.returned().run());
            }
            sub.addItem("Hapus", e -> actions.delete().run());
            footer.add(menu);
        }
        return footer;
    }
}
