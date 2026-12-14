package org.delcom.ifs25031springbootkantincheck.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.TextField;
import org.delcom.ifs25031springbootkantincheck.adapter.presenter.DisplayPresenter;
import org.delcom.ifs25031springbootkantincheck.domain.DomainDateUtils;
import org.delcom.ifs25031springbootkantincheck.domain.entity.AuthSessionUser;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DailyMenuWithDetails;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DashboardSummary;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DailyTrendItem;
import org.delcom.ifs25031springbootkantincheck.domain.entity.MenuDistributionItem;
import org.delcom.ifs25031springbootkantincheck.domain.entity.PeriodStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.SelectionRecordDetail;
import org.delcom.ifs25031springbootkantincheck.framework.auth.AuthSession;
import org.delcom.ifs25031springbootkantincheck.usecase.DashboardStatsUseCase;
import org.delcom.ifs25031springbootkantincheck.usecase.SelectionUseCase;

/** Dashboard admin: ringkasan pilihan, distribusi menu, tren mingguan, dan pilihan terbaru. */
public class AdminDashboardPanel extends VerticalLayout {

    private final AuthSession authSession;
    private final DashboardStatsUseCase dashboardStatsUseCase;
    private final SelectionUseCase selectionUseCase;

    public AdminDashboardPanel(
            AuthSession authSession,
            DashboardStatsUseCase dashboardStatsUseCase,
            SelectionUseCase selectionUseCase
    ) {
        this.authSession = authSession;
        this.dashboardStatsUseCase = dashboardStatsUseCase;
        this.selectionUseCase = selectionUseCase;

        setPadding(false);
        setSpacing(false);
        setWidthFull();
        getStyle().set("gap", "18px");
        refresh();
    }

    private void refresh() {
        removeAll();
        AuthSessionUser user = authSession.currentUser().orElse(null);
        DashboardSummary summary = dashboardStatsUseCase.getDashboardSummary(null);

        add(hero(user, summary));
        add(statRow(summary));
        add(chartRow(summary));
        add(todayMenusCard(summary));
        add(recentSelectionsCard(summary));
    }

    private Div hero(AuthSessionUser user, DashboardSummary summary) {
        Span eyebrow = new Span("RINGKASAN HARI INI");
        eyebrow.getStyle().set(Css.FONT_SIZE, Css.SIZE_10_5PX).set(Css.FONT_WEIGHT, "800")
                .set("letter-spacing", ".12em").set(Css.COLOR, Css.COLOR_MINT);

        H1 title = new H1("Selamat datang, " + (user == null ? "Admin" : user.nama()));
        title.getStyle().set(Css.FONT_SIZE, "23px").set(Css.FONT_WEIGHT, "800")
                .set(Css.COLOR, "#FFFFFF").set("margin", "4px 0 6px");

        Span date = new Span(DomainDateUtils.formatLongDateId(summary.tanggal())
                + " · " + summary.stats().menuAktif() + " menu aktif");
        date.getStyle().set(Css.COLOR, "#D1FAE5").set(Css.FONT_SIZE, "13px");

        VerticalLayout left = new VerticalLayout(eyebrow, title, date,
                Ui.periodBadge(summary.period().status()));
        left.setPadding(false);
        left.setSpacing(false);
        left.getStyle().set("gap", "2px").set("align-items", "flex-start");

        Span metricLabel = new Span("PILIHAN HARI INI");
        metricLabel.getStyle().set(Css.FONT_SIZE, Css.SIZE_10_5PX).set(Css.FONT_WEIGHT, "800")
                .set("letter-spacing", ".1em").set(Css.COLOR, Css.COLOR_MINT);
        Span metricValue = new Span(String.valueOf(summary.stats().pilihanHariIni()));
        metricValue.getStyle().set(Css.FONT_SIZE, "42px").set(Css.FONT_WEIGHT, "800")
                .set(Css.COLOR, "#FFFFFF").set("line-height", "1");
        Span metricNote = new Span(summary.stats().belumMemilih() + " mahasiswa belum memilih");
        metricNote.getStyle().set(Css.FONT_SIZE, "12px").set(Css.COLOR, "#D1FAE5");

        VerticalLayout right = new VerticalLayout(metricLabel, metricValue, metricNote);
        right.setPadding(false);
        right.setSpacing(false);
        right.setWidth("auto");
        right.getStyle().set("gap", "2px").set("align-items", "flex-end")
                .set(Css.BACKGROUND, "rgba(255,255,255,.08)").set(Css.BORDER_RADIUS, "14px")
                .set(Css.PADDING, "14px 18px");

        HorizontalLayout row = Ui.rowBetween("18px");
        row.setAlignItems(FlexComponent.Alignment.CENTER);
        row.getStyle().set(Css.FLEX_WRAP, "wrap");
        row.add(left, right);

        Button menuButton = Ui.accent("Kelola menu", VaadinIcon.CUTLERY);
        menuButton.addClickListener(e -> UI.getCurrent().navigate(MenuHarianView.class));
        Button aiButton = Ui.soft("Analisis AI", VaadinIcon.MAGIC);
        aiButton.addClickListener(e -> UI.getCurrent().navigate(AiInsightsView.class));
        Button periodButton = Ui.soft("Atur periode", VaadinIcon.CLOCK);
        periodButton.addClickListener(e -> openPeriodDialog(summary));

        HorizontalLayout actions = Ui.row("8px");
        actions.setWidth("auto");
        actions.add(periodButton, menuButton, aiButton);

        Div hero = new Div(row, actions);
        hero.getStyle()
                .set(Css.BACKGROUND, "linear-gradient(120deg, #053F30 0%, #064E3B 48%, #0B1220 100%)")
                .set(Css.BORDER_RADIUS, "20px").set(Css.PADDING, "22px 24px")
                .set("display", "flex").set("flex-direction", "column").set("gap", "16px")
                .set("box-shadow", "0 12px 30px rgba(6,78,59,.22)");
        return hero;
    }

    private HorizontalLayout statRow(DashboardSummary summary) {
        DashboardSummary.Stats stats = summary.stats();
        HorizontalLayout row = new HorizontalLayout(
                Ui.statCard(VaadinIcon.CUTLERY, "Menu aktif",
                        String.valueOf(stats.menuAktif()), "Siap dipilih hari ini", Ui.EMERALD),
                Ui.statCard(VaadinIcon.CLIPBOARD_CHECK, "Pilihan hari ini",
                        String.valueOf(stats.pilihanHariIni()),
                        DisplayPresenter.signedPercent(stats.pilihanDeltaPercent()) + " dari kemarin",
                        "#2563EB"),
                Ui.statCard(VaadinIcon.USER_CLOCK, "Belum memilih",
                        String.valueOf(stats.belumMemilih()),
                        DisplayPresenter.signedPercent(stats.belumMemilihDeltaPercent()) + " dari kemarin",
                        "#F59E0B"),
                Ui.statCard(VaadinIcon.USERS, "Total mahasiswa",
                        String.valueOf(stats.totalMahasiswa()), "Terdaftar di sistem",
                        "#8B5CF6"));
        row.setWidthFull();
        row.setPadding(false);
        row.setSpacing(false);
        row.getStyle().set("gap", "12px").set(Css.FLEX_WRAP, "wrap");
        return row;
    }

    private HorizontalLayout chartRow(DashboardSummary summary) {
        Div distribution = distributionCard(summary);
        distribution.getStyle().set("flex", "1 1 380px");
        Div trend = trendCard(summary);
        trend.getStyle().set("flex", "1 1 320px");

        HorizontalLayout row = new HorizontalLayout(distribution, trend);
        row.setWidthFull();
        row.setPadding(false);
        row.setSpacing(false);
        row.getStyle().set("gap", "14px").set(Css.FLEX_WRAP, "wrap");
        return row;
    }

    private Div distributionCard(DashboardSummary summary) {
        VerticalLayout body = Ui.column("9px");
        body.add(Ui.sectionTitle("Distribusi pilihan hari ini"));
        body.add(Ui.muted("Menu paling populer: " + summary.stats().menuTerpopuler()
                + " (" + summary.stats().menuTerpopulerCount() + " pilihan)"));

        if (summary.distribution().isEmpty()) {
            body.add(Ui.emptyState(VaadinIcon.PIE_CHART, "Belum ada pilihan",
                    "Distribusi muncul setelah mahasiswa memilih menu."));
        } else {
            for (MenuDistributionItem item : summary.distribution()) {
                body.add(distributionRow(item));
            }
        }
        return Ui.card(body);
    }

    private Div distributionRow(MenuDistributionItem item) {
        Span label = new Span(item.namaMenu());
        label.getStyle().set(Css.FONT_SIZE, "12.5px").set(Css.FONT_WEIGHT, "600")
                .set(Css.COLOR, Ui.SLATE_TEXT);

        Span value = new Span(item.count() + " · " + String.format("%.1f", item.percentage()) + "%");
        value.getStyle().set(Css.FONT_SIZE, Css.SIZE_11_5PX).set(Css.COLOR, Ui.SLATE_MUTED);

        HorizontalLayout line = Ui.rowBetween("8px");
        line.add(label, value);

        Div track = new Div();
        track.getStyle().set(Css.HEIGHT, "8px").set(Css.BORDER_RADIUS, "999px")
                .set(Css.BACKGROUND, "#F1F5F9").set("overflow", "hidden");
        Div fill = new Div();
        fill.getStyle().set(Css.HEIGHT, "100%").set(Css.BORDER_RADIUS, "999px")
                .set(Css.BACKGROUND, item.color())
                .set("width", Math.max(3, item.percentage()) + "%");
        track.add(fill);

        VerticalLayout row = Ui.column("4px");
        row.add(line, track);
        return new Div(row);
    }

    private Div trendCard(DashboardSummary summary) {
        VerticalLayout body = Ui.column("12px");
        body.add(Ui.sectionTitle("Tren 7 hari terakhir"));
        body.add(Ui.muted("Jumlah pilihan menu per hari."));

        int max = summary.weeklyTrend().stream().mapToInt(DailyTrendItem::count)
                .max().orElse(1);
        HorizontalLayout bars = new HorizontalLayout();
        bars.setWidthFull();
        bars.setAlignItems(FlexComponent.Alignment.END);
        bars.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        bars.getStyle().set("gap", "8px").set(Css.HEIGHT, "140px")
                .set("padding-top", "6px");

        for (DailyTrendItem item : summary.weeklyTrend()) {
            int height = max <= 0 ? 6 : Math.max(6, (int) Math.round(96.0 * item.count() / max));
            Div bar = new Div();
            bar.getStyle().set(Css.HEIGHT, height + "px").set("width", "100%")
                    .set(Css.BORDER_RADIUS, "8px 8px 4px 4px")
                    .set(Css.BACKGROUND, item.tanggal().equals(summary.tanggal())
                            ? Ui.GREEN : Css.COLOR_MINT);
            Span count = new Span(String.valueOf(item.count()));
            count.getStyle().set(Css.FONT_SIZE, Css.SIZE_10_5PX).set(Css.FONT_WEIGHT, "700")
                    .set(Css.COLOR, Ui.SLATE_MUTED).set("text-align", "center");
            Span day = new Span(item.hari());
            day.getStyle().set(Css.FONT_SIZE, "11px").set(Css.COLOR, Ui.SLATE_MUTED)
                    .set("text-align", "center");

            VerticalLayout col = new VerticalLayout(count, bar, day);
            col.setPadding(false);
            col.setSpacing(false);
            col.setAlignItems(FlexComponent.Alignment.CENTER);
            col.setJustifyContentMode(FlexComponent.JustifyContentMode.END);
            col.getStyle().set("gap", "4px").set("flex", "1");

            bars.add(col);
        }
        body.add(bars);
        return Ui.card(body);
    }

    private Div todayMenusCard(DashboardSummary summary) {
        VerticalLayout body = Ui.column("12px");
        HorizontalLayout head = Ui.rowBetween("10px");
        head.add(Ui.sectionTitle("Menu hari ini"));
        Button manage = Ui.ghost("Kelola menu", VaadinIcon.ARROW_RIGHT);
        manage.addClickListener(e -> UI.getCurrent().navigate(MenuHarianView.class));
        head.add(manage);
        body.add(head);

        if (summary.todayMenus().isEmpty()) {
            body.add(Ui.emptyState(VaadinIcon.CUTLERY, "Belum ada menu hari ini",
                    "Tambahkan menu harian agar mahasiswa bisa memilih."));
        } else {
            HorizontalLayout cards = new HorizontalLayout();
            cards.setWidthFull();
            cards.setPadding(false);
            cards.setSpacing(false);
            cards.getStyle().set("gap", "12px").set(Css.FLEX_WRAP, "wrap");
            for (DailyMenuWithDetails menu : summary.todayMenus()) {
                Div card = todayMenuCard(menu);
                card.getStyle().set("flex", "1 1 200px");
                cards.add(card);
            }
            body.add(cards);
        }
        return Ui.card(body);
    }

    private Div todayMenuCard(DailyMenuWithDetails menu) {
        Image photo = Ui.foodImage(menu.foto(), menu.namaMenu(), "112px");
        photo.getStyle().set(Css.BORDER_RADIUS, "12px 12px 0 0");

        Span name = new Span(menu.namaMenu());
        name.getStyle().set(Css.FONT_SIZE, "13.5px").set(Css.FONT_WEIGHT, "700")
                .set(Css.COLOR, Ui.SLATE_TEXT);
        Span meta = new Span(DisplayPresenter.rupiah(menu.harga()) + " · " + menu.kategori());
        meta.getStyle().set(Css.FONT_SIZE, Css.SIZE_11_5PX).set(Css.COLOR, Ui.SLATE_MUTED);

        HorizontalLayout badges = Ui.row("6px");
        badges.add(Ui.dailyBadge(menu.dailyStatus()), Ui.availabilityBadge(menu.statusKetersediaan()));
        badges.add(Ui.infoBadge(menu.selectionCount() + " pilihan"));

        VerticalLayout info = Ui.column("5px");
        info.getStyle().set(Css.PADDING, "10px 12px");
        info.add(name, meta, badges);

        Div card = new Div(photo, info);
        card.addClassName("kc-card");
        card.getStyle().set(Css.PADDING, "0").set("overflow", "hidden").set("min-width", "190px");
        return card;
    }

    private Div recentSelectionsCard(DashboardSummary summary) {
        VerticalLayout body = Ui.column("10px");
        body.add(Ui.sectionTitle("Pilihan terbaru"));
        body.add(Ui.muted("Delapan pilihan menu terakhir yang masuk hari ini."));

        if (summary.recentSelections().isEmpty()) {
            body.add(Ui.emptyState(VaadinIcon.CLOCK, "Belum ada pilihan",
                    "Pilihan mahasiswa akan tampil di sini."));
        } else {
            VerticalLayout list = Ui.column("0");
            int index = 0;
            for (SelectionRecordDetail item : summary.recentSelections()) {
                if (index++ > 0) {
                    Div divider = new Div();
                    divider.getStyle().set(Css.HEIGHT, "1px").set(Css.BACKGROUND, Ui.SLATE_BORDER)
                            .set("margin", "8px 0");
                    list.add(divider);
                }
                list.add(recentRow(item));
            }
            body.add(list);
        }
        return Ui.card(body);
    }

    private HorizontalLayout recentRow(SelectionRecordDetail item) {
        Div avatar = Ui.avatar(DisplayPresenter.initials(item.studentName()));
        VerticalLayout student = Ui.column("1px");
        student.setWidth("auto");
        Span name = new Span(item.studentName());
        name.getStyle().set(Css.FONT_SIZE, "13px").set(Css.FONT_WEIGHT, "700");
        student.add(name, Ui.muted(item.nim() + " · " + item.prodi()));

        Span menu = new Span(item.namaMenu());
        menu.getStyle().set(Css.FONT_SIZE, "12.5px").set(Css.COLOR, "#334155");

        Span time = new Span(DisplayPresenter.timeWib(item.updatedAt()));
        time.getStyle().set(Css.FONT_SIZE, Css.SIZE_11_5PX).set(Css.COLOR, Ui.SLATE_MUTED);

        HorizontalLayout row = Ui.rowBetween("10px");
        HorizontalLayout left = Ui.row("10px");
        left.setWidth("auto");
        left.add(avatar, student);
        HorizontalLayout right = Ui.row("10px");
        right.setWidth("auto");
        right.add(menu, time);
        row.add(left, right);
        return row;
    }

    private void openPeriodDialog(DashboardSummary summary) {
        ModalDialog dialog = new ModalDialog("Atur periode pemilihan");
        TextField start = new TextField("Waktu mulai (HH:mm)");
        start.setValue(summary.period().waktuMulai());
        TextField end = new TextField("Waktu selesai (HH:mm)");
        end.setValue(summary.period().waktuSelesai());
        Select<PeriodStatus> status = new Select<>();
        status.setLabel("Status");
        status.setItems(PeriodStatus.values());
        status.setItemLabelGenerator(value -> value == PeriodStatus.OPEN ? "Dibuka" : "Ditutup");
        status.setValue(summary.period().status());
        status.setWidthFull();

        VerticalLayout body = Ui.column("10px");
        body.add(Ui.muted("Berlaku untuk " + DomainDateUtils.formatLongDateId(summary.tanggal()) + "."),
                start, end, status);
        dialog.addBody(body);

        Button close = new Button("Batal", e -> dialog.close());
        Button save = Ui.primary("Simpan", VaadinIcon.CHECK);
        save.addClickListener(e -> {
            try {
                selectionUseCase.updatePeriod(summary.tanggal(), start.getValue(),
                        end.getValue(), status.getValue());
                dialog.close();
                Notifier.success("Periode pemilihan diperbarui.");
                refresh();
            } catch (RuntimeException exception) {
                Notifier.error(exception.getMessage());
            }
        });
        dialog.addActions(close, save);
        dialog.open();
    }
}
