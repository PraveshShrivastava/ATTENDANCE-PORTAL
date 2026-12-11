# How to run on any laptop (Tomcat 9 + VS Code)

You need these on the laptop:

| Software | Version | Check with |
|---|---|---|
| JDK (Java) | 11 or newer | `javac -version` in a terminal |
| Apache Tomcat | **9.x** | the folder name, e.g. `apache-tomcat-9.0.98` |
| VS Code | any | optional, for editing |

You do **not** need Maven or MySQL. The jars are already in `lib\`, and the database is a single SQLite file the app creates itself.

---

## Option A: quickest (no VS Code needed)

1. Copy **`dist\attendance-portal.war`** into Tomcat's **`webapps`** folder.
2. Start Tomcat: double-click `bin\startup.bat` inside the Tomcat folder.
3. Wait about 10 seconds, then open **http://localhost:8080/attendance-portal/**
4. Log in with **admin / admin123**.

To stop Tomcat, run `bin\shutdown.bat`.

---

## Option B: open in VS Code and run on Tomcat

1. Unzip `AttendancePortal.zip` anywhere, e.g. `D:\Projects\AttendancePortal`.
2. In VS Code: **File → Open Folder…** and pick that folder.
3. VS Code will offer to install the recommended extensions. Click **Install**. They are:
   - *Extension Pack for Java* (Microsoft)
   - *Community Server Connectors* (Red Hat), to run Tomcat from inside VS Code
4. Build the WAR: press **Ctrl+Shift+B** (this runs the *Build WAR* task, which calls `build.bat`).
   You should see `OK: dist\attendance-portal.war is ready.`

Then start it with **one** of these ways:

### B1: Using the "Deploy to Tomcat" task (simplest)
1. Open `.vscode\settings.json` and put your Tomcat folder in this line:
   ```json
   "attendance.tomcatHome": "C:\\apache-tomcat-9.0.98",
   ```
   (Use double backslashes.)
2. **Terminal → Run Task… → Deploy to Tomcat**. It builds, copies the WAR, starts Tomcat and opens the browser.
3. To stop it: **Terminal → Run Task… → Stop Tomcat**.

### B2: Using the Community Server Connectors panel
1. In the Explorer side bar, find **SERVERS** at the bottom. Right-click **Community Server Connector → Create New Server…**
2. Pick **No, use server on disk** and choose your Tomcat 9 folder.
3. Right-click the new Tomcat server → **Add Deployment** → **File** → choose `dist\attendance-portal.war`.
4. Right-click the server → **Start Server**.
5. Open **http://localhost:8080/attendance-portal/**

After you change code, press **Ctrl+Shift+B** again, then redeploy (B1: run *Deploy to Tomcat* again; B2: right-click the deployment → *Publish Server (Full)*).

---

## Where is my data?

The database is **not** stored inside Tomcat. It is stored at:

```
C:\Users\<your name>\attendance-portal\attendance.db
```

The same folder also holds `reports\` (backups) and, if you create it, `config.local.properties` (SMS API keys).

- **Start fresh:** stop Tomcat and delete that `attendance-portal` folder. Sample data comes back on the next start.
- **Move your data to another laptop:** copy that folder to the same place on the other laptop.

---

## If it does not open

| Problem | Fix |
|---|---|
| `localhost refused to connect` | Tomcat isn't running. Run `bin\startup.bat` and check its window for errors. |
| **404** at `/attendance-portal/` | The WAR isn't in `webapps`, or Tomcat hasn't unpacked it yet. Wait 10 s. Check that a folder `webapps\attendance-portal` appeared. |
| Port 8080 already in use | Another program, or another Tomcat, is using it. Close it, or change `port="8080"` in Tomcat's `conf\server.xml`. |
| Tomcat window closes immediately | `JAVA_HOME` is not set. Set it to your JDK folder, e.g. `C:\Program Files\Java\jdk-21`. |
| `javac not found` when building | Install a JDK (not just a JRE) and add its `bin` folder to PATH, then reopen VS Code. |
| Page loads but login fails | The default user is `admin` / `admin123`. If you changed the password and forgot it, delete the data folder above to reset. |
| Using Tomcat 10 or 11 | Put the WAR in `webapps-javaee` instead of `webapps`. Tomcat converts it automatically. |

Tomcat's log files are in its `logs\` folder (`catalina.<date>.log`). The app writes a line there showing where the database is.
