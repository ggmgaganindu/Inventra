package lk.inventra.procurement.report;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lk.inventra.procurement.integration.RetailServices;
import lk.inventra.procurement.integration.RetailServices.Sale;
import lk.inventra.procurement.report.ReportDtos.DailySales;
import lk.inventra.procurement.report.ReportDtos.DailySalesRow;
import org.springframework.stereotype.Component;

@Component
public class DailySalesReportGenerator extends AbstractReportGenerator<DailySales> {
    public DailySalesReportGenerator(RetailServices retail) {
        super(retail);
    }

    @Override
    protected DailySales summarize(ReportWindow window, List<Sale> sales) {
        Map<LocalDate, List<Sale>> byDay = sales.stream().collect(Collectors.groupingBy(Sale::date));
        List<DailySalesRow> rows = window.from().datesUntil(window.to()).map(date -> row(byDay, date))
                .collect(Collectors.toCollection(ArrayList::new));
        rows.add(row(byDay, window.to()));
        return new DailySales(window.from(), window.to(), sales.size(), revenue(sales), List.copyOf(rows));
    }

    private DailySalesRow row(Map<LocalDate, List<Sale>> byDay, LocalDate date) {
        List<Sale> daySales = byDay.getOrDefault(date, List.of());
        return new DailySalesRow(date, daySales.size(), revenue(daySales));
    }
}
