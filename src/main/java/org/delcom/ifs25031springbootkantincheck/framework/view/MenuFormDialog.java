package org.delcom.ifs25031springbootkantincheck.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import org.delcom.ifs25031springbootkantincheck.adapter.storage.FileStorage;
import org.delcom.ifs25031springbootkantincheck.domain.DomainDateUtils;
import org.delcom.ifs25031springbootkantincheck.domain.entity.AvailabilityStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DailyMenuStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.MenuEntity;
import org.delcom.ifs25031springbootkantincheck.usecase.MenuUseCase;

import java.time.LocalDate;
import java.util.List;

/** Dialog tambah/edit menu katalog beserta foto dan penjadwalan harian. */
public class MenuFormDialog extends ModalDialog {

    public interface SavedListener {
        void onSaved();
    }

    private static final List<String> PRESET_PHOTOS = List.of(
            "/src/assets/images/menu_ayam_bakar_1797083555054.jpg",
            "/src/assets/images/menu_nasi_goreng_1797083555929.jpg",
            "/src/assets/images/menu_soto_ayam_1797083556153.jpg",
            "/src/assets/images/menu_mie_ayam_1797083555092.jpg",
            "/src/assets/images/menu_rendang_sapi_1797083556587.jpg");

    private final MenuUseCase menuUseCase;
    private final FileStorage fileStorage;
    private final MenuEntity existing;
    private final SavedListener savedListener;

    private final TextField nama = new TextField("Nama menu");
    private final ComboBox<String> kategori = new ComboBox<>("Kategori");
    private final IntegerField harga = new IntegerField("Harga (Rp)");
    private final TextArea deskripsi = new TextArea("Deskripsi");
    private final Select<AvailabilityStatus> status = new Select<>();
    private final ComboBox<String> preset = new ComboBox<>("Foto contoh");
    private final ImageUploadField upload = new ImageUploadField();
    private final Image preview = new Image();
    private final DatePicker assignDate = new DatePicker("Jadwalkan pada tanggal");

    public MenuFormDialog(
            MenuUseCase menuUseCase,
            FileStorage fileStorage,
            String defaultDate,
            MenuEntity existing,
            SavedListener savedListener
    ) {
        super(existing == null ? "Tambah menu" : "Edit menu");
        this.menuUseCase = menuUseCase;
        this.fileStorage = fileStorage;
        this.existing = existing;
        this.savedListener = savedListener;

        setWidth("min(680px, 96vw)");

        configureFields();
        configurePhotoControls();
        addBody(buildBody(defaultDate));
        populateFromExisting();

        Button cancel = new Button("Batal", e -> close());
        Button save = Ui.primary(existing == null ? "Tambah menu" : "Simpan perubahan",
                VaadinIcon.CHECK);
        save.addClickListener(e -> submit(save));
        addActions(cancel, save);
    }

    private void configureFields() {
        nama.setWidthFull();
        nama.setPlaceholder("contoh: Nasi Ayam Bakar");
        kategori.setWidthFull();
        kategori.setItems("Makanan Utama", "Kuah & Hangat", "Mie & Bakmi",
                "Menu Spesial", "Minuman", "Camilan");
        kategori.setAllowCustomValue(true);
        kategori.setValue("Makanan Utama");
        harga.setWidthFull();
        harga.setMin(1000);
        harga.setMax(1_000_000);
        harga.setStepButtonsVisible(true);
        deskripsi.setWidthFull();
        deskripsi.setMinRows(2);
        deskripsi.setMaxRows(4);

        status.setLabel("Ketersediaan");
        status.setItems(AvailabilityStatus.values());
        status.setItemLabelGenerator(value -> value == AvailabilityStatus.TERSEDIA
                ? "Tersedia" : "Habis");
        status.setValue(AvailabilityStatus.TERSEDIA);
        status.setWidthFull();
    }

    private void configurePhotoControls() {
        preset.setWidthFull();
        preset.setItems(PRESET_PHOTOS);
        preset.setItemLabelGenerator(MenuFormDialog::presetLabel);
        preset.setClearButtonVisible(true);
        preset.setPlaceholder("Pilih foto bawaan (opsional)");
        preset.addValueChangeListener(event -> {
            if (event.getValue() != null && !event.getValue().isBlank()) {
                preview.setSrc(Ui.photoSrc(event.getValue()));
            }
        });

        upload.onUploaded(() -> {
            String dataUrl = upload.dataUrl();
            if (dataUrl != null) {
                preview.setSrc(dataUrl);
            }
        });
        upload.onCleared(() -> preview.setSrc(currentFallback()));

        preview.getStyle().set("width", "100%").set("max-height", "170px")
                .set("object-fit", "cover").set("border-radius", "12px")
                .set("border", "1px solid " + Ui.SLATE_BORDER).set(Css.DISPLAY, "block");
    }

    private VerticalLayout buildBody(String defaultDate) {
        Span caption = Ui.muted("Unggah PNG/JPG/WEBP maksimal 2.5 MB, pilih foto contoh, "
                + "atau gunakan foto bawaan.");
        Div photoBox = new Div(preview, caption);
        photoBox.getStyle().set(Css.DISPLAY, "flex").set("flex-direction", "column").set("gap", "8px");

        if (existing == null) {
            boolean hasDefaultDate = defaultDate != null && !defaultDate.isBlank();
            assignDate.setValue(LocalDate.parse(
                    hasDefaultDate ? defaultDate : DomainDateUtils.getTodayWIB()));
            assignDate.setWidthFull();
        }

        Div mainGrid = new Div(nama, kategori, harga, status);
        mainGrid.getStyle().set(Css.DISPLAY, "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(220px, 1fr))")
                .set("gap", "10px");

        VerticalLayout body = Ui.column("10px");
        body.add(mainGrid, deskripsi);
        body.add(Ui.smallTitle("Foto menu"));
        body.add(photoBox, preset, upload);
        if (existing == null) {
            body.add(assignDate);
        } else {
            body.add(Ui.muted("Foto dibiarkan tetap bila Anda tidak memilih foto baru."));
        }
        return body;
    }

    private void populateFromExisting() {
        if (existing != null) {
            nama.setValue(existing.namaMenu());
            kategori.setValue(existing.kategori());
            harga.setValue(existing.harga());
            deskripsi.setValue(existing.deskripsi());
            status.setValue(existing.statusKetersediaan());
            if (PRESET_PHOTOS.contains(existing.foto())) {
                preset.setValue(existing.foto());
            }
        }
        preview.setSrc(currentFallback());
    }

    private static String presetLabel(String path) {
        if (path == null) {
            return "";
        }
        int start = path.lastIndexOf('/');
        String file = start < 0 ? path : path.substring(start + 1);
        return file.replace("menu_", "").replace(".jpg", "").replace('_', ' ');
    }

    private String currentFallback() {
        String current = existing == null ? null : existing.foto();
        return Ui.photoSrc(current == null ? MenuUseCase.DEFAULT_FALLBACK_PHOTO : current);
    }

    private void submit(Button save) {
        setBusy(true);
        save.setEnabled(false);
        try {
            String foto = null;
            if (upload.hasFile()) {
                foto = fileStorage.store(upload.fileName(), upload.data());
            } else if (preset.getValue() != null && !preset.getValue().isBlank()) {
                foto = preset.getValue();
            }

            if (existing == null) {
                String assign = assignDate.getValue() == null
                        ? null : assignDate.getValue().toString();
                menuUseCase.createMenu(nama.getValue(), deskripsi.getValue(), kategori.getValue(),
                        harga.getValue(), foto, status.getValue(), assign);
                Notifier.success("Menu \"" + nama.getValue().trim() + "\" berhasil ditambahkan.");
            } else {
                menuUseCase.updateMenu(existing.id(), nama.getValue(), deskripsi.getValue(),
                        kategori.getValue(), harga.getValue(), foto, status.getValue());
                if (assignDate.getValue() != null) {
                    menuUseCase.setDailyMenuStatus(existing.id(), assignDate.getValue().toString(),
                            DailyMenuStatus.AKTIF);
                }
                Notifier.success("Menu \"" + nama.getValue().trim() + "\" berhasil diperbarui.");
            }
            close();
            savedListener.onSaved();
        } catch (RuntimeException exception) {
            Notifier.error(exception.getMessage());
        } finally {
            setBusy(false);
            save.setEnabled(true);
        }
    }
}
