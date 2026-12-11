package org.delcom.ifs25018springbootcampuslost.framework.view;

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

@Route("register")
@PageTitle("Daftar | CampusLost")
public class RegisterView extends VerticalLayout implements BeforeEnterObserver {

    private final IUserRepository userRepository;

    public RegisterView(AuthUseCase authUseCase, IUserRepository userRepository) {
        this.userRepository = userRepository;
        getElement().setAttribute("role", "main");
        getElement().setAttribute("aria-label", "Halaman Pendaftaran");
        setSizeFull();
        setPadding(false);
        setSpacing(false);

        TextField fullNameField = new TextField("Nama Lengkap");
        fullNameField.setWidthFull();

        TextField usernameField = new TextField("Username");
        usernameField.setWidthFull();

        PasswordField passwordField = new PasswordField("Kata Sandi (min. 8 karakter)");
        passwordField.setWidthFull();

        Button registerButton = new Button("Daftar");
        registerButton.setWidthFull();
        registerButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        registerButton.setDisableOnClick(true);
        registerButton.addClassName("auth-submit");
        registerButton.addClickListener(event -> {
            try {
                User user = authUseCase.register(
                        usernameField.getValue(),
                        passwordField.getValue(),
                        fullNameField.getValue()
                );
                AuthSession.login(user);
                Notification.show("Pendaftaran berhasil!", 2500, Notification.Position.TOP_CENTER)
                        .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                UI.getCurrent().navigate(ReportView.class);
            } catch (ValidationException e) {
                registerButton.setEnabled(true);
                Notification notification = Notification.show(e.getMessage(), 3000, Notification.Position.TOP_CENTER);
                notification.addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
        });

        RouterLink loginLink = new RouterLink("Masuk di sini", LoginView.class);

        Span footer = new Span(new Span("Sudah punya akun? "), loginLink);
        footer.addClassName("auth-footer");

        add(AuthShell.create("Daftar Akun Baru", "Buat akun untuk melaporkan dan mencari barang di kampus.",
                fullNameField, usernameField, passwordField, registerButton, footer));
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (AuthSession.resolveUser(userRepository).isPresent()) {
            event.forwardTo(ReportView.class);
        }
    }
}

