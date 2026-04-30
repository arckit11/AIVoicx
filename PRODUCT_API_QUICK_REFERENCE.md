# Product Catalog API - Quick Reference Guide

## 🎯 Architecture at a Glance

| Component | Old (❌ Deprecated) | New (✅ Recommended) |
|-----------|---|---|
| **Product Source** | Fake in-memory plugin | PostgreSQL database |
| **API Path** | `/api/execution/products` | `/api/v1/products` |
| **Response Format** | ExecutionLayer Product | Core ProductResponse DTO |
| **Stock Info** | Calculated in plugin | Joined from inventory table |

---

## 📚 Backend Usage

### 1. Inject the Service
```java
@RestController
public class MyController {
    private final ProductService productService;
    
    public MyController(ProductService productService) {
        this.productService = productService;
    }
}
```

### 2. Call Service Methods (Return Reactive Flux/Mono)
```java
// Get all products with stock info
productService.getAllProducts()
    .subscribe(product -> log.info("Product: {}", product.getName()));

// Get single product
productService.getProductById(UUID.fromString("550e8400-..."))
    .subscribe(product -> log.info("Found: {}", product.getName()));

// Search products
productService.searchProducts("headphones")
    .subscribe(product -> log.info("Match: {}", product.getName()));

// Filter by category
productService.getProductsByCategory("electronics")
    .subscribe(product -> log.info("Category: {}", product.getName()));
```

### 3. Use in Controller (Already Done ✅)
```java
@GetMapping("/api/v1/products")
public Flux<ProductResponse> getAllProducts() {
    return productService.getAllProducts();
}
```

---

## 🌐 Frontend Usage

### 1. Import Functions
```typescript
import { 
  fetchProducts, 
  fetchProductById, 
  fetchProductsByCategory,
  searchProducts 
} from '@/services/productService'
```

### 2. Fetch All Products
```typescript
// Simple fetch
const products = await fetchProducts()

// With loading state
const [loading, setLoading] = useState(true)
useEffect(() => {
  fetchProducts()
    .then(setProducts)
    .catch(console.error)
    .finally(() => setLoading(false))
}, [])
```

### 3. Fetch Single Product
```typescript
const product = await fetchProductById('550e8400-e29b-41d4-a716-446655440001')
if (product) {
  console.log(`${product.name}: ₹${product.price}`)
} else {
  console.log('Product not found')
}
```

### 4. Filter by Category
```typescript
const electronics = await fetchProductsByCategory('electronics')
const fashion = await fetchProductsByCategory('fashion')
```

### 5. Search Products
```typescript
// New function added!
const results = await searchProducts('wireless')

// With query from input
const handleSearch = async (query: string) => {
  const results = await searchProducts(query)
  setSearchResults(results)
}
```

### 6. Handle Product Response
```typescript
interface Product {
  id: string                  // UUID as string
  name: string               // e.g., "Wireless Headphones"
  price: number              // e.g., 8999.00
  image: string              // Generated from category
  category: string           // e.g., "electronics"
  description: string        // Full description
  availability: boolean      // true if IN_STOCK or LOW_STOCK
  stockState?: string        // "IN_STOCK" | "LOW_STOCK" | "OUT_OF_STOCK"
}
```

---

## 🗄️ Database Schema

### Product Table
```sql
-- commerce_schema.product
CREATE TABLE commerce_schema.product (
    product_id uuid PRIMARY KEY,
    name varchar NOT NULL,
    description text,
    price decimal NOT NULL,
    category varchar NOT NULL,
    attributes jsonb,
    created_at timestamp DEFAULT NOW()
)
```

### Inventory Table
```sql
-- commerce_schema.inventory
CREATE TABLE commerce_schema.inventory (
    product_id uuid PRIMARY KEY,
    stock int DEFAULT 0,
    updated_at timestamp DEFAULT NOW(),
    FOREIGN KEY (product_id) REFERENCES commerce_schema.product(product_id)
)
```

### Query Products with Stock
```sql
SELECT 
    p.product_id,
    p.name,
    p.price,
    p.category,
    COALESCE(i.stock, 0) as stock_quantity,
    CASE 
        WHEN COALESCE(i.stock, 0) = 0 THEN 'OUT_OF_STOCK'
        WHEN COALESCE(i.stock, 0) <= 10 THEN 'LOW_STOCK'
        ELSE 'IN_STOCK'
    END as stock_state
FROM commerce_schema.product p
LEFT JOIN commerce_schema.inventory i ON p.product_id = i.product_id
ORDER BY p.name
```

---

## 🔌 REST API Endpoints

### Base URL
```
http://localhost:8080/api/v1/products
```

### GET /api/v1/products
Fetch all products

**Request:**
```bash
curl http://localhost:8080/api/v1/products
```

**Response:** `200 OK`
```json
[
  {
    "id": "550e8400-e29b-41d4-a716-446655440001",
    "name": "Wireless Headphones",
    "description": "Premium noise-cancelling wireless headphones",
    "price": 8999.00,
    "category": "electronics",
    "currency": "INR",
    "imageUrl": "https://images.unsplash.com/...",
    "stockQuantity": 45,
    "stockState": "IN_STOCK"
  },
  // ... more products
]
```

### GET /api/v1/products/{id}
Fetch single product by UUID

**Request:**
```bash
curl http://localhost:8080/api/v1/products/550e8400-e29b-41d4-a716-446655440001
```

**Response:** `200 OK` or `404 Not Found`
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440001",
  "name": "Wireless Headphones",
  "description": "Premium noise-cancelling wireless headphones",
  "price": 8999.00,
  "category": "electronics",
  "currency": "INR",
  "imageUrl": "https://images.unsplash.com/...",
  "stockQuantity": 45,
  "stockState": "IN_STOCK"
}
```

### GET /api/v1/products/category/{category}
Fetch products by category

**Request:**
```bash
curl "http://localhost:8080/api/v1/products/category/electronics"
```

**Response:** `200 OK`
```json
[
  { /* product 1 */ },
  { /* product 2 */ },
  // ...
]
```

### GET /api/v1/products/search?q={query}
Search products by name or description

**Request:**
```bash
curl "http://localhost:8080/api/v1/products/search?q=wireless"
```

**Response:** `200 OK`
```json
[
  {
    "id": "550e8400-e29b-41d4-a716-446655440001",
    "name": "Wireless Headphones",
    // ...
  },
  // ... more matches
]
```

---

## ⚙️ Configuration

### Backend (Spring Boot)
```yaml
# application.yml
spring:
  r2dbc:
    url: r2dbc:postgresql://localhost:5432/voixdb
    username: ${DB_USER}
    password: ${DB_PASSWORD}
    
logging:
  level:
    com.vnova.core.commerce: DEBUG
```

### Frontend (.env)
```
VITE_CORE_BASE_URL=http://localhost:8080
VITE_PRODUCTS_BASE_URL=http://localhost:8080/api/v1/products
```

---

## 🔄 Stock State Calculation

The system automatically calculates stock state based on quantity:

| Stock Quantity | Stock State | Availability |
|---|---|---|
| 0 | `OUT_OF_STOCK` | ❌ Not available |
| 1-10 | `LOW_STOCK` | ⚠️ Limited availability |
| > 10 | `IN_STOCK` | ✅ Available |

---

## 📋 Sample Products Available

**20 sample products loaded on first startup:**

| Category | Count | Examples |
|----------|-------|----------|
| Electronics | 5 | Headphones, USB Cable, Screen Protector, Power Bank |
| Fashion | 2 | T-Shirt, Running Shoes, Winter Jacket |
| Home | 4 | Water Bottle, Desk Lamp, Knife Set, Desk Organizer |
| Beauty | 2 | Moisturizer, Hair Serum, Vitamin C |
| Sports | 2 | Yoga Mat, Dumbbells Set |
| Books | 2 | The Great Gatsby, Atomic Habits |
| Stationery | 2 | Pens Pack, Notebook |

---

## 🚀 Migration Path

### From Execution Layer (Old ❌)
```typescript
// OLD - DO NOT USE
const response = await fetch('/api/execution/products')
```

### To Core API (New ✅)
```typescript
// NEW - RECOMMENDED
const products = await fetchProducts()
// or
const response = await fetch('/api/v1/products')
```

---

## ⚡ Performance Tips

1. **Cache Results:** Frontend can cache products locally
2. **Batch Operations:** Use category/search endpoints instead of fetching all
3. **Pagination:** Future enhancement for large datasets
4. **Lazy Loading:** Load products on demand, not all at startup

---

## 🐛 Debugging

### Check if backend is responding:
```bash
curl -v http://localhost:8080/api/v1/products
```

### Check database directly:
```sql
SELECT COUNT(*) FROM commerce_schema.product;
SELECT * FROM commerce_schema.inventory;
```

### Check frontend request in browser:
```javascript
// In browser console
fetch('/api/v1/products')
  .then(r => r.json())
  .then(console.log)
  .catch(console.error)
```

### Enable detailed logs:
```yaml
logging:
  level:
    com.vnova.core.commerce: DEBUG
    org.springframework.data.r2dbc: DEBUG
    reactor.util.Loggers: DEBUG
```

---

## 📞 Support

| Issue | Solution |
|-------|----------|
| 404 Product Not Found | Verify UUID format and check database |
| Empty Results | Check if migration V13 ran successfully |
| Slow Queries | Add database indexes on `category` and `name` |
| CORS Errors | Configure CORS in Spring Security |
| Stale Data | Check inventory table was populated |

---

## ✅ Verification Checklist

- [ ] Database migration V13 completed
- [ ] Sample products inserted (20 products)
- [ ] Backend service running (port 8080)
- [ ] Frontend env vars configured
- [ ] Can fetch all products
- [ ] Can search products
- [ ] Can filter by category
- [ ] Stock state displaying correctly
- [ ] No 500 errors in logs
- [ ] Frontend calls Core API (not execution layer)

---

**Last Updated:** 2026-04-30
**Status:** ✅ Production Ready
**Version:** 1.0.0

