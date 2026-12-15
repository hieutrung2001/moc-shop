import React, { useEffect, useMemo, useState } from 'react';
import { createRoot } from 'react-dom/client';
import './style.css';

const money = n => new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(n);

function App() {
  const [products, setProducts] = useState([]);
  const [query, setQuery] = useState('');
  const [cart, setCart] = useState({});
  const [showCart, setShowCart] = useState(false);
  const [customer, setCustomer] = useState({ customerName: '', phone: '', address: '' });
  const [notice, setNotice] = useState('');
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    fetch('/api/products')
      .then(r => { if (!r.ok) throw new Error('Không tải được sản phẩm'); return r.json(); })
      .then(setProducts)
      .catch(() => setNotice('Không kết nối được Backend. Hãy kiểm tra Docker Compose.'));
  }, []);

  const visibleProducts = products.filter(p => p.name.toLowerCase().includes(query.toLowerCase()));
  const cartItems = useMemo(() => products.filter(p => cart[p.id]).map(p => ({ ...p, quantity: cart[p.id] })), [products, cart]);
  const total = cartItems.reduce((sum, item) => sum + item.price * item.quantity, 0);
  const count = Object.values(cart).reduce((sum, qty) => sum + qty, 0);

  function changeQty(id, delta) {
    setCart(prev => {
      const next = { ...prev };
      const qty = (next[id] || 0) + delta;
      const product = products.find(p => p.id === id);
      const limit = product ? product.stock : 99;
      if (qty <= 0) delete next[id]; else next[id] = Math.min(qty, limit, 99);
      return next;
    });
  }

  async function checkout(event) {
    event.preventDefault();
    if (!cartItems.length) return;
    setBusy(true); setNotice('');
    try {
      const response = await fetch('/api/orders', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          ...customer,
          items: cartItems.map(item => ({ productId: item.id, quantity: item.quantity }))
        })
      });
      const data = await response.json();
      if (!response.ok) throw new Error(data.message || 'Đặt hàng không thành công');
      setNotice(`Đã tạo đơn hàng #${data.orderId}. Trạng thái thanh toán: ${data.paymentStatus}.`);
      setCart({});
      setCustomer({ customerName: '', phone: '', address: '' });
    } catch (error) {
      setNotice(error.message || 'Có lỗi xảy ra khi đặt hàng.');
    } finally { setBusy(false); }
  }

  return <div className="app">
    <header className="topbar">
      <a className="brand" href="#"><span className="brand-mark">M</span> Mộc Shop</a>
      <nav><a href="#products">Sản phẩm</a><a href="#about">Về chúng tôi</a></nav>
      <button className="cart-button" onClick={() => setShowCart(!showCart)} aria-label="Mở giỏ hàng">
        Giỏ hàng <span>{count}</span>
      </button>
    </header>

    <main>
      <section className="hero">
        <div className="hero-copy">
          <p className="eyebrow">MỘC SHOP · LỰA CHỌN MỖI NGÀY</p>
          <h1>Những món đồ<br /><em>tốt hơn cho bạn.</em></h1>
          <p className="hero-desc">Sản phẩm được chọn lọc kỹ lưỡng, thiết kế tinh giản và hữu ích cho cuộc sống thường ngày.</p>
          <a className="primary-link" href="#products">Khám phá sản phẩm <span>↗</span></a>
        </div>
        <div className="hero-art">
          <div className="sun"></div>
          <img src="https://images.unsplash.com/photo-1490312278390-ab64016e0aa9?auto=format&fit=crop&w=1000&q=85" alt="Không gian sống tối giản" />
          <div className="hero-tag">Đơn giản<br/>là đủ đầy.</div>
        </div>
      </section>

      <section id="products" className="products-section">
        <div className="section-heading">
          <div><p className="eyebrow">BỘ SƯU TẬP</p><h2>Sản phẩm nổi bật</h2></div>
          <label className="search"><span>⌕</span><input value={query} onChange={e => setQuery(e.target.value)} placeholder="Tìm sản phẩm..." /></label>
        </div>
        {notice && <div className="notice" role="status">{notice}</div>}
        <div className="product-grid">
          {visibleProducts.map((p, i) => <article className="product-card" key={p.id}>
            <div className="product-image">
              <img src={p.imageUrl} alt={p.name} loading="lazy" onError={e => { e.currentTarget.src = 'https://placehold.co/600x500/f0eee8/53615b?text=Moc+Shop'; }} />
              <span className="product-number">0{i + 1}</span>
            </div>
            <div className="product-info">
              <div><h3>{p.name}</h3><p>{p.description}</p></div>
              <div className="product-bottom"><div><strong>{money(p.price)}</strong><small className={`stock ${p.stock === 0 ? 'out' : ''}`}>{p.stock > 0 ? `Còn ${p.stock} sản phẩm` : 'Hết hàng'}</small></div><button className="add-button" disabled={p.stock === 0 || (cart[p.id] || 0) >= p.stock} onClick={() => changeQty(p.id, 1)} aria-label={`Thêm ${p.name} vào giỏ`}>+</button></div>
            </div>
          </article>)}
          {!visibleProducts.length && <p>Không tìm thấy sản phẩm phù hợp.</p>}
        </div>
      </section>

      <section id="about" className="about">
        <p className="eyebrow">MỘC SHOP</p><h2>Ít hơn, nhưng<br/><em>chất lượng hơn.</em></h2>
        <p>Chúng tôi tin rằng những sản phẩm tốt là những sản phẩm khiến cuộc sống hằng ngày trở nên dễ dàng và dễ chịu hơn.</p>
      </section>
    </main>

    <footer><a className="brand" href="#"><span className="brand-mark">M</span> Mộc Shop</a><span>© 2026 Mộc Shop. Cảm ơn bạn đã ghé thăm.</span></footer>

    {showCart && <div className="drawer-backdrop" onClick={() => setShowCart(false)}>
      <aside className="cart-drawer" onClick={e => e.stopPropagation()}>
        <div className="drawer-head"><div><p className="eyebrow">ĐƠN HÀNG CỦA BẠN</p><h2>Giỏ hàng ({count})</h2></div><button className="close" onClick={() => setShowCart(false)}>×</button></div>
        {!cartItems.length ? <p className="empty-cart">Giỏ hàng đang trống. Hãy chọn vài món bạn thích nhé.</p> : <>
          <div className="cart-lines">{cartItems.map(item => <div className="cart-line" key={item.id}>
            <img src={item.imageUrl} alt="" /><div className="cart-line-info"><strong>{item.name}</strong><span>{money(item.price)}</span><div className="qty"><button onClick={() => changeQty(item.id, -1)}>−</button><span>{item.quantity}</span><button onClick={() => changeQty(item.id, 1)}>+</button></div></div>
          </div>)}</div>
          <div className="checkout"><div className="total"><span>Tổng cộng</span><strong>{money(total)}</strong></div>
            <form onSubmit={checkout}>
              <label>Họ và tên<input required value={customer.customerName} onChange={e => setCustomer({...customer, customerName:e.target.value})} /></label>
              <label>Số điện thoại<input required type="tel" value={customer.phone} onChange={e => setCustomer({...customer, phone:e.target.value})} /></label>
              <label>Địa chỉ nhận hàng<textarea required rows="2" value={customer.address} onChange={e => setCustomer({...customer, address:e.target.value})} /></label>
              <button className="submit-order" disabled={busy}>{busy ? 'Đang gửi...' : 'Đặt hàng'}</button>
            </form>
          </div>
        </>}
      </aside>
    </div>}
  </div>;
}

createRoot(document.getElementById('root')).render(<App />);
