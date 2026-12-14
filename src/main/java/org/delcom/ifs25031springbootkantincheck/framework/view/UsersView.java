package org.delcom.ifs25031springbootkantincheck.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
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
import com.vaadin.flow.router.QueryParameters;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25031springbootkantincheck.adapter.presenter.DisplayPresenter;
import org.delcom.ifs25031springbootkantincheck.domain.entity.AuthSessionUser;
import org.delcom.ifs25031springbootkantincheck.domain.entity.StudentEntity;
import org.delcom.ifs25031springbootkantincheck.domain.entity.UserEntity;
import org.delcom.ifs25031springbootkantincheck.domain.entity.UserRole;
import org.delcom.ifs25031springbootkantincheck.domain.repository.StudentRepository;
import org.delcom.ifs25031springbootkantincheck.domain.repository.UserRepository;
import org.delcom.ifs25031springbootkantincheck.framework.auth.AuthSession;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Halaman admin: daftar seluruh pengguna (read-only) dan tautan ke riwayat
 * pergerakan pilihan menu milik pengguna lain.
 */
@Route(value = "users", layout = MainLayout.class)
@PageTitle("Pengguna | KantinCheck")
public class UsersView extends VerticalLayout implements BeforeEnterObserver {
    private static final String FILTER_ALL = "Semua";
    private static final String LABEL_ADMIN = "Admin";
    private static final String LABEL_MAHASISWA = "Mahasiswa";

    private final AuthSession authSession;
    private final UserRepository userRepository;
    private final StudentRepository studentRepository;

    private final TextField search = new TextField("Cari pengguna");
    private final Select<String> roleFilter = new Select<>();
    private final Grid<UserRow> grid = new Grid<>();
    private final HorizontalLayout stats = Ui.row("12px");

    private List<UserRow> rows = List.of();
    private boolean built;

    public UsersView(
            AuthSession authSession,
            UserRepository userRepository,
            StudentRepository studentRepository
    ) {
        this.authSession = authSession;
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;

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
        add(Ui.pageHeader("Pengguna",
                "Daftar akun admin dan mahasiswa beserta data akademiknya.",
                refresh));

        stats.setWidthFull();
        stats.getStyle().set("flex-wrap", "wrap");

        search.setWidth("260px");
        search.setClearButtonVisible(true);
        search.setValueChangeMode(ValueChangeMode.LAZY);
        search.addValueChangeListener(e -> applyFilter());

        roleFilter.setLabel("Peran");
        roleFilter.setItems(FILTER_ALL, LABEL_ADMIN, LABEL_MAHASISWA);
        roleFilter.setValue(FILTER_ALL);
        roleFilter.setWidth("170px");
        roleFilter.addValueChangeListener(e -> applyFilter());

        HorizontalLayout toolbar = Ui.row("10px");
        toolbar.getStyle().set("flex-wrap", "wrap");
        toolbar.add(search, roleFilter);

        Ui.styleGrid(grid);
        grid.addComponentColumn(this::avatarCell).setHeader("").setAutoWidth(true);
        grid.addColumn(UserRow::nama).setHeader("Nama").setFlexGrow(2).setSortable(true);
        grid.addColumn(UserRow::username).setHeader("Username")
                .setAutoWidth(true).setSortable(true);
        grid.addColumn(UserRow::email).setHeader("Email").setFlexGrow(2).setSortable(true);
        grid.addComponentColumn(row -> row.role() == UserRole.ADMIN
                        ? Ui.badge(LABEL_ADMIN, "#EDE9FE", "#5B21B6")
                        : Ui.successBadge(LABEL_MAHASISWA))
                .setHeader("Peran").setAutoWidth(true);
        grid.addColumn(row -> row.nim() == null ? "-" : row.nim())
                .setHeader("NIM").setAutoWidth(true).setSortable(true);
        grid.addColumn(row -> row.prodi() == null ? "-" : row.prodi())
                .setHeader("Prodi").setFlexGrow(1).setSortable(true);
        grid.addColumn(row -> DisplayPresenter.shortDate(row.createdAt() == null
                        ? null : row.createdAt().toString()))
                .setHeader("Terdaftar").setAutoWidth(true).setSortable(true);
        grid.addComponentColumn(this::actionCell).setHeader("Aksi").setAutoWidth(true);
        grid.setHeight("460px");

        VerticalLayout body = Ui.column("12px");
        body.add(stats);
        body.add(Ui.sectionTitle("Daftar pengguna"));
        body.add(Ui.muted("Klik Lihat aktivitas untuk membuka riwayat pilihan mahasiswa (read-only)."));
        body.add(toolbar, grid);
        add(Ui.card(body));
    }

    private Div avatarCell(UserRow row) {
        Div avatar = Ui.avatar(DisplayPresenter.initials(row.nama()));
        return new Div(avatar);
    }

    private HorizontalLayout actionCell(UserRow row) {
        String key = row.nim() != null && !row.nim().isBlank() ? row.nim() : row.username();
        Button activity = Ui.soft("Lihat aktivitas", VaadinIcon.TIME_BACKWARD);
        if (row.role() == UserRole.ADMIN) {
            activity.setEnabled(false);
            activity.getElement().setAttribute("title",
                    "Riwayat pilihan hanya tersedia untuk mahasiswa.");
        } else {
            activity.addClickListener(e -> UI.getCurrent().navigate(
                    RiwayatView.class, QueryParameters.of("search", key)));
        }
        HorizontalLayout actions = Ui.row("4px");
        actions.setWidth("auto");
        actions.add(activity);
        return actions;
    }

    private void reload() {
        Map<Long, StudentEntity> studentByUser = new HashMap<>();
        for (StudentEntity student : studentRepository.findAll()) {
            studentByUser.put(student.userId(), student);
        }

        List<UserRow> collected = new ArrayList<>();
        for (UserEntity entity : userRepository.findAll()) {
            StudentEntity student = studentByUser.get(entity.id());
            collected.add(new UserRow(
                    entity.id(),
                    entity.nama(),
                    entity.username(),
                    entity.email(),
                    entity.role(),
                    student == null ? null : student.nim(),
                    student == null ? null : student.prodi(),
                    entity.createdAt()
            ));
        }
        rows = collected;
        renderStats();
        applyFilter();
    }

    private void renderStats() {
        long admin = rows.stream().filter(row -> row.role() == UserRole.ADMIN).count();
        long students = rows.stream().filter(row -> row.role() == UserRole.STUDENT).count();

        stats.removeAll();
        stats.add(
                Ui.statCard(VaadinIcon.USERS, "Total pengguna", String.valueOf(rows.size()),
                        "Akun terdaftar", Ui.EMERALD),
                Ui.statCard(VaadinIcon.SHIELD, LABEL_ADMIN, String.valueOf(admin),
                        "Pengelola sistem", "#8B5CF6"),
                Ui.statCard(VaadinIcon.USER, LABEL_MAHASISWA, String.valueOf(students),
                        "Pemilih menu", "#2563EB"));
    }

    private void applyFilter() {
        String query = search.getValue() == null ? ""
                : search.getValue().trim().toLowerCase(Locale.ROOT);
        String role = roleFilter.getValue() == null ? FILTER_ALL : roleFilter.getValue();

        List<UserRow> filtered = rows.stream()
                .filter(row -> switch (role) {
                    case LABEL_ADMIN -> row.role() == UserRole.ADMIN;
                    case LABEL_MAHASISWA -> row.role() == UserRole.STUDENT;
                    default -> true;
                })
                .filter(row -> query.isEmpty()
                        || contains(row.nama(), query)
                        || contains(row.username(), query)
                        || contains(row.email(), query)
                        || contains(row.nim(), query)
                        || contains(row.prodi(), query))
                .toList();
        grid.setItems(filtered);
    }

    private static boolean contains(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }

    private record UserRow(
            long id,
            String nama,
            String username,
            String email,
            UserRole role,
            String nim,
            String prodi,
            Instant createdAt
    ) {
    }
}
