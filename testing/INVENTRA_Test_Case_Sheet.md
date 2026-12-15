# INVENTRA Wave 2 Test Case Sheet

## Setup

Run through `http://localhost:8080`. Start Eureka (`8761`), gateway (`8080`), auth (`8081`), inventory (`8082`), sales (`8083`), and procurement (`8084`) with their local MySQL databases. Sign in with `admin@inventra.com` / `Admin@123`; send `Authorization: Bearer <token>` on protected calls. Create a category and product before product dependent cases. Set each **Status** to `Pass` or `Fail` during final execution and record evidence in Notes.

## Cases

| ID | Area | Priority | Endpoint / method | Preconditions and request | Expected result | Status | Notes |
|---|---|---:|---|---|---|---|---|
| AUTH-001 | Auth login | High | `POST /api/auth/login` | `{"email":"admin@inventra.com","password":"Admin@123"}` | `200`; JSON contains a signed `token` and token metadata. | Not run | |
| AUTH-002 | Auth register | High | `POST /api/auth/register` | Unique email, password length 8+, `fullName`; e.g. `{"email":"staff@example.com","password":"ChangeMe123!","fullName":"Staff User"}` | `201`; staff account created and JWT returned. | Not run | |
| AUTH-003 | Missing token | High | `GET /api/inventory/products` | No Authorization header. | `401`; protected data is not returned. | Not run | |
| AUTH-004 | Invalid token | High | `GET /api/inventory/products` | `Authorization: Bearer invalid-token` | `401`; request rejected. | Not run | |
| INV-001 | Create category | High | `POST /api/inventory/categories` | `{"name":"Test category","description":"QA"}` | `201`; category and ID returned. | Not run | |
| INV-002 | Create product | High | `POST /api/inventory/products` | Existing category ID; unique SKU. `{"sku":"TEST-001","productName":"Test product","categoryId":1,"costPrice":6.50,"sellingPrice":10.00,"stockQuantity":12,"reorderLevel":5,"expiryDate":"2027-12-31"}` | `201`; created product and ID returned. | Not run | |
| INV-003 | Read product | High | `GET /api/inventory/products/{id}` | Product from INV-002. | `200`; product fields match creation. | Not run | |
| INV-004 | Update product | Medium | `PUT /api/inventory/products/{id}` | Same product DTO as create, with a changed name or price. | `200`; updated values returned. | Not run | |
| INV-005 | List products | High | `GET /api/inventory/products` | Valid token. | `200`; product array. | Not run | |
| INV-006 | List categories | Medium | `GET /api/inventory/categories` | Valid token. | `200`; category array. | Not run | |
| ALERT-001 | Low-stock alert | High | `GET /api/inventory/products/low-stock` | Create product at/below reorder level and one above. | `200`; only products at/below threshold appear. | Not run | |
| ALERT-002 | Expiry alert | High | `GET /api/inventory/products/expiring-soon` | Products expiring within and beyond 7 days. | `200`; only products in the next 7 days appear. | Not run | |
| POS-001 | Create sale | Critical | `POST /api/sales` | `{"paymentMethod":"CASH","items":[{"productId":1,"productName":"Test product","quantity":3,"unitPrice":10.00}]}` | `201`; sale with item, subtotal, and total returned. | Not run | |
| POS-002 | List sales | High | `GET /api/sales` | Valid token. | `200`; sales array. | Not run | |
| PROC-001 | Create supplier | High | `POST /api/procurement/suppliers` | `{"supplierName":"Example Supplies","contactPerson":"Alex Example","phone":"555-0100","email":"supplier@example.com"}` | `201`; supplier response with ID. | Not run | |
| PROC-002 | List suppliers | Medium | `GET /api/procurement/suppliers` | Valid token. | `200`; supplier array. | Not run | |
| PROC-003 | Create purchase | High | `POST /api/procurement/purchases` | `{"supplierId":1,"purchaseDate":"2026-12-15","items":[{"productId":1,"quantity":4,"unitCost":6.50}]}` | `201` for received purchase or `202` while pending; DTO includes status and items. | Not run | |
| PROC-004 | List purchases | Medium | `GET /api/procurement/purchases` | Valid token. | `200`; purchase array. | Not run | |
| RPT-001 | Dashboard summary | Medium | `GET /api/procurement/reports/dashboard-summary` | Valid token. | `200`; revenue, salesCount, lowStockCount, totalProducts. | Not run | |
| RPT-002 | Inventory valuation | Medium | `GET /api/procurement/reports/inventory-valuation` | Valid token. | `200`; product and inventory value totals. | Not run | |
| RPT-003 | Profit margin | Medium | `GET /api/procurement/reports/profit-margin` | Valid token; optional `from` and `to` ISO dates. | `200`; revenue, costs, gross profit, margin, opportunities. | Not run | |
| RPT-004 | Daily sales | Medium | `GET /api/procurement/reports/daily-sales` | Valid token; optional `date` or `from` and `to`. | `200`; daily sales totals and rows. | Not run | |
