package org.delcom.ifs25031springbootkantincheck.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import org.delcom.ifs25031springbootkantincheck.domain.entity.AvailabilityStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DailyMenuStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.PeriodStatus;

/**
 * Kumpulan helper tampilan agar seluruh view memakai bahasa visual yang sama:
 * hijau kampus (#064E3B), aksen emerald (#10B981), latar slate terang, dan
 * kartu putih bersudut membulat seperti aplikasi React sebelumnya.
 */
public final class Ui {

    public static final String GREEN = "#064E3B";
    public static final String GREEN_DARK = "#053F30";
    public static final String EMERALD = "#10B981";
    public static final String EMERALD_DARK = "#059669";
    public static final String SLATE_BG = "#F8FAFC";
    public static final String SLATE_BORDER = "#E2E8F0";
    public static final String SLATE_TEXT = "#0F172A";
    public static final String SLATE_MUTED = "#64748B";

    private Ui() {
    }

    public static Div card() {
        Div card = new Div();
        card.getStyle()
                .set("background", "#FFFFFF")
                .set("border", "1px solid " + SLATE_BORDER)
                .set("border-radius", "16px")
                .set("box-shadow", "0 1px 3px rgba(15,23,42,.06)")
                .set("padding", "20px")
                .set("box-sizing", "border-box");
        return card;
    }

    public static Div card(Component... content) {
        Div card = card();
        card.add(content);
        return card;
    }

    public static Div flushCard() {
        Div card = card();
        card.getStyle().set("padding", "0").set("overflow", "hidden");
        return card;
    }

    public static VerticalLayout column(String gap) {
        VerticalLayout layout = new VerticalLayout();
        layout.setPadding(false);
        layout.setSpacing(false);
        layout.getStyle().set("gap", gap).set("width", "100%");
        return layout;
    }

    public static HorizontalLayout row(String gap) {
        HorizontalLayout layout = new HorizontalLayout();
        layout.setPadding(false);
        layout.setSpacing(false);
        layout.setAlignItems(FlexComponent.Alignment.CENTER);
        layout.getStyle().set("gap", gap).set("width", "100%");
        return layout;
    }

    public static HorizontalLayout rowBetween(String gap) {
        HorizontalLayout layout = row(gap);
        layout.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        return layout;
    }

    public static H1 pageTitle(String text) {
        H1 title = new H1(text);
        title.getStyle()
                .set("font-size", "24px")
                .set("line-height", "1.3")
                .set("font-weight", "700")
                .set("color", SLATE_TEXT)
                .set("margin", "0");
        return title;
    }

    public static H2 sectionTitle(String text) {
        H2 title = new H2(text);
        title.getStyle()
                .set("font-size", "17px")
                .set("line-height", "1.3")
                .set("font-weight", "700")
                .set("color", SLATE_TEXT)
                .set("margin", "0");
        return title;
    }

    public static H3 smallTitle(String text) {
        H3 title = new H3(text);
        title.getStyle()
                .set("font-size", "14px")
                .set("font-weight", "700")
                .set("color", SLATE_TEXT)
                .set("margin", "0");
        return title;
    }

    public static Span muted(String text) {
        Span span = new Span(text);
        span.getStyle()
                .set("font-size", "13px")
                .set("color", SLATE_MUTED)
                .set("line-height", "1.5");
        return span;
    }

    public static Span text(String text) {
        Span span = new Span(text);
        span.getStyle()
                .set("font-size", "13px")
                .set("color", "#334155")
                .set("line-height", "1.55");
        return span;
    }

    public static Span strong(String text) {
        Span span = new Span(text);
        span.getStyle()
                .set("font-size", "13px")
                .set("font-weight", "700")
                .set("color", SLATE_TEXT);
        return span;
    }

    public static Span badge(String text, String background, String color) {
        Span badge = new Span(text);
        badge.getStyle()
                .set("display", "inline-flex")
                .set("align-items", "center")
                .set("gap", "4px")
                .set("padding", "2px 8px")
                .set("border-radius", "7px")
                .set("font-size", "11px")
                .set("font-weight", "700")
                .set("background", background)
                .set("color", color)
                .set("white-space", "nowrap");
        return badge;
    }

    public static Span successBadge(String text) {
        return badge(text, "#ECFDF5", "#047857");
    }

    public static Span warningBadge(String text) {
        return badge(text, "#FFFBEB", "#B45309");
    }

    public static Span dangerBadge(String text) {
        return badge(text, "#FEF2F2", "#B91C1C");
    }

    public static Span infoBadge(String text) {
        return badge(text, "#EFF6FF", "#1D4ED8");
    }

    public static Button primary(String text, VaadinIcon icon) {
        Button button = icon == null ? new Button(text) : new Button(text, new Icon(icon));
        button.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        button.getStyle()
                .set("background", GREEN)
                .set("color", "#FFFFFF")
                .set("border-radius", "10px")
                .set("font-size", "13px")
                .set("font-weight", "600")
                .set("box-shadow", "none")
                .set("cursor", "pointer");
        return button;
    }

    public static Button emerald(String text, VaadinIcon icon) {
        Button button = icon == null ? new Button(text) : new Button(text, new Icon(icon));
        button.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        button.getStyle()
                .set("background", EMERALD)
                .set("color", "#FFFFFF")
                .set("border-radius", "10px")
                .set("font-size", "13px")
                .set("font-weight", "600")
                .set("box-shadow", "none")
                .set("cursor", "pointer");
        return button;
    }

    public static Button ghost(String text, VaadinIcon icon) {
        Button button = icon == null ? new Button(text) : new Button(text, new Icon(icon));
        button.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        button.getStyle()
                .set("color", GREEN)
                .set("font-size", "13px")
                .set("font-weight", "600")
                .set("border-radius", "9px")
                .set("cursor", "pointer");
        return button;
    }

    public static Button soft(String text, VaadinIcon icon) {
        Button button = icon == null ? new Button(text) : new Button(text, new Icon(icon));
        button.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        button.getStyle()
                .set("background", "#F1F5F9")
                .set("color", "#334155")
                .set("font-size", "12px")
                .set("font-weight", "600")
                .set("border-radius", "9px")
                .set("cursor", "pointer");
        return button;
    }

    public static Button danger(String text, VaadinIcon icon) {
        Button button = icon == null ? new Button(text) : new Button(text, new Icon(icon));
        button.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY);
        button.getStyle()
                .set("color", "#B91C1C")
                .set("font-size", "12px")
                .set("font-weight", "600")
                .set("border-radius", "9px")
                .set("cursor", "pointer");
        return button;
    }

    public static Icon icon(VaadinIcon icon, String color, int size) {
        Icon result = new Icon(icon);
        result.getStyle()
                .set("color", color)
                .set("width", size + "px")
                .set("height", size + "px");
        return result;
    }

    /**
     * Foto menu: aset React lama memakai /src/assets/images, sedangkan Vaadin
     * menyajikan aset dari /images. Data URL dan URL https dibiarkan apa adanya.
     */
    public static String photoSrc(String raw) {
        if (raw == null || raw.isBlank()) {
            return "/images/menu_ayam_bakar_1797083555054.jpg";
        }
        String value = raw.trim();
        if (value.startsWith("/src/assets/images/")) {
            return "/images/" + value.substring("/src/assets/images/".length());
        }
        return value;
    }

    public static Image foodImage(String raw, String alt, String height) {
        Image image = new Image(photoSrc(raw), alt == null ? "Foto menu" : alt);
        image.getStyle()
                .set("width", "100%")
                .set("height", height)
                .set("object-fit", "cover")
                .set("display", "block");
        return image;
    }

    public static Div avatar(String initials) {
        Div avatar = new Div(new Span(initials));
        avatar.getStyle()
                .set("width", "34px")
                .set("height", "34px")
                .set("border-radius", "999px")
                .set("background", EMERALD)
                .set("color", "#FFFFFF")
                .set("display", "flex")
                .set("align-items", "center")
                .set("justify-content", "center")
                .set("font-size", "11px")
                .set("font-weight", "700")
                .set("flex-shrink", "0");
        return avatar;
    }

    public static Div iconCircle(VaadinIcon icon, String background) {
        Div circle = new Div(icon(icon, "#FFFFFF", 22));
        circle.getStyle()
                .set("width", "48px")
                .set("height", "48px")
                .set("border-radius", "999px")
                .set("background", background)
                .set("display", "flex")
                .set("align-items", "center")
                .set("justify-content", "center")
                .set("flex-shrink", "0");
        return circle;
    }

    public static VerticalLayout emptyState(VaadinIcon icon, String title, String subtitle) {
        VerticalLayout layout = new VerticalLayout();
        layout.setPadding(false);
        layout.setSpacing(false);
        layout.setAlignItems(FlexComponent.Alignment.CENTER);
        layout.getStyle()
                .set("padding", "40px 20px")
                .set("text-align", "center")
                .set("color", SLATE_MUTED)
                .set("gap", "6px");
        Icon graphic = icon(icon, "#CBD5E1", 34);
        layout.add(graphic, strong(title), muted(subtitle));
        return layout;
    }

    public static void fullWidth(Component component) {
        component.getElement().getStyle().set("width", "100%");
    }

    /** Kartu ringkasan statistik dengan ikon berwarna, nilai besar, dan catatan kecil. */
    public static Div statCard(VaadinIcon icon, String label, String value, String note, String color) {
        Div iconBox = iconCircle(icon, color);
        iconBox.getStyle().set("width", "42px").set("height", "42px");

        Span labelSpan = new Span(label);
        labelSpan.getStyle().set("font-size", "11.5px").set("font-weight", "700")
                .set("text-transform", "uppercase").set("letter-spacing", ".04em")
                .set("color", SLATE_MUTED);
        Span valueSpan = new Span(value);
        valueSpan.getStyle().set("font-size", "24px").set("font-weight", "800")
                .set("color", SLATE_TEXT).set("line-height", "1.15");
        Span noteSpan = new Span(note == null ? "" : note);
        noteSpan.getStyle().set("font-size", "11.5px").set("color", SLATE_MUTED);

        VerticalLayout text = new VerticalLayout(labelSpan, valueSpan, noteSpan);
        text.setPadding(false);
        text.setSpacing(false);
        text.getStyle().set("gap", "2px");

        HorizontalLayout row = row("12px");
        row.setAlignItems(FlexComponent.Alignment.CENTER);
        row.add(iconBox, text);

        Div card = card(row);
        card.getStyle().set("min-width", "180px").set("flex", "1 1 190px");
        return card;
    }

    /** Header halaman: judul + subjudul di kiri, aksi di kanan. */
    public static Div pageHeader(String title, String subtitle, Component... actions) {
        VerticalLayout text = new VerticalLayout(pageTitle(title), muted(subtitle));
        text.setPadding(false);
        text.setSpacing(false);
        text.getStyle().set("gap", "4px");

        HorizontalLayout right = row("8px");
        right.setJustifyContentMode(FlexComponent.JustifyContentMode.END);
        right.setWidth("auto");
        right.add(actions);

        HorizontalLayout bar = rowBetween("16px");
        bar.setAlignItems(FlexComponent.Alignment.CENTER);
        bar.add(text, right);
        bar.getStyle().set("flex-wrap", "wrap");

        Div wrapper = new Div(bar);
        wrapper.setWidthFull();
        return wrapper;
    }

    /** Kartu bagian dengan judul, subjudul opsional, dan isi. */
    public static Div sectionCard(String title, String subtitle, Component... body) {
        VerticalLayout content = column("10px");
        if (title != null && !title.isBlank()) {
            content.add(sectionTitle(title));
        }
        if (subtitle != null && !subtitle.isBlank()) {
            content.add(muted(subtitle));
        }
        content.add(body);
        return card(content);
    }

    public static void styleGrid(Grid<?> grid) {
        grid.addThemeVariants(GridVariant.LUMO_NO_BORDER, GridVariant.LUMO_ROW_STRIPES);
        grid.setWidthFull();
        grid.addClassName("kc-grid");
        grid.getStyle().set("font-size", "13px");
    }

    public static Span availabilityBadge(AvailabilityStatus status) {
        return status == AvailabilityStatus.TERSEDIA
                ? successBadge("Tersedia")
                : dangerBadge("Habis");
    }

    public static Span dailyBadge(DailyMenuStatus status) {
        return status == DailyMenuStatus.AKTIF
                ? successBadge("Aktif")
                : badge("Nonaktif", "#F1F5F9", "#64748B");
    }

    public static Span periodBadge(PeriodStatus status) {
        return status == PeriodStatus.OPEN
                ? successBadge("Periode dibuka")
                : dangerBadge("Periode ditutup");
    }
}
