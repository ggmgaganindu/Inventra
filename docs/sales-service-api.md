# Sales & Customer Service API (`sales-service`)

- **Base URL:** `http://localhost:8083`
- **Database:** `inventra_sales_db` (MySQL)
- **Service Name (Eureka):** `SALES-SERVICE`

## Customer Endpoints (`/api/customers`)

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/api/customers` | Retrieve all customers |
| `GET` | `/api/customers/{id}` | Retrieve a customer by ID |
| `GET` | `/api/customers/phone/{phone}` | Retrieve a customer by phone number |
| `POST` | `/api/customers` | Create a new customer |
| `PUT` | `/api/customers/{id}` | Update an existing customer |
| `DELETE` | `/api/customers/{id}` | Delete a customer |

## Sales Endpoints (`/api/sales`)

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/api/sales` | Retrieve all sales |
| `GET` | `/api/sales/{id}` | Retrieve a sale by ID |
| `GET` | `/api/sales/customer/{customerId}` | Retrieve all sales for a customer |
| `GET` | `/api/sales/summary` | Get total sales count and revenue summary |
| `POST` | `/api/sales` | Create a new sale transaction |

### Loyalty & Discount Rules
- Customers with **100 or more loyalty points** automatically receive a **5% discount** (unless `"redeemPoints": false`), deducting **100 points**.
- Customers earn **1 loyalty point per 10.00** spent on the final `totalAmount`.
