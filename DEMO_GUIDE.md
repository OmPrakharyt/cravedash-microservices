# 🎓 CraveDash Live Demonstration Guide (For Professor / Evaluation)
**Project ID**: PS034 — Multi-Restaurant Food Ordering & Delivery Orchestration Engine  
**Course**: 24SDCS03A – SOA Programming and Microservices  
**Team**: PS34-S-03-02 (Om Prakhar, Mradul Dixit, Abhinav Singh)

---

## ⚡ Option 1: 1-Click Interactive Console Demo (Super Fast & Impressive)
Sir ke saamne live terminal demo chalane ke liye:
1. `cravedash` folder mein jaayein.
2. Double click karein:
   ```cmd
   live-demo.bat
   ```
   *(Ya terminal mein `python live_demo.py` run karein)*
3. Yeh script har microservice ka live proof step-by-step console par dikhayegi:
   - **Step 1**: Eureka Service Registry check (All 5 services active & UP)
   - **Step 2**: Spring Cloud Gateway JWT Security (Unauthorized 401 check, then Login & JWT Generation)
   - **Step 3**: Restaurant Catalog & Menu fetch
   - **Step 4**: **Distributed Order Saga via OpenFeign** (Order Service -> Restaurant Service -> Payment Service)
   - **Step 5**: Order Lifecycle transitions (`CONFIRMED` -> `PREPARING` -> `DELIVERED`) & Payment Ledger
   - **Step 6**: Payment Idempotency guarantee (Duplicate transaction prevention)

---

## ⚡ Option 2: Postman Collection Live Testing
Postman mein live API call karke dikhane ke liye:
1. File: `c:\Users\prakh\OneDrive\Desktop\snapscore\cravedash\CraveDash_Postman_Collection.json`
2. **Postman open karein** -> Click **Import** -> Select `CraveDash_Postman_Collection.json`.
3. Collection ke andar 7 folders hain:
   1. `1. Health & Discovery` — Eureka aur Gateway Actuator checks
   2. `2. Authentication & Identity` — Register, Login (JWT token automatically save ho jata hai variables mein)
   3. `3. JWT Security Verification` — 401 without token, 200 public browsing
   4. `4. Restaurant Catalog Service` — Restaurants, Menu, Add Item, Feign Validation
   5. `5. Order Service & Feign Saga` — Place Order, Order Tracking, Status Updates
   6. `6. Payment Service & Idempotency` — Payment Process, Idempotency check
   7. `7. Error Handling & Edge Cases` — 404 tests, Invalid status checks
4. Bas **"Login"** request send kijiye, JWT token automatically save ho jayega aur baki sabhi requests seamlessly chalengi!

---

## ⚡ Option 3: Browser UI + Eureka Dashboard Demo
Sir ko visual proof dikhane ke liye:
1. **Eureka Discovery Dashboard**:  
   Open in Browser: [http://localhost:8761](http://localhost:8761)  
   *Dikhayein ki 5 microservices registered hain: `API-GATEWAY`, `AUTH-SERVICE`, `RESTAURANT-SERVICE`, `ORDER-SERVICE`, `PAYMENT-SERVICE`.*
2. **Web Portal UI**:  
   Double click: `frontend\index.html`  
   - Login as Customer: `om@cravedash.com` / `cravedash123`
   - Browse restaurants, cart me items add karein, order place karein.
   - Status tracker real-time saga animation dikhayega!
3. **Database Verification (PostgreSQL)**:  
   ```sql
   SELECT id, order_number, customer_name, status, total_amount, payment_transaction_ref FROM orders;
   SELECT id, order_id, user_id, amount, payment_method, status, transaction_reference FROM payment_transactions;
   ```
