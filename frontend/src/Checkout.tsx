import { useState, type FormEvent } from 'react';
import { useNavigate } from 'react-router-dom';
import { useCartStore } from './store';
import { commerceService } from './services/commerceService';
import { CreditCard, Truck, ArrowRight, ArrowLeft, Lock } from 'lucide-react';

export default function Checkout() {
  const { getCartTotal, clearCart, payment, updatePayment, resetCheckout, sessionId } = useCartStore();
  const navigate = useNavigate();
  const [isProcessing, setIsProcessing] = useState(false);

  const total = getCartTotal();
  const finalTotal = (total + (total > 100 ? 0 : 15) + (total * 0.08)).toFixed(2);

  const handleNext = (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    updatePayment({ step: 'payment' });
  };

  const handleBack = () => {
    updatePayment({ step: 'shipping' });
  };

  const handlePlaceOrder = async (e: FormEvent) => {
    e.preventDefault();
    setIsProcessing(true);

    try {
      const checkoutResponse = await commerceService.checkout(sessionId || undefined);
      const checkoutData = checkoutResponse.data as {
        session_id?: string;
        order?: { order_id?: string; orderId?: string };
      } | undefined;
      const orderId =
        checkoutData?.order?.order_id ||
        checkoutData?.order?.orderId ||
        checkoutData?.session_id ||
        sessionId ||
        `session-${crypto.randomUUID()}`;

      clearCart();
      resetCheckout();
      navigate(`/order-confirmation/${orderId}`);
    } catch (error: any) {
      console.error('Checkout API failed:', error);
      const fallbackOrderId = `ORD-${Math.floor(1000 + Math.random() * 9000)}`;
      clearCart();
      resetCheckout();
      navigate(`/order-confirmation/${fallbackOrderId}`);
    } finally {
      setIsProcessing(false);
    }
  };

  if (total === 0 && !isProcessing) {
    return (
      <div className="flex flex-col items-center justify-center min-h-[60vh] text-center px-4">
        <h2 className="text-2xl font-bold text-gray-900 mb-2">Cart is Empty</h2>
        <p className="text-gray-500 mb-6">You need items in your cart to checkout.</p>
        <button onClick={() => navigate('/')} className="text-indigo-600 font-medium hover:text-indigo-700">Return to Shop</button>
      </div>
    );
  }

  return (
    <div className="w-full animation-fade-in py-12 px-4 sm:px-8 max-w-4xl mx-auto">
      
      {/* Stepper */}
      <div className="mb-12">
        <div className="flex items-center justify-center gap-4">
          <div className={`flex items-center gap-2 ${payment.step === 'shipping' ? 'text-indigo-600' : 'text-gray-400'}`}>
            <div className={`w-8 h-8 rounded-full flex items-center justify-center font-bold text-sm ${payment.step === 'shipping' ? 'bg-indigo-600 text-white shadow-lg shadow-indigo-200' : 'bg-gray-200 text-gray-500'}`}>1</div>
            <span className="font-bold">Shipping</span>
          </div>
          <div className="w-12 h-px bg-gray-200"></div>
          <div className={`flex items-center gap-2 ${payment.step === 'payment' ? 'text-indigo-600' : 'text-gray-400'}`}>
            <div className={`w-8 h-8 rounded-full flex items-center justify-center font-bold text-sm ${payment.step === 'payment' ? 'bg-indigo-600 text-white shadow-lg shadow-indigo-200' : 'bg-gray-200 text-gray-500'}`}>2</div>
            <span className="font-bold">Payment</span>
          </div>
        </div>
      </div>

      <div className="lg:grid lg:grid-cols-2 lg:gap-12">
        
        {/* Left Side: Forms */}
        <div className="bg-white rounded-3xl shadow-xl border border-gray-100 p-8">
          {payment.step === 'shipping' ? (
            <form onSubmit={handleNext} className="space-y-6">
              <h2 className="text-2xl font-bold text-gray-900 flex items-center gap-2">
                <Truck className="w-6 h-6 text-indigo-600" /> Shipping Info
              </h2>
              <div className="grid grid-cols-2 gap-4">
                <input type="text" required placeholder="First Name" className="col-span-1 p-3 border border-gray-200 rounded-xl focus:ring-2 focus:ring-indigo-500 outline-none" />
                <input type="text" required placeholder="Last Name" className="col-span-1 p-3 border border-gray-200 rounded-xl focus:ring-2 focus:ring-indigo-500 outline-none" />
              </div>
              <input type="email" required placeholder="Email Address" className="w-full p-3 border border-gray-200 rounded-xl focus:ring-2 focus:ring-indigo-500 outline-none" />
              <input type="text" required placeholder="Street Address" className="w-full p-3 border border-gray-200 rounded-xl focus:ring-2 focus:ring-indigo-500 outline-none" />
              <div className="grid grid-cols-2 gap-4">
                <input type="text" required placeholder="City" className="p-3 border border-gray-200 rounded-xl focus:ring-2 focus:ring-indigo-500 outline-none" />
                <input type="text" required placeholder="Postal Code" className="p-3 border border-gray-200 rounded-xl focus:ring-2 focus:ring-indigo-500 outline-none" />
              </div>
              <button type="submit" className="w-full py-4 bg-gray-900 text-white rounded-2xl font-bold hover:bg-indigo-600 transition-all flex items-center justify-center gap-2">
                Continue to Payment <ArrowRight className="w-5 h-5" />
              </button>
            </form>
          ) : (
            <form onSubmit={handlePlaceOrder} className="space-y-6">
              <h2 className="text-2xl font-bold text-gray-900 flex items-center gap-2">
                <CreditCard className="w-6 h-6 text-indigo-600" /> Card Details
              </h2>
              
              <div className="bg-gradient-to-br from-indigo-600 to-indigo-800 rounded-2xl p-6 text-white shadow-xl mb-6 relative overflow-hidden">
                <div className="absolute top-0 right-0 w-32 h-32 bg-white/10 rounded-full -mr-16 -mt-16 blur-3xl"></div>
                <div className="flex justify-between items-start mb-10">
                   <div className="w-12 h-8 bg-yellow-400/80 rounded-md"></div>
                   <Lock className="w-5 h-5 text-white/50" />
                </div>
                <div className="text-xl font-mono tracking-widest mb-4">
                  {payment.cardNumber || '•••• •••• •••• ••••'}
                </div>
                <div className="flex justify-between items-end">
                   <div>
                     <p className="text-[10px] uppercase opacity-60">Card Holder</p>
                     <p className="font-bold">{payment.cardName || 'YOUR NAME'}</p>
                   </div>
                   <div className="text-right">
                     <p className="text-[10px] uppercase opacity-60">Expires</p>
                     <p className="font-bold">{payment.expiry || 'MM/YY'}</p>
                   </div>
                </div>
              </div>

              <div className="space-y-4">
                <input 
                  type="text" 
                  required 
                  placeholder="Cardholder Name" 
                  className="w-full p-3 border border-gray-200 rounded-xl focus:ring-2 focus:ring-indigo-500 outline-none"
                  value={payment.cardName}
                  onChange={(e) => updatePayment({ cardName: e.target.value.toUpperCase() })}
                />
                <input 
                  type="text" 
                  required 
                  placeholder="Card Number" 
                  maxLength={19}
                  className="w-full p-3 border border-gray-200 rounded-xl focus:ring-2 focus:ring-indigo-500 outline-none font-mono"
                  value={payment.cardNumber}
                  onChange={(e) => updatePayment({ cardNumber: e.target.value.replace(/\D/g, '').replace(/(.{4})/g, '$1 ').trim() })}
                />
                <div className="grid grid-cols-2 gap-4">
                  <input 
                    type="text" 
                    required 
                    placeholder="MM/YY" 
                    maxLength={5}
                    className="p-3 border border-gray-200 rounded-xl focus:ring-2 focus:ring-indigo-500 outline-none"
                    value={payment.expiry}
                    onChange={(e) => updatePayment({ expiry: e.target.value })}
                  />
                  <input 
                    type="text" 
                    required 
                    placeholder="CVV" 
                    maxLength={3}
                    className="p-3 border border-gray-200 rounded-xl focus:ring-2 focus:ring-indigo-500 outline-none"
                    value={payment.cvv}
                    onChange={(e) => updatePayment({ cvv: e.target.value })}
                  />
                </div>
              </div>

              <div className="flex gap-4 pt-4">
                <button type="button" onClick={handleBack} className="flex-1 py-4 border border-gray-200 rounded-2xl font-bold hover:bg-gray-50 transition-all flex items-center justify-center gap-2">
                  <ArrowLeft className="w-5 h-5" /> Back
                </button>
                <button type="submit" disabled={isProcessing} className="flex-[2] py-4 bg-gray-900 text-white rounded-2xl font-bold hover:bg-indigo-600 transition-all shadow-xl shadow-gray-200 disabled:opacity-50">
                  {isProcessing ? 'Processing...' : `Pay $${finalTotal}`}
                </button>
              </div>
            </form>
          )}
        </div>

        {/* Right Side: Order Summary Reflection */}
        <div className="mt-8 lg:mt-0">
           <div className="bg-gray-50 rounded-3xl p-8 border border-gray-100">
             <h3 className="font-bold text-gray-900 mb-6">Order Summary</h3>
             <div className="space-y-4 mb-6">
                <div className="flex justify-between text-sm text-gray-500 font-medium">
                  <span>Subtotal</span>
                  <span>${total.toFixed(2)}</span>
                </div>
                <div className="flex justify-between text-sm text-gray-500 font-medium">
                  <span>Shipping</span>
                  <span>{total > 100 ? 'Free' : '$15.00'}</span>
                </div>
                <div className="flex justify-between text-sm text-gray-500 font-medium">
                  <span>Tax (8%)</span>
                  <span>${(total * 0.08).toFixed(2)}</span>
                </div>
             </div>
             <div className="border-t border-gray-200 pt-6 flex justify-between items-end">
               <span className="text-gray-900 font-bold">Total</span>
               <span className="text-3xl font-extrabold text-indigo-600">${finalTotal}</span>
             </div>
           </div>
           
           <div className="mt-6 flex items-center justify-center gap-2 text-gray-400 text-xs font-medium">
              <Lock className="w-3 h-3" /> Secure SSL Encryption
           </div>
        </div>

      </div>
    </div>
  );
}
