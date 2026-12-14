# Online Food Ordering System (Single Restaurant)

A full-stack food ordering app built with **Java + React + MySQL**.

Customers browse a menu, add items to a cart, place an order, and track it
through a status pipeline (`PENDING → PREPARING → OUT_FOR_DELIVERY → DELIVERED`).
Staff accounts can advance orders through that pipeline.

---

## Project structure

```
food-ordering-system/
├── database/
│   └── schema.sql              # tables + sample menu data
├── backend/                    # Java backend, Maven/WAR project
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/foodapp/
│       │   ├── model/          # User, MenuItem, CartItem, Order, OrderItem
│       │   ├── dao/            # UserDao, MenuDao, CartDao, OrderDao
│       │   ├── util/           # DBUtil, JsonUtil, PasswordUtil
│       │   ├── filter/         # CorsFilter
│       │   └── servlet/        # AuthServlet, MenuServlet, CartServlet, OrderServlet
│       ├── resources/db.properties
│       └── webapp/WEB-INF/web.xml
└── frontend/                   # React app (Context API, Axios, React Router)
    └── src/
        ├── api/api.js
        ├── context/AuthContext.js, CartContext.js
        ├── components/Navbar.js, ProtectedRoute.js
        └── pages/Menu.js, Cart.js, Login.js, Register.js, Orders.js, StaffPanel.js
```

---

## How the pieces fit together

- **Auth** uses cookie-based sessions. On login, the backend stores `userId`
  and `role` in the session; a session cookie is set automatically. The React
  app just needs `withCredentials: true` on Axios so that cookie rides along
  with every request. See `SessionUtil.java` and `AuthContext.js`.
- **The order status logic lives in `OrderDao.java`** (`ALLOWED_TRANSITIONS`
  map + `isValidTransition`). Even if someone calls the API directly and
  tries to jump `PENDING → DELIVERED`, the server rejects it. The frontend
  (`StaffPanel.js`) mirrors the same rules only to decide which buttons to
  show — the real enforcement is server-side.
- **Checkout is a transaction** (`OrderDao.checkout`): cart → order +
  order_items → clear cart, all committed together or rolled back together.

---

## Setup instructions

### 1. Database

```bash
mysql -u root -p < database/schema.sql
```

This creates `food_ordering_db` with `users`, `menu_items`, `cart_items`,
`orders`, `order_items`, plus sample menu items.

To create a staff account, register a normal user through the app, then run:
```sql
UPDATE users SET role = 'STAFF' WHERE email = 'staff@example.com';
```

### 2. Backend

Edit `backend/src/main/resources/db.properties` with your MySQL credentials.

```bash
cd backend
mvn clean package
```

Deploy the generated `target/food-ordering-backend.war` to a Tomcat 10+
server. Easiest way locally: drop the WAR into Tomcat's `webapps/` folder,
start Tomcat, and the API will be live at:

```
http://localhost:8080/food-ordering-backend/api/...
```

If your context path ends up different, update `BASE_URL` in
`frontend/src/api/api.js` to match.

### 3. Frontend

```bash
cd frontend
npm install
npm start
```

Runs on `http://localhost:3000` and talks to the backend via the URL
configured in `api.js`. `CorsFilter.java` on the backend is set to allow
that exact origin (`http://localhost:3000`) with credentials — update both
sides together if you change ports.

---

## API summary

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| POST | `/api/auth/register` | — | Create account, starts session |
| POST | `/api/auth/login` | — | Starts session |
| POST | `/api/auth/logout` | session | Invalidates session |
| GET | `/api/auth/me` | session | Current logged-in user |
| GET | `/api/menu` | — | List available menu items |
| GET | `/api/cart` | session | Current user's cart |
| POST | `/api/cart` | session | Add / increment item |
| PUT | `/api/cart` | session | Set exact quantity |
| DELETE | `/api/cart?menuItemId=` | session | Remove item |
| POST | `/api/orders` | session | Checkout (cart → order) |
| GET | `/api/orders` | session | My order history |
| GET | `/api/orders?all=true` | staff | All orders |
| PUT | `/api/orders/{id}/status` | staff | Advance status (validated transition) |

---

## Ideas to extend this further
- WebSockets (or Server-Sent Events) instead of polling for live order status
- Delivery address + basic geolocation
- Order cancellation window (e.g. only cancellable within 2 minutes of placing)
- Ratings/reviews per menu item
