import { useParams, Link } from 'react-router-dom';
import { Star } from 'lucide-react';
import { useCartStore } from './store';
import { commerceService } from './services/commerceService';

export default function Category() {
  const { id } = useParams<{ id: string }>();
  const categoryId = id ? id.toLowerCase() : '';
  const { products } = useCartStore();
  
  console.log('Category component - id param:', id);
  console.log('Category component - categoryId (lowercased):', categoryId);
  console.log('Category component - total products available:', products.length);
  console.log('Category component - products from store:', products);
  
  const categoryProducts = products.filter(p => {
    console.log(`Comparing product category "${p.category}" with "${categoryId}"`);
    return p.category === categoryId;
  });
  console.log('Category component - filtered products:', categoryProducts.length);
  const addItem = useCartStore(state => state.addItem);

  // Capitalize title
  const title = categoryId.charAt(0).toUpperCase() + categoryId.slice(1);

  if (categoryProducts.length === 0) {
    return (
      <div className="flex flex-col items-center justify-center min-h-[60vh] text-center px-4">
        <h2 className="text-2xl font-bold text-gray-900 mb-2">Category Not Found</h2>
        <p className="text-gray-500 mb-6">We couldn't find any products in this category.</p>
        <Link to="/" className="text-indigo-600 font-medium hover:text-indigo-700">Return to Home</Link>
      </div>
    );
  }

  return (
    <div className="w-full animation-fade-in py-12 px-4 sm:px-8 max-w-7xl mx-auto">
      <div className="mb-12 border-b border-gray-100 pb-8">
        <h1 className="text-4xl font-extrabold text-gray-900 tracking-tight">{title}</h1>
        <p className="mt-4 text-lg text-gray-500 max-w-2xl">
          Browse our premium selection of {categoryId} engineered for quality, style, and everyday lifestyle integration.
        </p>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-x-8 gap-y-12">
        {categoryProducts.map(product => (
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
                   if(product.sizes && product.sizes.length > 0) {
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
