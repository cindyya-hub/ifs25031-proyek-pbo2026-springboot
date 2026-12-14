package org.delcom.ifs25031springbootkantincheck.framework.view;

import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;

/** Notifikasi toast singkat untuk umpan balik aksi pengguna. */
public final class Notifier {

    private Notifier() {
    }

    public static void success(String message) {
        show(message, NotificationVariant.LUMO_SUCCESS, 3200);
    }

    public static void error(String message) {
        show(message, NotificationVariant.LUMO_ERROR, 5200);
    }

    private static void show(String message, NotificationVariant variant, int duration) {
        Notification notification = Notification.show(
                message, duration, Notification.Position.TOP_CENTER);
        notification.addThemeVariants(variant);
    }
}
