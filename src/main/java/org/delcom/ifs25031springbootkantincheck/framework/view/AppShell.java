package org.delcom.ifs25031springbootkantincheck.framework.view;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.component.page.Inline;
import com.vaadin.flow.component.page.Meta;
import com.vaadin.flow.component.page.Push;
import com.vaadin.flow.server.AppShellSettings;

/**
 * Konfigurasi shell Vaadin: stylesheet global, viewport responsif, dan Push
 * agar hasil analisis AI asinkron bisa langsung diperbarui lewat {@code ui.access}.
 */
@StyleSheet("styles.css")
@Meta(name = "viewport", content = "width=device-width, initial-scale=1, viewport-fit=cover")
@Meta(name = "theme-color", content = "#064E3B")
@Push
public class AppShell implements AppShellConfigurator {

    /**
     * Indikator koneksi bawaan Vaadin berada di luar landmark sehingga axe melaporkan
     * pelanggaran "region". Skrip kecil ini menjadikannya region bernama.
     */
    private static final String LANDMARK_SCRIPT =
            "(function(){var f=function(n){if(n.localName==='vaadin-connection-indicator'){"
                    + "n.setAttribute('role','region');"
                    + "n.setAttribute('aria-label','Status koneksi');}};"
                    + "document.querySelectorAll('vaadin-connection-indicator').forEach(f);"
                    + "new MutationObserver(function(ms){ms.forEach(function(m){"
                    + "m.addedNodes.forEach(f);});}).observe(document.documentElement,"
                    + "{childList:true,subtree:true});})();";

    @Override
    public void configurePage(AppShellSettings settings) {
        settings.addInlineWithContents(
                Inline.Position.APPEND, LANDMARK_SCRIPT, Inline.Wrapping.JAVASCRIPT);
    }
}
