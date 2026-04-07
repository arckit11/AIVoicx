package com.vnova.execution.plugin.data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.stereotype.Repository;

import com.vnova.execution.plugin.model.Product;
import com.vnova.execution.plugin.model.StockState;

/**
 * In-memory product repository with 42+ deterministic fake products.
 * ✓ DETERMINISM CONFIRMED: All products use fixed data, no randomization
 * ✓ MULTI-CATEGORY SUPPORT: Each product can have multiple categories
 * ✓ STOCK STATE TRACKING: Products have stock quantity and calculated state
 * ✓ SCOPED: Only accessible via FakeProductCatalogPlugin, not externally exposed
 */
@Repository
public class InMemoryProductRepository {
    
    private final Map<String, Product> productMap;
    
    public InMemoryProductRepository() {
        this.productMap = initializeProducts();
    }
    
    private Map<String, Product> initializeProducts() {
        Map<String, Product> products = new LinkedHashMap<>();
        
        // ==================== ELECTRONICS (20,000 - 150,000 INR) ====================
        products.put("PROD001", new Product("PROD001", "Apple iPhone 14 Pro", "Electronics",
            new BigDecimal("129999"), "High-performance flagship smartphone with A16 Bionic chip, advanced camera system with ProMotion display",
            Arrays.asList("electronics", "smartphones", "premium"), 5, 
            "https://fakecdn.com/products/apple-iphone-14-pro.jpg", "INR"));
        
        products.put("PROD002", new Product("PROD002", "Samsung 55-inch 4K Smart TV", "Electronics",
            new BigDecimal("54999"), "Crystal UHD 4K Smart TV with HDR10+ and built-in streaming apps for immersive entertainment",
            Arrays.asList("electronics", "televisions", "home-entertainment"), 0,
            "https://fakecdn.com/products/samsung-55-4k-tv.jpg", "INR"));  // OUT_OF_STOCK
        
        products.put("PROD003", new Product("PROD003", "Sony WH-1000XM5 Headphones", "Electronics",
            new BigDecimal("29999"), "Premium wireless noise-cancelling headphones with industry-leading sound quality and 30-hour battery",
            Arrays.asList("electronics", "audio", "accessories"), 8,
            "https://fakecdn.com/products/sony-wh1000xm5-headphones.jpg", "INR"));
        
        products.put("PROD004", new Product("PROD004", "Dell XPS 13 Laptop", "Electronics",
            new BigDecimal("119999"), "Ultra-thin powerful laptop with Intel i7 processor, 16GB RAM, 512GB SSD storage",
            Arrays.asList("electronics", "laptops", "computers"), 2,
            "https://fakecdn.com/products/dell-xps-13-laptop.jpg", "INR"));  // LOW_STOCK
        
        products.put("PROD005", new Product("PROD005", "GoPro Hero 11 Action Camera", "Electronics",
            new BigDecimal("44999"), "4K/60fps action camera with advanced stabilization for extreme sports and adventures",
            Arrays.asList("electronics", "cameras", "action-sports"), 6,
            "https://fakecdn.com/products/gopro-hero-11.jpg", "INR"));
        
        products.put("PROD006", new Product("PROD006", "Samsung Galaxy Buds Pro", "Electronics",
            new BigDecimal("15999"), "True wireless earbuds with active noise cancellation and premium sound quality",
            Arrays.asList("electronics", "audio", "earbuds"), 12,
            "https://fakecdn.com/products/samsung-galaxy-buds-pro.jpg", "INR"));
        
        products.put("PROD007", new Product("PROD007", "Realme 11 Pro+ Smartphone", "Electronics",
            new BigDecimal("37999"), "Mid-range powerhouse with 120Hz display, 108MP camera, and fast charging",
            Arrays.asList("electronics", "smartphones", "mid-range"), 0,
            "https://fakecdn.com/products/realme-11-pro-plus.jpg", "INR"));  // OUT_OF_STOCK
        
        products.put("PROD008", new Product("PROD008", "Xiaomi Mi Smart Watch", "Electronics",
            new BigDecimal("12999"), "Feature-rich smartwatch with AMOLED display, fitness tracking, and 14-day battery life",
            Arrays.asList("electronics", "wearables", "fitness-tracker"), 9,
            "https://fakecdn.com/products/xiaomi-mi-smart-watch.jpg", "INR"));
        
        products.put("PROD009", new Product("PROD009", "HP Pavilion Gaming Laptop", "Electronics",
            new BigDecimal("89999"), "Gaming laptop with RTX 3060 GPU, Intel i7 processor, 144Hz refresh rate display",
            Arrays.asList("electronics", "gaming", "laptops"), 3,
            "https://fakecdn.com/products/hp-pavilion-gaming-laptop.jpg", "INR"));  // LOW_STOCK
        
        products.put("PROD010", new Product("PROD010", "Canon EOS M53 Mirrorless Camera", "Electronics",
            new BigDecimal("74999"), "Professional mirrorless camera with 24.2MP sensor and 4K video recording capability",
            Arrays.asList("electronics", "cameras", "photography"), 4,
            "https://fakecdn.com/products/canon-eos-m53.jpg", "INR"));  // LOW_STOCK
        
        // ==================== FASHION & APPAREL (500 - 5,000 INR) ====================
        products.put("PROD011", new Product("PROD011", "Nike Air Max Sneakers", "Fashion",
            new BigDecimal("8999"), "Iconic Air Max sneakers with cushioning technology for all-day comfort and style",
            Arrays.asList("fashion", "footwear", "shoes"), 15,
            "https://fakecdn.com/products/nike-air-max-sneakers.jpg", "INR"));
        
        products.put("PROD012", new Product("PROD012", "Adidas Originals T-Shirt", "Fashion",
            new BigDecimal("1999"), "Classic 100% cotton t-shirt with iconic three stripes design",
            Arrays.asList("fashion", "clothing", "apparel"), 0,
            "https://fakecdn.com/products/adidas-originals-tshirt.jpg", "INR"));  // OUT_OF_STOCK
        
        products.put("PROD013", new Product("PROD013", "Levi's 501 Jeans", "Fashion",
            new BigDecimal("4499"), "Classic denim jeans with timeless design and superior comfort",
            Arrays.asList("fashion", "clothing", "denim"), 7,
            "https://fakecdn.com/products/levis-501-jeans.jpg", "INR"));
        
        products.put("PROD014", new Product("PROD014", "Puma Running Shorts", "Fashion",
            new BigDecimal("1799"), "Lightweight moisture-wicking sports shorts for active lifestyle",
            Arrays.asList("fashion", "sportswear", "shorts"), 20,
            "https://fakecdn.com/products/puma-running-shorts.jpg", "INR"));
        
        products.put("PROD015", new Product("PROD015", "Tommy Hilfiger Jacket", "Fashion",
            new BigDecimal("5999"), "Premium casual jacket with signature Tommy Hilfiger styling and quality materials",
            Arrays.asList("fashion", "outerwear", "jackets"), 2,
            "https://fakecdn.com/products/tommy-hilfiger-jacket.jpg", "INR"));  // LOW_STOCK
        
        products.put("PROD016", new Product("PROD016", "Fossil Leather Watch", "Fashion",
            new BigDecimal("7999"), "Elegant leather strap watch with chronograph and water resistance",
            Arrays.asList("fashion", "accessories", "watches"), 5,
            "https://fakecdn.com/products/fossil-leather-watch.jpg", "INR"));
        
        products.put("PROD017", new Product("PROD017", "Ray-Ban Wayfarer Sunglasses", "Fashion",
            new BigDecimal("4999"), "Classic iconic sunglasses with UV protection and premium quality lenses",
            Arrays.asList("fashion", "accessories", "eyewear"), 8,
            "https://fakecdn.com/products/rayban-wayfarer-sunglasses.jpg", "INR"));
        
        // ==================== HOME & FURNITURE (1,000 - 20,000 INR) ====================
        products.put("PROD018", new Product("PROD018", "Wooden Study Table with Storage", "Home",
            new BigDecimal("14999"), "Spacious wooden desk with storage drawers and elegant design for productive work",
            Arrays.asList("home", "furniture", "office"), 3,
            "https://fakecdn.com/products/wooden-study-table.jpg", "INR"));  // LOW_STOCK
        
        products.put("PROD019", new Product("PROD019", "Ergonomic Office Chair", "Home",
            new BigDecimal("19999"), "Premium office chair with lumbar support, mesh back, and adjustable height for comfort",
            Arrays.asList("home", "furniture", "office"), 0,
            "https://fakecdn.com/products/ergonomic-office-chair.jpg", "INR"));  // OUT_OF_STOCK
        
        products.put("PROD020", new Product("PROD020", "King Size Bed Frame", "Home",
            new BigDecimal("24999"), "Solid wood bed frame with storage space and modern aesthetic design",
            Arrays.asList("home", "furniture", "bedroom"), 2,
            "https://fakecdn.com/products/king-size-bed-frame.jpg", "INR"));  // LOW_STOCK
        
        products.put("PROD021", new Product("PROD021", "LED Smart Ceiling Light", "Home",
            new BigDecimal("3999"), "WiFi-enabled smart ceiling light with color changing and dimming features",
            Arrays.asList("home", "lighting", "smart-home"), 11,
            "https://fakecdn.com/products/led-smart-ceiling-light.jpg", "INR"));
        
        products.put("PROD022", new Product("PROD022", "Modular Kitchen Rack", "Home",
            new BigDecimal("5999"), "Stainless steel modular kitchen rack for organized storage and space efficiency",
            Arrays.asList("home", "kitchen", "storage"), 6,
            "https://fakecdn.com/products/modular-kitchen-rack.jpg", "INR"));
        
        products.put("PROD023", new Product("PROD023", "Wall Mount TV Stand", "Home",
            new BigDecimal("8999"), "Adjustable wall-mounted TV stand compatible with 32-55 inch televisions",
            Arrays.asList("home", "entertainment", "tv-stands"), 9,
            "https://fakecdn.com/products/wall-mount-tv-stand.jpg", "INR"));
        
        products.put("PROD024", new Product("PROD024", "Anti-Slip Door Mat", "Home",
            new BigDecimal("899"), "PVC door mat with anti-slip backing and water-absorbing properties",
            Arrays.asList("home", "accessories", "doormats"), 0,
            "https://fakecdn.com/products/anti-slip-door-mat.jpg", "INR"));  // OUT_OF_STOCK
        
        // ==================== BEAUTY & PERSONAL CARE (200 - 3,000 INR) ====================
        products.put("PROD025", new Product("PROD025", "Lakme Lipstick Shade Ruby Red", "Beauty",
            new BigDecimal("399"), "Long-lasting moisturizing lipstick with vibrant color and smooth application",
            Arrays.asList("beauty", "makeup", "lips"), 18,
            "https://fakecdn.com/products/lakme-lipstick-ruby-red.jpg", "INR"));
        
        products.put("PROD026", new Product("PROD026", "Dove Moisturizing Body Lotion", "Beauty",
            new BigDecimal("299"), "Dermatologist-recommended body lotion for soft and hydrated skin",
            Arrays.asList("beauty", "skincare", "body-care"), 0,
            "https://fakecdn.com/products/dove-body-lotion.jpg", "INR"));  // OUT_OF_STOCK
        
        products.put("PROD027", new Product("PROD027", "LOreal Paris Hair Serum", "Beauty",
            new BigDecimal("599"), "Professional hair serum with argan oil for smooth and shiny hair",
            Arrays.asList("beauty", "haircare", "serums"), 5,
            "https://fakecdn.com/products/loreal-paris-hair-serum.jpg", "INR"));
        
        products.put("PROD028", new Product("PROD028", "Mamaearth Natural Sunscreen SPF 30", "Beauty",
            new BigDecimal("499"), "Non-toxic mineral sunscreen with natural ingredients for daily UV protection",
            Arrays.asList("beauty", "skincare", "suncare"), 12,
            "https://fakecdn.com/products/mamaearth-sunscreen.jpg", "INR"));
        
        products.put("PROD029", new Product("PROD029", "Philips Electric Toothbrush", "Beauty",
            new BigDecimal("2799"), "Smart electric toothbrush with 31,000 oscillations per minute for effective cleaning",
            Arrays.asList("beauty", "personal-care", "oral-hygiene"), 4,
            "https://fakecdn.com/products/philips-electric-toothbrush.jpg", "INR"));  // LOW_STOCK
        
        products.put("PROD030", new Product("PROD030", "Himalaya Neem Face Wash", "Beauty",
            new BigDecimal("189"), "Natural neem-based face wash for clear and healthy skin",
            Arrays.asList("beauty", "skincare", "face-wash"), 25,
            "https://fakecdn.com/products/himalaya-neem-facewash.jpg", "INR"));
        
        // ==================== SPORTS & OUTDOORS (1,000 - 25,000 INR) ====================
        products.put("PROD031", new Product("PROD031", "Decathlon Yoga Mat", "Sports",
            new BigDecimal("1499"), "Non-slip 6mm yoga mat with carrying strap for comfortable practice",
            Arrays.asList("sports", "fitness", "yoga"), 14,
            "https://fakecdn.com/products/decathlon-yoga-mat.jpg", "INR"));
        
        products.put("PROD032", new Product("PROD032", "Trek Mountain Bicycle", "Sports",
            new BigDecimal("24999"), "High-performance mountain bike with 21-speed gears and disc brakes",
            Arrays.asList("sports", "cycling", "bikes"), 0,
            "https://fakecdn.com/products/trek-mountain-bicycle.jpg", "INR"));  // OUT_OF_STOCK
        
        products.put("PROD033", new Product("PROD033", "Powermax Dumbbells Set 20kg", "Sports",
            new BigDecimal("4999"), "Adjustable dumbbells set with professional-grade build quality",
            Arrays.asList("sports", "fitness", "weights"), 6,
            "https://fakecdn.com/products/powermax-dumbbells-20kg.jpg", "INR"));
        
        products.put("PROD034", new Product("PROD034", "Camping Tent 4 Person", "Sports",
            new BigDecimal("7999"), "Lightweight waterproof camping tent for outdoor adventures",
            Arrays.asList("sports", "outdoors", "camping"), 3,
            "https://fakecdn.com/products/camping-tent-4person.jpg", "INR"));  // LOW_STOCK
        
        products.put("PROD035", new Product("PROD035", "ProForm Treadmill", "Sports",
            new BigDecimal("44999"), "Motorized treadmill with built-in programs and heart rate monitoring",
            Arrays.asList("sports", "fitness", "home-gym"), 1,
            "https://fakecdn.com/products/proform-treadmill.jpg", "INR"));  // LOW_STOCK
        
        products.put("PROD036", new Product("PROD036", "Decathlon Swimming Goggles", "Sports",
            new BigDecimal("899"), "Comfortable anti-fog swimming goggles with UV protection",
            Arrays.asList("sports", "water-sports", "swimming"), 22,
            "https://fakecdn.com/products/decathlon-swimming-goggles.jpg", "INR"));
        
        // ==================== BOOKS (200 - 1000 INR) ====================
        products.put("PROD037", new Product("PROD037", "Atomic Habits by James Clear", "Books",
            new BigDecimal("599"), "Bestselling guide to building good habits and breaking bad ones for personal growth",
            Arrays.asList("books", "self-help", "productivity"), 10,
            "https://fakecdn.com/products/atomic-habits.jpg", "INR"));
        
        products.put("PROD038", new Product("PROD038", "The Alchemist by Paulo Coelho", "Books",
            new BigDecimal("399"), "Inspiring philosophical novel about a shepherd's journey to discover personal legend",
            Arrays.asList("books", "fiction", "philosophy"), 8,
            "https://fakecdn.com/products/the-alchemist.jpg", "INR"));
        
        products.put("PROD039", new Product("PROD039", "Wings of Fire Series Book", "Books",
            new BigDecimal("299"), "Popular fantasy series for young readers with dragons and adventure",
            Arrays.asList("books", "fiction", "fantasy", "young-adult"), 0,
            "https://fakecdn.com/products/wings-of-fire-book.jpg", "INR"));  // OUT_OF_STOCK
        
        products.put("PROD040", new Product("PROD040", "The Midnight Library by Matt Haig", "Books",
            new BigDecimal("499"), "Contemporary novel about infinite possibilities and second chances in life",
            Arrays.asList("books", "fiction", "contemporary"), 5,
            "https://fakecdn.com/products/midnight-library.jpg", "INR"));
        
        // ==================== PREMIUM EDGE CASE: Very Expensive Product ====================
        products.put("PROD041", new Product("PROD041", "Dyson V15 Robot Vacuum Cleaner", "Electronics",
            new BigDecimal("149999"), "Flagship AI-powered robot vacuum with advanced filtration and app control",
            Arrays.asList("electronics", "home-appliances", "premium"), 1,
            "https://fakecdn.com/products/dyson-v15-robot-vacuum.jpg", "INR"));  // LOW_STOCK - Very Expensive
        
        // ==================== BUDGET EDGE CASE: Very Cheap Product ====================
        products.put("PROD042", new Product("PROD042", "Plastic Pen Set Pack of 5", "Stationery",
            new BigDecimal("99"), "Economy pack of ballpoint pens for everyday writing needs",
            Arrays.asList("stationery", "office-supplies", "accessories"), 50,
            "https://fakecdn.com/products/plastic-pen-set-5pack.jpg", "INR"));
        
        return products;
    }
    
    /**
     * ✓ DETERMINISM: Returns consistent ordered list
     */
    public List<Product> findAll() {
        return new ArrayList<>(productMap.values());
    }
    
    /**
     * ✓ DETERMINISM: ID-based lookup is deterministic
     */
    public Optional<Product> findById(String productId) {
        return Optional.ofNullable(productMap.get(productId));
    }
    
    /**
     * ✓ DETERMINISM: Category filter produces consistent results
     * Filters by single category value in product.category field
     */
    public List<Product> findByCategory(String category) {
        return productMap.values().stream()
            .filter(p -> p.getCategory().equalsIgnoreCase(category))
            .collect(Collectors.toList());
    }
    
    /**
     * ✓ DETERMINISM: Multi-category filter produces consistent results
     * Filters by any matching category in product.categories list
     */
    public List<Product> findByCategoryMulti(String category) {
        String lowerCategory = category.toLowerCase();
        return productMap.values().stream()
            .filter(p -> p.getCategories() != null && 
                        p.getCategories().stream()
                            .anyMatch(c -> c.equalsIgnoreCase(lowerCategory)))
            .collect(Collectors.toList());
    }
    
    /**
     * ✓ DETERMINISM: Case-insensitive name/description search is deterministic
     */
    public List<Product> searchByName(String query) {
        String lowerQuery = query.toLowerCase();
        return productMap.values().stream()
            .filter(p -> p.getName().toLowerCase().contains(lowerQuery) || 
                        p.getDescription().toLowerCase().contains(lowerQuery))
            .collect(Collectors.toList());
    }
    
    /**
     * ✓ DETERMINISM: Stock state filter produces consistent results
     */
    public List<Product> findByStockState(StockState stockState) {
        return productMap.values().stream()
            .filter(p -> p.getStockState() == stockState)
            .collect(Collectors.toList());
    }
    
    /**
     * Add a new product to the repository.
     */
    public void addProduct(Product product) {
        if (product != null && product.getId() != null) {
            productMap.put(product.getId(), product);
        }
    }
    
    /**
     * Update an existing product in the repository.
     * Only updates if product with that ID exists.
     */
    public void updateProduct(String productId, Product updated) {
        if (productId != null && updated != null && productMap.containsKey(productId)) {
            productMap.put(productId, updated);
        }
    }
    
    /**
     * Delete a product from the repository by ID.
     * Returns true if product was deleted, false if not found.
     */
    public boolean deleteProduct(String productId) {
        return productMap.remove(productId) != null;
    }
    
    /**
     * Update stock quantity for a product.
     * Automatically recalculates stock state based on quantity.
     */
    public void updateStockQuantity(String productId, int quantity) {
        Optional<Product> product = findById(productId);
        product.ifPresent(p -> p.setStockQuantity(quantity));
    }
}
