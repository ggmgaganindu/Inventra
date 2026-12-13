# INVENTRA Test Case Sheet

## Scope and setup

Run requests through the local API Gateway at `http://localhost:8080`. Start the gateway, Eureka, and the required backend services with their databases initialized. Select `INVENTRA Local` in Postman and log in before running authenticated cases.

The repository currently has no `documentation/` directory (the tracked API reference is `docs/sales-service-api.md`; `../documentation` contains only a diagrams directory). The auth-user service has no controller implementation, and inventory/procurement service implementations and contracts are not present. Their paths and example fields below are starter conventions based on the gateway routes and should be aligned with the service APIs when implemented. The current sales service also does not integrate with inventory, so POS stock-deduction cases are acceptance coverage and will not pass until that integration exists. For role checks, use an account with the stated role and an endpoint restricted to the other role.

## Test cases

| ID | Area | Priority | Preconditions / data | Steps | Expected result |
|---|---|---:|---|---|---|
| AUTH-001 | Authentication - missing token | High | Gateway is running; no `jwt_token` is set. | Send `GET /api/inventory` without an `Authorization` header. | Response is `401 Unauthorized`; protected data is not returned. |
| AUTH-002 | Authentication - invalid or expired token | High | Gateway is running; use a malformed or expired JWT. | Send `GET /api/inventory` with `Authorization: Bearer <invalid-token>`. | Response is `401 Unauthorized`; request is rejected. |
| AUTH-003 | Authorization - insufficient role | High | Have a valid `ROLE_STAFF` token and an endpoint requiring `ROLE_ADMIN` (for example an admin-only employee operation). | Send the request with the staff token. | Response is `403 Forbidden`; no privileged operation is performed. |
| AUTH-004 | Authorization - allowed role | Medium | Have a valid token with the role required by the endpoint. | Send the protected request with the valid token. | Request succeeds with the documented success status and permitted response. |
| INV-001 | Inventory - create | High | Authorized inventory user; unique SKU `TEST-001`. | `POST /api/inventory` with a product having quantity `12`, reorder level `5`, price `10.00`, and a future expiry date. | Response is `201 Created`; created product data and identifier are returned. |
| INV-002 | Inventory - read | High | Product from INV-001 exists. | `GET /api/inventory/{id}`. | Response is `200 OK`; returned product matches the created product. |
| INV-003 | Inventory - update | High | Product from INV-001 exists. | `PUT /api/inventory/{id}` changing its name or price. | Response is `200 OK`; subsequent read returns the updated value. |
| INV-004 | Inventory - delete | Medium | Product from INV-001 exists and is not needed by another case. | `DELETE /api/inventory/{id}`, then read it again. | Delete returns the documented success status; subsequent read returns `404 Not Found`. |
| ALERT-001 | Low-stock alert | High | Create one product below its reorder level and one product above it. | `GET /api/inventory/low-stock`. | Response is `200 OK`; the below-threshold product appears and the above-threshold product does not. |
| ALERT-002 | Expiry alert | High | Create products expiring inside and outside the configured alert window. | `GET /api/inventory/expiry-alerts`. | Response is `200 OK`; products inside the configured window appear, while products outside it do not. |
| POS-001 | Sale stock deduction | Critical | Product has stock `12`; valid token; product is available for sale. | Create a sale for quantity `3`; read the product stock afterward. | Sale returns `201 Created`; stock changes from `12` to `9` exactly once and the sale records quantity `3`. |
| POS-002 | Oversell rollback | Critical | After POS-001, product stock is `9`; capture sale count/summary and stock before the attempt. | Attempt a sale for quantity `10`; read stock and sale count afterward. | Request returns `400 Bad Request`; stock remains `9`, and no sale or partial sale items are persisted. |
