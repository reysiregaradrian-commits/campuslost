package org.delcom.ifs25018springbootcampuslost.framework.view;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import org.delcom.ifs25018springbootcampuslost.domain.entity.User;
import org.delcom.ifs25018springbootcampuslost.domain.exception.ValidationException;
import org.delcom.ifs25018springbootcampuslost.domain.repository.IUserRepository;
import org.delcom.ifs25018springbootcampuslost.framework.auth.AuthSession;
import org.delcom.ifs25018springbootcampuslost.usecase.AuthUseCase;

@Route("login")
@PageTitle("Masuk | CampusLost")
public class LoginView extends VerticalLayout implements BeforeEnterObserver {

    private final IUserRepository userRepository;

    public LoginView(AuthUseCase authUseCase, IUserRepository userRepository) {
        this.userRepository = userRepository;
        getElement().setAttribute("role", "main");
        getElement().setAttribute("aria-label", "Halaman Masuk");
        setSizeFull();
        setPadding(false);
        setSpacing(false);

        TextField usernameField = new TextField("Username");
        usernameField.setWidthFull();
        usernameField.setId("login-username-field");
        setInnerInputId(usernameField, "login-username", "Username");

        PasswordField passwordField = new PasswordField("Kata Sandi");
        passwordField.setWidthFull();
        passwordField.setId("login-password-field");
        setInnerInputId(passwordField, "login-password", "Kata Sandi");

        Button loginButton = new Button("Masuk");
        loginButton.setId("login-submit");
        loginButton.setWidthFull();
        loginButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        loginButton.setDisableOnClick(true);
        loginButton.addClassName("auth-submit");
        loginButton.addClickShortcut(Key.ENTER);
        loginButton.addClickListener(event -> {
            try {
                User user = authUseCase.login(usernameField.getValue(), passwordField.getValue());
                AuthSession.login(user);
                UI.getCurrent().navigate(ReportView.class);
            } catch (ValidationException e) {
                loginButton.setEnabled(true);
                Notification notification = Notification.show(e.getMessage(), 3000, Notification.Position.TOP_CENTER);
                notification.addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
        });

        RouterLink registerLink = new RouterLink("Daftar di sini", RegisterView.class);

        Span footer = new Span(new Span("Belum punya akun? "), registerLink);
        footer.addClassName("auth-footer");

        add(AuthShell.create("Masuk", "Masuk untuk melihat dan membuat laporan barang.",
                usernameField, passwordField, loginButton, footer));
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (AuthSession.resolveUser(userRepository).isPresent()) {
            event.forwardTo(ReportView.class);
        }
    }

    private static void setInnerInputId(com.vaadin.flow.component.Component field, String id, String label) {
        field.addAttachListener(e -> field.getElement().executeJs(
                "const input = this.inputElement || this.querySelector('input');"
                        + "if (input) { input.id = $0; input.name = $0; input.setAttribute('aria-label', $1); }",
                id, label
        ));
    }
}

