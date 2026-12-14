package org.delcom.ifs25031springbootkantincheck.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25031springbootkantincheck.adapter.presenter.DisplayPresenter;
import org.delcom.ifs25031springbootkantincheck.adapter.storage.FileStorage;
import org.delcom.ifs25031springbootkantincheck.adapter.storage.UserPhotoStore;
import org.delcom.ifs25031springbootkantincheck.domain.entity.AuthSessionUser;
import org.delcom.ifs25031springbootkantincheck.domain.entity.UserRole;
import org.delcom.ifs25031springbootkantincheck.framework.auth.AuthSession;
import org.delcom.ifs25031springbootkantincheck.usecase.AuthUseCase;

/**
 * Profil pengguna: ubah nama (dan program studi mahasiswa), foto profil, serta
 * password. Foto disimpan melalui {@link UserPhotoStore} agar skema pengguna
 * tidak berubah.
 */
@Route(value = "profile", layout = MainLayout.class)
@PageTitle("Profil | KantinCheck")
public class ProfileView extends VerticalLayout implements BeforeEnterObserver {
    private static final String ATTR_AUTOCOMPLETE = "autocomplete";

    private final AuthSession authSession;
    private final AuthUseCase authUseCase;
    private final UserPhotoStore photoStore;
    private final FileStorage fileStorage;

    private final Div photoHolder = new Div();
    private final ImageUploadField upload = new ImageUploadField();
    private final TextField nama = new TextField("Nama lengkap");
    private final ComboBox<String> prodi = new ComboBox<>("Program studi");
    private final TextField username = new TextField("Username");
    private final TextField email = new TextField("Email");
    private final PasswordField currentPassword = new PasswordField("Password saat ini");
    private final PasswordField newPassword = new PasswordField("Password baru");
    private final PasswordField confirmPassword = new PasswordField("Ulangi password baru");
    private final VerticalLayout identityCard = Ui.column("12px");
    private final Span roleBadge = new Span();

    private AuthSessionUser user;
    private boolean built;

    public ProfileView(
            AuthSession authSession,
            AuthUseCase authUseCase,
            UserPhotoStore photoStore,
            FileStorage fileStorage
    ) {
        this.authSession = authSession;
        this.authUseCase = authUseCase;
        this.photoStore = photoStore;
        this.fileStorage = fileStorage;

        setPadding(true);
        setSpacing(false);
        setWidthFull();
        getStyle().set("padding", "20px").set("gap", "18px").set("max-width", "1100px");
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        user = authSession.currentUser().orElse(null);
        if (user == null) {
            event.forwardTo(LoginView.class);
            return;
        }
        if (!built) {
            build();
            built = true;
        }
        load();
    }

    private void build() {
        add(Ui.pageHeader("Profil saya",
                "Perbarui identitas, foto, dan keamanan akun Anda."));
        add(buildPhotoCard(), buildIdentityCard(), buildPasswordCard());
    }

    private Div buildPhotoCard() {
        VerticalLayout body = Ui.column("12px");
        body.add(Ui.sectionTitle("Foto profil"));

        photoHolder.getStyle().set("display", "flex").set("align-items", "center")
                .set("justify-content", "center").set("min-height", Css.SIZE_120PX);

        upload.onUploaded(() -> {
            String dataUrl = upload.dataUrl();
            if (dataUrl != null) {
                Image preview = new Image(dataUrl, "Pratinjau foto profil");
                preview.getStyle().set(Css.WIDTH, Css.SIZE_120PX).set(Css.HEIGHT, Css.SIZE_120PX)
                        .set("object-fit", "cover").set("border-radius", "999px")
                        .set(Css.BORDER, Css.BORDER_3PX_SOLID + Ui.SLATE_BORDER);
                photoHolder.removeAll();
                photoHolder.add(preview);
            }
        });
        upload.onCleared(this::renderPhoto);

        Button savePhoto = Ui.primary("Simpan foto", VaadinIcon.CHECK);
        savePhoto.addClickListener(e -> savePhoto());
        Button removePhoto = Ui.danger("Hapus foto", VaadinIcon.TRASH);
        removePhoto.addClickListener(e -> removePhoto());

        HorizontalLayout actions = Ui.row("8px");
        actions.setWidth("auto");
        actions.add(savePhoto, removePhoto);

        body.add(photoHolder, upload,
                Ui.muted("PNG/JPG/WEBP maksimal 2.5 MB. Klik foto pada pratinjau untuk memperbesar."),
                actions);
        return Ui.card(body);
    }

    private Div buildIdentityCard() {
        identityCard.add(Ui.sectionTitle("Data akun"));

        nama.setWidthFull();
        nama.setPlaceholder("Nama lengkap");
        prodi.setWidthFull();
        prodi.setAllowCustomValue(true);
        prodi.setItems("Informatika", "Sistem Informasi", "Teknologi Informasi",
                "Teknik Elektro", "Manajemen Rekayasa", "Teknik Bioproses");
        prodi.setPlaceholder("Program studi");

        username.setReadOnly(true);
        username.setWidthFull();
        email.setReadOnly(true);
        email.setWidthFull();

        HorizontalLayout accountRow = Ui.row("12px");
        accountRow.getStyle().set("flex-wrap", "wrap");
        username.getStyle().set("flex", "1 1 220px");
        email.getStyle().set("flex", "1 1 220px");
        accountRow.add(username, email);

        Button save = Ui.primary("Simpan profil", VaadinIcon.CHECK);
        save.addClickListener(e -> saveIdentity());

        identityCard.add(nama, prodi, accountRow, Ui.muted(
                "Username dan email tidak dapat diubah melalui halaman ini."), save);
        return Ui.card(identityCard);
    }

    private Div buildPasswordCard() {
        VerticalLayout body = Ui.column("12px");
        body.add(Ui.sectionTitle("Ubah password"));
        body.add(Ui.muted("Gunakan minimal 8 karakter agar akun lebih aman."));

        currentPassword.setWidthFull();
        currentPassword.getElement().setAttribute(ATTR_AUTOCOMPLETE, "current-password");
        newPassword.setWidthFull();
        newPassword.setHelperText("Minimal 8 karakter.");
        newPassword.getElement().setAttribute(ATTR_AUTOCOMPLETE, "new-password");
        confirmPassword.setWidthFull();
        confirmPassword.setHelperText("Ulangi password baru.");
        confirmPassword.getElement().setAttribute(ATTR_AUTOCOMPLETE, "new-password");

        Button save = Ui.primary("Ubah password", VaadinIcon.LOCK);
        save.addClickListener(e -> savePassword());

        body.add(currentPassword, newPassword, confirmPassword, save);
        return Ui.card(body);
    }

    private void load() {
        nama.setValue(user.nama());
        if (user.role() == UserRole.STUDENT) {
            prodi.setValue(user.prodi());
            prodi.setEnabled(true);
        } else {
            prodi.setValue("-");
            prodi.setEnabled(false);
        }
        username.setValue(user.username() == null ? "-" : user.username());
        email.setValue(user.email() == null ? "-" : user.email());
        roleBadge.removeAll();
        renderPhoto();
    }

    private void renderPhoto() {
        photoHolder.removeAll();
        String path = photoStore.find(user.id()).orElse(null);
        if (path == null) {
            Div avatar = Ui.avatar(DisplayPresenter.initials(user.nama()));
            avatar.getStyle().set(Css.WIDTH, "96px").set(Css.HEIGHT, "96px")
                    .set("font-size", "28px").set(Css.BORDER, Css.BORDER_3PX_SOLID + Ui.SLATE_BORDER);
            photoHolder.add(avatar);
            return;
        }

        Image image = new Image(Ui.photoSrc(path), "Foto profil " + user.nama());
        image.getStyle().set(Css.WIDTH, Css.SIZE_120PX).set(Css.HEIGHT, Css.SIZE_120PX)
                .set("object-fit", "cover").set("border-radius", "999px")
                .set(Css.BORDER, Css.BORDER_3PX_SOLID + Ui.SLATE_BORDER).set("cursor", "zoom-in");
        image.addClickListener(e -> ImagePreviewDialog.open("Foto profil", Ui.photoSrc(path)));
        photoHolder.add(image);
    }

    private void savePhoto() {
        if (!upload.hasFile()) {
            Notifier.error("Pilih foto terlebih dahulu.");
            return;
        }
        try {
            String path = fileStorage.store(upload.fileName(), upload.data());
            photoStore.save(user.id(), path);
            upload.clear();
            renderPhoto();
            Notifier.success("Foto profil berhasil diperbarui.");
        } catch (RuntimeException exception) {
            Notifier.error(exception.getMessage());
        }
    }

    private void removePhoto() {
        try {
            photoStore.remove(user.id());
            upload.clear();
            renderPhoto();
            Notifier.success("Foto profil dihapus.");
        } catch (RuntimeException exception) {
            Notifier.error(exception.getMessage());
        }
    }

    private void saveIdentity() {
        try {
            String value = user.role() == UserRole.STUDENT ? prodi.getValue() : null;
            AuthSessionUser updated = authUseCase.updateProfile(user.id(), nama.getValue(), value);
            authSession.refreshUser(updated);
            user = updated;
            load();
            Notifier.success("Profil berhasil diperbarui.");
        } catch (RuntimeException exception) {
            Notifier.error(exception.getMessage());
        }
    }

    private void savePassword() {
        String current = currentPassword.getValue();
        String next = newPassword.getValue();
        String confirmation = confirmPassword.getValue();

        if (next == null || next.length() < 8) {
            Notifier.error("Password baru minimal 8 karakter.");
            return;
        }
        if (!next.equals(confirmation)) {
            Notifier.error("Konfirmasi password baru tidak sama.");
            return;
        }

        try {
            authUseCase.changePassword(user.id(), current, next);
            currentPassword.clear();
            newPassword.clear();
            confirmPassword.clear();
            Notifier.success("Password berhasil diubah.");
        } catch (RuntimeException exception) {
            Notifier.error(exception.getMessage());
        }
    }
}
