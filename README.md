<div align="center">

# DIU Hostel OS

**Hostel allocation and management for Daffodil International University**

[![Build](https://github.com/Thunderslap999/Hostel_OS/actions/workflows/build.yml/badge.svg)](https://github.com/Thunderslap999/Hostel_OS/actions/workflows/build.yml)
[![Release](https://img.shields.io/github/v/release/Thunderslap999/Hostel_OS)](https://github.com/Thunderslap999/Hostel_OS/releases/latest)
[![Java 21](https://img.shields.io/badge/Java-21-orange)](https://adoptium.net/)
[![JavaFX 21](https://img.shields.io/badge/JavaFX-21-blue)](https://openjfx.io/)
[![License: MIT](https://img.shields.io/badge/License-MIT-green)](LICENSE)

[Download](https://github.com/Thunderslap999/Hostel_OS/releases/latest) · [Features](#features) · [Run it](#running-it) · [OOP concepts](#oop-concepts-in-this-project) · [Changelog](CHANGELOG.md)

![Dashboard](docs/screenshots/dashboard.png)

</div>

A desktop application for the Central Office of the Scholar Garden hostels. It registers students, manages halls and rooms, allocates beds automatically under the housing rules, handles room swaps and checkouts, and exports reports.

Built with **Java 21, JavaFX 21 and SQLite** for the OOP Lab course (5th semester).

## Screenshots

| Smart Allocation | Rooms |
|---|---|
| ![Smart Allocation](docs/screenshots/smart-allocation.png) | ![Rooms](docs/screenshots/rooms.png) |
| **Students** | **Light theme** |
| ![Students](docs/screenshots/students.png) | ![Dashboard in the light theme](docs/screenshots/dashboard-light.png) |

<details>
<summary>More screens</summary>

| | |
|---|---|
| ![Login](docs/screenshots/login.png) | ![Allocations](docs/screenshots/allocations.png) |
| ![Room Swap](docs/screenshots/room-swap.png) | ![Checkout](docs/screenshots/checkout.png) |
| ![Notice Board](docs/screenshots/notices.png) | ![Export](docs/screenshots/export.png) |
| ![Themes](docs/screenshots/themes.png) | |

</details>

All names and IDs in the screenshots are generated demo data.

---

## Features

| Area | What it does |
|---|---|
| **Dashboard** | Live bed capacity, waiting list, occupancy rate, a to-do list generated from the data (drag rows to set your own order), who is next on the waiting list, move-in/move-out trend for the last 6 months, occupancy per hall |
| **Students** | Register with validation (ID format, name, credits), search, filter housed / waiting, see each student's room, delete unhoused registrations |
| **Rooms** | Add rooms to any of the five halls, see beds used (x / 4), colour-coded status, filter by hall or status, see who lives in a room, put a room under maintenance, delete empty rooms |
| **Smart Allocation** | Places waiting students in one click, as far as beds and rules allow. A **preview (dry run)** shows the plan before anything is saved, and every student who can't be placed gets a reason |
| **Allocations** | Sortable, searchable master list with move-in dates |
| **Room Swap** | Swaps two students' rooms, but refuses swaps that would break a housing rule (gender, maintenance, capacity, semester balance) |
| **Checkout** | Archives the stay with a reason, frees the bed and shows the full checkout history |
| **Notice Board** | Tagged announcements (Urgent, Event, Maintenance, General). Drag a card left, or press its three dots, to copy or delete it |
| **Export** | CSV reports for active allocations, checkout history, the student register and room occupancy. They open cleanly in Excel |
| **Settings** | Profile, password change (needs the current password), admin account management, four themes, each with a dark and a light version, and an accent colour (saved between runs), light/dark/system mode, animations on/off, one-click database backup |

### The allocation algorithm

1. **Priority:** students with the most completed credits are placed first, so when beds run out the newest students wait.
2. **Best fit:** partly filled rooms are filled before empty rooms are opened.
3. Every placement must pass every **rule**:
   - *Gender rule:* boys go to Yunus Khan halls, girls to Rowshan Ara halls.
   - *Maintenance rule:* a room that is out of service takes nobody in.
   - *Capacity rule:* at most 4 students per room.
   - *Semester-balance rule:* at most 2 bi-semester and 2 tri-semester students per room, because the two systems have different exam calendars.

Room Swap checks the same rule objects, so a new rule applies to allocation and swaps at once.

---

## OOP concepts in this project

| Concept | Where |
|---|---|
| **Abstraction** | `User` is an abstract class with abstract `authenticate()` and `getRole()`. `AllocationRule` is an interface describing any housing policy. |
| **Inheritance** | `Admin extends User`. |
| **Polymorphism** | `Admin` overrides `authenticate()` and `getRole()`. `Database.login()` returns a `User`, and the sidebar prints it without knowing it is an `Admin`. `AllocationEngine` holds a `List<AllocationRule>` and calls `allows()` without knowing which concrete rule it has (`GenderRule`, `MaintenanceRule`, `CapacityRule`, `SemesterBalanceRule`). A test plugs in a brand-new rule without touching the engine, for both allocation and swaps. |
| **Encapsulation** | Model classes (`Student`, `Room`, `Admin`, ...) keep their fields `private final` and expose getters only. Passwords are hashed inside `PasswordHasher`, and the stored hash is package-private. |
| **Separation of concerns** | Views build the screens, `Database` is the only class that runs SQL, and `AllocationEngine` holds the algorithm with no UI or SQL in it, which is why it can be unit-tested. |
| **Open/Closed principle** | A new housing policy is a new `AllocationRule` class added to the engine's default rule list; the algorithm itself does not change. |

### Class overview

```
User (abstract) ──► Admin
AllocationRule (interface) ──► GenderRule, MaintenanceRule, CapacityRule, SemesterBalanceRule
AllocationEngine ── uses ──► AllocationRule, RoomState, Student, Room
Database ── checks swaps with ──► AllocationEngine
Database ── returns ──► Student, Room, AllocationRecord, HistoryRecord, Notice, Admin
App ── routes to ──► DashboardView, StudentView, RoomView, SmartAllocationView, ...
Ui, Validator, Csv, PasswordHasher: shared helpers
Motion (shared animations), Theme (the eight colour sets, in dark and light pairs), ThemeWipe (ink effect when the theme changes), Icons
Custom controls, each one extends a JavaFX layout class:
BrandMark (logo), Slideshow and PhotoPanel (campus photos with text on top), OccupancyRing (bed capacity), Odometer (rolling digits),
AvatarStack (people that fan out), DragList (rows to reorder), SwipeCard (card with actions behind it),
ToastStack (success messages), CheckMark (tick that draws itself), ThemeCarousel (theme chooser)
```

---

## Running it

**Windows:** install [Java 21 or newer](https://adoptium.net/), download the jar from the [latest release](https://github.com/Thunderslap999/Hostel_OS/releases/latest) and double-click it.

**From source** (JDK 21 or newer; the included wrapper downloads Maven):

```bash
git clone https://github.com/Thunderslap999/Hostel_OS.git
cd Hostel_OS/hostelallocation
./mvnw javafx:run       # start the app (Windows: .\mvnw javafx:run)
./mvnw test             # run the tests
./mvnw package          # build target/DIU-Hostel-OS.jar
java -jar target/DIU-Hostel-OS.jar
```

The jar can also be started by double-clicking it, if `.jar` files are linked to Java on that computer.

**Where the data is:** the database is always `hostelallocation/hostel.db`, whether the app is started from the IDE, Maven or the jar in `target/`. If the jar is copied somewhere else, `hostel.db` is kept beside it. The login page and *Settings → Backup & System* show the full path in use.

If that file does not exist yet, the app creates it with demo data: 100 rooms, 360 housed students and 16 waiting. An existing database never gets demo data. If the file cannot be opened, the app says so and stops.

**First login on a new database:** `admin` / `1234`. A database that already has admins keeps its own accounts, and `admin` / `1234` works there only if somebody registered it. The login screen shows this hint only while that password is unchanged. Change it in *Settings → Account & Security*, and create more admins in *Settings → Admin Accounts*.

**Keyboard:** `Ctrl+1` to `Ctrl+9` jump between pages. `Alt+Up` and `Alt+Down` move the selected to-do row. `Left` and `Right` browse the themes. `Enter` submits the login and room forms. Double-click the title bar to maximise.

To use a different database file: `java -Dhostel.db=path/to/file.db -jar target/DIU-Hostel-OS.jar`.

---

## Security

- Passwords are stored as salted **PBKDF2-SHA256** hashes. Accounts created by older versions (plain-text passwords) are upgraded automatically the next time they log in.
- No hard-coded login. The default `admin` account is created only when the database has no admin at all, and the dashboard warns while its default password is unchanged.
- Five failed logins lock the form for 30 seconds.
- Only a signed-in admin can create another admin. The last admin and your own account cannot be deleted.
- Every SQL statement that takes user input is a prepared statement. Multi-step changes (checkout, swap, allocation run) run in a single transaction.
- CSV exports neutralise spreadsheet formulas (`=`, `+`, `-`, `@`) so a crafted name cannot run code in Excel.

---

## Tests

`./mvnw test` runs 42 JUnit 5 tests:

- `AllocationEngineTest`: gender separation, capacity, semester balance, senior priority, best fit, maintenance, failure reasons, a custom pluggable rule for allocation and for swaps
- `DatabaseTest`: runs against a temporary SQLite file and covers demo seeding, hashing and migration, password change, checkout (a checked-out student is never re-allocated, and one that fails half way is rolled back), the swap rules, delete guards, maintenance, occupancy, trends, backup, startup on an existing or damaged file, and which file is opened
- `PasswordHasherTest`, `ValidatorTest`: hashing, input rules, CSV escaping

GitHub Actions runs them on Windows and Linux for every push and pull request.

---

## Project structure

```
Hostel_OS/
├── hostelallocation/        the Maven project
│   ├── src/main/java/       application code
│   ├── src/main/resources/  stylesheet and photos
│   └── src/test/java/       unit tests
├── docs/screenshots/
└── .github/                 build, release and issue templates
```

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md). To report a security problem, see [SECURITY.md](SECURITY.md).

## License

The source code is under the [MIT License](LICENSE). The hall photos are not covered by it and belong to their owners. This is a student project, not an official product of Daffodil International University.

## Author

**Md Mahedi Hassan**, 251-15-577, Daffodil International University · [@Thunderslap999](https://github.com/Thunderslap999)
