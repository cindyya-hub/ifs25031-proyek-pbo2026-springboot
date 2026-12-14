package org.delcom.ifs25031springbootkantincheck.framework.view;

import com.vaadin.flow.component.HasElement;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.menubar.MenuBar;
import com.vaadin.flow.component.menubar.MenuBarVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.RouterLayout;
import org.delcom.ifs25031springbootkantincheck.adapter.storage.UserPhotoStore;
import org.delcom.ifs25031springbootkantincheck.domain.entity.AuthSessionUser;
import org.delcom.ifs25031springbootkantincheck.framework.auth.AuthSession;
import org.delcom.ifs25031springbootkantincheck.framework.bootstrap.DataBootstrap;

/**
 * Layout halaman terproteksi: sidebar navigasi, menu akun, dan pengecekan
 * login/role global untuk seluruh halaman di dalamnya.
 */
public class MainLayout extends AppLayout implements RouterLayout, BeforeEnterObserver {

    private final AuthSession authSession;
    private final DataBootstrap dataBootstrap;
    private final UserPhotoStore photoStore;

    private final SideNav nav = new SideNav("Navigasi");
    private final HorizontalLayout account = new HorizontalLayout();
    private final Span drawerCaption = new Span("KantinCheck");

    public MainLayout(AuthSession authSession, DataBootstrap dataBootstrap, UserPhotoStore photoStore) {
        this.authSession = authSession;
        this.dataBootstrap = dataBootstrap;
        this.photoStore = photoStore;

        DrawerToggle toggle = new DrawerToggle();
        toggle.getElement().setAttribute("aria-label", "Buka atau tutup menu navigasi");

        Div brandIcon = Ui.iconCircle(VaadinIcon.CUTLERY, Ui.GREEN);
        brandIcon.getStyle().set("width", "34px").set("height", "34px");

        H1 title = new H1("KantinCheck");
        title.addClassName("kc-app-title");

        Span subtitle = new Span("Menu kampus, pilihan mahasiswa");
        subtitle.getStyle().set("font-size", "11px").set("color", Ui.SLATE_MUTED)
                .set("line-height", "1.1");

        VerticalLayout brandText = new VerticalLayout(title, subtitle);
        brandText.setPadding(false);
        brandText.setSpacing(false);
        brandText.getStyle().set("gap", "0");

        account.setAlignItems(FlexComponent.Alignment.CENTER);
        account.addClassName("kc-account");

        HorizontalLayout bar = new HorizontalLayout(toggle, brandIcon, brandText, account);
        bar.setWidthFull();
        bar.setAlignItems(FlexComponent.Alignment.CENTER);
        bar.expand(brandText);
        bar.addClassName("kc-navbar");
        bar.getElement().setAttribute("role", "banner");

        addToNavbar(bar);

        drawerCaption.getStyle()
                .set("font-size", "11px")
                .set("font-weight", "700")
                .set("letter-spacing", ".08em")
                .set("text-transform", "uppercase")
                .set("color", "#94A3B8");
        VerticalLayout drawer = new VerticalLayout(drawerCaption, nav);
        drawer.setPadding(false);
        drawer.setSpacing(false);
        drawer.getStyle().set("padding", "14px 10px");
        nav.getElement().setAttribute("role", "navigation");
        addToDrawer(drawer);

        setPrimarySection(Section.DRAWER);
    }

    @Override
    public void showRouterLayoutContent(HasElement content) {
        super.showRouterLayoutContent(content);
        if (content != null) {
            content.getElement().setAttribute("role", "main");
        }
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        dataBootstrap.ensureReady();

        AuthSessionUser user = authSession.currentUser().orElse(null);
        if (user == null) {
            event.forwardTo(LoginView.class);
            return;
        }
        render(user);
    }

    private void render(AuthSessionUser user) {
        nav.removeAll();
        nav.addItem(new SideNavItem("Beranda", HomeView.class, VaadinIcon.HOME.create()));

        if (user.role() == org.delcom.ifs25031springbootkantincheck.domain.entity.UserRole.ADMIN) {
            drawerCaption.setText("Administrasi");
            nav.addItem(new SideNavItem("Menu Harian", MenuHarianView.class,
                    VaadinIcon.CUTLERY.create()));
            nav.addItem(new SideNavItem("Pilihan Mahasiswa", PilihanMenuView.class,
                    VaadinIcon.CLIPBOARD_CHECK.create()));
            nav.addItem(new SideNavItem("Riwayat", RiwayatView.class, VaadinIcon.TIME_BACKWARD.create()));
            nav.addItem(new SideNavItem("Analisis AI", AiInsightsView.class, VaadinIcon.MAGIC.create()));
            nav.addItem(new SideNavItem("Pengguna", UsersView.class, VaadinIcon.USERS.create()));
            nav.addItem(new SideNavItem("Pengaturan", SettingsView.class, VaadinIcon.COG.create()));
        } else {
            drawerCaption.setText("Mahasiswa");
            nav.addItem(new SideNavItem("Pilihan Saya", HomeView.class,
                    VaadinIcon.CLIPBOARD_USER.create()));
        }
        nav.addItem(new SideNavItem("Profil", ProfileView.class, VaadinIcon.USER.create()));

        Avatar avatar = new Avatar(user.nama());
        avatar.getStyle().set("width", "34px").set("height", "34px");
        photoStore.find(user.id()).ifPresent(path -> avatar.setImage(Ui.photoSrc(path)));

        MenuBar menu = new MenuBar();
        menu.addThemeVariants(MenuBarVariant.LUMO_TERTIARY_INLINE);
        var root = menu.addItem(avatar);
        root.getElement().setAttribute("aria-label", "Menu akun " + user.nama());
        root.getSubMenu().addItem("Profil", e -> UI.getCurrent().navigate(ProfileView.class));
        root.getSubMenu().addItem("Keluar", e -> logout());

        Span name = new Span(user.nama());
        name.addClassName("kc-account-name");
        Span role = new Span(user.role() == org.delcom.ifs25031springbootkantincheck
                .domain.entity.UserRole.ADMIN ? "ADMIN" : "MAHASISWA");
        role.addClassName(user.role() == org.delcom.ifs25031springbootkantincheck
                .domain.entity.UserRole.ADMIN ? "kc-badge kc-badge-admin" : "kc-badge kc-badge-success");

        account.removeAll();
        account.add(name, role, menu);
    }

    private void logout() {
        authSession.logout();
        UI.getCurrent().navigate(LoginView.class);
    }
}
