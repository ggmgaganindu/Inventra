package lk.inventra.procurement.api;

import java.time.LocalDate;
import lk.inventra.procurement.report.AbstractReportGenerator;
import lk.inventra.procurement.report.DailySalesReportGenerator;
import lk.inventra.procurement.report.ProfitMarginOptimizationReport;
import lk.inventra.procurement.report.ReportDtos.DailySales;
import lk.inventra.procurement.report.ReportDtos.DashboardSummary;
import lk.inventra.procurement.report.ReportDtos.InventoryValuation;
import lk.inventra.procurement.report.ReportDtos.ProfitMargin;
import lk.inventra.procurement.report.ReportService;
import lk.inventra.procurement.report.ReportWindow;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/procurement/reports")
public class ReportController {
    private final AbstractReportGenerator<DailySales> dailySales;
    private final AbstractReportGenerator<ProfitMargin> profit;
    private final ReportService reports;

    public ReportController(DailySalesReportGenerator dailySales, ProfitMarginOptimizationReport profit,
                            ReportService reports) {
        this.dailySales = dailySales;
        this.profit = profit;
        this.reports = reports;
    }

    @GetMapping("/daily-sales")
    public DailySales dailySales(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return dailySales.generateReport(ReportWindow.daily(date, from, to));
    }

    @GetMapping("/profit-margin")
    public ProfitMargin profitMargin(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return profit.generateReport(new ReportWindow(from, to));
    }

    @GetMapping("/inventory-valuation")
    public InventoryValuation inventoryValuation() {
        return reports.inventoryValuation();
    }

    @GetMapping("/dashboard-summary")
    public DashboardSummary dashboardSummary(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reports.dashboardSummary(new ReportWindow(from, to));
    }
}
