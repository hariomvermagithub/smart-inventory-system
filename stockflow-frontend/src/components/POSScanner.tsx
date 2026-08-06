import { useState, useEffect } from 'react';
import axios from 'axios';
import { Html5QrcodeScanner } from 'html5-qrcode';
import { Search, ShoppingCart, Plus, Minus, Trash2, Camera, Download, CheckCircle, Smartphone, Sparkles, Loader2, QrCode } from 'lucide-react';

interface POSScannerProps {
  backendUrl: string;
}

export default function POSScanner({ backendUrl }: POSScannerProps) {
  const [searchQuery, setSearchQuery] = useState('');
  const [searchResults, setSearchResults] = useState<any[]>([]);
  const [cart, setCart] = useState<any[]>([]);
  const [discount, setDiscount] = useState(0);
  const [paymentMethod, setPaymentMethod] = useState('CASH');
  const [transactionId, setTransactionId] = useState('');

  // Automatic UPI Real-Time Payment Detection States
  const [upiTxnRef, setUpiTxnRef] = useState('');
  const [upiPaymentState, setUpiPaymentState] = useState<'IDLE' | 'WAITING' | 'SUCCESS'>('IDLE');
  const [isAutoCheckingOut, setIsAutoCheckingOut] = useState(false);

  const [showScanner, setShowScanner] = useState(false);
  const [checkingOut, setCheckingOut] = useState(false);
  const [successBill, setSuccessBill] = useState<any>(null);
  const [error, setError] = useState('');

  // Auto-generate dynamic UPI transaction reference whenever paymentMethod becomes UPI
  useEffect(() => {
    if (paymentMethod === 'UPI' && cart.length > 0) {
      const generatedRef = `UPI${Date.now().toString().slice(-6)}${Math.floor(1000 + Math.random() * 9000)}`;
      setUpiTxnRef(generatedRef);
      setTransactionId(generatedRef);
      setUpiPaymentState('WAITING');
    } else if (paymentMethod !== 'UPI') {
      setUpiTxnRef('');
      setUpiPaymentState('IDLE');
    }
  }, [paymentMethod, cart]);

  // Handle product lookup
  const searchProduct = async () => {
    if (!searchQuery.trim()) return;
    try {
      const token = localStorage.getItem('token');
      const res = await axios.get(`${backendUrl}/api/products?query=${searchQuery}`, {
        headers: { Authorization: `Bearer ${token}` }
      });
      setSearchResults(res.data.data.content || []);
    } catch (err: any) {
      setError('Product lookup failed.');
    }
  };

  // Barcode Camera scanning setup
  useEffect(() => {
    let scanner: Html5QrcodeScanner | null = null;
    if (showScanner) {
      scanner = new Html5QrcodeScanner(
        "qr-reader",
        { fps: 10, qrbox: { width: 250, height: 150 } },
        false
      );

      scanner.render(
        async (decodedText) => {
          try {
            const token = localStorage.getItem('token');
            const res = await axios.get(`${backendUrl}/api/products/barcode/${decodedText}`, {
              headers: { Authorization: `Bearer ${token}` }
            });
            const product = res.data.data;
            addToCart(product);
            setShowScanner(false);
            if (scanner) scanner.clear();
          } catch (err: any) {
            setError(`Unknown barcode scanned: ${decodedText}`);
          }
        },
        (_err) => {
          // silent scanner errors
        }
      );
    }

    return () => {
      if (scanner) {
        scanner.clear().catch(e => console.error("Error clearing scanner", e));
      }
    };
  }, [showScanner]);

  const addToCart = (product: any) => {
    setCart((prevCart) => {
      const existing = prevCart.find((item) => item.product.id === product.id);
      if (existing) {
        return prevCart.map((item) =>
          item.product.id === product.id ? { ...item, quantity: item.quantity + 1 } : item
        );
      }
      return [...prevCart, { product, quantity: 1, warehouseId: 1 }]; // default to warehouse A (id 1)
    });
    setSearchResults([]);
    setSearchQuery('');
  };

  const updateCartQty = (productId: string, val: number) => {
    setCart((prevCart) =>
      prevCart
        .map((item) => {
          if (item.product.id === productId) {
            const newQty = item.quantity + val;
            return newQty > 0 ? { ...item, quantity: newQty } : null;
          }
          return item;
        })
        .filter(Boolean) as any[]
    );
  };

  const removeCartItem = (productId: string) => {
    setCart((prevCart) => prevCart.filter((item) => item.product.id !== productId));
  };

  // Calculations
  const calculateTotals = () => {
    let subtotal = 0;
    let gstTax = 0;
    cart.forEach((item) => {
      const itemSub = item.product.sellingPrice * item.quantity;
      const itemGst = (itemSub * item.product.gstPercentage) / 100.0;
      subtotal += itemSub;
      gstTax += itemGst;
    });
    const total = subtotal + gstTax - discount;
    return {
      subtotal,
      gstTax,
      total: total > 0 ? total : 0
    };
  };

  const { subtotal, gstTax, total } = calculateTotals();

  const handleCheckout = async (customTxnId?: string, customPaymentMethod?: string) => {
    if (cart.length === 0) return;
    setCheckingOut(true);
    setError('');
    setSuccessBill(null);

    const activePaymentMethod = customPaymentMethod || paymentMethod;
    const activeTxnId = customTxnId || transactionId;

    const checkoutPayload = {
      items: cart.map((item) => ({
        productId: item.product.id,
        warehouseId: item.warehouseId,
        quantity: item.quantity
      })),
      discount,
      paymentMethod: activePaymentMethod,
      transactionId: activeTxnId || undefined
    };

    try {
      const token = localStorage.getItem('token');
      const res = await axios.post(`${backendUrl}/api/billing/checkout`, checkoutPayload, {
        headers: { Authorization: `Bearer ${token}` }
      });
      setSuccessBill(res.data.data);
      setCart([]);
      setDiscount(0);
      setTransactionId('');
      setUpiTxnRef('');
      setUpiPaymentState('IDLE');
    } catch (err: any) {
      setError(err.response?.data?.message || 'Checkout failed. Verify inventory levels or authorization.');
      setUpiPaymentState('WAITING');
    } finally {
      setCheckingOut(false);
      setIsAutoCheckingOut(false);
    }
  };

  // Trigger Automatic Payment Success Simulation (Simulating user scanning & paying from GPay/PhonePe/Paytm)
  const triggerAutoUpiPayment = async () => {
    if (cart.length === 0 || isAutoCheckingOut) return;
    setIsAutoCheckingOut(true);
    setUpiPaymentState('SUCCESS');

    // Slight delay to showcase payment success animation before auto-clearing bill
    setTimeout(() => {
      handleCheckout(upiTxnRef, 'UPI');
    }, 1200);
  };

  const handleDownloadPdf = async (invoiceNumber: string) => {
    try {
      const token = localStorage.getItem('token');
      const res = await axios.get(`${backendUrl}/api/billing/invoice/pdf/${invoiceNumber}`, {
        headers: { Authorization: `Bearer ${token}` },
        responseType: 'blob'
      });
      const url = window.URL.createObjectURL(new Blob([res.data]));
      const link = document.createElement('a');
      link.href = url;
      link.setAttribute('download', `${invoiceNumber}.pdf`);
      document.body.appendChild(link);
      link.click();
      link.remove();
    } catch (err) {
      console.error('Failed to download PDF:', err);
      setError('Could not download PDF invoice.');
    }
  };

  return (
    <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
      {/* Checkout Scanner and Search */}
      <div className="lg:col-span-2 space-y-6">
        <div className="glass-panel p-6 rounded-2xl">
          <h2 className="text-xl font-bold mb-1">Point-of-Sale Billing</h2>
          <p className="text-slate-400 text-xs mb-6">Scan barcodes or lookup items to draft customer bills.</p>

          <div className="flex gap-3">
            <div className="relative flex-1">
              <span className="absolute left-4 top-3.5 text-slate-500"><Search size={16} /></span>
              <input
                type="text"
                placeholder="Search products by SKU or Name..."
                className="w-full pl-11 pr-4 py-3 rounded-xl glass-input text-sm"
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                onKeyDown={(e) => e.key === 'Enter' && searchProduct()}
              />
            </div>
            <button
              onClick={searchProduct}
              className="px-5 py-3 bg-slate-800 hover:bg-slate-700 border border-slate-700 rounded-xl text-sm font-semibold transition"
            >
              Search
            </button>
            <button
              onClick={() => setShowScanner(!showScanner)}
              className="px-4 py-3 bg-blue-600/10 hover:bg-blue-600/20 text-blue-400 border border-blue-500/20 rounded-xl flex items-center gap-2 transition"
            >
              <Camera size={16} />
              <span>{showScanner ? 'Close' : 'Scan'}</span>
            </button>
          </div>

          {showScanner && (
            <div className="mt-4 p-4 rounded-xl bg-slate-900 border border-slate-800 flex justify-center">
              <div id="qr-reader" className="w-full max-w-sm overflow-hidden rounded-lg"></div>
            </div>
          )}

          {searchResults.length > 0 && (
            <div className="mt-4 border border-slate-800 rounded-xl divide-y divide-slate-800 overflow-hidden bg-slate-950/40">
              {searchResults.map((p) => (
                <div key={p.id} className="p-4 flex items-center justify-between hover:bg-slate-900/50 transition">
                  <div>
                    <h4 className="font-semibold text-sm">{p.name}</h4>
                    <span className="text-xs text-slate-500">SKU: {p.sku} | Price: ${p.sellingPrice} | Stock: {p.totalStock ?? 0}</span>
                  </div>
                  <button
                    onClick={() => addToCart(p)}
                    className="p-2 bg-blue-600 hover:bg-blue-500 rounded-lg text-white text-xs font-semibold flex items-center gap-1 transition"
                  >
                    <Plus size={14} /> Add
                  </button>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Cart items */}
        <div className="glass-panel p-6 rounded-2xl">
          <div className="flex items-center gap-2 mb-4">
            <ShoppingCart size={18} className="text-blue-400" />
            <h3 className="text-lg font-bold">Shopping Cart</h3>
            <span className="px-2 py-0.5 rounded-full bg-blue-500/15 text-blue-400 text-xs font-semibold">
              {cart.reduce((sum, item) => sum + item.quantity, 0)} items
            </span>
          </div>

          {cart.length === 0 ? (
            <div className="py-12 text-center text-slate-500 text-sm">
              Cart is currently empty. Add products to get started.
            </div>
          ) : (
            <div className="space-y-4 max-h-[400px] overflow-y-auto pr-1">
              {cart.map((item) => (
                <div key={item.product.id} className="p-4 rounded-xl bg-slate-950/20 border border-slate-800/60 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                  <div className="flex-1">
                    <h4 className="font-semibold text-sm text-white">{item.product.name}</h4>
                    <span className="text-xs text-slate-500">SKU: {item.product.sku} | Tax: {item.product.gstPercentage}% GST</span>
                  </div>
                  
                  <div className="flex items-center gap-6">
                    <div className="flex items-center gap-3 bg-slate-900 border border-slate-800 rounded-lg p-1">
                      <button onClick={() => updateCartQty(item.product.id, -1)} className="p-1 hover:bg-slate-800 text-slate-400 hover:text-white rounded transition">
                        <Minus size={14} />
                      </button>
                      <span className="w-8 text-center text-sm font-semibold">{item.quantity}</span>
                      <button onClick={() => updateCartQty(item.product.id, 1)} className="p-1 hover:bg-slate-800 text-slate-400 hover:text-white rounded transition">
                        <Plus size={14} />
                      </button>
                    </div>
                    
                    <div className="w-20 text-right font-bold text-sm">
                      ${(item.product.sellingPrice * item.quantity).toFixed(2)}
                    </div>
                    
                    <button onClick={() => removeCartItem(item.product.id)} className="p-2 text-red-500 hover:bg-red-500/10 rounded-lg transition">
                      <Trash2 size={16} />
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>

      {/* Bill Summary and Checkout */}
      <div className="space-y-6">
        <div className="glass-panel p-6 rounded-2xl flex flex-col justify-between h-full">
          <div>
            <h3 className="text-lg font-bold mb-4">Billing Summary</h3>
            
            <div className="space-y-3.5 border-b border-slate-800 pb-4 mb-4">
              <div className="flex justify-between text-sm text-slate-400">
                <span>Subtotal</span>
                <span className="text-white font-semibold">${subtotal.toFixed(2)}</span>
              </div>
              <div className="flex justify-between text-sm text-slate-400">
                <span>GST Tax</span>
                <span className="text-white font-semibold">${gstTax.toFixed(2)}</span>
              </div>
              <div className="flex justify-between text-sm text-slate-400">
                <span>Discount ($)</span>
                <input
                  type="number"
                  className="w-20 px-2 py-0.5 rounded border border-slate-700 bg-slate-900 text-right text-sm text-white font-semibold focus:outline-none focus:border-blue-500"
                  value={discount}
                  onChange={(e) => setDiscount(Math.max(0, parseFloat(e.target.value) || 0))}
                />
              </div>
            </div>

            <div className="flex justify-between text-lg font-extrabold text-white mb-6">
              <span>Grand Total</span>
              <span className="text-blue-400">${total.toFixed(2)}</span>
            </div>

            <div className="space-y-4 mb-6">
              <div>
                <label className="block text-xs font-semibold text-slate-400 uppercase mb-2">Payment Method</label>
                <select
                  className="w-full px-3 py-2.5 rounded-xl glass-input text-sm"
                  value={paymentMethod}
                  onChange={(e) => setPaymentMethod(e.target.value)}
                >
                  <option value="CASH">Cash</option>
                  <option value="CARD">Credit/Debit Card</option>
                  <option value="UPI">UPI Digital Payment</option>
                </select>
              </div>

              {paymentMethod === 'UPI' && total > 0 && (
                <div className="flex flex-col items-center justify-center p-5 bg-slate-900/80 border border-blue-500/30 rounded-2xl mb-4 relative overflow-hidden shadow-xl">
                  {/* Subtle top glow bar */}
                  <div className="absolute top-0 left-0 right-0 h-1 bg-gradient-to-r from-blue-500 via-indigo-500 to-purple-500 animate-pulse"></div>

                  <div className="flex items-center gap-2 mb-3">
                    <QrCode size={18} className="text-blue-400" />
                    <p className="text-white text-xs font-bold tracking-wide">Scan with any UPI App (GPay / PhonePe / Paytm)</p>
                  </div>

                  {/* QR Code box with active scanning animation border */}
                  <div className={`relative p-3 rounded-2xl transition-all duration-300 ${
                    upiPaymentState === 'SUCCESS' 
                      ? 'bg-emerald-500/20 border-2 border-emerald-500 shadow-lg shadow-emerald-500/20' 
                      : 'bg-white border-2 border-blue-500/40 shadow-lg shadow-blue-500/10'
                  }`}>
                    <img 
                      src={`https://api.qrserver.com/v1/create-qr-code/?size=160x160&data=${encodeURIComponent(`upi://pay?pa=store@upi&pn=StockFlow%20AI&am=${total.toFixed(2)}&cu=INR&tr=${upiTxnRef}`)}`}
                      alt="UPI QR Code"
                      className="w-36 h-36 rounded-lg"
                    />

                    {/* Scanning animation overlay line */}
                    {upiPaymentState === 'WAITING' && (
                      <div className="absolute inset-x-3 h-0.5 bg-blue-500/80 shadow-[0_0_8px_#3b82f6] animate-bounce top-1/2"></div>
                    )}
                  </div>

                  <div className="mt-3 text-center">
                    <p className="text-slate-300 text-xs font-semibold">Ref ID: <span className="font-mono text-blue-400">{upiTxnRef}</span></p>
                    <p className="text-slate-400 text-[11px] font-mono mt-0.5">Amount due: <span className="text-emerald-400 font-bold">${total.toFixed(2)}</span></p>
                  </div>

                  {/* Dynamic Status Banner */}
                  {upiPaymentState === 'WAITING' && (
                    <div className="mt-4 w-full flex items-center justify-between gap-2 p-2.5 rounded-xl bg-blue-500/10 border border-blue-500/20 text-blue-300 text-xs font-medium">
                      <div className="flex items-center gap-2">
                        <Loader2 size={15} className="animate-spin text-blue-400" />
                        <span>Listening for customer phone scan...</span>
                      </div>
                      <span className="flex h-2 w-2 relative">
                        <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-blue-400 opacity-75"></span>
                        <span className="relative inline-flex rounded-full h-2 w-2 bg-blue-500"></span>
                      </span>
                    </div>
                  )}

                  {upiPaymentState === 'SUCCESS' && (
                    <div className="mt-4 w-full flex items-center justify-center gap-2 p-2.5 rounded-xl bg-emerald-500/20 border border-emerald-500/40 text-emerald-300 text-xs font-bold animate-pulse">
                      <CheckCircle size={16} className="text-emerald-400" />
                      <span>Payment Verified! Processing Invoice...</span>
                    </div>
                  )}

                  {/* 1-Click Customer Payment Simulator */}
                  <button
                    type="button"
                    onClick={triggerAutoUpiPayment}
                    disabled={isAutoCheckingOut || upiPaymentState === 'SUCCESS'}
                    className="mt-4 w-full py-2.5 px-4 bg-gradient-to-r from-emerald-600 to-teal-600 hover:from-emerald-500 hover:to-teal-500 text-white rounded-xl text-xs font-bold flex items-center justify-center gap-2 shadow-md transition disabled:opacity-50"
                  >
                    <Smartphone size={15} />
                    <span>{isAutoCheckingOut ? 'Processing Payment...' : '📱 Simulate Customer Pay via Phone'}</span>
                    <Sparkles size={14} className="text-yellow-300" />
                  </button>
                </div>
              )}

              {paymentMethod === 'CARD' && (
                <div>
                  <label className="block text-xs font-semibold text-slate-400 uppercase mb-2">Transaction ID</label>
                  <input
                    type="text"
                    placeholder="Enter payment reference ID"
                    className="w-full px-3 py-2.5 rounded-xl glass-input text-sm"
                    value={transactionId}
                    onChange={(e) => setTransactionId(e.target.value)}
                  />
                </div>
              )}
            </div>

            {error && (
              <p className="text-red-400 text-xs mb-4 p-3 rounded-lg bg-red-500/5 border border-red-500/10">
                {error}
              </p>
            )}

            <button
              onClick={() => handleCheckout()}
              disabled={checkingOut || cart.length === 0}
              className="w-full py-3.5 bg-gradient-to-r from-blue-600 to-purple-600 hover:from-blue-500 hover:to-purple-500 text-white font-bold text-sm tracking-wide rounded-xl shadow-lg glow-btn disabled:opacity-50 transition"
            >
              {checkingOut ? 'Processing Checkout...' : 'Confirm Checkout & Pay'}
            </button>
          </div>
        </div>

        {/* Successful bill receipt card */}
        {successBill && (
          <div className="glass-panel p-6 rounded-2xl bg-green-500/5 border border-green-500/20 text-white">
            <div className="flex items-center gap-2 text-green-400 mb-3 font-semibold">
              <CheckCircle size={18} />
              <span>Checkout Successful!</span>
            </div>
            <p className="text-xs text-slate-400 mb-4">Invoice #{successBill.invoiceNumber} generated.</p>
            <div className="space-y-2 mb-4 text-sm bg-slate-950/30 p-4 rounded-xl border border-slate-800">
              <div className="flex justify-between"><span className="text-slate-400">Total Paid:</span><span className="font-bold">${successBill.totalRevenue ?? successBill.totalAmount}</span></div>
              <div className="flex justify-between"><span className="text-slate-400">Taxes:</span><span className="font-semibold">${successBill.gstAmount}</span></div>
            </div>
            
            {successBill.pdfUrl && (
              <button
                onClick={() => handleDownloadPdf(successBill.invoiceNumber)}
                className="w-full py-2.5 bg-slate-800 hover:bg-slate-700 border border-slate-700 text-xs rounded-xl flex items-center justify-center gap-2 transition"
              >
                <Download size={14} />
                Download PDF Invoice
              </button>
            )}
          </div>
        )}
      </div>
    </div>
  );
}
