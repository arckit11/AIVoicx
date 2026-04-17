import { PRODUCTS } from '../data';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/execution';

function buildAuthHeaders(): HeadersInit {
  const token = localStorage.getItem('vnova_auth_token');
  return token ? { Authorization: `Bearer ${token}` } : {};
}

// Map category to Unsplash search term
function getImageUrlForProduct(_productName: string, category: string): string {
  const categoryImageMap: Record<string, string> = {
    'electronics': 'https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&q=80&w=800',
    'fashion': 'https://images.unsplash.com/photo-1505857336902-78a63ab60908?auto=format&fit=crop&q=80&w=800',
    'home': 'https://images.unsplash.com/photo-1556909114-f6e7ad7d3136?auto=format&fit=crop&q=80&w=800',
    'beauty': 'https://images.unsplash.com/photo-1596462502278-af242a95ab23?auto=format&fit=crop&q=80&w=800',
    'sports': 'https://images.unsplash.com/photo-1461896836934-ffe607ba8211?auto=format&fit=crop&q=80&w=800',
    'books': 'https://images.unsplash.com/photo-1512820790803-83ca734da794?auto=format&fit=crop&q=80&w=800',
    'stationery': 'https://images.unsplash.com/photo-1577720643272-265a57ca5b9f?auto=format&fit=crop&q=80&w=800',
  };
  
  // Use category-specific image
  const lowerCategory = (category || 'electronics').toLowerCase();
  return categoryImageMap[lowerCategory] || categoryImageMap['electronics'];
}

export interface BackendProduct {
  id: string;
  name: string;
  description: string;
  price: number;
  currency: string;
  category: string;
  categories?: string[];
  imageUrl: string;
  stockState: string;
  stockQuantity: number;
}

export interface Product {
  id: string;
  name: string;
  price: number;
  image: string;
  category: string;
  description: string;
  availability: boolean;
  stockState?: string;
}

function mapLocalProduct(product: Product): Product {
  return {
    ...product,
    category: product.category.toLowerCase(),
    availability: true,
    stockState: 'IN_STOCK',
  };
}

function fallbackProducts(): Product[] {
  return PRODUCTS.map((product) => mapLocalProduct({
    id: product.id,
    name: product.name,
    price: product.price,
    image: product.image,
    category: product.category,
    description: product.description,
    availability: true,
  }));
}

export async function fetchProducts(): Promise<Product[]> {
  try {
    console.log('Fetching products from:', API_BASE_URL + '/products');
    const response = await fetch(`${API_BASE_URL}/products`, {
      headers: buildAuthHeaders(),
    });
    if (!response.ok) {
      throw new Error(`Failed to fetch products: ${response.statusText}`);
    }
    const data = await response.json();
    console.log('Products response:', data);
    
    // Map backend format to frontend format
    // Backend returns array directly: [...] or wrapped in object { value: [...] }
    const products = Array.isArray(data) ? data : (data.value || data.products || []);
    console.log('Mapped products:', products.length, 'items');
    if (products.length === 0) {
      return fallbackProducts();
    }
    return products.map((p: BackendProduct) => ({
      id: p.id,
      name: p.name,
      price: p.price,
      image: getImageUrlForProduct(p.name, p.category),
      category: (p.category || 'electronics').toLowerCase(),
      description: p.description,
      availability: p.stockState === 'IN_STOCK' || p.stockState === 'LOW_STOCK',
      stockState: p.stockState,
    }));
  } catch (error) {
    console.error('Error fetching products:', error);
    return fallbackProducts();
  }
}

export async function fetchProductById(id: string): Promise<Product | null> {
  try {
    const response = await fetch(`${API_BASE_URL}/products/${id}`, {
      headers: buildAuthHeaders(),
    });
    if (!response.ok) {
      if (response.status === 404) return null;
      throw new Error(`Failed to fetch product: ${response.statusText}`);
    }
    const p = await response.json();
    
    return {
      id: p.id,
      name: p.name,
      price: p.price,
      image: getImageUrlForProduct(p.name, p.category),
      category: (p.category || 'electronics').toLowerCase(),
      description: p.description,
      availability: p.stockState === 'IN_STOCK' || p.stockState === 'LOW_STOCK',
      stockState: p.stockState,
    };
  } catch (error) {
    console.error('Error fetching product:', error);
    return null;
  }
}

export async function fetchProductsByCategory(category: string): Promise<Product[]> {
  try {
    const response = await fetch(`${API_BASE_URL}/products/category/${category}`, {
      headers: buildAuthHeaders(),
    });
    if (!response.ok) {
      throw new Error(`Failed to fetch category products: ${response.statusText}`);
    }
    const data = await response.json();
    
    // Backend returns array directly: [...] or wrapped in object { value: [...] }
    const products = Array.isArray(data) ? data : (data.value || data.products || []);
    if (products.length === 0) {
      return fallbackProducts().filter((product) => product.category === category.toLowerCase());
    }
    return products.map((p: BackendProduct) => ({
      id: p.id,
      name: p.name,
      price: p.price,
      image: getImageUrlForProduct(p.name, p.category),
      category: (p.category || category).toLowerCase(),
      description: p.description,
      availability: p.stockState === 'IN_STOCK' || p.stockState === 'LOW_STOCK',
      stockState: p.stockState,
    }));
  } catch (error) {
    console.error('Error fetching category products:', error);
    return fallbackProducts().filter((product) => product.category === category.toLowerCase());
  }
}
