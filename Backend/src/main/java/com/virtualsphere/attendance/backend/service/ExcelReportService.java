package com.virtualsphere.attendance.backend.service;

import com.virtualsphere.attendance.backend.dto.MonthlySummary;
import com.virtualsphere.attendance.backend.model.Employee;
import com.virtualsphere.attendance.backend.service.AttendanceService.EmployeeMonth;
import com.virtualsphere.attendance.backend.service.DayCalculator.DayResult;
import com.virtualsphere.attendance.backend.service.DayCalculator.Movement;
import com.virtualsphere.attendance.backend.service.DayCalculator.Status;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

/**
 * The monthly workbook: Summary (totals per employee), Register (one letter per day), Daily Log
 * (in / out time of every day) and Going Out (every trip outside with its reason). Dates, times and
 * durations are real Excel values, so they can be sorted, filtered and added up.
 */
@Service
public class ExcelReportService {

    private static final DateTimeFormatter TITLE_MONTH = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a", Locale.ENGLISH);

    /** Cell styles, created once per workbook. */
    private static final class Styles {
        final CellStyle title, note, header, text, number, date, time, duration, center;
        final CellStyle good, warn, bad, off;

        Styles(XSSFWorkbook wb) {
            XSSFFont titleFont = wb.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 15);
            title = wb.createCellStyle();
            title.setFont(titleFont);
            XSSFFont noteFont = wb.createFont();
            noteFont.setColor(IndexedColors.GREY_50_PERCENT.getIndex());
            note = wb.createCellStyle();
            note.setFont(noteFont);

            XSSFFont white = wb.createFont();
            white.setBold(true);
            white.setColor(IndexedColors.WHITE.getIndex());
            header = filled(wb, 0x1E40AF);
            header.setFont(white);
            header.setAlignment(HorizontalAlignment.CENTER);
            header.setVerticalAlignment(VerticalAlignment.CENTER);
            header.setWrapText(true);

            text = bordered(wb);
            number = centered(wb, "0");
            date = centered(wb, "dd-mmm-yyyy");
            time = centered(wb, "hh:mm AM/PM");
            duration = centered(wb, "[h]:mm");
            center = centered(wb, "General");
            good = filled(wb, 0xDCFCE7);
            warn = filled(wb, 0xFFEDD5);
            bad = filled(wb, 0xFEE2E2);
            off = filled(wb, 0xE5E7EB);
        }

        private static XSSFCellStyle bordered(XSSFWorkbook wb) {
            XSSFCellStyle s = wb.createCellStyle();
            s.setBorderBottom(BorderStyle.THIN);
            s.setBorderTop(BorderStyle.THIN);
            s.setBorderLeft(BorderStyle.THIN);
            s.setBorderRight(BorderStyle.THIN);
            short grey = IndexedColors.GREY_25_PERCENT.getIndex();
            s.setBottomBorderColor(grey);
            s.setTopBorderColor(grey);
            s.setLeftBorderColor(grey);
            s.setRightBorderColor(grey);
            return s;
        }

        private static XSSFCellStyle centered(XSSFWorkbook wb, String format) {
            XSSFCellStyle s = bordered(wb);
            s.setAlignment(HorizontalAlignment.CENTER);
            s.setDataFormat(wb.createDataFormat().getFormat(format));
            return s;
        }

        private static XSSFCellStyle filled(XSSFWorkbook wb, int rgb) {
            XSSFCellStyle s = centered(wb, "General");
            s.setFillForegroundColor(new XSSFColor(
                    new byte[]{(byte) (rgb >> 16), (byte) (rgb >> 8), (byte) rgb}, null));
            s.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            return s;
        }
    }

    public byte[] monthly(YearMonth month, List<EmployeeMonth> months) {
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Styles styles = new Styles(wb);
            summary(wb, styles, month, months);
            register(wb, styles, month, months);
            dailyLog(wb, styles, month, months);
            goingOut(wb, styles, month, months);
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void summary(XSSFWorkbook wb, Styles st, YearMonth month, List<EmployeeMonth> months) {
        Sheet sheet = sheet(wb, st, "Summary", "Attendance Summary - " + month.format(TITLE_MONTH),
                new String[]{"Employee ID", "Name", "Department", "Working Days", "Present", "Absent", "Late",
                        "Left Early", "Exit Not Recorded", "Worked on Days Off", "Times Gone Out", "Total Hours Inside",
                        "Average per Day", "Total Time Outside"},
                new int[]{13, 26, 20, 10, 10, 10, 10, 10, 11, 11, 10, 13, 11, 13});
        int r = 3;
        for (EmployeeMonth m : months) {
            MonthlySummary s = AttendanceService.summarize(m);
            Row row = sheet.createRow(r++);
            int c = employee(row, st, m.employee());
            for (int value : new int[]{s.workingDays(), s.presentDays(), s.absentDays(), s.lateDays(), s.leftEarlyDays(),
                    s.missingExitDays(), s.extraDays(), s.trips()}) {
                number(row, c++, st.number, value);
            }
            duration(row, c++, st, s.workedMinutes());
            duration(row, c++, st, s.averageMinutes());
            duration(row, c, st, s.outsideMinutes());
        }
    }

    private void register(XSSFWorkbook wb, Styles st, YearMonth month, List<EmployeeMonth> months) {
        int days = month.lengthOfMonth();
        String[] headers = new String[3 + days];
        int[] widths = new int[3 + days];
        System.arraycopy(new String[]{"Employee ID", "Name", "Department"}, 0, headers, 0, 3);
        System.arraycopy(new int[]{13, 26, 20}, 0, widths, 0, 3);
        for (int d = 1; d <= days; d++) {
            headers[2 + d] = d + "\n" + month.atDay(d).getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
            widths[2 + d] = 5;
        }
        Sheet sheet = sheet(wb, st, "Register", "Attendance Register - " + month.format(TITLE_MONTH)
                + "     P = present, L = late, A = absent, WO = weekly off, H = holiday, + = worked on a day off",
                headers, widths);
        int r = 3;
        for (EmployeeMonth m : months) {
            Row row = sheet.createRow(r++);
            int c = employee(row, st, m.employee());
            for (DayResult d : m.days()) {
                switch (d.status()) {
                    case PRESENT -> text(row, c, d.dayOff() ? st.off : st.good, d.dayOff() ? "P+" : "P");
                    case LATE -> text(row, c, st.warn, "L");
                    case ABSENT -> text(row, c, st.bad, "A");
                    case WEEKLY_OFF -> text(row, c, st.off, "WO");
                    case HOLIDAY -> text(row, c, st.off, "H");
                    default -> text(row, c, st.center, "");
                }
                c++;
            }
        }
    }

    private void dailyLog(XSSFWorkbook wb, Styles st, YearMonth month, List<EmployeeMonth> months) {
        Sheet sheet = sheet(wb, st, "Daily Log", "Daily In / Out Times - " + month.format(TITLE_MONTH),
                new String[]{"Date", "Day", "Employee ID", "Name", "Department", "Status", "In Time", "Out Time",
                        "Hours Inside", "Time Outside", "Late By", "Left Early By", "Remarks"},
                new int[]{13, 8, 13, 26, 20, 13, 12, 12, 10, 10, 9, 10, 44});
        int r = 3;
        for (EmployeeMonth m : months) {
            for (DayResult d : m.days()) {
                if (d.status() == Status.NOT_COUNTED) {
                    continue;
                }
                Row row = sheet.createRow(r++);
                date(row, 0, st, d.date());
                text(row, 1, st.center, d.date().getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH));
                employee(row, 2, st, m.employee());
                text(row, 5, switch (d.status()) {
                    case PRESENT -> st.good;
                    case LATE -> st.warn;
                    case ABSENT -> st.bad;
                    case WEEKLY_OFF, HOLIDAY -> st.off;
                    default -> st.center;
                }, statusText(d.status()));
                time(row, 6, st, d.firstIn());
                time(row, 7, st, d.lastOut());
                duration(row, 8, st, d.workedMinutes());
                duration(row, 9, st, d.outsideMinutes());
                duration(row, 10, st, d.lateMinutes());
                duration(row, 11, st, d.earlyMinutes());
                text(row, 12, st.text, remarks(d));
            }
        }
        filter(sheet, r, 12);
    }

    private void goingOut(XSSFWorkbook wb, Styles st, YearMonth month, List<EmployeeMonth> months) {
        Sheet sheet = sheet(wb, st, "Going Out", "Going Out During Office Hours - " + month.format(TITLE_MONTH),
                new String[]{"Date", "Employee ID", "Name", "Department", "Went Out", "Came Back", "Time Outside",
                        "Reason"},
                new int[]{13, 13, 26, 20, 12, 14, 12, 50});
        int r = 3;
        for (EmployeeMonth m : months) {
            for (DayResult d : m.days()) {
                for (Movement x : d.movements()) {
                    Row row = sheet.createRow(r++);
                    date(row, 0, st, d.date());
                    employee(row, 1, st, m.employee());
                    time(row, 4, st, x.outAt());
                    if (x.backAt() != null) {
                        time(row, 5, st, x.backAt());
                        duration(row, 6, st, x.minutes());
                    } else {
                        text(row, 5, st.center, x.kind() == DayCalculator.MovementKind.OUT_NOW ? "Still out"
                                : "Did not return");
                        text(row, 6, st.center, "");
                    }
                    text(row, 7, st.text, x.reason());
                }
            }
        }
        filter(sheet, r, 7);
    }

    // ---- Building blocks -----------------------------------------------------------

    private static Sheet sheet(XSSFWorkbook wb, Styles st, String name, String title, String[] headers, int[] widths) {
        Sheet sheet = wb.createSheet(name);
        Cell titleCell = sheet.createRow(0).createCell(0);
        titleCell.setCellValue(title);
        titleCell.setCellStyle(st.title);
        Cell noteCell = sheet.createRow(1).createCell(0);
        noteCell.setCellValue("Virtualsphere Attendance System - created " + LocalDateTime.now().format(STAMP));
        noteCell.setCellStyle(st.note);
        Row header = sheet.createRow(2);
        header.setHeightInPoints(32);
        for (int i = 0; i < headers.length; i++) {
            text(header, i, st.header, headers[i]);
            sheet.setColumnWidth(i, widths[i] * 256);
        }
        sheet.createFreezePane(0, 3);
        sheet.getPrintSetup().setLandscape(true);
        sheet.getPrintSetup().setPaperSize(PrintSetup.A4_PAPERSIZE);
        sheet.getPrintSetup().setFitHeight((short) 0);
        sheet.setFitToPage(true);
        sheet.setRepeatingRows(CellRangeAddress.valueOf("3:3"));
        return sheet;
    }

    private static void filter(Sheet sheet, int endRow, int lastColumn) {
        if (endRow > 3) {
            sheet.setAutoFilter(new CellRangeAddress(2, endRow - 1, 0, lastColumn));
        }
    }

    private static int employee(Row row, Styles st, Employee e) {
        return employee(row, 0, st, e);
    }

    /** Writes ID, name and department from column {@code c}; returns the next free column. */
    private static int employee(Row row, int c, Styles st, Employee e) {
        text(row, c, st.text, e.getEmployeeCode());
        text(row, c + 1, st.text, e.getFullName());
        text(row, c + 2, st.text, e.getDepartment());
        return c + 3;
    }

    private static void text(Row row, int c, CellStyle style, String value) {
        Cell cell = row.createCell(c);
        cell.setCellStyle(style);
        cell.setCellValue(value == null ? "" : value);
    }

    private static void number(Row row, int c, CellStyle style, double value) {
        Cell cell = row.createCell(c);
        cell.setCellStyle(style);
        cell.setCellValue(value);
    }

    private static void date(Row row, int c, Styles st, LocalDate value) {
        Cell cell = row.createCell(c);
        cell.setCellStyle(st.date);
        cell.setCellValue(value);
    }

    private static void time(Row row, int c, Styles st, LocalDateTime value) {
        if (value == null) {
            text(row, c, st.center, "");
        } else {
            number(row, c, st.time, value.toLocalTime().toSecondOfDay() / 86400.0);
        }
    }

    /** Minutes as an Excel duration; blank for none. */
    private static void duration(Row row, int c, Styles st, Integer minutes) {
        if (minutes == null || minutes == 0) {
            text(row, c, st.center, "");
        } else {
            number(row, c, st.duration, minutes / 1440.0);
        }
    }

    private static String statusText(Status status) {
        return switch (status) {
            case PRESENT -> "Present";
            case LATE -> "Late";
            case ABSENT -> "Absent";
            case WEEKLY_OFF -> "Weekly off";
            case HOLIDAY -> "Holiday";
            case NOT_IN -> "Not in yet";
            case NOT_COUNTED -> "";
        };
    }

    private static String remarks(DayResult d) {
        StringBuilder sb = new StringBuilder();
        if (d.holiday() != null) {
            sb.append(d.holiday()).append(". ");
        }
        if (d.exitMissing()) {
            sb.append("Exit not recorded. ");
        }
        d.movements().stream().map(Movement::reason).filter(x -> x != null && !x.isBlank())
                .forEach(x -> sb.append(x).append(". "));
        return sb.toString().replace("..", ".").trim();
    }
}
