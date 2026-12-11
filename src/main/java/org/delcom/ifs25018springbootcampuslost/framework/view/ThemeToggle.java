package org.delcom.ifs25018springbootcampuslost.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;

/**
 * Tombol pengganti mode terang / gelap. Pilihan disimpan di localStorage browser dan diterapkan
 * lewat atribut data-cl-theme pada elemen html (lihat bagian "MODE GELAP" di styles.css).
 * Ikon bulan berubah menjadi matahari lewat CSS, jadi tidak perlu bolak-balik ke server.
 */
final class ThemeToggle {

    private static final String TOGGLE_SCRIPT =
            "var d=document.documentElement;"
                    + "var n=d.getAttribute('data-cl-theme')==='dark'?'light':'dark';"
                    + "d.setAttribute('data-cl-theme',n);"
                    + "try{localStorage.setItem('cl-theme',n);}catch(e){}";

    private ThemeToggle() {
    }

    static Button create() {
        Button button = new Button(UiIcon.create("moon"));
        button.addClassNames("bell-btn", "theme-btn");
        button.getElement().setAttribute("aria-label", "Ganti mode terang atau gelap");
        button.getElement().setAttribute("title", "Mode terang / gelap");
        button.addClickListener(e -> UI.getCurrent().getPage().executeJs(TOGGLE_SCRIPT));
        return button;
    }
}
