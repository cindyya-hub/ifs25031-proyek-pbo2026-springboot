package org.delcom.ifs25031springbootkantincheck.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import org.delcom.ifs25031springbootkantincheck.adapter.presenter.DisplayPresenter;
import org.delcom.ifs25031springbootkantincheck.domain.DomainDateUtils;
import org.delcom.ifs25031springbootkantincheck.domain.entity.AuthSessionUser;
import org.delcom.ifs25031springbootkantincheck.domain.entity.AvailabilityStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DailyMenuStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DailyMenuWithDetails;
import org.delcom.ifs25031springbootkantincheck.domain.entity.PeriodStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.SelectionPeriodEntity;
import org.delcom.ifs25031springbootkantincheck.domain.entity.SelectionRecordDetail;
import org.delcom.ifs25031springbootkantincheck.domain.repository.SystemSettingsRepository;
import org.delcom.ifs25031springbootkantincheck.framework.auth.AuthSession;
import org.delcom.ifs25031springbootkantincheck.usecase.MenuUseCase;
import org.delcom.ifs25031springbootkantincheck.usecase.SelectionUseCase;

/** Portal mahasiswa: pilih menu hari ini dan lihat riwayat pilihan sendiri. */
public class StudentPortalPanel extends VerticalLayout {

    private final AuthSession authSession;
    private final SelectionUseCase selectionUseCase;
    private final MenuUseCase menuUseCase;
    private final SystemSettingsRepository settingsRepository;

    private AuthSessionUser user;
    private SelectionUseCase.StudentTodayState state;

    public StudentPortalPanel(
            AuthSession authSession,
            SelectionUseCase selectionUseCase,
            MenuUseCase menuUseCase,
            SystemSettingsRepository settingsRepository
    ) {
        this.authSession = authSession;
        this.selectionUseCase = selectionUseCase;
        this.menuUseCase = menuUseCase;
        this.settingsRepository = settingsRepository;

        setPadding(false);
        setSpacing(false);
        setWidthFull();
        getStyle().set("gap", "18px");
        refresh();
    }

    private void refresh() {
        removeAll();
        user = authSession.currentUser().orElse(null);
        if (user == null) {
            add(Ui.emptyState(VaadinIcon.USER, "Sesi berakhir", "Silakan masuk kembali."));
            return;
        }
        if (user.studentId() == null) {
            add(Ui.emptyState(VaadinIcon.WARNING, "Profil mahasiswa belum lengkap",
                    "Akun ini belum terhubung dengan data mahasiswa."));
            return;
        }

        state = selectionUseCase.getStudentTodayAndHistory(user.studentId());
        var dailyMenus = menuUseCase.listDailyMenus(state.today());

        add(hero());
        Div announcement = announcement();
        if (announcement != null) {
            add(announcement);
        }
        add(statRow(dailyMenus));
        if (state.todaySelection() != null) {
            add(selectionSpotlight(state.todaySelection()));
        }
        add(menuSection(dailyMenus));
        add(historySection());
    }

    private Div hero() {
        Span eyebrow = new Span("PORTAL MAHASISWA");
        eyebrow.getStyle().set("font-size", "10.5px").set("font-weight", "800")
                .set("letter-spacing", ".12em").set("color", "#A7F3D0");

        H1 title = new H1("Halo, " + user.nama());
        title.getStyle().set("font-size", "23px").set("font-weight", "800")
                .set("color", "#FFFFFF").set("margin", "4px 0 6px");

        Span meta = new Span((user.nim() == null ? "-" : user.nim())
                + " · " + (user.prodi() == null ? "-" : user.prodi()));
        meta.getStyle().set("color", "#D1FAE5").set("font-size", "13px");

        VerticalLayout left = new VerticalLayout(eyebrow, title, meta,
                Ui.periodBadge(state.period().status()));
        left.setPadding(false);
        left.setSpacing(false);
        left.getStyle().set("gap", "2px").set("align-items", "flex-start");

        Span date = new Span(DomainDateUtils.formatLongDateId(state.today()));
        date.getStyle().set("font-size", "14px").set("font-weight", "700").set("color", "#FFFFFF");
        Span window = new Span("Pemilihan " + state.period().waktuMulai()
                + " – " + state.period().waktuSelesai() + " WIB");
        window.getStyle().set("font-size", "12px").set("color", "#D1FAE5");

        VerticalLayout right = new VerticalLayout(date, window);
        right.setPadding(false);
        right.setSpacing(false);
        right.setWidth("auto");
        right.getStyle().set("gap", "2px").set("align-items", "flex-end")
                .set("background", "rgba(255,255,255,.08)").set("border-radius", "14px")
                .set("padding", "14px 18px");

        HorizontalLayout row = Ui.rowBetween("18px");
        row.getStyle().set("flex-wrap", "wrap");
        row.add(left, right);

        Div hero = new Div(row);
        hero.getStyle()
                .set("background", "linear-gradient(120deg, #053F30 0%, #065F46 55%, #0B1220 100%)")
                .set("border-radius", "20px").set("padding", "22px 24px")
                .set("box-shadow", "0 12px 30px rgba(6,78,59,.22)");
        return hero;
    }

    private Div announcement() {
        String text = settingsRepository.getAll().getOrDefault("canteen_announcement", "").trim();
        if (text.isEmpty()) {
            return null;
        }
        Div message = new Div(Ui.icon(VaadinIcon.BELL, "#B45309", 18), Ui.text(text));
        message.getStyle().set("display", "flex").set("gap", "10px").set("align-items", "flex-start")
                .set("background", "#FFFBEB").set("border", "1px solid #FDE68A")
                .set("border-radius", "14px").set("padding", "12px 16px");
        return message;
    }

    private HorizontalLayout statRow(java.util.List<DailyMenuWithDetails> dailyMenus) {
        long available = dailyMenus.stream()
                .filter(menu -> menu.dailyStatus() == DailyMenuStatus.AKTIF
                        && menu.statusKetersediaan() == AvailabilityStatus.TERSEDIA)
                .count();
        boolean chosen = state.todaySelection() != null;

        HorizontalLayout row = new HorizontalLayout(
                Ui.statCard(chosen ? VaadinIcon.CHECK_CIRCLE : VaadinIcon.CLOCK,
                        "Status hari ini", chosen ? "Sudah" : "Belum",
                        chosen ? state.todaySelection().namaMenu() : "Segera pilih menu",
                        chosen ? Ui.EMERALD : "#F59E0B"),
                Ui.statCard(VaadinIcon.CUTLERY, "Menu tersedia",
                        String.valueOf(available), "Siap dipilih hari ini", "#2563EB"),
                Ui.statCard(VaadinIcon.TIME_BACKWARD, "Riwayat pilihan",
                        String.valueOf(state.history().size()), "Total catatan pilihan Anda",
                        "#8B5CF6"));
        row.setWidthFull();
        row.setPadding(false);
        row.setSpacing(false);
        row.getStyle().set("gap", "12px").set("flex-wrap", "wrap");
        return row;
    }

    private Div selectionSpotlight(SelectionRecordDetail selection) {
        Image photo = Ui.foodImage(selection.foto(), selection.namaMenu(), "100%");
        photo.getStyle().set("border-radius", "14px").set("max-height", "220px");
        photo.addClickListener(e -> ImagePreviewDialog.open(selection.namaMenu(), Ui.photoSrc(selection.foto())));

        Span label = new Span("PILIHAN ANDA HARI INI");
        label.getStyle().set("font-size", "10.5px").set("font-weight", "800")
                .set("letter-spacing", ".1em").set("color", Ui.EMERALD_DARK);
        Span name = new Span(selection.namaMenu());
        name.getStyle().set("font-size", "20px").set("font-weight", "800").set("color", Ui.SLATE_TEXT);
        Span meta = new Span(DisplayPresenter.rupiah(selection.harga()) + " · "
                + DisplayPresenter.timeWib(selection.updatedAt()) + " WIB");
        meta.getStyle().set("font-size", "12.5px").set("color", Ui.SLATE_MUTED);

        Span hint = new Span("Pilihan dapat diubah selama periode pemilihan masih dibuka.");
        hint.getStyle().set("font-size", "12px").set("color", Ui.SLATE_MUTED);

        VerticalLayout detail = new VerticalLayout(label, name, meta, Ui.successBadge("Terkonfirmasi"), hint);
        detail.setPadding(false);
        detail.setSpacing(false);
        detail.getStyle().set("gap", "6px");

        HorizontalLayout content = new HorizontalLayout(photo, detail);
        content.setWidthFull();
        content.setPadding(false);
        content.setSpacing(false);
        content.getStyle().set("gap", "18px").set("align-items", "center").set("flex-wrap", "wrap");
        photo.getStyle().set("flex", "0 1 260px");
        detail.getStyle().set("flex", "1 1 240px");

        Div card = Ui.card(content);
        card.getStyle().set("border-left", "4px solid " + Ui.EMERALD);
        return card;
    }

    private Div menuSection(java.util.List<DailyMenuWithDetails> dailyMenus) {
        VerticalLayout body = Ui.column("12px");
        body.add(Ui.sectionTitle("Menu hari ini"));
        body.add(Ui.muted("Klik salah satu menu untuk mengonfirmasi pilihan makan Anda."));

        if (dailyMenus.isEmpty()) {
            body.add(Ui.emptyState(VaadinIcon.CUTLERY, "Belum ada menu",
                    "Admin belum menjadwalkan menu untuk hari ini."));
            return Ui.card(body);
        }

        HorizontalLayout cards = new HorizontalLayout();
        cards.setWidthFull();
        cards.setPadding(false);
        cards.setSpacing(false);
        cards.getStyle().set("gap", "12px").set("flex-wrap", "wrap");

        for (DailyMenuWithDetails menu : dailyMenus) {
            Div card = menuCard(menu);
            card.getStyle().set("flex", "1 1 230px");
            cards.add(card);
        }
        body.add(cards);
        return Ui.card(body);
    }

    private Div menuCard(DailyMenuWithDetails menu) {
        Image photo = Ui.foodImage(menu.foto(), menu.namaMenu(), "140px");
        photo.getStyle().set("border-radius", "12px 12px 0 0").set("cursor", "zoom-in");
        photo.addClickListener(e -> ImagePreviewDialog.open(menu.namaMenu(), Ui.photoSrc(menu.foto())));

        Span name = new Span(menu.namaMenu());
        name.getStyle().set("font-size", "14px").set("font-weight", "700").set("color", Ui.SLATE_TEXT);
        Span price = new Span(DisplayPresenter.rupiah(menu.harga()));
        price.getStyle().set("font-size", "13px").set("font-weight", "700").set("color", Ui.EMERALD_DARK);
        Span category = new Span(menu.kategori());
        category.getStyle().set("font-size", "11.5px").set("color", Ui.SLATE_MUTED);

        HorizontalLayout badges = Ui.row("6px");
        badges.add(Ui.availabilityBadge(menu.statusKetersediaan()));
        if (menu.selectionCount() > 0) {
            badges.add(Ui.infoBadge(menu.selectionCount() + " pilihan"));
        }

        boolean selected = state.todaySelection() != null
                && state.todaySelection().dailyMenuId() == menu.dailyMenuId();
        boolean open = state.period().status() == PeriodStatus.OPEN
                && menu.dailyStatus() == DailyMenuStatus.AKTIF
                && menu.statusKetersediaan() == AvailabilityStatus.TERSEDIA
                && !selected;

        Button choose = selected ? Ui.soft("Pilihan Anda", VaadinIcon.CHECK)
                : Ui.emerald(open ? "Pilih menu" : "Tidak tersedia", VaadinIcon.CHECK);
        choose.setWidthFull();
        choose.setEnabled(open);
        if (open) {
            choose.addClickListener(e -> choose(menu));
        }

        VerticalLayout info = Ui.column("6px");
        info.getStyle().set("padding", "10px 12px 12px");
        info.add(name, category, price, badges, choose);

        Div card = new Div(photo, info);
        card.addClassName("kc-card");
        card.getStyle().set("padding", "0").set("overflow", "hidden").set("min-width", "210px")
                .set("display", "flex").set("flex-direction", "column");
        if (selected) {
            card.getStyle().set("border", "2px solid " + Ui.EMERALD);
        }
        return card;
    }

    private void choose(DailyMenuWithDetails menu) {
        try {
            selectionUseCase.selectMenuForStudent(user.studentId(), menu.dailyMenuId(), state.today());
            Notifier.success("Pilihan \"" + menu.namaMenu() + "\" berhasil disimpan.");
            refresh();
        } catch (RuntimeException exception) {
            Notifier.error(exception.getMessage());
        }
    }

    private Div historySection() {
        VerticalLayout body = Ui.column("10px");
        body.add(Ui.sectionTitle("Riwayat pilihan saya"));
        body.add(Ui.muted("Catatan pilihan menu Anda dari hari-hari sebelumnya."));

        if (state.history().isEmpty()) {
            body.add(Ui.emptyState(VaadinIcon.TIME_BACKWARD, "Belum ada riwayat",
                    "Riwayat muncul setelah Anda memilih menu."));
            return Ui.card(body);
        }

        Grid<SelectionRecordDetail> grid = new Grid<>();
        Ui.styleGrid(grid);
        grid.addColumn(item -> DisplayPresenter.shortDate(item.tanggal()))
                .setHeader("Tanggal").setAutoWidth(true);
        grid.addColumn(SelectionRecordDetail::namaMenu).setHeader("Menu").setFlexGrow(2);
        grid.addColumn(item -> DisplayPresenter.rupiah(item.harga()))
                .setHeader("Harga").setAutoWidth(true);
        grid.addComponentColumn(item -> Ui.successBadge(item.status()))
                .setHeader("Status").setAutoWidth(true);
        grid.addColumn(item -> DisplayPresenter.timeWib(item.updatedAt()) + " WIB")
                .setHeader("Diperbarui").setAutoWidth(true);
        grid.setItems(state.history());
        grid.setHeight("320px");
        body.add(grid);
        return Ui.card(body);
    }
}
