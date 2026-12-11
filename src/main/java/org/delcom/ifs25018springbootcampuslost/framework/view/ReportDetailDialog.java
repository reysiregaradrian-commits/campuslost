package org.delcom.ifs25018springbootcampuslost.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import org.delcom.ifs25018springbootcampuslost.adapter.presenter.ReportPresenter;
import org.delcom.ifs25018springbootcampuslost.domain.entity.Report;

/** Dialog detail satu laporan: foto besar, semua keterangan, dan tombol kontak pelapor. */
final class ReportDetailDialog {

    private ReportDetailDialog() {
    }

    static void open(
            Report report,
            String reporterName,
            String reporterPhone,
            boolean ownReport,
            ReportPresenter presenter,
            Runnable onMatch
    ) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Detail Laporan #" + report.getId());
        dialog.setWidth("min(92vw, 560px)");

        Div body = new Div();
        body.addClassName("detail-body");

        if (report.getPhotoPath() != null && !report.getPhotoPath().isBlank()) {
            String imageUrl = "/uploads/" + report.getPhotoPath();
            Image photo = new Image(imageUrl, report.getItemName());
            photo.addClassName("detail-photo");
            photo.setTitle("Klik untuk memperbesar");
            photo.addClickListener(e -> ImagePreviewDialog.open(imageUrl, report.getItemName()));
            body.add(photo);
        } else {
            Div placeholder = new Div(UiIcon.create(UiIcon.nameFor(report.getCategory())));
            placeholder.addClassNames("detail-ph", report.isLost() ? "detail-ph-lost" : "detail-ph-found");
            body.add(placeholder);
        }

        H2 title = new H2(report.getItemName());
        title.addClassName("detail-title");

        Div pills = new Div(
                ReportThumbnail.typeBadge(report),
                ReportThumbnail.statusBadge(report),
                ReportThumbnail.badge(report.getCategory().getLabel(), "pill-category")
        );
        pills.addClassName("detail-pills");

        Div info = new Div();
        info.addClassName("detail-grid");
        addRow(info, "Lokasi", report.getLocation(), false);
        addRow(info, report.isLost() ? "Tanggal hilang" : "Tanggal ditemukan",
                presenter.formatDate(report.getIncidentDate()), false);
        addRow(info, "Dilaporkan", presenter.formatDateTime(report.getCreatedAt()), false);
        addRow(info, "Pelapor", reporterName == null || reporterName.isBlank() ? "-" : reporterName, false);
        addRow(info, "Deskripsi",
                report.getDescription().isBlank() ? "Tanpa deskripsi." : report.getDescription(), true);

        Div contact = new Div(WhatsAppLink.create(report, reporterName, reporterPhone, ownReport));
        contact.addClassName("detail-contact");

        body.add(title, pills, info, contact);
        dialog.add(body);

        Button closeBtn = new Button("Tutup", e -> dialog.close());
        if (report.isOpen()) {
            Button matchBtn = new Button("Cocokkan AI", e -> {
                dialog.close();
                onMatch.run();
            });
            matchBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            dialog.getFooter().add(closeBtn, matchBtn);
        } else {
            closeBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            dialog.getFooter().add(closeBtn);
        }
        dialog.open();
    }

    private static void addRow(Div grid, String label, String value, boolean multiline) {
        Span labelSpan = new Span(label);
        labelSpan.addClassName("detail-label");
        Span valueSpan = new Span(value);
        valueSpan.addClassName(multiline ? "detail-desc" : "detail-value");
        grid.add(labelSpan, valueSpan);
    }
}
