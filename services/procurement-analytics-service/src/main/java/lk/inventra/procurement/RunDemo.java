package lk.inventra.procurement;

import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

/** Start this class in IntelliJ to practise with an in-memory database and sample stock. */
public class RunDemo {
    public static void main(String[] args) {
        ConfigurableApplicationContext app = new SpringApplicationBuilder(ProcurementAnalyticsServiceApplication.class)
                .profiles("demo")
                .run(args);

        String port = app.getEnvironment().getRequiredProperty("local.server.port");
        String api = "http://localhost:" + port + "/api/procurement";
        System.out.println();
        System.out.println("INVENTRA demo is ready. Open a link to see the data.");
        System.out.println("Dashboard  " + api + "/reports/dashboard-summary");
        System.out.println("Stock      " + api + "/reports/inventory-valuation");
        System.out.println("Profit     " + api + "/reports/profit-margin");
        System.out.println("Sales      " + api + "/reports/daily-sales");
        System.out.println("Restarting the demo resets the sample data.");
    }
}
