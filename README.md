# Система анализа посещаемости спортивных секций с модулем статистики нагрузок

Курсовой проект. Клиент-серверное приложение на Java (TCP/IP сокеты + сериализация).
Сервер — консольное приложение, клиент — JavaFX. База данных — PostgreSQL.

---

## 📋 Возможности

- **Авторизация** трёх ролей: администратор, тренер, спортсмен (пароли хешируются SHA-256).
- **Регистрация** спортсменов через окно регистрации.
- **Администратор**: управление пользователями, секциями, расписанием, просмотр заявок.
- **Тренер**: ведёт свои секции, отмечает посещаемость, фиксирует нагрузку (длительность × коэффициент интенсивности), смотрит статистику по группе.
- **Спортсмен**: подаёт заявки на вступление в секции, видит расписание своих групп, статистику своей посещаемости и графики нагрузок.
- **Модуль статистики нагрузок**: BarChart по дням / спортсменам, расчёт среднего % посещаемости.

---

## Технологический стек

| Слой | Технология |
|------|-----------|
| Язык | Java 17 |
| Сборка | Apache Maven 3.9+ |
| Клиент | JavaFX 21.0.2 (FXML + CSS) |
| Сервер | Java Sockets + многопоточность (ExecutorService) |
| БД | PostgreSQL 14+ |
| JDBC | PostgreSQL JDBC Driver 42.7.3 |
| Тестирование | JUnit 5.10.2 |
| Логирование | SLF4J Simple |

---

## Структура проекта

```
SportAttendanceSystem/
├── pom.xml                    ← родительский Maven POM
├── README.md                  ← этот файл
├── database/
│   ├── schema.sql             ← создание таблиц, ENUM-типов, индексов
│   └── seed.sql               ← тестовые данные (пользователи, группы и т.д.)
├── common/                    ← общие классы (модели + протокол), серверу и клиенту
│   └── src/main/java/com/sport/common/
│       ├── model/             ← User, SportGroup, Session, Attendance, Load, ...
│       └── protocol/          ← Command, Request, Response
├── server/                    ← серверное приложение
│   └── src/
│       ├── main/java/com/sport/server/
│       │   ├── ServerMain.java          ← точка входа
│       │   ├── util/                    ← ConfigLoader, DBConnection (Singleton)
│       │   ├── dao/                     ← UserDao, SportGroupDao, ScheduleDao, ...
│       │   ├── service/                 ← AuthService, AttendanceService, StatisticsService
│       │   ├── security/PasswordHasher.java
│       │   └── handler/ClientHandler.java
│       ├── main/resources/
│       │   ├── config.properties        ← настройки БД и порта
│       │   └── simplelogger.properties
│       └── test/                        ← JUnit тесты
└── client/                    ← клиентское приложение (JavaFX)
    └── src/main/
        ├── java/com/sport/client/
        │   ├── ClientMain.java          ← точка входа JavaFX
        │   ├── util/                    ← ClientConfig, SessionContext, AlertUtil
        │   ├── network/ClientConnection.java
        │   ├── view/Navigator.java
        │   └── controller/              ← Login, Register, Trainer, Admin, Athlete контроллеры
        └── resources/
            ├── config.properties        ← адрес и порт сервера
            ├── fxml/                    ← FXML-разметка экранов
            └── css/app.css              ← стили
```

---

##  Что нужно установить

1. **JDK 17** (или выше — проект собирается на JDK 17/21).
   Проверка: `java -version` → должна быть 17 или больше.
2. **Apache Maven 3.9+**. Проверка: `mvn -v`.
3. **PostgreSQL 14+**. Проверка: `psql --version`.
4. **IDE** (одно из):
   - **IntelliJ IDEA** (Community или Ultimate) — рекомендуется.
   - **VS Code** с расширением **Extension Pack for Java** от Microsoft.

---

##  Шаг 1. Настройка PostgreSQL

### 1.1. Создайте базу данных

Откройте терминал (или psql от имени пользователя `postgres`) и выполните:

```bash
# Linux / macOS
psql -U postgres -c "CREATE DATABASE sport_attendance;"

# Windows (PowerShell)
psql -U postgres -c "CREATE DATABASE sport_attendance;"
```

Если запрашивает пароль — введите пароль вашего пользователя `postgres`
(тот, что задавали при установке PostgreSQL).

### 1.2. Загрузите схему и тестовые данные

Перейдите в папку проекта (где этот README) и выполните:

```bash
psql -U postgres -d sport_attendance -f database/schema.sql
psql -U postgres -d sport_attendance -f database/seed.sql
```

После этого в БД будут таблицы и тестовые пользователи.

### 1.3. Пропишите параметры подключения

Откройте файл **`server/src/main/resources/config.properties`** и при необходимости
скорректируйте параметры под вашу установку PostgreSQL:

```properties
db.url=jdbc:postgresql://localhost:5432/sport_attendance
db.user=postgres
db.password=postgres
server.port=8080
server.threads=20
```

> ⚠ Если у вашего `postgres`-пользователя другой пароль — измените `db.password`.

---

## Шаг 2. Запуск в IntelliJ IDEA

1. **File → Open…** → выберите папку `SportAttendanceSystem` (ту, где лежит `pom.xml`).
   IntelliJ автоматически распознает Maven-проект и загрузит зависимости (подождите,
   пока завершится индексация — внизу справа должна исчезнуть полоска прогресса).

2. **Запуск сервера**:
   - В дереве проекта откройте `server/src/main/java/com/sport/server/ServerMain.java`.
   - Нажмите зелёную ▶ рядом с `public static void main` или ПКМ → **Run 'ServerMain.main()'**.
   - В консоли должно появиться: `Сервер запущен на порту 8080`.

3. **Запуск клиента** (новое окно, сервер должен быть запущен):
   - Откройте `client/src/main/java/com/sport/client/ClientMain.java`.
   - ПКМ → **Run 'ClientMain.main()'**.
   - Откроется окно авторизации.

   > Если при запуске клиента вылетает ошибка про JavaFX (`Error: JavaFX runtime ...`),
   > запустите клиент через Maven-плагин:
   > **View → Tool Windows → Maven → client → Plugins → javafx → javafx:run** (двойной клик).

4. **Запуск тестов**:
   - ПКМ по папке `server/src/test/java` → **Run 'All Tests'**.

---

## Шаг 3. Запуск в VS Code

1. Установите расширение **Extension Pack for Java** (от Microsoft).
2. **File → Open Folder…** → выберите папку `SportAttendanceSystem`.
3. Дождитесь, пока VS Code загрузит зависимости (внизу справа — индикатор Java/Maven).
4. **Запуск сервера**:
   - Откройте `server/src/main/java/com/sport/server/ServerMain.java`.
   - Над `main(...)` появится надпись **Run | Debug** — нажмите **Run**.
5. **Запуск клиента** (через Maven-плагин, чтобы JavaFX-модули подключились автоматически):
   - Откройте встроенный терминал (**Ctrl+`**) и в корне проекта выполните:
     ```bash
     mvn -pl client -am javafx:run
     ```
6. **Альтернативно** клиент можно запустить через панель **Maven** в VS Code:
   `client → Plugins → javafx → javafx:run` → ПКМ → **Run Maven Command**.

---

##  Шаг 4. Запуск из командной строки (без IDE)

Из корня проекта:

```bash
# 1) Собрать всё
mvn -q clean install -DskipTests

# 2) Запустить сервер (отдельный терминал, не закрывать)
mvn -pl server exec:java -Dexec.mainClass=com.sport.server.ServerMain

# 3) Запустить клиент (другой терминал)
mvn -pl client -am javafx:run

# 4) Тесты
mvn -pl server test
```

---

## Архитектура

### Клиент-серверное взаимодействие
- **Протокол:** Java-сериализация поверх TCP-сокетов (порт по умолчанию `8080`).
- **Сообщения:** `Request` (Command + параметры) → сервер → `Response` (статус OK/ERROR + данные).
- Сервер многопоточный (фиксированный пул `ExecutorService`); каждый клиент — отдельный поток (`ClientHandler`).

### Слои сервера
```
ClientHandler ── Service слой ── DAO слой ── DBConnection (Singleton) ── PostgreSQL
                  (бизнес-логика)  (CRUD)
```
- Все DAO используют `PreparedStatement` + try-with-resources (защита от SQL-инъекций и утечек).
- Транзакции (например, сохранение посещаемости + автоматический расчёт нагрузки) — на уровне Service.

### Безопасность
- Пароли хранятся в БД в виде SHA-256-хешей (`PasswordHasher`).
- На каждом запросе сервер проверяет роль пользователя (`requireRole(...)` в `ClientHandler`).

### Модуль статистики нагрузок
- **Формула:** `нагрузка = длительность(мин) × коэффициент_интенсивности`
- Коэффициенты: LOW = 1.0, MEDIUM = 1.5, HIGH = 2.0.
- При отметке посещаемости тренером для статусов **PRESENT** автоматически создаётся запись `loads` с интенсивностью MEDIUM по умолчанию.
- В UI тренера и спортсмена данные визуализируются в виде `BarChart`.

### База данных (8 таблиц, 3НФ)
`users` · `sport_groups` · `group_members` · `applications` · `schedule` · `sessions` · `attendance` · `loads`

Внешние ключи с `ON DELETE CASCADE`/`SET NULL` обеспечивают целостность данных.

---




