package org.delcom.ifs25031springbootkantincheck.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25031springbootkantincheck.adapter.presenter.DisplayPresenter;
import org.delcom.ifs25031springbootkantincheck.adapter.storage.FileStorage;
import org.delcom.ifs25031springbootkantincheck.domain.DomainDateUtils;
import org.delcom.ifs25031springbootkantincheck.domain.entity.AuthSessionUser;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DailyMenuStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DailyMenuWithDetails;
import org.delcom.ifs25031springbootkantincheck.domain.entity.MenuEntity;
import org.delcom.ifs25031springbootkantincheck.domain.entity.PeriodStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.SelectionPeriodEntity;
import org.delcom.ifs25031springbootkantincheck.domain.entity.UserRole;
import org.delcom.ifs25031springbootkantincheck.framework.auth.AuthSession;
import org.delcom.ifs25031springbootkantincheck.usecase.MenuUseCase;
import org.delcom.ifs25031springbootkantincheck.usecase.SelectionUseCase;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Halaman admin untuk mengelola katalog menu, jadwal harian, dan periode pemilihan. */
@Route(value = "menu-harian", layout = MainLayout.class)
@PageTitle("Menu Harian | KantinCheck")
public class MenuHarianView extends VerticalLayout implements BeforeEnterObserver {
    private static final String FILTER_ALL = "Semua";

    private final AuthSession authSession;
    private final MenuUseCase menuUseCase;
    private final SelectionUseCase selectionUseCase;
    private final FileStorage fileStorage;

    private LocalDate selectedDate = LocalDate.parse(DomainDateUtils.getTodayWIB());
    private List<DailyMenuWithDetails> dailyItems = List.of();
    private List<MenuEntity> allMenus = List.of();

    private final Grid<DailyMenuWithDetails> grid = new Grid<>();
    private final VerticalLayout periodBox = Ui.column("10px");
    private final VerticalLayout catalogBox = Ui.column("10px");
    private final TextField search = new TextField("Cari menu");
    private final Select<String> statusFilter = new Select<>();
    private final DatePicker datePicker = new DatePicker("Tanggal");

    private boolean built;

    public MenuHarianView(
            AuthSession authSession,
            MenuUseCase menuUseCase,
            SelectionUseCase selectionUseCase,
            FileStorage fileStorage
    ) {
        this.authSession = authSession;
        this.menuUseCase = menuUseCase;
        this.selectionUseCase = selectionUseCase;
        this.fileStorage = fileStorage;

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
        }
        reload();
    }

    private void build() {
        Button add = Ui.primary("Tambah menu", VaadinIcon.PLUS);
        add.addClickListener(e -> openForm(null));
        Button refresh = Ui.soft("Segarkan", VaadinIcon.REFRESH);
        refresh.addClickListener(e -> reload());

        add(Ui.pageHeader("Menu harian",
                "Kelola katalog menu, foto, ketersediaan, dan jadwal menu per tanggal.",
                refresh, add));

        search.setValue(FILTER_ALL.equals(statusFilter.getValue()) ? "" : search.getValue());
        search.setWidth("220px");
        search.setClearButtonVisible(true);
        search.setValueChangeMode(ValueChangeMode.LAZY);
        search.addValueChangeListener(e -> applyFilter());

        statusFilter.setLabel("Filter status");
        statusFilter.setItems(FILTER_ALL, "Aktif", "Nonaktif", "Tersedia", "Habis");
        statusFilter.setValue(FILTER_ALL);
        statusFilter.setWidth(Css.SIZE_170PX);
        statusFilter.addValueChangeListener(e -> applyFilter());

        datePicker.setValue(selectedDate);
        datePicker.setWidth(Css.SIZE_170PX);
        datePicker.addValueChangeListener(e -> {
            if (e.getValue() != null) {
                selectedDate = e.getValue();
                reload();
            }
        });

        HorizontalLayout toolbar = Ui.row("10px");
        toolbar.getStyle().set(Css.FLEX_WRAP, "wrap");
        toolbar.add(datePicker, search, statusFilter);

        Ui.styleGrid(grid);
        grid.addComponentColumn(this::thumbnail).setHeader("Foto").setAutoWidth(true);
        grid.addComponentColumn(this::nameCell).setHeader("Menu").setFlexGrow(2);
        grid.addColumn(DailyMenuWithDetails::kategori).setHeader("Kategori").setAutoWidth(true);
        grid.addColumn(item -> DisplayPresenter.rupiah(item.harga()))
                .setHeader("Harga").setAutoWidth(true);
        grid.addComponentColumn(item -> Ui.availabilityBadge(item.statusKetersediaan()))
                .setHeader("Ketersediaan").setAutoWidth(true);
        grid.addComponentColumn(item -> Ui.dailyBadge(item.dailyStatus()))
                .setHeader("Jadwal").setAutoWidth(true);
        grid.addColumn(DailyMenuWithDetails::selectionCount)
                .setHeader("Pilihan").setAutoWidth(true);
        grid.addComponentColumn(this::actionCell).setHeader("Aksi").setAutoWidth(true);
        grid.setHeight("420px");

        VerticalLayout dailyBody = Ui.column("12px");
        dailyBody.add(toolbar, grid);

        Div dailyCard = Ui.card(dailyBody);
        dailyCard.setWidthFull();

        add(periodCard(), dailyCard, catalogCard());
    }

    private Div periodCard() {
        return Ui.card(periodBox);
    }

    private Div catalogCard() {
        return Ui.card(catalogBox);
    }

    private void reload() {
        SelectionPeriodEntity period = selectionUseCase.getOrInitPeriod(selectedDate.toString());
        dailyItems = menuUseCase.listDailyMenus(selectedDate.toString());
        allMenus = menuUseCase.listAllMenus();

        renderPeriod(period);
        renderCatalog();
        applyFilter();
    }

    private void renderPeriod(SelectionPeriodEntity period) {
        periodBox.removeAll();
        HorizontalLayout head = Ui.rowBetween("10px");
        head.add(Ui.sectionTitle("Periode pemilihan · "
                + DomainDateUtils.formatLongDateId(selectedDate.toString())));
        head.add(Ui.periodBadge(period.status()));
        periodBox.add(head);
        periodBox.add(Ui.muted("Mahasiswa hanya bisa memilih pada rentang waktu berikut."));

        TextField start = new TextField("Mulai (HH:mm)");
        start.setValue(period.waktuMulai());
        start.setWidth("140px");
        TextField end = new TextField("Selesai (HH:mm)");
        end.setValue(period.waktuSelesai());
        end.setWidth("140px");
        Select<PeriodStatus> status = new Select<>();
        status.setLabel("Status");
        status.setItems(PeriodStatus.values());
        status.setItemLabelGenerator(value -> value == PeriodStatus.OPEN ? "Dibuka" : "Ditutup");
        status.setValue(period.status());
        status.setWidth("150px");

        Button save = Ui.primary("Simpan periode", VaadinIcon.CHECK);
        save.addClickListener(e -> {
            try {
                selectionUseCase.updatePeriod(selectedDate.toString(), start.getValue(),
                        end.getValue(), status.getValue());
                Notifier.success("Periode pemilihan diperbarui.");
                reload();
            } catch (RuntimeException exception) {
                Notifier.error(exception.getMessage());
            }
        });

        HorizontalLayout row = Ui.row("10px");
        row.getStyle().set(Css.FLEX_WRAP, "wrap");
        row.add(start, end, status, save);
        periodBox.add(row);
    }

    private void renderCatalog() {
        catalogBox.removeAll();
        HorizontalLayout head = Ui.rowBetween("10px");
        head.add(Ui.sectionTitle("Katalog menu"));
        head.add(Ui.muted(allMenus.size() + " menu tersimpan"));
        catalogBox.add(head);
        catalogBox.add(Ui.muted("Jadwalkan menu katalog ke tanggal "
                + DisplayPresenter.shortDate(selectedDate.toString()) + "."));

        if (allMenus.isEmpty()) {
            catalogBox.add(Ui.emptyState(VaadinIcon.CUTLERY, "Katalog kosong",
                    "Tambahkan menu pertama melalui tombol Tambah menu."));
            return;
        }

        HorizontalLayout cards = new HorizontalLayout();
        cards.setWidthFull();
        cards.setPadding(false);
        cards.setSpacing(false);
        cards.getStyle().set("gap", "12px").set(Css.FLEX_WRAP, "wrap");
        for (MenuEntity menu : allMenus) {
            cards.add(catalogItem(menu));
        }
        catalogBox.add(cards);
    }

    private Div catalogItem(MenuEntity menu) {
        boolean scheduled = dailyItems.stream()
                .anyMatch(item -> item.menuId() == menu.id());

        Image photo = Ui.foodImage(menu.foto(), menu.namaMenu(), "90px");
        photo.getStyle().set("border-radius", "10px 10px 0 0").set("cursor", "zoom-in");
        photo.addClickListener(e -> ImagePreviewDialog.open(menu.namaMenu(), Ui.photoSrc(menu.foto())));

        Span name = new Span(menu.namaMenu());
        name.getStyle().set(Css.FONT_SIZE, "13px").set("font-weight", "700");
        Span meta = new Span(DisplayPresenter.rupiah(menu.harga()) + " · " + menu.kategori());
        meta.getStyle().set(Css.FONT_SIZE, "11px").set("color", Ui.SLATE_MUTED);

        Button schedule = Ui.soft(scheduled ? "Terjadwal" : "Jadwalkan", VaadinIcon.CALENDAR);
        schedule.setEnabled(!scheduled);
        schedule.addClickListener(e -> {
            try {
                menuUseCase.setDailyMenuStatus(menu.id(), selectedDate.toString(), DailyMenuStatus.AKTIF);
                Notifier.success("Menu dijadwalkan untuk " + DisplayPresenter.shortDate(
                        selectedDate.toString()) + ".");
                reload();
            } catch (RuntimeException exception) {
                Notifier.error(exception.getMessage());
            }
        });

        HorizontalLayout badges = Ui.row("6px");
        badges.add(Ui.availabilityBadge(menu.statusKetersediaan()));
        if (scheduled) {
            badges.add(Ui.successBadge("Terjadwal"));
        }

        VerticalLayout info = Ui.column("5px");
        info.getStyle().set(Css.PADDING, "8px 10px 10px");
        info.add(name, meta, badges, schedule);

        Div card = new Div(photo, info);
        card.addClassName("kc-card");
        card.getStyle().set(Css.PADDING, "0").set("overflow", "hidden")
                .set("flex", "0 1 190px").set("min-width", Css.SIZE_170PX);
        return card;
    }

    private void applyFilter() {
        String query = search.getValue() == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);
        String filter = statusFilter.getValue() == null ? FILTER_ALL : statusFilter.getValue();
        List<DailyMenuWithDetails> filtered = new ArrayList<>();
        for (DailyMenuWithDetails item : dailyItems) {
            boolean matchesQuery = query.isEmpty()
                    || item.namaMenu().toLowerCase(Locale.ROOT).contains(query)
                    || item.kategori().toLowerCase(Locale.ROOT).contains(query);
            boolean matchesFilter = switch (filter) {
                case "Aktif" -> item.dailyStatus() == DailyMenuStatus.AKTIF;
                case "Nonaktif" -> item.dailyStatus() == DailyMenuStatus.NONAKTIF;
                case "Tersedia" -> item.statusKetersediaan()
                        == org.delcom.ifs25031springbootkantincheck.domain.entity.AvailabilityStatus.TERSEDIA;
                case "Habis" -> item.statusKetersediaan()
                        == org.delcom.ifs25031springbootkantincheck.domain.entity.AvailabilityStatus.HABIS;
                default -> true;
            };
            if (matchesQuery && matchesFilter) {
                filtered.add(item);
            }
        }
        grid.setItems(filtered);
    }

    private Image thumbnail(DailyMenuWithDetails item) {
        Image image = new Image(Ui.photoSrc(item.foto()), item.namaMenu());
        image.addClassName("kc-thumb");
        image.getStyle().set("cursor", "zoom-in");
        image.addClickListener(e -> ImagePreviewDialog.open(item.namaMenu(), Ui.photoSrc(item.foto())));
        return image;
    }

    private Div nameCell(DailyMenuWithDetails item) {
        Span name = new Span(item.namaMenu());
        name.getStyle().set("font-weight", "700").set(Css.FONT_SIZE, "12.5px");
        Span desc = new Span(item.deskripsi() == null || item.deskripsi().isBlank()
                ? "Tanpa deskripsi" : item.deskripsi());
        desc.getStyle().set(Css.FONT_SIZE, "11px").set("color", Ui.SLATE_MUTED)
                .set("display", "block").set("max-width", "340px")
                .set("white-space", "nowrap").set("overflow", "hidden")
                .set("text-overflow", "ellipsis");
        VerticalLayout cell = Ui.column("1px");
        cell.add(name, desc);
        return new Div(cell);
    }

    private HorizontalLayout actionCell(DailyMenuWithDetails item) {
        Button edit = Ui.soft("Edit", VaadinIcon.EDIT);
        edit.addClickListener(e -> openForm(findMenu(item.menuId())));

        boolean active = item.dailyStatus() == DailyMenuStatus.AKTIF;
        Button toggle = Ui.soft(active ? "Nonaktifkan" : "Aktifkan",
                active ? VaadinIcon.PAUSE : VaadinIcon.PLAY);
        toggle.addClickListener(e -> {
            try {
                menuUseCase.setDailyMenuStatus(item.menuId(), selectedDate.toString(),
                        active ? DailyMenuStatus.NONAKTIF : DailyMenuStatus.AKTIF);
                Notifier.success("Status jadwal menu diperbarui.");
                reload();
            } catch (RuntimeException exception) {
                Notifier.error(exception.getMessage());
            }
        });

        Button delete = Ui.danger("Hapus", VaadinIcon.TRASH);
        delete.addClickListener(e -> confirmDelete(item));

        HorizontalLayout actions = Ui.row("4px");
        actions.setWidth("auto");
        actions.add(edit, toggle, delete);
        return actions;
    }

    private MenuEntity findMenu(long menuId) {
        return allMenus.stream().filter(menu -> menu.id() == menuId).findFirst().orElse(null);
    }

    private void openForm(MenuEntity existing) {
        new MenuFormDialog(menuUseCase, fileStorage, selectedDate.toString(), existing, this::reload).open();
    }

    private void confirmDelete(DailyMenuWithDetails item) {
        ModalDialog dialog = new ModalDialog("Hapus menu");
        Span message = Ui.text("Hapus \"" + item.namaMenu() + "\" dari katalog? "
                + "Riwayat pilihan yang sudah ada tetap tersimpan, tetapi menu tidak bisa dipilih lagi.");
        dialog.addBody(message);

        Button cancel = new Button("Batal", e -> dialog.close());
        Button delete = Ui.danger("Hapus menu", VaadinIcon.TRASH);
        delete.addClickListener(e -> {
            try {
                menuUseCase.deleteMenu(item.menuId());
                dialog.close();
                Notifier.success("Menu dihapus dari katalog.");
                reload();
            } catch (RuntimeException exception) {
                Notifier.error(exception.getMessage());
            }
        });
        dialog.addActions(cancel, delete);
        dialog.open();
    }
}
