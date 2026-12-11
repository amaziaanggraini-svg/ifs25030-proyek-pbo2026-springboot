package org.delcom.ifs25030springbootartchallenge.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasSize;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25030springbootartchallenge.adapter.ai.AiStatus;
import org.delcom.ifs25030springbootartchallenge.adapter.presenter.ChallengePresenter;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Challenge;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Difficulty;
import org.delcom.ifs25030springbootartchallenge.domain.entity.GenerationSource;
import org.delcom.ifs25030springbootartchallenge.domain.entity.Medium;
import org.delcom.ifs25030springbootartchallenge.domain.entity.SortOption;
import org.delcom.ifs25030springbootartchallenge.domain.entity.User;
import org.delcom.ifs25030springbootartchallenge.domain.exception.EntityNotFoundException;
import org.delcom.ifs25030springbootartchallenge.domain.generation.GeneratedPrompt;
import org.delcom.ifs25030springbootartchallenge.domain.generation.GenerationResult;
import org.delcom.ifs25030springbootartchallenge.domain.generation.LockedFields;
import org.delcom.ifs25030springbootartchallenge.domain.exception.ValidationException;
import org.delcom.ifs25030springbootartchallenge.domain.repository.IUserRepository;
import org.delcom.ifs25030springbootartchallenge.framework.auth.AuthSession;
import org.delcom.ifs25030springbootartchallenge.usecase.ChallengeUseCase;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.Callable;

/**
 * Halaman utama. Empat cara membuat challenge (manual, cepat, harian, deskripsi AI): roller cepat (dengan kunci per bagian),
 * challenge harian dari tema, dan challenge dari deskripsi perasaan (diterjemahkan AI).
 */
@Route(value = "", layout = MainLayout.class)
@PageTitle("Tantangan Saya")
public class ChallengeView extends VerticalLayout {

    private static final String EMPTY_TEXT = "Belum ada challenge. Buat satu lewat generator di atas.";
    private static final List<String> EXAMPLES = List.of(
            "Aku capek banget minggu ini, mau yang menenangkan",
            "Lagi semangat! Mau tantangan seru yang bikin eksperimen warna",
            "Kangen suasana rumah masa kecil");

    private final ChallengeUseCase challengeUseCase;
    private final ChallengePresenter presenter;
    private final IUserRepository userRepository;
    private final AiStatus aiStatus;

    private final Grid<Challenge> grid = new Grid<>(Challenge.class, false);
    private final TextField searchField = new TextField("Cari challenge");
    private final ComboBox<SortOption> sortBox = new ComboBox<>("Urutkan");
    private final Paragraph statusLabel = new Paragraph();
    private final Div summaryBox = new Div();
    private final ProgressBar loadingBar = new ProgressBar();
    private final java.util.List<Button> generateButtons = new java.util.ArrayList<>();

    // roller
    private final TextField rollTheme = new TextField("Tema (opsional)");
    private final TextField rollDesc = new TextField("Perasaan / keinginan (opsional)");
    private final ComboBox<Medium> rollMedium = new ComboBox<>("Medium");
    private final ComboBox<Difficulty> rollDifficulty = new ComboBox<>("Kesulitan");
    private final Div rollerBox = new Div();
    private final Button rollButton = new Button("Challenge Baru", VaadinIcon.RANDOM.create());
    private final Button copyButton = new Button("Salin Challenge", VaadinIcon.COPY.create());
    private final Button saveRollButton = new Button("Simpan sebagai Challenge", VaadinIcon.DOWNLOAD.create());
    private GenerationResult rolled;
    private GeneratedPrompt current;
    private boolean lockSubject;
    private boolean lockMood;
    private boolean lockMedium;
    private boolean lockComposition;
    private boolean lockPalette;
    private boolean lockConstraint;

    // challenge harian
    private final TextField theme = new TextField("Tema (opsional)");
    private final ComboBox<Medium> medium = new ComboBox<>("Medium");
    private final ComboBox<Difficulty> difficulty = new ComboBox<>("Kesulitan");
    private final ComboBox<Integer> days = new ComboBox<>("Durasi");
    private final DatePicker start = new DatePicker("Mulai");

    // dari deskripsi
    private final TextArea description = new TextArea("Ceritakan perasaanmu atau challenge seperti apa yang kamu mau");
    private final ComboBox<Integer> descDays = new ComboBox<>("Durasi");
    private final ComboBox<Medium> descMedium = new ComboBox<>("Medium");
    private final ComboBox<Difficulty> descDifficulty = new ComboBox<>("Kesulitan");
    private final DatePicker descStart = new DatePicker("Mulai");

    public ChallengeView(ChallengeUseCase challengeUseCase, ChallengePresenter presenter,
                         IUserRepository userRepository, AiStatus aiStatus) {
        this.challengeUseCase = challengeUseCase;
        this.presenter = presenter;
        this.userRepository = userRepository;
        this.aiStatus = aiStatus;

        setWidthFull();
        addClassName("ac-page");
        setPadding(true);
        setSpacing(false);
        getStyle().set("background", "var(--ac-bg)");

        if (AuthSession.currentUser(userRepository).isEmpty()) {
            // MainLayout akan menampilkan form login.
            return;
        }

        H1 title = new H1("Tantangan Saya");
        title.addClassName("ac-title");
        Paragraph tagline = new Paragraph("Dapatkan ide gambar hari ini. Kunci bagian yang kamu suka, "
                + "putar ulang sisanya, atau ceritakan perasaanmu dan biarkan AI menyusun challenge-nya.");
        tagline.addClassName("ac-tagline");
        Component aiBadge = buildAiStatus();

        configureGrid();
        configureSearch();

        Div card = PageCard.wrap(title, tagline, aiBadge, buildGenerator(), summaryBox, buildToolbar(),
                statusLabel, grid);
        add(card);
        refreshAll();
    }

    private User requireUser() {
        return AuthSession.currentUser(userRepository).orElseThrow();
    }

    // -------------------------------------------------------------- generator

    private Component buildGenerator() {
        loadingBar.setIndeterminate(true);
        loadingBar.setVisible(false);
        loadingBar.setWidthFull();
        loadingBar.getElement().setAttribute("aria-label", "AI sedang bekerja");

        // Challenge Manual berada paling depan dan menjadi tab awal.
        Tab manualTab = new Tab("Challenge Manual");
        Tab rollTab = new Tab("Challenge Cepat");
        Tab seriesTab = new Tab("Challenge Harian");
        Tab describeTab = new Tab("Dari Deskripsi (AI)");
        Tabs tabs = new Tabs(manualTab, rollTab, seriesTab, describeTab);
        tabs.getElement().setAttribute("aria-label", "Cara membuat challenge");
        tabs.addClassName("ac-tabs");

        Div rollPanel = buildRollPanel();
        Div seriesPanel = buildSeriesPanel();
        Div describePanel = buildDescribePanel();
        Div manualPanel = buildManualPanel();
        rollPanel.setVisible(false);
        seriesPanel.setVisible(false);
        describePanel.setVisible(false);
        tabs.addSelectedChangeListener(event -> {
            Tab selected = event.getSelectedTab();
            rollPanel.setVisible(selected == rollTab);
            seriesPanel.setVisible(selected == seriesTab);
            describePanel.setVisible(selected == describeTab);
            manualPanel.setVisible(selected == manualTab);
        });

        Div box = new Div(tabs, manualPanel, rollPanel, seriesPanel, describePanel, loadingBar);
        box.addClassName("ac-generator");
        return box;
    }

    private void configureChoices(ComboBox<Medium> mediumBox, ComboBox<Difficulty> difficultyBox) {
        mediumBox.setItems(Medium.values());
        mediumBox.setItemLabelGenerator(Medium::label);
        mediumBox.setValue(Medium.ANY);
        mediumBox.setAllowCustomValue(false);
        difficultyBox.setItems(Difficulty.values());
        difficultyBox.setItemLabelGenerator(Difficulty::label);
        difficultyBox.setValue(Difficulty.MEDIUM);
        difficultyBox.setAllowCustomValue(false);
    }

    private static Div fields(Component... components) {
        for (Component component : components) {
            if (component instanceof HasSize sized) {
                sized.setWidth(null);
            }
        }
        Div layout = new Div(components);
        layout.addClassName("ac-fields");
        return layout;
    }

    /** Indikator status AI yang halus: titik warna + teks singkat; penjelasan lengkap di tooltip. */
    private Component buildAiStatus() {
        Span dot = new Span();
        dot.addClassName("ac-ai-dot");
        dot.getElement().setAttribute("aria-hidden", "true");
        Span text = new Span(aiStatus.enabled() ? "AI aktif · " + aiStatus.model() : "Mode template");
        Div status = new Div(dot, text);
        status.addClassName("ac-ai-status");
        if (aiStatus.enabled()) {
            status.addClassName("ac-ai-status-on");
            status.getElement().setAttribute("title", "Prompt disusun oleh AI (" + aiStatus.model() + ")");
        } else {
            status.getElement().setAttribute("title",
                    "AI belum dikonfigurasi, prompt disusun oleh generator template bawaan. "
                            + "Isi AI_API_KEY di file .env untuk mengaktifkan AI.");
        }
        return status;
    }

    private Button primaryButton(String label, VaadinIcon icon) {
        Button button = new Button(label, icon.create());
        button.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        button.getStyle().set("cursor", "pointer");
        return button;
    }

    // ----- tab 1: roller

    private Div buildRollPanel() {
        configureChoices(rollMedium, rollDifficulty);
        rollTheme.setMaxLength(80);
        rollTheme.setPlaceholder("mis. teh hutan");
        rollDesc.setMaxLength(300);
        rollDesc.setPlaceholder("mis. lagi capek, mau yang tenang");

        rollButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        rollButton.getStyle().set("cursor", "pointer");
        rollButton.addClickListener(event -> roll());
        copyButton.getStyle().set("cursor", "pointer");
        copyButton.addClickListener(event -> copyRoll());
        saveRollButton.getStyle().set("cursor", "pointer");
        saveRollButton.addClickListener(event -> saveRoll());

        Paragraph hint = new Paragraph("Kunci bagian yang kamu suka dengan ikon gembok, lalu tekan Challenge Baru: "
                + "hanya bagian yang tidak terkunci yang diganti.");
        hint.addClassName("ac-hint");

        HorizontalLayout actions = new HorizontalLayout(rollButton, copyButton, saveRollButton);
        actions.getStyle().set("flex-wrap", "wrap");

        renderRoller();
        Div panel = new Div(fields(rollTheme, rollDesc, rollMedium, rollDifficulty), hint, rollerBox, actions);
        panel.addClassName("ac-panel");
        generateButtons.add(rollButton);
        return panel;
    }

    private void renderRoller() {
        rollerBox.removeAll();
        rollerBox.addClassName("ac-roller");
        boolean has = current != null;
        copyButton.setEnabled(has);
        saveRollButton.setEnabled(has);
        if (!has) {
            Paragraph empty = new Paragraph("Tekan \"Challenge Baru\" untuk mendapat ide gambar pertamamu.");
            empty.addClassName("ac-hint");
            rollerBox.add(empty);
            return;
        }
        rollerBox.add(PromptFields.textRow("Subject", current.text(), true,
                PromptFields.lockButton("subject", lockSubject, () -> {
                    lockSubject = !lockSubject;
                    renderRoller();
                })));
        if (current.mood() != null) {
            rollerBox.add(PromptFields.textRow("Mood", current.mood(), false,
                    PromptFields.lockButton("mood", lockMood, () -> {
                        lockMood = !lockMood;
                        renderRoller();
                    })));
        }
        if (current.medium() != null) {
            rollerBox.add(PromptFields.textRow("Suggested medium", current.medium(), false,
                    PromptFields.lockButton("medium", lockMedium, () -> {
                        lockMedium = !lockMedium;
                        renderRoller();
                    })));
        }
        if (current.composition() != null) {
            rollerBox.add(PromptFields.textRow("Suggested composition", current.composition(), false,
                    PromptFields.lockButton("komposisi", lockComposition, () -> {
                        lockComposition = !lockComposition;
                        renderRoller();
                    })));
        }
        rollerBox.add(PromptFields.row("Color palette", PromptFields.swatches(current.palette()),
                PromptFields.lockButton("palet warna", lockPalette, () -> {
                    lockPalette = !lockPalette;
                    renderRoller();
                })));
        if (current.twist() != null) {
            rollerBox.add(PromptFields.textRow("Optional constraint", current.twist(), false,
                    PromptFields.lockButton("batasan", lockConstraint, () -> {
                        lockConstraint = !lockConstraint;
                        renderRoller();
                    })));
        }
    }

    private LockedFields currentLocks() {
        if (current == null) {
            return LockedFields.NONE;
        }
        return new LockedFields(
                lockSubject ? current.text() : null,
                lockMood ? current.mood() : null,
                lockMedium ? current.medium() : null,
                lockComposition ? current.composition() : null,
                lockPalette ? current.palette() : null,
                lockConstraint ? current.twist() : null);
    }

    private void roll() {
        String themeText = rollTheme.getValue();
        String descText = rollDesc.getValue();
        Medium mediumValue = rollMedium.getValue();
        Difficulty difficultyValue = rollDifficulty.getValue();
        LockedFields locks = currentLocks();
        setBusy(true);
        AsyncTasks.run(
                () -> challengeUseCase.roll(themeText, descText, mediumValue, difficultyValue, locks),
                result -> {
                    rolled = result;
                    current = result.prompts().get(0);
                    renderRoller();
                    warnIfFallback(result.source());
                },
                message -> Notifications.error(presenter.showValidationError(message)),
                () -> setBusy(false));
    }

    private void copyRoll() {
        if (current == null) {
            return;
        }
        UI.getCurrent().getPage().executeJs("navigator.clipboard.writeText($0)",
                presenter.copyText(current.text(), current.mood(), current.medium(), current.composition(),
                        current.palette(), current.twist()));
        Notifications.success("Challenge disalin");
    }

    private void saveRoll() {
        try {
            Challenge saved = challengeUseCase.saveRolled(requireUser().getId(), rollTheme.getValue(),
                    rollMedium.getValue(), rollDifficulty.getValue(), rolled, LocalDate.now());
            Notifications.success(presenter.showRollSaved() + ": " + saved.getTitle());
            refreshAll();
        } catch (ValidationException ex) {
            Notifications.error(presenter.showValidationError(ex.getMessage()));
        }
    }

    // ----- tab 2: challenge harian

    private Div buildSeriesPanel() {
        configureChoices(medium, difficulty);
        theme.setPlaceholder("mis. laut dalam");
        theme.setMaxLength(80);
        theme.setClearButtonVisible(true);
        days.setItems(7, 14, 21, 28, 31);
        days.setItemLabelGenerator(d -> d == 31 ? "1 bulan (31 hari)" : d + " hari");
        days.setValue(7);
        days.setAllowCustomValue(false);
        start.setValue(LocalDate.now());

        Button generate = primaryButton("Generate Challenge", VaadinIcon.MAGIC);
        generate.addClickListener(event -> {
            int userId = requireUser().getId();
            String themeText = theme.getValue();
            Medium mediumValue = medium.getValue();
            Difficulty difficultyValue = difficulty.getValue();
            String daysText = days.getValue() == null ? "" : String.valueOf(days.getValue());
            LocalDate startDate = start.getValue();
            startGeneration(() -> challengeUseCase.generate(
                    userId, themeText, mediumValue, difficultyValue, daysText, startDate));
        });
        generateButtons.add(generate);

        Paragraph hint = new Paragraph("Seperti Inktober atau Huevember: satu ide per hari, 7 sampai 31 hari.");
        hint.addClassName("ac-hint");
        Div panel = new Div(fields(theme, medium, difficulty, days, start), hint, generate);
        panel.addClassName("ac-panel");
        return panel;
    }

    // ----- tab 1: challenge manual (catatan prompt sendiri, palet opsional)

    private final TextField manualTitle = new TextField("Judul (opsional)");
    private final TextArea manualText = new TextArea("Challenge kamu");
    private final com.vaadin.flow.component.checkbox.Checkbox manualUsePalette =
            new com.vaadin.flow.component.checkbox.Checkbox("Pilih palet warna untuk challenge ini (opsional)");
    private final Div manualColors = new Div();
    private final java.util.List<com.vaadin.flow.component.html.Input> manualColorInputs = new java.util.ArrayList<>();
    private static final java.util.List<String> DEFAULT_MANUAL_COLORS = java.util.List.of("#A63A5F", "#FFB800", "#B4D7CD");

    private Div buildManualPanel() {
        manualTitle.setMaxLength(ChallengeUseCase.MAX_TITLE_LENGTH);
        manualTitle.setPlaceholder("mis. Rumah pohon saat senja");
        manualTitle.setClearButtonVisible(true);
        manualTitle.setWidthFull();
        manualText.setMaxLength(ChallengeUseCase.MAX_MANUAL_TEXT);
        manualText.setWidthFull();
        manualText.setMinHeight("7rem");
        manualText.setPlaceholder("Tulis ide gambarmu sendiri, mis. Rumah pohon di tepi danau saat senja");
        manualText.setValueChangeMode(ValueChangeMode.EAGER);
        manualText.setHelperText("Challenge ini akan masuk ke daftar tantanganmu sehingga bisa ditandai selesai.");

        manualColors.addClassName("ac-manual-colors");
        manualColors.setVisible(false);
        manualUsePalette.addValueChangeListener(event -> {
            manualColors.setVisible(event.getValue());
            if (event.getValue() && manualColorInputs.isEmpty()) {
                DEFAULT_MANUAL_COLORS.forEach(this::addManualColor);
            }
            renderManualColors();
        });

        Button save = primaryButton("Simpan Challenge", VaadinIcon.PENCIL);
        save.addClickListener(event -> saveManual());

        Paragraph hint = new Paragraph("Catat challenge dari mana saja, pilih warnanya bila mau, lalu tandai selesai "
                + "saat sudah digambar.");
        hint.addClassName("ac-hint");
        Div panel = new Div(manualTitle, manualText, manualUsePalette, manualColors, hint, save);
        panel.addClassName("ac-panel");
        return panel;
    }

    private void addManualColor(String hex) {
        com.vaadin.flow.component.html.Input input = new com.vaadin.flow.component.html.Input();
        input.setType("color");
        input.setValue(hex);
        input.addClassName("ac-color-input");
        input.getElement().setAttribute("aria-label", "Pilih warna " + (manualColorInputs.size() + 1));
        manualColorInputs.add(input);
    }

    private void renderManualColors() {
        manualColors.removeAll();
        Div row = new Div();
        row.addClassName("ac-color-row");
        for (int i = 0; i < manualColorInputs.size(); i++) {
            com.vaadin.flow.component.html.Input input = manualColorInputs.get(i);
            Button remove = new Button(VaadinIcon.CLOSE_SMALL.create(), event -> {
                manualColorInputs.remove(input);
                renderManualColors();
            });
            remove.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
            remove.getElement().setAttribute("aria-label", "Hapus warna " + (i + 1));
            Div cell = new Div(input, remove);
            cell.addClassName("ac-color-cell");
            row.add(cell);
        }
        manualColors.add(row);
        if (manualColorInputs.size() < ChallengeUseCase.MAX_MANUAL_COLORS) {
            Button add = new Button("Tambah warna", VaadinIcon.PLUS.create(), event -> {
                addManualColor("#8EA8C3");
                renderManualColors();
            });
            add.addThemeVariants(ButtonVariant.LUMO_SMALL);
            manualColors.add(add);
        }
    }

    private void saveManual() {
        java.util.List<org.delcom.ifs25030springbootartchallenge.domain.entity.PaletteColor> palette =
                new java.util.ArrayList<>();
        if (manualUsePalette.getValue()) {
            for (int i = 0; i < manualColorInputs.size(); i++) {
                String hex = manualColorInputs.get(i).getValue();
                org.delcom.ifs25030springbootartchallenge.domain.entity.PaletteColor.tryCreate(
                        "warna " + (i + 1), hex).ifPresent(palette::add);
            }
        }
        try {
            Challenge saved = challengeUseCase.createManual(requireUser().getId(), manualTitle.getValue(),
                    manualText.getValue(), palette, LocalDate.now());
            Notifications.success("Challenge manual disimpan: " + saved.getTitle());
            manualTitle.clear();
            manualText.clear();
            manualUsePalette.setValue(false);
            manualColorInputs.clear();
            refreshAll();
        } catch (ValidationException ex) {
            Notifications.error(presenter.showValidationError(ex.getMessage()));
        }
    }

    // ----- tab 3: dari deskripsi

    private Div buildDescribePanel() {
        configureChoices(descMedium, descDifficulty);
        description.setMaxLength(300);
        description.setWidthFull();
        description.setMinHeight("7rem");
        description.setPlaceholder("mis. Lagi capek, tapi tetap ingin menggambar yang menenangkan");
        descDays.setItems(1, 7, 14, 21, 28, 31);
        descDays.setItemLabelGenerator(d -> d == 1 ? "Satu challenge" : d == 31 ? "1 bulan (31 hari)" : d + " hari");
        descDays.setValue(7);
        descDays.setAllowCustomValue(false);
        descStart.setValue(LocalDate.now());

        Div examples = new Div();
        examples.addClassName("ac-examples");
        for (String example : EXAMPLES) {
            Button chip = new Button(example, event -> description.setValue(example));
            chip.addClassName("ac-example");
            chip.addThemeVariants(ButtonVariant.LUMO_SMALL);
            examples.add(chip);
        }

        Button generate = primaryButton("Ubah Jadi Challenge", VaadinIcon.MAGIC);
        generate.addClickListener(event -> {
            int userId = requireUser().getId();
            String text = description.getValue();
            Medium mediumValue = descMedium.getValue();
            Difficulty difficultyValue = descDifficulty.getValue();
            String daysText = descDays.getValue() == null ? "" : String.valueOf(descDays.getValue());
            LocalDate startDate = descStart.getValue();
            startGeneration(() -> challengeUseCase.generateFromDescription(
                    userId, text, mediumValue, difficultyValue, daysText, startDate));
        });
        generateButtons.add(generate);

        Paragraph hint = new Paragraph(aiStatus.enabled()
                ? "AI membaca ceritamu lalu menyusun mood, subject, palet, dan komposisi yang cocok."
                : "AI belum dikonfigurasi: aplikasi tetap membuat challenge dengan generator template "
                + "yang mengenali beberapa kata perasaan.");
        hint.addClassName("ac-hint");

        Div panel = new Div(description, examples, fields(descDays, descMedium, descDifficulty, descStart),
                hint, generate);
        panel.addClassName("ac-panel");
        return panel;
    }

    // ----- eksekusi bersama

    private void setBusy(boolean busy) {
        loadingBar.setVisible(busy);
        generateButtons.forEach(button -> button.setEnabled(!busy));
    }

    private void warnIfFallback(GenerationSource source) {
        if (aiStatus.enabled() && source == GenerationSource.TEMPLATE) {
            Notifications.info(presenter.showAiFallback());
        }
    }

    private void startGeneration(Callable<Challenge> task) {
        setBusy(true);
        AsyncTasks.run(
                task,
                challenge -> {
                    Notifications.success(presenter.showGenerateSuccess(challenge));
                    warnIfFallback(challenge.getSource());
                    refreshAll();
                },
                message -> Notifications.error(presenter.showValidationError(message)),
                () -> setBusy(false));
    }

    // ------------------------------------------------------------------ grid

    private void configureGrid() {
        grid.addColumn(Challenge::getId).setHeader("ID").setAutoWidth(true).setFlexGrow(0)
                .setSortable(true).setComparator(Challenge::getId);
        grid.addComponentColumn(challenge -> TitleDialogs.titleCell(challenge, challengeUseCase,
                        () -> requireUser().getId(), true, this::refreshAll))
                .setHeader("Judul").setFlexGrow(1).setWidth("260px")
                .setSortable(true)
                .setComparator(Comparator.comparing(Challenge::getTitle, String.CASE_INSENSITIVE_ORDER));
        grid.addColumn(challenge -> challenge.getDurationDays() + " hari").setHeader("Durasi")
                .setAutoWidth(true)
                .setSortable(true).setComparator(Comparator.comparingInt(Challenge::getDurationDays));
        grid.addColumn(presenter::formatProgress).setHeader("Progres").setAutoWidth(true)
                .setSortable(true).setComparator(Comparator.comparingInt(Challenge::progressPercent));
        grid.addColumn(challenge -> challenge.getSource().label()).setHeader("Sumber").setAutoWidth(true)
                .setSortable(true).setComparator(Comparator.comparing(Challenge::getSource));
        grid.addColumn(challenge -> presenter.formatCreatedAt(challenge.getCreatedAt()))
                .setHeader("Dibuat").setAutoWidth(true)
                .setSortable(true).setComparator(Comparator.comparing(Challenge::getCreatedAt));
        grid.addComponentColumn(this::actionCell).setHeader("Tindakan").setAutoWidth(true).setFlexGrow(0);
        grid.setWidthFull();
        grid.setAllRowsVisible(true);
        GridStyles.apply(grid);
    }

    private Component actionCell(Challenge challenge) {
        Button open = new Button("Buka", VaadinIcon.FOLDER_OPEN.create(),
                event -> UI.getCurrent().navigate(ChallengeDetailView.class, challenge.getId()));
        open.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        open.getStyle().set("cursor", "pointer");
        open.getElement().setAttribute("aria-label", "Buka challenge " + challenge.getTitle());

        Button delete = new Button("Hapus", VaadinIcon.TRASH.create(), event -> openDeleteDialog(challenge));
        delete.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ERROR);
        delete.getStyle().set("cursor", "pointer");
        delete.getElement().setAttribute("aria-label", "Hapus challenge " + challenge.getTitle());
        return new HorizontalLayout(open, delete);
    }

    private void configureSearch() {
        searchField.setPlaceholder("Cari judul atau tema");
        searchField.setClearButtonVisible(true);
        searchField.setValueChangeMode(ValueChangeMode.LAZY);
        searchField.addValueChangeListener(event -> reload());

        sortBox.setItems(SortOption.values());
        sortBox.setItemLabelGenerator(SortOption::label);
        sortBox.setPlaceholder("Terbaru");
        sortBox.addValueChangeListener(event -> reload());
    }

    private Component buildToolbar() {
        Button refresh = new Button("Muat Ulang", VaadinIcon.REFRESH.create(), event -> refreshAll());
        refresh.getStyle().set("cursor", "pointer");
        HorizontalLayout toolbar = new HorizontalLayout(searchField, sortBox, refresh);
        toolbar.setDefaultVerticalComponentAlignment(Alignment.END);
        toolbar.getStyle().set("flex-wrap", "wrap");
        return toolbar;
    }

    private void openDeleteDialog(Challenge challenge) {
        Paragraph message = new Paragraph("Yakin ingin menghapus challenge \"" + challenge.getTitle()
                + "\" (ID " + challenge.getId() + ")? Semua prompt di dalamnya ikut terhapus.");
        message.getStyle().set("margin", "0");

        Dialog dialog = new Dialog();
        ProgressBar bar = new ProgressBar();
        bar.setVisible(false);

        Button confirm = new Button("Hapus", VaadinIcon.TRASH.create());
        confirm.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        confirm.addClickListener(event -> {
            bar.setVisible(true);
            confirm.setEnabled(false);
            deleteChallenge(challenge);
            dialog.close();
        });
        Button cancel = new Button("Batal", VaadinIcon.CLOSE.create(), event -> dialog.close());
        AppDialogs.build(dialog, "Menghapus Challenge", AppDialogs.Tone.DANGER, bar, message, cancel, confirm);
        dialog.open();
    }

    private void deleteChallenge(Challenge challenge) {
        try {
            challengeUseCase.removeChallengeForUser(requireUser().getId(), challenge.getId());
            Notifications.success(presenter.showRemoveSuccess());
            refreshAll();
        } catch (EntityNotFoundException ex) {
            Notifications.error(presenter.showRemoveFailed(ex.getId()));
        }
    }

    // ---------------------------------------------------------------- reload

    private void refreshAll() {
        searchField.clear();
        sortBox.clear();
        reload();
    }

    private void reload() {
        int userId = requireUser().getId();
        String keyword = searchField.getValue();
        List<Challenge> items = challengeUseCase.findChallenges(userId, keyword, sortBox.getValue());
        grid.setItems(items);
        updateSummary(challengeUseCase.getSummary(userId));

        boolean searching = keyword != null && !keyword.isBlank();
        if (items.isEmpty()) {
            statusLabel.setText(searching ? "Challenge tidak ditemukan." : EMPTY_TEXT);
        } else {
            statusLabel.setText((searching ? "Hasil pencarian: \"" + keyword.trim() + "\"" : "Daftar Challenge")
                    + " (" + items.size() + ")");
        }
    }

    private void updateSummary(ChallengeUseCase.Summary summary) {
        summaryBox.removeAll();
        summaryBox.getStyle()
                .set("display", "flex")
                .set("flex-wrap", "wrap")
                .set("gap", "0.75rem");
        summaryBox.add(
                SummaryTile.of("Total challenge", String.valueOf(summary.totalChallenges())),
                SummaryTile.of("Total prompt", String.valueOf(summary.totalPrompts())),
                SummaryTile.of("Prompt selesai", String.valueOf(summary.donePrompts())),
                SummaryTile.of("Persen selesai", summary.percent() + "%"));
    }
}