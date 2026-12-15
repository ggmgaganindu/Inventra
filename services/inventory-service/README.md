# INVENTRA inventory service

Open pom.xml as a Maven project in IntelliJ IDEA with JDK 17 or 21. Run InventoryTest using the green arrow or run `mvn test`. The three tests use H2 with the project schema and disable Eureka.

For normal operation, start MySQL on localhost port 3306 and Eureka on port 8761. Set DB_USER and DB_PASSWORD in the IntelliJ run configuration for InventoryServiceApplication. The account needs access to inventra_inventory_db and permission to create missing tables. Start the application on port 8082.

## API examples

Use JSON for POST and PUT requests under /api/inventory. Create a category with POST /categories and {"name":"Dairy"}. Use its returned id for categoryId in POST /products.

```json
{"sku":"MILK-1","productName":"Milk","categoryId":1,"costPrice":100,"sellingPrice":125,"stockQuantity":5,"reorderLevel":2,"expiryDate":"2026-12-18"}
```

Use GET /products/search?q=milk or GET /products/expiring-soon. For both categories and products, GET lists records and GET, PUT or DELETE with /{id} operates on one record.

Sales sends a negative delta and procurement sends a positive delta to PUT /products/{id}/adjust-stock?delta=-3. A successful adjustment returns the product. Insufficient stock returns HTTP 400. GET /notifications/unread lists alerts and PATCH /notifications/{id}/read acknowledges one.

## Report draft

A stock adjustment locks the product row until the transaction finishes. Two sales therefore cannot both reserve the same remaining units. The service rejects an adjustment that would make stock negative. When an adjustment leaves stock at or below the reorder level, it records an unread alert in the same transaction. Staff can review the alert before ordering more. The expiry view lists products from today through day seven, earliest first, so staff can prioritise those items for sale and avoid unnecessary replenishment. Each product has one expiry date, so tracking separate batches would require an additional batch record.

