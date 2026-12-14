package org.delcom.ifs25031springbootkantincheck.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25031springbootkantincheck.domain.entity.AuthSessionUser;
import org.delcom.ifs25031springbootkantincheck.domain.entity.UserRole;
import org.delcom.ifs25031springbootkantincheck.domain.repository.SystemSettingsRepository;
import org.delcom.ifs25031springbootkantincheck.framework.auth.AuthSession;

import java.util.LinkedHashMap;
import java.util.Map;

/** Halaman pengaturan aplikasi: identitas kampus, jam pemilihan bawaan, dan pengumuman. */
@Route(value = "pengaturan", layout = MainLayout.class)
@PageTitle("Pengaturan | KantinCheck")
public class SettingsView extends VerticalLayout implements BeforeEnterObserver {

    private static final String TIME_PATTERN = "\\d{2}:\\d{2}";

    private final AuthSession authSession;
    private final SystemSettingsRepository settingsRepository;

    private final TextField campusName = new TextField("Nama kampus");
    private final TextField slogan = new TextField("Slogan kantin");
    private final TextField defaultStart = new TextField("Jam pemilihan bawaan — mulai");
    private final TextField defaultEnd = new TextField("Jam pemilihan bawaan — selesai");
    private final TextArea announcement = new TextArea("Pengumuman untuk mahasiswa");
    private final VerticalLayout preview = Ui.column("6px");

    private boolean built;
    private boolean loading;

    public SettingsView(AuthSession authSession, SystemSettingsRepository settingsRepository) {
        this.authSession = authSession;
        this.settingsRepository = settingsRepository;

        setPadding(true);
        setSpacing(false);
        setWidthFull();
        getStyle().set("padding", "20px").set("gap", "18px").set("max-width", "1100px");
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        AuthSessionUser user = authSession.currentUser().orElse(null);
        if (user == null) {
            event.forwardTo(LoginView.class);
            return;
        }
        if (user.role() != UserRole.ADMIN) {
            event.forwardTo(HomeView.class);
            return;
        }
        if (!built) {
            build();
            built = true;
        }
        load();
    }

    private void build() {
        add(Ui.pageHeader("Pengaturan",
                "Atur identitas kampus, jam pemilihan bawaan, dan pengumuman kantin."));

        campusName.setWidthFull();
        campusName.setPlaceholder("Institut Teknologi Del");
        slogan.setWidthFull();
        slogan.setPlaceholder("Kantin lebih teratur, kampus lebih nyaman");
        defaultStart.setWidth("180px");
        defaultStart.setPlaceholder("06:00");
        defaultStart.setHelperText("Format HH:mm");
        defaultEnd.setWidth("180px");
        defaultEnd.setPlaceholder("22:00");
        defaultEnd.setHelperText("Format HH:mm");
        announcement.setWidthFull();
        announcement.setMinRows(3);
        announcement.setMaxRows(6);
        announcement.setPlaceholder("Pengumuman singkat yang tampil di portal mahasiswa.");

        HorizontalLayout times = Ui.row("10px");
        times.setWidth("auto");
        times.add(defaultStart, defaultEnd);

        Button reset = Ui.soft("Muat ulang", VaadinIcon.REFRESH);
        reset.addClickListener(e -> load());
        Button save = Ui.primary("Simpan pengaturan", VaadinIcon.CHECK);
        save.addClickListener(e -> save());

        HorizontalLayout actions = Ui.row("8px");
        actions.setWidth("auto");
        actions.add(reset, save);

        VerticalLayout formBody = Ui.column("12px");
        formBody.add(Ui.sectionTitle("Identitas & operasional"));
        formBody.add(Ui.muted("Nilai ini dipakai sebagai bawaan saat membuat periode pemilihan baru."));
        formBody.add(campusName, slogan, times);

        VerticalLayout announcementBody = Ui.column("10px");
        announcementBody.add(Ui.sectionTitle("Pengumuman kantin"));
        announcementBody.add(Ui.muted("Tampil di portal mahasiswa. Hasil analisis AI juga dapat diterapkan ke sini."));
        announcementBody.add(announcement);
        announcementBody.add(preview);

        VerticalLayout infoBody = Ui.column("8px");
        infoBody.add(Ui.sectionTitle("Tentang aplikasi"));
        infoBody.add(infoRow("Aplikasi", "KantinCheck — pencatatan menu dan pilihan menu harian"));
        infoBody.add(infoRow("Arsitektur", "Clean Architecture (domain, usecase, adapter, framework)"));
        infoBody.add(infoRow("Teknologi", "Java 25 · Spring Boot · Vaadin · JDBC PostgreSQL"));
        infoBody.add(infoRow("Keamanan", "BCrypt password · token sesi HMAC-SHA256"));

        add(Ui.card(formBody), Ui.card(announcementBody), actions, Ui.card(infoBody));
        add(Ui.muted("Perubahan tersimpan di tabel system_settings sehingga tetap ada setelah aplikasi restart."));
    }

    private HorizontalLayout infoRow(String label, String value) {
        Span labelSpan = Ui.muted(label);
        labelSpan.setWidth("120px");
        labelSpan.getStyle().set("flex-shrink", "0");
        HorizontalLayout row = Ui.row("10px");
        row.add(labelSpan, Ui.text(value));
        return row;
    }

    private void load() {
        loading = true;
        Map<String, String> settings = settingsRepository.getAll();
        campusName.setValue(settings.getOrDefault("campus_name", "Institut Teknologi Del"));
        slogan.setValue(settings.getOrDefault("canteen_slogan",
                "Kantin lebih teratur, kampus lebih nyaman"));
        defaultStart.setValue(settings.getOrDefault("default_waktu_mulai", "06:00"));
        defaultEnd.setValue(settings.getOrDefault("default_waktu_selesai", "22:00"));
        announcement.setValue(settings.getOrDefault("canteen_announcement", ""));
        loading = false;
        renderPreview();
    }

    private void save() {
        if (loading) {
            return;
        }
        String start = trim(defaultStart.getValue());
        String end = trim(defaultEnd.getValue());
        if (!start.matches(TIME_PATTERN) || !end.matches(TIME_PATTERN)) {
            Notifier.error("Format jam harus HH:mm, contoh 06:00.");
            return;
        }
        if (start.compareTo(end) >= 0) {
            Notifier.error("Jam selesai harus lebih besar dari jam mulai.");
            return;
        }
        if (trim(campusName.getValue()).length() < 2) {
            Notifier.error("Nama kampus minimal 2 karakter.");
            return;
        }

        try {
            Map<String, String> entries = new LinkedHashMap<>();
            entries.put("campus_name", trim(campusName.getValue()));
            entries.put("canteen_slogan", trim(slogan.getValue()));
            entries.put("default_waktu_mulai", start);
            entries.put("default_waktu_selesai", end);
            entries.put("canteen_announcement", trim(announcement.getValue()));
            settingsRepository.setMany(entries);
            renderPreview();
            Notifier.success("Pengaturan berhasil disimpan.");
        } catch (RuntimeException exception) {
            Notifier.error("Gagal menyimpan pengaturan: " + exception.getMessage());
        }
    }

    private void renderPreview() {
        preview.removeAll();
        String text = trim(announcement.getValue());
        if (text.isEmpty()) {
            preview.add(Ui.muted("Belum ada pengumuman aktif."));
            return;
        }
        Div message = new Div(Ui.icon(VaadinIcon.BELL, "#B45309", 16), Ui.text(text));
        message.getStyle().set("display", "flex").set("gap", "8px").set("align-items", "flex-start")
                .set("background", "#FFFBEB").set("border", "1px solid #FDE68A")
                .set("border-radius", "12px").set("padding", "10px 12px");
        preview.add(Ui.smallTitle("Pratinjau pengumuman"));
        preview.add(message);
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
