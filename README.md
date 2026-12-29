# Virtualsphere Attendance System

Employees carry an RFID tag. The reader at the door sends every tag to the server, which stores the
in time, the out time and every trip outside. The desktop application is for the admin and the boss.

| Folder | What it is |
|---|---|
| `Backend/` | Server (Java 17+, Spring Boot), port **8090** |
| `Desktop-Application/` | Windows application (Java 21, Swing) |

## 1. Start the server

Build it once (this also runs the tests):

    cd Backend
    mvn package

Then start it from the `Backend` folder, always from the same folder, because the `data` folder is created where you start it:

| Use | Command |
|---|---|
| Try it with sample employees | `java -jar target/virtualsphere-attendance-backend.jar --spring.profiles.active=demo` |
| Real use, no MySQL needed | `java -jar target/virtualsphere-attendance-backend.jar --spring.profiles.active=h2` |
| Real use with MySQL | `java -jar target/virtualsphere-attendance-backend.jar` |

For MySQL set `DB_USERNAME` and `DB_PASSWORD` first (default `root` / `root`). The database
`virtualsphere_attendance` is created on the first start. Other settings: `DB_URL`, `SERVER_PORT`, `APP_TIMEZONE`.

The server must stay on during the day. With `h2`, back up the `Backend/data` folder.

## 2. Start the desktop application

Run `Desktop-Application/build-exe.bat` (needs JDK 21+), then open
`Desktop-Application/dist/VirtualsphereAttendance/VirtualsphereAttendance.exe`.
To install it on another PC, copy the whole `VirtualsphereAttendance` folder; Java is included.
On another PC, click **Change** on the sign-in window and enter `http://<server PC address>:8090`.

| Login | Can do |
|---|---|
| `admin` / `admin123` | Everything. **Change this password after the first sign-in.** |
| `boss` / `boss123` (demo only) | See and export everything, change nothing |

For real use, create the boss's login under **App Users** as a viewer.

## 3. Set it up

1. **Office Hours**: in time, out time, minutes allowed before "late", weekly off and holidays.
2. **Employees > Register Employee**: connect the UDR105 by USB, place the tag on it, scan, fill in the details and save.
3. **Door Reader**: choose the server's network address, press **Copy URL** and enter the URL in the
   reader's auto mode (HTTP), with Tag Data, Heartbeat and Time Synchronization on. The page shows the
   steps, and shows **Online** when the reader reports.

The door reader must be able to reach the server PC: give that PC a fixed IP address and allow incoming
TCP port 8090 in Windows Firewall. Treat the URL as a password; **New URL** replaces it.

## 4. Every day

- **Dashboard**: who is inside, outside, late or not in.
- **Daily Attendance > Details / Reason**: all entries and exits of one employee; enter the reason for
  going out, add a missed entry or ignore a wrong one.
- **Monthly Report > Export to Excel**: sheets Summary, Register, Daily Log and Going Out.

## How in and out are decided

There is one gate, so the reader cannot see the direction. The first pass of the day is **in**, the second
**out**, the third **in**, and so on.

- If the reader misses a tag, in and out are swapped for that employee for the rest of the day. Add the
  missed pass in Details and the whole day is corrected.
- Repeated reads count as one pass until the tag has been away for 60 seconds (adjustable in Office Hours).
  Someone who goes out and returns faster than that is not recorded.
- Place the antenna so that it reads people walking through, not people sitting near the door.
