package org.delcom.ifs25031springbootkantincheck.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouteAlias;
import org.delcom.ifs25031springbootkantincheck.adapter.presenter.DisplayPresenter;
import org.delcom.ifs25031springbootkantincheck.domain.DomainDateUtils;
import org.delcom.ifs25031springbootkantincheck.domain.entity.AuthSessionUser;
import org.delcom.ifs25031springbootkantincheck.domain.entity.MenuEntity;
import org.delcom.ifs25031springbootkantincheck.domain.entity.SelectionRecordDetail;
import org.delcom.ifs25031springbootkantincheck.domain.entity.UserRole;
import org.delcom.ifs25031springbootkantincheck.framework.auth.AuthSession;
import org.delcom.ifs25031springbootkantincheck.usecase.MenuUseCase;
import org.delcom.ifs25031springbootkantincheck.usecase.SelectionUseCase;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Riwayat pergerakan pilihan menu seluruh mahasiswa (read-only).
 *
 * <p>Route utama {@code /riwayat} dan alias {@code /user-movements} sesuai
 * kebutuhan modul halaman admin.</p>
 */
@Route(value = "riwayat", layout = MainLayout.class)
@RouteAlias(value = "user-movements", layout = MainLayout.class)
@PageTitle("Riwayat Pilihan | KantinCheck")
public class RiwayatView extends VerticalLayout implements BeforeEnterObserver {

    private final AuthSession authSession;
    private final SelectionUseCase selectionUseCase;
    private final MenuUseCase menuUseCase;

    private final DatePicker startDate = new DatePicker("Dari tanggal");
    private final DatePicker endDate = new DatePicker("Sampai tanggal");
    private final ComboBox<MenuEntity> menuFilter = new ComboBox<>("Menu");
    private final TextField search = new TextField("Cari mahasiswa atau menu");
    private final Grid<SelectionRecordDetail> grid = new Grid<>();
    private final VerticalLayout summary = Ui.column("6px");
    private final Button refreshButton = Ui.soft("Segarkan", VaadinIcon.REFRESH);

    private boolean built;
    private boolean adjustingDates;

    public RiwayatView(
            AuthSession authSession,
            SelectionUseCase selectionUseCase,
            MenuUseCase menuUseCase
    ) {
        this.authSession = authSession;
        this.selectionUseCase = selectionUseCase;
        this.menuUseCase = menuUseCase;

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

        event.getLocation().getQueryParameters()
                .getSingleParameter("search")
                .ifPresent(value -> search.setValue(value));

        if (!built) {
            build();
            built = true;
        }
        reload();
    }

    private void build() {
        add(Ui.pageHeader("Riwayat pilihan",
                "Telusuri pergerakan pilihan menu mahasiswa berdasarkan tanggal, menu, dan nama.",
                refreshButton));
        refreshButton.addClickListener(e -> reload());

        LocalDate today = LocalDate.parse(DomainDateUtils.getTodayWIB());
        adjustingDates = true;
        endDate.setValue(today);
        startDate.setValue(today.minusDays(6));
        adjustingDates = false;

        startDate.setWidth("165px");
        endDate.setWidth("165px");
        startDate.setClearButtonVisible(false);
        endDate.setClearButtonVisible(false);
        startDate.addValueChangeListener(e -> onDateChanged(true));
        endDate.addValueChangeListener(e -> onDateChanged(false));

        menuFilter.setWidth("220px");
        menuFilter.setClearButtonVisible(true);
        menuFilter.setPlaceholder("Semua menu");
        menuFilter.setItemLabelGenerator(MenuEntity::namaMenu);
        menuFilter.setItems(menuUseCase.listAllMenus());
        menuFilter.addValueChangeListener(e -> reload());

        search.setWidth("250px");
        search.setClearButtonVisible(true);
        search.setValueChangeMode(ValueChangeMode.LAZY);
        search.addValueChangeListener(e -> reload());

        HorizontalLayout toolbar = Ui.row("10px");
        toolbar.getStyle().set("flex-wrap", "wrap");
        toolbar.add(startDate, endDate, menuFilter, search);

        VerticalLayout toolbarBody = Ui.column("10px");
        toolbarBody.add(Ui.sectionTitle("Filter riwayat"));
        toolbarBody.add(Ui.muted("Rentang tanggal bawaan adalah tujuh hari terakhir."));
        toolbarBody.add(toolbar);

        Ui.styleGrid(grid);
        grid.addColumn(item -> DisplayPresenter.shortDate(item.tanggal()))
                .setHeader("Tanggal").setAutoWidth(true).setSortable(true);
        grid.addColumn(SelectionRecordDetail::nim).setHeader("NIM")
                .setAutoWidth(true).setSortable(true);
        grid.addColumn(SelectionRecordDetail::studentName).setHeader("Mahasiswa")
                .setFlexGrow(2).setSortable(true);
        grid.addColumn(SelectionRecordDetail::prodi).setHeader("Prodi")
                .setFlexGrow(1).setSortable(true);
        grid.addColumn(SelectionRecordDetail::namaMenu).setHeader("Menu")
                .setFlexGrow(1).setSortable(true);
        grid.addColumn(item -> DisplayPresenter.rupiah(item.harga()))
                .setHeader("Harga").setAutoWidth(true);
        grid.addComponentColumn(item -> Ui.successBadge(item.status()))
                .setHeader("Status").setAutoWidth(true);
        grid.addColumn(item -> DisplayPresenter.timeWib(item.updatedAt()) + " WIB")
                .setHeader("Diperbarui").setAutoWidth(true).setSortable(true);
        grid.setHeight("440px");

        VerticalLayout body = Ui.column("12px");
        body.add(toolbarBody);
        body.add(summary);
        body.add(grid);
        add(Ui.card(body));
    }

    private void onDateChanged(boolean startChanged) {
        if (adjustingDates) {
            return;
        }
        LocalDate start = startDate.getValue();
        LocalDate end = endDate.getValue();
        if (start != null && end != null && start.isAfter(end)) {
            adjustingDates = true;
            if (startChanged) {
                endDate.setValue(start);
            } else {
                startDate.setValue(end);
            }
            adjustingDates = false;
        }
        reload();
    }

    private void reload() {
        LocalDate start = startDate.getValue();
        LocalDate end = endDate.getValue();
        if (start == null || end == null) {
            Notifier.error("Rentang tanggal wajib diisi.");
            return;
        }

        Long menuId = menuFilter.getValue() == null ? null : menuFilter.getValue().id();
        String query = search.getValue() == null ? "" : search.getValue().trim();

        List<SelectionRecordDetail> rows = selectionUseCase.getHistory(
                start.toString(), end.toString(), menuId, query);
        grid.setItems(rows);

        renderSummary(rows, start, end);
    }

    private void renderSummary(List<SelectionRecordDetail> rows, LocalDate start, LocalDate end) {
        summary.removeAll();
        Set<Long> students = new LinkedHashSet<>();
        Set<Long> menus = new LinkedHashSet<>();
        int totalHarga = 0;
        for (SelectionRecordDetail row : rows) {
            students.add(row.studentId());
            menus.add(row.menuId());
            totalHarga += row.harga();
        }

        Span range = Ui.muted("Rentang " + DisplayPresenter.shortDate(start.toString())
                + " – " + DisplayPresenter.shortDate(end.toString()));
        HorizontalLayout badges = Ui.row("8px");
        badges.getStyle().set("flex-wrap", "wrap");
        badges.add(Ui.infoBadge(rows.size() + " catatan pilihan"),
                Ui.successBadge(students.size() + " mahasiswa"),
                Ui.warningBadge(menus.size() + " menu"),
                Ui.badge("Total " + DisplayPresenter.rupiah(totalHarga), "#F1F5F9", "#334155"));

        summary.add(range, badges);
    }
}
