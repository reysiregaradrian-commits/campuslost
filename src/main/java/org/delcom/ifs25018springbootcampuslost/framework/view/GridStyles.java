package org.delcom.ifs25018springbootcampuslost.framework.view;

import com.vaadin.flow.component.grid.Grid;

public final class GridStyles {

    private GridStyles() {
    }

    public static void apply(Grid<?> grid) {
        grid.addClassName("app-grid");
    }
}

