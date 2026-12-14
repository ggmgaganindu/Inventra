package lk.inventra.procurement.report;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lk.inventra.procurement.integration.RetailServices;
import lk.inventra.procurement.integration.RetailServices.Product;
import lk.inventra.procurement.integration.RetailServices.Sale;
import lk.inventra.procurement.integration.RetailServices.SaleLine;
import lk.inventra.procurement.report.ReportDtos.MarginOpportunity;
import lk.inventra.procurement.report.ReportDtos.ProfitMargin;
import org.springframework.stereotype.Component;

@Component
public class ProfitMarginOptimizationReport extends AbstractReportGenerator<ProfitMargin> {
    private static final BigDecimal LOW_MARGIN_THRESHOLD = new BigDecimal("20.00");

    private final RetailServices retail;

    public ProfitMarginOptimizationReport(RetailServices retail) {
        super(retail);
        this.retail = retail;
    }

    @Override
    protected ProfitMargin summarize(ReportWindow window, List<Sale> sales) {
        List<Product> products = retail.products();
        Map<Long, Product> catalog = products.stream().collect(Collectors.toMap(Product::id, Function.identity()));
        BigDecimal coveredRevenue = ZERO_MONEY;
        BigDecimal totalCost = ZERO_MONEY;
        long coveredSales = 0;
        long salesUsingCurrentCost = 0;

        for (Sale sale : sales) {
            SaleCost cost = calculateCost(sale, catalog);
            if (cost != null) {
                coveredRevenue = coveredRevenue.add(sale.total());
                totalCost = totalCost.add(cost.amount());
                coveredSales++;
                if (cost.usedCurrentCost()) {
                    salesUsingCurrentCost++;
                }
            }
        }

        coveredRevenue = coveredRevenue.setScale(2, RoundingMode.HALF_UP);
        totalCost = totalCost.setScale(2, RoundingMode.HALF_UP);
        BigDecimal profit = coveredSales == 0 && !sales.isEmpty() ? null : coveredRevenue.subtract(totalCost);
        BigDecimal marginPercent = profit == null ? null : margin(profit, coveredRevenue);
        return new ProfitMargin(window.from(), window.to(), sales.size(), coveredSales, salesUsingCurrentCost,
                sales.size() - coveredSales, revenue(sales), coveredRevenue,
                profit == null ? null : totalCost, profit, marginPercent, opportunities(products));
    }

    private SaleCost calculateCost(Sale sale, Map<Long, Product> catalog) {
        if (sale.items().isEmpty()) {
            return null;
        }
        BigDecimal total = ZERO_MONEY;
        boolean usedCurrentCost = false;
        for (SaleLine line : sale.items()) {
            BigDecimal unitCost = line.unitCost();
            if (unitCost == null) {
                // The team Sales API records the selling price. Use Inventory to estimate a missing cost.
                Product product = catalog.get(line.productId());
                if (product == null) {
                    return null;
                }
                unitCost = product.costPrice();
                usedCurrentCost = true;
            }
            total = total.add(unitCost.multiply(BigDecimal.valueOf(line.quantity())));
        }
        return new SaleCost(total, usedCurrentCost);
    }

    private List<MarginOpportunity> opportunities(List<Product> products) {
        return products.stream().filter(product -> product.sellingPrice().signum() > 0)
                .map(product -> new MarginOpportunity(product.id(), product.productName(), product.costPrice(),
                        product.sellingPrice(), margin(product.sellingPrice().subtract(product.costPrice()),
                        product.sellingPrice())))
                .filter(product -> product.marginPercent().compareTo(LOW_MARGIN_THRESHOLD) < 0)
                .sorted(Comparator.comparing(MarginOpportunity::marginPercent)
                        .thenComparingLong(MarginOpportunity::productId))
                .toList();
    }

    private record SaleCost(BigDecimal amount, boolean usedCurrentCost) {}
}
