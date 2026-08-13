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
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.util.List;
import java.util.ResourceBundle;

public class AthleteMainController implements Initializable {

    @FXML private Label welcomeLabel;
    @FXML private StackPane contentPane;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        User u = SessionContext.getInstance().getCurrentUser();
        if (u != null) welcomeLabel.setText("Спортсмен: " + u.getFullName());
        showProfile();
    }

    @FXML
    private void showProfile() {
        User u = SessionContext.getInstance().getCurrentUser();
        VBox card = new VBox(8);
        card.getStyleClass().add("card");
        Label t = new Label("Мой профиль"); t.getStyleClass().add("title-label");
        card.getChildren().addAll(t,
                row("Логин:", u.getUsername()),
                row("Полное имя:", u.getFullName()),
                row("Email:", u.getEmail()),
                row("Телефон:", u.getPhone() == null ? "—" : u.getPhone()),
                row("Дата рождения:", u.getBirthDate() == null ? "—" : u.getBirthDate().toString())
        );
        setContent(card);
    }

    @SuppressWarnings("unchecked")
    @FXML
    private void showSchedule() {
        VBox root = new VBox(14);
        Label t = new Label("Моё расписание"); t.getStyleClass().add("title-label");
        root.getChildren().add(t);
        TableView<Schedule> table = new TableView<>();
        table.getColumns().setAll(
                col("День", Schedule::getDayName),
                col("Время", s -> s.getStartTime() == null ? "" : s.getStartTime().toString()),
                col("Длительность", s -> s.getDurationMinutes() + " мин"),
                col("Группа", Schedule::getGroupName),
                col("Тренер", Schedule::getTrainerName),
                col("Место", Schedule::getLocation)
        );
        try {
            Response r = ClientConnection.getInstance().send(new Request(Command.GET_SCHEDULE_BY_ATHLETE));
            if (r.isOk()) table.setItems(FXCollections.observableArrayList((List<Schedule>) r.getDataAs()));
        } catch (IOException e) { AlertUtil.error("Ошибка", e.getMessage()); }
        VBox.setVgrow(table, Priority.ALWAYS);
        root.getChildren().add(table);
        setContent(wrap(root));
    }

    @SuppressWarnings("unchecked")
    @FXML
    private void showAttendance() {
        VBox root = new VBox(14);
        Label t = new Label("Моя посещаемость"); t.getStyleClass().add("title-label");
        root.getChildren().add(t);

        HBox controls = new HBox(10);
        DatePicker from = new DatePicker(LocalDate.now().minusMonths(2));
        DatePicker to = new DatePicker(LocalDate.now());
        Button refresh = new Button("Обновить"); refresh.getStyleClass().add("primary-button");
        controls.getChildren().addAll(new Label("С:"), from, new Label("По:"), to, refresh);
        root.getChildren().add(controls);

        TableView<Attendance> table = new TableView<>();
        table.getColumns().setAll(
                col("Занятие №", a -> String.valueOf(a.getSessionId())),
                col("Дата отметки", a -> a.getMarkedAt() == null ? "" : a.getMarkedAt().toLocalDate().toString()),
                col("Статус", a -> a.getStatus().getDisplayName())
        );
        VBox.setVgrow(table, Priority.ALWAYS);
        root.getChildren().add(table);

        Runnable load = () -> {
            try {
                Response r = ClientConnection.getInstance().send(
                        new Request(Command.GET_ATTENDANCE_BY_USER)
                                .param("from", from.getValue())
                                .param("to", to.getValue()));
                if (r.isOk()) table.setItems(FXCollections.observableArrayList((List<Attendance>) r.getDataAs()));
                else AlertUtil.error("Ошибка", r.getMessage());
            } catch (IOException ex) { AlertUtil.error("Ошибка", ex.getMessage()); }
        };
        refresh.setOnAction(ev -> load.run());
        load.run();

        setContent(wrap(root));
    }

    @SuppressWarnings("unchecked")
    @FXML
    private void showApply() {
        VBox root = new VBox(14);
        Label t = new Label("Подать заявку на запись в группу"); t.getStyleClass().add("title-label");
        root.getChildren().add(t);

        TableView<SportGroup> table = new TableView<>();
        table.getColumns().setAll(
                col("Группа", SportGroup::getGroupName),
                col("Вид спорта", SportGroup::getSportType),
                col("Тренер", SportGroup::getTrainerName),
                col("Места", g -> g.getCurrentMembersCount() + " / " + g.getMaxMembers()),
                col("Цена", g -> g.getPrice() + " руб")
        );
        try {
            Response r = ClientConnection.getInstance().send(new Request(Command.GET_ALL_GROUPS));
            if (r.isOk()) table.setItems(FXCollections.observableArrayList((List<SportGroup>) r.getDataAs()));
        } catch (IOException e) { AlertUtil.error("Ошибка", e.getMessage()); }

        Button apply = new Button("Подать заявку в выбранную группу");
        apply.getStyleClass().add("success-button");
        apply.setOnAction(ev -> {
            SportGroup g = table.getSelectionModel().getSelectedItem();
            if (g == null) { AlertUtil.warning("Внимание", "Выберите группу"); return; }
            if (g.getCurrentMembersCount() >= g.getMaxMembers()) {
                AlertUtil.warning("Внимание", "В группе нет свободных мест");
                return;
            }
            try {
                Response r = ClientConnection.getInstance().send(
                        new Request(Command.SUBMIT_APPLICATION).param("groupId", g.getGroupId()));
                if (r.isOk()) AlertUtil.info("Готово", "Заявка подана. Ожидайте решения администратора.");
                else AlertUtil.warning("Внимание", r.getMessage());
            } catch (IOException ex) { AlertUtil.error("Ошибка", ex.getMessage()); }
        });

        VBox.setVgrow(table, Priority.ALWAYS);
        root.getChildren().addAll(table, apply);
        setContent(wrap(root));
    }

    @FXML
    private void onLogout() {
        try { ClientConnection.getInstance().send(new Request(Command.LOGOUT)); }
        catch (IOException ignored) {}
        SessionContext.getInstance().clear();
        try { Navigator.showLogin(); } catch (IOException e) { AlertUtil.error("Ошибка", e.getMessage()); }
    }

    private void setContent(Node n) { contentPane.getChildren().setAll(n); }

    private VBox wrap(VBox content) {
        VBox card = new VBox(); card.getStyleClass().add("card");
        card.getChildren().add(content); VBox.setVgrow(content, Priority.ALWAYS);
        return card;
    }

    private HBox row(String key, String value) {
        Label k = new Label(key); k.setMinWidth(160); k.setStyle("-fx-text-fill: -muted;");
        Label v = new Label(value); v.setStyle("-fx-font-weight: bold;");
        return new HBox(10, k, v);
    }

    private <T> TableColumn<T, String> col(String header, java.util.function.Function<T, String> extr) {
        TableColumn<T, String> c = new TableColumn<>(header);
        c.setCellValueFactory(d -> new SimpleStringProperty(
                extr.apply(d.getValue()) == null ? "" : extr.apply(d.getValue())));
        c.setPrefWidth(160);
        return c;
    }
}
