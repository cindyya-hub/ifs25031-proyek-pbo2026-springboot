package org.delcom.ifs25031springbootkantincheck.framework.view;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.component.page.Meta;
import com.vaadin.flow.component.page.Push;

/**
 * Konfigurasi shell Vaadin: stylesheet global, viewport responsif, dan Push
 * agar hasil analisis AI asinkron bisa langsung diperbarui lewat {@code ui.access}.
 */
@StyleSheet("styles.css")
@Meta(name = "viewport", content = "width=device-width, initial-scale=1, viewport-fit=cover")
@Meta(name = "theme-color", content = "#064E3B")
@Push
public class AppShell implements AppShellConfigurator {
}
