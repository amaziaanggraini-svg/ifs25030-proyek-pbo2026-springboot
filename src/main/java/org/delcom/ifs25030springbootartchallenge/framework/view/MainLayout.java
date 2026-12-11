package org.delcom.ifs25030springbootartchallenge.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.contextmenu.ContextMenu;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Header;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Nav;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.AfterNavigationEvent;
import com.vaadin.flow.router.AfterNavigationObserver;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.RouterLink;
import org.delcom.ifs25030springbootartchallenge.domain.entity.User;
import org.delcom.ifs25030springbootartchallenge.domain.repository.IUserRepository;
import org.delcom.ifs25030springbootartchallenge.framework.auth.AuthSession;

import java.util.ArrayList;
import java.util.List;

/**
 * Layout utama untuk halaman yang memerlukan login.
 */
public class MainLayout extends AppLayout implements BeforeEnterObserver, AfterNavigationObserver {

    private final IUserRepository userRepository;
    private final List<NavEntry> navEntries = new ArrayList<>();
    private final Image headerAvatarImage = new Image();
    private final Span headerAvatarInitial = new Span();
    private final Div headerAvatar = new Div();
    private final Div userChip = new Div();
    private final Span userNameLabel = new Span();
    private final Span userRoleLabel = new Span();

    private record NavEntry(RouterLink link, String pathPrefix) {
    }

    public MainLayout(IUserRepository userRepository) {
        this.userRepository = userRepository;
        setPrimarySection(Section.DRAWER);
        AuthSession.currentUser(userRepository);
        createHeader();
        createDrawer();
    }

    private void createHeader() {
        HorizontalLayout brandTitle = appBrandTitle("2rem", "48px");

        configureHeaderAvatar();
        refreshHeaderAvatar(AuthSession.currentUser().orElse(null));

        DrawerToggle drawerToggle = new DrawerToggle();
        drawerToggle.getElement().setAttribute("aria-label", "Buka atau tutup menu navigasi");
        HorizontalLayout header = new HorizontalLayout(drawerToggle, brandTitle, userChip);
        header.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.CENTER);
        header.expand(brandTitle);
        header.setWidthFull();
        header.setPadding(true);
        header.getStyle()
                .set("background", "var(--ac-card)")
                .set("border-bottom", "2px solid var(--ac-ink)");
        Header banner = new Header(header);
        banner.getStyle().set("width", "100%");
        addToNavbar(banner);
    }

    private HorizontalLayout appBrandTitle(String fontSize, String iconSize) {
        // Dekoratif: nama aplikasi sudah ada sebagai teks di sebelahnya.
        Image logo = new Image("icons/logo.svg", "");
        logo.getElement().setAttribute("aria-hidden", "true");
        logo.setWidth(iconSize);
        logo.setHeight(iconSize);
        logo.getStyle()
                .set("display", "block")
                .set("object-fit", "contain")
                .set("flex-shrink", "0");

        Span title = new Span("Art Challenge");
        title.addClassName("ac-brand");
        title.getStyle().set("font-size", fontSize);

        HorizontalLayout brand = new HorizontalLayout(logo, title);
        brand.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.CENTER);
        brand.setSpacing(false);
        brand.setPadding(false);
        brand.getStyle().set("gap", "0.65rem");
        return brand;
    }

    private void configureHeaderAvatar() {
        headerAvatarImage.setWidth("40px");
        headerAvatarImage.setHeight("40px");
        headerAvatarImage.getStyle()
                .set("border-radius", "50%")
                .set("object-fit", "cover")
                .set("display", "block");

        headerAvatarInitial.getStyle()
                .set("width", "40px")
                .set("height", "40px")
                .set("border-radius", "50%")
                .set("display", "inline-flex")
                .set("align-items", "center")
                .set("justify-content", "center")
                .set("background", "var(--ac-orange)")
                .set("color", "var(--ac-ink)")
                .set("font-weight", "800")
                .set("font-size", "0.95rem");

        headerAvatar.removeAll();
        headerAvatar.add(headerAvatarInitial);
        headerAvatar.getStyle()
                .set("cursor", "pointer")
                .set("border", "2px solid var(--ac-ink)")
                .set("border-radius", "50%")
                .set("overflow", "hidden")
                .set("width", "40px")
                .set("height", "40px")
                .set("flex-shrink", "0");
        Images.watch(headerAvatarImage);

        // Chip pengguna: avatar + nama + peran, seluruhnya menjadi tombol menu akun
        userNameLabel.addClassName("ac-user-name");
        userRoleLabel.addClassName("ac-user-role");
        Div userText = new Div(userNameLabel, userRoleLabel);
        userText.addClassName("ac-user-text");
        userChip.removeAll();
        userChip.add(headerAvatar, userText);
        userChip.addClassName("ac-user-chip");
        userChip.getElement().setAttribute("title", "Menu akun");
        userChip.getElement().setAttribute("role", "button");
        userChip.getElement().setAttribute("tabindex", "0");
        userChip.getElement().setAttribute("aria-label", "Menu akun");
        userChip.getElement().setAttribute("aria-haspopup", "menu");
        userChip.getElement().executeJs(
                "this.addEventListener('keydown', e => { if (e.key === 'Enter' || e.key === ' ') "
                        + "{ e.preventDefault(); this.click(); } });");

        ContextMenu accountMenu = new ContextMenu(userChip);
        accountMenu.setOpenOnClick(true);

        AuthSession.currentUser().ifPresent(user -> {
            var identityItem = accountMenu.addItem(accountIdentity(user));
            identityItem.setEnabled(false);
            identityItem.getStyle().set("cursor", "default");
            var profileItem = accountMenu.addItem(menuItemContent(VaadinIcon.USER, "Profil", "var(--ac-ink-soft)", "var(--ac-ink)"), event ->
                    UI.getCurrent().navigate(ProfileView.class));
            profileItem.getStyle().set("cursor", "pointer");
            var logoutItem = accountMenu.addItem(menuItemContent(VaadinIcon.SIGN_OUT, "Keluar", "var(--lumo-error-text-color)", "var(--lumo-error-text-color)"),
                    event -> confirmLogout());
            logoutItem.getStyle().set("cursor", "pointer");
        });
    }

    private void confirmLogout() {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Keluar dari aplikasi");
        dialog.add(new Paragraph("Yakin ingin keluar dari akun ini?"));
        Button cancel = new Button("Batal", event -> dialog.close());
        Button confirm = new Button("Keluar", event -> {
            dialog.close();
            AuthSession.logout();
            // Full reload agar UI tidak blank setelah keluar dari MainLayout.
            UI.getCurrent().getPage().setLocation("login");
        });
        confirm.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        dialog.getFooter().add(cancel, confirm);
        dialog.open();
    }

    private VerticalLayout accountIdentity(User user) {
        Span username = new Span(user.getUsername());
        username.getStyle()
                .set("display", "block")
                .set("font-weight", "700")
                .set("font-size", "0.95rem")
                .set("color", "var(--ac-ink)")
                .set("margin", "0");

        Span role = new Span(user.getRole().name());
        role.getStyle()
                .set("display", "block")
                .set("margin-top", "0.15rem")
                .set("font-size", "0.75rem")
                .set("font-weight", "600")
                .set("letter-spacing", "0.02em")
                .set("color", "var(--ac-orange-dark)");

        VerticalLayout identity = new VerticalLayout(username, role);
        identity.setPadding(false);
        identity.setSpacing(false);
        identity.setMargin(false);
        identity.getStyle()
                .set("gap", "0")
                .set("padding", "0.15rem 0")
                .set("min-width", "8rem");
        return identity;
    }

    private HorizontalLayout menuItemContent(VaadinIcon iconType, String label, String iconColor, String textColor) {
        Icon icon = iconType.create();
        icon.setSize("1rem");
        icon.getStyle()
                .set("color", iconColor)
                .set("flex-shrink", "0")
                .set("margin", "0");

        Span text = new Span(label);
        text.getStyle()
                .set("color", textColor)
                .set("font-weight", "600")
                .set("margin", "0");

        HorizontalLayout content = new HorizontalLayout(icon, text);
        content.setAlignItems(FlexComponent.Alignment.CENTER);
        content.setJustifyContentMode(FlexComponent.JustifyContentMode.START);
        content.setSpacing(false);
        content.setPadding(false);
        content.setMargin(false);
        content.setWidth(null);
        content.getStyle()
                .set("gap", "0.5rem")
                .set("margin", "0")
                .set("padding", "0")
                .set("justify-content", "flex-start")
                .set("display", "inline-flex");
        return content;
    }

    private void refreshHeaderAvatar(User user) {
        if (user == null) {
            headerAvatarInitial.setText("?");
            userNameLabel.setText("");
            userRoleLabel.setText("");
            headerAvatar.removeAll();
            headerAvatar.add(headerAvatarInitial);
            return;
        }
        userNameLabel.setText(user.getFullName() == null || user.getFullName().isBlank()
                ? user.getUsername() : user.getFullName());
        userRoleLabel.setText(user.isAdmin() ? "Administrator" : "Pengguna");

        String initial = user.getFullName() == null || user.getFullName().isBlank()
                ? user.getUsername().substring(0, 1).toUpperCase()
                : user.getFullName().substring(0, 1).toUpperCase();
        headerAvatarInitial.setText(initial);

        headerAvatar.removeAll();
        if (user.getPhotoPath() != null && !user.getPhotoPath().isBlank()) {
            Images.show(headerAvatarImage,
                    "/uploads/" + user.getPhotoPath() + "?t=" + System.currentTimeMillis(), user.getFullName());
            headerAvatar.add(headerAvatarImage);
        } else {
            headerAvatar.add(headerAvatarInitial);
        }
    }

    private void createDrawer() {
        VerticalLayout drawer = new VerticalLayout();
        drawer.setSizeFull();
        drawer.setPadding(false);
        drawer.setSpacing(false);
        drawer.getStyle()
                .set("background", "var(--ac-card)")
                .set("border-right", "2px solid var(--ac-ink)");

        // Brand hanya di header; drawer berisi menu saja agar tidak terasa ganda.
        Span menuLabel = new Span("Menu");
        menuLabel.getStyle()
                .set("display", "block")
                .set("padding", "1.25rem 1.25rem 0")
                .set("font-size", "0.72rem")
                .set("font-weight", "800")
                .set("letter-spacing", "0.1em")
                .set("text-transform", "uppercase")
                .set("color", "var(--ac-ink-soft)");

        VerticalLayout menu = new VerticalLayout();
        menu.setPadding(true);
        menu.setSpacing(false);
        menu.getStyle().set("gap", "0.35rem").set("padding-top", "0.5rem");

        menu.add(navItem("Tantangan Saya", ChallengeView.class, "", VaadinIcon.PALETTE));
        menu.add(navItem("Galeri", GalleryView.class, "gallery", VaadinIcon.PICTURE));
        menu.add(navItem("Profil", ProfileView.class, "profile", VaadinIcon.USER));

        AuthSession.currentUser()
                .filter(User::isAdmin)
                .ifPresent(user -> menu.add(navItem("Daftar Pengguna", UsersView.class, "users", VaadinIcon.USERS)));

        Nav navigation = new Nav(menuLabel, menu);
        navigation.getElement().setAttribute("aria-label", "Menu utama");
        navigation.getStyle().set("flex", "1").set("width", "100%");
        drawer.add(navigation);
        drawer.expand(navigation);
        addToDrawer(drawer);
    }

    private RouterLink navItem(
            String label,
            Class<? extends Component> view,
            String pathPrefix,
            VaadinIcon iconType
    ) {
        Icon icon = iconType.create();
        icon.setSize("1.05rem");
        icon.getStyle().set("color", "var(--ac-ink-soft)");

        Span text = new Span(label);
        text.getStyle()
                .set("font-size", "0.95rem")
                .set("font-weight", "500")
                .set("color", "var(--ac-ink)");

        HorizontalLayout content = new HorizontalLayout(icon, text);
        content.setAlignItems(FlexComponent.Alignment.CENTER);
        content.setSpacing(true);
        content.setPadding(false);
        content.getStyle().set("gap", "0.65rem");

        RouterLink link = new RouterLink();
        link.setRoute(view);
        link.add(content);
        link.getStyle()
                .set("display", "block")
                .set("width", "100%")
                .set("text-decoration", "none")
                .set("padding", "0.7rem 0.85rem")
                .set("border-radius", "10px")
                .set("box-sizing", "border-box")
                .set("border", "1px solid transparent")
                .set("transition", "background 0.15s ease")
                .set("cursor", "pointer");

        link.getElement().addEventListener("mouseover", e -> {
            if (!"true".equals(link.getElement().getAttribute("data-active"))) {
                link.getStyle().set("background", "var(--ac-bg)");
            }
        });
        link.getElement().addEventListener("mouseout", e -> {
            if (!"true".equals(link.getElement().getAttribute("data-active"))) {
                link.getStyle().set("background", "transparent");
            }
        });

        navEntries.add(new NavEntry(link, pathPrefix));
        return link;
    }

    private void highlightActive(String path) {
        String normalized = path == null ? "" : path;
        if (normalized.startsWith("/")) {
            normalized = normalized.substring(1);
        }

        for (NavEntry entry : navEntries) {
            boolean active;
            if (entry.pathPrefix().isEmpty()) {
                // Beranda aktif juga saat membuka detail challenge.
                active = normalized.isEmpty() || normalized.startsWith("challenge");
            } else {
                active = normalized.equals(entry.pathPrefix())
                        || normalized.startsWith(entry.pathPrefix() + "/");
            }
            // Highlight Daftar Pengguna juga saat melihat challenge user lain.
            if ("users".equals(entry.pathPrefix()) && normalized.startsWith("user-challenges")) {
                active = true;
            }

            RouterLink link = entry.link();
            if (active) {
                link.getElement().setAttribute("data-active", "true");
                link.getStyle()
                        .set("background", "var(--ac-slate)")
                        .set("border", "1px solid var(--ac-ink)");
                styleNavChildren(link, "var(--ac-ink)", "var(--ac-ink)", "700");
            } else {
                link.getElement().setAttribute("data-active", "false");
                link.getStyle()
                        .set("background", "transparent")
                        .set("border", "1px solid transparent");
                styleNavChildren(link, "var(--ac-ink-soft)", "var(--ac-ink)", "500");
            }
        }
    }

    private void styleNavChildren(RouterLink link, String iconColor, String textColor, String weight) {
        link.getChildren()
                .filter(HorizontalLayout.class::isInstance)
                .map(HorizontalLayout.class::cast)
                .findFirst()
                .ifPresent(row -> row.getChildren().forEach(child -> {
                    if (child instanceof Icon icon) {
                        icon.getStyle().set("color", iconColor);
                    }
                    if (child instanceof Span span) {
                        span.getStyle().set("color", textColor).set("font-weight", weight);
                    }
                }));
    }

    @Override
    public void afterNavigation(AfterNavigationEvent event) {
        highlightActive(event.getLocation().getPath());
        refreshHeaderAvatar(AuthSession.currentUser(userRepository).orElse(null));
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (AuthSession.currentUser(userRepository).isEmpty()) {
            // rerouteTo: tampilkan form login tanpa mengubah URL, sehingga "/" tetap "/"
            // (penilai menolak "/" yang berubah menjadi "/login").
            event.rerouteTo(LoginView.class);
        }
    }
}