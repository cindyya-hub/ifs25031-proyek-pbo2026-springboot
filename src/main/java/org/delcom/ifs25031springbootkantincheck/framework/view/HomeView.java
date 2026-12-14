package org.delcom.ifs25031springbootkantincheck.framework.view;

import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25031springbootkantincheck.domain.entity.AuthSessionUser;
import org.delcom.ifs25031springbootkantincheck.domain.entity.UserRole;
import org.delcom.ifs25031springbootkantincheck.domain.repository.SystemSettingsRepository;
import org.delcom.ifs25031springbootkantincheck.framework.auth.AuthSession;
import org.delcom.ifs25031springbootkantincheck.usecase.DashboardStatsUseCase;
import org.delcom.ifs25031springbootkantincheck.usecase.MenuUseCase;
import org.delcom.ifs25031springbootkantincheck.usecase.SelectionUseCase;

/** Beranda: dashboard admin atau portal mahasiswa, ditentukan oleh role. */
@Route(value = "", layout = MainLayout.class)
@PageTitle("Beranda | KantinCheck")
public class HomeView extends VerticalLayout implements BeforeEnterObserver {

    private final AuthSession authSession;
    private final DashboardStatsUseCase dashboardStatsUseCase;
    private final SelectionUseCase selectionUseCase;
    private final MenuUseCase menuUseCase;
    private final SystemSettingsRepository settingsRepository;

    public HomeView(
            AuthSession authSession,
            DashboardStatsUseCase dashboardStatsUseCase,
            SelectionUseCase selectionUseCase,
            MenuUseCase menuUseCase,
            SystemSettingsRepository settingsRepository
    ) {
        this.authSession = authSession;
        this.dashboardStatsUseCase = dashboardStatsUseCase;
        this.selectionUseCase = selectionUseCase;
        this.menuUseCase = menuUseCase;
        this.settingsRepository = settingsRepository;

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

        removeAll();
        if (user.role() == UserRole.ADMIN) {
            add(new AdminDashboardPanel(authSession, dashboardStatsUseCase, selectionUseCase));
        } else {
            add(new StudentPortalPanel(authSession, selectionUseCase, menuUseCase, settingsRepository));
        }
    }
}
