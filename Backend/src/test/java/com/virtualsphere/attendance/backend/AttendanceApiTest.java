package com.virtualsphere.attendance.backend;

import com.virtualsphere.attendance.backend.repository.PassRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

/** The whole flow over HTTP, with the door reader's real message format. Every test uses its own employee. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AttendanceApiTest {

    private static final AtomicInteger NEXT = new AtomicInteger(1);
    /** A past weekday, so the results do not depend on the time the tests run at. */
    private static final LocalDate DAY = lastWeekday();

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired PassRepository passes;

    private String admin;
    private String door;
    private String epc;
    private long employee;

    private static LocalDate lastWeekday() {
        LocalDate d = LocalDate.now().minusDays(3);
        while (d.getDayOfWeek() == java.time.DayOfWeek.SUNDAY) {
            d = d.minusDays(1);
        }
        return d;
    }

    @BeforeEach
    void setUp() throws Exception {
        admin = login("admin", "admin123");
        door = call(get("/api/door"), admin, null, 200).get("path").asText();
        int n = NEXT.getAndIncrement();
        epc = String.format("E2004715A7C06026A4D3%04X", n);
        employee = call(post("/api/employees"), admin, employeeBody("T" + n, epc, true), 201).get("id").asLong();
    }

    // ---- helpers -----------------------------------------------------------------

    private String login(String user, String password) throws Exception {
        return call(post("/api/auth/login"), null, Map.of("username", user, "password", password), 200)
                .get("token").asText();
    }

    private static Map<String, Object> employeeBody(String code, String epc, boolean active) {
        return Map.of("employeeCode", code, "fullName", "Test " + code, "epc", epc, "active", active,
                "joiningDate", DAY.minusDays(40).toString());
    }

    private MockHttpServletResponse raw(MockHttpServletRequestBuilder request, String token, Object body)
            throws Exception {
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        }
        return mvc.perform(request).andReturn().getResponse();
    }

    private JsonNode call(MockHttpServletRequestBuilder request, String token, Object body, int status)
            throws Exception {
        MockHttpServletResponse response = raw(request, token, body);
        assertEquals(status, response.getStatus(), response.getContentAsString());
        return json.readTree(response.getContentAsByteArray());
    }

    private String fromReader(String event, Object data) throws Exception {
        MockHttpServletResponse r = raw(post(door), null,
                Map.of("reader_name", "DOOR-01", "event_type", event, "event_data", data));
        assertEquals(200, r.getStatus());
        return r.getContentAsString();
    }

    private Map<String, Object> tag(LocalDateTime first, LocalDateTime last) {
        return Map.of("ep", epc, "bd", "", "at", 1, "rc", 3, "fq", 915250, "pt", 5, "ri", -56, "rv", 0,
                "ft", millis(first), "lt", millis(last));
    }

    private static long millis(LocalDateTime t) {
        return t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    private void walk(int hour, int minute) throws Exception {
        LocalDateTime t = DAY.atTime(hour, minute);
        fromReader("tag_read", List.of(tag(t, t)));
    }

    private JsonNode day() throws Exception {
        return call(get("/api/attendance/employees/" + employee + "/day").param("date", DAY.toString()), admin, null, 200);
    }

    // ---- tests -------------------------------------------------------------------

    @Test
    void readerProtocol() throws Exception {
        JsonNode sync = json.readTree(fromReader("sync_time_req", Map.of()));
        assertEquals("sync_time", sync.get("command_type").asText());
        assertTrue(Math.abs(System.currentTimeMillis() - sync.get("command_data").asLong()) < 5000);
        assertEquals("", fromReader("heart_beat", 1));
        assertEquals("", fromReader("tag_read", List.of()));
        assertEquals(401, raw(post("/ingest/wrong"), null, Map.of("event_type", "heart_beat")).getStatus());
        assertEquals(200, mvc.perform(post(door).content("not json")).andReturn().getResponse().getStatus());
        assertTrue(call(get("/api/door"), admin, null, 200).at("/status/online").asBoolean());
    }

    @Test
    void wholeDayThroughTheDoor() throws Exception {
        walk(9, 25);
        walk(13, 0);
        walk(14, 0);
        walk(18, 40);
        JsonNode d = day();
        assertEquals("PRESENT", d.at("/summary/day/status").asText());
        assertEquals(DAY + "T09:25:00", d.at("/summary/day/firstIn").asText());
        assertEquals(DAY + "T18:40:00", d.at("/summary/day/lastOut").asText());
        assertEquals(60, d.at("/summary/day/outsideMinutes").asInt());
        assertEquals("OUT", d.at("/passes/1/direction").asText());

        long tripId = d.at("/summary/day/movements/0/passId").asLong();
        JsonNode updated = call(put("/api/attendance/passes/" + tripId), admin, Map.of("reason", "Client meeting"), 200);
        assertEquals("Client meeting", updated.at("/summary/day/movements/0/reason").asText());
        assertEquals("admin", updated.at("/passes/1/editedBy").asText());
    }

    @Test
    void standingAtTheDoorIsOneWalk() throws Exception {
        LocalDateTime t = DAY.atTime(9, 30);
        for (int s = 0; s <= 300; s += 20) {
            fromReader("tag_read", List.of(tag(t.plusSeconds(s), t.plusSeconds(s))));
        }
        // the reader repeats its last message after a reconnect
        fromReader("tag_read", List.of(tag(t.plusSeconds(300), t.plusSeconds(300))));
        fromReader("tag_read", List.of(tag(t.plusSeconds(100), t.plusSeconds(100))));
        assertEquals(1, day().get("passes").size());
        walk(9, 40);
        assertEquals(2, day().get("passes").size());
    }

    @Test
    void outageRecordHoldsTwoWalks() throws Exception {
        fromReader("tag_read", List.of(tag(DAY.atTime(9, 30), DAY.atTime(12, 0))));
        assertEquals(2, day().get("passes").size());
    }

    @Test
    void unsetReaderClockUsesArrivalTime() throws Exception {
        Map<String, Object> read = new java.util.HashMap<>(tag(DAY.atTime(9, 0), DAY.atTime(9, 0)));
        read.put("ft", 9000);
        read.put("lt", 9000);
        fromReader("tag_coming", List.of(read));
        LocalDateTime at = passes.findFirstByEmployeeIdAndSourceOrderByPassTimeDesc(employee,
                com.virtualsphere.attendance.backend.model.Pass.Source.READER).orElseThrow().getPassTime();
        assertTrue(at.isAfter(LocalDateTime.now().minusMinutes(1)));
    }

    @Test
    void addingAndIgnoringPassesCorrectsTheDay() throws Exception {
        walk(9, 30);
        walk(14, 0); // came back from lunch, but going out was missed
        assertEquals("OUT", day().at("/passes/1/direction").asText());
        JsonNode d = call(post("/api/attendance/passes"), admin, Map.of("employeeId", employee, "date", DAY.toString(),
                "time", "13:00", "reason", "Lunch"), 200);
        assertEquals("IN", d.at("/passes/2/direction").asText());
        assertEquals("Lunch", d.at("/summary/day/movements/0/reason").asText());

        d = call(put("/api/attendance/passes/" + d.at("/passes/2/id").asLong()), admin, Map.of("ignored", true), 200);
        assertEquals(3, d.get("passes").size());
        assertTrue(d.at("/passes/2/direction").isNull());
        assertEquals(DAY + "T13:00:00", d.at("/summary/day/lastOut").asText());
    }

    @Test
    void passAfterMidnightBelongsToTheDayBefore() throws Exception {
        walk(9, 30);
        LocalDateTime night = DAY.plusDays(1).atTime(0, 40);
        fromReader("tag_read", List.of(tag(night, night)));
        assertEquals(night.toString() + ":00", day().at("/summary/day/lastOut").asText());
    }

    @Test
    void tagsAreUniqueUntilTheOwnerLeaves() throws Exception {
        String message = call(post("/api/employees"), admin, employeeBody("X" + employee, epc, true), 409)
                .get("message").asText();
        assertTrue(message.contains("already registered"));
        String code = "T-old" + employee;
        call(put("/api/employees/" + employee), admin, employeeBody(code, epc, false), 200);
        call(post("/api/employees"), admin, employeeBody("X" + employee, epc.toLowerCase(), true), 201);
    }

    @Test
    void viewerCanLookButNotChange() throws Exception {
        call(post("/api/users"), admin, Map.of("username", "boss" + employee, "password", "boss123", "role", "VIEWER",
                "active", true), 201);
        String boss = login("boss" + employee, "boss123");
        call(get("/api/attendance/dashboard"), boss, null, 200);
        assertEquals(200, raw(get("/api/reports/monthly/export").param("month", "2026-12"), boss, null).getStatus());
        call(get("/api/door"), boss, null, 403);
        call(get("/api/users"), boss, null, 403);
        call(post("/api/employees"), boss, employeeBody("B1", "AABB", true), 403);
        call(put("/api/attendance/passes/1"), boss, Map.of("ignored", true), 403);
        call(get("/api/attendance/dashboard"), null, null, 401);
    }

    @Test
    void lastAdminCannotBeRemoved() throws Exception {
        long id = 0;
        for (JsonNode u : call(get("/api/users"), admin, null, 200)) {
            id = u.get("username").asText().equals("admin") ? u.get("id").asLong() : id;
        }
        call(put("/api/users/" + id), admin, Map.of("username", "admin", "role", "VIEWER", "active", true), 400);
    }

    @Test
    void officeHoursAreValidated() throws Exception {
        Map<String, Object> body = Map.of("inTime", "18:00", "outTime", "09:00", "graceMinutes", 10,
                "weeklyOffs", List.of("SUNDAY"), "repeatSeconds", 60, "dayStartsAt", "04:00");
        call(put("/api/office/hours"), admin, body, 400);
        assertEquals("09:30:00", call(get("/api/office/hours"), admin, null, 200).get("inTime").asText());
    }

    @Test
    void monthlyExcel() throws Exception {
        walk(9, 55);
        walk(13, 0);
        walk(14, 30);
        walk(18, 30);
        MockHttpServletResponse r = raw(get("/api/reports/monthly/export").param("month", YearMonth.from(DAY).toString())
                .param("employeeId", String.valueOf(employee)), admin, null);
        assertEquals(200, r.getStatus());
        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(r.getContentAsByteArray()))) {
            assertEquals(4, wb.getNumberOfSheets());
            assertEquals(1, wb.getSheet("Summary").getRow(3).getCell(6).getNumericCellValue()); // late
            assertEquals("L", wb.getSheet("Register").getRow(3).getCell(2 + DAY.getDayOfMonth()).getStringCellValue());
            assertEquals(90 / 1440.0, wb.getSheet("Going Out").getRow(3).getCell(6).getNumericCellValue(), 1e-9);
        }
        call(get("/api/reports/monthly").param("month", "2026-13"), admin, null, 400);
    }
}
