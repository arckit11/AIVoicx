import { Link, useNavigate } from 'react-router-dom';
import { useCartStore } from './store';
import { Trash2, Plus, Minus, ArrowRight, ShoppingBag } from 'lucide-react';
import { commerceService } from './services/commerceService';

export default function Cart() {
  const { items, removeItem, updateQuantity, getCartTotal, clearCart } = useCartStore();
  const navigate = useNavigate();

  if (items.length === 0) {
    return (
      <div className="flex flex-col items-center justify-center min-h-[60vh] text-center px-4">
        <div className="w-24 h-24 bg-indigo-50 rounded-full flex items-center justify-center mb-6">
          <ShoppingBag className="w-12 h-12 text-indigo-300" />
        </div>
        <h2 className="text-3xl font-extrabold text-gray-900 tracking-tight mb-2">Your cart is empty</h2>
        <p className="text-gray-500 mb-8 max-w-sm">Looks like you haven't added anything to your cart yet.</p>
        <Link to="/" className="inline-flex items-center justify-center rounded-xl bg-gray-900 px-8 py-4 text-base font-semibold text-white shadow-lg hover:bg-indigo-600 transition-colors">
          Start Shopping
        </Link>
      </div>
    );
  }

  return (
    <div className="w-full animation-fade-in py-12 px-4 sm:px-8 max-w-7xl mx-auto">
      <h1 className="text-4xl font-extrabold text-gray-900 tracking-tight mb-12">Shopping Cart</h1>
      
      <div className="lg:grid lg:grid-cols-12 lg:gap-12 xl:gap-16">
        
        {/* Cart Items List */}
        <section className="lg:col-span-7">
          <ul role="list" className="divide-y divide-gray-100 border-t border-b border-gray-100">
            {items.map((item) => (
              <li key={`${item.product.id}-${item.selectedSize}`} className="flex py-6 sm:py-8">
                <div className="h-24 w-24 flex-shrink-0 overflow-hidden rounded-xl border border-gray-100 sm:h-32 sm:w-32">
                  <img
                    src={item.product.image}
                    alt={item.product.name}
                    className="h-full w-full object-cover object-center"
                  />
                </div>

                <div className="ml-4 flex flex-1 flex-col justify-between sm:ml-6">
                  <div className="relative pr-9 sm:grid sm:grid-cols-2 sm:gap-x-6 sm:pr-0">
                    <div>
                      <div className="flex justify-between">
                        <h3 className="text-lg font-bold text-gray-900">
                          <Link to={`/product/${item.product.id}`} className="hover:text-indigo-600">{item.product.name}</Link>
                        </h3>
                      </div>
                      <div className="mt-1 flex text-sm shadow-sm">
                        <p className="text-gray-500 capitalize">{item.product.category}</p>
                        {item.selectedSize && (
                          <p className="ml-4 border-l border-gray-200 pl-4 text-gray-500 font-medium whitespace-nowrap">Size: {item.selectedSize}</p>
                        )}
                      </div>
                      <p className="mt-2 text-lg font-extrabold text-gray-900">${item.product.price.toFixed(2)}</p>
                    </div>

                    <div className="mt-4 sm:mt-0 sm:pr-9">
                      <div className="flex items-center border border-gray-200 rounded-lg w-fit bg-white shadow-sm">
                        <button 
                          onClick={() => updateQuantity(item.product.id, Math.max(1, item.quantity - 1), item.selectedSize)}
                          className="p-2 text-gray-600 hover:text-indigo-600 hover:bg-gray-50 rounded-l-lg transition-colors disabled:opacity-50"
                          disabled={item.quantity <= 1}
                        >
                          <Minus className="w-4 h-4" />
                        </button>
                        <span className="px-4 py-2 text-sm font-bold text-gray-900 border-x border-gray-100 min-w-[3rem] text-center">
                          {item.quantity}
                        </span>
                        <button 
                          onClick={() => updateQuantity(item.product.id, item.quantity + 1, item.selectedSize)}
                          className="p-2 text-gray-600 hover:text-indigo-600 hover:bg-gray-50 rounded-r-lg transition-colors"
                        >
                          <Plus className="w-4 h-4" />
                        </button>
                      </div>

                      <div className="absolute top-0 right-0 sm:top-0">
                        <button
                          type="button"
                          onClick={() => {
                            removeItem(item.product.id, item.selectedSize);
                            commerceService.removeFromCart(item.product.id).catch((error) => {
                              console.error('Remove from cart API failed:', error);
                            });
                          }}
                          className="-m-2 p-2 inline-flex text-gray-400 hover:text-red-500 transition-colors bg-white rounded-full hover:bg-red-50"
                        >
                          <span className="sr-only">Remove</span>
                          <Trash2 className="h-5 w-5" aria-hidden="true" />
                        </button>
                      </div>
                    </div>
                  </div>
                </div>
              </li>
            ))}
          </ul>
        </section>

        {/* Order Summary */}
        <section className="lg:col-span-5 mt-16 bg-gray-50/50 rounded-3xl p-8 border border-gray-100 shadow-sm lg:mt-0 lg:sticky lg:top-24 h-fit">
          <h2 className="text-xl font-bold text-gray-900 mb-6 border-b border-gray-200 pb-4">Order Summary</h2>
          
          <dl className="mt-6 space-y-4 text-sm text-gray-600">
            <div className="flex items-center justify-between">
              <dt>Subtotal</dt>
              <dd className="font-medium text-gray-900">${getCartTotal().toFixed(2)}</dd>
            </div>
            
            <div className="flex items-center justify-between pt-4 border-t border-gray-100">
              <dt className="flex items-center">
                <span>Shipping estimate</span>
              </dt>
              <dd className="font-medium text-gray-900">
                 {getCartTotal() > 100 ? 'Free' : '$15.00'}
              </dd>
            </div>

            <div className="flex items-center justify-between pt-4 border-t border-gray-100">
              <dt className="flex items-center">
                <span>Tax estimate</span>
              </dt>
              <dd className="font-medium text-gray-900">${(getCartTotal() * 0.08).toFixed(2)}</dd>
            </div>

            <div className="flex items-center justify-between pt-6 border-t border-gray-200">
              <dt className="text-lg font-extrabold text-gray-900">Order Total</dt>
              <dd className="text-2xl font-extrabold text-indigo-600">
                 ${(getCartTotal() + (getCartTotal() > 100 ? 0 : 15) + (getCartTotal() * 0.08)).toFixed(2)}
              </dd>
            </div>
          </dl>

          <div className="mt-10 space-y-4">
            <button
              onClick={() => navigate('/checkout')}
              className="w-full flex items-center justify-center rounded-xl border border-transparent bg-indigo-600 px-8 py-4 text-base font-bold text-white shadow-xl shadow-indigo-200 hover:bg-indigo-700 hover:shadow-indigo-300 transition-all active:scale-95"
            >
              Proceed to Checkout <ArrowRight className="ml-2 w-5 h-5" />
            </button>
            <button
               onClick={() => clearCart()}
               className="w-full text-sm font-medium text-gray-500 hover:text-red-600 transition-colors py-2"
            >
               Clear Shopping Cart
            </button>
          </div>
        </section>

      </div>
    </div>
  );
}
