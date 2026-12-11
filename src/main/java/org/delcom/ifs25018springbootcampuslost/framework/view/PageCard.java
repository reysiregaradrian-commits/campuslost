package org.delcom.ifs25018springbootcampuslost.framework.view;

import com.vaadin.flow.component.html.Div;

public final class PageCard {

    private PageCard() {
    }

    public static Div create() {
        Div card = new Div();
        card.addClassName("page-card");
        return card;
    }
}
