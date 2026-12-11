package org.delcom.ifs25018springbootcampuslost.framework.view;

import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.ErrorParameter;
import com.vaadin.flow.router.HasErrorParameter;
import com.vaadin.flow.router.NotFoundException;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouteAlias;
import com.vaadin.flow.router.RouterLink;
import jakarta.servlet.http.HttpServletResponse;

@Route("not-found")
@PageTitle("Halaman Tidak Ditemukan | CampusLost")
public class RouteNotFoundView extends VerticalLayout implements HasErrorParameter<NotFoundException> {

    private final Paragraph detail = new Paragraph();

    public RouteNotFoundView() {
        getElement().setAttribute("role", "main");
        getElement().setAttribute("aria-label", "Halaman Tidak Ditemukan");
        setSizeFull();
        setAlignItems(FlexComponent.Alignment.CENTER);
        setJustifyContentMode(FlexComponent.JustifyContentMode.CENTER);
        addClassName("solo-page");

        VerticalLayout card = new VerticalLayout();
        card.setWidth("420px");
        card.setMaxWidth("92vw");
        card.setPadding(true);
        card.setSpacing(false);
        card.addClassName("auth-card");

        H1 title = new H1("Halaman Tidak Ditemukan");
        title.addClassName("page-title");

        detail.addClassName("page-sub");

        RouterLink backLink = new RouterLink("Kembali ke Halaman Masuk", LoginView.class);
        backLink.addClassName("auth-footer");

        card.add(title, detail, backLink);
        add(card);
    }

    @Override
    public int setErrorParameter(BeforeEnterEvent event, ErrorParameter<NotFoundException> parameter) {
        detail.setText("Halaman \"" + event.getLocation().getPath() + "\" tidak ditemukan pada aplikasi CampusLost.");
        return HttpServletResponse.SC_OK;
    }
}
