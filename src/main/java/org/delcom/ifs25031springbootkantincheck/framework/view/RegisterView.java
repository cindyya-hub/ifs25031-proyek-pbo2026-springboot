package org.delcom.ifs25031springbootkantincheck.framework.view;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import org.delcom.ifs25031springbootkantincheck.domain.exception.DomainException;
import org.delcom.ifs25031springbootkantincheck.framework.auth.AuthSession;
import org.delcom.ifs25031springbootkantincheck.framework.bootstrap.DataBootstrap;
import org.delcom.ifs25031springbootkantincheck.usecase.AuthUseCase;

/** Halaman pendaftaran akun mahasiswa. */
@Route("register")
@PageTitle("Daftar | KantinCheck")
public class RegisterView extends VerticalLayout implements BeforeEnterObserver {

    private final AuthUseCase authUseCase;
    private final AuthSession authSession;
    private final DataBootstrap dataBootstrap;

    private final TextField nama = new TextField("Nama lengkap");
    private final TextField nim = new TextField("NIM");
    private final ComboBox<String> prodi = new ComboBox<>("Program studi");
    private final TextField username = new TextField("Username");
    private final EmailField email = new EmailField("Email kampus");
    private final PasswordField password = new PasswordField("Password");
    private final PasswordField confirm = new PasswordField("Ulangi password");
    private final Button registerButton = new Button("Daftar");
    private final ProgressBar progress = new ProgressBar();

    public RegisterView(AuthUseCase authUseCase, AuthSession authSession, DataBootstrap dataBootstrap) {
        this.authUseCase = authUseCase;
        this.authSession = authSession;
        this.dataBootstrap = dataBootstrap;

        setSizeFull();
        setPadding(false);
        setSpacing(false);
        getElement().setAttribute("role", "main");
        addClassName("kc-hero");

        Div card = buildCard();
        VerticalLayout wrapper = new VerticalLayout(card);
        wrapper.setPadding(false);
        wrapper.setSpacing(false);
        wrapper.setSizeFull();
        wrapper.setAlignItems(FlexComponent.Alignment.CENTER);
        wrapper.setJustifyContentMode(FlexComponent.JustifyContentMode.CENTER);
        wrapper.setWidthFull();
        add(wrapper);
    }

    private Div buildCard() {
        H1 title = new H1("Buat akun mahasiswa");
        title.getStyle().set("font-size", "24px").set("margin", "0 0 4px")
                .set("font-weight", "800").set("color", Ui.SLATE_TEXT);
        Paragraph subtitle = new Paragraph("Daftar untuk memilih menu kantin harian Anda.");
        subtitle.getStyle().set("margin", "0 0 16px").set("color", Ui.SLATE_MUTED)
                .set("font-size", "13px");

        nama.setWidthFull();
        nama.setPlaceholder("Nama sesuai KTM");
        nim.setWidthFull();
        nim.setPlaceholder("contoh: 11S23031");
        prodi.setWidthFull();
        prodi.setItems("Informatika", "Sistem Informasi", "Teknologi Informasi",
                "Teknik Elektro", "Manajemen Rekayasa", "Teknik Bioproses");
        prodi.setAllowCustomValue(true);
        prodi.setPlaceholder("Pilih atau ketik program studi");
        username.setWidthFull();
        username.setHelperText("Minimal 3 karakter, unik.");
        email.setWidthFull();
        email.setPlaceholder("nama@students.del.ac.id");
        password.setWidthFull();
        password.setHelperText("Minimal 8 karakter.");
        confirm.setWidthFull();

        Div nameRow = new Div(nama, nim);
        nameRow.getStyle().set("display", "grid").set("grid-template-columns",
                "repeat(auto-fit, minmax(180px, 1fr))").set("gap", "10px");
        Div accountRow = new Div(username, email);
        accountRow.getStyle().set("display", "grid").set("grid-template-columns",
                "repeat(auto-fit, minmax(180px, 1fr))").set("gap", "10px");
        Div passwordRow = new Div(password, confirm);
        passwordRow.getStyle().set("display", "grid").set("grid-template-columns",
                "repeat(auto-fit, minmax(180px, 1fr))").set("gap", "10px");

        progress.setIndeterminate(true);
        progress.setVisible(false);
        progress.setWidthFull();

        registerButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        registerButton.setWidthFull();
        registerButton.addClickShortcut(Key.ENTER);
        registerButton.addClickListener(e -> submit());
        registerButton.getStyle().set("background", Ui.GREEN)
                .set("border-radius", "10px").set("font-weight", "700");

        Paragraph loginLine = new Paragraph(
                new Span("Sudah punya akun? "),
                new RouterLink("Masuk di sini", LoginView.class));
        loginLine.getStyle().set("margin", "14px 0 0").set("font-size", "12.5px");

        Div card = new Div(title, subtitle, nameRow, prodi, accountRow, passwordRow,
                progress, registerButton, loginLine);
        card.addClassName("kc-card");
        card.getStyle().set("width", "min(620px, 94vw)")
                .set("display", "flex").set("flex-direction", "column").set("gap", "10px");
        return card;
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (authSession.isLoggedIn()) {
            event.forwardTo(HomeView.class);
        }
    }

    private void submit() {
        if (!password.getValue().equals(confirm.getValue())) {
            Notifier.error("Konfirmasi password tidak sama.");
            return;
        }
        if (email.getValue() == null || email.getValue().isBlank()) {
            Notifier.error("Email kampus wajib diisi.");
            return;
        }

        setBusy(true);
        try {
            dataBootstrap.ensureReady();
            authUseCase.registerStudent(
                    nama.getValue(),
                    nim.getValue(),
                    prodi.getValue(),
                    username.getValue(),
                    email.getValue(),
                    password.getValue());
            Notifier.success("Registrasi berhasil. Silakan masuk.");
            UI.getCurrent().navigate(LoginView.class);
        } catch (DomainException exception) {
            Notifier.error(exception.getMessage());
        } catch (RuntimeException exception) {
            Notifier.error("Registrasi gagal diproses. Silakan coba lagi.");
        } finally {
            setBusy(false);
        }
    }

    private void setBusy(boolean busy) {
        progress.setVisible(busy);
        registerButton.setEnabled(!busy);
        registerButton.setText(busy ? "Menyimpan..." : "Daftar");
    }
}
