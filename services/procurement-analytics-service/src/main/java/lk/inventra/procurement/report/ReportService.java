package lk.inventra.procurement.report;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import lk.inventra.procurement.integration.RetailServices;
import lk.inventra.procurement.integration.RetailServices.Product;
import lk.inventra.procurement.integration.RetailServices.Sale;
import lk.inventra.procurement.report.ReportDtos.DashboardSummary;
import lk.inventra.procurement.report.ReportDtos.InventoryRow;
import lk.inventra.procurement.report.ReportDtos.InventoryValuation;
import org.springframework.stereotype.Service;

@Service
public class ReportService {
    private final RetailServices retail;

    public ReportService(RetailServices retail) {
        this.retail = retail;
    }

    public InventoryValuation inventoryValuation() {
        List<InventoryRow> rows = retail.products().stream().sorted(Comparator.comparingLong(Product::id))
                .map(product -> {
                    BigDecimal quantity = BigDecimal.valueOf(product.stockQuantity());
                    return new InventoryRow(product.id(), product.productName(), product.stockQuantity(),
                            product.costPrice(), product.sellingPrice(), product.costPrice().multiply(quantity),
                            product.sellingPrice().multiply(quantity));
                }).toList();
        return new InventoryValuation(rows.size(), rows.stream().mapToLong(InventoryRow::stockQuantity).sum(),
                rows.stream().map(InventoryRow::costValue).reduce(AbstractReportGenerator.ZERO_MONEY, BigDecimal::add),
                rows.stream().map(InventoryRow::potentialRetailValue)
                        .reduce(AbstractReportGenerator.ZERO_MONEY, BigDecimal::add),
                rows);
    }

    public DashboardSummary dashboardSummary(ReportWindow window) {
        List<Sale> sales = retail.sales().stream().filter(sale -> window.includes(sale.date())).toList();
        List<Product> products = retail.products();
        long lowStock = products.stream().filter(product -> product.stockQuantity() <= product.reorderLevel()).count();
        return new DashboardSummary(AbstractReportGenerator.revenue(sales), sales.size(), lowStock, products.size());
    }
}
