package org.delcom.ifs25018springbootcampuslost.framework.view;

import com.vaadin.flow.component.html.Span;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportCategory;

/**
 * Ikon sederhana berbasis CSS (lihat styles.css, kelas ui-icon). Tampil di semua browser dan
 * tidak bergantung pada set ikon Vaadin. Warna mengikuti warna teks sekitarnya.
 */
final class UiIcon {

    private UiIcon() {
    }

    /**
     * Nama yang tersedia: search, plus, picture, list, user, users, chat, pin, calendar, more, cards,
     * bell, serta cat-wallet, cat-electronics, cat-keys, cat-bag, cat-clothing, cat-books, cat-bottle, cat-other.
     */
    static Span create(String name) {
        Span icon = new Span();
        icon.addClassNames("ui-icon", "ui-icon-" + name);
        icon.getElement().setAttribute("aria-hidden", "true");
        return icon;
    }

    /** Nama ikon untuk kategori barang. */
    static String nameFor(ReportCategory category) {
        return switch (category) {
            case WALLET_CARD -> "cat-wallet";
            case ELECTRONICS -> "cat-electronics";
            case KEYS -> "cat-keys";
            case BAG -> "cat-bag";
            case CLOTHING -> "cat-clothing";
            case BOOKS -> "cat-books";
            case BOTTLE -> "cat-bottle";
            case OTHER -> "cat-other";
        };
    }
}
