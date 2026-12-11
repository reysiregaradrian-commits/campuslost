package org.delcom.ifs25018springbootcampuslost.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Span;
import org.delcom.ifs25018springbootcampuslost.domain.PhoneNumber;
import org.delcom.ifs25018springbootcampuslost.domain.entity.Report;

/** Tombol "Hubungi via WhatsApp" dengan pesan awal yang sesuai jenis laporan. */
final class WhatsAppLink {

    private WhatsAppLink() {
    }

    /**
     * @param reporterDisplayName nama pelapor seperti di tabel, contoh "Budi (@budi)"
     * @param phone               nomor ternormalisasi milik pelapor, boleh null
     * @param ownReport           true bila laporan milik pengguna yang sedang login (tombol disembunyikan)
     */
    static Component create(Report report, String reporterDisplayName, String phone, boolean ownReport) {
        if (ownReport) {
            Span hidden = new Span();
            hidden.setVisible(false);
            return hidden;
        }
        if (phone == null || phone.isBlank()) {
            Span none = new Span("Pelapor belum menambahkan nomor WhatsApp.");
            none.addClassName("muted");
            return none;
        }

        String url = PhoneNumber.whatsappUrl(phone, buildMessage(report, shortName(reporterDisplayName)));

        Anchor anchor = new Anchor();
        anchor.setHref(url);
        anchor.setTarget("_blank");
        anchor.getElement().setAttribute("rel", "noopener noreferrer");
        anchor.addClassName("wa-button");
        anchor.add(UiIcon.create("chat"), new Span("Hubungi via WhatsApp"));
        return anchor;
    }

    static String buildMessage(Report report, String name) {
        String greeting = name.isBlank() ? "Halo," : "Halo " + name + ",";
        if (report.isLost()) {
            return greeting + " saya melihat laporan kehilangan \"" + report.getItemName()
                    + "\" di CampusLost. Sepertinya saya menemukan barang itu. Boleh saya bantu mencocokkan cirinya?";
        }
        return greeting + " saya melihat laporan barang temuan \"" + report.getItemName()
                + "\" di CampusLost. Barang saya yang hilang mungkin itu. Boleh saya tanya ciri-cirinya?";
    }

    static String shortName(String displayName) {
        if (displayName == null) {
            return "";
        }
        int idx = displayName.indexOf(" (@");
        return (idx > 0 ? displayName.substring(0, idx) : displayName).trim();
    }
}
