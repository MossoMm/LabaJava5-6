package client;
import client.ApiClient;
import client.ApiException;
import dto.PartyDto;
import dto.SnapshotDto;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.List;


public class ClientGUI {
    private final ApiClient apiClient;
    private final Stage stage;

    private final ObservableList<PartyDto> partyList = FXCollections.observableArrayList();
    private TableView<PartyDto> table;
    private Canvas visualCanvas;
    private HashTableVisualizer visualizer;
    private Button addButton, editButton, deleteButton, refreshButton;
    private Button exportButton, importButton;
    private Label statusLabel;

    public ClientGUI(ApiClient apiClient, Stage stage) {
        this.apiClient = apiClient;
        this.stage = stage;
    }

    public void start() {
        stage.setTitle("Склад — REST-клиент");
        BorderPane root = new BorderPane();

        root.setTop(buildToolbar());

        VBox centerBox = new VBox(5);
        centerBox.getChildren().addAll(buildTable(), buildVisualizer());
        VBox.setVgrow(table, Priority.ALWAYS);
        root.setCenter(centerBox);

        root.setBottom(buildStatusBar());

        stage.setScene(new Scene(root, 1100, 700));
        stage.show();

        refresh();
    }

    private ToolBar buildToolbar() {
        addButton = new Button("Добавить");
        editButton = new Button("Изменить");
        deleteButton = new Button("Удалить");
        refreshButton = new Button("Обновить");
        exportButton = new Button("Экспорт");
        importButton = new Button("Импорт");

        addButton.setOnAction(e -> addParty());
        editButton.setOnAction(e -> editParty());
        deleteButton.setOnAction(e -> deleteParty());
        refreshButton.setOnAction(e -> refresh());
        exportButton.setOnAction(e -> exportData());
        importButton.setOnAction(e -> importData());

        return new ToolBar(addButton, editButton, deleteButton, new Separator(),
                refreshButton, new Separator(), exportButton, importButton);
    }

    private TableView<PartyDto> buildTable() {
        table = new TableView<>(partyList);
        table.getColumns().addAll(
                column("Артикул", "article", 120),
                column("Название", "name", 200),
                column("Кол-во", "quantity", 80),
                column("Ячейка", "cell", 80),
                column("Дата", "date", 100),
                column("Тип", "type", 100)
        );

        TableColumn<PartyDto, String> extra = new TableColumn<>("Доп. поля");
        extra.setCellValueFactory(c -> {
            PartyDto p = c.getValue();
            String info = "IMPORT".equals(p.type()) && p.country() != null
                    ? "страна=" + p.country() : "—";
            return new javafx.beans.property.SimpleStringProperty(info);
        });
        extra.setPrefWidth(150);
        table.getColumns().add(extra);

        return table;
    }

    private Canvas buildVisualizer() {
        visualCanvas = new Canvas(1100, 250);
        visualizer = new HashTableVisualizer(visualCanvas);
        return visualCanvas;
    }

    private HBox buildStatusBar() {
        statusLabel = new Label("Готово к работе");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox bar = new HBox(20, statusLabel, spacer);
        bar.setPadding(new Insets(4));
        return bar;
    }

    private static <T> TableColumn<PartyDto, T> column(String title, String prop, double width) {
        TableColumn<PartyDto, T> col = new TableColumn<>(title);
        col.setCellValueFactory(new PropertyValueFactory<>(prop));
        col.setPrefWidth(width);
        return col;
    }

    private void refresh() {
        statusLabel.setText("Загрузка данных с сервера...");
        Task<List<PartyDto>> task = new Task<>() {
            @Override
            protected List<PartyDto> call() throws Exception {
                return apiClient.findAll();
            }
        };

        task.setOnSucceeded(e -> {
            partyList.setAll(task.getValue());
            statusLabel.setText("Загружено: " + task.getValue().size() + " записей");
            refreshVisualizer();
        });

        task.setOnFailed(e -> handleApiException(task.getException()));
        new Thread(task, "refresh-thread").start();
    }

    private void refreshVisualizer() {
        Task<SnapshotDto> task = new Task<>() {
            @Override
            protected SnapshotDto call() throws Exception {
                return apiClient.getSnapshot();
            }
        };

        task.setOnSucceeded(e -> {
            Platform.runLater(() -> visualizer.draw(task.getValue()));
        });

        task.setOnFailed(e -> {
            // Визуализация не критична, просто логируем
            System.err.println("Не удалось загрузить снимок: " + task.getException().getMessage());
        });

        new Thread(task, "visualizer-thread").start();
    }

    private void addParty() {
        PartyDto dto = showPartyForm("Добавить партию", null);
        if (dto == null) return;

        statusLabel.setText("Создание на сервере...");
        Task<PartyDto> task = new Task<>() {
            @Override
            protected PartyDto call() throws Exception {
                return apiClient.create(dto);
            }
        };

        task.setOnSucceeded(e -> {
            statusLabel.setText("Создано: " + task.getValue().article());
            refresh();
        });

        task.setOnFailed(e -> handleApiException(task.getException()));
        new Thread(task, "add-thread").start();
    }

    private void editParty() {
        PartyDto selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Ошибка", "Выберите партию для редактирования");
            return;
        }

        PartyDto dto = showPartyForm("Изменить партию", selected);
        if (dto == null) return;

        statusLabel.setText("Обновление на сервере...");
        Task<PartyDto> task = new Task<>() {
            @Override
            protected PartyDto call() throws Exception {
                return apiClient.update(selected.article(), dto);
            }
        };

        task.setOnSucceeded(e -> {
            statusLabel.setText("Обновлено: " + task.getValue().article());
            refresh();
        });

        task.setOnFailed(e -> handleApiException(task.getException()));
        new Thread(task, "edit-thread").start();
    }

    private void deleteParty() {
        PartyDto selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Ошибка", "Выберите партию для удаления");
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "Удалить партию " + selected.article() + " с сервера?",
                ButtonType.YES, ButtonType.NO);
        if (alert.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) return;

        statusLabel.setText("Удаление на сервере...");
        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                apiClient.delete(selected.article());
                return null;
            }
        };

        task.setOnSucceeded(e -> {
            statusLabel.setText("Удалено: " + selected.article());
            refresh();
        });

        task.setOnFailed(e -> handleApiException(task.getException()));
        new Thread(task, "delete-thread").start();
    }

    private void exportData() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Экспорт с сервера");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON", "*.json"));
        File file = fc.showSaveDialog(stage);
        if (file == null) return;

        statusLabel.setText("Экспорт с сервера...");
        Task<byte[]> task = new Task<>() {
            @Override
            protected byte[] call() throws Exception {
                return apiClient.export("json");
            }
        };

        task.setOnSucceeded(e -> {
            try {
                Files.write(file.toPath(), task.getValue());
                statusLabel.setText("Экспортировано в " + file.getName());
            } catch (IOException ex) {
                showError("Ошибка сохранения", ex.getMessage());
            }
        });

        task.setOnFailed(e -> handleApiException(task.getException()));
        new Thread(task, "export-thread").start();
    }

    private void importData() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Импорт на сервер");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON", "*.json"));
        File file = fc.showOpenDialog(stage);
        if (file == null) return;

        statusLabel.setText("Импорт на сервер...");
        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                byte[] data = Files.readAllBytes(file.toPath());
                apiClient.importData("json", data);
                return null;
            }
        };

        task.setOnSucceeded(e -> {
            statusLabel.setText("Импортировано из " + file.getName());
            refresh();
        });

        task.setOnFailed(e -> handleApiException(task.getException()));
        new Thread(task, "import-thread").start();
    }

    private PartyDto showPartyForm(String title, PartyDto existing) {
        Dialog<PartyDto> dialog = new Dialog<>();
        dialog.setTitle(title);

        TextField articleField = new TextField(existing != null ? existing.article() : "");
        TextField nameField = new TextField(existing != null ? existing.name() : "");
        TextField quantityField = new TextField(existing != null ? String.valueOf(existing.quantity()) : "0");
        TextField cellField = new TextField(existing != null ? existing.cell() : "");
        DatePicker datePicker = new DatePicker(existing != null ? existing.date() : LocalDate.now());

        ComboBox<String> typeBox = new ComboBox<>();
        typeBox.getItems().addAll("REGULAR", "IMPORT", "ARCHIVE");
        typeBox.setValue(existing != null ? existing.type() : "REGULAR");

        TextField countryField = new TextField(existing != null && existing.country() != null ? existing.country() : "");
        TextField customsField = new TextField(existing != null && existing.customsCode() != null ? existing.customsCode() : "");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.add(new Label("Артикул:"), 0, 0);
        grid.add(articleField, 1, 0);
        grid.add(new Label("Название:"), 0, 1);
        grid.add(nameField, 1, 1);
        grid.add(new Label("Кол-во:"), 0, 2);
        grid.add(quantityField, 1, 2);
        grid.add(new Label("Ячейка:"), 0, 3);
        grid.add(cellField, 1, 3);
        grid.add(new Label("Дата:"), 0, 4);
        grid.add(datePicker, 1, 4);
        grid.add(new Label("Тип:"), 0, 5);
        grid.add(typeBox, 1, 5);
        grid.add(new Label("Страна:"), 0, 6);
        grid.add(countryField, 1, 6);
        grid.add(new Label("Тамож. код:"), 0, 7);
        grid.add(customsField, 1, 7);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.setResultConverter(button -> {
            if (button == ButtonType.OK) {
                return new PartyDto(
                        articleField.getText(),
                        nameField.getText(),
                        Integer.parseInt(quantityField.getText()),
                        cellField.getText(),
                        datePicker.getValue(),
                        typeBox.getValue(),
                        countryField.getText().isEmpty() ? null : countryField.getText(),
                        customsField.getText().isEmpty() ? null : customsField.getText()
                );
            }
            return null;
        });

        return dialog.showAndWait().orElse(null);
    }

    private void handleApiException(Throwable throwable) {
        Platform.runLater(() -> {
            String message;
            if (throwable instanceof ApiException apiEx) {
                message = apiEx.getUserFriendlyMessage();
                statusLabel.setText("Ошибка: " + apiEx.getErrorType().getDescription());
            } else {
                message = "Неизвестная ошибка: " + throwable.getMessage();
                statusLabel.setText("Ошибка");
            }
            showError("Ошибка операции", message);
        });
    }

    private void showError(String title, String message) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
            alert.setTitle(title);
            alert.showAndWait();
        });
    }
}