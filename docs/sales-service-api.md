# Sales & Customer Service API (`sales-service`)

- **Base URL:** `http://localhost:8083`
- **Database:** `inventra_sales_db` (MySQL)
- **Service Name (Eureka):** `SALES-SERVICE`

## Customer Endpoints (`/api/sales/customers`)

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/api/sales/customers` | Retrieve all customers |
| `GET` | `/api/sales/customers/{id}` | Retrieve a customer by ID |
| `GET` | `/api/sales/customers/search?phone={phone}` | Search a customer by phone number |
| `GET` | `/api/sales/customers/{id}/sales` | Retrieve purchase history for a customer |
| `POST` | `/api/sales/customers` | Create a new customer (`fullName`, `phone`, `email`, `loyaltyPoints`) |
| `PUT` | `/api/sales/customers/{id}` | Update an existing customer |
| `DELETE` | `/api/sales/customers/{id}` | Delete a customer |

## Sales Endpoints (`/api/sales`)

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/api/sales` | Retrieve all sales |
| `GET` | `/api/sales/{id}` | Retrieve a sale by ID |
| `GET` | `/api/sales/{id}/receipt` | Retrieve formatted POS receipt for a sale |
| `GET` | `/api/sales/customer/{customerId}` | Retrieve all sales for a customer |
| `GET` | `/api/sales/summary` | Get total sales count and revenue summary |
| `POST` | `/api/sales` | Create a transactional POS sale (deducts stock via `INVENTORY-SERVICE`) |
