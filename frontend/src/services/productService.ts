import { PRODUCTS } from '../data';

const CORE_BASE_URL = (import.meta.env.VITE_CORE_BASE_URL || 'http://localhost:3000') as string;

function buildProductsBaseUrl(coreBaseUrl: string): string {
  const trimmed = coreBaseUrl.replace(/\/$/, '');
  if (trimmed.endsWith('/api/v1')) {
    return `${trimmed}/products`;
  }
  return `${trimmed}/api/v1/products`;
}

const PRODUCTS_BASE_URL = (import.meta.env.VITE_PRODUCTS_BASE_URL as string | undefined) || buildProductsBaseUrl(CORE_BASE_URL);

function buildAuthHeaders(): HeadersInit {
  const token = localStorage.getItem('vnova_auth_token');
  return token ? { Authorization: `Bearer ${token}` } : {};
}

function getImageUrlForProduct(_productName: string, category: string): string {
  const categoryImageMap: Record<string, string> = {
    electronics: 'https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&q=80&w=800',
    fashion: 'https://images.unsplash.com/photo-1505857336902-78a63ab60908?auto=format&fit=crop&q=80&w=800',
    home: 'https://images.unsplash.com/photo-1556909114-f6e7ad7d3136?auto=format&fit=crop&q=80&w=800',
    beauty: 'https://images.unsplash.com/photo-1596462502278-af242a95ab23?auto=format&fit=crop&q=80&w=800',
    sports: 'https://images.unsplash.com/photo-1461896836934-ffe607ba8211?auto=format&fit=crop&q=80&w=800',
    books: 'https://images.unsplash.com/photo-1512820790803-83ca734da794?auto=format&fit=crop&q=80&w=800',
    stationery: 'https://images.unsplash.com/photo-1577720643272-265a57ca5b9f?auto=format&fit=crop&q=80&w=800',
  };

  const lowerCategory = (category || 'electronics').toLowerCase();
  return categoryImageMap[lowerCategory] || categoryImageMap.electronics;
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
  categories?: string[];
  description: string;
  availability: boolean;
  stockState?: string;
  stockQuantity?: number;
}

function mapFallbackProduct(product: any): Product {
  return {
    id: product.id,
    name: product.name,
    price: product.price,
    image: product.image,
    category: product.category,
    categories: product.categories || [product.category],
    description: product.description,
    availability: true,
    stockState: 'IN_STOCK',
    stockQuantity: 999,
  };
}

function mapBackendProduct(product: BackendProduct, fallbackCategory = 'electronics'): Product {
  return {
    id: product.id,
    name: product.name,
    price: product.price,
    image: getImageUrlForProduct(product.name, product.category),
    category: (product.category || fallbackCategory).toLowerCase(),
    categories: (product.categories || []).map((category) => category.toLowerCase()),
    description: product.description,
    availability: product.stockState === 'IN_STOCK' || product.stockState === 'LOW_STOCK',
    stockState: product.stockState,
    stockQuantity: product.stockQuantity,
  };
}

function extractProducts(data: unknown): BackendProduct[] {
  if (Array.isArray(data)) {
    return data as BackendProduct[];
  }

  if (data && typeof data === 'object') {
    const payload = data as { value?: unknown; products?: unknown };
    if (Array.isArray(payload.value)) {
      return payload.value as BackendProduct[];
    }
    if (Array.isArray(payload.products)) {
      return payload.products as BackendProduct[];
    }
  }

  return [];
}

export async function fetchProducts(): Promise<Product[]> {
  try {
    const response = await fetch(PRODUCTS_BASE_URL, {
      headers: buildAuthHeaders(),
    });
    if (!response.ok) {
      let responseBody = '';
      try {
        responseBody = (await response.text()).trim();
      } catch {
        // ignore
      }
      const suffix = responseBody ? ` - ${responseBody.slice(0, 500)}` : '';
      throw new Error(`Failed to fetch products from ${PRODUCTS_BASE_URL}: ${response.status} ${response.statusText}${suffix}`);
    }
    const data = await response.json();
    return extractProducts(data).map((product: BackendProduct) => mapBackendProduct(product));
  } catch (error) {
    console.error('Error fetching products:', error);
    throw error;
  }
}

export async function fetchProductById(id: string): Promise<Product | null> {
  try {
    const response = await fetch(`${PRODUCTS_BASE_URL}/${id}`, {
      headers: buildAuthHeaders(),
    });
    if (!response.ok) {
      if (response.status === 404) {
        return null;
      }
      throw new Error(`Failed to fetch product: ${response.statusText}`);
    }
    const product = await response.json();
    return mapBackendProduct(product);
  } catch (error) {
    console.error('Error fetching product:', error);
    const fallback = PRODUCTS.find((product) => product.id === id);
    return fallback ? mapFallbackProduct(fallback) : null;
  }
}

export async function fetchProductsByCategory(category: string): Promise<Product[]> {
  try {
    const response = await fetch(`${PRODUCTS_BASE_URL}/category/${category}`, {
      headers: buildAuthHeaders(),
    });
    if (!response.ok) {
      throw new Error(
        `Failed to fetch category products from ${PRODUCTS_BASE_URL}/category/${category}: ${response.status} ${response.statusText}`,
      );
    }
    const data = await response.json();
    return extractProducts(data).map((product: BackendProduct) => mapBackendProduct(product, category));
  } catch (error) {
    console.error('Error fetching category products:', error);
    return PRODUCTS
      .filter((product) => product.category.toLowerCase() === category.toLowerCase())
      .map(mapFallbackProduct);
  }
}

/**
 * Search products by name or description.
 * Calls the Core API search endpoint at /api/v1/products/search?q=<query>
 * 
 * Migration from fake ecommerce: Now calls Core API instead of execution layer
 * 
 * @param query - Search query string
 * @returns Promise of matching Product array
 */
export async function searchProducts(query: string): Promise<Product[]> {
  if (!query || query.trim().length === 0) {
    return [];
  }

  try {
    const response = await fetch(`${PRODUCTS_BASE_URL}/search?q=${encodeURIComponent(query)}`, {
      headers: buildAuthHeaders(),
    });
    if (!response.ok) {
      throw new Error(
        `Failed to search products: ${response.status} ${response.statusText}`,
      );
    }
    const data = await response.json();
    return extractProducts(data).map((product: BackendProduct) => mapBackendProduct(product));
  } catch (error) {
    console.error('Error searching products:', error);
    // Fallback: search in local PRODUCTS data
    const lowerQuery = query.toLowerCase();
    return PRODUCTS
      .filter((product) => 
        product.name.toLowerCase().includes(lowerQuery) ||
        product.description?.toLowerCase().includes(lowerQuery)
      )
      .map(mapFallbackProduct);
  }
}
