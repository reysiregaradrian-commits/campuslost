package org.delcom.ifs25018springbootcampuslost.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.router.AfterNavigationEvent;
import com.vaadin.flow.router.AfterNavigationObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.streams.UploadHandler;
import org.delcom.ifs25018springbootcampuslost.adapter.presenter.ReportPresenter;
import org.delcom.ifs25018springbootcampuslost.adapter.storage.FileStorage;
import org.delcom.ifs25018springbootcampuslost.domain.entity.Report;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportCategory;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportMatch;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportStatus;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportType;
import org.delcom.ifs25018springbootcampuslost.domain.entity.SortOption;
import org.delcom.ifs25018springbootcampuslost.domain.entity.User;
import org.delcom.ifs25018springbootcampuslost.domain.exception.AiException;
import org.delcom.ifs25018springbootcampuslost.domain.exception.EntityNotFoundException;
import org.delcom.ifs25018springbootcampuslost.domain.exception.ValidationException;
import org.delcom.ifs25018springbootcampuslost.framework.auth.AuthSession;
import org.delcom.ifs25018springbootcampuslost.usecase.AlertUseCase;
import org.delcom.ifs25018springbootcampuslost.usecase.AutoMatchService;
import org.delcom.ifs25018springbootcampuslost.usecase.ReportUseCase;
import org.delcom.ifs25018springbootcampuslost.usecase.UserUseCase;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicReference;

@Route(value = "", layout = MainLayout.class)
@PageTitle("Papan Barang | CampusLost")
public class ReportView extends VerticalLayout implements AfterNavigationObserver {

    private final ReportUseCase useCase;
    private final UserUseCase userUseCase;
    private final ReportPresenter presenter;
    private final FileStorage fileStorage;
    private final AutoMatchService autoMatch;
    private final AlertUseCase alertUseCase;

    private final TextField searchField = new TextField();
    private final Select<BoardSort> sortSelect = new Select<>();
    private final ComboBox<ReportCategory> categoryFilter = new ComboBox<>();
    private final TextField locationFilter = new TextField();
    private final DatePicker dateFrom = new DatePicker();
    private final DatePicker dateTo = new DatePicker();
    private final Grid<Report> grid = new Grid<>(Report.class, false);
    private final Paragraph statusMessage = new Paragraph();

    private final Span totalValue = new Span("0");
    private final Span lostValue = new Span("0");
    private final Span foundValue = new Span("0");
    private final Span returnedValue = new Span("0");

    private final Map<Integer, String> reporterNames = new HashMap<>();
    private final Map<Integer, String> reporterPhones = new HashMap<>();
    private String activeKeyword = "";

    private final Div cardBoard = new Div();
    private final Button cardsBtn = new Button("Kartu");
    private final Button tableBtn = new Button("Tabel");
    private final Map<BoardFilter, Button> chipButtons = new java.util.EnumMap<>(BoardFilter.class);
    private BoardFilter boardFilter = BoardFilter.ALL;
    private boolean showCards = true;

    /** Pilihan urutan papan: urutan bawaan ditambah tanggal kejadian, kategori, dan lokasi. */
    private enum BoardSort {
        NEWEST("Terbaru dilaporkan", SortOption.NEWEST.comparator()),
        OLDEST("Terlama dilaporkan", SortOption.OLDEST.comparator()),
        LOST_FIRST("Barang hilang dulu", SortOption.LOST_FIRST.comparator()),
        FOUND_FIRST("Barang temuan dulu", SortOption.FOUND_FIRST.comparator()),
        INCIDENT_NEWEST("Tanggal kejadian terbaru", Comparator
                .comparing(Report::getIncidentDate, Comparator.nullsLast(Comparator.<LocalDate>reverseOrder()))
                .thenComparing(SortOption.NEWEST.comparator())),
        INCIDENT_OLDEST("Tanggal kejadian terlama", Comparator
                .comparing(Report::getIncidentDate, Comparator.nullsLast(Comparator.<LocalDate>naturalOrder()))
                .thenComparing(SortOption.NEWEST.comparator())),
        CATEGORY("Kategori A-Z", Comparator
                .comparing((Report r) -> r.getCategory().getLabel(), String.CASE_INSENSITIVE_ORDER)
                .thenComparing(SortOption.NEWEST.comparator())),
        LOCATION("Lokasi A-Z", Comparator
                .comparing(Report::getLocation, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))
                .thenComparing(SortOption.NEWEST.comparator()));

        private final String label;
        private final Comparator<Report> comparator;

        BoardSort(String label, Comparator<Report> comparator) {
            this.label = label;
            this.comparator = comparator;
        }
    }

    /** Filter cepat di atas papan. */
    private enum BoardFilter {
        ALL("Semua"),
        LOST("Hilang"),
        FOUND("Ditemukan"),
        RETURNED("Dikembalikan");

        private final String label;

        BoardFilter(String label) {
            this.label = label;
        }

        boolean accepts(Report report) {
            return switch (this) {
                case ALL -> true;
                case LOST -> report.isLost() && report.isOpen();
                case FOUND -> !report.isLost() && report.isOpen();
                case RETURNED -> report.getStatus() == ReportStatus.RETURNED;
            };
        }
    }

    public ReportView(
            ReportUseCase useCase,
            UserUseCase userUseCase,
            ReportPresenter presenter,
            FileStorage fileStorage,
            AutoMatchService autoMatch,
            AlertUseCase alertUseCase
    ) {
        this.useCase = useCase;
        this.userUseCase = userUseCase;
        this.presenter = presenter;
        this.fileStorage = fileStorage;
        this.autoMatch = autoMatch;
        this.alertUseCase = alertUseCase;

        getElement().setAttribute("role", "main");
        getElement().setAttribute("aria-label", "Papan Barang Hilang dan Temuan");
        setWidthFull();
        setPadding(true);
        setSpacing(false);
        getStyle().set("padding-bottom", "5.5rem");

        Div card = PageCard.create();

        cardBoard.addClassName("board");
        card.add(
                buildSummaryCards(),
                buildToolbar(),
                buildAdvancedFilters(),
                buildChips(),
                statusMessage,
                cardBoard,
                buildGrid()
        );

        Button fab = new Button("Buat Laporan", e -> openFormDialog(null, null));
        fab.setPrefixComponent(UiIcon.create("plus"));
        fab.addClassName("fab");

        add(buildHero(), card, fab);
        applyViewMode();

        refreshAll();
    }

    // ------------------------------------------------------------------ layout

    private Div buildHero() {
        String fullName = AuthSession.getUser().map(User::getFullName).orElse("");
        String firstName = fullName.isBlank() ? "" : fullName.trim().split("\\s+")[0];

        H1 title = new H1((firstName.isEmpty() ? "Halo!" : "Halo, " + firstName + "!")
                + " Ada barang yang hilang atau kamu temukan?");
        title.addClassName("hero-title");

        Paragraph sub = new Paragraph(
                "Laporkan di sini, lalu bantu pemiliknya menemukannya kembali. Pencocokan otomatis membantumu.");
        sub.addClassName("hero-sub");

        Button lostBtn = new Button("Saya kehilangan barang", e -> openFormDialog(null, ReportType.LOST));
        lostBtn.addClassNames("hero-btn", "hero-btn-lost");
        Button foundBtn = new Button("Saya menemukan barang", e -> openFormDialog(null, ReportType.FOUND));
        foundBtn.addClassNames("hero-btn", "hero-btn-found");
        Div actions = new Div(lostBtn, foundBtn);
        actions.addClassName("hero-actions");

        Span tagOne = new Span();
        tagOne.addClassNames("deco-tag", "deco-tag-one");
        Span tagTwo = new Span();
        tagTwo.addClassNames("deco-tag", "deco-tag-two");
        Div deco = new Div(tagOne, tagTwo);
        deco.addClassName("hero-deco");
        deco.getElement().setAttribute("aria-hidden", "true");

        Div hero = new Div(title, sub, actions, deco);
        hero.addClassName("hero");
        return hero;
    }

    private Div buildChips() {
        Div row = new Div();
        row.addClassName("chip-row");
        for (BoardFilter filter : BoardFilter.values()) {
            Button chip = new Button(filter.label, e -> {
                boardFilter = filter;
                reloadGrid();
            });
            chip.addClassName("chip");
            chipButtons.put(filter, chip);
            row.add(chip);
        }
        updateChips();
        return row;
    }

    private void updateChips() {
        chipButtons.forEach((filter, chip) -> chip.getElement().getClassList().set("active", filter == boardFilter));
    }

    private Div buildViewToggle() {
        cardsBtn.setPrefixComponent(UiIcon.create("cards"));
        cardsBtn.addClassName("seg");
        cardsBtn.addClickListener(e -> {
            showCards = true;
            applyViewMode();
            reloadGrid();
        });
        tableBtn.setPrefixComponent(UiIcon.create("list"));
        tableBtn.addClassName("seg");
        tableBtn.addClickListener(e -> {
            showCards = false;
            applyViewMode();
            reloadGrid();
        });
        Div group = new Div(cardsBtn, tableBtn);
        group.addClassName("seg-group");
        return group;
    }

    private void applyViewMode() {
        cardBoard.setVisible(showCards);
        grid.setVisible(!showCards);
        cardsBtn.getElement().getClassList().set("active", showCards);
        tableBtn.getElement().getClassList().set("active", !showCards);
    }

    private Div buildSummaryCards() {
        Div row = new Div(
                createSummaryCard("Total Laporan", totalValue, "stub-total"),
                createSummaryCard("Barang Hilang (terbuka)", lostValue, "stub-lost"),
                createSummaryCard("Barang Ditemukan (terbuka)", foundValue, "stub-found"),
                createSummaryCard("Sudah Dikembalikan", returnedValue, "stub-done")
        );
        row.addClassName("stub-row");
        return row;
    }

    private Div createSummaryCard(String label, Span valueSpan, String variantClass) {
        Span titleSpan = new Span(label);
        titleSpan.addClassName("stub-label");
        valueSpan.addClassName("stub-value");

        Div card = new Div(titleSpan, valueSpan);
        card.addClassNames("stub", variantClass);
        return card;
    }

    private HorizontalLayout buildToolbar() {
        searchField.setPlaceholder("Cari nama barang, deskripsi, atau lokasi...");
        searchField.setAriaLabel("Cari laporan barang");
        searchField.setClearButtonVisible(true);
        searchField.setWidth("320px");
        searchField.setPrefixComponent(UiIcon.create("search"));

        Button searchBtn = new Button("Cari");
        searchBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        searchBtn.setDisableOnClick(true);
        searchBtn.addClickListener(e -> {
            try {
                handleSearch();
            } finally {
                searchBtn.setEnabled(true);
            }
        });

        sortSelect.setAriaLabel("Urutkan laporan");
        sortSelect.setItems(BoardSort.values());
        sortSelect.setItemLabelGenerator(sort -> sort.label);
        sortSelect.setValue(BoardSort.NEWEST);
        sortSelect.setWidth("230px");
        sortSelect.addValueChangeListener(e -> reloadGrid());

        Button resetBtn = new Button("Muat Ulang");
        resetBtn.setDisableOnClick(true);
        resetBtn.addClickListener(e -> {
            try {
                searchField.clear();
                clearAdvancedFilters();
                refreshAll();
            } finally {
                resetBtn.setEnabled(true);
            }
        });

        HorizontalLayout left = new HorizontalLayout(searchField, searchBtn, sortSelect, resetBtn);
        left.setAlignItems(FlexComponent.Alignment.CENTER);
        left.setSpacing(true);

        left.addClassName("toolbar");

        HorizontalLayout bar = new HorizontalLayout(left, buildViewToggle());
        bar.addClassName("toolbar");
        bar.setWidthFull();
        bar.setAlignItems(FlexComponent.Alignment.CENTER);
        bar.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        return bar;
    }

    /** Baris kedua: saring menurut kategori, lokasi, dan rentang tanggal kejadian. */
    private HorizontalLayout buildAdvancedFilters() {
        categoryFilter.setPlaceholder("Semua kategori");
        categoryFilter.setAriaLabel("Saring menurut kategori");
        categoryFilter.setItems(ReportCategory.values());
        categoryFilter.setItemLabelGenerator(ReportCategory::getLabel);
        categoryFilter.setClearButtonVisible(true);
        categoryFilter.setWidth("210px");
        categoryFilter.addValueChangeListener(e -> reloadGrid());

        locationFilter.setPlaceholder("Lokasi (mis. kantin)");
        locationFilter.setAriaLabel("Saring menurut lokasi");
        locationFilter.setClearButtonVisible(true);
        locationFilter.setValueChangeMode(ValueChangeMode.LAZY);
        locationFilter.setWidth("210px");
        locationFilter.addValueChangeListener(e -> reloadGrid());

        dateFrom.setPlaceholder("Kejadian dari");
        dateFrom.setAriaLabel("Tanggal kejadian mulai");
        dateFrom.setClearButtonVisible(true);
        dateFrom.setWidth("170px");
        dateFrom.addValueChangeListener(e -> reloadGrid());

        dateTo.setPlaceholder("sampai");
        dateTo.setAriaLabel("Tanggal kejadian sampai");
        dateTo.setClearButtonVisible(true);
        dateTo.setWidth("170px");
        dateTo.addValueChangeListener(e -> reloadGrid());

        Button clear = new Button("Hapus filter", e -> clearAdvancedFilters());
        clear.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

        HorizontalLayout row = new HorizontalLayout(categoryFilter, locationFilter, dateFrom, dateTo, clear);
        row.setAlignItems(FlexComponent.Alignment.CENTER);
        row.setWrap(true);
        row.addClassNames("toolbar", "toolbar-adv");
        return row;
    }

    private void clearAdvancedFilters() {
        categoryFilter.clear();
        locationFilter.clear();
        dateFrom.clear();
        dateTo.clear();
    }

    private boolean hasAdvancedFilter() {
        return categoryFilter.getValue() != null
                || (locationFilter.getValue() != null && !locationFilter.getValue().isBlank())
                || dateFrom.getValue() != null
                || dateTo.getValue() != null;
    }

    private boolean matchesAdvancedFilter(Report report) {
        ReportCategory category = categoryFilter.getValue();
        if (category != null && report.getCategory() != category) {
            return false;
        }
        String place = locationFilter.getValue();
        if (place != null && !place.isBlank()) {
            String location = report.getLocation() == null ? "" : report.getLocation();
            if (!location.toLowerCase(Locale.ROOT).contains(place.trim().toLowerCase(Locale.ROOT))) {
                return false;
            }
        }
        LocalDate incident = report.getIncidentDate();
        LocalDate from = dateFrom.getValue();
        LocalDate to = dateTo.getValue();
        if (from != null && (incident == null || incident.isBefore(from))) {
            return false;
        }
        return to == null || (incident != null && !incident.isAfter(to));
    }

    private Grid<Report> buildGrid() {
        grid.setWidthFull();
        grid.setAllRowsVisible(true);
        grid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES);
        GridStyles.apply(grid);

        grid.addComponentColumn(report -> ReportThumbnail.create(report, 48, 36))
                .setHeader("Foto").setKey("foto").setWidth("80px").setFlexGrow(0);

        grid.addColumn(Report::getId)
                .setHeader("ID").setKey("id").setWidth("70px").setFlexGrow(0).setSortable(true);

        grid.addColumn(Report::getItemName)
                .setHeader("Barang").setKey("itemName").setSortable(true)
                .setComparator((a, b) -> a.getItemName().compareToIgnoreCase(b.getItemName()));

        grid.addColumn(report -> report.getCategory().getLabel())
                .setHeader("Kategori").setKey("category").setAutoWidth(true).setFlexGrow(0)
                .setSortable(true)
                .setComparator((a, b) -> a.getCategory().getLabel().compareToIgnoreCase(b.getCategory().getLabel()));

        grid.addColumn(Report::getLocation)
                .setHeader("Lokasi").setKey("location").setSortable(true)
                .setComparator((a, b) -> a.getLocation().compareToIgnoreCase(b.getLocation()));

        grid.addColumn(report -> presenter.formatDate(report.getIncidentDate()))
                .setHeader("Kejadian").setKey("incidentDate").setWidth("130px").setFlexGrow(0)
                .setSortable(true)
                .setComparator(java.util.Comparator.comparing(Report::getIncidentDate));

        grid.addComponentColumn(ReportThumbnail::typeBadge)
                .setHeader("Tipe").setKey("type").setWidth("120px").setFlexGrow(0)
                .setSortable(true)
                .setComparator((a, b) -> a.getType().compareTo(b.getType()));

        grid.addComponentColumn(ReportThumbnail::statusBadge)
                .setHeader("Status").setKey("status").setWidth("140px").setFlexGrow(0)
                .setSortable(true)
                .setComparator((a, b) -> a.getStatus().compareTo(b.getStatus()));

        grid.addColumn(report -> reporterNames.getOrDefault(report.getUserId(), "-"))
                .setHeader("Pelapor").setKey("reporter").setAutoWidth(true).setFlexGrow(0);

        grid.addColumn(report -> presenter.formatDateTime(report.getCreatedAt()))
                .setHeader("Dibuat").setKey("createdAt").setWidth("180px").setFlexGrow(0)
                .setSortable(true)
                .setComparator(java.util.Comparator.comparing(Report::getCreatedAt));

        grid.addComponentColumn(report -> {
            HorizontalLayout actions = new HorizontalLayout();
            actions.setSpacing(true);

            Button detailBtn = new Button("Detail", e -> openDetailDialog(report));
            detailBtn.addThemeVariants(ButtonVariant.LUMO_SMALL);
            actions.add(detailBtn);

            if (report.isOpen()) {
                Button matchBtn = new Button("Cocokkan AI", e -> openMatchDialog(report));
                matchBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SMALL);
                actions.add(matchBtn);
            }
            if (canModify(report)) {
                if (report.isOpen()) {
                    Button doneBtn = new Button("Dikembalikan", e -> markReturned(report));
                    doneBtn.addThemeVariants(ButtonVariant.LUMO_SUCCESS, ButtonVariant.LUMO_SMALL);
                    actions.add(doneBtn);
                }
                Button editBtn = new Button("Ubah", e -> openFormDialog(report));
                editBtn.addThemeVariants(ButtonVariant.LUMO_SMALL);
                Button deleteBtn = new Button("Hapus", e -> openDeleteDialog(report));
                deleteBtn.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_SMALL);
                actions.add(editBtn, deleteBtn);
            }
            return actions;
        }).setHeader("Tindakan").setKey("tindakan").setAutoWidth(true).setFlexGrow(0);

        statusMessage.addClassName("status-note");

        return grid;
    }

    // ------------------------------------------------------------ add / edit

    /** Dialog tambah (existing == null) atau ubah laporan. */
    private void openFormDialog(Report existing) {
        openFormDialog(existing, null);
    }

    /** Sama seperti di atas; presetType menentukan jenis awal saat membuat laporan baru. */
    private void openFormDialog(Report existing, ReportType presetType) {
        boolean editing = existing != null;

        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(editing ? "Ubah Laporan #" + existing.getId() : "Buat Laporan Baru");
        dialog.setWidth("520px");

        ProgressBar progress = createDialogProgressBar();

        Select<ReportType> typeSelect = new Select<>();
        typeSelect.setLabel("Jenis Laporan");
        typeSelect.setItems(ReportType.values());
        typeSelect.setItemLabelGenerator(ReportType::getLabel);
        typeSelect.setValue(editing ? existing.getType() : (presetType != null ? presetType : ReportType.LOST));
        typeSelect.setWidthFull();

        Select<ReportCategory> categorySelect = new Select<>();
        categorySelect.setLabel("Kategori Barang");
        categorySelect.setItems(ReportCategory.values());
        categorySelect.setItemLabelGenerator(ReportCategory::getLabel);
        categorySelect.setValue(editing ? existing.getCategory() : ReportCategory.OTHER);
        categorySelect.setWidthFull();

        TextField nameField = new TextField("Nama Barang");
        nameField.setWidthFull();
        nameField.setMaxLength(150);
        nameField.setPlaceholder("Contoh: Dompet kulit hitam");

        TextField locationField = new TextField("Lokasi (hilang / ditemukan)");
        locationField.setWidthFull();
        locationField.setMaxLength(200);
        locationField.setPlaceholder("Contoh: Kantin Gedung 7");

        DatePicker incidentDateField = new DatePicker();
        incidentDateField.setLocale(Locale.forLanguageTag("id-ID"));
        incidentDateField.setMax(LocalDate.now());
        incidentDateField.setValue(editing ? existing.getIncidentDate() : LocalDate.now());
        incidentDateField.setWidthFull();
        incidentDateField.setLabel(typeSelect.getValue() == ReportType.FOUND ? "Tanggal Ditemukan" : "Tanggal Hilang");
        typeSelect.addValueChangeListener(e -> incidentDateField.setLabel(
                e.getValue() == ReportType.FOUND ? "Tanggal Ditemukan" : "Tanggal Hilang"));

        TextArea descriptionField = new TextArea("Deskripsi / Ciri-ciri");
        descriptionField.setWidthFull();
        descriptionField.setMinHeight("110px");
        descriptionField.setPlaceholder("Warna, merek, isi, ciri khusus...");

        Button aiBtn = new Button("Rapikan Deskripsi dengan AI");
        aiBtn.setDisableOnClick(true);
        aiBtn.addClickListener(e -> {
            UI ui = UI.getCurrent();
            String itemName = nameField.getValue();
            String roughDescription = descriptionField.getValue();
            progress.setVisible(true);
            ui.setPollInterval(250);

            // Dijalankan di thread terpisah agar ProgressBar tampil; hasilnya hanya mengisi
            // kolom deskripsi (preview), laporan baru tersimpan saat tombol Simpan ditekan.
            CompletableFuture.supplyAsync(() -> {
                try {
                    return useCase.improveDescription(itemName, roughDescription);
                } catch (ValidationException | AiException ex) {
                    throw new CompletionException(ex);
                }
            }).whenComplete((improved, throwable) -> ui.access(() -> {
                progress.setVisible(false);
                aiBtn.setEnabled(true);
                ui.setPollInterval(-1);
                if (throwable != null) {
                    showError(failureMessage(throwable));
                    return;
                }
                descriptionField.setValue(improved);
                showSuccess("Deskripsi dirapikan oleh " + useCase.assistantName() + ".");
            }));
        });

        Select<ReportStatus> statusSelect = new Select<>();
        statusSelect.setLabel("Status");
        statusSelect.setItems(ReportStatus.values());
        statusSelect.setItemLabelGenerator(ReportStatus::getLabel);
        statusSelect.setWidthFull();
        statusSelect.setVisible(editing);

        if (editing) {
            nameField.setValue(existing.getItemName());
            locationField.setValue(existing.getLocation());
            descriptionField.setValue(existing.getDescription());
            statusSelect.setValue(existing.getStatus());
        }

        AtomicReference<String> uploadedPhoto = new AtomicReference<>();
        Upload upload = createPhotoUpload(uploadedPhoto);

        Checkbox clearPhotoCheckbox = new Checkbox("Hapus foto");
        clearPhotoCheckbox.setVisible(editing && existing.getPhotoPath() != null && !existing.getPhotoPath().isBlank());

        VerticalLayout form = new VerticalLayout(
                progress,
                typeSelect,
                categorySelect,
                nameField,
                locationField,
                incidentDateField,
                descriptionField,
                aiBtn,
                statusSelect,
                new Span(editing ? "Ganti Foto Barang (opsional)" : "Foto Barang (opsional)"),
                upload,
                clearPhotoCheckbox
        );
        form.setPadding(false);
        form.setSpacing(false);
        form.getStyle().set("gap", "0.75rem");
        dialog.add(form);

        Button cancelBtn = new Button("Batal", e -> dialog.close());
        Button saveBtn = new Button("Simpan");
        saveBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        saveBtn.setDisableOnClick(true);
        saveBtn.addClickListener(e -> {
            progress.setVisible(true);
            cancelBtn.setEnabled(false);
            try {
                if (editing) {
                    saveUpdate(
                            existing,
                            nameField.getValue(),
                            descriptionField.getValue(),
                            locationField.getValue(),
                            typeSelect.getValue(),
                            statusSelect.getValue(),
                            uploadedPhoto.get(),
                            clearPhotoCheckbox.getValue(),
                            categorySelect.getValue(),
                            incidentDateField.getValue()
                    );
                    showSuccess("Laporan berhasil diperbarui.");
                } else {
                    Report created = useCase.addReport(
                            currentUserId(),
                            nameField.getValue(),
                            descriptionField.getValue(),
                            locationField.getValue(),
                            typeSelect.getValue(),
                            categorySelect.getValue(),
                            incidentDateField.getValue()
                    );
                    if (uploadedPhoto.get() != null) {
                        useCase.updateReportForUser(
                                currentUserId(), created.getId(),
                                null, null, null, null, null, uploadedPhoto.get(), false
                        );
                    }
                    showSuccess("Laporan berhasil dibuat.");
                    autoMatch.onReportCreated(created.getId());
                    Notification.show(
                            "Kami mencarikan kecocokan otomatis. Hasilnya muncul di lonceng pemberitahuan.",
                            5000, Notification.Position.BOTTOM_START);
                }
                dialog.close();
                refreshAll();
            } catch (ValidationException | EntityNotFoundException ex) {
                progress.setVisible(false);
                cancelBtn.setEnabled(true);
                saveBtn.setEnabled(true);
                showError(ex.getMessage());
            }
        });

        dialog.getFooter().add(cancelBtn, saveBtn);
        dialog.open();
    }

    private void markReturned(Report report) {
        try {
            saveUpdate(report, null, null, null, null, ReportStatus.RETURNED, null, false, null, null);
            showSuccess("Laporan ditandai sudah dikembalikan.");
            refreshAll();
        } catch (EntityNotFoundException | ValidationException ex) {
            showError(ex.getMessage());
        }
    }

    /** Admin boleh mengubah laporan siapa saja; pengguna biasa hanya miliknya. */
    private void saveUpdate(
            Report report,
            String name,
            String description,
            String location,
            ReportType type,
            ReportStatus status,
            String photo,
            boolean clearPhoto,
            ReportCategory category,
            LocalDate incidentDate
    ) throws EntityNotFoundException, ValidationException {
        if (isAdmin()) {
            useCase.updateReport(report.getId(), name, description, location, type, status, photo, clearPhoto,
                    category, incidentDate);
        } else {
            useCase.updateReportForUser(
                    currentUserId(), report.getId(), name, description, location, type, status, photo, clearPhoto,
                    category, incidentDate
            );
        }
    }

    private void openDeleteDialog(Report report) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Hapus Laporan #" + report.getId());
        dialog.setWidth("420px");
        dialog.getElement().executeJs(
                "const h = this.$.overlay && this.$.overlay.shadowRoot && this.$.overlay.shadowRoot.querySelector('[part=\"header\"]');"
                        + "if (h) { h.style.background = '#C9361F'; h.style.borderBottomColor = '#FFC633'; }"
        );

        ProgressBar progress = createDialogProgressBar();

        Paragraph confirmation = new Paragraph(
                "Apakah Anda yakin ingin menghapus laporan \"" + report.getItemName() + "\"?"
        );
        confirmation.getStyle().set("margin", "0");

        VerticalLayout body = new VerticalLayout(progress, confirmation);
        body.setPadding(false);
        body.setSpacing(false);
        body.getStyle().set("gap", "0.75rem");
        dialog.add(body);

        Button cancelBtn = new Button("Batal", e -> dialog.close());
        Button confirmBtn = new Button("Hapus");
        confirmBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        confirmBtn.setDisableOnClick(true);
        confirmBtn.addClickListener(e -> {
            progress.setVisible(true);
            cancelBtn.setEnabled(false);
            try {
                if (isAdmin()) {
                    useCase.removeReport(report.getId());
                } else {
                    useCase.removeReportForUser(currentUserId(), report.getId());
                }
                showSuccess("Laporan berhasil dihapus.");
                refreshAll();
            } catch (EntityNotFoundException | ValidationException ex) {
                showError(ex.getMessage());
            } finally {
                dialog.close();
            }
        });

        dialog.getFooter().add(cancelBtn, confirmBtn);
        dialog.open();
    }

    // ------------------------------------------------------------ detail laporan

    private void openDetailDialog(Report report) {
        ReportDetailDialog.open(
                report,
                reporterNames.getOrDefault(report.getUserId(), "-"),
                reporterPhones.get(report.getUserId()),
                report.getUserId() == currentUserId(),
                presenter,
                () -> openMatchDialog(report)
        );
    }

    // ------------------------------------------------------------- AI matching

    private void openMatchDialog(Report report) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Kandidat Cocok: " + report.getItemName());
        dialog.setWidth("600px");

        Span engine = new Span("Dianalisis oleh: " + useCase.assistantName());
        engine.addClassName("muted");

        ProgressBar progress = createDialogProgressBar();
        progress.setVisible(true);

        VerticalLayout body = new VerticalLayout(engine, progress);
        body.setPadding(false);
        body.setSpacing(false);
        body.getStyle().set("gap", "0.75rem");
        dialog.add(body);

        dialog.getFooter().add(new Button("Tutup", e -> dialog.close()));
        dialog.open();

        UI ui = UI.getCurrent();
        ui.setPollInterval(250);
        CompletableFuture.supplyAsync(() -> {
            try {
                return useCase.findMatches(report.getId());
            } catch (EntityNotFoundException | ValidationException | AiException ex) {
                throw new CompletionException(ex);
            }
        }).whenComplete((matches, throwable) -> ui.access(() -> {
            ui.setPollInterval(-1);
            progress.setVisible(false);
            if (throwable != null) {
                dialog.close();
                showError(failureMessage(throwable));
                return;
            }
            if (matches.isEmpty()) {
                Paragraph empty = new Paragraph(presenter.noMatchMessage());
                empty.addClassName("status-note");
                body.add(empty);
            } else {
                matches.forEach(match -> body.add(createMatchCard(match)));
            }
        }));
    }

    private static String failureMessage(Throwable throwable) {
        Throwable cause = throwable instanceof CompletionException && throwable.getCause() != null
                ? throwable.getCause()
                : throwable;
        return cause.getMessage();
    }

    private Div createMatchCard(ReportMatch match) {
        Report candidate = match.report();

        Span title = new Span(candidate.getItemName());
        title.addClassName("match-title");

        Span score = ReportThumbnail.badge(match.score() + "% cocok", "pill-match");

        HorizontalLayout titleRow = new HorizontalLayout(title, ReportThumbnail.typeBadge(candidate), score);
        titleRow.setAlignItems(FlexComponent.Alignment.CENTER);
        titleRow.setSpacing(true);

        Span location = new Span("Lokasi: " + candidate.getLocation());
        Span when = new Span((candidate.isLost() ? "Tanggal hilang: " : "Tanggal ditemukan: ")
                + presenter.formatDate(candidate.getIncidentDate())
                + ". Kategori: " + candidate.getCategory().getLabel() + ".");
        Span description = new Span(candidate.getDescription().isBlank() ? "Tanpa deskripsi." : candidate.getDescription());
        Span reporter = new Span("Hubungi pelapor: " + reporterNames.getOrDefault(candidate.getUserId(), "-"));
        Span reason = new Span("Alasan AI: " + match.reason());
        reason.getStyle().set("font-style", "italic");

        Component contact = WhatsAppLink.create(
                candidate,
                reporterNames.getOrDefault(candidate.getUserId(), ""),
                reporterPhones.get(candidate.getUserId()),
                candidate.getUserId() == currentUserId()
        );

        VerticalLayout details = new VerticalLayout(titleRow, location, when, description, reporter, reason, contact);
        details.setPadding(false);
        details.setSpacing(false);
        details.getStyle().set("gap", "0.2rem");

        HorizontalLayout row = new HorizontalLayout(ReportThumbnail.create(candidate, 72, 54), details);
        row.setWidthFull();
        row.setSpacing(true);

        Div card = new Div(row);
        card.addClassName("match-card");
        return card;
    }

    // ----------------------------------------------------------------- helpers

    private ProgressBar createDialogProgressBar() {
        ProgressBar progress = new ProgressBar();
        progress.setIndeterminate(true);
        progress.setVisible(false);
        progress.setWidthFull();
        progress.getStyle().set("margin", "0");
        return progress;
    }

    private Upload createPhotoUpload(AtomicReference<String> target) {
        Upload upload = new Upload(UploadHandler.inMemory((metadata, bytes) -> {
            byte[] optimized = ImageOptimizer.optimizeProof(bytes);
            String path = fileStorage.store(
                    "reports",
                    "photo.jpg",
                    new ByteArrayInputStream(optimized)
            );
            target.set(path);
        }));
        upload.setAcceptedFileTypes("image/png", "image/jpeg", "image/webp");
        upload.setMaxFiles(1);
        upload.setUploadButton(new Button("Pilih Foto"));
        return upload;
    }

    private void handleSearch() {
        String keyword = searchField.getValue();
        activeKeyword = keyword == null ? "" : keyword.trim();
        reloadGrid();
        updateSummary();
    }

    private void refreshAll() {
        activeKeyword = "";
        loadReporterNames();
        reloadGrid();
        updateSummary();
    }

    private void reloadGrid() {
        List<Report> source = activeKeyword.isEmpty()
                ? useCase.getAllReports()
                : useCase.searchReports(activeKeyword);
        BoardSort option = sortSelect.getValue() == null ? BoardSort.NEWEST : sortSelect.getValue();
        List<Report> sorted = source.stream()
                .filter(boardFilter::accepts)
                .filter(this::matchesAdvancedFilter)
                .sorted(option.comparator)
                .toList();
        grid.setItems(sorted);
        renderBoard(sorted);
        updateChips();
        statusMessage.setVisible(!(showCards && sorted.isEmpty()));

        if (!activeKeyword.isEmpty()) {
            statusMessage.setText(sorted.isEmpty()
                    ? presenter.notFoundMessage()
                    : "Hasil Pencarian: \"" + activeKeyword + "\"");
        } else {
            statusMessage.setText(sorted.isEmpty() ? presenter.emptyMessage() : "Papan Barang");
        }
    }

    private void renderBoard(List<Report> reports) {
        cardBoard.removeAll();
        if (reports.isEmpty()) {
            cardBoard.add(buildEmptyState());
            return;
        }
        Map<Integer, Integer> matchScores = loadMatchScores();
        int index = 0;
        for (Report report : reports) {
            ReportCard.Actions actions = new ReportCard.Actions(
                    () -> openDetailDialog(report),
                    () -> openMatchDialog(report),
                    () -> openFormDialog(report),
                    () -> markReturned(report),
                    () -> openDeleteDialog(report)
            );
            Div card = ReportCard.create(
                    report,
                    presenter,
                    reporterNames.getOrDefault(report.getUserId(), ""),
                    report.getUserId() == currentUserId(),
                    canModify(report),
                    matchScores.get(report.getId()),
                    actions
            );
            card.getStyle().set("--i", String.valueOf(Math.min(index++, 14)));
            cardBoard.add(card);
        }
    }

    /** Skor kecocokan tertinggi per laporan milik pengguna ini, diambil dari pemberitahuan. */
    private Map<Integer, Integer> loadMatchScores() {
        Map<Integer, Integer> scores = new HashMap<>();
        try {
            for (var alert : alertUseCase.listFor(currentUserId())) {
                scores.merge(alert.reportId(), alert.score(), Math::max);
            }
        } catch (RuntimeException e) {
            scores.clear(); // label hanya pelengkap: jangan ganggu papan bila database sedang bermasalah
        }
        return scores;
    }

    private Div buildEmptyState() {
        Span tag = new Span();
        tag.addClassName("brand-tag");

        String message;
        if (!activeKeyword.isEmpty()) {
            message = presenter.notFoundMessage();
        } else if (boardFilter != BoardFilter.ALL || hasAdvancedFilter()) {
            message = "Belum ada laporan untuk filter ini.";
        } else {
            message = presenter.emptyMessage();
        }
        Paragraph text = new Paragraph(message);

        Div box = new Div(tag, text);
        box.addClassName("empty-board");
        if (activeKeyword.isEmpty() && boardFilter == BoardFilter.ALL && !hasAdvancedFilter()) {
            Button first = new Button("Buat laporan pertama", e -> openFormDialog(null, null));
            first.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            box.add(first);
        }
        return box;
    }

    private void loadReporterNames() {
        reporterNames.clear();
        reporterPhones.clear();
        for (User user : userUseCase.listUsers()) {
            reporterNames.put(user.getId(), user.getFullName() + " (@" + user.getUsername() + ")");
            if (user.getPhone() != null && !user.getPhone().isBlank()) {
                reporterPhones.put(user.getId(), user.getPhone());
            }
        }
    }

    private void updateSummary() {
        totalValue.setText(String.valueOf(useCase.getAllReports().size()));
        lostValue.setText(String.valueOf(useCase.countOpen(ReportType.LOST)));
        foundValue.setText(String.valueOf(useCase.countOpen(ReportType.FOUND)));
        returnedValue.setText(String.valueOf(useCase.countReturned()));
    }

    private boolean canModify(Report report) {
        return isAdmin() || report.getUserId() == currentUserId();
    }

    private boolean isAdmin() {
        return AuthSession.getUser().map(User::isAdmin).orElse(false);
    }

    private int currentUserId() {
        return AuthSession.getUser().map(User::getId).orElse(0);
    }

    /** Dipanggil dari pemberitahuan: ?match=ID membuka daftar kecocokan untuk laporan tersebut. */
    @Override
    public void afterNavigation(AfterNavigationEvent event) {
        event.getLocation().getQueryParameters().getSingleParameter("match").ifPresent(raw -> {
            try {
                int id = Integer.parseInt(raw);
                useCase.getAllReports().stream()
                        .filter(report -> report.getId() == id)
                        .findFirst()
                        .ifPresentOrElse(this::openMatchDialog,
                                () -> showError("Laporan itu sudah tidak tersedia."));
            } catch (NumberFormatException ignored) {
                // parameter tidak valid: abaikan
            }
            // Hapus parameter dari alamat agar dialog tidak terbuka lagi saat halaman dimuat ulang.
            UI.getCurrent().getPage().executeJs("history.replaceState(null, '', location.pathname)");
        });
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
