import { useState } from 'react';
import { useParams, Link, useNavigate } from 'react-router-dom';
import { useCartStore } from './store';
import { commerceService } from './services/commerceService';
import { Star, Truck, ShieldCheck, ArrowLeft } from 'lucide-react';

export default function ProductDetail() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const { products } = useCartStore();
  const product = products.find(p => p.id === id);
  const addItem = useCartStore(state => state.addItem);

  const [selectedSize, setSelectedSize] = useState<string>(product?.sizes ? product.sizes[0] : '');
  const [addedAnimation, setAddedAnimation] = useState(false);

  if (!product) {
    return (
      <div className="flex flex-col items-center justify-center min-h-[60vh] text-center px-4">
        <h2 className="text-2xl font-bold text-gray-900 mb-2">Product Not Found</h2>
        <p className="text-gray-500 mb-6">The item you are looking for does not exist.</p>
        <button onClick={() => navigate(-1)} className="text-indigo-600 font-medium hover:text-indigo-700">Go Back</button>
      </div>
    );
  }

  const handleAddToCart = async () => {
    addItem(product, selectedSize || undefined);
    setAddedAnimation(true);
    setTimeout(() => setAddedAnimation(false), 2000);

    try {
      await commerceService.addToCart(product.id, 1);
    } catch (error) {
      console.error('Add to cart API failed:', error);
    }
  };

  return (
    <div className="w-full animation-fade-in py-12 px-4 sm:px-8 max-w-7xl mx-auto">
      
      <button onClick={() => navigate(-1)} className="flex items-center text-sm font-medium text-gray-500 hover:text-indigo-600 transition-colors mb-8">
        <ArrowLeft className="w-4 h-4 mr-2" /> Back
      </button>

      <div className="lg:grid lg:grid-cols-2 lg:gap-x-12 xl:gap-x-16">
        
        {/* Product Image */}
        <div className="w-full overflow-hidden rounded-3xl bg-gray-100 shadow-xl border border-gray-100 mb-10 lg:mb-0">
          <img
            src={product.image}
            alt={product.name}
            className="h-full w-full object-cover object-center sm:h-[500px] lg:h-[700px]"
          />
        </div>

        {/* Product Info */}
        <div className="flex flex-col justify-center">
          <div className="mb-6">
            <h3 className="text-sm font-semibold tracking-wide text-indigo-600 uppercase mb-2">{product.category}</h3>
            <h1 className="text-4xl sm:text-5xl font-extrabold tracking-tight text-gray-900 mb-4">{product.name}</h1>
            <div className="flex items-center gap-4">
              <p className="text-3xl tracking-tight text-gray-900 font-bold">${product.price.toFixed(2)}</p>
              <div className="h-6 w-px bg-gray-200" />
              <div className="flex items-center">
                {[...Array(5)].map((_, i) => (
                  <Star key={i} className="w-5 h-5 text-yellow-400 fill-yellow-400" />
                ))}
                <span className="ml-2 text-sm font-medium text-gray-500">128 reviews</span>
              </div>
            </div>
          </div>

          <p className="text-lg text-gray-600 mb-10 leading-relaxed font-light">
            {product.description}
          </p>

          {/* Size Selector */}
          {product.sizes && product.sizes.length > 0 && (
            <div className="mb-10">
              <div className="flex items-center justify-between mb-4">
                <h3 className="text-sm font-medium text-gray-900">Select Size</h3>
                <Link to="#" className="text-sm font-medium text-indigo-600 hover:text-indigo-500">Size guide</Link>
              </div>
              <div className="grid grid-cols-4 sm:grid-cols-6 gap-3">
                {product.sizes.map((size) => (
                  <button
                    key={size}
                    onClick={() => setSelectedSize(size)}
                    className={`
                      flex items-center justify-center rounded-xl border py-3 text-sm font-semibold uppercase sm:flex-1 transition-all
                      ${selectedSize === size 
                        ? 'bg-indigo-600 border-indigo-600 text-white shadow-md shadow-indigo-200 ring-2 ring-indigo-600 ring-offset-2' 
                        : 'bg-white border-gray-200 text-gray-900 hover:border-indigo-600 hover:bg-gray-50'}
                    `}
                  >
                    {size}
                  </button>
                ))}
              </div>
            </div>
          )}

          {/* Add to Cart */}
          <button
            onClick={handleAddToCart}
            className={`
              w-full py-4 px-8 rounded-2xl flex items-center justify-center text-lg font-bold shadow-xl transition-all duration-300
              ${addedAnimation 
                ? 'bg-green-500 hover:bg-green-600 text-white shadow-green-200 translate-y-1' 
                : 'bg-gray-900 hover:bg-indigo-600 text-white shadow-gray-200 active:scale-95'}
            `}
          >
            {addedAnimation ? 'Added to Cart ✓' : 'Add to Cart'}
          </button>

          {/* Value Props */}
          <div className="mt-12 flex flex-col gap-4 border-t border-gray-100 pt-8">
             <div className="flex items-center text-gray-500">
               <Truck className="w-5 h-5 mr-4 text-indigo-600" />
               <p className="text-sm font-medium">Free Next-Day Delivery on orders over $100</p>
             </div>
             <div className="flex items-center text-gray-500">
               <ShieldCheck className="w-5 h-5 mr-4 text-indigo-600" />
               <p className="text-sm font-medium">2-Year International Warranty</p>
             </div>
          </div>

        </div>
      </div>
    </div>
  );
}
