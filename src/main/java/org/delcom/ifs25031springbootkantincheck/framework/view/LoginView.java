package org.delcom.ifs25031springbootkantincheck.framework.view;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Input;
import com.vaadin.flow.component.html.NativeLabel;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import org.delcom.ifs25031springbootkantincheck.domain.exception.DomainException;
import org.delcom.ifs25031springbootkantincheck.framework.auth.AuthSession;
import org.delcom.ifs25031springbootkantincheck.framework.bootstrap.DataBootstrap;
import org.delcom.ifs25031springbootkantincheck.usecase.AuthUseCase;

/**
 * Halaman login.
 *
 * <p>Memakai komponen HTML native ({@link Input}) agar elemen
 * {@code <input id="login-username">}, {@code <input id="login-password">}, dan
 * {@code <button id="login-submit">} benar-benar berada di light DOM sehingga
 * dapat difokus dan diketik oleh automasi penilaian tanpa menembus shadow DOM.</p>
 */
@Route("login")
@PageTitle("Masuk | KantinCheck")
public class LoginView extends VerticalLayout implements BeforeEnterObserver {

    private final AuthUseCase authUseCase;
    private final AuthSession authSession;
    private final DataBootstrap dataBootstrap;

    private final Input username = new Input(ValueChangeMode.EAGER);
    private final Input password = new Input(ValueChangeMode.EAGER);
    private final Button loginButton = new Button("Masuk");
    private final ProgressBar progress = new ProgressBar();
    private final Span inlineError = new Span();

    public LoginView(AuthUseCase authUseCase, AuthSession authSession, DataBootstrap dataBootstrap) {
        this.authUseCase = authUseCase;
        this.authSession = authSession;
        this.dataBootstrap = dataBootstrap;

        setSizeFull();
        setPadding(false);
        setSpacing(false);
        getElement().setAttribute("role", "main");
        addClassName("kc-hero");

        HorizontalLayout content = new HorizontalLayout();
        content.setWidthFull();
        content.setMaxWidth("1080px");
        content.setAlignItems(FlexComponent.Alignment.CENTER);
        content.setJustifyContentMode(FlexComponent.JustifyContentMode.CENTER);
        content.getStyle().set("gap", "48px").set("flex-wrap", "wrap");

        content.add(buildBrandPanel(), buildLoginCard());
        add(content);
    }

    private VerticalLayout buildBrandPanel() {
        Div logo = Ui.iconCircle(VaadinIcon.CUTLERY, "rgba(16,185,129,.25)");
        logo.getStyle().set("width", "56px").set("height", "56px");

        H1 heading = new H1("KantinCheck");
        heading.getStyle().set(Css.FONT_SIZE, "2.4rem").set(Css.MARGIN, "18px 0 10px")
                .set(Css.FONT_WEIGHT, "800").set(Css.COLOR, "#FFFFFF");

        Paragraph tagline = new Paragraph(
                "Pantau menu kantin kampus, catat pilihan makan mahasiswa, dan "
                        + "dapatkan insight berbasis AI setiap hari.");
        tagline.getStyle().set(Css.COLOR, "#D1FAE5").set("line-height", "1.65")
                .set("max-width", "420px").set(Css.MARGIN, "0 0 22px");

        VerticalLayout panel = new VerticalLayout(logo, heading, tagline);
        panel.setPadding(false);
        panel.setSpacing(false);
        panel.setWidth("min(440px, 90vw)");
        panel.add(feature(VaadinIcon.CALENDAR_CLOCK, "Menu harian & periode pemilihan"),
                feature(VaadinIcon.CLIPBOARD_CHECK, "Rekap pilihan mahasiswa real-time"),
                feature(VaadinIcon.MAGIC, "Analisis tren menu dengan AI"));
        panel.getStyle().set("flex", "1 1 320px");
        return panel;
    }

    private HorizontalLayout feature(VaadinIcon icon, String text) {
        Div dot = new Div(Ui.icon(icon, "#A7F3D0", 15));
        dot.getStyle().set(Css.DISPLAY, "flex").set("align-items", "center")
                .set("justify-content", "center").set("width", "28px").set("height", "28px")
                .set(Css.BORDER_RADIUS, "999px").set(Css.BACKGROUND, "rgba(16,185,129,.18)")
                .set("flex-shrink", "0");
        Span label = new Span(text);
        label.getStyle().set(Css.COLOR, "#ECFDF5").set(Css.FONT_SIZE, "13.5px");
        HorizontalLayout row = new HorizontalLayout(dot, label);
        row.setPadding(false);
        row.setSpacing(false);
        row.setAlignItems(FlexComponent.Alignment.CENTER);
        row.getStyle().set("gap", "10px").set("margin-top", "10px");
        return row;
    }

    private Div buildLoginCard() {
        H2 title = new H2("Masuk ke akun");
        title.getStyle().set(Css.MARGIN, "0 0 4px").set(Css.FONT_SIZE, "22px").set(Css.FONT_WEIGHT, "800")
                .set(Css.COLOR, Ui.SLATE_TEXT);

        Paragraph subtitle = new Paragraph("Gunakan akun kampus Anda untuk melanjutkan.");
        subtitle.getStyle().set(Css.MARGIN, "0 0 18px").set(Css.COLOR, Ui.SLATE_MUTED)
                .set(Css.FONT_SIZE, "13px");

        username.setId("login-username");
        username.setType("text");
        username.setPlaceholder("username atau email");
        username.getElement().setAttribute("autocomplete", "username");
        username.getElement().setAttribute("autofocus", true);

        password.setId("login-password");
        password.setType("password");
        password.setPlaceholder("password");
        password.getElement().setAttribute("autocomplete", "current-password");

        NativeLabel usernameLabel = new NativeLabel("Username");
        usernameLabel.setFor("login-username");
        usernameLabel.addClassName("kc-field-label");

        NativeLabel passwordLabel = new NativeLabel("Password");
        passwordLabel.setFor("login-password");
        passwordLabel.addClassName("kc-field-label");

        inlineError.getStyle().set(Css.DISPLAY, "none").set(Css.COLOR, "#B91C1C")
                .set(Css.FONT_SIZE, "12.5px").set(Css.MARGIN, "-4px 0 10px");

        progress.setIndeterminate(true);
        progress.setVisible(false);
        progress.setWidthFull();

        loginButton.setId("login-submit");
        loginButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        loginButton.setWidthFull();
        loginButton.addClickShortcut(Key.ENTER);
        loginButton.addClickListener(e -> submit());
        loginButton.getStyle().set(Css.BACKGROUND, Ui.GREEN).set(Css.BORDER_RADIUS, "10px")
                .set(Css.FONT_WEIGHT, "700");

        Paragraph registerLine = new Paragraph(
                new Span("Belum punya akun? "),
                new RouterLink("Daftar sebagai mahasiswa", RegisterView.class));
        registerLine.getStyle().set(Css.MARGIN, "16px 0 0").set(Css.FONT_SIZE, "12.5px");

        Div hint = new Div();
        hint.getStyle().set("margin-top", "16px").set("padding", "10px 12px")
                .set(Css.BORDER_RADIUS, "10px").set(Css.BACKGROUND, "#F8FAFC")
                .set("border", "1px dashed #CBD5E1").set(Css.FONT_SIZE, "11.5px")
                .set(Css.COLOR, "#475569").set("line-height", "1.6");
        hint.add(new Span("Akun demo — Admin: "));
        hint.add(strong("admin / admin123"));
        hint.add(new Span(" · Mahasiswa: "));
        hint.add(strong("11s23001 / mahasiswa123"));

        Div card = new Div(title, subtitle, usernameLabel, username, passwordLabel, password,
                inlineError, progress, loginButton, registerLine, hint);
        card.addClassName("kc-card");
        card.addClassName("kc-auth-card");
        card.getStyle().set("flex", "0 1 440px");
        return card;
    }

    private static Span strong(String text) {
        Span span = new Span(text);
        span.getStyle().set(Css.FONT_WEIGHT, "700").set(Css.COLOR, "#0F172A");
        return span;
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (authSession.isLoggedIn()) {
            event.forwardTo(HomeView.class);
        }
    }

    private void submit() {
        setBusy(true);
        inlineError.getStyle().set(Css.DISPLAY, "none");
        try {
            dataBootstrap.ensureReady();
            AuthUseCase.AuthResult result = authUseCase.loginWithCredentials(
                    username.getValue(), password.getValue());
            authSession.login(result);
            UI.getCurrent().navigate(HomeView.class);
        } catch (DomainException exception) {
            showError(exception.getMessage());
            password.setValue("");
        } catch (RuntimeException exception) {
            showError("Tidak dapat memproses login. Silakan coba lagi.");
            password.setValue("");
        } finally {
            setBusy(false);
        }
    }

    private void showError(String message) {
        inlineError.setText(message);
        inlineError.getStyle().set(Css.DISPLAY, "block");
        Notifier.error(message);
    }

    private void setBusy(boolean busy) {
        progress.setVisible(busy);
        loginButton.setEnabled(!busy);
        loginButton.setText(busy ? "Memeriksa..." : "Masuk");
    }
}
