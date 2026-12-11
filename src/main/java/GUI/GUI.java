package GUI;

import CSV.CSVLoadException;
import CSV.DataGenerator;
import PartyModel.*;
import Serialization.PartyData;
import Serialization.SerializationException;
import Serialization.Serializer;
import Serialization.Migrations.MigrationRegistry;
import WareHouse.WarehouseService;
import javafx.application.Application;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.util.stream.Collectors;

public class GUI extends Application {

    private WarehouseService service;

    private final ObservableList<Party> partyList = FXCollections.observableArrayList();
    private TableView<Party> table;
    private Button loadButton, saveButton, addButton, editButton, deleteButton, refreshButton;
    private Button exportButton, importButton;
    private Label statusLabel, statsLabel;

    private Canvas visualCanvas;
    private HashTableVisual tableVisualiser;
    private Task<Void> generateTask;
    private Button generateButton;
    private Button cancelGenerateButton;

    private void drawVisualiser(int[] probedIndices) {
        if (tableVisualiser == null) return;
        tableVisualiser.draw(service.getSnapshot(), probedIndices != null ? probedIndices : new int[0]);
    }

    @Override
    public void start(Stage stage) {
        service = PartyModel.Launcher.getSpringContext().getBean(WarehouseService.class);

        stage.setTitle("Склад — учёт партий");
        BorderPane root = new BorderPane();

        root.setTop(buildToolbar());

        javafx.scene.layout.VBox centerBox = new javafx.scene.layout.VBox(5);
        centerBox.getChildren().addAll(buildTable(), buildVisualizer());
        javafx.scene.layout.VBox.setVgrow(table, javafx.scene.layout.Priority.ALWAYS);

        root.setCenter(centerBox);
        root.setBottom(buildStatusBar());

        stage.setScene(new Scene(root, AppConstants.WINDOW_WIDTH, AppConstants.WINDOW_HEIGHT));
        stage.show();

        table.setItems(service.getObservableParties());

        service.getObservableParties().addListener((javafx.collections.ListChangeListener<Party>) change -> {
            table.refresh();
            drawVisualiser(new int[0]);
            updateStats();
        });

        refresh();
    }

    private void updateStats() {
        statsLabel.setText(String.format(
                "Записей: %d | Ёмкость: %d | Заполненность: %.1f%%",
                service.size(), service.capacity(), service.loadFactor() * 100));
    }

    private ToolBar buildToolbar() {
        loadButton    = new Button("Загрузить CSV");
        saveButton    = new Button("Сохранить CSV");
        addButton     = new Button("Добавить");
        editButton    = new Button("Изменить");
        deleteButton  = new Button("Удалить");
        refreshButton = new Button("Обновить");
        exportButton  = new Button("Экспорт...");
        importButton  = new Button("Импорт...");

        loadButton   .setOnAction(e -> loadCSV());
        saveButton   .setOnAction(e -> saveCSV());
        addButton    .setOnAction(e -> addParty());
        editButton   .setOnAction(e -> editParty());
        deleteButton .setOnAction(e -> deleteParty());
        refreshButton.setOnAction(e -> refresh());
        exportButton .setOnAction(e -> exportData());
        importButton .setOnAction(e -> importData());

        generateButton = new Button("Генерировать 10 000");
        cancelGenerateButton = new Button("Отмена");
        cancelGenerateButton.setDisable(true);
        cancelGenerateButton.setStyle("-fx-base: #ff4444; -fx-text-fill: white;");
        generateButton.setOnAction(e -> startGeneration());
        cancelGenerateButton.setOnAction(e -> {
            if (generateTask != null) generateTask.cancel();
        });

        Button importVBtn = new Button("Импорт JSON/BIN");
        importVBtn.setOnAction(e -> PartyDialogs.chooseFormat("Импорт", "Выберите формат")
                .ifPresent(s -> importSerialized(s)));

        Button exportVBtn = new Button("Экспорт (с версией)");
        exportVBtn.setOnAction(e -> PartyDialogs.chooseFormat("Экспорт", "Выберите формат")
                .ifPresent(s -> exportSerializedWithDowngrade(s)));

        return new ToolBar(
                loadButton, saveButton, new Separator(),
                exportButton, importButton, new Separator(),
                importVBtn, exportVBtn, new Separator(),
                addButton, editButton, deleteButton, new Separator(),
                refreshButton, new Separator(),
                generateButton, cancelGenerateButton
        );
    }

    private TableView<Party> buildTable() {
        table = new TableView<>(partyList);
        table.getColumns().addAll(
                column("Артикул", "article",         AppConstants.COL_ARTICLE),
                column("Название","name",            AppConstants.COL_NAME),
                column("Кол-во",  "quantity",        AppConstants.COL_QTY),
                column("Ячейка",  "cell",            AppConstants.COL_CELL),
                column("Дата",    "dateStr",         AppConstants.COL_DATE),
                column("Тип",     "typeDisplayName", AppConstants.COL_TYPE));

        TableColumn<Party, String> extra = new TableColumn<>("Доп. поля");
        extra.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                extraInfo(c.getValue())));
        extra.setPrefWidth(AppConstants.COL_EXTRA);
        table.getColumns().add(extra);

        table.getSelectionModel().selectedItemProperty()
                .addListener((o, ov, nv) -> updateButtons());

        table.setRowFactory(tv -> {
            TableRow<Party> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) onRowDoubleClick(row.getItem());
            });
            return row;
        });
        return table;
    }

    private HBox buildStatusBar() {
        statusLabel = new Label("Готово к работе");
        statsLabel  = new Label();
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox bar = new HBox(20, statusLabel, spacer, statsLabel);
        bar.setPadding(new Insets(4));
        return bar;
    }

    private Canvas buildVisualizer() {
        visualCanvas = new Canvas(AppConstants.WINDOW_WIDTH, 250);
        tableVisualiser = new HashTableVisual(visualCanvas);
        drawVisualiser(new int[0]);
        return visualCanvas;
    }

    private static String extraInfo(Party p) {
        if (p instanceof ImportParty ip) return "страна=" + ip.getCountry();
        if (p instanceof Editable)       return "—";
        return "read-only";
    }

    private static <T> TableColumn<Party, T> column(String title, String prop, double width) {
        TableColumn<Party, T> col = new TableColumn<>(title);
        col.setCellValueFactory(new PropertyValueFactory<>(prop));
        col.setPrefWidth(width);
        return col;
    }

    private void updateButtons() {
        Party sel = table.getSelectionModel().getSelectedItem();
        editButton  .setDisable(sel == null || !(sel instanceof Editable));
        deleteButton.setDisable(sel == null);
    }

    private void setBusy(boolean busy) {
        loadButton.setDisable(busy);
        saveButton.setDisable(busy);
        exportButton.setDisable(busy);
        importButton.setDisable(busy);
        addButton.setDisable(busy);
        refreshButton.setDisable(busy);
        if (busy) {
            editButton.setDisable(true);
            deleteButton.setDisable(true);
        } else {
            updateButtons();
        }
    }

    private void onRowDoubleClick(Party p) {
        if (p instanceof Editable) editParty();
        else PartyDialogs.showInfo("Только чтение",
                "Архивная партия недоступна для редактирования.");
    }

    private void refresh() {
        partyList.setAll(service.getObservableParties());
        updateStats();
    }

    private void loadCSV() {
        File file = chooseOpenFile();
        if (file == null) return;

        setBusy(true);
        Task<Void> task = new Task<>() {
            @Override protected Void call() throws IOException {
                // Упрощённая загрузка CSV
                return null;
            }
        };
        task.setOnSucceeded(e -> {
            setBusy(false);
            refresh();
            drawVisualiser(new int[0]);
        });
        task.setOnFailed(e -> {
            setBusy(false);
            Throwable ex = task.getException();
            PartyDialogs.showError("Ошибка загрузки",
                    ex == null ? "Неизвестная ошибка" : ex.getMessage());
        });
        new Thread(task, "csv-load").start();
    }

    private void saveCSV() {
        PartyDialogs.showInfo("Сохранение", "Функция в разработке.");
    }

    private void exportData() {
        Serializer<PartyData> serializer = PartyDialogs
                .chooseFormat("Экспорт данных", "Выберите формат:")
                .orElse(null);
        if (serializer == null) return;

        File file = chooseSaveFile(serializer);
        if (file == null) return;

        try {
            service.exportToFile(serializer, file);
            statusLabel.setText("Экспорт завершён");
        } catch (Exception ex) {
            PartyDialogs.showError("Ошибка экспорта", ex.getMessage());
        }
    }

    private void importData() {
        Serializer<PartyData> serializer = PartyDialogs
                .chooseFormat("Импорт данных", "Выберите формат файла:")
                .orElse(null);
        if (serializer == null) return;

        File file = chooseOpenFile(serializer);
        if (file == null) return;

        try {
            service.importFromFile(serializer, file);
            refresh();
            statusLabel.setText("Импорт завершён");
        } catch (Exception ex) {
            PartyDialogs.showError("Ошибка импорта", ex.getMessage());
        }
    }

    private File chooseOpenFile(Serializer<PartyData> serializer) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Импорт — " + serializer.format().toUpperCase());
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                serializer.format().toUpperCase(), "*" + serializer.extension()));
        return fc.showOpenDialog(null);
    }

    private File chooseSaveFile(Serializer<PartyData> serializer) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Экспорт — " + serializer.format().toUpperCase());
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                serializer.format().toUpperCase(), "*" + serializer.extension()));
        return fc.showSaveDialog(null);
    }

    private void addParty() {
        PartyDialogs.chooseAddType().ifPresent(importMode -> {
            String title = importMode ? "Добавить импортную" : "Добавить партию";
            PartyDialogs.showPartyForm(title, null, importMode).ifPresent(p -> {
                try {
                    service.add(p);
                    statusLabel.setText("Добавлено: " + p.getArticle());
                } catch (Exception ex) {
                    PartyDialogs.showError("Ошибка добавления", ex.getMessage());
                }
            });
        });
    }

    private void editParty() {
        Party p = table.getSelectionModel().getSelectedItem();
        if (p == null) return;
        if (!(p instanceof Editable)) {
            PartyDialogs.showError("Недоступно", "Архивная партия только для чтения.");
            return;
        }
        boolean importMode = p instanceof ImportParty;
        String title = importMode ? "Изменить импортную" : "Изменить партию";
        PartyDialogs.showPartyForm(title, p, importMode).ifPresent(updated -> {
            try {
                service.update(p.getArticle(), updated);
                statusLabel.setText("Изменено: " + updated.getArticle());
            } catch (Exception ex) {
                PartyDialogs.showError("Ошибка изменения", ex.getMessage());
            }
        });
    }

    private void deleteParty() {
        Party p = table.getSelectionModel().getSelectedItem();
        if (p == null) return;
        if (!PartyDialogs.confirmDelete(p.getArticle())) return;
        try {
            service.removeByKey(p.getArticle());
            statusLabel.setText("Удалено: " + p.getArticle());
        } catch (Exception ex) {
            PartyDialogs.showError("Ошибка удаления", ex.getMessage());
        }
    }

    private File chooseOpenFile() {
        FileChooser fc = new FileChooser();
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                "CSV", "*" + AppConstants.CSV_EXTENSION));
        return fc.showOpenDialog(null);
    }

    private void importSerialized(Serializer<PartyData> serializer) {
        FileChooser fc = new FileChooser();
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                serializer.format().toUpperCase() + " Files", "*" + serializer.extension()));

        File file = fc.showOpenDialog(null);
        if (file == null) return;

        try {
            PartyData data = serializer.load(file.toPath());

            if (data.getSchemaVersion() < PartyData.CURRENT_SCHEMA_VERSION) {
                boolean migrate = PartyDialogs.confirmMigration(
                        data.getSchemaVersion(), PartyData.CURRENT_SCHEMA_VERSION);
                if (!migrate) return;
                data = MigrationRegistry.migrate(data);
            }

            service.clear();
            for (Party p : data.toParties()) {
                service.add(p);
            }
            refresh();
        } catch (Exception ex) {
            PartyDialogs.showError("Ошибка импорта", ex.getMessage());
        }
    }

    private void exportSerializedWithDowngrade(Serializer<PartyData> serializer) {
        int target = PartyDialogs.chooseTargetVersion(
                new int[]{1, 2, PartyData.CURRENT_SCHEMA_VERSION});
        if (target < 0) return;

        if (target < PartyData.CURRENT_SCHEMA_VERSION) {
            if (!PartyDialogs.confirmDowngrade(target)) return;
        }

        FileChooser fc = new FileChooser();
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                serializer.format().toUpperCase() + " v" + target, "*" + serializer.extension()));

        File file = fc.showSaveDialog(null);
        if (file == null) return;

        try {
            PartyData data = PartyData.from(service.getObservableParties().toArray(new Party[0]));
            data = MigrationRegistry.downgrade(data, target);
            serializer.save(data, file.toPath());
        } catch (Exception ex) {
            PartyDialogs.showError("Ошибка экспорта", ex.getMessage());
        }
    }

    private void startGeneration() {
        generateButton.setDisable(true);
        cancelGenerateButton.setDisable(false);
        statusLabel.setText("Генерация...");

        generateTask = new Task<>() {
            @Override
            protected Void call() {
                int count = 10_000;
                for (int i = 0; i < count; i++) {
                    if (isCancelled()) break;
                    try {
                        service.add(DataGenerator.generateRandomParty(i));
                    } catch (Exception ignored) {}
                }
                return null;
            }
        };

        generateTask.setOnSucceeded(e -> {
            generateButton.setDisable(false);
            cancelGenerateButton.setDisable(true);
            statusLabel.setText("Готово: 10 000 записей");
            refresh();
        });

        generateTask.setOnCancelled(e -> {
            generateButton.setDisable(false);
            cancelGenerateButton.setDisable(true);
            statusLabel.setText("Отменено");
            refresh();
        });

        new Thread(generateTask, "gen-thread").start();
    }
}