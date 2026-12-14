package org.delcom.ifs25031springbootkantincheck.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;

/** Dialog standar aplikasi dengan header hijau dan footer aksi rata kanan. */
public class ModalDialog extends Dialog {

    private final ProgressBar progress = new ProgressBar();
    private final HorizontalLayout footer = new HorizontalLayout();

    public ModalDialog(String title) {
        setClassName("kc-dialog");
        setModal(true);
        setDraggable(false);
        setResizable(false);
        setCloseOnOutsideClick(false);

        Span heading = new Span(title);
        heading.addClassName("kc-dialog-title");
        getHeader().add(heading);

        progress.setIndeterminate(true);
        progress.setVisible(false);
        progress.setWidthFull();

        footer.addClassName("kc-dialog-footer");
        footer.setWidthFull();
        footer.setJustifyContentMode(HorizontalLayout.JustifyContentMode.END);
        getFooter().add(footer);
    }

    public void addBody(Component... components) {
        add(components);
        add(progress);
    }

    public void addActions(Button... buttons) {
        footer.add(buttons);
    }

    public void setBusy(boolean busy) {
        progress.setVisible(busy);
    }
}
