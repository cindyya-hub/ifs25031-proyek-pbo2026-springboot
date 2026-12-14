package org.delcom.ifs25031springbootkantincheck.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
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
import org.delcom.ifs25031springbootkantincheck.domain.DomainDateUtils;
import org.delcom.ifs25031springbootkantincheck.domain.entity.AdminSelectionsOverview;
import org.delcom.ifs25031springbootkantincheck.domain.entity.AuthSessionUser;
import org.delcom.ifs25031springbootkantincheck.domain.entity.PeriodStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.SelectionRecordDetail;
import org.delcom.ifs25031springbootkantincheck.domain.entity.UnselectedStudent;
import org.delcom.ifs25031springbootkantincheck.domain.entity.UserRole;
import org.delcom.ifs25031springbootkantincheck.framework.auth.AuthSession;
import org.delcom.ifs25031springbootkantincheck.usecase.SelectionUseCase;

import java.time.LocalDate;

/**
 * Halaman admin: rekap pilihan menu mahasiswa pada satu tanggal, lengkap
 * dengan daftar mahasiswa yang sudah dan belum memilih.
 */
@Route(value = "pilihan-menu", layout = MainLayout.class)
@PageTitle("Pilihan Mahasiswa | KantinCheck")
public class PilihanMenuView extends VerticalLayout implements BeforeEnterObserver {
    private static final String LABEL_SUDAH_MEMILIH = "Sudah memilih";
    private static final String LABEL_BELUM_MEMILIH = "Belum memilih";
    private static final String FILTER_ALL = "Semua";

    private final AuthSession authSession;
    private final SelectionUseCase selectionUseCase;

    private final DatePicker datePicker = new DatePicker("Tanggal");
    private final TextField search = new TextField("Cari mahasiswa atau menu");
    private final Select<String> statusFilter = new Select<>();
    private final Grid<SelectionRecordDetail> selectedGrid = new Grid<>();
    private final Grid<UnselectedStudent> unselectedGrid = new Grid<>();
    private final VerticalLayout periodBox = Ui.column("10px");
    private final VerticalLayout summaryBox = Ui.column("10px");

    private Div selectedSection;
    private Div unselectedSection;
    private LocalDate selectedDate = LocalDate.parse(DomainDateUtils.getTodayWIB());
    private boolean built;

    public PilihanMenuView(AuthSession authSession, SelectionUseCase selectionUseCase) {
        this.authSession = authSession;
        this.selectionUseCase = selectionUseCase;

        setPadding(true);
        setSpacing(false);
        setWidthFull();
        getStyle().set("padding", "20px").set("gap", "18px").set("max-width", "1400px");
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
        Button refresh = Ui.soft("Segarkan", VaadinIcon.REFRESH);
        refresh.addClickListener(e -> reload());

        datePicker.setValue(selectedDate);
        datePicker.setWidth("170px");
        datePicker.addValueChangeListener(e -> {
            if (e.getValue() != null) {
                selectedDate = e.getValue();
                reload();
            }
        });

        search.setWidth("250px");
        search.setClearButtonVisible(true);
        search.setValueChangeMode(ValueChangeMode.LAZY);
        search.addValueChangeListener(e -> reload());

        statusFilter.setLabel("Tampilkan");
        statusFilter.setItems(FILTER_ALL, LABEL_SUDAH_MEMILIH, LABEL_BELUM_MEMILIH);
        statusFilter.setValue(FILTER_ALL);
        statusFilter.setWidth("180px");
        statusFilter.addValueChangeListener(e -> applyVisibility());

        HorizontalLayout toolbar = Ui.row("10px");
        toolbar.getStyle().set(Css.FLEX_WRAP, "wrap");
        toolbar.add(datePicker, search, statusFilter);

        VerticalLayout toolbarBody = Ui.column("10px");
        toolbarBody.add(Ui.sectionTitle("Filter data"));
        toolbarBody.add(Ui.muted("Pilih tanggal lalu cari berdasarkan nama, NIM, atau menu."));
        toolbarBody.add(toolbar);

        HorizontalLayout cards = Ui.row("14px");
        cards.getStyle().set(Css.FLEX_WRAP, "wrap").set("align-items", "stretch");
        Div periodCard = Ui.card(periodBox);
        periodCard.getStyle().set("flex", "1 1 340px");
        Div summaryCard = Ui.card(summaryBox);
        summaryCard.getStyle().set("flex", "1 1 340px");
        cards.add(periodCard, summaryCard);

        selectedSection = selectedCard();
        unselectedSection = unselectedCard();
        add(Ui.pageHeader("Pilihan mahasiswa",
                "Pantau siapa yang sudah memilih menu hari ini dan siapa yang belum.",
                refresh),
                Ui.card(toolbarBody), cards, selectedSection, unselectedSection);
    }

    private Div selectedCard() {
        VerticalLayout body = Ui.column("10px");
        body.add(Ui.sectionTitle(LABEL_SUDAH_MEMILIH));
        body.add(Ui.muted("Daftar pilihan menu mahasiswa pada tanggal terpilih."));

        Ui.styleGrid(selectedGrid);
        selectedGrid.addColumn(SelectionRecordDetail::nim).setHeader("NIM")
                .setAutoWidth(true).setSortable(true);
        selectedGrid.addColumn(SelectionRecordDetail::studentName).setHeader("Nama mahasiswa")
                .setFlexGrow(2).setSortable(true);
        selectedGrid.addColumn(SelectionRecordDetail::prodi).setHeader("Program studi")
                .setFlexGrow(1).setSortable(true);
        selectedGrid.addColumn(SelectionRecordDetail::namaMenu).setHeader("Menu")
                .setFlexGrow(1).setSortable(true);
        selectedGrid.addColumn(item -> DisplayPresenter.rupiah(item.harga()))
                .setHeader("Harga").setAutoWidth(true);
        selectedGrid.addComponentColumn(item -> Ui.successBadge(item.status()))
                .setHeader("Status").setAutoWidth(true);
        selectedGrid.addColumn(item -> DisplayPresenter.timeWib(item.updatedAt()) + " WIB")
                .setHeader("Waktu memilih").setAutoWidth(true).setSortable(true);
        selectedGrid.setHeight("330px");
        body.add(selectedGrid);
        return Ui.card(body);
    }

    private Div unselectedCard() {
        VerticalLayout body = Ui.column("10px");
        body.add(Ui.sectionTitle(LABEL_BELUM_MEMILIH));
        body.add(Ui.muted("Mahasiswa yang belum mencatat pilihan pada tanggal ini."));

        Ui.styleGrid(unselectedGrid);
        unselectedGrid.addColumn(UnselectedStudent::nim).setHeader("NIM")
                .setAutoWidth(true).setSortable(true);
        unselectedGrid.addColumn(UnselectedStudent::nama).setHeader("Nama mahasiswa")
                .setFlexGrow(2).setSortable(true);
        unselectedGrid.addColumn(UnselectedStudent::prodi).setHeader("Program studi")
                .setFlexGrow(1).setSortable(true);
        unselectedGrid.addComponentColumn(student -> Ui.warningBadge(LABEL_BELUM_MEMILIH))
                .setHeader("Status").setAutoWidth(true);
        unselectedGrid.setHeight("260px");
        body.add(unselectedGrid);
        return Ui.card(body);
    }

    private void reload() {
        AdminSelectionsOverview overview = selectionUseCase.getAdminSelectionsOverview(
                selectedDate.toString(), search.getValue());
        selectedGrid.setItems(overview.selected());
        unselectedGrid.setItems(overview.unselectedStudents());

        renderPeriod(overview);
        renderSummary(overview);
        applyVisibility();
    }

    private void renderPeriod(AdminSelectionsOverview overview) {
        periodBox.removeAll();
        HorizontalLayout head = Ui.rowBetween("10px");
        head.add(Ui.sectionTitle("Periode pemilihan"));
        head.add(Ui.periodBadge(overview.period().status()));
        periodBox.add(head);
        periodBox.add(Ui.muted(DomainDateUtils.formatLongDateId(overview.tanggal())));

        Span window = Ui.strong("Pukul " + overview.period().waktuMulai()
                + " – " + overview.period().waktuSelesai() + " WIB");
        periodBox.add(window);

        Button edit = Ui.soft("Ubah periode", VaadinIcon.EDIT);
        edit.addClickListener(e -> openPeriodDialog(overview));
        periodBox.add(edit);
    }

    private void renderSummary(AdminSelectionsOverview overview) {
        summaryBox.removeAll();
        int selectedCount = overview.selected().size();
        int unselectedCount = overview.unselectedStudents().size();
        int total = selectedCount + unselectedCount;
        int percentage = total == 0 ? 0 : (int) Math.round(selectedCount * 100.0 / total);

        summaryBox.add(Ui.sectionTitle("Ringkasan partisipasi"));
        summaryBox.add(Ui.muted(selectedCount + " dari " + total + " mahasiswa sudah memilih."));

        Div track = new Div();
        track.getStyle().set("height", "10px").set("border-radius", "999px")
                .set("background", "#F1F5F9").set("overflow", "hidden");
        Div fill = new Div();
        fill.getStyle().set("height", "100%").set("border-radius", "999px")
                .set("background", Ui.EMERALD)
                .set("width", Math.max(percentage, selectedCount > 0 ? 4 : 0) + "%");
        track.add(fill);
        summaryBox.add(track);

        HorizontalLayout badges = Ui.row("8px");
        badges.getStyle().set(Css.FLEX_WRAP, "wrap");
        badges.add(Ui.successBadge(selectedCount + " sudah memilih"),
                Ui.warningBadge(unselectedCount + " belum memilih"),
                Ui.infoBadge(percentage + "% partisipasi"));
        summaryBox.add(badges);
    }

    private void applyVisibility() {
        String filter = statusFilter.getValue() == null ? FILTER_ALL : statusFilter.getValue();
        if (selectedSection != null) {
            selectedSection.setVisible(!LABEL_BELUM_MEMILIH.equals(filter));
        }
        if (unselectedSection != null) {
            unselectedSection.setVisible(!LABEL_SUDAH_MEMILIH.equals(filter));
        }
    }

    private void openPeriodDialog(AdminSelectionsOverview overview) {
        ModalDialog dialog = new ModalDialog("Ubah periode pemilihan");
        TextField start = new TextField("Waktu mulai (HH:mm)");
        start.setValue(overview.period().waktuMulai());
        TextField end = new TextField("Waktu selesai (HH:mm)");
        end.setValue(overview.period().waktuSelesai());
        Select<PeriodStatus> status = new Select<>();
        status.setLabel("Status periode");
        status.setItems(PeriodStatus.values());
        status.setItemLabelGenerator(value -> value == PeriodStatus.OPEN ? "Dibuka" : "Ditutup");
        status.setValue(overview.period().status());
        status.setWidthFull();
        start.setWidthFull();
        end.setWidthFull();

        VerticalLayout body = Ui.column("10px");
        body.add(Ui.muted("Berlaku untuk " + DomainDateUtils.formatLongDateId(overview.tanggal()) + "."),
                start, end, status);
        dialog.addBody(body);

        Button cancel = new Button("Batal", e -> dialog.close());
        Button save = Ui.primary("Simpan", VaadinIcon.CHECK);
        save.addClickListener(e -> {
            try {
                selectionUseCase.updatePeriod(overview.tanggal(), start.getValue(),
                        end.getValue(), status.getValue());
                dialog.close();
                Notifier.success("Periode pemilihan diperbarui.");
                reload();
            } catch (RuntimeException exception) {
                Notifier.error(exception.getMessage());
            }
        });
        dialog.addActions(cancel, save);
        dialog.open();
    }
}
