package org.delcom.ifs25031springbootkantincheck.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouteAlias;
import org.delcom.ifs25031springbootkantincheck.adapter.presenter.DisplayPresenter;
import org.delcom.ifs25031springbootkantincheck.domain.entity.AIAnalysisResult;
import org.delcom.ifs25031springbootkantincheck.domain.entity.AuthSessionUser;
import org.delcom.ifs25031springbootkantincheck.domain.entity.UserRole;
import org.delcom.ifs25031springbootkantincheck.domain.repository.SystemSettingsRepository;
import org.delcom.ifs25031springbootkantincheck.framework.auth.AuthSession;
import org.delcom.ifs25031springbootkantincheck.usecase.AIInsightsUseCase;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Halaman analisis AI: prompt pengguna, ProgressBar saat proses, pratinjau
 * hasil, lalu simpan/terapkan hasil sebagai pengumuman kantin.
 */
@Route(value = "analisis-ai", layout = MainLayout.class)
@RouteAlias(value = "ai-insights", layout = MainLayout.class)
@PageTitle("Analisis AI | KantinCheck")
public class AiInsightsView extends VerticalLayout implements BeforeEnterObserver {

    private static final List<String> PRESET_PROMPTS = List.of(
            "Rekomendasi menu untuk minggu depan",
            "Menu apa yang perlu dipromosikan?",
            "Ringkas tren pilihan mahasiswa",
            "Menu yang sebaiknya diganti",
            "Saran variasi menu sehat");

    private final AuthSession authSession;
    private final AIInsightsUseCase aiInsightsUseCase;
    private final SystemSettingsRepository settingsRepository;

    private final TextArea prompt = new TextArea("Prompt analisis");
    private final ProgressBar progress = new ProgressBar();
    private final Span status = Ui.muted("Belum ada analisis. Tulis prompt atau pilih contoh di atas.");
    private final Button generateButton = Ui.accent("Generate AI", VaadinIcon.MAGIC);
    private final Button saveButton = Ui.primary("Simpan hasil", VaadinIcon.CHECK);
    private final Button applyButton = Ui.soft("Terapkan sebagai pengumuman", VaadinIcon.BELL);
    private final VerticalLayout preview = Ui.column("12px");
    private final VerticalLayout logBox = Ui.column("4px");

    private AIAnalysisResult lastResult;
    private boolean built;
    private boolean running;

    public AiInsightsView(
            AuthSession authSession,
            AIInsightsUseCase aiInsightsUseCase,
            SystemSettingsRepository settingsRepository
    ) {
        this.authSession = authSession;
        this.aiInsightsUseCase = aiInsightsUseCase;
        this.settingsRepository = settingsRepository;

        setPadding(true);
        setSpacing(false);
        setWidthFull();
        getStyle().set(Css.PADDING, "20px").set("gap", "18px").set("max-width", "1400px");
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
            renderPlaceholder();
        }
    }

    private void build() {
        add(Ui.pageHeader("Analisis AI",
                "Minta ringkasan tren dan rekomendasi menu dari data pilihan mahasiswa."));

        prompt.setWidthFull();
        prompt.setMinRows(2);
        prompt.setMaxRows(4);
        prompt.setPlaceholder("Contoh: menu apa yang sebaiknya dipromosikan besok?");
        prompt.setHelperText("Kosongkan prompt untuk analisis umum.");

        HorizontalLayout chips = Ui.row("8px");
        chips.getStyle().set(Css.FLEX_WRAP, "wrap");
        for (String preset : PRESET_PROMPTS) {
            Button chip = Ui.soft(preset, VaadinIcon.LIGHTBULB);
            chip.addClickListener(e -> prompt.setValue(preset));
            chips.add(chip);
        }

        progress.setIndeterminate(true);
        progress.setVisible(false);
        progress.setWidthFull();

        generateButton.addClickListener(e -> generate());
        saveButton.addClickListener(e -> save(false));
        applyButton.addClickListener(e -> save(true));
        saveButton.setEnabled(false);
        applyButton.setEnabled(false);

        HorizontalLayout actions = Ui.row("8px");
        actions.setWidth("auto");
        actions.getStyle().set(Css.FLEX_WRAP, "wrap");
        actions.add(generateButton, saveButton, applyButton);

        VerticalLayout formBody = Ui.column("10px");
        formBody.add(Ui.sectionTitle("Prompt untuk AI"));
        formBody.add(Ui.muted("AI memakai data menu dan pilihan terbaru sebagai konteks."));
        formBody.add(chips, prompt, status, progress, actions);

        VerticalLayout previewBody = Ui.column("12px");
        previewBody.add(Ui.sectionTitle("Pratinjau hasil"));
        previewBody.add(preview);

        VerticalLayout logBody = Ui.column("6px");
        logBody.add(Ui.sectionTitle("Log generasi"));
        logBody.add(Ui.muted("Riwayat proses generate pada sesi ini."));
        logBody.add(logBox);

        HorizontalLayout top = Ui.row("14px");
        top.getStyle().set(Css.FLEX_WRAP, "wrap").set("align-items", "stretch");
        Div formCard = Ui.card(formBody);
        formCard.getStyle().set("flex", "1 1 420px");
        Div logCard = Ui.card(logBody);
        logCard.getStyle().set("flex", "1 1 260px");
        top.add(formCard, logCard);

        add(top, Ui.card(previewBody));
    }

    private void renderPlaceholder() {
        preview.removeAll();
        preview.add(Ui.emptyState(VaadinIcon.MAGIC, "Belum ada hasil",
                "Klik Generate AI untuk membuat ringkasan dan rekomendasi menu."));

        String announcement = settingsRepository.getAll()
                .getOrDefault("canteen_announcement", "").trim();
        if (!announcement.isEmpty()) {
            VerticalLayout body = Ui.column("4px");
            body.add(Ui.smallTitle("Pengumuman aktif saat ini"));
            body.add(Ui.text(announcement));
            preview.add(Ui.card(body));
        }
    }

    private void generate() {
        if (running) {
            return;
        }
        running = true;
        setBusy(true);
        status.setText("AI sedang menganalisis data pilihan menu...");

        UI ui = UI.getCurrent();
        String promptValue = prompt.getValue() == null ? "" : prompt.getValue().trim();
        addLog("Generate dimulai" + (promptValue.isEmpty() ? " (prompt umum)" : ": " + promptValue));

        CompletableFuture
                .supplyAsync(() -> aiInsightsUseCase.generateInsights(promptValue))
                .whenComplete((result, error) -> ui.access(() -> {
                    running = false;
                    setBusy(false);
                    if (error != null) {
                        Throwable cause = error.getCause() == null ? error : error.getCause();
                        status.setText("Analisis gagal: " + safeMessage(cause));
                        Notifier.error("Analisis AI gagal: " + safeMessage(cause));
                        addLog("Gagal: " + safeMessage(cause));
                        return;
                    }
                    lastResult = result;
                    status.setText("Analisis selesai pada " + result.generatedAt() + ".");
                    renderResult(result);
                    saveButton.setEnabled(true);
                    applyButton.setEnabled(true);
                    addLog("Selesai · sumber " + result.source() + " · model " + result.model());
                    Notifier.success("Analisis AI berhasil dibuat.");
                }));
    }

    private void setBusy(boolean busy) {
        progress.setVisible(busy);
        generateButton.setEnabled(!busy);
        generateButton.setText(busy ? "Menganalisis..." : "Generate AI");
    }

    private void renderResult(AIAnalysisResult result) {
        preview.removeAll();

        HorizontalLayout meta = Ui.row("8px");
        meta.getStyle().set(Css.FLEX_WRAP, "wrap");
        meta.add(Ui.badge("Sumber: " + result.source(), "#EFF6FF", "#1D4ED8"),
                Ui.badge("Model: " + result.model(), "#F1F5F9", "#334155"),
                Ui.badge(result.generatedAt(), "#ECFDF5", "#047857"));
        preview.add(meta);

        if (result.warning() != null && !result.warning().isBlank()) {
            Div warning = new Div(Ui.icon(VaadinIcon.WARNING, "#B45309", 16),
                    Ui.text(result.warning()));
            warning.getStyle().set("display", "flex").set("gap", "8px")
                    .set("align-items", "flex-start").set("background", "#FFFBEB")
                    .set("border", "1px solid #FDE68A").set("border-radius", "12px")
                    .set(Css.PADDING, "10px 12px");
            preview.add(warning);
        }

        preview.add(block("Ringkasan eksekutif", List.of(result.ringkasanEksekutif())));
        preview.add(block("Menu paling diminati", List.of(result.menuPalingDiminati())));
        preview.add(block("Perbandingan popularitas", result.perbandinganPopularitas()));
        preview.add(block("Pola perubahan minat", result.polaPerubahanMinat()));

        VerticalLayout recommendations = Ui.column("8px");
        recommendations.add(Ui.smallTitle("Rekomendasi menu"));
        if (result.rekomendasiMenu().isEmpty()) {
            recommendations.add(Ui.muted("Tidak ada rekomendasi khusus."));
        } else {
            for (AIAnalysisResult.Rekomendasi item : result.rekomendasiMenu()) {
                recommendations.add(recommendationCard(item));
            }
        }
        preview.add(recommendations);
    }

    private Div block(String title, List<String> lines) {
        VerticalLayout body = Ui.column("6px");
        body.add(Ui.smallTitle(title));
        boolean empty = true;
        for (String line : lines == null ? List.<String>of() : lines) {
            if (line != null && !line.isBlank()) {
                Span item = Ui.text("• " + line);
                body.add(item);
                empty = false;
            }
        }
        if (empty) {
            body.add(Ui.muted("Belum ada data."));
        }
        Div card = Ui.card(body);
        card.getStyle().set("background", "#F8FAFC").set("box-shadow", "none");
        return card;
    }

    private Div recommendationCard(AIAnalysisResult.Rekomendasi item) {
        Span priority = switch (item.prioritas() == null ? "" : item.prioritas().toLowerCase()) {
            case "tinggi", "high" -> Ui.dangerBadge("Prioritas tinggi");
            case "rendah", "low" -> Ui.successBadge("Prioritas rendah");
            default -> Ui.warningBadge("Prioritas sedang");
        };

        H2 title = Ui.sectionTitle(item.judul());
        title.getStyle().set("font-size", "14px");
        Div card = new Div(title, Ui.text(item.alasan()), priority);
        card.addClassName("kc-card");
        card.getStyle().set(Css.PADDING, "12px 14px").set("display", "flex")
                .set("flex-direction", "column").set("gap", "6px")
                .set("border-left", "3px solid " + Ui.EMERALD);
        return card;
    }

    private void save(boolean apply) {
        if (lastResult == null) {
            Notifier.error("Belum ada hasil analisis untuk disimpan.");
            return;
        }
        try {
            Map<String, String> entries = new LinkedHashMap<>();
            entries.put("ai_last_report", buildReport(lastResult));
            entries.put("ai_last_report_at", lastResult.generatedAt());
            if (apply) {
                entries.put("canteen_announcement", buildAnnouncement(lastResult));
            }
            settingsRepository.setMany(entries);

            if (apply) {
                Notifier.success("Hasil diterapkan sebagai pengumuman mahasiswa.");
                addLog("Diterapkan sebagai pengumuman kantin.");
            } else {
                Notifier.success("Hasil analisis disimpan.");
                addLog("Hasil analisis disimpan.");
            }
            renderPlaceholder();
            if (lastResult != null) {
                renderResult(lastResult);
                saveButton.setEnabled(true);
                applyButton.setEnabled(true);
            }
        } catch (RuntimeException exception) {
            Notifier.error("Gagal menyimpan hasil: " + safeMessage(exception));
        }
    }

    private static String buildReport(AIAnalysisResult result) {
        StringBuilder builder = new StringBuilder();
        builder.append("Analisis AI ").append(result.generatedAt()).append('\n');
        builder.append("Sumber: ").append(result.source())
                .append(" · Model: ").append(result.model()).append('\n');
        builder.append("Ringkasan: ").append(result.ringkasanEksekutif()).append('\n');
        builder.append("Menu paling diminati: ").append(result.menuPalingDiminati()).append('\n');
        appendLines(builder, "Perbandingan popularitas", result.perbandinganPopularitas());
        appendLines(builder, "Pola perubahan minat", result.polaPerubahanMinat());
        if (!result.rekomendasiMenu().isEmpty()) {
            builder.append("Rekomendasi:\n");
            for (AIAnalysisResult.Rekomendasi item : result.rekomendasiMenu()) {
                builder.append("- ").append(item.judul())
                        .append(" (").append(item.prioritas()).append("): ")
                        .append(item.alasan()).append('\n');
            }
        }
        return builder.toString().trim();
    }

    private static void appendLines(StringBuilder builder, String title, List<String> lines) {
        if (lines == null || lines.isEmpty()) {
            return;
        }
        builder.append(title).append(":\n");
        for (String line : lines) {
            builder.append("- ").append(line).append('\n');
        }
    }

    private static String buildAnnouncement(AIAnalysisResult result) {
        StringBuilder builder = new StringBuilder("Analisis AI " + result.generatedAt() + " — ");
        if (result.ringkasanEksekutif() != null && !result.ringkasanEksekutif().isBlank()) {
            builder.append(result.ringkasanEksekutif());
        } else {
            builder.append("Menu paling diminati: ").append(result.menuPalingDiminati()).append('.');
        }
        if (!result.rekomendasiMenu().isEmpty()) {
            builder.append(" Rekomendasi: ")
                    .append(result.rekomendasiMenu().get(0).judul()).append('.');
        }
        return builder.toString().trim();
    }

    private void addLog(String message) {
        Span entry = Ui.muted(DisplayPresenter.timeWib(java.time.Instant.now())
                + " · " + message);
        logBox.add(entry);
        if (logBox.getComponentCount() > 8) {
            logBox.remove(logBox.getComponentAt(0));
        }
    }

    private static String safeMessage(Throwable error) {
        if (error == null || error.getMessage() == null || error.getMessage().isBlank()) {
            return "kesalahan tidak diketahui";
        }
        return error.getMessage();
    }
}
