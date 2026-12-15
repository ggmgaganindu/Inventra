package lk.inventra.procurement.report;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class ReportDtos {
    private ReportDtos() {}

    public record DailySales(LocalDate from, LocalDate to, long salesCount, BigDecimal revenue,
                             List<DailySalesRow> days) {}

    public record DailySalesRow(LocalDate date, long salesCount, BigDecimal revenue) {}

    public record ProfitMargin(LocalDate from, LocalDate to, long salesCount, long salesWithKnownCost,
                               long salesUsingCurrentCost, long salesWithMissingCost, BigDecimal revenue,
                               BigDecimal revenueWithKnownCost, BigDecimal costOfGoodsSold,
                               BigDecimal grossProfit, BigDecimal marginPercent, List<MarginOpportunity> opportunities) {}

    public record MarginOpportunity(long productId, String productName, BigDecimal unitCost,
                                    BigDecimal sellingPrice, BigDecimal marginPercent) {}

    public record InventoryValuation(int totalProducts, long totalUnits, BigDecimal totalCostValue,
                                     BigDecimal potentialRetailValue, List<InventoryRow> products) {}

    public record InventoryRow(long productId, String productName, int stockQuantity, BigDecimal costPrice,
                               BigDecimal sellingPrice, BigDecimal costValue, BigDecimal potentialRetailValue) {}

    public record DashboardSummary(BigDecimal revenue, long salesCount, long lowStockCount, int totalProducts) {}
}
