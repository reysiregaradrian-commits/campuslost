package org.delcom.ifs25018springbootcampuslost.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import org.delcom.ifs25018springbootcampuslost.domain.entity.Report;

/** Foto kecil barang yang bisa diklik untuk memperbesar. */
final class ReportThumbnail {

    private ReportThumbnail() {
    }

    static Component create(Report report, int width, int height) {
        if (report.getPhotoPath() == null || report.getPhotoPath().isBlank()) {
            Div empty = new Div(UiIcon.create("picture"));
            empty.addClassName("thumb-empty");
            empty.setTitle("Tidak ada foto");
            return empty;
        }
        String imageUrl = "/uploads/" + report.getPhotoPath();
        Image img = new Image(imageUrl, report.getItemName());
        img.setWidth(width + "px");
        img.setHeight(height + "px");
        img.getElement().setAttribute("width", String.valueOf(width));
        img.getElement().setAttribute("height", String.valueOf(height));
        img.getElement().setAttribute("loading", "lazy");
        img.getElement().setAttribute("decoding", "async");
        img.setTitle("Klik untuk memperbesar");
        img.addClassName("thumb");
        img.getStyle().set("cursor", "pointer");
        img.addClickListener(e -> ImagePreviewDialog.open(imageUrl, report.getItemName()));
        return img;
    }

    static Span badge(String text, String cssClass) {
        Span badge = new Span(text);
        badge.addClassNames("pill", cssClass);
        return badge;
    }

    static Span typeBadge(Report report) {
        return badge(report.getType().getLabel(), report.isLost() ? "pill-lost" : "pill-found");
    }

    static Span statusBadge(Report report) {
        return badge(report.getStatus().getLabel(), report.isOpen() ? "pill-open" : "pill-done");
    }
}
