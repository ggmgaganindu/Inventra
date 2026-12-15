package lk.inventra.procurement.report;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import lk.inventra.procurement.api.ApiException;
import org.springframework.http.HttpStatus;

public record ReportWindow(LocalDate from, LocalDate to) {
    public ReportWindow {
        if (from != null && to != null && from.isAfter(to)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "from must be on or before to.");
        }
    }

    public static ReportWindow daily(LocalDate date, LocalDate from, LocalDate to) {
        if (date != null) {
            if (from != null || to != null) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Use date or from/to for the daily sales report.");
            }
            return new ReportWindow(date, date);
        }
        LocalDate end = to == null ? LocalDate.now() : to;
        LocalDate start = from == null ? end.minusDays(6) : from;
        ReportWindow window = new ReportWindow(start, end);
        if (ChronoUnit.DAYS.between(start, end) >= 366) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Daily sales supports up to 366 days per request.");
        }
        return window;
    }

    boolean includes(LocalDate date) {
        return (from == null || !date.isBefore(from)) && (to == null || !date.isAfter(to));
    }
}
