package com.virtualsphere.attendance.net;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.virtualsphere.attendance.AppSettings;
import com.virtualsphere.attendance.model.AppUser;
import com.virtualsphere.attendance.model.Dashboard;
import com.virtualsphere.attendance.model.DayDetail;
import com.virtualsphere.attendance.model.DayResult;
import com.virtualsphere.attendance.model.DoorInfo;
import com.virtualsphere.attendance.model.Employee;
import com.virtualsphere.attendance.model.EmployeeDay;
import com.virtualsphere.attendance.model.Fields;
import com.virtualsphere.attendance.model.Holiday;
import com.virtualsphere.attendance.model.MonthlySummary;
import com.virtualsphere.attendance.model.OfficeHours;
import com.virtualsphere.attendance.model.Session;

/** Every backend endpoint the desktop app uses, as typed calls. The desktop never touches the database itself. */
public final class BackendApi {

	private static final ApiClient CLIENT = new ApiClient(AppSettings.serverUrl());
	private static volatile Session session;

	public static ApiClient client() {
		return CLIENT;
	}

	public static Session session() {
		return session;
	}

	public static boolean isAdmin() {
		return session != null && session.isAdmin();
	}

	// ---- Auth / health --------------------------------------------------------

	public static Session login(String username, String password) throws ApiException {
		CLIENT.setToken(null);
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("username", username);
		body.put("password", password);
		Session result = Session.from(Fields.map(CLIENT.post("/api/auth/login", body)));
		CLIENT.setToken(result.token());
		session = result;
		return result;
	}

	public static void logout() {
		CLIENT.setToken(null);
		session = null;
	}

	/** True if {@code /api/health} answers UP at the given base URL. */
	public static boolean ping(String baseUrl) throws ApiException {
		ApiClient probe = new ApiClient(baseUrl);
		return "UP".equals(Fields.str(Fields.map(probe.get("/api/health", null)), "status"));
	}

	// ---- Attendance -----------------------------------------------------------

	public static Dashboard dashboard() throws ApiException {
		return Dashboard.from(Fields.map(CLIENT.get("/api/attendance/dashboard", null)));
	}

	public static List<EmployeeDay> daily(LocalDate date) throws ApiException {
		return Fields.list(CLIENT.get("/api/attendance/daily", Map.of("date", date)), EmployeeDay::from);
	}

	public static DayDetail day(long employeeId, LocalDate date) throws ApiException {
		return DayDetail.from(Fields.map(CLIENT.get("/api/attendance/employees/" + employeeId + "/day",
				Map.of("date", date))));
	}

	public static List<DayResult> month(long employeeId, YearMonth month) throws ApiException {
		return Fields.list(CLIENT.get("/api/attendance/employees/" + employeeId + "/month", Map.of("month", month)),
				DayResult::from);
	}

	public static DayDetail addPass(long employeeId, LocalDate date, LocalTime time, String reason) throws ApiException {
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("employeeId", employeeId);
		body.put("date", date.toString());
		body.put("time", time.toString());
		body.put("reason", reason);
		return DayDetail.from(Fields.map(CLIENT.post("/api/attendance/passes", body)));
	}

	public static DayDetail setReason(long passId, String reason) throws ApiException {
		return DayDetail.from(Fields.map(CLIENT.put("/api/attendance/passes/" + passId, Map.of("reason", reason))));
	}

	public static DayDetail setIgnored(long passId, boolean ignored) throws ApiException {
		return DayDetail.from(Fields.map(CLIENT.put("/api/attendance/passes/" + passId, Map.of("ignored", ignored))));
	}

	// ---- Monthly report ----------------------------------------------------------

	public static List<MonthlySummary> monthly(YearMonth month) throws ApiException {
		return Fields.list(CLIENT.get("/api/reports/monthly", Map.of("month", month)), MonthlySummary::from);
	}

	/** The Excel workbook of a month, for one employee or (null) everybody. */
	public static ApiClient.Download exportMonth(YearMonth month, Long employeeId) throws ApiException {
		Map<String, Object> query = new LinkedHashMap<>();
		query.put("month", month);
		query.put("employeeId", employeeId);
		return CLIENT.download("GET", "/api/reports/monthly/export", query, null);
	}

	// ---- Employees ----------------------------------------------------------------

	public static List<Employee> employees() throws ApiException {
		return Fields.list(CLIENT.get("/api/employees", null), Employee::from);
	}

	/** Creates the employee when it has no id yet, otherwise updates it. */
	public static Employee saveEmployee(Employee e) throws ApiException {
		Object result = e.id() == null ? CLIENT.post("/api/employees", e.toRequest())
				: CLIENT.put("/api/employees/" + e.id(), e.toRequest());
		return Employee.from(Fields.map(result));
	}

	public static void deleteEmployee(long id) throws ApiException {
		CLIENT.delete("/api/employees/" + id);
	}

	// ---- Office hours and holidays --------------------------------------------------

	public static OfficeHours officeHours() throws ApiException {
		return OfficeHours.from(Fields.map(CLIENT.get("/api/office/hours", null)));
	}

	public static List<OfficeHours> officeHoursHistory() throws ApiException {
		return Fields.list(CLIENT.get("/api/office/hours/history", null), OfficeHours::from);
	}

	public static OfficeHours saveOfficeHours(OfficeHours hours) throws ApiException {
		return OfficeHours.from(Fields.map(CLIENT.put("/api/office/hours", hours.toRequest())));
	}

	public static List<Holiday> holidays() throws ApiException {
		return Fields.list(CLIENT.get("/api/office/holidays", null), Holiday::from);
	}

	public static Holiday saveHoliday(LocalDate date, String name) throws ApiException {
		return Holiday.from(Fields.map(CLIENT.put("/api/office/holidays", Map.of("date", date.toString(), "name", name))));
	}

	public static void deleteHoliday(LocalDate date) throws ApiException {
		CLIENT.delete("/api/office/holidays/" + date);
	}

	// ---- Door reader ----------------------------------------------------------------

	public static DoorInfo door() throws ApiException {
		return DoorInfo.from(Fields.map(CLIENT.get("/api/door", null)));
	}

	public static DoorInfo newDoorUrl() throws ApiException {
		return DoorInfo.from(Fields.map(CLIENT.post("/api/door/new-url", null)));
	}

	// ---- Users --------------------------------------------------------------------

	public static List<AppUser> users() throws ApiException {
		return Fields.list(CLIENT.get("/api/users", null), AppUser::from);
	}

	/** {@code password} null or blank keeps the current one on update. */
	public static AppUser saveUser(Long id, String username, String password, String fullName, String role,
			boolean active) throws ApiException {
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("username", username);
		body.put("password", password);
		body.put("fullName", fullName);
		body.put("role", role);
		body.put("active", active);
		return AppUser.from(Fields.map(id == null ? CLIENT.post("/api/users", body) : CLIENT.put("/api/users/" + id, body)));
	}

	public static void deleteUser(long id) throws ApiException {
		CLIENT.delete("/api/users/" + id);
	}

	private BackendApi() {
	}
}
