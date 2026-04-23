import { PRODUCTS } from '../data';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:3000/api/execution';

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
  description: string;
  availability: boolean;
  stockState?: string;
}

function mapFallbackProduct(p: any): Product {
  return {
    id: p.id,
    name: p.name,
    price: p.price,
    image: p.image,
    category: p.category,
    description: p.description,
    availability: true,
    stockState: 'IN_STOCK',
  };
}

function mapProduct(p: BackendProduct, categoryFallback = 'electronics'): Product {
  return {
    id: p.id,
    name: p.name,
    price: p.price,
    image: getImageUrlForProduct(p.name, p.category),
    category: (p.category || categoryFallback).toLowerCase(),
    description: p.description,
    availability: p.stockState === 'IN_STOCK' || p.stockState === 'LOW_STOCK',
    stockState: p.stockState,
  };
}

export async function fetchProducts(): Promise<Product[]> {
  try {
    const response = await fetch(`${API_BASE_URL}/products`, {
      headers: buildAuthHeaders(),
    });
    if (!response.ok) {
      throw new Error(`Failed to fetch products: ${response.statusText}`);
    }
    const data = await response.json();
    const products = Array.isArray(data) ? data : (data.value || data.products || []);
    return products.map((p: BackendProduct) => mapProduct(p));
  } catch (error) {
    console.error('Error fetching products:', error);
    return PRODUCTS.map(mapFallbackProduct);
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
    return mapProduct(await response.json());
  } catch (error) {
    console.error('Error fetching product:', error);
    const fallback = PRODUCTS.find((p) => p.id === id);
    return fallback ? mapFallbackProduct(fallback) : null;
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
    const products = Array.isArray(data) ? data : (data.value || data.products || []);
    return products.map((p: BackendProduct) => mapProduct(p, category));
  } catch (error) {
    console.error('Error fetching category products:', error);
    return PRODUCTS
      .filter((p) => p.category.toLowerCase() === category.toLowerCase())
      .map(mapFallbackProduct);
  }
}
