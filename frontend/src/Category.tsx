import { useEffect, useState } from 'react';
import { useParams, Link, useSearchParams } from 'react-router-dom';
import { Star } from 'lucide-react';
import { useCartStore, type Product } from './store';
import { commerceService } from './services/commerceService';
import { fetchProducts, fetchProductsByCategory } from './services/productService';

const CATEGORY_ALIASES: Record<string, string[]> = {
  all: ['all', 'everything', 'catalog', 'catalogue', 'products'],
  electronics: ['electronics', 'gadgets', 'tech'],
  fashion: ['fashion', 'apparel', 'clothing'],
  accessories: ['accessories', 'accessory'],
  home: ['home', 'furniture', 'kitchen', 'decor'],
  beauty: ['beauty', 'skincare', 'makeup', 'personal-care'],
  sports: ['sports', 'fitness', 'outdoors'],
  books: ['books', 'book'],
  stationery: ['stationery', 'office-supplies'],
};

function normalizeCategory(rawCategory: string): string {
  const normalized = rawCategory.trim().toLowerCase();

  for (const [canonicalCategory, aliases] of Object.entries(CATEGORY_ALIASES)) {
    if (aliases.includes(normalized)) {
      return canonicalCategory;
    }
  }

  return normalized;
}

export default function Category() {
  const { id } = useParams<{ id: string }>();
  const [searchParams] = useSearchParams();
  const categoryId = normalizeCategory(id || 'all');
  const addItem = useCartStore((state) => state.addItem);
  const query = searchParams.get('q')?.trim() || '';
  const minPriceParam = searchParams.get('minPrice')?.trim();
  const maxPriceParam = searchParams.get('maxPrice')?.trim();
  const minPrice = minPriceParam ? Number(minPriceParam) : Number.NaN;
  const maxPrice = maxPriceParam ? Number(maxPriceParam) : Number.NaN;
  const stock = searchParams.get('stock')?.trim().toUpperCase() || '';
  const [categoryProducts, setCategoryProducts] = useState<Product[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let cancelled = false;

    const loadProducts = async () => {
      setLoading(true);

      const filters = {
        query: query || undefined,
        minPrice: Number.isNaN(minPrice) ? undefined : minPrice,
        maxPrice: Number.isNaN(maxPrice) ? undefined : maxPrice,
        stock: stock || undefined,
      };

      const fetchedProducts = categoryId === 'all'
        ? await fetchProducts(filters)
        : await fetchProductsByCategory(categoryId, filters);

      if (!cancelled) {
        setCategoryProducts(fetchedProducts);
        setLoading(false);
      }
    };

    loadProducts().catch((error) => {
      console.error('Failed to load category products:', error);
      if (!cancelled) {
        setCategoryProducts([]);
        setLoading(false);
      }
    });

    return () => {
      cancelled = true;
    };
  }, [categoryId, maxPrice, minPrice, query, stock]);

  const title = categoryId === 'all'
    ? 'All Products'
    : categoryId.charAt(0).toUpperCase() + categoryId.slice(1);
  const activeFilters = [
    query ? `matching "${query.toLowerCase()}"` : null,
    !Number.isNaN(minPrice) ? `from $${minPrice.toFixed(2)}` : null,
    !Number.isNaN(maxPrice) ? `up to $${maxPrice.toFixed(2)}` : null,
    stock ? stock.replaceAll('_', ' ').toLowerCase() : null,
  ].filter(Boolean).join(', ');

  if (loading) {
    return (
      <div className="flex flex-col items-center justify-center min-h-[60vh] text-center px-4">
        <h2 className="text-2xl font-bold text-gray-900 mb-2">Loading products</h2>
        <p className="text-gray-500">
          {activeFilters
            ? `Fetching products ${activeFilters}.`
            : `Fetching products for ${title.toLowerCase()}.`}
        </p>
      </div>
    );
  }

  if (categoryProducts.length === 0) {
    return (
      <div className="flex flex-col items-center justify-center min-h-[60vh] text-center px-4">
        <h2 className="text-2xl font-bold text-gray-900 mb-2">Category Not Found</h2>
        <p className="text-gray-500 mb-6">
          {activeFilters
            ? `We couldn't find any products ${activeFilters} in ${title.toLowerCase()}.`
            : 'We couldn\'t find any products in this category.'}
        </p>
        <Link to="/" className="text-indigo-600 font-medium hover:text-indigo-700">Return to Home</Link>
      </div>
    );
  }

  return (
    <div className="w-full animation-fade-in py-12 px-4 sm:px-8 max-w-7xl mx-auto">
      <div className="mb-12 border-b border-gray-100 pb-8">
        <h1 className="text-4xl font-extrabold text-gray-900 tracking-tight">{title}</h1>
        <p className="mt-4 text-lg text-gray-500 max-w-2xl">
          {activeFilters
            ? `Showing ${categoryProducts.length} products ${activeFilters}.`
            : `Browse our premium selection of ${categoryId} engineered for quality, style, and everyday lifestyle integration.`}
        </p>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-x-8 gap-y-12">
        {categoryProducts.map((product) => (
          <div key={product.id} className="group relative flex flex-col h-full bg-white rounded-2xl shadow-sm border border-gray-50 overflow-hidden hover:shadow-xl hover:border-indigo-100 transition-all duration-300">
            <div className="aspect-h-1 aspect-w-1 w-full overflow-hidden bg-gray-100 relative z-0">
              <img
                src={product.image}
                alt={product.name}
                className="h-full w-full object-cover object-center lg:h-64 transition-transform duration-700 group-hover:scale-110"
              />
              <div className="absolute top-4 right-4 flex bg-white/90 backdrop-blur-sm px-2 py-1 rounded-full items-center text-xs font-bold text-gray-900 shadow-sm">
                <Star className="w-3 h-3 text-yellow-500 mr-1 fill-yellow-500" />
                4.9
              </div>
            </div>
            <div className="p-6 flex flex-col flex-grow">
              <h3 className="text-lg font-bold text-gray-900 mb-1 leading-tight">
                <Link to={`/product/${product.id}`}>
                  <span aria-hidden="true" className="absolute inset-0 z-10" />
                  {product.name}
                </Link>
              </h3>
              <p className="text-2xl font-extrabold text-indigo-600 mt-auto pt-4">${product.price.toFixed(2)}</p>
            </div>

            <div className="px-6 pb-6 relative z-20">
              <button
                onClick={(e) => {
                  e.preventDefault();
                  e.stopPropagation();
                  if (product.sizes && product.sizes.length > 0) {
                    addItem(product, product.sizes[0]);
                  } else {
                    addItem(product);
                  }

                  commerceService.addToCart(product.id, 1).catch((error) => {
                    console.error('Add to cart API failed:', error);
                  });
                }}
                className="w-full flex items-center justify-center rounded-xl bg-gray-900 py-3 text-sm font-semibold text-white shadow-md hover:bg-indigo-600 active:scale-95 transition-all"
              >
                Add to Cart
              </button>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}
