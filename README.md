# Teacher Attendance & IA Marks Portal (22CS543)

A Java web app (Servlets + JDBC) for a class teacher to:

- **Take attendance** one student at a time (Queue), with **Undo** (Stack), and save each class to the database
- **Look at and correct** past classes (Class History)
- **Enter IA1 / IA2 marks** for each subject
- **Work out who is eligible for SEE** (final exam): attendance ≥ 75% **and** IA average ≥ 40% of the IA maximum
- **List defaulters** (attendance below 75%)
- **Send an SMS** to students who are not eligible, and to their parents, using the phone numbers in the database
- **Export** reports to Excel (CSV), or save a backup on a background thread

## Java concepts used (for the viva)

| Concept | Where |
|---|---|
| Queue (FIFO) | `AttendanceSession` holds the students waiting to be called |
| Stack (LIFO) | `AttendanceSession` holds every mark, so Undo pops the latest one |
| HashMap | roll no → P/A in `AttendanceSession`; attendance and marks lookups in the DAOs |
| Stream API | `EligibilityService` and `EligibilityServlet`: filtering defaulters and not-eligible students, averages |
| Multithreading | `ReportService.saveBackupAsync` (a new `Thread`) and `NotificationService` (an `ExecutorService` sends SMS in the background) |
| JDBC | `dao/*`: PreparedStatements, a transaction when saving a class (`AttendanceDao.saveSession`) |
| Servlets, Filter, Listener | `web/*`: JSON API, `AuthFilter` for login, `AppStartupListener` creates the DB |
| HTTP client | `Fast2SmsSender` and `TwilioSmsSender` use `java.net.http.HttpClient` |
| Security | PBKDF2 password hashing (`PasswordUtil`), HTML escaping in the front end, input validation |

## Project layout

```
build.bat              build the WAR with just a JDK (no Maven)
deploy-to-tomcat.bat   copy the WAR into Tomcat and start it
dist/attendance-portal.war   ready-built app for Tomcat 9
lib/                   jars (SQLite, MySQL drivers; servlet-api in lib/provided)
.vscode/               VS Code tasks, settings and recommended extensions
pom.xml                optional Maven build
src/main/java/com/attendance/
    model/      Student, Subject, StudentReport (attendance + marks + eligibility)
    dao/        StudentDao, SubjectDao, AttendanceDao, MarksDao, NotificationDao, TeacherDao, DatabaseInitializer
    service/    AttendanceSession (Queue/Stack), AttendanceService, EligibilityService, NotificationService, ReportService
    sms/        SmsSender + MockSmsSender, Fast2SmsSender, TwilioSmsSender
    web/        Servlets (JSON API), AuthFilter, AppStartupListener
    util/       AppConfig, Db, Json, PasswordUtil
src/main/resources/
    config.properties   settings: database, eligibility rules, SMS
    schema-sqlite.sql   tables (created automatically)
    schema-mysql.sql    the same tables for MySQL
src/main/webapp/
    index.html, css/app.css, js/app.js   front end
    WEB-INF/web.xml                      servlet mappings
legacy/   the original prototype, kept for reference
```

## How to run

**See [HOW-TO-RUN.md](HOW-TO-RUN.md)** for step-by-step Tomcat 9 and VS Code instructions.

In short: you need Java 11+ and Tomcat 9. Maven is not needed.

1. `build.bat` (or **Ctrl+Shift+B** in VS Code) creates `dist\attendance-portal.war`. A ready-built copy is already included.
2. Copy it into Tomcat's `webapps` folder and start Tomcat.
3. Open **http://localhost:8080/attendance-portal/** and log in with **admin / admin123**. Then change the password (bottom left → *Change password*).

On first start the app creates `C:\Users\<you>\attendance-portal\attendance.db` with sample data: 10 students, 1 subject (22CS543), 10 past classes and IA marks.
To start over, stop Tomcat and delete that folder.

If you do have Maven, `mvn jetty:run` also works (same URL), and `mvn package` builds the WAR into `target\`.

## Database

SQLite is the default, so nothing has to be installed. To use **MySQL**:

1. Run `src/main/resources/schema-mysql.sql` in MySQL.
2. In `config.properties`, comment out the SQLite lines and fill in the MySQL ones (`db.driver`, `db.url`, `db.user`, `db.password`).

Tables: `students`, `subjects`, `class_sessions`, `attendance`, `marks`, `notifications`, `teachers`.

## Eligibility rules

Set in `config.properties`:

```
rules.attendance.min.percent=75   # below this = defaulter, not eligible
rules.ia.min.percent=40           # IA average must be >= 40% of the IA max (20 out of 50)
```

A student is **Not eligible** if either rule fails. They are **Marks pending** if IA1 or IA2 has not been entered yet.

## SMS alerts

By default `sms.provider=mock`: no real SMS is sent. Messages are only shown in the log. This is safe for demos.

To send real SMS:

1. **Replace the sample phone numbers** (90000000xx / 80000000xx) with real ones on the Students page.
2. Create a file named `config.local.properties` in the data folder `C:\Users\<you>\attendance-portal\`.
   It lives outside the project, so your keys are never shared with the code. Add one of these:

   ```
   # Fast2SMS (India) - get the API key from fast2sms.com -> Dev API
   sms.provider=fast2sms
   sms.fast2sms.apikey=YOUR_KEY
   ```
   ```
   # Twilio
   sms.provider=twilio
   sms.twilio.sid=ACxxxxxxxx
   sms.twilio.token=xxxxxxxx
   sms.twilio.from=+1xxxxxxxxxx
   ```
3. Restart the app. On the **SMS Alerts** page, review the messages, pick the students and press **Send to selected**.

The same student is not alerted twice for one subject within 24 hours (`sms.cooldown.hours`), unless you tick *Resend*.
Set `sms.notify.parent=false` to text only the student.

## API (all JSON, login required except `/api/auth`)

| Endpoint | Purpose |
|---|---|
| `GET/POST /api/auth` | who is logged in · login · logout · change password |
| `GET/POST /api/students` | list · add/edit · delete |
| `GET/POST /api/subjects` | list · add/edit · delete |
| `GET/POST /api/session` | live roll-call: start, present, absent, undo, allPresent, save, cancel |
| `GET/POST /api/history` | classes held · one class's marks · correct a mark · delete a class |
| `GET/POST /api/marks` | IA marks for a subject · save marks |
| `GET /api/eligibility` | summary, defaulters, not-eligible list |
| `GET/POST /api/notifications` | message preview + log · send alerts |
| `GET/POST /api/reports` | download CSV · save a backup on a background thread |
