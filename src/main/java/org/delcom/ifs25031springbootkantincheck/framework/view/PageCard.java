package org.delcom.ifs25031springbootkantincheck.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;

/** Kartu konten halaman (putih, sudut membulat, bayangan halus). */
public class PageCard extends Div {

    public PageCard() {
        addClassName("kc-card");
    }

    public PageCard(Component... components) {
        this();
        add(components);
    }
}
