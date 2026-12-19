/* ============================================================
   页面模板 · 交易链路（购物车 / 结算 / 订单 / 订单详情）与状态页
   ============================================================ */
(function () {
  var UI = window.UI, M = window.MOCK, ico = window.icon;
  var esc = UI.esc;

  function discountOf(subtotal) { return subtotal >= 300 ? 20 : (subtotal >= 200 ? 10 : 0); }

  UI.cartSummary = function () {
    var cart = UI.state.cart;
    var valid = cart.filter(function (it) { var p = UI.product(it.id); return p && p.status === 'ON' && p.stock > 0; });
    var sel = valid.filter(function (it) { return it.sel; });
    var count = sel.reduce(function (s, it) { return s + it.qty; }, 0);
    var subtotal = sel.reduce(function (s, it) { return s + UI.product(it.id).price * it.qty; }, 0);
    var discount = discountOf(subtotal);
    return { valid: valid, sel: sel, count: count, subtotal: subtotal, discount: discount, total: Math.max(0, subtotal - discount) };
  };

  /* ============ 购物车 ============ */
  UI.define('cart', {
    type: 'user', title: '购物车', route: '/cart', nav: 'cart',
    notes: [
      { title: '布局与视觉', icon: 'layout', items: ['左侧为购物车清单面板，右侧 336px 为粘性订单摘要', '商品行由「勾选 → 图片 → 名称与标签 → 价格与数量」四列构成，信息层次清晰', '失效商品整行置灰并标注原因，与可结算商品形成明显区分'] },
      { title: '交互与状态', icon: 'zap', items: ['勾选、全选、数量步进、删除均实时重算小计、优惠与合计', '满 300 减 20、满 200 减 10 自动匹配并在摘要中展示', '点击「去结算」仅带入已勾选的有效商品进入结算页', '空购物车展示空状态，并引导去逛逛或询问 AI 客服'] },
      { title: '推荐联动', icon: 'wand', items: ['底部「经常一起买」来自 CART_COOCCUR 场景，展示推荐理由 Chip', '点击加号可直接将搭配商品加入购物车并更新角标与摘要', '默认预置 4 种商品（含 1 件失效商品）以便演示各类状态'] }
    ],
    render: function () {
      var cart = UI.state.cart;
      var sum = UI.cartSummary();
      var allChecked = sum.valid.length > 0 && sum.valid.every(function (it) { return it.sel; });

      var rows = cart.map(function (it) {
        var p = UI.product(it.id); if (!p) return '';
        var valid = p.status === 'ON' && p.stock > 0;
        var href = 'product-detail.html?id=' + p.id;
        var left = '<label class="check" style="justify-content:center"><input type="checkbox" data-act="cart-sel" data-id="' + p.id + '"' + (valid && it.sel ? ' checked' : '') + (valid ? '' : ' disabled') + ' aria-label="选择 ' + esc(p.name) + '"><span class="check__box">' + ico('check', 12) + '</span></label>';
        var mid = '<a class="cart-item__img" href="' + href + '"><img src="' + UI.img(p.img) + '" alt="' + esc(p.name) + '"></a>' +
          '<div class="cart-item__body"><a class="cart-item__name" href="' + href + '">' + esc(p.name) + '</a>' +
          '<div class="cart-item__sub">' + esc(p.brand) + ' · ' + esc(p.cat && UI.cat(p.cat).name) + ' / ' + esc(p.subcat) + ' · ' + esc(p.tags[0]) + '</div>' +
          '<div class="cart-item__tags">' + (valid ?
            (p.tags.slice(1, 3).map(function (t) { return '<span class="tag">' + esc(t) + '</span>'; }).join('') + (p.stock <= 20 ? '<span class="tag tag--rose">仅剩 ' + p.stock + ' 件</span>' : '')) :
            '<span class="tag tag--rose">' + ico('alert-circle', 12) + ' ' + (p.status !== 'ON' ? '商品已下架' : '商品暂时缺货') + '</span><span class="tag">不计入结算金额</span>') +
          '</div></div>';
        var side = valid ?
          '<div class="cart-item__side">' + UI.money(p.price * it.qty, 'cart-item__price') +
          '<div class="cart-item__ops"><div class="qty"><button data-act="cart-qty" data-id="' + p.id + '" data-d="-1"' + (it.qty <= 1 ? ' disabled' : '') + ' aria-label="减少数量">' + ico('minus', 14) + '</button>' +
          '<span>' + it.qty + '</span><button data-act="cart-qty" data-id="' + p.id + '" data-d="1"' + (it.qty >= p.stock ? ' disabled' : '') + ' aria-label="增加数量">' + ico('plus', 14) + '</button></div>' +
          '<button class="cart-item__del" data-act="cart-del" data-id="' + p.id + '">删除</button></div></div>' :
          '<div class="cart-item__side"><span class="muted fs-13">无法结算</span>' +
          '<div class="cart-item__ops"><button class="link-btn" data-act="cart-move-fav" data-id="' + p.id + '">' + ico('heart', 14) + '移入收藏</button>' +
          '<button class="cart-item__del" data-act="cart-del" data-id="' + p.id + '">删除</button></div></div>';
        return '<div class="cart-item' + (valid ? '' : ' is-invalid') + '" data-pid="' + p.id + '">' + left + mid + side + '</div>';
      }).join('');

      var panel = cart.length ? '<div class="cart-panel">' +
        '<div class="cart-panel__head"><label class="check"><input type="checkbox" data-act="cart-all"' + (allChecked ? ' checked' : '') + '><span class="check__box">' + ico('check', 12) + '</span>全选</label>' +
        '<span class="grow">已选 <b style="color:var(--brand-700)">' + sum.count + '</b> 件可结算商品</span><span>共 ' + cart.length + ' 种商品</span></div>' +
        rows + '</div>' :
        '<div class="cart-panel"><div class="empty"><div class="empty__art">' + ico('shopping-bag', 40) + '</div><h4>购物车还是空的</h4><p>去首页看看为你准备的推荐，或让 AI 购物助手根据预算帮你挑一件。</p>' +
        '<div class="row gap-2 mt-2"><a class="btn btn-primary btn-sm" href="home.html">' + ico('home', 15) + '去首页逛逛</a><a class="btn btn-outline btn-sm" href="assistant.html">' + ico('bot', 15) + '问 AI 客服</a></div></div></div>';

      var summary = '<aside class="cart-summary"><h3>订单摘要</h3>' +
        '<div class="summary-line"><span>已选商品</span><b>' + sum.count + ' 件</b></div>' +
        '<div class="summary-line"><span>商品合计</span><b>¥' + UI.moneyText(sum.subtotal) + '</b></div>' +
        '<div class="summary-line"><span>运费</span><b>' + (sum.subtotal === 0 ? '¥0.00' : (sum.subtotal >= 99 ? '<span class="c-green">包邮</span>' : '¥8.00')) + '</b></div>' +
        '<div class="summary-line"><span>优惠券' + (sum.discount ? '（' + (sum.discount === 20 ? '满 300 减 20' : '满 200 减 10') + '）' : '') + '</span><b class="' + (sum.discount ? 'c-rose' : '') + '">-' + UI.moneyText(sum.discount) + '</b></div>' +
        '<div class="summary-line summary-line--total"><span class="label-t">应付合计</span>' + UI.money(sum.total) + '</div>' +
        '<button class="btn btn-primary btn-lg btn-block" data-act="go-checkout"' + (sum.count ? '' : ' disabled') + '>' + ico('credit-card', 18) + '去结算（' + sum.count + '）</button>' +
        '<div class="cart-summary__tip">' + ico('shield', 13) + '支持 7 天无理由退货 · 演示环境模拟支付</div>' +
        '<div class="alert alert--brand mt-3" style="padding:10px 12px;font-size:12px">' + ico('info', 16) + '<div>再买 <b>¥' + Math.max(0, 300 - sum.subtotal).toFixed(2) + '</b> 可享满 300 减 20；当前优惠自动匹配，无需手动选券。</div></div>' +
        '</aside>';

      var recIds = ['p05', 'p09', 'p12', 'p10'];
      var recs = '<section class="mt-6" style="margin-top:26px"><div class="section-head" style="margin-bottom:14px"><div><h3 style="font-size:17px;display:flex;align-items:center;gap:8px">' + ico('shopping-bag', 18) + '经常一起买</h3><div class="sub" style="font-size:12.5px;color:var(--ink-500);margin-top:4px">来自 CART_RELATED 场景：根据购物车中的商品为你搭配</div></div>' +
        '<span class="pill-soft">' + ico('wand', 12) + ' 理由：经常一起买</span></div>' +
        '<div class="cr-grid">' + recIds.map(function (id) {
          var p = UI.product(id);
          return '<div class="cr-card"><a class="cr-card__img" href="product-detail.html?id=' + p.id + '"><img src="' + UI.img(p.img) + '" alt="' + esc(p.name) + '"></a>' +
            '<div class="cr-card__body"><a class="cr-card__name" href="product-detail.html?id=' + p.id + '">' + esc(p.name) + '</a>' + UI.money(p.price) + UI.reasonChip('CART_COOCCUR') + '</div>' +
            '<button class="p-card__add" data-act="add-cart" data-id="' + p.id + '" aria-label="将 ' + esc(p.name) + ' 加入购物车" title="加入购物车">' + ico('plus', 17) + '</button></div>';
        }).join('') + '</div></section>';

      var content = '<div class="page-title-row"><div><h1>购物车</h1><div class="sub">共 ' + cart.length + ' 种商品，其中 ' + sum.count + ' 件可结算；失效商品不会计入金额</div></div>' +
        '<a class="btn btn-outline btn-sm" href="products.html">' + ico('arrow-left', 15) + '继续逛逛</a></div>' +
        '<div class="cart-layout"><div>' + panel + '</div>' + summary + '</div>' + recs;

      return UI.userHeader('cart') + '<main class="page"><div class="container">' + content + '</div></main>' + UI.userFooter();
    }
  });

  /* ============ 确认订单 / 结算 ============ */
  function coState() {
    if (!UI.ui.checkout) UI.ui.checkout = { addr: 'a1', ship: 'standard', remark: '' };
    return UI.ui.checkout;
  }
  UI.coState = coState;

  UI.define('checkout', {
    type: 'user', title: '确认订单 / 结算', route: '/checkout', nav: 'checkout',
    notes: [
      { title: '布局与视觉', icon: 'layout', items: ['顶部步骤条展示「购物车 → 确认订单 → 支付 → 完成」四个阶段', '左侧分块卡片依次为收货地址、配送方式、商品清单与订单备注', '右侧粘性摘要固定展示金额明细与提交按钮，减少决策路径'] },
      { title: '交互与状态', icon: 'zap', items: ['点击地址卡片可切换收货地址；「新增地址」打开弹窗并可保存到地址列表', '切换标准配送 / 次日达会实时更新运费与应付合计', '提交订单后弹出模拟支付窗口，确认后创建订单、清空已结算商品并跳转订单页', '若无已勾选商品，展示空状态引导返回购物车'] },
      { title: '演示说明', icon: 'info', text: '支付流程完全在浏览器本地模拟：不会调用支付接口，也不会产生任何真实扣款。' }
    ],
    render: function () {
      var st = coState();
      var sum = UI.cartSummary();
      if (!sum.count) {
        return UI.userHeader('checkout') + '<main class="page"><div class="container page--narrow">' +
          UI.crumbs([{ label: '首页', href: 'home.html' }, { label: '购物车', href: 'cart.html' }, { label: '确认订单' }]) +
          '<div class="panel"><div class="empty"><div class="empty__art">' + ico('credit-card', 40) + '</div><h4>还没有可结算的商品</h4><p>请先回到购物车勾选要购买的商品，或去商品列表挑选。</p>' +
          '<div class="row gap-2 mt-2"><a class="btn btn-primary btn-sm" href="cart.html">' + ico('shopping-bag', 15) + '返回购物车</a><a class="btn btn-outline btn-sm" href="products.html">去挑商品</a></div></div></div></div></main>' + UI.userFooter();
      }
      var shipFee = st.ship === 'express' ? 8 : 0;
      var discount = discountOf(sum.subtotal);
      var total = Math.max(0, sum.subtotal + shipFee - discount);
      var addr = M.addresses.filter(function (a) { return a.id === st.addr; })[0] || M.addresses[0];

      var steps = '<div class="steps"><span class="step is-done"><span class="step__num">' + ico('check', 13) + '</span>购物车</span><span class="step__line"></span>' +
        '<span class="step is-active"><span class="step__num">2</span>确认订单</span><span class="step__line"></span>' +
        '<span class="step"><span class="step__num">3</span>模拟支付</span><span class="step__line"></span>' +
        '<span class="step"><span class="step__num">4</span>下单完成</span></div>';

      var addrHtml = '<div class="checkout-block"><div class="checkout-block__head"><h3><span class="n">1</span>收货地址</h3>' +
        '<button class="btn btn-outline btn-sm" data-act="addr-modal">' + ico('plus', 14) + '新增地址</button></div>' +
        '<div class="addr-grid">' + M.addresses.map(function (a) {
          var on = a.id === st.addr;
          return '<button class="addr-card' + (on ? ' is-active' : '') + '" data-act="co-addr" data-id="' + a.id + '">' +
            '<span class="addr-card__check">' + ico('check', 12) + '</span>' +
            '<div class="addr-card__top"><span class="addr-card__name">' + esc(a.name) + '</span><span class="addr-card__phone">' + esc(a.phone) + '</span>' +
            (a.isDefault ? '<span class="badge badge--brand badge--sm">默认</span>' : '') + (a.tag ? '<span class="tag">' + esc(a.tag) + '</span>' : '') + '</div>' +
            '<div class="addr-card__text">' + esc(a.region) + ' ' + esc(a.detail) + '</div></button>';
        }).join('') + '</div></div>';

      var shipHtml = '<div class="checkout-block"><div class="checkout-block__head"><h3><span class="n">2</span>配送方式</h3><span class="caption">预计 12-20 前送达 · 发货后短信通知</span></div>' +
        '<div class="addr-grid">' +
        '<button class="addr-card' + (st.ship === 'standard' ? ' is-active' : '') + '" data-act="co-ship" data-id="standard"><span class="addr-card__check">' + ico('check', 12) + '</span>' +
        '<div class="addr-card__top"><span class="addr-card__name" style="display:inline-flex;align-items:center;gap:6px">' + ico('truck', 16) + '标准配送</span><span class="badge badge--green badge--sm">免运费</span></div>' +
        '<div class="addr-card__text">顺丰 / 中通随机发货，支付后 24 小时内出库，预计 1–3 天送达</div></button>' +
        '<button class="addr-card' + (st.ship === 'express' ? ' is-active' : '') + '" data-act="co-ship" data-id="express"><span class="addr-card__check">' + ico('check', 12) + '</span>' +
        '<div class="addr-card__top"><span class="addr-card__name" style="display:inline-flex;align-items:center;gap:6px">' + ico('zap', 16) + '次日达</span><span class="badge badge--sky badge--sm">+ ¥8.00</span></div>' +
        '<div class="addr-card__text">当日 18:00 前支付，次日 18:00 前送达（部分偏远地区除外）</div></button>' +
        '</div></div>';

      var itemsHtml = '<div class="checkout-block"><div class="checkout-block__head"><h3><span class="n">3</span>商品清单</h3><span class="caption">共 ' + sum.count + ' 件</span></div>' +
        sum.sel.map(function (it) {
          var p = UI.product(it.id);
          return '<div class="checkout-item"><span class="checkout-item__img"><img src="' + UI.img(p.img) + '" alt="' + esc(p.name) + '"></span>' +
            '<div><div class="checkout-item__name">' + esc(p.name) + '</div><div class="checkout-item__meta">' + esc(p.brand) + ' · ' + esc(p.subcat) + ' · ' + esc(p.tags[0]) + ' · x' + it.qty + '</div></div>' +
            '<div class="checkout-item__price">¥' + UI.moneyText(p.price * it.qty) + '<span>单价 ¥' + UI.moneyText(p.price) + '</span></div></div>';
        }).join('') + '</div>';

      var remarkHtml = '<div class="checkout-block"><div class="checkout-block__head"><h3><span class="n">4</span>订单备注</h3><span class="caption">选填</span></div>' +
        '<textarea class="textarea" data-model="co-remark" maxlength="80" placeholder="如对配送时间、包装有特殊要求，可以写在这里（80 字以内）">' + esc(st.remark) + '</textarea></div>';

      var summary = '<aside class="cart-summary"><h3>金额明细</h3>' +
        '<div class="summary-line"><span>商品金额（' + sum.count + ' 件）</span><b>¥' + UI.moneyText(sum.subtotal) + '</b></div>' +
        '<div class="summary-line"><span>运费（' + (st.ship === 'express' ? '次日达' : '标准配送') + '）</span><b>' + (shipFee ? '¥' + shipFee.toFixed(2) : '<span class="c-green">免运费</span>') + '</b></div>' +
        '<div class="summary-line"><span>优惠券</span><b class="' + (discount ? 'c-rose' : '') + '">-' + UI.moneyText(discount) + '</b></div>' +
        '<div class="summary-line"><span>积分抵扣</span><b>不使用</b></div>' +
        '<div class="summary-line summary-line--total"><span class="label-t">应付合计</span>' + UI.money(total) + '</div>' +
        '<button class="btn btn-primary btn-lg btn-block" data-act="submit-order">' + ico('shield', 18) + '提交订单</button>' +
        '<div class="cart-summary__tip">' + ico('lock', 13) + '演示环境模拟支付，不会产生真实扣款</div>' +
        '<div class="pay-mock-box" style="margin-top:14px;text-align:left;padding:12px 14px">' +
        '<div class="mini-note">' + ico('truck', 14) + '配送至：' + esc(addr.region) + ' ' + esc(addr.detail) + '</div>' +
        '<div class="mini-note mt-2">' + ico('refresh', 14) + '签收后 7 天内支持无理由退货</div></div>' +
        '</aside>';

      var content = UI.crumbs([{ label: '首页', href: 'home.html' }, { label: '购物车', href: 'cart.html' }, { label: '确认订单' }]) +
        '<div class="page-title-row"><div><h1>确认订单</h1><div class="sub">请核对收货信息与商品清单，提交后进入模拟支付</div></div>' + steps + '</div>' +
        '<div class="checkout-layout"><div>' + addrHtml + shipHtml + itemsHtml + remarkHtml + '</div>' + summary + '</div>';

      return UI.userHeader('checkout') + '<main class="page"><div class="container">' + content + '</div></main>' + UI.userFooter();
    }
  });

  /* ============ 我的订单 ============ */
  var ORDER_TABS = [['ALL', '全部订单'], ['PENDING_PAYMENT', '待支付'], ['PAID', '待发货'], ['SHIPPED', '待收货'], ['COMPLETED', '已完成'], ['CANCELLED', '已取消']];

  function orderHint(o) {
    if (o.status === 'PENDING_PAYMENT') return ico('clock', 14) + '请在 30 分钟内完成支付，超时订单将自动取消';
    if (o.status === 'PAID') return ico('package', 14) + '仓库正在备货，预计 24 小时内发出';
    if (o.status === 'SHIPPED') return ico('truck', 14) + esc(o.ship ? o.ship.company + ' ' + o.ship.no : '已发货') + ' · 派送中';
    if (o.status === 'COMPLETED') return ico('check-circle', 14) + '订单已完成，感谢你的购买';
    return ico('x-circle', 14) + esc(o.cancelReason || '订单已取消');
  }

  UI.orderActions = function (o, sm) {
    var b = 'btn btn-' + (sm || 'sm');
    var a = [];
    if (o.status === 'PENDING_PAYMENT') {
      a.push('<button class="' + b + ' btn-outline" data-act="order-cancel" data-id="' + o.id + '">取消订单</button>');
      a.push('<button class="' + b + ' btn-primary" data-act="order-pay" data-id="' + o.id + '">' + ico('credit-card', 14) + '去支付</button>');
    } else if (o.status === 'PAID') {
      a.push('<a class="' + b + ' btn-outline" href="order-detail.html?id=' + o.id + '">查看详情</a>');
      a.push('<button class="' + b + ' btn-soft" data-act="order-remind" data-id="' + o.id + '">' + ico('bell', 14) + '提醒发货</button>');
      a.push('<button class="' + b + ' btn-ghost" data-act="order-cancel" data-id="' + o.id + '">申请取消</button>');
    } else if (o.status === 'SHIPPED') {
      a.push('<a class="' + b + ' btn-outline" href="order-detail.html?id=' + o.id + '">查看详情</a>');
      a.push('<button class="' + b + ' btn-outline" data-act="order-track" data-id="' + o.id + '">' + ico('truck', 14) + '查看物流</button>');
      a.push('<button class="' + b + ' btn-primary" data-act="order-confirm" data-id="' + o.id + '">' + ico('check', 14) + '确认收货</button>');
    } else if (o.status === 'COMPLETED') {
      a.push('<a class="' + b + ' btn-outline" href="order-detail.html?id=' + o.id + '">查看详情</a>');
      a.push('<button class="' + b + ' btn-outline" data-act="order-rebuy" data-id="' + o.id + '">' + ico('refresh', 14) + '再次购买</button>');
      if (o.id === 'o4' || o.id === 'o6') a.push('<a class="' + b + ' btn-soft" href="account-reviews.html">写评价</a>');
    } else {
      a.push('<button class="' + b + ' btn-outline" data-act="order-rebuy" data-id="' + o.id + '">' + ico('refresh', 14) + '再次购买</button>');
      a.push('<button class="' + b + ' btn-ghost" data-act="order-del" data-id="' + o.id + '">' + ico('trash', 14) + '删除订单</button>');
    }
    return a.join('');
  };

  UI.define('orders', {
    type: 'user', title: '我的订单', route: '/orders', nav: 'orders',
    notes: [
      { title: '布局与视觉', icon: 'layout', items: ['顶部为订单状态标签页（全部 / 待支付 / 待发货 / 待收货 / 已完成 / 已取消）并显示数量', '每张订单卡由「订单号与状态 → 商品缩略与金额 → 提示与操作」三段组成', '金额使用玫红价格色，状态使用语义徽标，避免仅靠颜色区分'] },
      { title: '交互与状态', icon: 'zap', items: ['待支付订单可发起模拟支付或取消；支付后状态变为待发货并写入进度', '待发货可提醒发货；待收货可查看物流、确认收货；已完成可再次购买或写评价', '取消 / 确认收货等操作会即时更新标签页计数与列表', '无订单时按状态展示对应空状态'] },
      { title: '演示说明', icon: 'info', text: '支付弹窗为纯前端模拟，点击「确认支付」后订单状态在本地更新，并通过浏览器存储在刷新后保留。' }
    ],
    render: function () {
      var st = UI.ui.orders || (UI.ui.orders = { tab: 'ALL' });
      var counts = { ALL: M.orders.length };
      ORDER_TABS.forEach(function (t) { if (t[0] !== 'ALL') counts[t[0]] = M.orders.filter(function (o) { return o.status === t[0]; }).length; });
      var list = M.orders.filter(function (o) { return st.tab === 'ALL' || o.status === st.tab; });

      var cards = list.map(function (o) {
        var first = UI.product(o.items[0].id);
        var n = o.items.reduce(function (s, it) { return s + it.qty; }, 0);
        var total = UI.orderAmount(o);
        return '<article class="order-card">' +
          '<div class="order-card__head"><span class="order-card__no">订单号 ' + o.no + '</span>' + UI.orderBadge(o.status) +
          '<span style="display:inline-flex;align-items:center;gap:5px">' + ico('package', 14) + '拾光自营</span>' +
          '<span class="order-card__time">下单时间 ' + o.createdAt + '</span></div>' +
          '<div class="order-card__body"><div class="order-card__items">' +
          '<a class="order-thumb" href="order-detail.html?id=' + o.id + '"><img src="' + UI.img(first.img) + '" alt="' + esc(first.name) + '"></a>' +
          '<div class="order-card__iteminfo"><div class="order-card__itemname">' + esc(first.name) + '</div>' +
          '<div class="order-card__itemsum">' + (o.items.length > 1 ? '等 ' + o.items.length + ' 种商品，' : '') + '共 ' + n + ' 件</div></div>' +
          (o.items.length > 1 ? '<div class="row" style="gap:6px">' + o.items.slice(1).map(function (it) {
            var p2 = UI.product(it.id);
            return '<span class="order-thumb" style="width:44px;height:42px"><img src="' + UI.img(p2.img) + '" alt="' + esc(p2.name) + '"></span>';
          }).join('') + '</div>' : '') +
          '</div><div class="order-card__amount">' + UI.money(total) + '<span>' + (o.items.length > 1 ? '含 ' + o.items.length + ' 种商品' : '实付金额') + '</span></div></div>' +
          '<div class="order-card__foot"><span class="order-card__hint">' + orderHint(o) + '</span>' +
          '<div class="order-card__actions">' + UI.orderActions(o) + '</div></div></article>';
      }).join('');

      var body = list.length ? cards :
        '<div class="panel"><div class="empty"><div class="empty__art">' + ico('receipt', 40) + '</div><h4>这里还没有订单</h4><p>' + (st.tab === 'PENDING_PAYMENT' ? '当前没有待支付的订单，可以看看其他状态的订单。' : '换个状态看看，或者去挑选几件心仪的好物。') + '</p>' +
        '<div class="row gap-2 mt-2"><a class="btn btn-primary btn-sm" href="products.html">去逛逛</a><button class="btn btn-outline btn-sm" data-act="orders-tab" data-tab="ALL">查看全部订单</button></div></div></div>';

      var content = '<div class="page-title-row"><div><h1>我的订单</h1><div class="sub">共 ' + M.orders.length + ' 笔订单 · 支持模拟支付、取消、确认收货与再次购买</div></div>' +
        '<div class="row gap-2 wrap"><span class="pill-soft">' + ico('shield', 12) + ' 所有操作均为本地 Mock</span></div></div>' +
        '<div class="order-tabs-row"><div class="tabs" style="flex:1;border-bottom:0">' + ORDER_TABS.map(function (t) {
          return '<button class="tab' + (st.tab === t[0] ? ' is-active' : '') + '" data-act="orders-tab" data-tab="' + t[0] + '">' + t[1] + '<span class="count">' + counts[t[0]] + '</span></button>';
        }).join('') + '</div></div>' + body;

      return UI.userHeader('orders') + '<main class="page"><div class="container">' + content + '</div></main>' + UI.userFooter();
    }
  });

  /* ============ 订单详情 ============ */
  var ORDER_HERO = {
    PENDING_PAYMENT: { cls: '', icon: 'clock', h: '订单待支付', p: '请在 30 分钟内完成支付，超时订单将自动取消' },
    PAID: { cls: ' status-hero--sky', icon: 'package', h: '订单已支付，仓库备货中', p: '预计 24 小时内发出，发货后会通过短信通知你' },
    SHIPPED: { cls: '', icon: 'truck', h: '包裹正在派送途中', p: '快递员今日派送，请保持电话畅通' },
    COMPLETED: { cls: '', icon: 'check-circle', h: '订单已完成', p: '感谢你的购买，期待你的评价与分享' },
    CANCELLED: { cls: ' status-hero--gray', icon: 'x-circle', h: '订单已取消', p: '订单已取消，释放库存，欢迎再次选购' }
  };

  UI.define('order-detail', {
    type: 'user', title: '订单详情', route: '/orders/:id', nav: 'order-detail',
    notes: [
      { title: '布局与视觉', icon: 'layout', items: ['顶部状态横幅根据订单状态切换图标、文案与柔和渐变底色', '左侧为商品清单、物流信息与收货信息；右侧为金额明细与订单进度时间线', '待支付订单在右侧突出展示模拟支付框，弱化次要信息'] },
      { title: '交互与状态', icon: 'zap', items: ['顶部操作按钮复用订单列表逻辑：去支付、取消、提醒发货、确认收货等', '订单进度时间线用青绿色圆点区分已完成与当前节点', '支付成功后状态横幅、时间线、金额与操作即时刷新', '支持通过 ?id=o3 等参数查看任意演示订单，默认展示 o1'] },
      { title: '演示说明', icon: 'info', text: '物流信息与时间线均为 Mock 演示数据；顶部状态与操作会根据本地订单状态实时变化。' }
    ],
    render: function () {
      var id = UI.param('id') || 'o1';
      var o = M.orders.filter(function (x) { return x.id === id; })[0] || M.orders[0];
      var hero = ORDER_HERO[o.status] || ORDER_HERO.PAID;
      var n = o.items.reduce(function (s, it) { return s + it.qty; }, 0);
      var goods = o.items.reduce(function (s, it) { return s + it.price * it.qty; }, 0);
      var total = UI.orderAmount(o);

      var heroHtml = '<div class="status-hero' + hero.cls + '"><div class="status-hero__left"><span class="status-hero__icon">' + ico(hero.icon, 26) + '</span>' +
        '<div><h2>' + hero.h + '</h2><p>' + hero.p + '</p>' +
        '<div class="row gap-2 mt-2 wrap"><span class="order-card__no" style="font-size:12.5px">订单号 ' + o.no + '</span>' + UI.orderBadge(o.status) +
        '<span class="caption">下单时间 ' + o.createdAt + '</span></div></div></div>' +
        '<div class="order-card__actions">' + UI.orderActions(o) + '</div></div>';

      var itemsHtml = '<div class="panel"><div class="panel__head"><h3>' + ico('package', 17) + '商品清单</h3><span class="caption">共 ' + n + ' 件</span></div>' +
        '<div class="panel__body" style="padding-top:6px;padding-bottom:8px">' + o.items.map(function (it) {
          var p = UI.product(it.id);
          return '<div class="order-item-row"><a class="order-item-row__img" href="product-detail.html?id=' + p.id + '"><img src="' + UI.img(p.img) + '" alt="' + esc(p.name) + '"></a>' +
            '<div class="order-item-row__info"><a class="order-item-row__name" href="product-detail.html?id=' + p.id + '">' + esc(p.name) + '</a>' +
            '<div class="order-item-row__sub">' + esc(p.brand) + ' · ' + esc(p.subcat) + ' · x' + it.qty + '</div>' +
            '<div class="row gap-2 mt-2">' + UI.reasonChip(p.reasons[0]) + '<span class="tag">' + esc(p.tags[0]) + '</span></div></div>' +
            '<div class="order-item-row__num">¥' + UI.moneyText(it.price * it.qty) + '<small>单价 ¥' + UI.moneyText(it.price) + '</small></div></div>';
        }).join('') + '</div></div>';

      var shipHtml = '';
      if (o.ship) {
        shipHtml = '<div class="panel mt-4"><div class="panel__head"><h3>' + ico('truck', 17) + '物流信息</h3>' +
          '<button class="link-btn" data-act="copy-text" data-text="' + o.ship.no + '">' + ico('copy', 14) + '复制单号</button></div>' +
          '<div class="panel__body"><dl class="kv" style="margin:0 0 12px">' +
          '<dt>承运公司</dt><dd>' + esc(o.ship.company) + '</dd><dt>运单号</dt><dd class="num">' + esc(o.ship.no) + '</dd></dl>' +
          '<div class="timeline">' + o.ship.info.split('；').map(function (line, i) {
            return '<div class="timeline__item ' + (i === o.ship.info.split('；').length - 1 ? 'is-active' : 'is-done') + '"><span class="timeline__dot"></span>' +
              '<div class="timeline__title" style="font-weight:500;font-size:13px">' + esc(line.split(' ').slice(1).join(' ')) + '</div><div class="timeline__time">' + esc(line.split(' ')[0]) + '</div></div>';
          }).reverse().join('') + '</div></div></div>';
      }
      var addr = o.address;
      var addrHtml = '<div class="panel mt-4"><div class="panel__head"><h3>' + ico('map-pin', 17) + '收货信息</h3></div>' +
        '<div class="panel__body"><div class="addr-snapshot"><b>' + ico('user', 15) + esc(addr.name) + ' <span class="num" style="font-weight:500;color:var(--ink-500);font-size:12.5px">' + esc(addr.phone) + '</span></b>' +
        esc(addr.region) + ' ' + esc(addr.detail) + '</div>' +
        (o.remark ? '<div class="mini-note mt-3">' + ico('message-square', 14) + '备注：' + esc(o.remark) + '</div>' : '') + '</div></div>';

      var amountHtml = '<div class="panel"><div class="panel__head"><h3>' + ico('receipt', 17) + '金额明细</h3></div><div class="panel__body">' +
        '<div class="summary-line"><span>商品合计</span><b>¥' + UI.moneyText(goods) + '</b></div>' +
        '<div class="summary-line"><span>运费</span><b>' + (o.freight ? '¥' + UI.moneyText(o.freight) : '<span class="c-green">免运费</span>') + '</b></div>' +
        '<div class="summary-line"><span>优惠' + (o.discount ? '（满减 / 券）' : '') + '</span><b class="' + (o.discount ? 'c-rose' : '') + '">-' + UI.moneyText(o.discount || 0) + '</b></div>' +
        '<div class="summary-line summary-line--total"><span class="label-t">' + (o.status === 'PENDING_PAYMENT' ? '应付金额' : (o.status === 'CANCELLED' ? '订单金额' : '实付金额')) + '</span>' + UI.money(total) + '</div>' +
        (o.payMethod ? '<div class="mini-note mt-3">' + ico('credit-card', 14) + '支付方式：' + esc(o.payMethod) + (o.paidAt ? ' · ' + o.paidAt : '') + '</div>' : '') +
        '</div></div>';

      var payBox = o.status === 'PENDING_PAYMENT' ? '<div class="panel"><div class="panel__body"><div class="pay-mock-box">' +
        '<div class="caption">' + ico('clock', 13) + ' 剩余支付时间 28:42</div><div class="amount">¥' + UI.moneyText(total) + '</div>' +
        '<p class="mb-3">演示环境为模拟支付，不会产生真实扣款</p>' +
        '<button class="btn btn-primary btn-lg btn-block" data-act="order-pay" data-id="' + o.id + '">' + ico('credit-card', 18) + '立即支付</button></div></div></div>' : '';

      var steps = o.timeline.map(function (t) {
        return '<div class="timeline__item ' + (t.state === 'active' ? 'is-active' : (t.state === 'done' ? 'is-done' : '')) + '"><span class="timeline__dot"></span>' +
          '<div class="timeline__title">' + esc(t.title) + '</div><div class="timeline__time">' + esc(t.time) + '</div><div class="timeline__desc">' + esc(t.desc) + '</div></div>';
      }).join('');
      var timelineHtml = '<div class="timeline-card"><div class="card-title-row"><h3 style="font-size:15.5px;display:flex;align-items:center;gap:7px">' + ico('activity', 17) + '订单进度</h3><span class="sub">更新于 ' + o.createdAt.slice(0, 10) + '</span></div>' +
        '<div class="timeline">' + steps + '</div></div>';

      var content = UI.crumbs([{ label: '首页', href: 'home.html' }, { label: '我的订单', href: 'orders.html' }, { label: '订单详情' }]) + heroHtml +
        '<div class="detail-grid"><div>' + itemsHtml + shipHtml + addrHtml + '</div>' +
        '<div class="detail-grid__side">' + payBox + amountHtml + timelineHtml + '</div></div>';

      return UI.userHeader('order-detail') + '<main class="page"><div class="container">' + content + '</div></main>' + UI.userFooter();
    }
  });

  /* ============ 403 ============ */
  UI.define('403', {
    type: 'state', title: '403 无权限', route: '/403', nav: '',
    notes: [
      { title: '页面用途', icon: 'shield', items: ['普通用户访问管理端路由（如 /admin）时展示', '明确说明当前账号角色与所需角色，避免用户误以为是系统错误', '提供返回首页、切换管理员演示账号与去个人中心三个出口'] },
      { title: '视觉语言', icon: 'layout', items: ['大号 403 数字使用青绿到天空蓝渐变文字，与品牌主色一致', '下方以浅色信息条说明权限矩阵，不使用警告红大色块', '保留完整的用户端头部与底部，降低迷失感'] },
      { title: 'Mock 交互', icon: 'info', text: '「切换管理员账号」直接跳转登录页并提示选择管理员快捷登录，便于演示角色切换。' }
    ],
    render: function () {
      var content = '<div class="state-page">' +
        '<div class="state-page__code">403</div><h2>没有访问权限</h2>' +
        '<p>当前登录账号为普通用户「' + M.user.name + '」，无权访问管理后台页面。如需查看管理端设计稿，请切换到管理员演示账号。</p>' +
        '<div class="row gap-2 wrap" style="justify-content:center"><a class="btn btn-primary" href="home.html">' + ico('home', 17) + '返回首页</a>' +
        '<a class="btn btn-outline" href="login.html">' + ico('shield', 17) + '切换管理员账号</a>' +
        '<a class="btn btn-ghost" href="account-profile.html">' + ico('user', 17) + '去个人中心</a></div></div>' +
        '<div class="card card-pad" style="max-width:640px;margin:0 auto"><div class="card-title-row"><h3 style="display:flex;align-items:center;gap:7px">' + ico('key', 17) + '角色权限说明</h3><span class="badge badge--brand">Mock 演示</span></div>' +
        '<div class="table-scroll"><table class="table"><thead><tr><th>角色</th><th>可访问范围</th><th>当前账号</th></tr></thead><tbody>' +
        '<tr><td><span class="badge badge--brand">USER</span></td><td>首页、商品、购物车、订单、个人中心、AI 智能客服与工单</td><td class="c-green fw-600">' + ico('check', 14) + ' 林小满</td></tr>' +
        '<tr><td><span class="badge badge--sky">ADMIN</span></td><td>管理后台全部页面（/admin/**）及普通用户全部权限</td><td class="muted">管理员 · admin</td></tr>' +
        '</tbody></table></div></div>';
      return UI.userHeader('') + '<main class="page"><div class="container page--narrow">' + content + '</div></main>' + UI.userFooter();
    }
  });

  /* ============ 404 ============ */
  UI.define('404', {
    type: 'state', title: '404 页面不存在', route: '/404', nav: '',
    notes: [
      { title: '页面用途', icon: 'compass', items: ['访问不存在的路由或商品 / 订单链接时展示', '提供返回首页、逛逛全部商品与询问 AI 客服三个出口', '下方展示 4 件热门推荐，把错误页转化为新的发现入口'] },
      { title: '视觉语言', icon: 'layout', items: ['沿用与 403 一致的大号渐变数字与居中排版', '推荐区复用标准商品卡片，保持体验连续', '整体采用浅色画布与充足留白'] },
      { title: 'Mock 交互', icon: 'zap', items: ['热门商品卡片支持收藏与加入购物车', '推荐理由全部来自 HOT_GLOBAL / HOT_CATEGORY'] }
    ],
    render: function () {
      var hot = ['p01', 'p12', 'p07', 'p11'];
      var content = '<div class="state-page" style="padding-bottom:34px">' +
        '<div class="state-page__code">404</div><h2>页面走丢了</h2>' +
        '<p>你访问的页面可能已被移除、链接有误，或者商品已下架。别担心，下面这些热门好物也许正合你意。</p>' +
        '<div class="row gap-2 wrap" style="justify-content:center"><a class="btn btn-primary" href="home.html">' + ico('home', 17) + '返回首页</a>' +
        '<a class="btn btn-outline" href="products.html">' + ico('grid', 17) + '逛逛全部商品</a>' +
        '<a class="btn btn-ghost" href="assistant.html">' + ico('bot', 17) + '问问 AI 客服</a></div></div>' +
        '<div class="section-head"><div><h2 style="font-size:20px;display:flex;align-items:center;gap:8px">' + ico('flame', 19) + '大家都在买</h2><div class="sub">来自 HOT_GLOBAL 全站热销场景</div></div>' +
        '<a class="link-btn" href="products.html">查看全部' + ico('arrow-right', 15) + '</a></div>' +
        '<div class="p-grid">' + hot.map(function (id) { return UI.productCard(id, { reason: 'HOT_GLOBAL' }); }).join('') + '</div>';
      return UI.userHeader('') + '<main class="page"><div class="container">' + content + '</div></main>' + UI.userFooter();
    }
  });
})();
