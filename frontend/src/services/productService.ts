const API_BASE_URL = 'http://localhost:8080';

export interface BackendProduct {
  product_id: string;
  name: string;
  description: string;
  price: number;
  currency: string;
  category: string;
  attributes: Record<string, string>;
  availability: boolean;
  image_url: string;
}

export interface Product {
  id: string;
  name: string;
  price: number;
  image: string;
  category: string;
  description: string;
  availability: boolean;
}

export async function fetchProducts(): Promise<Product[]> {
  try {
    const response = await fetch(`${API_BASE_URL}/products`);
    if (!response.ok) {
      throw new Error(`Failed to fetch products: ${response.statusText}`);
    }
    const data = await response.json();
    
    // Map backend format to frontend format
    return (data.products || []).map((p: BackendProduct) => ({
      id: p.product_id,
      name: p.name,
      price: p.price,
      image: p.image_url || 'https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&q=80&w=800',
      category: p.category.toLowerCase(),
      description: p.description,
      availability: p.availability,
    }));
  } catch (error) {
    console.error('Error fetching products:', error);
    return [];
  }
}

export async function fetchProductById(id: string): Promise<Product | null> {
  try {
    const response = await fetch(`${API_BASE_URL}/products/${id}`);
    if (!response.ok) {
      if (response.status === 404) return null;
      throw new Error(`Failed to fetch product: ${response.statusText}`);
    }
    const p = await response.json();
    
    return {
      id: p.product_id,
      name: p.name,
      price: p.price,
      image: p.image_url || 'https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&q=80&w=800',
      category: p.category.toLowerCase(),
      description: p.description,
      availability: p.availability,
    };
  } catch (error) {
    console.error('Error fetching product:', error);
    return null;
  }
}

export async function fetchProductsByCategory(category: string): Promise<Product[]> {
  try {
    const response = await fetch(`${API_BASE_URL}/products/category/${category}`);
    if (!response.ok) {
      throw new Error(`Failed to fetch category products: ${response.statusText}`);
    }
    const data = await response.json();
    
    return (data.products || []).map((p: BackendProduct) => ({
      id: p.product_id,
      name: p.name,
      price: p.price,
      image: p.image_url || 'https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&q=80&w=800',
      category: p.category.toLowerCase(),
      description: p.description,
      availability: p.availability,
    }));
  } catch (error) {
    console.error('Error fetching category products:', error);
    return [];
  }
}
