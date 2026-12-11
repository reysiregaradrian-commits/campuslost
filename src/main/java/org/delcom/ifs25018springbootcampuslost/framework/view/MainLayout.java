package org.delcom.ifs25018springbootcampuslost.framework.view;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.contextmenu.MenuItem;
import com.vaadin.flow.component.contextmenu.SubMenu;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.menubar.MenuBar;
import com.vaadin.flow.component.menubar.MenuBarVariant;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.AfterNavigationEvent;
import com.vaadin.flow.router.AfterNavigationObserver;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.QueryParameters;
import com.vaadin.flow.router.RouterLink;
import com.vaadin.flow.shared.Registration;
import org.delcom.ifs25018springbootcampuslost.domain.entity.MatchAlert;
import org.delcom.ifs25018springbootcampuslost.domain.entity.User;
import org.delcom.ifs25018springbootcampuslost.domain.repository.IUserRepository;
import org.delcom.ifs25018springbootcampuslost.framework.auth.AuthSession;
import org.delcom.ifs25018springbootcampuslost.usecase.AlertUseCase;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class MainLayout extends AppLayout implements BeforeEnterObserver, AfterNavigationObserver {

    private static final int ALERT_POLL_MILLIS = 10_000;

    private final IUserRepository userRepository;
    private final AlertUseCase alertUseCase;
    private final Span bellBadge = new Span();
    private Registration pollRegistration;
    private Integer currentUserId;
    private int lastUnread = -1;
    private final HorizontalLayout headerRight = new HorizontalLayout();
    private final VerticalLayout drawerMenu = new VerticalLayout();
    private final Div bottomNav = new Div();
    private final List<NavEntry> navEntries = new ArrayList<>();

    public MainLayout(IUserRepository userRepository, AlertUseCase alertUseCase) {
        this.userRepository = userRepository;
        this.alertUseCase = alertUseCase;
        setPrimarySection(Section.DRAWER);

        DrawerToggle toggle = new DrawerToggle();
        toggle.getElement().setAttribute("aria-label", "Buka atau tutup menu navigasi");

        Span brandTag = new Span();
        brandTag.addClassName("brand-tag");
        Span brandName = new Span("CampusLost");
        brandName.addClassName("brand-name");
        Div brand = new Div(brandTag, brandName);
        brand.addClassName("brand");

        headerRight.setAlignItems(FlexComponent.Alignment.CENTER);
        headerRight.setSpacing(false);

        HorizontalLayout navbar = new HorizontalLayout(toggle, brand, headerRight);
        navbar.getElement().setAttribute("role", "banner");
        navbar.setWidthFull();
        navbar.setAlignItems(FlexComponent.Alignment.CENTER);
        navbar.expand(brand);
        navbar.addClassName("app-navbar");

        addToNavbar(navbar);

        drawerMenu.getElement().setAttribute("role", "navigation");
        drawerMenu.getElement().setAttribute("aria-label", "Menu Utama");
        drawerMenu.setPadding(false);
        drawerMenu.setSpacing(false);
        drawerMenu.setSizeFull();
        drawerMenu.addClassName("app-drawer-menu");

        addToDrawer(drawerMenu);

        bottomNav.addClassName("bottom-nav");
        bottomNav.getElement().setAttribute("role", "navigation");
        bottomNav.getElement().setAttribute("aria-label", "Menu bawah");
        addToNavbar(true, bottomNav);
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        UI ui = attachEvent.getUI();
        ui.setPollInterval(ALERT_POLL_MILLIS);
        pollRegistration = ui.addPollListener(e -> refreshBell(true));
    }

    @Override
    protected void onDetach(DetachEvent detachEvent) {
        if (pollRegistration != null) {
            pollRegistration.remove();
            pollRegistration = null;
        }
        detachEvent.getUI().setPollInterval(-1);
        super.onDetach(detachEvent);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        Optional<User> current = AuthSession.resolveUser(userRepository);
        if (current.isEmpty()) {
            event.forwardTo(LoginView.class);
            return;
        }
        rebuildNavigation(current.get());
    }

    @Override
    public void afterNavigation(AfterNavigationEvent event) {
        String activePath = event.getLocation().getPath();
        for (NavEntry entry : navEntries) {
            boolean active = entry.matches(activePath);
            entry.link.getElement().getClassList().set("active", active);
        }
    }

    private void rebuildNavigation(User user) {
        headerRight.removeAll();
        drawerMenu.removeAll();
        bottomNav.removeAll();
        navEntries.clear();

        addNavItem("Papan Barang", "list", ReportView.class, "");
        addNavItem("Profil", "user", ProfileView.class, "profile");
        if (user.isAdmin()) {
            addNavItem("Daftar Pengguna", "users", UsersView.class, "users", "user-reports");
            addNavItem("Statistik", "chart", StatsView.class, "statistics");
        }

        currentUserId = user.getId();
        lastUnread = -1;
        headerRight.add(ThemeToggle.create(), buildBell(), buildAvatarMenu(user));
        refreshBell(false);
    }

    // ------------------------------------------------------------ pemberitahuan

    private Div buildBell() {
        Button bell = new Button();
        bell.setIcon(UiIcon.create("bell"));
        bell.addClassName("bell-btn");
        bell.getElement().setAttribute("aria-label", "Pemberitahuan");
        bell.addClickListener(e -> openAlerts());

        bellBadge.addClassName("bell-badge");
        bellBadge.setVisible(false);

        Div wrapper = new Div(bell, bellBadge);
        wrapper.addClassName("bell");
        return wrapper;
    }

    /** Memperbarui lencana; bila jumlah naik dan announce true, tampilkan notifikasi singkat. */
    private void refreshBell(boolean announce) {
        if (currentUserId == null) {
            return;
        }
        int unread;
        try {
            unread = alertUseCase.unreadCount(currentUserId);
        } catch (RuntimeException e) {
            return; // gangguan sesaat pada database: coba lagi pada polling berikutnya
        }
        bellBadge.setText(unread > 99 ? "99+" : String.valueOf(unread));
        bellBadge.setVisible(unread > 0);
        if (announce && lastUnread >= 0 && unread > lastUnread) {
            showAlertToast(unread - lastUnread);
        }
        lastUnread = unread;
    }

    private void showAlertToast(int newCount) {
        Notification toast = new Notification();
        toast.setDuration(9000);
        toast.setPosition(Notification.Position.BOTTOM_START);

        Span text = new Span(newCount == 1
                ? "Ada kemungkinan barang yang cocok!"
                : newCount + " pemberitahuan baru tentang barang yang cocok!");
        Button view = new Button("Lihat", e -> {
            toast.close();
            openAlerts();
        });
        view.addThemeVariants(com.vaadin.flow.component.button.ButtonVariant.LUMO_TERTIARY_INLINE);

        HorizontalLayout row = new HorizontalLayout(text, view);
        row.setAlignItems(FlexComponent.Alignment.CENTER);
        toast.add(row);
        toast.open();
    }

    private void openAlerts() {
        if (currentUserId == null) {
            return;
        }
        List<MatchAlert> alerts = alertUseCase.listFor(currentUserId);
        alertUseCase.markAllRead(currentUserId);
        lastUnread = 0;
        bellBadge.setVisible(false);
        AlertsDialog.open(alerts, alert -> UI.getCurrent().navigate(
                "", QueryParameters.simple(Map.of("match", String.valueOf(alert.reportId())))));
    }

    /** Menu yang sama tampil di panel samping (desktop) dan di bilah bawah (ponsel). */
    private void addNavItem(
            String label,
            String iconName,
            Class<? extends Component> target,
            String... matchPrefixes
    ) {
        drawerMenu.add(createNavItem(label, iconName, target, matchPrefixes));
        bottomNav.add(createNavItem(label, iconName, target, matchPrefixes));
    }

    private RouterLink createNavItem(
            String label,
            String iconName,
            Class<? extends Component> target,
            String... matchPrefixes
    ) {
        Span icon = UiIcon.create(iconName);

        Span text = new Span(label);

        RouterLink link = new RouterLink();
        link.setRoute(target);
        link.add(icon, text);
        link.addClassName("nav-link");

        navEntries.add(new NavEntry(link, icon, text, matchPrefixes));
        return link;
    }

    private MenuBar buildAvatarMenu(User user) {
        Avatar avatar = new Avatar(user.getFullName());
        if (user.getPhotoPath() != null && !user.getPhotoPath().isBlank()) {
            avatar.setImage("/uploads/" + user.getPhotoPath());
        }
        avatar.getStyle()
                .set("background", "#FFC633")
                .set("color", "#101B34")
                .set("font-weight", "700");

        Span nameLabel = new Span(user.getFullName());
        nameLabel.addClassName("account-name");

        Icon caret = VaadinIcon.CHEVRON_DOWN_SMALL.create();
        caret.setSize("14px");
        caret.addClassName("account-caret");

        Div trigger = new Div(avatar, nameLabel, caret);
        trigger.addClassName("account-trigger");

        MenuBar menuBar = new MenuBar();
        menuBar.getElement().setAttribute("aria-label", "Menu Akun Pengguna");
        menuBar.addThemeVariants(MenuBarVariant.LUMO_TERTIARY_INLINE);

        MenuItem rootItem = menuBar.addItem(trigger);
        SubMenu subMenu = rootItem.getSubMenu();

        subMenu.addItem(createDropdownRow(VaadinIcon.USER, "Profil", "#101B34"),
                e -> UI.getCurrent().navigate(ProfileView.class));

        subMenu.addItem(createDropdownRow(VaadinIcon.SIGN_OUT, "Keluar", "#C9361F"), e -> {
            AuthSession.logout();
            UI.getCurrent().navigate(LoginView.class);
        });

        return menuBar;
    }

    private Div createDropdownRow(VaadinIcon vaadinIcon, String label, String color) {
        Icon icon = vaadinIcon.create();
        icon.setSize("16px");
        icon.getStyle().set("color", color).set("flex-shrink", "0");

        Span text = new Span(label);
        text.getStyle()
                .set("color", color)
                .set("font-weight", "500")
                .set("font-size", "0.9rem");

        Div row = new Div(icon, text);
        row.getStyle()
                .set("display", "inline-flex")
                .set("align-items", "center")
                .set("justify-content", "flex-start")
                .set("gap", "0.6rem");
        return row;
    }

    private record NavEntry(RouterLink link, Component icon, Span text, String[] prefixes) {
        boolean matches(String path) {
            String cleaned = path == null ? "" : path.trim();
            for (String prefix : prefixes) {
                if (prefix.isEmpty() && cleaned.isEmpty()) {
                    return true;
                }
                if (!prefix.isEmpty() && (cleaned.equals(prefix) || cleaned.startsWith(prefix + "/"))) {
                    return true;
                }
            }
            return false;
        }
    }
}

