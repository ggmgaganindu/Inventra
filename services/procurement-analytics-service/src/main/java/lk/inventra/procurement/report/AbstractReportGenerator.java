package lk.inventra.procurement.report;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import lk.inventra.procurement.integration.RetailServices;
import lk.inventra.procurement.integration.RetailServices.Sale;

public abstract class AbstractReportGenerator<T> {
    static final BigDecimal ZERO_MONEY = BigDecimal.ZERO.setScale(2);

    private final RetailServices retail;

    protected AbstractReportGenerator(RetailServices retail) {
        this.retail = retail;
    }

    // Every report uses the same date filter. Each subclass decides how to summarize those sales.
    public final T generateReport(ReportWindow window) {
        List<Sale> sales = retail.sales().stream().filter(sale -> window.includes(sale.date())).toList();
        return summarize(window, sales);
    }

    protected abstract T summarize(ReportWindow window, List<Sale> sales);

    static BigDecimal revenue(List<Sale> sales) {
        return sales.stream().map(Sale::total).reduce(ZERO_MONEY, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
    }

    static BigDecimal margin(BigDecimal profit, BigDecimal revenue) {
        return revenue.signum() == 0 ? null
                : profit.movePointRight(2).divide(revenue, 2, RoundingMode.HALF_UP);
    }
}
