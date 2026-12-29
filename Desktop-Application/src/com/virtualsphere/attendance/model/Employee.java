package com.virtualsphere.attendance.model;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/** A registered employee ({@code /api/employees}). */
public record Employee(Long id, String employeeCode, String fullName, String department, String designation, String phone,
		String email, String epc, LocalDate joiningDate, boolean active, LocalDate leftOn) {

	public static Employee from(Map<?, ?> m) {
		return new Employee(Fields.lng(m, "id"), Fields.str(m, "employeeCode"), Fields.str(m, "fullName"),
				Fields.str(m, "department"), Fields.str(m, "designation"), Fields.str(m, "phone"), Fields.str(m, "email"),
				Fields.str(m, "epc"), Fields.localDate(m, "joiningDate"), Fields.bool(m, "active"),
				Fields.localDate(m, "leftOn"));
	}

	public Map<String, Object> toRequest() {
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("employeeCode", employeeCode);
		body.put("fullName", fullName);
		body.put("department", department);
		body.put("designation", designation);
		body.put("phone", phone);
		body.put("email", email);
		body.put("epc", epc);
		body.put("joiningDate", joiningDate == null ? null : joiningDate.toString());
		body.put("active", active);
		return body;
	}
}
