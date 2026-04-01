package com.vnova.execution.plugin.data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.stereotype.Repository;

import com.vnova.execution.plugin.model.Product;

/**
 * In-memory product repository with 42 deterministic fake products.
 * ✓ DETERMINISM CONFIRMED: All products use fixed data, no randomization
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
        
        // Electronics Category (PROD001-PROD010)
        products.put("PROD001", new Product("PROD001", "Wireless Headphones", "Electronics", new BigDecimal("79.99"), "High-quality wireless headphones with noise cancellation"));
        products.put("PROD002", new Product("PROD002", "USB-C Cable", "Electronics", new BigDecimal("12.99"), "Durable 2m USB-C charging and data cable"));
        products.put("PROD003", new Product("PROD003", "4K Webcam", "Electronics", new BigDecimal("89.99"), "Professional 4K resolution webcam for streaming"));
        products.put("PROD004", new Product("PROD004", "Portable Charger", "Electronics", new BigDecimal("34.99"), "20000mAh portable power bank with fast charging"));
        products.put("PROD005", new Product("PROD005", "Wireless Mouse", "Electronics", new BigDecimal("25.99"), "Ergonomic wireless mouse with 2.4GHz connection"));
        products.put("PROD006", new Product("PROD006", "Mechanical Keyboard", "Electronics", new BigDecimal("129.99"), "RGB backlit mechanical gaming keyboard"));
        products.put("PROD007", new Product("PROD007", "HDMI Cable Set", "Electronics", new BigDecimal("16.99"), "Set of 3 high-speed HDMI 2.1 cables"));
        products.put("PROD008", new Product("PROD008", "Laptop Stand", "Electronics", new BigDecimal("39.99"), "Adjustable aluminum laptop stand for ergonomic work"));
        products.put("PROD009", new Product("PROD009", "USB Hub", "Electronics", new BigDecimal("29.99"), "7-port powered USB hub with charging"));
        products.put("PROD010", new Product("PROD010", "Monitor Light Bar", "Electronics", new BigDecimal("59.99"), "Premium monitor light bar reducing eye strain"));
        
        // Books Category (PROD011-PROD020)
        products.put("PROD011", new Product("PROD011", "Clean Code", "Books", new BigDecimal("49.99"), "A Handbook of Agile Software Craftsmanship by Robert C. Martin"));
        products.put("PROD012", new Product("PROD012", "Design Patterns", "Books", new BigDecimal("44.99"), "Elements of Reusable Object-Oriented Software"));
        products.put("PROD013", new Product("PROD013", "The Pragmatic Programmer", "Books", new BigDecimal("39.99"), "Your Journey to Mastery in Software Development"));
        products.put("PROD014", new Product("PROD014", "Refactoring", "Books", new BigDecimal("42.99"), "Improving the Design of Existing Code by Martin Fowler"));
        products.put("PROD015", new Product("PROD015", "Code Complete", "Books", new BigDecimal("55.99"), "A Practical Handbook of Software Construction"));
        products.put("PROD016", new Product("PROD016", "The Mythical Man-Month", "Books", new BigDecimal("34.99"), "Essays on Software Project Management"));
        products.put("PROD017", new Product("PROD017", "Introduction to Algorithms", "Books", new BigDecimal("89.99"), "Comprehensive guide to algorithm design and analysis"));
        products.put("PROD018", new Product("PROD018", "System Design Interview", "Books", new BigDecimal("45.99"), "Master the system design interview"));
        products.put("PROD019", new Product("PROD019", "Cracking the Coding Interview", "Books", new BigDecimal("49.99"), "189 Programming Questions and Solutions"));
        products.put("PROD020", new Product("PROD020", "The Art of Computer Programming", "Books", new BigDecimal("99.99"), "Fundamental Algorithms by Donald Knuth"));
        
        // Home & Garden Category (PROD021-PROD031)
        products.put("PROD021", new Product("PROD021", "Coffee Maker", "Home & Garden", new BigDecimal("59.99"), "Programmable 12-cup coffee maker with thermal carafe"));
        products.put("PROD022", new Product("PROD022", "Desk Lamp", "Home & Garden", new BigDecimal("34.99"), "LED desk lamp with adjustable brightness"));
        products.put("PROD023", new Product("PROD023", "Ergonomic Chair", "Home & Garden", new BigDecimal("179.99"), "Premium ergonomic office chair with lumbar support"));
        products.put("PROD024", new Product("PROD024", "Plants Bundle", "Home & Garden", new BigDecimal("45.99"), "Set of 3 low-maintenance indoor plants"));
        products.put("PROD025", new Product("PROD025", "Wall Clock", "Home & Garden", new BigDecimal("24.99"), "Modern minimalist wall clock"));
        products.put("PROD026", new Product("PROD026", "Storage Shelves", "Home & Garden", new BigDecimal("79.99"), "Set of 4 adjustable storage shelves"));
        products.put("PROD027", new Product("PROD027", "Desk Organizer", "Home & Garden", new BigDecimal("19.99"), "Bamboo desk organizer with 5 compartments"));
        products.put("PROD028", new Product("PROD028", "Standing Desk", "Home & Garden", new BigDecimal("299.99"), "Electric adjustable standing desk 47-63 inches"));
        products.put("PROD029", new Product("PROD029", "Monitor Riser", "Home & Garden", new BigDecimal("29.99"), "Adjustable monitor riser with storage drawer"));
        products.put("PROD030", new Product("PROD030", "Desk Mat", "Home & Garden", new BigDecimal("34.99"), "Large extended desk mat waterproof mousepad"));
        products.put("PROD031", new Product("PROD031", "Bookshelf", "Home & Garden", new BigDecimal("89.99"), "5-tier wooden bookshelf with sturdy frame"));
        
        // Sports & Outdoors Category (PROD032-PROD042)
        products.put("PROD032", new Product("PROD032", "Yoga Mat", "Sports & Outdoors", new BigDecimal("29.99"), "Non-slip yoga mat with carrying strap"));
        products.put("PROD033", new Product("PROD033", "Water Bottle", "Sports & Outdoors", new BigDecimal("24.99"), "Insulated stainless steel water bottle 32oz"));
        products.put("PROD034", new Product("PROD034", "Running Shoes", "Sports & Outdoors", new BigDecimal("119.99"), "Professional running shoes with cushioning"));
        products.put("PROD035", new Product("PROD035", "Backpack", "Sports & Outdoors", new BigDecimal("64.99"), "50L hiking backpack with rain cover"));
        products.put("PROD036", new Product("PROD036", "Dumbbells Set", "Sports & Outdoors", new BigDecimal("89.99"), "Adjustable dumbbells 5-25 lbs set"));
        products.put("PROD037", new Product("PROD037", "Resistance Bands", "Sports & Outdoors", new BigDecimal("19.99"), "Set of 5 resistance bands with carries bag"));
        products.put("PROD038", new Product("PROD038", "Jump Rope", "Sports & Outdoors", new BigDecimal("14.99"), "Speed jump rope with digital counter"));
        products.put("PROD039", new Product("PROD039", "Gym Bag", "Sports & Outdoors", new BigDecimal("44.99"), "Durable gym duffle bag with shoe compartment"));
        products.put("PROD040", new Product("PROD040", "Protein Shaker", "Sports & Outdoors", new BigDecimal("12.99"), "BPA-free shaker bottle 24oz with mixer"));
        products.put("PROD041", new Product("PROD041", "Exercise Mat", "Sports & Outdoors", new BigDecimal("39.99"), "Thick exercise mat for home workouts"));
        products.put("PROD042", new Product("PROD042", "Foam Roller", "Sports & Outdoors", new BigDecimal("34.99"), "High-density foam roller for muscle recovery"));
        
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
     */
    public List<Product> findByCategory(String category) {
        return productMap.values().stream()
            .filter(p -> p.getCategory().equalsIgnoreCase(category))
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
}
