package org.delcom.ifs25018springbootcampuslost.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.streams.UploadHandler;
import org.delcom.ifs25018springbootcampuslost.adapter.storage.FileStorage;
import org.delcom.ifs25018springbootcampuslost.domain.PhoneNumber;
import org.delcom.ifs25018springbootcampuslost.domain.entity.User;
import org.delcom.ifs25018springbootcampuslost.domain.exception.EntityNotFoundException;
import org.delcom.ifs25018springbootcampuslost.domain.exception.ValidationException;
import org.delcom.ifs25018springbootcampuslost.framework.auth.AuthSession;
import org.delcom.ifs25018springbootcampuslost.usecase.UserUseCase;

import java.io.ByteArrayInputStream;

@Route(value = "profile", layout = MainLayout.class)
@PageTitle("Profil | CampusLost")
public class ProfileView extends VerticalLayout {

    public ProfileView(UserUseCase userUseCase, FileStorage fileStorage) {
        getElement().setAttribute("role", "main");
        getElement().setAttribute("aria-label", "Profil Pengguna");
        setWidthFull();
        setPadding(true);
        setSpacing(false);

        Div card = PageCard.create();
        card.setMaxWidth("640px");

        H1 title = new H1("Profil Pengguna");
        title.addClassName("page-title");

        User current = AuthSession.getUser().orElse(null);
        if (current == null) {
            card.add(title);
            add(card);
            return;
        }

        Image photo = new Image();
        photo.setWidth("72px");
        photo.setHeight("72px");
        photo.getElement().setAttribute("width", "72");
        photo.getElement().setAttribute("height", "72");
        photo.getElement().setAttribute("decoding", "async");
        photo.addClassName("profile-photo");
        refreshPhoto(photo, current.getPhotoPath());
        photo.addClickListener(e -> {
            User latest = AuthSession.getUser().orElse(current);
            if (latest.getPhotoPath() != null && !latest.getPhotoPath().isBlank()) {
                ImagePreviewDialog.open("/uploads/" + latest.getPhotoPath(), latest.getFullName());
            }
        });

        Upload upload = new Upload(UploadHandler.inMemory((metadata, bytes) -> {
            byte[] optimized = ImageOptimizer.optimizeAvatar(bytes);
            String storedPath = fileStorage.store(
                    "profiles",
                    "avatar.jpg",
                    new ByteArrayInputStream(optimized)
            );
            try {
                User updated = userUseCase.updatePhoto(current.getId(), storedPath);
                AuthSession.login(updated);
                refreshPhoto(photo, updated.getPhotoPath());
                showSuccess("Foto profil diperbarui.");
            } catch (EntityNotFoundException | ValidationException e) {
                showError(e.getMessage());
            }
        }));
        upload.setAcceptedFileTypes("image/png", "image/jpeg", "image/webp");
        upload.setMaxFiles(1);
        upload.setUploadButton(new Button("Unggah Foto Profil"));

        HorizontalLayout photoSection = new HorizontalLayout(photo, upload);
        photoSection.setAlignItems(FlexComponent.Alignment.CENTER);
        photoSection.addClassName("profile-photo-row");

        Span infoLine = new Span("Username: " + current.getUsername() + "  •  Peran: " + current.getRole());
        infoLine.addClassName("status-note");

        TextField fullNameField = new TextField("Nama Lengkap");
        fullNameField.setValue(current.getFullName());
        fullNameField.setWidthFull();

        TextField phoneField = new TextField("Nomor WhatsApp (opsional)");
        phoneField.setValue(PhoneNumber.display(current.getPhone()));
        phoneField.setPlaceholder("Contoh: 081234567890");
        phoneField.setHelperText("Muncul sebagai tombol WhatsApp di laporanmu. Dapat dilihat pengguna lain yang sudah login.");
        phoneField.setMaxLength(30);
        phoneField.setWidthFull();

        PasswordField newPasswordField = new PasswordField("Kata Sandi Baru (min. 8 karakter, kosongkan jika tidak diubah)");
        newPasswordField.setWidthFull();

        Button saveBtn = new Button("Simpan Profil");
        saveBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        saveBtn.setDisableOnClick(true);
        saveBtn.addClickListener(event -> {
            try {
                User updated = userUseCase.updateProfile(
                        current.getId(),
                        fullNameField.getValue(),
                        newPasswordField.getValue(),
                        phoneField.getValue()
                );
                AuthSession.login(updated);
                newPasswordField.clear();
                phoneField.setValue(PhoneNumber.display(updated.getPhone()));
                showSuccess("Profil berhasil disimpan.");
            } catch (EntityNotFoundException | ValidationException e) {
                showError(e.getMessage());
            } finally {
                saveBtn.setEnabled(true);
            }
        });

        HorizontalLayout actions = new HorizontalLayout(saveBtn);
        actions.setWidthFull();
        actions.setJustifyContentMode(FlexComponent.JustifyContentMode.END);

        card.add(title, photoSection, infoLine, fullNameField, phoneField, newPasswordField, actions);
        add(card);
    }

    private void refreshPhoto(Image photo, String photoPath) {
        if (photoPath != null && !photoPath.isBlank()) {
            photo.setSrc("/uploads/" + photoPath);
            photo.setAlt("Foto profil");
            photo.setTitle("Klik untuk memperbesar");
            photo.getStyle().set("cursor", "pointer");
        } else {
            photo.setSrc("data:image/svg+xml;utf8,<svg xmlns='http://www.w3.org/2000/svg' width='72' height='72' viewBox='0 0 72 72'><rect width='72' height='72' rx='36' fill='%23FFC633'/><text x='50%25' y='54%25' dominant-baseline='middle' text-anchor='middle' fill='%23101B34' font-family='sans-serif' font-size='28' font-weight='700'>U</text></svg>");
            photo.setAlt("Belum ada foto");
            photo.setTitle("");
            photo.getStyle().set("cursor", "default");
        }
    }

    private void showSuccess(String message) {
        Notification notification = Notification.show(message, 2500, Notification.Position.TOP_CENTER);
        notification.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }

    private void showError(String message) {
        Notification notification = Notification.show(message, 3500, Notification.Position.TOP_CENTER);
        notification.addThemeVariants(NotificationVariant.LUMO_ERROR);
    }
}

