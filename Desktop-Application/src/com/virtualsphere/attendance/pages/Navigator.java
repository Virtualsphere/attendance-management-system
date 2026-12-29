package com.virtualsphere.attendance.pages;

/** Lets one page send the user to another. Implemented by the main window. */
public interface Navigator {

	String DASHBOARD = "dashboard";
	String ATTENDANCE = "attendance";
	String MONTHLY = "monthly";
	String EMPLOYEES = "employees";
	String OFFICE = "office";
	String DOOR = "door";
	String USERS = "users";
	String SETTINGS = "settings";

	void showPage(String key);

	/** Opens Daily Attendance for today with the given filter (see {@link AttendancePage#FILTERS}). */
	void showAttendance(String filter);
}
