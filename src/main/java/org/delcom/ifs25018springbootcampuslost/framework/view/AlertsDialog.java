package org.delcom.ifs25018springbootcampuslost.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import org.delcom.ifs25018springbootcampuslost.adapter.presenter.ReportPresenter;
import org.delcom.ifs25018springbootcampuslost.domain.entity.MatchAlert;

import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Consumer;

/** Daftar pemberitahuan kecocokan. Yang belum dibaca diberi latar berbeda. */
final class AlertsDialog {

    private static final ReportPresenter PRESENTER = new ReportPresenter();

    private AlertsDialog() {
    }

    static void open(List<MatchAlert> alerts, Consumer<MatchAlert> onView) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Pemberitahuan");
        dialog.setWidth("min(92vw, 540px)");

        Div list = new Div();
        list.addClassName("alert-list");

        if (alerts.isEmpty()) {
            Div empty = new Div(new Span(
                    "Belum ada pemberitahuan. Kami akan memberi tahu kamu saat ada barang yang cocok dengan laporanmu."));
            empty.addClassName("alert-empty");
            list.add(empty);
        } else {
            LocalDateTime now = LocalDateTime.now();
            for (MatchAlert alert : alerts) {
                list.add(buildItem(alert, now, dialog, onView));
            }
        }
        dialog.add(list);

        Button close = new Button("Tutup", e -> dialog.close());
        close.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dialog.getFooter().add(close);
        dialog.open();
    }

    private static Div buildItem(MatchAlert alert, LocalDateTime now, Dialog dialog, Consumer<MatchAlert> onView) {
        Span message = new Span(alert.message());
        message.addClassName("alert-message");
        Span meta = new Span(alert.score() + "% cocok, " + PRESENTER.formatAgo(alert.createdAt(), now));
        meta.addClassName("muted");
        Div text = new Div(message, meta);
        text.addClassName("alert-text");

        Button view = new Button("Lihat kecocokan", e -> {
            dialog.close();
            onView.accept(alert);
        });
        view.addThemeVariants(ButtonVariant.LUMO_SMALL);

        Div item = new Div(UiIcon.create("bell"), text, view);
        item.addClassName("alert-item");
        if (!alert.read()) {
            item.addClassName("unread");
        }
        return item;
    }
}
