// package com.sport.client.controller;

// import com.sport.client.network.ClientConnection;
// import com.sport.client.util.AlertUtil;
// import com.sport.client.util.SessionContext;
// import com.sport.client.view.Navigator;
// import com.sport.common.model.*;
// import com.sport.common.protocol.Command;
// import com.sport.common.protocol.Request;
// import com.sport.common.protocol.Response;
// import javafx.beans.property.SimpleStringProperty;
// import javafx.collections.FXCollections;
// import javafx.fxml.FXML;
// import javafx.fxml.Initializable;
// import javafx.geometry.Insets;
// import javafx.geometry.Pos;
// import javafx.scene.Node;
// import javafx.scene.control.*;
// import javafx.scene.layout.*;
// import javafx.util.StringConverter;

// import java.io.IOException;
// import java.math.BigDecimal;
// import java.net.URL;
// import java.time.LocalDate;
// import java.util.List;
// import java.util.Map;
// import java.util.Optional;
// import java.util.ResourceBundle;

// public class AdminMainController implements Initializable {

//     @FXML private Label welcomeLabel;
//     @FXML private StackPane contentPane;

//     @Override
//     public void initialize(URL location, ResourceBundle resources) {
//         User u = SessionContext.getInstance().getCurrentUser();
//         if (u != null) welcomeLabel.setText("Администратор: " + u.getFullName());
//         showStatistics();
//     }

//     // ============ Профиль ============
//     @FXML
//     private void showProfile() {
//         User u = SessionContext.getInstance().getCurrentUser();
//         VBox card = new VBox(8);
//         card.getStyleClass().add("card");
//         Label t = new Label("Мой профиль"); 
//         t.getStyleClass().add("title-label");
//         card.getChildren().addAll(t,
//                 row("Логин:", u.getUsername()),
//                 row("Полное имя:", u.getFullName()),
//                 row("Email:", u.getEmail()),
//                 row("Роль:", u.getRole().name()));
//         setContent(card);
//     }

//     // ============ Пользователи ============
//     @SuppressWarnings("unchecked")
//     @FXML
//     private void showUsers() {
//         VBox root = new VBox(14);
//         Label t = new Label("Пользователи"); 
//         t.getStyleClass().add("title-label");
//         root.getChildren().add(t);

//         TableView<User> table = new TableView<>();
//         table.getColumns().setAll(
//             col("ID", u -> String.valueOf(u.getUserId())),
//             col("Логин", User::getUsername),
//             col("ФИО", User::getFullName),
//             col("Email", User::getEmail),
//             col("Роль", u -> u.getRole().name())
//         );

//         try {
//             Response r = ClientConnection.getInstance().send(new Request(Command.GET_ALL_USERS));
//             if (r.isOk()) {
//                 table.setItems(FXCollections.observableArrayList((List<User>) r.getDataAs()));
//             }
//         } catch (IOException e) {
//             AlertUtil.error("Ошибка", e.getMessage());
//         }

//         HBox actions = new HBox(10);
//         Button editBtn = new Button("✏ Редактировать");
//         editBtn.getStyleClass().add("primary-button");
//         Button deleteBtn = new Button("🗑 Удалить");
//         deleteBtn.getStyleClass().add("danger-button");

//         actions.getChildren().addAll(editBtn, deleteBtn);

//         editBtn.setOnAction(ev -> {
//             User selected = table.getSelectionModel().getSelectedItem();
//             if (selected == null) {
//                 AlertUtil.warning("Внимание", "Выберите пользователя");
//                 return;
//             }
//             if (selected.getUserId() == SessionContext.getInstance().getCurrentUser().getUserId()) {
//                 AlertUtil.warning("Внимание", "Нельзя редактировать самого себя");
//                 return;
//             }
//             editUser(selected, table);
//         });

//         deleteBtn.setOnAction(ev -> {
//             User sel = table.getSelectionModel().getSelectedItem();
//             if (sel == null) return;
//             if (sel.getUserId() == SessionContext.getInstance().getCurrentUser().getUserId()) {
//                 AlertUtil.warning("Внимание", "Нельзя удалить самого себя");
//                 return;
//             }
//             if (!AlertUtil.confirm("Подтверждение", "Удалить пользователя «" + sel.getFullName() + "»?")) return;

//             try {
//                 Response r = ClientConnection.getInstance().send(
//                         new Request(Command.DELETE_USER).param("userId", sel.getUserId()));
//                 if (r.isOk()) {
//                     table.getItems().remove(sel);
//                     AlertUtil.info("Готово", "Пользователь удалён");
//                 } else AlertUtil.error("Ошибка", r.getMessage());
//             } catch (IOException ex) {
//                 AlertUtil.error("Ошибка", ex.getMessage());
//             }
//         });

//         VBox.setVgrow(table, Priority.ALWAYS);
//         root.getChildren().addAll(table, actions);
//         setContent(wrap(root));
//     }

//     private void editUser(User user, TableView<User> table) {
//         // ... (оставляем как было)
//         Dialog<User> dialog = new Dialog<>();
//         dialog.setTitle("Редактирование пользователя");
//         dialog.setHeaderText("Редактирование: " + user.getFullName());

//         VBox content = new VBox(10);
//         content.setPadding(new Insets(20));

//         TextField fullNameField = new TextField(user.getFullName());
//         TextField emailField = new TextField(user.getEmail());
//         TextField phoneField = new TextField(user.getPhone() != null ? user.getPhone() : "");
        
//         ComboBox<String> roleCombo = new ComboBox<>();
//         roleCombo.getItems().addAll("ATHLETE", "TRAINER", "ADMIN");
//         roleCombo.setValue(user.getRole().name());

//         content.getChildren().addAll(
//             new Label("ФИО:"), fullNameField,
//             new Label("Email:"), emailField,
//             new Label("Телефон:"), phoneField,
//             new Label("Роль:"), roleCombo
//         );

//         dialog.getDialogPane().setContent(content);
//         dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

//         dialog.setResultConverter(dialogButton -> {
//             if (dialogButton == ButtonType.OK) {
//                 user.setFullName(fullNameField.getText().trim());
//                 user.setEmail(emailField.getText().trim());
//                 user.setPhone(phoneField.getText().trim());
//                 user.setRole(UserRole.valueOf(roleCombo.getValue()));
//                 return user;
//             }
//             return null;
//         });

//         Optional<User> result = dialog.showAndWait();
//         result.ifPresent(updatedUser -> {
//             try {
//                 Response r = ClientConnection.getInstance().send(
//                     new Request(Command.UPDATE_USER).param("user", updatedUser));
//                 if (r.isOk()) {
//                     AlertUtil.info("Готово", "Данные обновлены");
//                     table.refresh();
//                 } else {
//                     AlertUtil.error("Ошибка", r.getMessage());
//                 }
//             } catch (IOException ex) {
//                 AlertUtil.error("Ошибка", ex.getMessage());
//             }
//         });
//     }

//     // ============ Группы с созданием ============
//     @SuppressWarnings("unchecked")
//     @FXML
//     private void showGroups() {
//         VBox root = new VBox(14);
//         Label t = new Label("Спортивные группы"); 
//         t.getStyleClass().add("title-label");
//         root.getChildren().add(t);

//         TableView<SportGroup> table = new TableView<>();
//         table.getColumns().setAll(
//             col("Название", SportGroup::getGroupName),
//             col("Вид спорта", SportGroup::getSportType),
//             col("Тренер", SportGroup::getTrainerName),
//             col("Спортсменов", g -> g.getCurrentMembersCount() + " / " + g.getMaxMembers()),
//             col("Цена", g -> g.getPrice() + " руб")
//         );

//         try {
//             Response r = ClientConnection.getInstance().send(new Request(Command.GET_ALL_GROUPS));
//             if (r.isOk()) {
//                 table.setItems(FXCollections.observableArrayList((List<SportGroup>) r.getDataAs()));
//             }
//         } catch (IOException e) {
//             AlertUtil.error("Ошибка", e.getMessage());
//         }

//         HBox actions = new HBox(10);
//         Button createBtn = new Button("➕ Создать группу");
//         createBtn.getStyleClass().add("success-button");
//         Button deleteBtn = new Button("🗑 Удалить");
//         deleteBtn.getStyleClass().add("danger-button");

//         actions.getChildren().addAll(createBtn, deleteBtn);

//         createBtn.setOnAction(ev -> createNewGroup(table));

//         deleteBtn.setOnAction(ev -> {
//             SportGroup g = table.getSelectionModel().getSelectedItem();
//             if (g == null) return;
//             if (!AlertUtil.confirm("Удаление группы", "Удалить группу «" + g.getGroupName() + "»?")) return;
//             try {
//                 Response r = ClientConnection.getInstance().send(
//                         new Request(Command.DELETE_GROUP).param("groupId", g.getGroupId()));
//                 if (r.isOk()) { 
//                     table.getItems().remove(g); 
//                     AlertUtil.info("Готово", "Группа удалена"); 
//                 }
//                 else AlertUtil.error("Ошибка", r.getMessage());
//             } catch (IOException ex) { AlertUtil.error("Ошибка", ex.getMessage()); }
//         });

//         VBox.setVgrow(table, Priority.ALWAYS);
//         root.getChildren().addAll(table, actions);
//         setContent(wrap(root));
//     }

//     private void createNewGroup(TableView<SportGroup> table) {
//         Dialog<SportGroup> dialog = new Dialog<>();
//         dialog.setTitle("Создание группы");
//         dialog.setHeaderText("Новая спортивная группа");

//         VBox content = new VBox(12);
//         content.setPadding(new Insets(20));

//         TextField nameField = new TextField();
//         nameField.setPromptText("Название группы");

//         TextField sportField = new TextField();
//         sportField.setPromptText("Вид спорта");

//         ComboBox<User> trainerCombo = new ComboBox<>();
//         TextField maxField = new TextField("15");
//         TextField priceField = new TextField("80");

//         try {
//             Response r = ClientConnection.getInstance().send(
//                 new Request(Command.GET_USERS_BY_ROLE).param("role", "TRAINER"));
//             if (r.isOk()) {
//                 trainerCombo.setItems(FXCollections.observableArrayList((List<User>) r.getDataAs()));
//             }
//         } catch (Exception ignored) {}

//         trainerCombo.setConverter(new StringConverter<>() {
//             @Override public String toString(User u) { return u == null ? "" : u.getFullName(); }
//             @Override public User fromString(String s) { return null; }
//         });

//         content.getChildren().addAll(
//             new Label("Название группы*:"), nameField,
//             new Label("Вид спорта*:"), sportField,
//             new Label("Тренер*:"), trainerCombo,
//             new Label("Макс. участников:"), maxField,
//             new Label("Цена за месяц:"), priceField
//         );

//         dialog.getDialogPane().setContent(content);
//         dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

//         dialog.setResultConverter(btn -> {
//             if (btn == ButtonType.OK && !nameField.getText().trim().isEmpty()) {
//                 SportGroup g = new SportGroup();
//                 g.setGroupName(nameField.getText().trim());
//                 g.setSportType(sportField.getText().trim());
//                 if (trainerCombo.getValue() != null) g.setTrainerId(trainerCombo.getValue().getUserId());
//                 try {
//                     g.setMaxMembers(Integer.parseInt(maxField.getText().trim()));
//                     g.setPrice(new BigDecimal(priceField.getText().trim()));
//                 } catch (Exception e) {
//                     g.setMaxMembers(15);
//                     g.setPrice(new BigDecimal("80"));
//                 }
//                 return g;
//             }
//             return null;
//         });

//         Optional<SportGroup> result = dialog.showAndWait();
//         result.ifPresent(group -> {
//             try {
//                 Response r = ClientConnection.getInstance().send(
//                     new Request(Command.CREATE_GROUP).param("group", group));
//                 if (r.isOk()) {
//                     AlertUtil.info("Готово", "Группа создана");
//                     // Обновить таблицу
//                     Response refresh = ClientConnection.getInstance().send(new Request(Command.GET_ALL_GROUPS));
//                     if (refresh.isOk()) {
//                         table.setItems(FXCollections.observableArrayList((List<SportGroup>) refresh.getDataAs()));
//                     }
//                 } else {
//                     AlertUtil.error("Ошибка", r.getMessage());
//                 }
//             } catch (IOException ex) {
//                 AlertUtil.error("Ошибка", ex.getMessage());
//             }
//         });
//     }

//     // Остальные методы (showApplications, showStatistics, onLogout и т.д.) оставляем как были
//     // ... (я их не трогаю, чтобы не ломать)

//     @FXML
//     private void showApplications() { /* оставь как было */ }
//     @FXML
//     private void showStatistics() { /* оставь как было */ }
//     @FXML
//     private void onLogout() { /* оставь как было */ }

//     // Утилиты
//     private void setContent(Node n) { contentPane.getChildren().setAll(n); }

//     private VBox wrap(VBox content) {
//         VBox card = new VBox(); 
//         card.getStyleClass().add("card");
//         card.getChildren().add(content);
//         VBox.setVgrow(content, Priority.ALWAYS);
//         return card;
//     }

//     private HBox row(String key, String value) {
//         Label k = new Label(key); k.setMinWidth(140); k.setStyle("-fx-text-fill: -muted;");
//         Label v = new Label(value); v.setStyle("-fx-font-weight: bold;");
//         return new HBox(10, k, v);
//     }

//     private Label statValue(String text) {
//         Label l = new Label(text); l.getStyleClass().add("stat-value"); return l;
//     }

//     private VBox statCard(Label v, String caption) {
//         Label cap = new Label(caption); cap.getStyleClass().add("stat-label");
//         VBox box = new VBox(6, v, cap); box.getStyleClass().add("stat-card");
//         box.setAlignment(Pos.CENTER); HBox.setHgrow(box, Priority.ALWAYS);
//         return box;
//     }

//     private <T> TableColumn<T, String> col(String header, java.util.function.Function<T, String> extr) {
//         TableColumn<T, String> c = new TableColumn<>(header);
//         c.setCellValueFactory(d -> new SimpleStringProperty(
//                 extr.apply(d.getValue()) == null ? "" : extr.apply(d.getValue())));
//         c.setPrefWidth(160);
//         return c;
//     }
// }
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
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.StringConverter;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URL;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.ResourceBundle;

public class AdminMainController implements Initializable {

    @FXML private Label welcomeLabel;
    @FXML private StackPane contentPane;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        User u = SessionContext.getInstance().getCurrentUser();
        if (u != null) welcomeLabel.setText("Администратор: " + u.getFullName());
        showStatistics();
    }

    // ============ Профиль ============
    @FXML
    private void showProfile() {
        User u = SessionContext.getInstance().getCurrentUser();
        VBox card = new VBox(8);
        card.getStyleClass().add("card");
        Label t = new Label("Мой профиль"); 
        t.getStyleClass().add("title-label");
        card.getChildren().addAll(t,
                row("Логин:", u.getUsername()),
                row("Полное имя:", u.getFullName()),
                row("Email:", u.getEmail()),
                row("Роль:", u.getRole().name()));
        setContent(card);
    }

    // ============ Пользователи ============
    @SuppressWarnings("unchecked")
    @FXML
    private void showUsers() {
        VBox root = new VBox(14);
        Label t = new Label("Пользователи"); 
        t.getStyleClass().add("title-label");
        root.getChildren().add(t);

        TableView<User> table = new TableView<>();
        table.getColumns().setAll(
            col("ID", u -> String.valueOf(u.getUserId())),
            col("Логин", User::getUsername),
            col("ФИО", User::getFullName),
            col("Email", User::getEmail),
            col("Роль", u -> u.getRole().name())
        );

        try {
            Response r = ClientConnection.getInstance().send(new Request(Command.GET_ALL_USERS));
            if (r.isOk()) {
                table.setItems(FXCollections.observableArrayList((List<User>) r.getDataAs()));
            }
        } catch (IOException e) {
            AlertUtil.error("Ошибка", e.getMessage());
        }

        HBox actions = new HBox(10);
        Button editBtn = new Button("✏ Редактировать");
        editBtn.getStyleClass().add("primary-button");
        
        Button passwordBtn = new Button("🔑 Сменить пароль");
        passwordBtn.getStyleClass().add("primary-button");
        
        Button deleteBtn = new Button("🗑 Удалить");
        deleteBtn.getStyleClass().add("danger-button");

        actions.getChildren().addAll(editBtn, passwordBtn, deleteBtn);

        editBtn.setOnAction(ev -> {
            User selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) { AlertUtil.warning("Внимание", "Выберите пользователя"); return; }
            if (selected.getUserId() == SessionContext.getInstance().getCurrentUser().getUserId()) {
                AlertUtil.warning("Внимание", "Нельзя редактировать самого себя"); return;
            }
            editUser(selected, table);
        });

        passwordBtn.setOnAction(ev -> {
            User selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) { AlertUtil.warning("Внимание", "Выберите пользователя"); return; }
            changeUserPassword(selected);
        });

        deleteBtn.setOnAction(ev -> {
            User sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            if (sel.getUserId() == SessionContext.getInstance().getCurrentUser().getUserId()) {
                AlertUtil.warning("Внимание", "Нельзя удалить самого себя"); return;
            }
            if (!AlertUtil.confirm("Подтверждение", "Удалить пользователя «" + sel.getFullName() + "»?")) return;

            try {
                Response r = ClientConnection.getInstance().send(
                        new Request(Command.DELETE_USER).param("userId", sel.getUserId()));
                if (r.isOk()) {
                    table.getItems().remove(sel);
                    AlertUtil.info("Готово", "Пользователь удалён");
                } else AlertUtil.error("Ошибка", r.getMessage());
            } catch (IOException ex) {
                AlertUtil.error("Ошибка", ex.getMessage());
            }
        });

        VBox.setVgrow(table, Priority.ALWAYS);
        root.getChildren().addAll(table, actions);
        setContent(wrap(root));
    }

    private void editUser(User user, TableView<User> table) {
        Dialog<User> dialog = new Dialog<>();
        dialog.setTitle("Редактирование пользователя");
        dialog.setHeaderText("Редактирование: " + user.getFullName());

        VBox content = new VBox(10);
        content.setPadding(new Insets(20));

        TextField fullNameField = new TextField(user.getFullName());
        TextField emailField = new TextField(user.getEmail());
        TextField phoneField = new TextField(user.getPhone() != null ? user.getPhone() : "");
        
        ComboBox<String> roleCombo = new ComboBox<>();
        roleCombo.getItems().addAll("ATHLETE", "TRAINER", "ADMIN");
        roleCombo.setValue(user.getRole().name());

        content.getChildren().addAll(
            new Label("ФИО:"), fullNameField,
            new Label("Email:"), emailField,
            new Label("Телефон:"), phoneField,
            new Label("Роль:"), roleCombo
        );

        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == ButtonType.OK) {
                user.setFullName(fullNameField.getText().trim());
                user.setEmail(emailField.getText().trim());
                user.setPhone(phoneField.getText().trim());
                user.setRole(UserRole.valueOf(roleCombo.getValue()));
                return user;
            }
            return null;
        });

        Optional<User> result = dialog.showAndWait();
        result.ifPresent(updatedUser -> {
            try {
                Response r = ClientConnection.getInstance().send(
                    new Request(Command.UPDATE_USER).param("user", updatedUser));
                if (r.isOk()) {
                    AlertUtil.info("Готово", "Данные обновлены");
                    table.refresh();
                } else {
                    AlertUtil.error("Ошибка", r.getMessage());
                }
            } catch (IOException ex) {
                AlertUtil.error("Ошибка", ex.getMessage());
            }
        });
    }

    private void changeUserPassword(User user) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Смена пароля");
        dialog.setHeaderText("Смена пароля для:\n" + user.getFullName());

        VBox content = new VBox(12);
        content.setPadding(new Insets(20));

        PasswordField currentPass = new PasswordField();
        PasswordField newPass = new PasswordField();
        PasswordField confirmPass = new PasswordField();

        currentPass.setPromptText("Текущий пароль");
        newPass.setPromptText("Новый пароль");
        confirmPass.setPromptText("Подтверждение пароля");

        content.getChildren().addAll(
            new Label("Текущий пароль:"), currentPass,
            new Label("Новый пароль:"), newPass,
            new Label("Подтверждение пароля:"), confirmPass
        );

        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.setResultConverter(btn -> {
            if (btn == ButtonType.OK) {
                String newPassword = newPass.getText();
                String confirm = confirmPass.getText();

                if (newPassword == null || newPassword.length() < 6) {
                    AlertUtil.warning("Ошибка", "Новый пароль должен быть не менее 6 символов");
                    return null;
                }
                if (!newPassword.equals(confirm)) {
                    AlertUtil.warning("Ошибка", "Пароли не совпадают");
                    return null;
                }

                try {
                    Response r = ClientConnection.getInstance().send(
                        new Request(Command.CHANGE_PASSWORD)
                            .param("userId", user.getUserId())
                            .param("currentPassword", currentPass.getText())
                            .param("newPassword", newPassword)
                    );

                    if (r.isOk()) {
                        AlertUtil.info("Готово", "Пароль успешно изменён");
                    } else {
                        AlertUtil.error("Ошибка", r.getMessage());
                    }
                } catch (IOException ex) {
                    AlertUtil.error("Ошибка соединения", ex.getMessage());
                }
            }
            return null;
        });

        dialog.showAndWait();
    }

    // ============ Заявки ============
    @SuppressWarnings("unchecked")
    @FXML
    private void showApplications() {
        VBox root = new VBox(14);
        Label t = new Label("Заявки на запись"); t.getStyleClass().add("title-label");
        root.getChildren().add(t);

        TableView<Application> table = new TableView<>();
        table.getColumns().setAll(
            col("Спортсмен", Application::getUserFullName),
            col("Группа", Application::getGroupName),
            col("Подана", a -> a.getCreatedAt() == null ? "" : a.getCreatedAt().toString())
        );

        Runnable reload = () -> {
            try {
                Response r = ClientConnection.getInstance().send(new Request(Command.GET_PENDING_APPLICATIONS));
                if (r.isOk()) table.setItems(FXCollections.observableArrayList((List<Application>) r.getDataAs()));
            } catch (IOException ex) { AlertUtil.error("Ошибка", ex.getMessage()); }
        };
        reload.run();

        Button approve = new Button("Одобрить");
        approve.getStyleClass().add("success-button");
        Button reject = new Button("Отклонить");
        reject.getStyleClass().add("danger-button");
        HBox actions = new HBox(10, approve, reject);

        approve.setOnAction(ev -> {
            Application a = table.getSelectionModel().getSelectedItem();
            if (a == null) return;
            try {
                Response r = ClientConnection.getInstance().send(
                        new Request(Command.APPROVE_APPLICATION).param("applicationId", a.getApplicationId()));
                if (r.isOk()) { AlertUtil.info("Готово", r.getMessage()); reload.run(); }
                else AlertUtil.error("Ошибка", r.getMessage());
            } catch (IOException ex) { AlertUtil.error("Ошибка", ex.getMessage()); }
        });

        reject.setOnAction(ev -> {
            Application a = table.getSelectionModel().getSelectedItem();
            if (a == null) return;
            try {
                Response r = ClientConnection.getInstance().send(
                        new Request(Command.REJECT_APPLICATION).param("applicationId", a.getApplicationId()));
                if (r.isOk()) { AlertUtil.info("Готово", r.getMessage()); reload.run(); }
                else AlertUtil.error("Ошибка", r.getMessage());
            } catch (IOException ex) { AlertUtil.error("Ошибка", ex.getMessage()); }
        });

        VBox.setVgrow(table, Priority.ALWAYS);
        root.getChildren().addAll(table, actions);
        setContent(wrap(root));
    }

    // ============ Группы ============
    @SuppressWarnings("unchecked")
    @FXML
    private void showGroups() {
        VBox root = new VBox(14);
        Label t = new Label("Спортивные группы"); 
        t.getStyleClass().add("title-label");
        root.getChildren().add(t);

        TableView<SportGroup> table = new TableView<>();
        table.getColumns().setAll(
            col("Название", SportGroup::getGroupName),
            col("Вид спорта", SportGroup::getSportType),
            col("Тренер", SportGroup::getTrainerName),
            col("Спортсменов", g -> g.getCurrentMembersCount() + " / " + g.getMaxMembers()),
            col("Цена", g -> g.getPrice() + " руб")
        );

        try {
            Response r = ClientConnection.getInstance().send(new Request(Command.GET_ALL_GROUPS));
            if (r.isOk()) {
                table.setItems(FXCollections.observableArrayList((List<SportGroup>) r.getDataAs()));
            }
        } catch (IOException e) {
            AlertUtil.error("Ошибка", e.getMessage());
        }

        HBox actions = new HBox(10);
        Button createBtn = new Button("➕ Создать группу");
        createBtn.getStyleClass().add("success-button");
        Button deleteBtn = new Button("🗑 Удалить");
        deleteBtn.getStyleClass().add("danger-button");

        actions.getChildren().addAll(createBtn, deleteBtn);

        createBtn.setOnAction(ev -> createNewGroup(table));

        deleteBtn.setOnAction(ev -> {
            SportGroup g = table.getSelectionModel().getSelectedItem();
            if (g == null) return;
            if (!AlertUtil.confirm("Удаление группы", "Удалить группу «" + g.getGroupName() + "»?")) return;
            try {
                Response r = ClientConnection.getInstance().send(
                        new Request(Command.DELETE_GROUP).param("groupId", g.getGroupId()));
                if (r.isOk()) { 
                    table.getItems().remove(g); 
                    AlertUtil.info("Готово", "Группа удалена"); 
                }
                else AlertUtil.error("Ошибка", r.getMessage());
            } catch (IOException ex) { AlertUtil.error("Ошибка", ex.getMessage()); }
        });

        VBox.setVgrow(table, Priority.ALWAYS);
        root.getChildren().addAll(table, actions);
        setContent(wrap(root));
    }

    private void createNewGroup(TableView<SportGroup> table) {
        Dialog<SportGroup> dialog = new Dialog<>();
        dialog.setTitle("Создание группы");
        dialog.setHeaderText("Новая спортивная группа");

        VBox content = new VBox(12);
        content.setPadding(new Insets(20));

        TextField nameField = new TextField();
        nameField.setPromptText("Название группы");

        TextField sportField = new TextField();
        sportField.setPromptText("Вид спорта");

        ComboBox<User> trainerCombo = new ComboBox<>();
        TextField maxField = new TextField("15");
        TextField priceField = new TextField("80");

        try {
            Response r = ClientConnection.getInstance().send(
                new Request(Command.GET_USERS_BY_ROLE).param("role", "TRAINER"));
            if (r.isOk()) {
                trainerCombo.setItems(FXCollections.observableArrayList((List<User>) r.getDataAs()));
            }
        } catch (Exception ignored) {}

        trainerCombo.setConverter(new StringConverter<>() {
            @Override public String toString(User u) { return u == null ? "" : u.getFullName(); }
            @Override public User fromString(String s) { return null; }
        });

        content.getChildren().addAll(
            new Label("Название группы*:"), nameField,
            new Label("Вид спорта*:"), sportField,
            new Label("Тренер*:"), trainerCombo,
            new Label("Макс. участников:"), maxField,
            new Label("Цена за месяц:"), priceField
        );

        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.setResultConverter(btn -> {
            if (btn == ButtonType.OK && !nameField.getText().trim().isEmpty()) {
                SportGroup g = new SportGroup();
                g.setGroupName(nameField.getText().trim());
                g.setSportType(sportField.getText().trim());
                if (trainerCombo.getValue() != null) {
                    g.setTrainerId(trainerCombo.getValue().getUserId());
                }
                try {
                    g.setMaxMembers(Integer.parseInt(maxField.getText().trim()));
                    g.setPrice(new BigDecimal(priceField.getText().trim()));
                } catch (Exception e) {
                    g.setMaxMembers(15);
                    g.setPrice(new BigDecimal("80"));
                }
                return g;
            }
            return null;
        });

        Optional<SportGroup> result = dialog.showAndWait();
        result.ifPresent(group -> {
            try {
                Response r = ClientConnection.getInstance().send(
                    new Request(Command.CREATE_GROUP).param("group", group));
                if (r.isOk()) {
                    AlertUtil.info("Готово", "Группа создана");
                    Response refresh = ClientConnection.getInstance().send(new Request(Command.GET_ALL_GROUPS));
                    if (refresh.isOk()) {
                        table.setItems(FXCollections.observableArrayList((List<SportGroup>) refresh.getDataAs()));
                    }
                } else {
                    AlertUtil.error("Ошибка", r.getMessage());
                }
            } catch (IOException ex) {
                AlertUtil.error("Ошибка", ex.getMessage());
            }
        });
    }

    // ============ Сводная статистика ============
    @SuppressWarnings("unchecked")
    @FXML
    private void showStatistics() {
        VBox root = new VBox(14);
        Label t = new Label("Сводная статистика"); 
        t.getStyleClass().add("title-label");
        root.getChildren().add(t);

        HBox controls = new HBox(10);
        DatePicker from = new DatePicker(LocalDate.now().minusMonths(1));
        DatePicker to = new DatePicker(LocalDate.now());
        Button refresh = new Button("Обновить");
        refresh.getStyleClass().add("primary-button");
        controls.getChildren().addAll(new Label("С:"), from, new Label("По:"), to, refresh);
        root.getChildren().add(controls);

        HBox cards = new HBox(14);
        Label totalGroups = statValue("0");
        Label totalAthletes = statValue("0");
        Label totalTrainers = statValue("0");
        Label avgAttendance = statValue("0%");
        cards.getChildren().addAll(
            statCard(totalGroups, "Групп всего"),
            statCard(totalAthletes, "Спортсменов"),
            statCard(totalTrainers, "Тренеров"),
            statCard(avgAttendance, "Средняя посещаемость")
        );
        root.getChildren().add(cards);

        Label detailTitle = new Label("Детализация по группам");
        detailTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 14;");
        root.getChildren().add(detailTitle);

        TableView<Map.Entry<String, Map<String, Object>>> table = new TableView<>();
        table.getColumns().setAll(
            col2("Группа", Map.Entry::getKey),
            col2("Вид спорта", e -> String.valueOf(e.getValue().get("sportType"))),
            col2("Тренер", e -> String.valueOf(e.getValue().get("trainerName"))),
            col2("Спортсменов", e -> String.valueOf(e.getValue().get("members"))),
            col2("Посещаемость", e -> {
                double v = ((Number) e.getValue().getOrDefault("attendanceRate", 0)).doubleValue();
                return String.format("%.1f%%", v);
            })
        );
        VBox.setVgrow(table, Priority.ALWAYS);
        root.getChildren().add(table);

        Runnable load = () -> {
            try {
                Response r = ClientConnection.getInstance().send(
                        new Request(Command.GET_STATISTICS_OVERVIEW)
                                .param("from", from.getValue())
                                .param("to", to.getValue()));
                if (!r.isOk()) { 
                    AlertUtil.error("Ошибка", r.getMessage()); 
                    return; 
                }
                Map<String, Object> o = r.getDataAs();
                totalGroups.setText(String.valueOf(o.getOrDefault("totalGroups", 0)));
                totalAthletes.setText(String.valueOf(o.getOrDefault("totalAthletes", 0)));
                totalTrainers.setText(String.valueOf(o.getOrDefault("totalTrainers", 0)));
                double avg = ((Number) o.getOrDefault("averageAttendance", 0)).doubleValue();
                avgAttendance.setText(String.format("%.1f%%", avg));

                Map<String, Map<String, Object>> perGroup = 
                    (Map<String, Map<String, Object>>) o.get("perGroup");
                if (perGroup != null) {
                    table.setItems(FXCollections.observableArrayList(perGroup.entrySet()));
                }
            } catch (IOException ex) { 
                AlertUtil.error("Ошибка", ex.getMessage()); 
            }
        };

        refresh.setOnAction(ev -> load.run());
        load.run();

        setContent(wrap(root));
    }

    @FXML
    private void onLogout() {
        try { ClientConnection.getInstance().send(new Request(Command.LOGOUT)); }
        catch (IOException ignored) {}
        SessionContext.getInstance().clear();
        try { Navigator.showLogin(); } catch (IOException e) { AlertUtil.error("Ошибка", e.getMessage()); }
    }

    // ================== УТИЛИТЫ ==================
    private void setContent(Node n) { contentPane.getChildren().setAll(n); }

    private VBox wrap(VBox content) {
        VBox card = new VBox();
        card.getStyleClass().add("card");
        card.getChildren().add(content);
        VBox.setVgrow(content, Priority.ALWAYS);
        return card;
    }

    private HBox row(String key, String value) {
        Label k = new Label(key); k.setMinWidth(140); k.setStyle("-fx-text-fill: -muted;");
        Label v = new Label(value); v.setStyle("-fx-font-weight: bold;");
        return new HBox(10, k, v);
    }

    private Label statValue(String text) {
        Label l = new Label(text); l.getStyleClass().add("stat-value"); return l;
    }

    private VBox statCard(Label v, String caption) {
        Label cap = new Label(caption); cap.getStyleClass().add("stat-label");
        VBox box = new VBox(6, v, cap); box.getStyleClass().add("stat-card");
        box.setAlignment(Pos.CENTER); HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    private <T> TableColumn<T, String> col(String header, java.util.function.Function<T, String> extr) {
        TableColumn<T, String> c = new TableColumn<>(header);
        c.setCellValueFactory(d -> new SimpleStringProperty(
                extr.apply(d.getValue()) == null ? "" : extr.apply(d.getValue())));
        c.setPrefWidth(160);
        return c;
    }

    private <T> TableColumn<T, String> col2(String header, java.util.function.Function<T, String> extr) {
        return col(header, extr);
    }
}