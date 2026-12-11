package org.delcom.ifs25018springbootcampuslost.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;

/** Kerangka halaman masuk dan daftar: panel merek di kiri, formulir di kanan. */
final class AuthShell {

    /** Taruh foto kampus di sini agar tampil sebagai latar panel masuk (opsional). */
    private static final String CAMPUS_PHOTO = "/META-INF/resources/images/kampus.jpg";

    private AuthShell() {
    }

    static Div create(String title, String subtitle, Component... formContent) {
        Div themeToggle = new Div(ThemeToggle.create());
        themeToggle.addClassName("auth-theme-toggle");
        Div page = new Div(buildBrandPanel(), buildFormSide(title, subtitle, formContent), themeToggle);
        page.addClassName("auth-page");
        return page;
    }

    private static Div buildBrandPanel() {
        Div brand = buildBrand();

        H1 headline = new H1("Kehilangan sesuatu di kampus? Mulai cari dari sini.");
        headline.addClassName("auth-headline");
        Paragraph lede = new Paragraph(
                "Laporkan barang hilang atau temuan, lalu biarkan pencocokan otomatis membantu mempertemukannya.");
        lede.addClassName("auth-lede");
        Div copy = new Div(headline, lede);
        copy.addClassName("auth-copy");

        Div features = new Div(
                feature("pin", "Lapor dalam hitungan detik",
                        "Isi nama barang, lokasi, dan foto. Selesai."),
                feature("search", "Dicocokkan otomatis",
                        "Sistem mencari laporan lawan yang paling mirip."),
                feature("bell", "Kabar langsung ke pemilik",
                        "Pemberitahuan muncul begitu ada kemungkinan cocok.")
        );
        features.addClassName("auth-features");

        Span item = new Span("Dompet kulit hitam");
        item.addClassName("hero-tag-item");
        Span place = new Span("Kantin Gedung 7");
        place.addClassName("hero-tag-place");
        Span status = new Span("Hilang");
        status.addClassNames("pill", "pill-lost");
        Div heroTag = new Div(item, place, status);
        heroTag.addClassName("hero-tag");
        heroTag.getElement().setAttribute("aria-hidden", "true");

        Div panel = new Div(brand, copy, features, heroTag, decoration("auth-orb", "auth-orb-a"),
                decoration("auth-orb", "auth-orb-b"));
        panel.addClassName("auth-brand");
        if (AuthShell.class.getResource(CAMPUS_PHOTO) != null) {
            panel.addClassName("has-photo");
        }
        return panel;
    }

    private static Div buildBrand() {
        Span tag = new Span();
        tag.addClassName("brand-tag");
        Span name = new Span("CampusLost");
        name.addClassName("brand-name");
        Div brand = new Div(tag, name);
        brand.addClassName("brand");
        return brand;
    }

    private static Div feature(String icon, String title, String text) {
        Span iconBox = new Span(UiIcon.create(icon));
        iconBox.addClassName("auth-feature-icon");
        Span heading = new Span(title);
        heading.addClassName("auth-feature-title");
        Span body = new Span(text);
        body.addClassName("auth-feature-text");
        Div copy = new Div(heading, body);
        copy.addClassName("auth-feature-copy");
        Div feature = new Div(iconBox, copy);
        feature.addClassName("auth-feature");
        return feature;
    }

    private static Span decoration(String... classNames) {
        Span span = new Span();
        span.addClassNames(classNames);
        span.getElement().setAttribute("aria-hidden", "true");
        return span;
    }

    private static Div buildFormSide(String title, String subtitle, Component... formContent) {
        Div mobileBrand = buildBrand();
        mobileBrand.addClassName("auth-mobile-brand");

        H1 heading = new H1(title);
        heading.addClassName("page-title");
        Paragraph sub = new Paragraph(subtitle);
        sub.addClassName("page-sub");

        Div card = new Div(heading, sub);
        card.addClassName("auth-card");
        card.add(formContent);

        Div side = new Div(mobileBrand, card);
        side.addClassName("auth-main");
        return side;
    }
}
