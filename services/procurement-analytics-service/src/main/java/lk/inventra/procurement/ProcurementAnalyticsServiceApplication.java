package lk.inventra.procurement;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Team entry point. Use RunDemo for a local practice session without MySQL or Eureka. */
@SpringBootApplication
public class ProcurementAnalyticsServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(ProcurementAnalyticsServiceApplication.class, args);
    }
}
