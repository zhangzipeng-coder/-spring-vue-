/* ============================================================
   拾光优选 · 共享外壳 / 组件渲染 / 画板包装
   依赖：icons-data.js、icons.js、mock-data.js
   ============================================================ */
(function () {
  var M = window.MOCK;
  var UI = window.UI = { pages: {}, ui: {} };
  UI.define = function (id, def) { def.id = id; UI.pages[id] = def; };
  var ico = window.icon;

  /* ---------- 基础工具 ---------- */
  UI.img = function (name) {
    var base = location.pathname.indexOf('/pages/') > -1 ? '../assets/img/products/' : 'assets/img/products/';
    return base + name + '.svg';
  };
  UI.pageHref = function (file) {
    return (location.pathname.indexOf('/pages/') > -1 ? '' : 'pages/') + file;
  };
  UI.esc = function (s) {
    return String(s == null ? '' : s).replace(/[&<>"']/g, function (c) {
      return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c];
    });
  };
  UI.param = function (name) {
    var m = new RegExp('[?&]' + name + '=([^&#]*)').exec(location.search);
    return m ? decodeURIComponent(m[1].replace(/\+/g, ' ')) : '';
  };
  UI.fmt = function (n) { return Number(n || 0).toLocaleString('zh-CN'); };
  UI.moneyText = function (n) { return Number(n || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 }); };
  UI.money = function (n, cls) {
    return '<span class="price' + (cls ? ' ' + cls : '') + '"><span class="sym">¥</span>' + UI.moneyText(n) + '</span>';
  };
  UI.salesText = function (n) { return n >= 10000 ? (n / 10000).toFixed(1).replace(/\.0$/, '') + ' 万' : String(n); };
  UI.product = function (id) {
    if (!UI._pmap) { UI._pmap = {}; M.products.forEach(function (p) { UI._pmap[p.id] = p; }); }
    return UI._pmap[id];
  };
  UI.cat = function (id) {
    if (!UI._cmap) { UI._cmap = {}; M.cats.forEach(function (c) { UI._cmap[c.id] = c; }); }
    return UI._cmap[id] || { name: '', icon: 'grid' };
  };
  UI.catCount = function (cid, sub) {
    return M.products.filter(function (p) { return p.cat === cid && (!sub || p.subcat === sub); }).length;
  };

  /* 本地状态：购物车 / 收藏 / 订单 / 工单（localStorage + 内存兜底） */
  var LS = {
    get: function (k, fb) { try { var v = localStorage.getItem(k); return v ? JSON.parse(v) : fb; } catch (e) { return fb; } },
    set: function (k, v) { try { localStorage.setItem(k, JSON.stringify(v)); } catch (e) { /* file:// 下可能不可用 */ } }
  };
  UI._defaultCart = [
    { id: 'p01', qty: 1, sel: true }, { id: 'p03', qty: 1, sel: true },
    { id: 'p08', qty: 2, sel: true }, { id: 'p20', qty: 1, sel: true }
  ];
  var cart = LS.get('sg_v1_cart', null);
  if (!Array.isArray(cart)) cart = UI._defaultCart.slice();
  var favs = LS.get('sg_v1_favs', null);
  if (!Array.isArray(favs)) favs = ['p01', 'p07', 'p10', 'p19'];
  var savedOrders = LS.get('sg_v1_orders', null);
  if (Array.isArray(savedOrders)) M.orders = savedOrders;
  var savedTickets = LS.get('sg_v1_tickets', null);
  if (Array.isArray(savedTickets)) M.tickets = savedTickets;

  UI.state = {
    get cart() { return cart; },
    get favs() { return favs; },
    saveCart: function () { LS.set('sg_v1_cart', cart); },
    saveFavs: function () { LS.set('sg_v1_favs', favs); },
    saveOrders: function () { LS.set('sg_v1_orders', M.orders); },
    saveTickets: function () { LS.set('sg_v1_tickets', M.tickets); },
    cartCount: function () { return cart.reduce(function (s, it) { return s + (UI.product(it.id) && UI.product(it.id).status === 'ON' ? it.qty : 0); }, 0); },
    cartAdd: function (id, qty) {
      var p = UI.product(id); if (!p) return false;
      if (p.status !== 'ON' || p.stock <= 0) return false;
      var it = cart.filter(function (x) { return x.id === id; })[0];
      if (it) { it.qty = Math.min(p.stock, it.qty + (qty || 1)); it.sel = true; }
      else cart.push({ id: id, qty: qty || 1, sel: true });
      UI.state.saveCart();
      return true;
    },
    cartQty: function (id, d) {
      var it = cart.filter(function (x) { return x.id === id; })[0]; if (!it) return;
      var p = UI.product(id); var max = p ? Math.max(1, p.stock) : 9;
      it.qty = Math.max(1, Math.min(max, it.qty + d));
      UI.state.saveCart();
    },
    cartRemove: function (id) { for (var i = cart.length - 1; i >= 0; i--) { if (cart[i].id === id) cart.splice(i, 1); } UI.state.saveCart(); },
    cartToggle: function (id) { var it = cart.filter(function (x) { return x.id === id; })[0]; if (it) { it.sel = !it.sel; UI.state.saveCart(); } },
    cartSetAll: function (v) { cart.forEach(function (it) { var p = UI.product(it.id); if (p && p.status === 'ON' && p.stock > 0) it.sel = v; }); UI.state.saveCart(); },
    cartClearSelected: function () { for (var i = cart.length - 1; i >= 0; i--) { if (cart[i].sel) cart.splice(i, 1); } UI.state.saveCart(); },
    isFav: function (id) { return favs.indexOf(id) > -1; },
    toggleFav: function (id) {
      var i = favs.indexOf(id);
      if (i > -1) { favs.splice(i, 1); UI.state.saveFavs(); return false; }
      favs.unshift(id); UI.state.saveFavs(); return true;
    }
  };
  /* 兼容外层引用 */
  Object.defineProperty(UI.state, '_cartRef', { get: function () { return cart; } });

  /* ---------- 基础小组件 ---------- */
  UI.reasonChip = function (code, sm) {
    var r = M.reasons[code]; if (!r) return '';
    return '<span class="reason-chip ' + r.cls + '">' + ico(r.icon || 'wand', 12) + ' ' + r.label + '</span>';
  };
  UI.reasonLabel = function (code) { return (M.reasons[code] || {}).label || code; };

  UI.stars = function (rating, opts) {
    opts = opts || {};
    var full = Math.round(rating || 0);
    var size = opts.lg ? 18 : 14;
    var html = '<span class="stars' + (opts.lg ? ' stars--lg' : '') + '" aria-label="评分 ' + rating + '">';
    for (var i = 1; i <= 5; i++) html += ico('star', size, i <= full ? 'icon--star-on' : 'icon--star-off');
    return html + '</span>';
  };

  UI.avatar = function (text, color, size, extra) {
    return '<span class="avatar ' + (color ? 'avatar--' + color : '') + (size ? ' avatar--' + size : '') + (extra ? ' ' + extra : '') + '">' + UI.esc(text) + '</span>';
  };

  UI.orderBadge = function (st) {
    var s = M.orderStatus[st] || { label: st, cls: 'badge--gray' };
    return '<span class="badge ' + s.cls + '"><span class="dot"></span>' + s.label + '</span>';
  };
  UI.ticketBadge = function (st) {
    var s = M.ticketStatus[st] || { label: st, cls: 'badge--gray' };
    return '<span class="badge ' + s.cls + '"><span class="dot"></span>' + s.label + '</span>';
  };
  UI.orderAmount = function (o) {
    var goods = o.items.reduce(function (s, it) { return s + it.price * it.qty; }, 0);
    return Math.max(0, goods + (o.freight || 0) - (o.discount || 0));
  };

  /* 商品卡 */
  UI.productCard = function (p, opts) {
    opts = opts || {};
    if (typeof p === 'string') p = UI.product(p);
    if (!p) return '';
    var fav = UI.state.isFav(p.id);
    var soldOut = p.stock <= 0 || p.status !== 'ON';
    var href = UI.pageHref('product-detail.html?id=' + p.id);
    var badgeCls = p.badge === '热卖' ? 'badge--solid-rose' : (p.badge === '新品' ? 'badge--brand' : 'badge--sky');
    var badges = '';
    if (soldOut) badges += '<span class="badge badge--gray badge--sm">已售罄</span>';
    else if (p.badge) badges += '<span class="badge ' + badgeCls + ' badge--sm">' + UI.esc(p.badge) + '</span>';
    if (!soldOut && p.stock <= 20) badges += '<span class="badge badge--yellow badge--sm">仅剩 ' + p.stock + ' 件</span>';

    var reasonCode = opts.reason || '';
    var footer = '';
    if (opts.dismiss) {
      footer = '<div class="p-card__footer-reason">' + (reasonCode ? UI.reasonChip(reasonCode) : '<span class="p-card__stock">' + UI.esc(p.brand) + '</span>') +
        '<button class="p-card__dismiss" data-act="dismiss" data-id="' + p.id + '" title="减少此类推荐">不感兴趣</button></div>';
    } else if (opts.showReason) {
      footer = '<div class="p-card__footer-reason">' + (reasonCode ? UI.reasonChip(reasonCode) : UI.reasonChip(p.reasons[0])) +
        '<span class="p-card__stock' + (p.stock <= 20 && !soldOut ? ' is-low' : '') + '">' + (soldOut ? '补货中' : '库存 ' + p.stock) + '</span></div>';
    }

    return '<article class="p-card' + (soldOut ? ' p-card--soldout' : '') + '" data-pid="' + p.id + '">' +
      '<div class="p-card__media">' +
      '<div class="p-card__badges">' + badges + '</div>' +
      '<button class="p-card__fav' + (fav ? ' is-on' : '') + '" data-act="fav" data-id="' + p.id + '" aria-label="收藏 ' + UI.esc(p.name) + '">' + ico('heart', 16) + '</button>' +
      '<a href="' + href + '" aria-label="' + UI.esc(p.name) + '"><img src="' + UI.img(p.img) + '" alt="' + UI.esc(p.name) + '" loading="lazy"></a>' +
      '</div>' +
      '<div class="p-card__body">' +
      '<a class="p-card__title" href="' + href + '">' + UI.esc(p.name) + '</a>' +
      '<div class="p-card__sub">' + UI.esc(p.sub) + '</div>' +
      '<div class="p-card__meta">' + UI.stars(p.rating) + '<b>' + p.rating.toFixed(1) + '</b><span>' + UI.fmt(p.reviews) + ' 条评价</span><span>· 已售 ' + UI.salesText(p.sales) + '</span></div>' +
      '<div class="p-card__foot">' +
      '<div class="p-card__price">' + UI.money(p.price) + '<span class="price-origin">¥' + p.origin + '</span></div>' +
      '<button class="p-card__add' + (soldOut ? ' is-disabled' : '') + '" data-act="add-cart" data-id="' + p.id + '" aria-label="加入购物车" title="' + (soldOut ? '暂时缺货' : '加入购物车') + '">' + ico(soldOut ? 'ban' : 'plus', 17) + '</button>' +
      '</div>' + footer +
      '</div></article>';
  };

  UI.aiProductCard = function (p, code) {
    if (typeof p === 'string') p = UI.product(p);
    if (!p) return '';
    return '<a class="ai-p-card" href="' + UI.pageHref('product-detail.html?id=' + p.id) + '">' +
      '<span class="ai-p-card__img"><img src="' + UI.img(p.img) + '" alt="' + UI.esc(p.name) + '"></span>' +
      '<span class="ai-p-card__body">' +
      '<span class="ai-p-card__name">' + UI.esc(p.name) + '</span>' +
      '<span class="ai-p-card__reason">' + UI.esc(UI.reasonLabel(code || (p.reasons && p.reasons[0]))) + ' · ' + UI.esc(p.brand) + '</span>' +
      '<span class="ai-p-card__price">' + UI.money(p.price) + '</span>' +
      '</span></a>';
  };

  /* ---------- Toast / Modal / Drawer ---------- */
  UI.toast = function (msg, type) {
    var stack = document.querySelector('.toast-stack');
    if (!stack) { stack = document.createElement('div'); stack.className = 'toast-stack'; document.body.appendChild(stack); }
    var el = document.createElement('div');
    el.className = 'toast toast--' + (type || 'success');
    var ic = type === 'danger' ? 'x-circle' : (type === 'info' ? 'info' : (type === 'warn' ? 'alert-triangle' : 'check-circle'));
    el.innerHTML = ico(ic, 18) + '<span>' + UI.esc(msg) + '</span>';
    stack.appendChild(el);
    setTimeout(function () { el.classList.add('is-leave'); setTimeout(function () { el.remove(); }, 260); }, 2400);
  };

  UI.closeOverlays = function () {
    document.querySelectorAll('.overlay').forEach(function (o) { o.remove(); });
  };

  UI.modal = function (opts) {
    var ov = document.createElement('div');
    ov.className = 'overlay';
    ov.setAttribute('role', 'dialog'); ov.setAttribute('aria-modal', 'true');
    ov.innerHTML = '<div class="modal' + (opts.size ? ' modal--' + opts.size : '') + '">' +
      '<div class="modal__head"><div><h3>' + opts.title + '</h3>' + (opts.sub ? '<div class="sub">' + opts.sub + '</div>' : '') + '</div>' +
      '<button class="icon-btn" data-close aria-label="关闭">' + ico('close', 18) + '</button></div>' +
      '<div class="modal__body">' + (opts.body || '') + '</div>' +
      (opts.foot ? '<div class="modal__foot">' + opts.foot + '</div>' : '') + '</div>';
    document.body.appendChild(ov);
    function close() { document.removeEventListener('keydown', onKey); ov.remove(); if (opts.onClose) opts.onClose(); }
    function onKey(e) { if (e.key === 'Escape') close(); }
    ov.addEventListener('mousedown', function (e) { if (e.target === ov) close(); });
    ov.addEventListener('click', function (e) { if (e.target.closest('[data-close]')) close(); });
    document.addEventListener('keydown', onKey);
    return { el: ov, close: close };
  };

  UI.drawer = function (opts) {
    var ov = document.createElement('div');
    ov.className = 'overlay overlay--drawer';
    ov.setAttribute('role', 'dialog'); ov.setAttribute('aria-modal', 'true');
    ov.innerHTML = '<div class="drawer' + (opts.size === 'lg' ? ' drawer--lg' : '') + '">' +
      '<div class="drawer__head"><div><h3 style="font-size:18px">' + opts.title + '</h3>' + (opts.sub ? '<div class="sub" style="font-size:12.5px;color:var(--ink-500);margin-top:4px">' + opts.sub + '</div>' : '') + '</div>' +
      '<button class="icon-btn" data-close aria-label="关闭">' + ico('close', 18) + '</button></div>' +
      '<div class="drawer__body">' + (opts.body || '') + '</div>' +
      (opts.foot ? '<div class="drawer__foot">' + opts.foot + '</div>' : '') + '</div>';
    document.body.appendChild(ov);
    function close() { document.removeEventListener('keydown', onKey); ov.remove(); if (opts.onClose) opts.onClose(); }
    function onKey(e) { if (e.key === 'Escape') close(); }
    ov.addEventListener('mousedown', function (e) { if (e.target === ov) close(); });
    ov.addEventListener('click', function (e) { if (e.target.closest('[data-close]')) close(); });
    document.addEventListener('keydown', onKey);
    return { el: ov, close: close };
  };

  /* ---------- 品牌 / 用户端外壳 ---------- */
  UI.brand = function (href, sm) {
    return '<a class="brand' + (sm ? ' brand--sm' : '') + '" href="' + (href || 'home.html') + '">' +
      '<span class="brand__mark">' + ico('sparkles', sm ? 17 : 20) + '</span>' +
      '<div class="brand__text"><div class="brand__name">拾光优选</div><div class="brand__sub">SHIGUANG SELECT</div></div></a>';
  };

  UI.userHeader = function (active) {
    var navs = [
      { key: 'home', label: '首页', icon: 'home', href: 'home.html' },
      { key: 'products', label: '全部商品', icon: 'grid', href: 'products.html' },
      { key: 'assistant', label: 'AI 智能客服', icon: 'sparkles', href: 'assistant.html' },
      { key: 'orders', label: '我的订单', icon: 'receipt', href: 'orders.html' },
      { key: 'account', label: '个人中心', icon: 'user', href: 'account-profile.html' }
    ];
    var isActive = function (n) {
      if (n.key === active) return true;
      if (n.key === 'products' && active === 'product-detail') return true;
      if (n.key === 'orders' && active === 'order-detail') return true;
      if (n.key === 'account' && /^account-|^favorites|^reviews|^tickets|^ticket-detail/.test(active)) return true;
      return false;
    };
    var cnt = UI.state.cartCount();
    var u = M.user;
    return '<header class="site-header"><div class="container site-header__inner">' +
      UI.brand('home.html') +
      '<nav class="main-nav" aria-label="主导航">' + navs.map(function (n) {
        return '<a href="' + n.href + '" class="' + (isActive(n) ? 'is-active' : '') + '">' + ico(n.icon, 16) + n.label + '</a>';
      }).join('') + '</nav>' +
      '<form class="header-search" data-form="search" role="search">' +
      ico('search', 17) +
      '<input type="search" name="q" placeholder="搜索商品、品牌或关键词" aria-label="搜索商品" autocomplete="off">' +
      '<button type="submit" aria-label="搜索">' + ico('search', 16) + '</button></form>' +
      '<div class="header-actions">' +
      '<a class="header-ai-link" href="assistant.html" title="AI 智能客服">' + ico('sparkles', 16) + '<span>问 AI 客服</span></a>' +
      '<a class="icon-btn header-cart tooltip-host" href="cart.html" data-tip="购物车" aria-label="购物车">' + ico('shopping-bag', 20) +
      (cnt > 0 ? '<span class="count-badge" id="cart-badge">' + cnt + '</span>' : '<span class="count-badge" id="cart-badge" hidden>0</span>') + '</a>' +
      '<div style="position:relative">' +
      '<button class="header-user" data-act="toggle-menu" data-menu="user-menu" aria-haspopup="true">' +
      UI.avatar(u.avatarText, 'user', 'sm') +
      '<span style="text-align:left"><span class="header-user__name" style="display:block">' + u.name + '</span><span class="header-user__meta">' + u.level + '</span></span>' +
      ico('chevron-down', 14) + '</button>' +
      '<div class="menu-pop" id="user-menu" hidden style="right:0;top:calc(100% + 8px)">' +
      '<div class="menu-label">我的账户</div>' +
      '<a class="menu-item" href="account-profile.html">' + ico('user', 17) + '个人资料与偏好</a>' +
      '<a class="menu-item" href="account-favorites.html">' + ico('heart', 17) + '我的收藏</a>' +
      '<a class="menu-item" href="account-reviews.html">' + ico('star', 17) + '我的评价</a>' +
      '<a class="menu-item" href="account-tickets.html">' + ico('ticket', 17) + '我的工单</a>' +
      '<div class="menu-sep"></div>' +
      '<a class="menu-item" href="admin.html">' + ico('shield', 17) + '切换为管理端视角</a>' +
      '<a class="menu-item danger" href="login.html">' + ico('logout', 17) + '退出登录</a>' +
      '</div></div></div></div></header>';
  };

  UI.userFooter = function () {
    return '<footer class="site-footer"><div class="container">' +
      '<div class="site-footer__grid">' +
      '<div><a class="brand brand--sm" href="home.html" style="margin-bottom:12px"><span class="brand__mark">' + ico('sparkles', 17) + '</span><div class="brand__text"><div class="brand__name">拾光优选</div><div class="brand__sub">SHIGUANG SELECT</div></div></a>' +
      '<p style="font-size:12.5px;color:var(--ink-500);line-height:1.8;max-width:300px">基于 SpringBoot + Vue 的商品推荐系统。用可解释的推荐与有温度的 AI 客服，帮你更快找到真正合适的那一件。</p>' +
      '<div class="footer-tags mt-3"><span class="tag tag--brand">可解释推荐</span><span class="tag tag--sky">AI 智能客服</span><span class="tag">演示数据</span></div></div>' +
      '<div><h5>选购与服务</h5><div class="site-footer__links"><a href="products.html">全部商品</a><a href="assistant.html">AI 智能客服</a><a href="cart.html">购物车</a><a href="orders.html">我的订单</a><a href="account-tickets.html">售后工单</a></div></div>' +
      '<div><h5>会员中心</h5><div class="site-footer__links"><a href="account-profile.html">个人资料</a><a href="account-favorites.html">我的收藏</a><a href="account-reviews.html">我的评价</a><a href="account-tickets.html">我的工单</a></div></div>' +
      '<div><h5>服务保障</h5><div class="site-footer__links"><span>7 天无理由退货</span><span>15 天质量问题换货</span><span>正品保障 · 极速退款</span><span>7 × 12 小时人工客服</span></div></div>' +
      '</div>' +
      '<div class="site-footer__bottom"><span>© 2026 拾光优选 · 商品推荐系统 UI 设计稿（Mock 演示，页面数据均为虚构）</span>' +
      '<span>青绿 + 天空蓝 · 浅色主题 · 无紫色 / 橙色</span></div>' +
      '</div></footer>';
  };

  UI.userPage = function (def, content) {
    return UI.userHeader(def.nav || def.id) +
      '<main class="page"><div class="container' + (def.narrow ? ' page--narrow' : '') + '">' + content + '</div></main>' +
      UI.userFooter();
  };

  UI.crumbs = function (items) {
    return '<nav class="breadcrumb" aria-label="面包屑">' + items.map(function (it, i) {
      var last = i === items.length - 1;
      var sep = last ? '' : ico('chevron-right', 13);
      return it.href ? '<a href="' + it.href + '">' + it.label + '</a>' + sep : '<span class="current">' + it.label + '</span>';
    }).join('') + '</nav>';
  };

  /* ---------- 管理端外壳 ---------- */
  UI.adminNav = [
    { group: '概览', items: [
      { key: 'dashboard', label: '经营概览', icon: 'layout', href: 'admin.html' },
      { key: 'users', label: '用户管理', icon: 'users', href: 'admin-users.html' }
    ] },
    { group: '商品与交易', items: [
      { key: 'categories', label: '分类管理', icon: 'grid', href: 'admin-categories.html' },
      { key: 'products', label: '商品管理', icon: 'package', href: 'admin-products.html' },
      { key: 'orders', label: '订单管理', icon: 'receipt', href: 'admin-orders.html' },
      { key: 'reviews', label: '评价管理', icon: 'star', href: 'admin-reviews.html' }
    ] },
    { group: '推荐与 AI', items: [
      { key: 'recommend', label: '推荐运营', icon: 'target', href: 'admin-recommend.html' },
      { key: 'knowledge', label: '知识库', icon: 'book', href: 'admin-ai-knowledge.html' },
      { key: 'ai-tickets', label: 'AI 工单', icon: 'headset', href: 'admin-ai-tickets.html' },
      { key: 'ai-quality', label: 'AI 质量', icon: 'shield', href: 'admin-ai-quality.html' },
      { key: 'jobs', label: '任务中心', icon: 'server', href: 'admin-jobs.html' }
    ] }
  ];

  UI.adminCounts = function () {
    return {
      reviews: M.adminReviews.filter(function (r) { return r.status === 'PENDING'; }).length,
      tickets: M.tickets.filter(function (t) { return t.status === 'OPEN' || t.status === 'IN_PROGRESS'; }).length,
      orders: M.orders.filter(function (o) { return o.status === 'PAID'; }).length
    };
  };

  UI.adminShell = function (active, opts, content) {
    var counts = UI.adminCounts();
    var title = opts.title || '';
    var group = opts.group || '管理后台';
    var side = '<aside class="admin-sidebar">' +
      '<a class="brand brand--sm" href="admin.html"><span class="brand__mark">' + ico('sparkles', 17) + '</span>' +
      '<div class="brand__text"><div class="brand__name">拾光优选</div><div class="brand__sub">ADMIN CONSOLE</div></div></a>' +
      '<div class="side-badge">' + ico('shield', 14) + '<span>管理后台 · 演示数据</span></div>' +
      UI.adminNav.map(function (g) {
        return '<div class="side-group"><div class="side-group__title">' + g.group + '</div>' + g.items.map(function (it) {
          var badge = '';
          if (it.key === 'reviews' && counts.reviews) badge = '<span class="side-count">' + counts.reviews + '</span>';
          if (it.key === 'ai-tickets' && counts.tickets) badge = '<span class="side-count">' + counts.tickets + '</span>';
          if (it.key === 'orders' && counts.orders) badge = '<span class="side-count side-count--soft">' + counts.orders + '</span>';
          return '<a class="side-link' + (it.key === active ? ' is-active' : '') + '" href="' + it.href + '">' + ico(it.icon, 18) + '<span>' + it.label + '</span>' + badge + '</a>';
        }).join('') + '</div>';
      }).join('') +
      '<div class="admin-sidebar__foot">' +
      '<a class="side-link" href="home.html">' + ico('home', 18) + '<span>返回商城首页</span></a>' +
      '<div class="side-help"><b>演示提示</b>页面中的修改、发布与触发操作均作用于当前浏览器内的 Mock 数据，不会提交到服务器。</div>' +
      '</div></aside>';

    var top = '<header class="admin-topbar">' +
      '<div class="admin-topbar__title"><div class="crumb">' + ico('layout', 12) + '<span>管理后台</span>' + ico('chevron-right', 12) + '<span>' + group + '</span></div><h1>' + title + '</h1></div>' +
      '<div class="admin-topbar__actions">' +
      '<label class="admin-search">' + ico('search', 16) + '<input type="search" placeholder="搜索订单、商品或用户…" aria-label="全局搜索" data-act="admin-search"></label>' +
      '<button class="icon-btn tooltip-host" data-tip="通知" data-act="admin-notice" aria-label="通知" style="position:relative">' + ico('bell', 19) + '<span style="position:absolute;top:8px;right:8px;width:7px;height:7px;border-radius:50%;background:var(--rose-500);border:1.5px solid #fff"></span></button>' +
      '<a class="btn btn-outline btn-sm" href="home.html">' + ico('shopping-bag', 15) + '用户端</a>' +
      '<div style="position:relative">' +
      '<button class="admin-user" data-act="toggle-menu" data-menu="admin-menu" aria-haspopup="true">' + UI.avatar('管', 'user', 'sm') +
      '<span style="text-align:left"><span class="admin-user__name" style="display:block">管理员</span><span class="admin-user__role">ADMIN · admin</span></span>' + ico('chevron-down', 14) + '</button>' +
      '<div class="menu-pop" id="admin-menu" hidden style="right:0;top:calc(100% + 8px)">' +
      '<div class="menu-label">admin@example.com</div>' +
      '<a class="menu-item" href="home.html">' + ico('shopping-bag', 17) + '切换到用户端视角</a>' +
      '<a class="menu-item" href="account-profile.html">' + ico('user', 17) + '个人资料</a>' +
      '<div class="menu-sep"></div>' +
      '<a class="menu-item danger" href="login.html">' + ico('logout', 17) + '退出登录</a>' +
      '</div></div></div></header>';

    return '<div class="admin-shell">' + side + '<div class="admin-main">' + top + '<div class="admin-content">' + content + '</div></div></div>';
  };

  /* ---------- 画板包装 ---------- */
  var ROLE_LABEL = { user: '用户端', admin: '管理端', auth: '用户端 · 登录注册', state: '公共状态页' };

  UI.designTopbar = function (def) {
    var isAdmin = def.type === 'admin';
    return '<div class="design-topbar">' +
      '<a class="dt-brand" href="../index.html"><span class="brand__mark">' + ico('sparkles', 15) + '</span><span>拾光优选 · UI 设计稿</span></a>' +
      '<span class="dt-sep"></span><span class="dt-title">' + def.title + '</span><span class="dt-route">' + def.route + '</span>' +
      '<div class="dt-actions">' +
      '<a class="btn btn-ghost btn-sm" href="../index.html">' + ico('layout', 15) + '页面总览</a>' +
      '<a class="btn btn-ghost btn-sm" href="../design-system.html">' + ico('sliders', 15) + '设计规范</a>' +
      '<a class="btn btn-ghost btn-sm" href="../icons.html">' + ico('sparkles', 15) + '图标库</a>' +
      '<a class="btn btn-soft btn-sm" href="' + (isAdmin ? 'home.html' : 'admin.html') + '">' + ico(isAdmin ? 'shopping-bag' : 'shield', 15) + (isAdmin ? '切换到用户端' : '切换到管理端') + '</a>' +
      '</div></div>';
  };

  UI.notes = function (list) {
    if (!list || !list.length) return '';
    return '<div class="design-notes">' + list.map(function (n) {
      return '<div class="design-note"><h4>' + ico(n.icon || 'info', 15) + n.title + '</h4>' +
        (n.items ? '<ul>' + n.items.map(function (t) { return '<li>' + t + '</li>'; }).join('') + '</ul>' : '<p>' + n.text + '</p>') + '</div>';
    }).join('') + '</div>';
  };

  UI.sheetBar = function (def) {
    var role = ROLE_LABEL[def.type] || '页面';
    return '<div class="design-sheet__dots"><span></span><span></span><span></span></div>' +
      '<span>' + role + ' · 桌面端 1440px 设计稿 · 浅色主题</span>' +
      '<span style="font-family:var(--font-mono);font-size:11px">' + def.route + '</span>';
  };

  UI.renderStandalone = function (def) {
    return UI.designTopbar(def) +
      '<div class="design-canvas">' +
      '<div class="design-sheet' + (def.type === 'admin' ? '' : ' design-sheet--user') + '">' +
      '<div class="design-sheet__bar">' + UI.sheetBar(def) + '</div>' +
      '<div class="design-sheet__stage" id="stage">' + def.render() + '</div>' +
      '</div>' + UI.notes(def.notes) + '</div>';
  };

  UI.boot = function () {
    var app = document.getElementById('app');
    if (!app) return;
    var id = document.body.getAttribute('data-page');
    var def = UI.pages[id];
    UI.current = def || null;
    if (!def) {
      app.innerHTML = '<div style="padding:48px;font-family:sans-serif">未注册的页面模板：<b>' + UI.esc(id) + '</b></div>';
      return;
    }
    if (def.type === 'portal') {
      document.body.className = 'design-body';
      app.innerHTML = UI.portalHeader(def.navKey || def.id) + '<main class="portal">' + def.render() + '</main>';
    } else {
      document.body.className = 'design-mode';
      app.innerHTML = UI.renderStandalone(def);
    }
    if (def.mount) def.mount();
  };

  UI.rerender = function (keepScroll) {
    var def = UI.current; if (!def) return;
    var y = window.scrollY;
    if (def.type === 'portal') {
      var app = document.getElementById('app');
      if (app) app.innerHTML = UI.portalHeader(def.navKey || def.id) + '<main class="portal">' + def.render() + '</main>';
    } else {
      var stage = document.getElementById('stage');
      if (stage) stage.innerHTML = def.render();
    }
    if (def.mount) def.mount();
    if (keepScroll !== false) window.scrollTo(0, y);
    UI.refreshCartBadge();
  };

  UI.refreshCartBadge = function () {
    var b = document.getElementById('cart-badge'); if (!b) return;
    var n = UI.state.cartCount();
    b.textContent = n;
    b.hidden = n <= 0;
  };

  /* ---------- 门户外壳 ---------- */
  UI.portalHeader = function (active) {
    var nav = [['index', '页面总览', 'index.html'], ['design-system', '设计规范', 'design-system.html'], ['icons', '图标库', 'icons.html']];
    return '<header class="portal-header">' +
      '<a class="brand brand--sm" href="index.html"><span class="brand__mark">' + ico('sparkles', 17) + '</span>' +
      '<div class="brand__text"><div class="brand__name">拾光优选</div><div class="brand__sub">UI DESIGN KIT</div></div></a>' +
      '<nav class="portal-nav" aria-label="设计门户">' + nav.map(function (n) {
        return '<a href="' + n[2] + '" class="' + (active === n[0] ? 'is-active' : '') + '">' + n[1] + '</a>';
      }).join('') + '</nav>' +
      '<div class="portal-header__right">' +
      '<a class="btn btn-outline btn-sm" href="pages/login.html">' + ico('login', 15) + '登录页</a>' +
      '<a class="btn btn-primary btn-sm" href="pages/home.html">' + ico('external-link', 15) + '打开演示</a>' +
      '</div></header>';
  };

  /* 路由表（页面清单，供门户与检索） */
  UI.pageList = [
    { id: 'login', title: '登录', route: '/login', group: 'user', icon: 'login', href: 'pages/login.html', desc: '账号密码登录 + 演示角色快捷切换' },
    { id: 'register', title: '注册', route: '/register', group: 'user', icon: 'user', href: 'pages/register.html', desc: '手机号注册、验证码与协议确认' },
    { id: 'home', title: '首页', route: '/', group: 'user', icon: 'home', href: 'pages/home.html', desc: 'Hero、分类导航、可解释推荐信息流' },
    { id: 'products', title: '商品列表 / 搜索', route: '/products', group: 'user', icon: 'grid', href: 'pages/products.html', desc: '分类、价格、评分筛选与排序分页' },
    { id: 'product-detail', title: '商品详情', route: '/products/:id', group: 'user', icon: 'package', href: 'pages/product-detail.html', desc: '图集、价格、评价与相似推荐理由' },
    { id: 'cart', title: '购物车', route: '/cart', group: 'user', icon: 'shopping-bag', href: 'pages/cart.html', desc: '勾选结算、数量调整、凑单关联推荐' },
    { id: 'checkout', title: '确认订单 / 结算', route: '/checkout', group: 'user', icon: 'credit-card', href: 'pages/checkout.html', desc: '地址选择、商品清单与模拟支付' },
    { id: 'orders', title: '我的订单', route: '/orders', group: 'user', icon: 'receipt', href: 'pages/orders.html', desc: '状态筛选、模拟支付、取消与确认收货' },
    { id: 'order-detail', title: '订单详情', route: '/orders/:id', group: 'user', icon: 'truck', href: 'pages/order-detail.html', desc: '状态、物流、金额明细与进度时间线' },
    { id: 'account-profile', title: '个人资料与偏好', route: '/account/profile', group: 'user', icon: 'settings', href: 'pages/account-profile.html', desc: '个人资料、推荐偏好与收货地址管理' },
    { id: 'account-favorites', title: '我的收藏', route: '/account/favorites', group: 'user', icon: 'heart', href: 'pages/account-favorites.html', desc: '收藏商品、降价提示与加购' },
    { id: 'account-reviews', title: '我的评价', route: '/account/reviews', group: 'user', icon: 'star', href: 'pages/account-reviews.html', desc: '待评价、写评价与已评价管理' },
    { id: 'assistant', title: 'AI 智能客服', route: '/assistant', group: 'user', icon: 'bot', href: 'pages/assistant.html', desc: '会话、工具轨迹、引用、流式回答与工单草稿' },
    { id: 'account-tickets', title: '我的工单', route: '/account/tickets', group: 'user', icon: 'ticket', href: 'pages/account-tickets.html', desc: '工单列表、对话线程与关闭工单' },
    { id: 'ticket-detail', title: '工单详情', route: '/account/tickets/:id', group: 'user', icon: 'message-square', href: 'pages/ticket-detail.html', desc: '单张工单对话与 AI 会话快照' },
    { id: 'admin', title: '经营概览', route: '/admin', group: 'admin', icon: 'layout', href: 'pages/admin.html', desc: '成交趋势、渠道占比、场景效果与榜单' },
    { id: 'admin-users', title: '用户管理', route: '/admin/users', group: 'admin', icon: 'users', href: 'pages/admin-users.html', desc: '筛选、详情抽屉与账号启停' },
    { id: 'admin-categories', title: '分类管理', route: '/admin/categories', group: 'admin', icon: 'grid', href: 'pages/admin-categories.html', desc: '分类树、图标选择与编辑表单' },
    { id: 'admin-products', title: '商品管理', route: '/admin/products', group: 'admin', icon: 'package', href: 'pages/admin-products.html', desc: '商品列表、编辑抽屉与上下架' },
    { id: 'admin-orders', title: '订单管理', route: '/admin/orders', group: 'admin', icon: 'receipt', href: 'pages/admin-orders.html', desc: '订单筛选、详情抽屉与发货操作' },
    { id: 'admin-reviews', title: '评价管理', route: '/admin/reviews', group: 'admin', icon: 'star', href: 'pages/admin-reviews.html', desc: '评价审核、展示 / 隐藏与回复' },
    { id: 'admin-recommend', title: '推荐运营', route: '/admin/recommend', group: 'admin', icon: 'target', href: 'pages/admin-recommend.html', desc: '场景权重、版本发布 / 回滚与离线评测' },
    { id: 'admin-ai-knowledge', title: '知识库管理', route: '/admin/ai/knowledge', group: 'admin', icon: 'book', href: 'pages/admin-ai-knowledge.html', desc: '文档、分块、版本与发布 / 回滚' },
    { id: 'admin-ai-tickets', title: 'AI 工单管理', route: '/admin/ai/tickets', group: 'admin', icon: 'headset', href: 'pages/admin-ai-tickets.html', desc: '工单列表、会话快照与客服回复' },
    { id: 'admin-ai-quality', title: 'AI 质量评测', route: '/admin/ai/quality', group: 'admin', icon: 'shield', href: 'pages/admin-ai-quality.html', desc: '指标、趋势、案例复核与引用核验' },
    { id: 'admin-jobs', title: '任务中心', route: '/admin/jobs', group: 'admin', icon: 'server', href: 'pages/admin-jobs.html', desc: '手动触发任务、运行状态与结果日志' },
    { id: '403', title: '403 无权限', route: '/403', group: 'state', icon: 'ban', href: 'pages/403.html', desc: '越权访问提示与返回入口' },
    { id: '404', title: '404 页面不存在', route: '/404', group: 'state', icon: 'compass', href: 'pages/404.html', desc: '页面走失提示与推荐入口' }
  ];

  window.UI = UI;
})();
