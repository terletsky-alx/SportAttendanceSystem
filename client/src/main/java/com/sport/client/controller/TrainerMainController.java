package com.sport.client.controller;

import com.sport.client.network.ClientConnection;
import com.sport.client.util.AlertUtil;
import com.sport.client.util.SessionContext;
import com.sport.client.view.Navigator;
import com.sport.common.model.*;
import com.sport.common.protocol.Command;
import com.sport.common.protocol.Request;
import com.sport.common.protocol.Response;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;

public class TrainerMainController implements Initializable {

    @FXML private Label welcomeLabel;
    @FXML private StackPane contentPane;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        User u = SessionContext.getInstance().getCurrentUser();
        if (u != null) welcomeLabel.setText("Добро пожаловать, " + u.getFullName());
        showProfile();
    }

    // ============ Профиль ============
    @FXML
    private void showProfile() {
        User u = SessionContext.getInstance().getCurrentUser();
        VBox card = card();
        card.getChildren().addAll(
                title("Мой профиль"),
                row("Логин:", u.getUsername()),
                row("Полное имя:", u.getFullName()),
                row("Email:", u.getEmail()),
                row("Телефон:", u.getPhone() == null ? "—" : u.getPhone()),
                row("Роль:", u.getRole().name()),
                row("Зарегистрирован:", u.getCreatedAt() == null ? "—" : u.getCreatedAt().toString())
        );
        setContent(card);
    }

    // ============ Отметка посещаемости ============
    @FXML
    private void showAttendance() {
        VBox root = new VBox(14);
        root.getChildren().add(title("Отметка посещаемости"));

        HBox topRow = new HBox(12);
        topRow.setAlignment(Pos.CENTER_LEFT);
        Label groupLabel = new Label("Группа:");
        ComboBox<SportGroup> groupCombo = new ComboBox<>();
        groupCombo.setPrefWidth(280);
        Button startBtn = new Button("► Начать занятие");
        startBtn.getStyleClass().add("success-button");
        Label sessionInfo = new Label("");
        sessionInfo.setStyle("-fx-text-fill: -muted;");
        topRow.getChildren().addAll(groupLabel, groupCombo, startBtn, sessionInfo);
        root.getChildren().add(topRow);

        Label listTitle = new Label("Список группы");
        listTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        root.getChildren().add(listTitle);

        TableView<AttendanceRow> table = new TableView<>();
        TableColumn<AttendanceRow, String> nameCol = new TableColumn<>("Спортсмен");
        nameCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().user.getFullName()));
        nameCol.setPrefWidth(360);
        TableColumn<AttendanceRow, AttendanceStatus> statusCol = new TableColumn<>("Статус");
        statusCol.setCellValueFactory(d -> d.getValue().statusProperty);
        statusCol.setCellFactory(col -> new TableCell<>() {
            private final ComboBox<AttendanceStatus> combo = new ComboBox<>(
                    FXCollections.observableArrayList(AttendanceStatus.values()));
            {
                combo.setMaxWidth(Double.MAX_VALUE);
                combo.setConverter(new javafx.util.StringConverter<>() {
                    @Override public String toString(AttendanceStatus s) { return s == null ? "" : s.getDisplayName(); }
                    @Override public AttendanceStatus fromString(String s) { return null; }
                });
                combo.valueProperty().addListener((obs, o, n) -> {
                    int idx = getIndex();
                    if (idx >= 0 && idx < getTableView().getItems().size()) {
                        getTableView().getItems().get(idx).statusProperty.set(n);
                    }
                });
            }
            @Override protected void updateItem(AttendanceStatus item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) { setGraphic(null); }
                else { combo.setValue(item); setGraphic(combo); }
            }
        });
        statusCol.setPrefWidth(220);
        table.getColumns().addAll(nameCol, statusCol);
        VBox.setVgrow(table, Priority.ALWAYS);
        root.getChildren().add(table);

        HBox bottom = new HBox(12);
        bottom.setAlignment(Pos.CENTER_LEFT);
        Button presentAll = new Button("Все присутствуют");
        presentAll.getStyleClass().add("secondary-button");
        Label countLabel = new Label("");
        Button saveBtn = new Button("Сохранить");
        saveBtn.getStyleClass().add("success-button");
        saveBtn.setDisable(true);
        bottom.getChildren().addAll(presentAll, new Pane() {{ HBox.setHgrow(this, Priority.ALWAYS); }}, countLabel, saveBtn);
        root.getChildren().add(bottom);

        // Загрузка групп
        try {
            Response resp = ClientConnection.getInstance().send(new Request(Command.GET_GROUPS_BY_TRAINER));
            if (resp.isOk()) {
                List<SportGroup> list = resp.getDataAs();
                groupCombo.setItems(FXCollections.observableArrayList(list));
                groupCombo.setConverter(new javafx.util.StringConverter<>() {
                    @Override public String toString(SportGroup g) { return g == null ? "" : g.getGroupName() + " (" + g.getSportType() + ")"; }
                    @Override public SportGroup fromString(String s) { return null; }
                });
            }
        } catch (IOException e) {
            AlertUtil.error("Ошибка", e.getMessage());
        }

        final Session[] currentSession = {null};

        startBtn.setOnAction(ev -> {
            SportGroup g = groupCombo.getValue();
            if (g == null) { AlertUtil.warning("Внимание", "Выберите группу"); return; }
            // получить состав группы и создать занятие
            try {
                // создать занятие
                Session s = new Session();
                s.setGroupId(g.getGroupId());
                s.setTrainerId(SessionContext.getInstance().getCurrentUser().getUserId());
                s.setSessionDate(LocalDate.now());
                s.setStartTime(java.time.LocalTime.now().withSecond(0).withNano(0));
                s.setDurationMinutes(90);
                Response r1 = ClientConnection.getInstance().send(
                        new Request(Command.START_SESSION).param("session", s));
                if (!r1.isOk()) { AlertUtil.error("Ошибка", r1.getMessage()); return; }
                currentSession[0] = r1.getDataAs();
                sessionInfo.setText("Занятие №" + currentSession[0].getSessionId());

                // получить состав
                Response r2 = ClientConnection.getInstance().send(
                        new Request(Command.GET_GROUP_MEMBERS).param("groupId", g.getGroupId()));
                if (!r2.isOk()) { AlertUtil.error("Ошибка", r2.getMessage()); return; }
                List<User> members = r2.getDataAs();
                ObservableList<AttendanceRow> rows = FXCollections.observableArrayList();
                for (User m : members) rows.add(new AttendanceRow(m, AttendanceStatus.PRESENT));
                table.setItems(rows);
                countLabel.setText("Загружено: " + rows.size() + " спортсменов");
                saveBtn.setDisable(false);
            } catch (IOException ex) {
                AlertUtil.error("Ошибка", ex.getMessage());
            }
        });

        presentAll.setOnAction(ev -> table.getItems().forEach(r -> r.statusProperty.set(AttendanceStatus.PRESENT)));

        saveBtn.setOnAction(ev -> {
            if (currentSession[0] == null) return;
            List<Attendance> records = new ArrayList<>();
            for (AttendanceRow r : table.getItems()) {
                if (r.statusProperty.get() == null) {
                    AlertUtil.warning("Внимание", "Не у всех проставлен статус");
                    return;
                }
                records.add(new Attendance(currentSession[0].getSessionId(), r.user.getUserId(), r.statusProperty.get()));
            }
            try {
                Response r = ClientConnection.getInstance().send(
                        new Request(Command.SAVE_ATTENDANCE)
                                .param("sessionId", currentSession[0].getSessionId())
                                .param("records", new ArrayList<>(records))
                                .param("intensity", LoadIntensity.MEDIUM));
                if (r.isOk()) {
                    AlertUtil.info("Готово", "Посещаемость сохранена");
                    table.getItems().clear();
                    saveBtn.setDisable(true);
                    currentSession[0] = null;
                    sessionInfo.setText("");
                } else {
                    AlertUtil.error("Ошибка", r.getMessage());
                }
            } catch (IOException ex) {
                AlertUtil.error("Ошибка", ex.getMessage());
            }
        });

        setContent(wrapCard(root));
    }

    // ============ Статистика ============
    @SuppressWarnings("unchecked")
    @FXML
    private void showStatistics() {
        VBox root = new VBox(14);
        root.getChildren().add(title("Статистика нагрузок"));

        HBox controls = new HBox(12);
        controls.setAlignment(Pos.CENTER_LEFT);
        ComboBox<SportGroup> groupCombo = new ComboBox<>();
        groupCombo.setPrefWidth(280);
        DatePicker fromPicker = new DatePicker(LocalDate.now().minusMonths(1));
        DatePicker toPicker = new DatePicker(LocalDate.now());
        Button refreshBtn = new Button("Обновить");
        refreshBtn.getStyleClass().add("primary-button");
        controls.getChildren().addAll(new Label("Группа:"), groupCombo,
                new Label("С:"), fromPicker, new Label("По:"), toPicker, refreshBtn);
        root.getChildren().add(controls);

        HBox cards = new HBox(14);
        Label rateValue = statValue("0%");
        Label trainerHoursValue = statValue("0 ч");
        Label totalAthletesValue = statValue("0");
        cards.getChildren().addAll(
                statCard(rateValue, "Посещаемость группы"),
                statCard(trainerHoursValue, "Часы нагрузки тренера"),
                statCard(totalAthletesValue, "Спортсменов в группе")
        );
        root.getChildren().add(cards);

        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel("Часы");
        BarChart<String, Number> chart = new BarChart<>(xAxis, yAxis);
        chart.setTitle("Часы нагрузки по спортсменам");
        chart.setLegendVisible(false);
        chart.setPrefHeight(360);
        root.getChildren().add(chart);

        try {
            Response resp = ClientConnection.getInstance().send(new Request(Command.GET_GROUPS_BY_TRAINER));
            if (resp.isOk()) {
                List<SportGroup> list = resp.getDataAs();
                groupCombo.setItems(FXCollections.observableArrayList(list));
                groupCombo.setConverter(new javafx.util.StringConverter<>() {
                    @Override public String toString(SportGroup g) { return g == null ? "" : g.getGroupName(); }
                    @Override public SportGroup fromString(String s) { return null; }
                });
                if (!list.isEmpty()) groupCombo.getSelectionModel().selectFirst();
            }
        } catch (IOException e) {
            AlertUtil.error("Ошибка", e.getMessage());
        }

        Runnable refresh = () -> {
            SportGroup g = groupCombo.getValue();
            if (g == null) return;
            try {
                Response r = ClientConnection.getInstance().send(
                        new Request(Command.GET_STATISTICS_BY_GROUP)
                                .param("groupId", g.getGroupId())
                                .param("from", fromPicker.getValue())
                                .param("to", toPicker.getValue()));
                if (!r.isOk()) { AlertUtil.error("Ошибка", r.getMessage()); return; }
                Map<String, Object> stats = r.getDataAs();
                double rate = ((Number) stats.getOrDefault("attendanceRate", 0)).doubleValue();
                double trainerH = ((Number) stats.getOrDefault("trainerHours", 0)).doubleValue();
                rateValue.setText(String.format("%.1f%%", rate));
                trainerHoursValue.setText(String.format("%.1f ч", trainerH));

                Map<String, Double> ah = (Map<String, Double>) stats.getOrDefault("athleteHours", Map.of());
                totalAthletesValue.setText(String.valueOf(ah.size()));

                XYChart.Series<String, Number> series = new XYChart.Series<>();
                ah.forEach((name, hrs) -> series.getData().add(new XYChart.Data<>(name, hrs)));
                chart.getData().setAll(series);
            } catch (IOException ex) {
                AlertUtil.error("Ошибка", ex.getMessage());
            }
        };
        refreshBtn.setOnAction(ev -> refresh.run());
        groupCombo.valueProperty().addListener((obs, o, n) -> refresh.run());
        if (groupCombo.getValue() != null) refresh.run();

        setContent(wrapCard(root));
    }

    // ============ Расписание ============
    @FXML
    private void showSchedule() {
        VBox root = new VBox(14);
        root.getChildren().add(title("Моё расписание"));

        TableView<Schedule> table = new TableView<>();
        table.getColumns().setAll(
                col("День", s -> s.getDayName()),
                col("Время", s -> s.getStartTime().toString()),
                col("Длительность", s -> s.getDurationMinutes() + " мин"),
                col("Группа", Schedule::getGroupName),
                col("Место", Schedule::getLocation)
        );
        try {
            Response resp = ClientConnection.getInstance().send(new Request(Command.GET_SCHEDULE_BY_TRAINER));
            if (resp.isOk()) {
                List<Schedule> list = resp.getDataAs();
                table.setItems(FXCollections.observableArrayList(list));
            }
        } catch (IOException e) { AlertUtil.error("Ошибка", e.getMessage()); }
        VBox.setVgrow(table, Priority.ALWAYS);
        root.getChildren().add(table);
        setContent(wrapCard(root));
    }

    // ============ Группы ============
    @FXML
    private void showGroups() {
        VBox root = new VBox(14);
        root.getChildren().add(title("Мои группы"));
        TableView<SportGroup> table = new TableView<>();
        table.getColumns().setAll(
                col("Название", SportGroup::getGroupName),
                col("Вид спорта", SportGroup::getSportType),
                col("Спортсменов", g -> g.getCurrentMembersCount() + " / " + g.getMaxMembers()),
                col("Цена", g -> g.getPrice() + " руб/мес")
        );
        try {
            Response resp = ClientConnection.getInstance().send(new Request(Command.GET_GROUPS_BY_TRAINER));
            if (resp.isOk()) table.setItems(FXCollections.observableArrayList((List<SportGroup>) resp.getDataAs()));
        } catch (IOException e) { AlertUtil.error("Ошибка", e.getMessage()); }
        VBox.setVgrow(table, Priority.ALWAYS);
        root.getChildren().add(table);
        setContent(wrapCard(root));
    }

    // ============ Logout ============
    @FXML
    private void onLogout() {
        try {
            ClientConnection.getInstance().send(new Request(Command.LOGOUT));
        } catch (IOException ignored) {}
        SessionContext.getInstance().clear();
        try { Navigator.showLogin(); } catch (IOException e) { AlertUtil.error("Ошибка", e.getMessage()); }
    }

    // ============ Утилиты ============
    private void setContent(Node n) {
        contentPane.getChildren().setAll(n);
    }

    private VBox wrapCard(VBox content) {
        VBox card = new VBox();
        card.getStyleClass().add("card");
        card.getChildren().add(content);
        VBox.setVgrow(content, Priority.ALWAYS);
        return card;
    }

    private VBox card() {
        VBox v = new VBox(8);
        v.getStyleClass().add("card");
        return v;
    }

    private Label title(String s) {
        Label l = new Label(s);
        l.getStyleClass().add("title-label");
        return l;
    }

    private HBox row(String key, String value) {
        Label k = new Label(key);
        k.setMinWidth(160);
        k.setStyle("-fx-text-fill: -muted;");
        Label v = new Label(value);
        v.setStyle("-fx-font-weight: bold;");
        return new HBox(10, k, v);
    }

    private Label statValue(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("stat-value");
        return l;
    }

    private VBox statCard(Label valueLabel, String caption) {
        Label cap = new Label(caption);
        cap.getStyleClass().add("stat-label");
        VBox v = new VBox(6, valueLabel, cap);
        v.getStyleClass().add("stat-card");
        v.setAlignment(Pos.CENTER);
        HBox.setHgrow(v, Priority.ALWAYS);
        return v;
    }

    private <T> TableColumn<T, String> col(String header, java.util.function.Function<T, String> extractor) {
        TableColumn<T, String> c = new TableColumn<>(header);
        c.setCellValueFactory(d -> new SimpleStringProperty(
                extractor.apply(d.getValue()) == null ? "" : extractor.apply(d.getValue())));
        c.setPrefWidth(180);
        return c;
    }

    // строка таблицы посещаемости
    private static class AttendanceRow {
        final User user;
        final javafx.beans.property.ObjectProperty<AttendanceStatus> statusProperty;
        AttendanceRow(User u, AttendanceStatus s) {
            this.user = u;
            this.statusProperty = new javafx.beans.property.SimpleObjectProperty<>(s);
        }
    }
}
