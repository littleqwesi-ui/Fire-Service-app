# Fire Service Incident Reporting System

A desktop application for a fire and rescue service, written in Java Swing.
Dispatchers use it to log emergency calls and send units. Officers record progress and write the final report. Managers see response times and trends.
It needs only the JDK, with no extra libraries and no database setup.

## Features

| Area | What you can do |
|------|-----------------|
| **Sign-in and roles** | Three roles: Administrator, Dispatcher and Firefighter/Officer. Each sees only the screens and buttons they are allowed to use. Passwords are stored as salted PBKDF2 hashes. Five wrong attempts lock an account for 30 seconds. New and reset accounts must choose their own password at first sign-in. |
| **Fire on the start screen** | Flames burn behind the welcome card. Each wrong administrator password makes them flare higher, and they stay big until you are in. Choosing the staff door, or signing in correctly, sends a friendly firefighter running in to wave and put the fire out before the dashboard opens. |
| **Splash and start screen** | A 3-second splash screen with a pulsing logo and friendly loading messages opens the program. The start screen greets you by time of day, shows live status, fades its parts in one by one, and a single welcoming card keeps the sign-in out of the way. |
| **Separate portals** | The start screen has two doors. **Staff** (dispatchers and officers) open the Operations portal with one click: no username or password. **Administrators** sign in to the Administration portal. The **Administration** portal has a system dashboard (staff accounts, fleet status, incidents and response time over 30 days, items needing attention) plus User Management and fleet editing. The **Operations** portal (dispatchers and officers) has the live dashboard with active incidents and the unit status board, and no admin screens. |
| **Staff dashboard** | Active incidents (most serious first), incidents awaiting dispatch, units available, and the average response time over 30 days. A live unit status board shows where every engine is. Refreshes every 30 seconds. |
| **New Incident** | A four-step call-taking wizard: **Location** (address, area, landmark and a map pin), **Emergency** (caller, one-click incident type and severity buttons, people trapped), **Details** (description, up to 6 photos, units to dispatch) and **Review** before logging. Severity is suggested from the incident type, fields show red messages as you type, and a confirmation screen gives the reference number with a one-click PDF export. Units are suggested automatically from the incident type. You can log and dispatch in one click. |
| **Map of Ghana** | The offline map opens on Ghana. It shows an approximate outline of the country, the names of the 16 regions and the fire stations as red dots (hover a dot to see its name and region). Click to drop a pin, or paste coordinates such as `5.6037, -0.1870`. The latitude and longitude are saved with the incident, shown on its detail page, and printed in the report. |
| **Regions and fire stations** | When a pin is dropped, the **nearest fire station** and its **region** are filled in automatically and joined to the pin by a dashed line with the distance in km. You can change the region or station from the lists, or choose them without a pin. The call is saved with its region and responding station, a line is added to the timeline, and units based at that station are suggested first. Statistics show incidents **by region**. |
| **Notify station** | After logging (and from any incident page) **Notify station** prepares a ready-to-send alert: incident number, type, severity, address, map link, distance, people trapped and caller. Copy it into a phone call, SMS, WhatsApp or email. The program cannot send messages by itself. |
| **Photos** | Attach pictures (JPG, PNG, GIF, BMP) when logging a call. They are shrunk and saved in `data/photos`, shown as thumbnails on the incident page (click to enlarge), and included in the reports. |
| **Alerts** | Logging a **High** or **Critical** incident flashes a red banner across the top of the window and beeps. A High/Critical call that is still undispatched two minutes later raises the banner again. Alerts appear inside this program only: there is no SMS or email. |
| **Incident workflow** | Reported → Dispatched → On Scene → Under Control → Closed. Each step records its time automatically, so response times are calculated for you. You can send more units, mark late units as arrived, release units, add notes to a timeline, or cancel a hoax or duplicate call before arrival. |
| **Post-incident report** | Required to close an incident: cause, injuries, fatalities, estimated damage, officer in charge, and a final report. Closing releases all units automatically. |
| **Incidents register** | Search and filter by status, type and period. Sortable columns. Export to CSV for Excel or Google Sheets. |
| **Incident report** | Exports a real **PDF** report for any incident (call details, map pin, response times, photos, post-incident report and timeline), or a printable HTML page if you prefer. |
| **Units & Stations** | The fleet with live status. Dispatchers can take a unit out of service. Admins can add, edit and remove units. |
| **Statistics** | Totals, average response, closure rate, injuries, fatalities, estimated damage, a monthly chart, and breakdowns by type and cause, for a chosen period. |
| **User Management** (admin) | Add staff, change roles, disable accounts, rename usernames, and reset passwords. |
| **My Account** | Anyone can change their own username (password required) and password. |

## Requirements

- **JDK 17 or newer** (21 LTS recommended). To check, run `java -version` in a terminal.
- **IntelliJ IDEA** (Community Edition is free).

## Run it in IntelliJ IDEA

1. Unzip the project.
2. Choose **File → Open…**, select the `FireServiceIRS` folder (the one containing `src`), and click **Open**. If asked, choose **Trust Project**.
3. If a yellow bar says *"Project JDK is not defined"*, click **Setup SDK** and pick JDK 17 or newer. You can also use **File → Project Structure → Project → SDK** (choose **Download JDK…** if you have none).
4. Pick the **FireServiceIRS** run configuration in the top-right dropdown and press the green **▶ Run** button. You can also right-click `src/com/fireservice/Main.java` and choose **Run 'Main.main()'**.

Without an IDE, double-click `run.bat` on Windows, or run `./run.sh` on macOS or Linux.

## First sign-in (administrator)

Staff need no account. Only the administrator signs in. Actions taken from the staff door are logged as "Duty Staff".

The first run creates three demo accounts. Each must choose a new password the first time it signs in.

| Username | Password | Role |
|----------|----------|------|
| admin | Admin@123 | Administrator: everything, including users and units |
| dispatcher | Dispatch@123 | Dispatcher: logs calls, dispatches and cancels |
| officer | Officer@123 | Firefighter/Officer: updates progress, adds notes, closes incidents |

## Fire stations and regions

The stations are listed in `src/com/fireservice/service/GhanaStations.java`, one line per station: name, region, latitude, longitude. The list is a **starter set with town-centre positions, not the official register**. Replace it with the real stations and their exact positions from the Ghana National Fire Service, and add more stations to improve routing. The region names are in `model/GhanaRegion.java`. The Ghana outline on the map is approximate (`MapPicker.java`) and region borders are not drawn. When a region is picked from a pin, it is the region of the nearest station, so near a regional border choose the right one by hand.

New installations start with a demo fleet based in Takoradi, Sekondi and Tarkwa (Western Region) and example incidents there. Units are linked to stations by the station's name, so use the same name (for example `Takoradi Fire Station`) when you add or edit a unit on the Units page.

## Data

Everything is saved in the `data` folder next to the project:

| File | Contents |
|------|----------|
| `incidents.db` | All incidents with their timelines and reports |
| `units.db` | The fleet and each unit's status |
| `users.db` | Accounts (password hashes only) |
| `photos/` | Attached incident photos, one folder per incident |

Older `incidents.db` files (without map pins, photos, regions or stations) still load without any conversion.

- **Sample data.** The first run fills the system with about 25 example incidents from the last six months, so the dashboard and statistics have something to show. To start with an empty system, close the app and delete the `data` folder. On the next start, only the fleet and demo accounts are recreated, plus the sample incidents again. To stop sample data permanently, remove the line `if (firstRun) SampleData.load(incidents);` from `Main.java`.
- **Forgot the admin password?** Delete `data/users.db`. The demo accounts are recreated on the next start, and incidents are not affected.
- The files are plain text, but don't edit them by hand. Each field is encoded so that commas and line breaks typed by users can't break the file.

## Project structure

```
src/com/fireservice/
├── Main.java                  starts the app, loads data, first-run sample data
├── model/                     Incident, Unit, User, TimelineEntry + enums
│                              (IncidentType, Severity, IncidentStatus, UnitType,
│                               UnitStatus, Cause, Role - Role holds the permissions)
├── data/                      file storage: IncidentRepository, UnitRepository,
│                              UserRepository, Codec (the file format)
├── service/
│   ├── IncidentService        ALL workflow rules (dispatch, on scene, close, cancel...)
│   ├── AuthService            sign-in, password hashing, user management
│   ├── Statistics             figures for the dashboard and Statistics screen
│   ├── GhanaStations          the fire station list, nearest-station search
│   ├── StationNotice          the alert text for a station
│   ├── Exporter               CSV export, HTML and PDF incident reports
│   ├── SimplePdf              small built-in PDF writer (no libraries needed)
│   ├── PhotoStore             reads, shrinks and saves incident photos
│   └── SampleData             example incidents for a first run
└── ui/                        AppFrame (sign-in, picks the portal by role), Portal (shared shell),
                               AdminPortal + AdminDashboardPanel (administrators),
                               StaffPortal + StaffDashboardPanel (dispatchers/officers),
                               Swing screens (one class per page) + Theme, Icons,
                               UI helpers, RoundButton, RoundedPanel, BarChart
```

The screens never change data directly. They call `IncidentService` or `AuthService`, which check the rules and save. To move to MySQL or SQLite, only the three classes in `data/` need replacing.

## Ideas for extending it

- Move storage to MySQL or SQLite with JDBC (only the `data/` package changes).
- Show real street-map tiles behind the pin (needs an internet connection and a tile provider).
- Draw real region boundaries (needs a Ghana regions boundary file) so the region is found exactly, not from the nearest station.
- Send the station alert automatically by SMS or email (needs a gateway such as an SMS provider).
- Edit stations from inside the program instead of in `GhanaStations.java`.
- Track equipment and hydrant inspections.
- Send an SMS or email to the duty officer when a Critical incident is logged (the on-screen alert already exists).
- Add JUnit tests for `IncidentService` and `AuthService`.

> This is a learning project. A real emergency-service system would also need a central server,
> backups, audit logging, encryption of stored data, and accreditation for live operational use.
