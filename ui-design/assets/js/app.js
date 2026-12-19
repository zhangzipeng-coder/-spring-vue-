/* ============================================================
   拾光优选 · Mock 交互层
   通过 data-act / data-form / data-model 事件委托驱动所有页面
   ============================================================ */
(function () {
  var UI = window.UI, M = window.MOCK, ico = window.icon;
  var A = {};
  var esc = UI.esc;

  /* ---------- 通用辅助 ---------- */
  function $(sel, root) { return (root || document).querySelector(sel); }
  function $$(sel, root) { return Array.prototype.slice.call((root || document).querySelectorAll(sel)); }
  function val(id) { var el = document.getElementById(id); return el ? el.value.trim() : ''; }
  function hhmm() {
    var d = new Date(), p = function (n) { return (n < 10 ? '0' : '') + n; };
    return p(d.getHours()) + ':' + p(d.getMinutes());
  }
  function stripHtml(html) {
    var d = document.createElement('div'); d.innerHTML = html || '';
    return (d.textContent || '').replace(/\s+/g, ' ').trim();
  }
  UI.copyText = function (text, okMsg) {
    function done() { UI.toast(okMsg || '已复制', 'success'); }
    function fallback() {
      try {
        var ta = document.createElement('textarea'); ta.value = text;
        ta.style.position = 'fixed'; ta.style.opacity = '0'; document.body.appendChild(ta);
        ta.select(); document.execCommand('copy'); ta.remove(); done();
      } catch (e) { UI.toast('复制失败，请手动复制', 'danger'); }
    }
    if (navigator.clipboard && navigator.clipboard.writeText) navigator.clipboard.writeText(text).then(done, fallback);
    else fallback();
  };
  function closeMenus() { $$('.menu-pop').forEach(function (m) { m.hidden = true; }); }
  function go(url, delay) { setTimeout(function () { location.href = url; }, delay || 350); }
  function setErr(form, name, msg) {
    var e = $('[data-err="' + name + '"]', form);
    if (e) { e.hidden = !msg; e.innerHTML = msg ? ico('alert-circle', 13) + ' ' + esc(msg) : ''; }
    var input = form.querySelector('[name="' + name + '"]');
    if (input) {
      input.classList.toggle('is-error', !!msg);
      var wrap = input.closest('.field');
      if (wrap) wrap.querySelectorAll('.input, .textarea, .select').forEach(function (el) { el.classList.toggle('is-error', !!msg); });
    }
  }
  function clearErrs(form) { form.querySelectorAll('.field-error').forEach(function (e) { e.hidden = true; e.textContent = ''; }); form.querySelectorAll('.is-error').forEach(function (e) { e.classList.remove('is-error'); }); }
  function confirmModal(title, text, okLabel, act, id, danger) {
    UI.modal({
      title: title, size: 'sm',
      body: '<p style="font-size:13.5px;color:var(--ink-600);line-height:1.75">' + text + '</p>',
      foot: '<button class="btn btn-ghost" data-close>再想想</button><button class="btn ' + (danger ? 'btn-danger' : 'btn-primary') + '" data-act="' + act + '" data-id="' + (id || '') + '">' + okLabel + '</button>'
    });
  }

  /* ============================================================
     通用操作
     ============================================================ */
  A['toast'] = function (el) { UI.toast(el.getAttribute('data-msg') || '操作成功', el.getAttribute('data-type') || 'success'); };
  A['copy-text'] = function (el) { UI.copyText(el.getAttribute('data-text') || '', '已复制：' + (el.getAttribute('data-text') || '')); };

  A['toggle-menu'] = function (el) {
    var id = el.getAttribute('data-menu');
    var menu = document.getElementById(id);
    var willOpen = menu && menu.hidden;
    closeMenus();
    if (menu) menu.hidden = !willOpen;
  };

  /* 收藏 */
  A['fav'] = function (el) {
    var id = el.getAttribute('data-id');
    var on = UI.state.toggleFav(id);
    if (UI.current && UI.current.id === 'account-favorites') {
      UI.rerender();
    } else {
      $$('[data-act="fav"][data-id="' + id + '"]').forEach(function (b) {
        if (b.classList.contains('p-card__fav')) b.classList.toggle('is-on', on);
        if (b.classList.contains('pd-fav-btn')) b.classList.toggle('is-on', on);
      });
    }
    UI.toast(on ? '已加入收藏' : '已取消收藏', on ? 'success' : 'info');
  };

  /* 加入购物车 */
  A['add-cart'] = function (el) {
    var id = el.getAttribute('data-id');
    var p = UI.product(id);
    if (!p || p.status !== 'ON' || p.stock <= 0) { UI.toast('该商品暂时缺货', 'warn'); return; }
    UI.state.cartAdd(id, 1);
    UI.refreshCartBadge();
    UI.toast('已加入购物车：' + p.name, 'success');
  };

  /* 不感兴趣 */
  A['dismiss'] = function (el) {
    var id = el.getAttribute('data-id');
    if (UI.current && UI.current.id === 'product-detail') {
      UI.ui.pdDismissed = UI.ui.pdDismissed || {};
      UI.ui.pdDismissed[id] = true;
    } else if (UI.ui.home) {
      UI.ui.home.dismissed[UI.ui.home.tab + ':' + id] = true;
    }
    UI.rerender();
    UI.toast('已减少此类推荐，将为你探索更多新品', 'info');
  };

  A['like-review'] = function () { UI.toast('感谢你的反馈', 'success'); };
  A['reply-review'] = function () { UI.toast('演示环境：回复功能已模拟', 'info'); };
  A['share'] = function (el) {
    var p = UI.product(el.getAttribute('data-id'));
    UI.copyText('拾光优选 · ' + (p ? p.name : '') + '（Mock 演示链接）', '分享链接已复制（Mock）');
  };
  A['notify-restock'] = function () { UI.toast('已登记到货提醒，到货后会第一时间通知你', 'success'); };

  /* ============================================================
     登录 / 注册
     ============================================================ */
  A['toggle-pwd'] = function (el) {
    var input = document.getElementById(el.getAttribute('data-target')); if (!input) return;
    var show = input.type === 'password';
    input.type = show ? 'text' : 'password';
    el.innerHTML = ico(show ? 'eye-off' : 'eye', 17);
    el.setAttribute('aria-label', show ? '隐藏密码' : '显示密码');
  };
  A['forgot-pwd'] = function () { UI.toast('演示环境：请使用下方快捷登录，或输入任意密码直接登录', 'info'); };
  A['quick-login'] = function (el) {
    var role = el.getAttribute('data-role');
    if (role === 'admin') { UI.toast('已以管理员「admin」身份登录', 'success'); go('admin.html', 500); }
    else { UI.toast('已以普通用户「林小满」身份登录', 'success'); go('home.html', 500); }
  };
  A['send-code'] = function (el) {
    var form = el.closest('form'); var phone = (form.querySelector('[name="phone"]').value || '').trim();
    if (!/^1\d{10}$/.test(phone)) { setErr(form, 'phone', '请输入正确的 11 位手机号'); UI.toast('请先填写正确的手机号', 'warn'); return; }
    setErr(form, 'phone', '');
    UI.toast('验证码已发送（演示：任意 4–6 位数字均可）', 'success');
    var n = 60; el.disabled = true; el.classList.add('is-disabled');
    el.textContent = n + 's 后重发';
    if (UI.ui._codeTimer) clearInterval(UI.ui._codeTimer);
    UI.ui._codeTimer = setInterval(function () {
      n--;
      if (n <= 0) { clearInterval(UI.ui._codeTimer); el.disabled = false; el.classList.remove('is-disabled'); el.textContent = '重新获取'; }
      else el.textContent = n + 's 后重发';
    }, 1000);
  };
  A['show-terms'] = function () {
    UI.modal({
      title: '用户服务协议与隐私政策（摘要）', size: 'lg',
      body: '<div style="font-size:13px;color:var(--ink-600);line-height:1.9"><p><b style="color:var(--ink-800)">一、演示说明：</b>本页面为 UI 设计稿，注册、登录与所有数据均为本地 Mock 演示，不会向任何服务器提交真实个人信息。</p><p class="mt-2"><b style="color:var(--ink-800)">二、信息使用：</b>在真实系统中，手机号仅用于账号登录、订单通知与售后联系；偏好设置仅用于生成可解释的个性化推荐。</p><p class="mt-2"><b style="color:var(--ink-800)">三、推荐可解释：</b>平台会在每条推荐旁展示推荐理由，你可以在「个人资料与偏好」中随时修改偏好或关闭个性化推荐。</p></div>',
      foot: '<button class="btn btn-primary" data-close>我知道了</button>'
    });
  };

  /* ============================================================
     首页 / 商品列表 / 详情
     ============================================================ */
  A['home-tab'] = function (el) { UI.ui.home.tab = el.getAttribute('data-tab'); UI.rerender(); };
  A['home-refresh'] = function () { UI.ui.home.offset = (UI.ui.home.offset + 2) % 6; UI.rerender(); UI.toast('已为你换一批推荐', 'info'); };

  function ps() { return UI.productsState(); }
  A['filter-cat'] = function (el) { var s = ps(); s.cat = el.getAttribute('data-id'); s.sub = ''; s.page = 1; UI.rerender(); };
  A['filter-sub'] = function (el) { var s = ps(); var id = el.getAttribute('data-id'); s.sub = s.sub === id ? '' : id; s.page = 1; UI.rerender(); };
  A['apply-price'] = function () {
    var s = ps(); var minEl = $('[data-filter="min"]'), maxEl = $('[data-filter="max"]');
    var mn = minEl ? minEl.value.trim() : '', mx = maxEl ? maxEl.value.trim() : '';
    if (mn !== '' && mx !== '' && Number(mn) > Number(mx)) { UI.toast('最低价不能高于最高价', 'warn'); return; }
    s.min = mn; s.max = mx; s.priceDraft = { min: mn, max: mx }; s.page = 1; UI.rerender();
  };
  A['quick-price'] = function (el) {
    var s = ps(); s.min = el.getAttribute('data-min'); s.max = el.getAttribute('data-max');
    s.priceDraft = { min: s.min, max: s.max }; s.page = 1; UI.rerender();
  };
  A['filter-rating'] = function (el) { var s = ps(); s.rating = Number(el.getAttribute('data-val')); s.page = 1; UI.rerender(); };
  A['filter-stock'] = function (el) { var s = ps(); s.inStock = !!el.checked; s.page = 1; UI.rerender(); };
  A['sort'] = function (el) { var s = ps(); s.sort = el.getAttribute('data-sort'); s.page = 1; UI.rerender(); };
  A['clear-filter'] = function (el) {
    var s = ps(), k = el.getAttribute('data-key');
    if (k === 'q') s.q = '';
    if (k === 'cat') { s.cat = ''; s.sub = ''; }
    if (k === 'price') { s.min = ''; s.max = ''; s.priceDraft = { min: '', max: '' }; }
    if (k === 'rating') s.rating = 0;
    if (k === 'stock') s.inStock = false;
    s.page = 1; UI.rerender();
  };
  A['clear-all'] = function () {
    var s = ps(); s.cat = ''; s.sub = ''; s.q = ''; s.min = ''; s.max = ''; s.rating = 0; s.inStock = false; s.sort = 'default'; s.page = 1;
    s.priceDraft = { min: '', max: '' }; UI.rerender();
  };
  A['page'] = function (el) { var s = ps(); s.page = Number(el.getAttribute('data-page')); UI.rerender(); };

  function pd() { return UI.pdState(UI.param('id') || 'p01'); }
  A['pd-thumb'] = function (el) { pd().img = Number(el.getAttribute('data-idx')); UI.rerender(); };
  A['pd-more-img'] = function () { UI.toast('当前设计稿展示 4 张本地矢量示意图', 'info'); };
  A['pd-qty'] = function (el) {
    var st = pd(); var p = UI.product(st.id) || UI.product('p01');
    st.qty = Math.max(1, Math.min(Math.max(1, p.stock), st.qty + Number(el.getAttribute('data-d')))); UI.rerender();
  };
  A['pd-add'] = function () {
    var st = pd(); var p = UI.product(st.id) || UI.product('p01');
    if (!UI.state.cartAdd(p.id, st.qty)) { UI.toast('该商品暂时缺货', 'warn'); return; }
    UI.refreshCartBadge(); UI.toast('已加入购物车 ×' + st.qty, 'success');
  };
  A['pd-buy'] = function () {
    var st = pd(); var p = UI.product(st.id) || UI.product('p01');
    if (p.status !== 'ON' || p.stock <= 0) { UI.toast('该商品暂时缺货', 'warn'); return; }
    var cart = UI.state.cart;
    cart.forEach(function (it) { it.sel = false; });
    var it = cart.filter(function (x) { return x.id === p.id; })[0];
    if (it) { it.qty = st.qty; it.sel = true; } else cart.push({ id: p.id, qty: st.qty, sel: true });
    UI.state.saveCart(); go('checkout.html', 120);
  };
  A['pd-refresh-strip'] = function () { var st = pd(); st.strip = (st.strip || 0) + 1; UI.ui.pdDismissed = {}; UI.rerender(); UI.toast('已换一批搭配推荐', 'info'); };

  /* ============================================================
     购物车 / 结算 / 订单
     ============================================================ */
  A['cart-sel'] = function (el) { if (el.checked !== undefined) { var it = UI.state.cart.filter(function (x) { return x.id === el.getAttribute('data-id'); })[0]; if (it) { it.sel = !!el.checked; UI.state.saveCart(); } UI.rerender(); } };
  A['cart-all'] = function (el) { UI.state.cartSetAll(!!el.checked); UI.rerender(); };
  A['cart-qty'] = function (el) { UI.state.cartQty(el.getAttribute('data-id'), Number(el.getAttribute('data-d'))); UI.rerender(); };
  A['cart-del'] = function (el) { UI.state.cartRemove(el.getAttribute('data-id')); UI.rerender(); UI.toast('已从购物车移除', 'info'); };
  A['cart-move-fav'] = function (el) {
    var id = el.getAttribute('data-id');
    if (!UI.state.isFav(id)) UI.state.toggleFav(id);
    UI.state.cartRemove(id); UI.rerender(); UI.toast('已移入收藏', 'success');
  };
  A['go-checkout'] = function () { var sum = UI.cartSummary(); if (!sum.count) { UI.toast('请先勾选要结算的商品', 'warn'); return; } go('checkout.html', 120); };

  A['co-addr'] = function (el) { UI.coState().addr = el.getAttribute('data-id'); UI.rerender(); };
  A['co-ship'] = function (el) { UI.coState().ship = el.getAttribute('data-id'); UI.rerender(); };

  A['submit-order'] = function () {
    var st = UI.coState(), sum = UI.cartSummary(); if (!sum.count) { UI.toast('没有可结算的商品', 'warn'); return; }
    var shipFee = st.ship === 'express' ? 8 : 0;
    var discount = sum.subtotal >= 300 ? 20 : (sum.subtotal >= 200 ? 10 : 0);
    var total = Math.max(0, sum.subtotal + shipFee - discount);
    var methods = [['微信支付', 'wallet', '推荐 · 零钱 / 银行卡'], ['支付宝', 'credit-card', '花呗 / 余额'], ['银行卡', 'credit-card', '支持储蓄卡与信用卡']];
    var body = '<div class="pay-mock-box mb-4"><div class="caption">应付金额</div><div class="amount">¥' + UI.moneyText(total) + '</div><p>拾光优选 · 模拟收银台（不会产生真实扣款）</p></div>' +
      '<div class="field"><span class="label">选择支付方式</span><div class="addr-grid" data-pay-methods>' + methods.map(function (m, i) {
        return '<button type="button" class="addr-card' + (i === 0 ? ' is-active' : '') + '" data-pay="' + m[0] + '"><span class="addr-card__check">' + ico('check', 12) + '</span><div class="addr-card__top"><span class="addr-card__name" style="display:inline-flex;align-items:center;gap:6px">' + ico(m[1], 16) + m[0] + '</span></div><div class="addr-card__text">' + m[2] + '</div></button>';
      }).join('') + '</div></div><div class="mini-note mt-3">' + ico('shield', 14) + '演示环境：支付结果仅保存在当前浏览器中</div>';
    UI.modal({
      title: '模拟支付', sub: '订单商品共 ' + sum.count + ' 件，请确认支付金额', body: body,
      foot: '<button class="btn btn-ghost" data-close>取消</button><button class="btn btn-primary btn-lg" data-act="co-pay" data-total="' + total + '">' + ico('lock', 17) + '确认支付 ¥' + UI.moneyText(total) + '</button>'
    });
  };
  A['co-pay'] = function (el) {
    var btns = $$('[data-pay-methods] .addr-card'); var method = '微信支付';
    btns.forEach(function (b) { if (b.classList.contains('is-active')) method = b.getAttribute('data-pay'); });
    var total = Number(el.getAttribute('data-total'));
    el.disabled = true; el.classList.add('is-disabled'); el.innerHTML = ico('loader', 17, 'spin') + '支付处理中…';
    setTimeout(function () {
      var st = UI.coState(), sum = UI.cartSummary();
      var addr = M.addresses.filter(function (a) { return a.id === st.addr; })[0] || M.addresses[0];
      var now = UI.nowText();
      var no = 'SO' + now.slice(0, 10).replace(/-/g, '') + String(Math.floor(1000 + Math.random() * 9000));
      var order = {
        id: 'o' + Date.now(), no: no, status: 'PAID', createdAt: now, payMethod: method + '（模拟）',
        items: sum.sel.map(function (it) { return { id: it.id, qty: it.qty, price: UI.product(it.id).price }; }),
        freight: st.ship === 'express' ? 8 : 0, discount: sum.discount,
        address: { name: addr.name, phone: addr.phone, region: addr.region, detail: addr.detail },
        remark: st.remark || '', ship: null, paidAt: now, total: total,
        timeline: [
          { title: '提交订单', time: now, desc: '订单已创建', state: 'done' },
          { title: '支付成功', time: now, desc: method + ' ¥' + UI.moneyText(total), state: 'done' },
          { title: '仓库备货中', time: now, desc: '预计 24 小时内发出', state: 'active' },
          { title: '商品出库', time: '—', desc: '等待发货', state: '' },
          { title: '确认收货', time: '—', desc: '等待签收', state: '' }
        ]
      };
      M.orders.unshift(order); UI.state.saveOrders();
      UI.state.cartClearSelected();
      st.remark = '';
      UI.closeOverlays(); UI.rerender();
      UI.modal({
        title: '支付成功', sub: '订单已进入待发货状态', size: 'sm',
        body: '<div class="state-page" style="padding:14px 6px 6px"><div class="empty__art" style="background:var(--green-50);color:var(--green-600)">' + ico('check-circle', 42) + '</div>' +
          '<h2 style="font-size:19px;margin-top:10px">支付成功 ¥' + UI.moneyText(total) + '</h2>' +
          '<p>订单号 <b class="num" style="color:var(--ink-800)">' + no + '</b><br>我们已收到你的付款，仓库将在 24 小时内为你发货。</p></div>',
        foot: '<a class="btn btn-outline btn-sm" href="home.html">继续逛逛</a><a class="btn btn-primary btn-sm" href="orders.html">' + ico('receipt', 15) + '查看订单</a>'
      });
      UI.toast('支付成功，订单已创建', 'success');
    }, 650);
  };

  A['orders-tab'] = function (el) { UI.ui.orders = UI.ui.orders || { tab: 'ALL' }; UI.ui.orders.tab = el.getAttribute('data-tab'); UI.rerender(); };

  UI.openOrderPay = function (id) {
    var o = M.orders.filter(function (x) { return x.id === id; })[0]; if (!o) return;
    var amount = o.total != null ? o.total : UI.orderAmount(o);
    var body = '<div class="pay-mock-box mb-4"><div class="caption">订单 ' + o.no + '</div><div class="amount">¥' + UI.moneyText(amount) + '</div><p>拾光优选 · 模拟收银台（不会产生真实扣款）</p></div>' +
      '<div class="field"><span class="label">支付方式</span><div class="addr-grid" data-pay-methods>' +
      [['微信支付', 'wallet'], ['支付宝', 'credit-card']].map(function (m, i) {
        return '<button type="button" class="addr-card' + (i === 0 ? ' is-active' : '') + '" data-pay="' + m[0] + '"><span class="addr-card__check">' + ico('check', 12) + '</span><div class="addr-card__top"><span class="addr-card__name" style="display:inline-flex;align-items:center;gap:6px">' + ico(m[1], 16) + m[0] + '</span></div><div class="addr-card__text">演示环境模拟支付</div></button>';
      }).join('') + '</div></div>';
    UI.modal({
      title: '支付订单', sub: '请在 30 分钟内完成支付', body: body,
      foot: '<button class="btn btn-ghost" data-close>取消</button><button class="btn btn-primary btn-lg" data-act="order-pay-confirm" data-id="' + o.id + '">' + ico('lock', 17) + '确认支付 ¥' + UI.moneyText(amount) + '</button>'
    });
  };
  A['order-pay'] = function (el) { closeMenus(); UI.openOrderPay(el.getAttribute('data-id')); };
  A['order-pay-confirm'] = function (el) {
    var id = el.getAttribute('data-id');
    var o = M.orders.filter(function (x) { return x.id === id; })[0]; if (!o) return;
    var method = '微信支付';
    $$('[data-pay-methods] .addr-card').forEach(function (b) { if (b.classList.contains('is-active')) method = b.getAttribute('data-pay'); });
    var now = UI.nowText();
    var amount = o.total != null ? o.total : UI.orderAmount(o);
    o.status = 'PAID'; o.payMethod = method + '（模拟）'; o.paidAt = now;
    o.timeline = [
      { title: '提交订单', time: o.createdAt, desc: '订单已创建', state: 'done' },
      { title: '支付成功', time: now, desc: method + ' ¥' + UI.moneyText(amount), state: 'done' },
      { title: '仓库备货中', time: now, desc: '预计 24 小时内发出', state: 'active' },
      { title: '商品出库', time: '—', desc: '等待发货', state: '' },
      { title: '确认收货', time: '—', desc: '等待签收', state: '' }
    ];
    UI.state.saveOrders(); UI.closeOverlays(); UI.rerender(); UI.toast('支付成功，订单已进入待发货', 'success');
  };
  A['order-cancel'] = function (el) {
    var id = el.getAttribute('data-id');
    confirmModal('取消订单', '取消后订单将无法恢复，占用的库存会立即释放。确定要取消这笔订单吗？', '确认取消', 'order-cancel-confirm', id, true);
  };
  A['order-cancel-confirm'] = function (el) {
    var o = M.orders.filter(function (x) { return x.id === el.getAttribute('data-id'); })[0]; if (!o) return;
    var now = UI.nowText();
    o.status = 'CANCELLED'; o.cancelReason = '用户主动取消订单';
    o.timeline = [{ title: '提交订单', time: o.createdAt, desc: '订单已创建', state: 'done' }, { title: '订单取消', time: now, desc: '用户主动取消订单，库存已释放', state: 'active' }];
    UI.state.saveOrders(); UI.closeOverlays(); UI.rerender(); UI.toast('订单已取消', 'info');
  };
  A['order-remind'] = function () { UI.toast('已提醒仓库尽快为你发货', 'success'); };
  A['order-track'] = function (el) {
    var o = M.orders.filter(function (x) { return x.id === el.getAttribute('data-id'); })[0];
    if (o && o.ship) UI.toast(o.ship.company + ' ' + o.ship.no + ' · ' + o.ship.info.split('；').pop(), 'info');
  };
  A['order-confirm'] = function (el) {
    var o = M.orders.filter(function (x) { return x.id === el.getAttribute('data-id'); })[0]; if (!o) return;
    var now = UI.nowText();
    o.status = 'COMPLETED'; o.finishedAt = now;
    o.timeline.forEach(function (t) { if (t.state === 'active') { t.state = 'done'; if (t.time === '—') t.time = now; } });
    if (!o.timeline.some(function (t) { return t.title === '确认收货' && t.state === 'done'; })) {
      o.timeline.push({ title: '确认收货', time: now, desc: '感谢您的购买，期待再次光临', state: 'done' });
    }
    UI.state.saveOrders(); UI.rerender(); UI.toast('已确认收货，期待你的评价', 'success');
  };
  A['order-rebuy'] = function (el) {
    var o = M.orders.filter(function (x) { return x.id === el.getAttribute('data-id'); })[0]; if (!o) return;
    var cart = UI.state.cart;
    o.items.forEach(function (it) { var p = UI.product(it.id); if (p && p.status === 'ON' && p.stock > 0) UI.state.cartAdd(it.id, it.qty); });
    var ids = o.items.map(function (it) { return it.id; });
    cart.forEach(function (c) { c.sel = ids.indexOf(c.id) > -1 && UI.product(c.id) && UI.product(c.id).status === 'ON' && UI.product(c.id).stock > 0; });
    UI.state.saveCart(); UI.refreshCartBadge(); UI.toast('已重新加入购物车', 'success'); go('cart.html', 650);
  };
  A['order-del'] = function (el) { confirmModal('删除订单', '删除后该订单将不再显示在订单列表中，且无法恢复。', '删除订单', 'order-del-confirm', el.getAttribute('data-id'), true); };
  A['order-del-confirm'] = function (el) {
    var id = el.getAttribute('data-id');
    M.orders = M.orders.filter(function (o) { return o.id !== id; });
    UI.state.saveOrders(); UI.closeOverlays(); UI.rerender(); UI.toast('订单已删除', 'info');
  };

  /* ============================================================
     个人中心：资料 / 偏好 / 地址 / 收藏 / 评价
     ============================================================ */
  function applyModel(model, v) {
    if (model === 'co-remark') { UI.coState().remark = v; return; }
    var st = UI.profileState();
    var map = { 'pf-nick': 'nick', 'pf-email': 'email', 'pf-gender': 'gender', 'pf-birth': 'birthday', 'pf-bio': 'bio' };
    if (map[model]) st[map[model]] = v;
  }
  A['profile-save'] = function () {
    var st = UI.profileState();
    if (!st.nick || st.nick.length < 2) { UI.toast('昵称至少需要 2 个字符', 'warn'); return; }
    if (st.email && st.email.indexOf('@') < 1) { UI.toast('邮箱格式不正确', 'warn'); return; }
    M.user.nick = st.nick; M.user.email = st.email; M.user.gender = st.gender; M.user.birthday = st.birthday; M.user.bio = st.bio;
    UI.rerender(); UI.toast('基本资料已保存（Mock）', 'success');
  };
  A['profile-reset'] = function () {
    var u = M.user;
    UI.ui.profile = { nick: u.nick, email: u.email, gender: u.gender, birthday: u.birthday, bio: u.bio, cats: u.prefCats.slice(), prices: u.prefPrices.slice(), brands: u.prefBrands.slice(), times: u.prefTimes.slice(), personal: u.settings.personal, newExplore: u.settings.newExplore, emailNotice: u.settings.emailNotice };
    UI.rerender(); UI.toast('已重置为上次保存的资料', 'info');
  };
  function toggleArr(arr, v) { var i = arr.indexOf(v); if (i > -1) arr.splice(i, 1); else arr.push(v); }
  A['pref-cat'] = function (el) { toggleArr(UI.profileState().cats, el.getAttribute('data-id')); UI.rerender(); };
  A['pref-price'] = function (el) { toggleArr(UI.profileState().prices, el.getAttribute('data-val')); UI.rerender(); };
  A['pref-time'] = function (el) { toggleArr(UI.profileState().times, el.getAttribute('data-val')); UI.rerender(); };
  A['pref-brand-del'] = function (el) { var arr = UI.profileState().brands; var i = arr.indexOf(el.getAttribute('data-val')); if (i > -1) arr.splice(i, 1); UI.rerender(); };
  A['pref-switch'] = function (el) { UI.profileState()[el.getAttribute('data-key')] = !!el.checked; };
  A['pref-save'] = function () {
    var st = UI.profileState(), u = M.user;
    u.prefCats = st.cats.slice(); u.prefPrices = st.prices.slice(); u.prefBrands = st.brands.slice(); u.prefTimes = st.times.slice();
    u.settings = { personal: st.personal, newExplore: st.newExplore, emailNotice: st.emailNotice };
    UI.rerender(); UI.toast('偏好设置已保存，首页推荐理由将同步更新', 'success');
  };
  A['pref-reset'] = function () {
    var st = UI.profileState();
    st.cats = ['c3', 'c4', 'c1']; st.prices = ['100-300', '300-500']; st.brands = ['云听', '栖木', '素白', '暮光'];
    st.times = ['工作日 20:00–23:00', '周末全天']; st.personal = true; st.newExplore = true; st.emailNotice = false;
    UI.rerender(); UI.toast('已恢复默认偏好设置', 'info');
  };
  A['avatar-change'] = function () { UI.toast('演示环境：头像上传为 Mock，已保留当前头像', 'info'); };

  /* 地址 */
  A['addr-modal'] = function () { UI.openAddrModal(); };
  A['addr-edit'] = function (el) { UI.openAddrModal(el.getAttribute('data-id')); };
  A['addr-save'] = function (el) {
    var id = el.getAttribute('data-id');
    var name = val('ad-name'), phone = val('ad-phone'), region = val('ad-region'), detail = val('ad-detail'), tag = val('ad-tag');
    var isDefault = $('#ad-default') ? $('#ad-default').checked : false;
    if (!name || !phone || !region || !detail) { UI.toast('请完整填写收货人、手机号与地址信息', 'warn'); return; }
    if (isDefault) M.addresses.forEach(function (a) { a.isDefault = false; });
    if (id) {
      var a = M.addresses.filter(function (x) { return x.id === id; })[0];
      if (a) { a.name = name; a.phone = phone; a.region = region; a.detail = detail; a.tag = tag; a.isDefault = isDefault || a.isDefault; }
    } else {
      M.addresses.push({ id: 'a' + Date.now(), name: name, phone: phone, region: region, detail: detail, tag: tag, isDefault: isDefault || M.addresses.length === 0 });
    }
    if (!M.addresses.some(function (a) { return a.isDefault; }) && M.addresses.length) M.addresses[0].isDefault = true;
    UI.closeOverlays(); UI.rerender(); UI.toast(id ? '收货地址已更新' : '收货地址已新增', 'success');
  };
  A['addr-default'] = function (el) {
    var id = el.getAttribute('data-id');
    M.addresses.forEach(function (a) { a.isDefault = a.id === id; });
    UI.rerender(); UI.toast('已设为默认收货地址', 'success');
  };
  A['addr-del'] = function (el) {
    var id = el.getAttribute('data-id');
    M.addresses = M.addresses.filter(function (a) { return a.id !== id; });
    if (M.addresses.length && !M.addresses.some(function (a) { return a.isDefault; })) M.addresses[0].isDefault = true;
    UI.rerender(); UI.toast('收货地址已删除', 'info');
  };

  /* 收藏 */
  A['fav-filter'] = function (el) { UI.ui.favFilter = el.getAttribute('data-val'); UI.rerender(); };
  A['fav-clear-invalid'] = function () {
    var keep = UI.state.favs.filter(function (id) { var p = UI.product(id); return p && p.status === 'ON' && p.stock > 0; });
    UI.state.favs.splice.apply(UI.state.favs, [0, UI.state.favs.length].concat(keep));
    UI.state.saveFavs(); UI.rerender(); UI.toast('已清空失效收藏', 'info');
  };

  /* 评价 */
  A['rv-tab'] = function (el) { UI.ui.rv = UI.ui.rv || { tab: 'pending' }; UI.ui.rv.tab = el.getAttribute('data-tab'); UI.rerender(); };
  A['review-write'] = function (el) { UI.openReviewModal({ pid: el.getAttribute('data-pid') }); };
  A['review-edit'] = function (el) {
    var r = M.myReviews.done.filter(function (x) { return x.id === el.getAttribute('data-id'); })[0]; if (!r) return;
    UI.openReviewModal({ pid: r.productId, editId: r.id });
  };
  A['rv-star'] = function (el) {
    var v = Number(el.getAttribute('data-v')); UI.ui.rvStar = v;
    var wrap = el.closest('[data-rv-stars]'); if (!wrap) return;
    $$('[data-act="rv-star"]', wrap).forEach(function (b) {
      var svg = b.querySelector('svg'); if (!svg) return;
      var on = Number(b.getAttribute('data-v')) <= v;
      svg.classList.toggle('icon--star-on', on); svg.classList.toggle('icon--star-off', !on);
    });
    var txt = $('[data-rv-text]', wrap); if (txt) txt.textContent = ['', '很差', '一般', '还行', '满意', '非常满意'][v];
  };
  A['rv-upload'] = function () { UI.toast('演示环境：晒图上传为 Mock，不会读取本地文件', 'info'); };
  A['review-submit'] = function (el) {
    var pid = el.getAttribute('data-pid'), editId = el.getAttribute('data-edit');
    var text = ($('#rv-text') ? $('#rv-text').value : '').trim();
    var anon = $('#rv-anon') ? $('#rv-anon').checked : false;
    var rating = UI.ui.rvStar || 5;
    if (text.length < 5) { UI.toast('评价内容至少需要 5 个字', 'warn'); return; }
    if (editId) {
      var r = M.myReviews.done.filter(function (x) { return x.id === editId; })[0];
      if (r) { r.rating = rating; r.text = text; r.anonymous = anon; r.date = UI.nowText().slice(0, 10); }
      UI.closeOverlays(); UI.rerender(); UI.toast('评价已更新', 'success');
    } else {
      var p = UI.product(pid);
      M.myReviews.pending = M.myReviews.pending.filter(function (x) { return x.productId !== pid; });
      M.myReviews.done.unshift({ id: 'mr' + Date.now(), productId: pid, rating: rating, date: UI.nowText().slice(0, 10), spec: p ? p.tags[0] : '默认规格', text: text, imgs: [], anonymous: anon, likes: 0, status: '待审核', reply: '' });
      UI.ui.rv = { tab: 'done' }; UI.closeOverlays(); UI.rerender(); UI.toast('评价发布成功，获得 20 积分', 'success');
    }
  };
  A['review-del'] = function (el) { confirmModal('删除评价', '删除后该评价将无法恢复，且不会展示在商品详情页。', '删除评价', 'review-del-confirm', el.getAttribute('data-id'), true); };
  A['review-del-confirm'] = function (el) {
    var id = el.getAttribute('data-id');
    M.myReviews.done = M.myReviews.done.filter(function (r) { return r.id !== id; });
    UI.closeOverlays(); UI.rerender(); UI.toast('评价已删除', 'info');
  };

  /* ============================================================
     工单（用户端 + 管理端共用数据）
     ============================================================ */
  function nextTicketNo() {
    var seq = 10 + M.tickets.length;
    return 'TK-20261219-' + String(seq).padStart(3, '0');
  }
  function createTicket(o) {
    var now = UI.nowText();
    var tk = {
      id: 't' + Date.now(), no: nextTicketNo(), subject: o.subject, type: o.type || '其他', status: 'OPEN', priority: o.priority || 'NORMAL',
      createdAt: now, updatedAt: now, orderNo: o.orderNo || '', productId: o.productId || '', fromAI: !!o.fromAI, desc: o.desc,
      snapshot: o.snapshot || '', messages: [{ from: 'user', name: M.user.name, time: now, text: o.desc }]
    };
    M.tickets.unshift(tk); UI.state.saveTickets();
    return tk;
  }
  A['ticket-new'] = function () { UI.openTicketModal(); };
  A['ticket-create'] = function () {
    var subject = val('tk-subject'), type = val('tk-type'), priority = val('tk-priority'), orderNo = val('tk-order'), desc = val('tk-desc');
    if (!subject) { UI.toast('请填写问题标题', 'warn'); return; }
    if (desc.length < 5) { UI.toast('问题描述至少需要 5 个字', 'warn'); return; }
    var tk = createTicket({ subject: subject, type: type, priority: priority, orderNo: orderNo, desc: desc, fromAI: false, productId: '' });
    if (!UI.ui.tk) UI.ui.tk = { filter: 'ALL', activeId: tk.id }; else { UI.ui.tk.filter = 'ALL'; UI.ui.tk.activeId = tk.id; }
    UI.closeOverlays(); UI.rerender(); UI.toast('工单已提交：' + tk.no, 'success');
  };
  A['tk-filter'] = function (el) { UI.ui.tk.filter = el.getAttribute('data-val'); UI.rerender(); };
  A['tk-select'] = function (el) {
    UI.ui.tk.activeId = el.getAttribute('data-id');
    if (UI.current && UI.current.id === 'ticket-detail' && location.search) {
      try { history.replaceState(null, '', location.pathname); } catch (e) { /* file:// 下忽略 */ }
    }
    if (document.getElementById('ticket-thread')) UI.rerender();
  };
  A['ticket-send'] = function (el) {
    var id = el.getAttribute('data-id');
    var ta = $('[data-model="tk-reply"]'); var text = ta ? ta.value.trim() : '';
    if (!text) { UI.toast('请输入留言内容', 'warn'); return; }
    var tk = M.tickets.filter(function (t) { return t.id === id; })[0]; if (!tk) return;
    var now = UI.nowText();
    tk.messages.push({ from: 'user', name: M.user.name, time: now, text: text });
    if (tk.status === 'OPEN' || tk.status === 'RESOLVED') tk.status = 'IN_PROGRESS';
    tk.updatedAt = now; UI.state.saveTickets(); UI.ui.tk.activeId = id; UI.rerender();
    UI.toast('留言已发送', 'success');
    setTimeout(function () {
      var t2 = M.tickets.filter(function (t) { return t.id === id; })[0]; if (!t2) return;
      var reply = /物流|快递|发货|到哪/.test(text) ? '已为您同步查询物流进度，目前包裹在正常运输途中，预计 1–2 天内送达，请留意派件电话。' :
        /退款|退货|退/.test(text) ? '已收到您的退货申请，请在 7 天内按短信地址寄回并在此回复快递单号，仓库签收后 48 小时内为您原路退款。' :
        /换货|坏了|故障|断连/.test(text) ? '已收到您的补充说明，换货登记已同步给仓库。请保持商品与配件完好，仓库签收后会尽快为您发出新机。' :
        '您好，已收到您的留言。客服正在核实相关信息，稍后会在本工单中同步处理结果，感谢您的耐心等待。';
      t2.messages.push({ from: 'admin', name: '客服专员 · 小禾', time: UI.nowText(), text: reply });
      t2.updatedAt = UI.nowText(); UI.state.saveTickets();
      if (UI.current && (UI.current.id === 'account-tickets' || UI.current.id === 'ticket-detail') && UI.ui.tk.activeId === id) UI.rerender();
      UI.toast('客服已回复你的工单', 'info');
    }, 1100);
  };
  A['ticket-close'] = function (el) {
    var tk = M.tickets.filter(function (t) { return t.id === el.getAttribute('data-id'); })[0]; if (!tk) return;
    tk.status = 'CLOSED'; tk.updatedAt = UI.nowText(); UI.state.saveTickets(); UI.rerender(); UI.toast('工单已关闭', 'info');
  };

  /* 管理端工单 */
  A['at-filter'] = function (el) { UI.atState().filter = el.getAttribute('data-val'); UI.rerender(); };
  A['at-select'] = function (el) { UI.atState().activeId = el.getAttribute('data-id'); UI.rerender(); };
  A['at-quick'] = function (el) { var ta = document.getElementById('at-reply'); if (ta) { ta.value = el.getAttribute('data-text'); ta.focus(); } };
  A['at-send'] = function (el) {
    var id = el.getAttribute('data-id'); var ta = document.getElementById('at-reply'); var text = ta ? ta.value.trim() : '';
    if (!text) { UI.toast('请输入回复内容', 'warn'); return; }
    var tk = M.tickets.filter(function (t) { return t.id === id; })[0]; if (!tk) return;
    var now = UI.nowText();
    tk.messages.push({ from: 'admin', name: '客服专员 · 小禾', time: now, text: text });
    if (tk.status === 'OPEN' || tk.status === 'RESOLVED') tk.status = 'IN_PROGRESS';
    tk.updatedAt = now; UI.state.saveTickets(); UI.ui.at.activeId = id; UI.rerender(); UI.toast('回复已发送，并同步到用户端', 'success');
  };
  A['at-resolve'] = function (el) {
    var tk = M.tickets.filter(function (t) { return t.id === el.getAttribute('data-id'); })[0]; if (!tk) return;
    var now = UI.nowText();
    tk.messages.push({ from: 'admin', name: '客服专员 · 小禾', time: now, text: '您好，您反馈的问题已处理完成，本工单先标记为已解决。如后续还有疑问，可以继续在此留言。' });
    tk.status = 'RESOLVED'; tk.updatedAt = now; UI.state.saveTickets(); UI.rerender(); UI.toast('工单已标记为已解决', 'success');
  };
  A['at-close'] = function (el) {
    var tk = M.tickets.filter(function (t) { return t.id === el.getAttribute('data-id'); })[0]; if (!tk) return;
    var now = UI.nowText();
    tk.messages.push({ from: 'admin', name: '客服专员 · 小禾', time: now, text: '本工单已关闭。如问题再次出现，欢迎新建工单或联系 AI 智能客服。' });
    tk.status = 'CLOSED'; tk.updatedAt = now; UI.state.saveTickets(); UI.rerender(); UI.toast('工单已关闭', 'info');
  };
  A['at-reopen'] = function (el) {
    var tk = M.tickets.filter(function (t) { return t.id === el.getAttribute('data-id'); })[0]; if (!tk) return;
    var now = UI.nowText();
    tk.messages.push({ from: 'admin', name: '客服专员 · 小禾', time: now, text: '客服已重新打开工单，将继续跟进您的问题。' });
    tk.status = 'IN_PROGRESS'; tk.updatedAt = now; UI.state.saveTickets(); UI.rerender(); UI.toast('工单已重新打开', 'success');
  };

  /* ============================================================
     AI 智能客服
     ============================================================ */
  function pickProducts(q) {
    var bm = q.match(/(\d{2,5})\s*(元|块|以内|以下|左右)?/); var budget = bm ? parseInt(bm[1], 10) : 0;
    if (budget && budget > 20000) budget = 0;
    var kws = ['灯', '台灯', '阅读', '床头', '耳机', '降噪', '杯', '保温', '键盘', '鼠标', '音箱', '手表', '跑鞋', '鞋', '包', '坚果', '零食', '茶', '洁面', '面霜', '护肤', '毯', '收纳', '哑铃', '书', '积木', '礼', '送'];
    var scored = M.products.filter(function (p) { return p.status === 'ON' && p.stock > 0; }).map(function (p) {
      var s = 0, hay = p.name + p.sub + p.tags.join(' ') + p.brand + p.subcat + UI.cat(p.cat).name;
      kws.forEach(function (k) { if (q.indexOf(k) > -1 && hay.indexOf(k) > -1) s += 10; });
      if (M.user.prefCats.indexOf(p.cat) > -1) s += 3;
      if (budget) { if (p.price <= budget) s += 6; else s -= 4; }
      return { p: p, s: s + p.rating / 10 };
    }).sort(function (a, b) { return b.s - a.s; });
    var top = scored[0].s >= 4 ? scored.filter(function (x) { return x.s >= scored[0].s - 2.2; }) : scored;
    if (budget) { var within = top.filter(function (x) { return x.p.price <= budget; }); if (within.length) top = within; }
    return { items: top.slice(0, 3).map(function (x) { return x.p; }), budget: budget };
  }

  function buildReply(q) {
    if (/工单|退货|退款|换货|坏了|故障|维修|断连|售后/.test(q)) {
      var isReturn = /退货|退款/.test(q) && !/换货|换新/.test(q);
      return {
        tools: [{ name: 'search_knowledge', ms: 340 }, { name: 'check_warranty_policy', ms: 190 }, { name: 'create_ticket_draft', ms: 120 }],
        text: '<p>根据知识库中的售后政策：签收后 <strong>7 天内</strong>商品完好可申请无理由退货，<strong>15 天内</strong>出现非人为性能故障可申请换货或维修，运费由平台承担。<span class="cite-ref">1</span></p>' +
          '<p>针对你描述的情况，我整理了一张<strong>工单草稿</strong>，只有在你点击「确认创建工单」后才会正式提交给人工客服：</p>',
        moreText: '', products: [],
        citations: [{ n: 1, title: '退换货政策', doc: 'k1' }, { n: 2, title: '商品保修与维修服务', doc: 'k6' }],
        draft: { subject: (q.length > 16 ? q.slice(0, 16) + '…' : q), type: isReturn ? '退货退款' : '售后换货', description: '用户反馈：' + q + '\n（由 AI 客服根据对话自动整理，请补充订单号与故障现象）', orderNo: '', submitted: false, ticketNo: '' }
      };
    }
    if (/订单|物流|快递|发货|到哪/.test(q)) {
      return {
        tools: [{ name: 'query_order', ms: 260 }, { name: 'query_logistics', ms: 420 }, { name: 'search_knowledge', ms: 300 }],
        text: '<p>我查到订单 <strong>SO202612170118</strong>（拾光 Watch 4 等 2 件商品）已由顺丰速运承运，最新轨迹为 <strong>12-19 07:45 派送中</strong>，预计今日送达。<span class="cite-ref">1</span></p>' +
          '<p>大促期间集散中心可能滞留 1–2 天，物流预计比日常延迟 1–3 天送达。如果今天 20:00 前仍未收到，可以告诉我「转人工」，我会把物流情况同步给客服同事。</p>',
        moreText: '', products: [],
        citations: [{ n: 1, title: '发货与物流时效说明', doc: 'k3' }], draft: null
      };
    }
    if (/订单|物流|快递|发货|到哪/.test(q)) return buildReply('物流');
    if (/推荐|想买|选|预算|礼物|送|买|有没有|适合|哪款|哪个|怎么挑/.test(q)) {
      var r = pickProducts(q);
      var list = r.items.map(function (p) {
        return '<li><strong>' + esc(p.name) + '</strong>（¥' + p.price + '，' + esc(p.brand) + '）：' + esc(p.sub) + ' 匹配理由：' + esc(UI.reasonLabel('AI_FILTER')) + ' + ' + esc(UI.reasonLabel(p.reasons[0])) + '。</li>';
      }).join('');
      return {
        tools: [{ name: 'retrieve_preferences', ms: 210 }, { name: 'search_products', ms: 380 }, { name: 'filter_by_budget', ms: 150 }, { name: 'rank_with_reasons', ms: 140 }],
        text: '<p>结合你的偏好（' + M.user.prefCats.map(function (id) { return UI.cat(id).name; }).join('、') + '）' + (r.budget ? '，以及 <strong>' + r.budget + ' 元以内</strong>的预算' : '') + '，我从商品库中筛选出 <strong>' + r.items.length + '</strong> 款比较合适的商品：</p>',
        moreText: '<ul>' + list + '</ul><p style="margin-top:8px">每件商品都附带了可解释的推荐理由<span class="cite-ref">1</span>；价格与库存为 Mock 数据，点击商品卡可查看详情，签收后 7 天内支持无理由退货<span class="cite-ref">2</span>。</p>',
        products: r.items.map(function (p) { return { id: p.id, reasonCode: 'AI_FILTER' }; }),
        citations: [{ n: 1, title: '推荐理由说明（前台可解释）', doc: 'k9' }, { n: 2, title: '退换货政策', doc: 'k1' }], draft: null
      };
    }
    return {
      tools: [{ name: 'understand_intent', ms: 160 }, { name: 'search_knowledge', ms: 320 }, { name: 'safety_check', ms: 110 }, { name: 'generate_answer', ms: 280 }],
      text: '<p>我是拾光优选的 AI 购物助手，可以帮你做这些事：</p><ul>' +
        '<li><strong>商品推荐</strong>：告诉我预算和使用场景，例如「300 元以内的通勤双肩包」；</li>' +
        '<li><strong>政策咨询</strong>：退换货、物流时效、发票与保修等问题，我会引用知识库原文回答<span class="cite-ref">1</span>；</li>' +
        '<li><strong>订单与售后</strong>：查询订单物流，或把售后问题整理成工单草稿，由你确认后提交。</li></ul>' +
        '<p>你也可以直接点击下方的快捷提问，或描述你想买的东西。</p>',
      moreText: '', products: [], citations: [{ n: 1, title: '推荐理由说明（前台可解释）', doc: 'k9' }], draft: null
    };
  }

  function setStreamingUI(on) {
    var btn = document.getElementById('ai-send'); if (!btn) return;
    if (on) {
      btn.innerHTML = ico('stop', 18); btn.classList.add('ai-composer__send--stop'); btn.setAttribute('title', '停止生成'); btn.setAttribute('aria-label', '停止生成');
    } else {
      btn.innerHTML = ico('send', 18); btn.classList.remove('ai-composer__send--stop'); btn.setAttribute('title', '发送'); btn.setAttribute('aria-label', '发送消息');
    }
  }
  function sleep(ms) { return new Promise(function (res) { setTimeout(res, ms); }); }
  function findToolEl(scope, i) { return scope ? scope.querySelector('[data-tool="' + i + '"]') : null; }

  async function startAiStream(session, question) {
    var st = UI.aiState(); if (st.streaming) return;
    var run = st.run = { aborted: false };
    st.streaming = true;
    var reply = buildReply(question);
    var streamTime = hhmm();
    var chat = document.getElementById('ai-chat'); if (!chat) { st.streaming = false; return; }
    var wrap = document.createElement('div');
    wrap.className = 'ai-msg'; wrap.id = 'ai-streaming';
    wrap.innerHTML = '<span class="ai-msg__avatar ai-msg__avatar--ai">' + ico('bot', 17) + '</span>' +
      '<div class="ai-msg__body"><div class="ai-msg__meta"><b>拾光 AI 助手</b><span class="badge badge--sky badge--sm">' + ico('sparkles', 11) + ' Mock 引擎</span><span class="time">' + streamTime + '</span></div>' +
      '<div class="ai-card"><div class="ai-tools" id="ai-stream-tools"><div class="ai-msg__meta" style="margin-bottom:2px">' + ico('zap', 12) + '<span>工具调用轨迹</span></div></div>' +
      '<div class="ai-card__text" id="ai-stream-text"><span class="typing"><i></i><i></i><i></i></span></div></div></div>';
    chat.appendChild(wrap); setStreamingUI(true); UI.aiScrollBottom();

    var toolsEl = document.getElementById('ai-stream-tools');
    var doneTools = [];
    for (var i = 0; i < reply.tools.length; i++) {
      if (run.aborted) break;
      var t = reply.tools[i];
      var row = document.createElement('div');
      row.className = 'tool-step is-running'; row.setAttribute('data-tool', String(i));
      row.innerHTML = '<span class="tool-step__icon">' + ico('loader', 13, 'spin') + '</span><b>' + esc(t.name) + '</b><span>执行中…</span>';
      if (toolsEl) toolsEl.appendChild(row);
      UI.aiScrollBottom();
      await sleep(230 + (i % 3) * 60);
      if (run.aborted) break;
      row.className = 'tool-step is-done';
      row.innerHTML = '<span class="tool-step__icon">' + ico('check', 13) + '</span><b>' + esc(t.name) + '</b><span>完成</span><span class="tool-step__ms">' + t.ms + 'ms</span>';
      doneTools.push({ name: t.name, state: 'done', ms: t.ms });
    }

    var textEl = document.getElementById('ai-stream-text');
    var plain = stripHtml(reply.text + (reply.moreText || ''));
    if (run.aborted) { finalizeAi(session, reply, doneTools, streamTime, '<p>已停止生成。</p>', true, plain, textEl); return; }
    textEl.innerHTML = '<span class="typing"><i></i><i></i><i></i></span>';
    await sleep(260);
    if (run.aborted) { finalizeAi(session, reply, doneTools, streamTime, '<p>已停止生成。</p>', true, plain, textEl); return; }
    setStreamingUI(false); setStreamingUI(true);
    var typed = 0;
    while (typed < plain.length) {
      if (run.aborted) { finalizeAi(session, reply, doneTools, streamTime, '<p>' + esc(plain.slice(0, typed)) + '</p>', true, plain, textEl); return; }
      typed = Math.min(plain.length, typed + 3);
      if (textEl) textEl.textContent = plain.slice(0, typed);
      if (typed % 18 === 0) UI.aiScrollBottom();
      await sleep(24);
    }
    finalizeAi(session, reply, doneTools, streamTime, reply.text, false, plain, textEl);
  }

  function finalizeAi(session, reply, doneTools, streamTime, textHtml, stopped, plain, textEl) {
    var st = UI.aiState();
    if (!doneTools.length) reply.tools.forEach(function (t) { doneTools.push({ name: t.name, state: 'done', ms: t.ms }); });
    var msg = { role: 'ai', time: streamTime, model: '拾光推荐引擎 · Mock', tools: doneTools, text: stopped ? (textEl && textEl.textContent ? '<p>' + esc(textEl.textContent) + '</p>' : '<p>已停止生成。</p>') : reply.text, moreText: stopped ? '' : (reply.moreText || ''), products: stopped ? [] : (reply.products || []), citations: stopped ? [] : (reply.citations || []), draft: stopped ? null : reply.draft, feedback: '', stopped: !!stopped };
    session.messages.push(msg);
    var now = hhmm(); session.updatedAt = now;
    st.streaming = false;
    if (UI.current && UI.current.id === 'assistant') { UI.rerender(); UI.aiScrollBottom(); }
    if (stopped) UI.toast('已停止生成', 'info');
  }

  async function sendAiMessage(text) {
    text = (text || '').trim();
    if (!text) { UI.toast('请输入想咨询的内容', 'warn'); return false; }
    var st = UI.aiState(); if (st.streaming) return false;
    var session = UI.activeSession(); var now = hhmm();
    session.messages.push({ role: 'user', time: now, text: text });
    if (!session.title || session.title === '新会话') session.title = text.length > 16 ? text.slice(0, 16) + '…' : text;
    session.updatedAt = now;
    UI.rerender(); UI.aiScrollBottom();
    startAiStream(session, text);
    return true;
  }

  A['ai-new'] = function () {
    var st = UI.aiState(); if (st.streaming) { UI.toast('请先等待当前回答完成或停止生成', 'warn'); return; }
    var s = { id: 's' + Date.now(), title: '新会话', createdAt: UI.nowText(), updatedAt: '刚刚', messages: [] };
    M.sessions.unshift(s); st.activeId = s.id; UI.rerender(); UI.aiScrollBottom();
    var ta = document.getElementById('ai-input'); if (ta) ta.focus();
  };
  A['ai-session'] = function (el) {
    var st = UI.aiState(); if (st.streaming) { UI.toast('请先等待当前回答完成或停止生成', 'warn'); return; }
    st.activeId = el.getAttribute('data-id'); UI.rerender(); UI.aiScrollBottom();
  };
  A['ai-session-more'] = function (el) {
    var id = el.getAttribute('data-id'); var s = M.sessions.filter(function (x) { return x.id === id; })[0]; if (!s) return;
    UI.modal({
      title: '会话操作', sub: esc(s.title), size: 'sm',
      body: '<p style="font-size:13px;color:var(--ink-600);line-height:1.75">共 ' + s.messages.length + ' 条消息，创建于 ' + s.createdAt + '。删除后会话记录将无法恢复。</p>',
      foot: '<button class="btn btn-ghost" data-close>取消</button><button class="btn btn-danger" data-act="ai-session-del" data-id="' + id + '">' + ico('trash', 15) + '删除会话</button>'
    });
  };
  A['ai-session-del'] = function (el) {
    var id = el.getAttribute('data-id');
    if (UI.aiState().streaming) { UI.toast('请先等待当前回答完成或停止生成', 'warn'); return; }
    M.sessions = M.sessions.filter(function (s) { return s.id !== id; });
    if (!M.sessions.length) M.sessions.push({ id: 's' + Date.now(), title: '新会话', createdAt: UI.nowText(), updatedAt: '刚刚', messages: [] });
    UI.ui.ai.activeId = M.sessions[0].id;
    UI.closeOverlays(); UI.rerender(); UI.aiScrollBottom(); UI.toast('会话已删除', 'info');
  };
  A['ai-suggest'] = function (el) {
    var text = el.getAttribute('data-text') || '';
    var st = UI.aiState(); if (st.streaming) { UI.toast('正在生成回答，请稍候或先停止生成', 'warn'); return; }
    sendAiMessage(text);
  };
  A['ai-send'] = function () {
    var st = UI.aiState();
    if (st.streaming) {
      if (st.run) st.run.aborted = true;
      st.streaming = false; setStreamingUI(false); UI.toast('已停止生成', 'info');
      return;
    }
    var ta = document.getElementById('ai-input'); var text = ta ? ta.value.trim() : '';
    sendAiMessage(text);
  };
  A['ai-copy'] = function (el) {
    var s = M.sessions.filter(function (x) { return x.id === el.getAttribute('data-sid'); })[0];
    var m = s ? s.messages[Number(el.getAttribute('data-mid'))] : null; if (!m) return;
    UI.copyText(stripHtml(m.text + ' ' + (m.moreText || '')), '回答已复制');
  };
  A['ai-feedback'] = function (el) {
    var s = M.sessions.filter(function (x) { return x.id === el.getAttribute('data-sid'); })[0];
    var m = s ? s.messages[Number(el.getAttribute('data-mid'))] : null; if (!m) return;
    var v = el.getAttribute('data-val');
    m.feedback = m.feedback === v ? '' : v;
    UI.rerender(); UI.aiScrollBottom();
    UI.toast(m.feedback === 'up' ? '感谢反馈，很高兴对你有帮助' : (m.feedback === 'down' ? '已记录反馈，我们会持续改进回答质量' : '已取消反馈'), m.feedback === 'down' ? 'info' : 'success');
  };
  A['ai-regen'] = function (el) {
    var st = UI.aiState(); if (st.streaming) { UI.toast('正在生成回答，请稍候', 'warn'); return; }
    var sid = el.getAttribute('data-sid'), mid = Number(el.getAttribute('data-mid'));
    var s = M.sessions.filter(function (x) { return x.id === sid; })[0]; if (!s) return;
    var prevUser = null;
    for (var i = mid - 1; i >= 0; i--) { if (s.messages[i].role === 'user') { prevUser = s.messages[i]; break; } }
    if (!prevUser) { UI.toast('没有可重新生成的提问', 'warn'); return; }
    s.messages = s.messages.slice(0, mid);
    UI.rerender(); UI.aiScrollBottom();
    startAiStream(s, prevUser.text);
  };
  A['ai-clear'] = function () {
    var st = UI.aiState(); if (st.streaming) { UI.toast('请先停止当前生成', 'warn'); return; }
    var s = UI.activeSession(); if (!s.messages.length) { UI.toast('当前会话还没有消息', 'info'); return; }
    confirmModal('清空当前会话', '将清空当前会话的全部消息记录，但不会删除会话本身。', '清空会话', 'ai-clear-confirm', '', true);
  };
  A['ai-clear-confirm'] = function () {
    var s = UI.activeSession(); s.messages = []; s.title = '新会话'; UI.closeOverlays(); UI.rerender(); UI.aiScrollBottom(); UI.toast('会话已清空', 'info');
  };
  A['ai-human'] = function () { UI.toast('已为你转接人工客服，当前排队 1 人，预计 2 分钟内接入（演示）', 'info'); };
  A['ai-cite'] = function (el) {
    var doc = M.kbDocs.filter(function (d) { return d.id === el.getAttribute('data-doc'); })[0];
    if (!doc) { UI.toast('未找到对应的引用文档', 'warn'); return; }
    UI.modal({
      title: ico('book', 18) + ' ' + esc(doc.name), sub: '引用来源 · ' + doc.id + ' · ' + doc.version + ' · ' + esc(doc.cat), size: 'lg',
      body: '<div class="row gap-2 wrap mb-3"><span class="badge ' + M.kbStatus[doc.status].cls + ' badge--sm">' + M.kbStatus[doc.status].label + '</span><span class="tag">' + esc(doc.type) + '</span><span class="tag">' + ico('clock', 12) + ' 更新于 ' + doc.updated + '</span><span class="tag">' + ico('user', 12) + ' ' + esc(doc.owner) + '</span></div>' +
        '<div class="kb-chunk" style="background:var(--surface-soft)"><div class="kb-chunk__head"><span>' + doc.id + ' · 正文摘录</span><span>' + doc.chunks + ' 个分块</span></div><div class="kb-doc-content">' + esc(doc.content) + '</div></div>' +
        '<div class="note mt-3">' + ico('info', 13) + ' 引用内容来自知识库已发布版本，AI 回答中的角标编号与该文档一一对应。</div>',
      foot: '<button class="btn btn-ghost" data-close>关闭</button><a class="btn btn-outline" href="admin-ai-knowledge.html">' + ico('book', 15) + '前往知识库管理</a>'
    });
  };
  A['draft-cancel'] = function (el) {
    var s = M.sessions.filter(function (x) { return x.id === el.getAttribute('data-sid'); })[0];
    var m = s ? s.messages[Number(el.getAttribute('data-mid'))] : null; if (!m) return;
    m.draft = null; UI.rerender(); UI.aiScrollBottom(); UI.toast('已暂不创建工单，你可以继续咨询', 'info');
  };
  A['draft-confirm'] = function (el) {
    var sid = el.getAttribute('data-sid'), mid = el.getAttribute('data-mid');
    var s = M.sessions.filter(function (x) { return x.id === sid; })[0];
    var m = s ? s.messages[Number(mid)] : null; if (!m || !m.draft) return;
    var box = $('.ai-draft[data-mid="' + mid + '"]');
    if (!box) return;
    var subject = (box.querySelector('[data-draft="subject"]').value || '').trim();
    var type = box.querySelector('[data-draft="type"]').value;
    var orderNo = box.querySelector('[data-draft="orderNo"]').value;
    var desc = (box.querySelector('[data-draft="desc"]').value || '').trim();
    if (!subject) { UI.toast('请填写工单主题', 'warn'); return; }
    if (desc.length < 5) { UI.toast('问题描述至少需要 5 个字', 'warn'); return; }
    var prevQ = '';
    for (var i = Number(mid) - 1; i >= 0; i--) { if (s.messages[i].role === 'user') { prevQ = s.messages[i].text; break; } }
    var snapshot = 'AI 会话摘要（' + UI.nowText().slice(5) + '）：用户咨询「' + (prevQ || subject) + '」。\nAI 已引用知识库相关售后政策并生成工单草稿，用户确认后提交人工客服跟进。\n会话编号：' + sid;
    var tk = createTicket({ subject: subject, type: type, orderNo: orderNo, desc: desc, fromAI: true, snapshot: snapshot, priority: /断连|故障|坏|退款|退/.test(subject + desc) ? 'HIGH' : 'NORMAL' });
    m.draft = { subject: subject, type: type, description: desc, orderNo: orderNo, submitted: true, ticketNo: tk.no };
    UI.state.saveTickets(); UI.rerender(); UI.aiScrollBottom();
    UI.toast('工单 ' + tk.no + ' 已创建，可在「我的工单」查看', 'success');
  };

  /* ============================================================
     管理端：通用列表
     ============================================================ */
  A['admin-search'] = function (el) { if (el.value && (el.tagName === 'INPUT')) UI.toast('全局搜索为演示功能，请使用各模块内的列表搜索', 'info'); };
  A['admin-notice'] = function () { UI.toast('待处理：' + UI.adminCounts().tickets + ' 张工单待跟进，' + UI.adminCounts().reviews + ' 条评价待审核', 'info'); };
  A['dash-export'] = function () { UI.toast('经营报表已导出（Mock CSV）', 'success'); };
  A['dash-range'] = function (el) { UI.ui.dashRange = el.getAttribute('data-val'); UI.rerender(); UI.toast('已切换统计周期（Mock 数据保持不变）', 'info'); };

  function adminPagerAction(stateFn, rerenderScroll) {
    return function (el) { stateFn().page = Number(el.getAttribute('data-page')); UI.rerender(); };
  }
  A['au-page'] = adminPagerAction(UI.usersState); A['ap-page'] = adminPagerAction(UI.apState); A['ao-page'] = adminPagerAction(UI.aoState); A['ar-page'] = adminPagerAction(UI.arState);
  A['au-status'] = function (el) { var s = UI.usersState(); s.status = el.value; s.page = 1; UI.rerender(); };
  A['au-role'] = function (el) { var s = UI.usersState(); s.role = el.value; s.page = 1; UI.rerender(); };
  A['au-view'] = function (el) { UI.openUserDrawer(el.getAttribute('data-id')); };
  A['au-toggle'] = function (el) {
    var u = M.adminUsers.filter(function (x) { return x.id === el.getAttribute('data-id'); })[0]; if (!u) return;
    u.status = u.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE';
    UI.closeOverlays(); UI.rerender();
    UI.toast(u.name + (u.status === 'ACTIVE' ? ' 已启用' : ' 已禁用'), u.status === 'ACTIVE' ? 'success' : 'info');
  };

  /* 商品管理 */
  A['ap-cat'] = function (el) { var s = UI.apState(); s.cat = el.value; s.page = 1; UI.rerender(); };
  A['ap-stock'] = function (el) { var s = UI.apState(); s.stock = el.value; s.page = 1; UI.rerender(); };
  A['ap-new'] = function () { UI.openProductDrawer(''); };
  A['ap-edit'] = function (el) { UI.openProductDrawer(el.getAttribute('data-id')); };
  A['ap-toggle'] = function (el) {
    var p = UI.product(el.getAttribute('data-id')); if (!p) return;
    p.status = el.checked ? 'ON' : 'OFF';
    UI.rerender(); UI.toast(p.name + (p.status === 'ON' ? ' 已上架' : ' 已下架'), p.status === 'ON' ? 'success' : 'info');
  };
  A['apf-img'] = function (el) {
    var hidden = document.getElementById('apf-img'); if (hidden) hidden.value = el.getAttribute('data-img');
    var wrap = el.parentNode;
    $$('.upload-thumb', wrap).forEach(function (t) { t.style.border = '1px solid var(--line)'; t.style.boxShadow = 'none'; });
    el.style.border = '2px solid var(--brand-500)'; el.style.boxShadow = '0 0 0 3px rgba(20,168,158,.15)';
  };
  A['ap-save'] = function (el) {
    var id = el.getAttribute('data-id');
    var name = val('apf-name'), price = Number(val('apf-price')), stock = Number(val('apf-stock'));
    if (!name) { UI.toast('请填写商品名称', 'warn'); return; }
    if (!price || price <= 0) { UI.toast('请填写正确的售价', 'warn'); return; }
    if (isNaN(stock) || stock < 0) { UI.toast('库存不能为负数', 'warn'); return; }
    var tags = val('apf-tags').split(/[,，、]+/).map(function (t) { return t.trim(); }).filter(Boolean).slice(0, 4);
    var reasons = $$('input[name="apf-reason"]:checked').map(function (c) { return c.value; });
    if (!reasons.length) reasons = ['PREFERENCE_CATEGORY'];
    var data = {
      name: name, sub: val('apf-sub'), brand: val('apf-brand') || '拾光自营', cat: val('apf-cat'), subcat: val('apf-subcat') || '其他',
      price: Math.round(price), origin: Math.round(Number(val('apf-origin')) || price), stock: Math.round(stock),
      img: val('apf-img') || 'bag', tags: tags.length ? tags : ['精选好物'],
      desc: val('apf-desc') || '暂无商品描述。', reasons: reasons,
      status: $('#apf-status') && $('#apf-status').checked ? 'ON' : 'OFF'
    };
    if (id) {
      var p = UI.product(id); if (!p) return;
      Object.keys(data).forEach(function (k) { p[k] = data[k]; });
      UI.closeOverlays(); UI.rerender(); UI.toast('商品信息已保存：' + p.name, 'success');
    } else {
      var num = M.products.reduce(function (m, x) { return Math.max(m, parseInt(x.id.replace(/\D/g, ''), 10) || 0); }, 0) + 1;
      var nid = 'p' + String(num).padStart(2, '0');
      var np = Object.assign({ id: nid, rating: 4.5, reviews: 0, sales: 0, badge: '新品', createdAt: '2026-12-19', weight: 50, attrs: [['品牌', data.brand], ['上架时间', '2026-12-19']] }, data);
      M.products.unshift(np); UI._pmap = null;
      UI.closeOverlays(); UI.rerender(); UI.toast('商品已创建：' + np.name, 'success');
    }
  };

  /* 订单管理 */
  A['ao-status'] = function (el) { var s = UI.aoState(); s.status = el.value; s.page = 1; UI.rerender(); };
  A['ao-view'] = function (el) { UI.openOrderDrawer(el.getAttribute('data-id')); };
  function shipOrder(id) {
    var o = M.orders.filter(function (x) { return x.id === id; })[0]; if (!o) return;
    var now = UI.nowText(); var no = 'SF' + String(Date.now()).slice(-11);
    o.status = 'SHIPPED';
    o.ship = { company: '顺丰速运', no: no, info: now.slice(0, 10) + ' ' + now.slice(11) + ' 已交付顺丰速运，等待揽收' };
    var marked = false;
    o.timeline.forEach(function (t) {
      if (!marked && t.state === '' && t.title === '商品出库') { t.state = 'done'; t.time = now; t.desc = '已交付顺丰速运'; marked = true; }
      else if (!marked && t.state === 'active') { t.state = 'done'; if (t.time === '—') t.time = now; }
      else if (t.state === '' && t.title === '运输中') { t.state = 'active'; t.time = now; t.desc = '已发出，等待揽收'; }
    });
    if (!o.timeline.some(function (t) { return t.title === '商品出库' && t.state === 'done'; })) o.timeline.splice(Math.max(0, o.timeline.length - 1), 0, { title: '商品出库', time: now, desc: '已交付顺丰速运', state: 'done' });
    UI.state.saveOrders(); UI.closeOverlays(); UI.rerender(); UI.toast('已发货：顺丰速运 ' + no, 'success');
  }
  A['ao-ship'] = function (el) { shipOrder(el.getAttribute('data-id')); };
  A['ao-close'] = function (el) { confirmModal('关闭订单', '关闭后订单将变为已取消，已占用的库存会被释放。', '确认关闭', 'ao-close-confirm', el.getAttribute('data-id'), true); };
  A['ao-close-confirm'] = function (el) {
    var o = M.orders.filter(function (x) { return x.id === el.getAttribute('data-id'); })[0]; if (!o) return;
    o.status = 'CANCELLED'; o.cancelReason = '运营关闭订单';
    o.timeline = [{ title: '提交订单', time: o.createdAt, desc: '订单已创建', state: 'done' }, { title: '订单取消', time: UI.nowText(), desc: '运营关闭订单，库存已释放', state: 'active' }];
    UI.state.saveOrders(); UI.closeOverlays(); UI.rerender(); UI.toast('订单已关闭', 'info');
  };
  A['ao-finish'] = function (el) {
    var o = M.orders.filter(function (x) { return x.id === el.getAttribute('data-id'); })[0]; if (!o) return;
    var now = UI.nowText(); o.status = 'COMPLETED'; o.finishedAt = now;
    o.timeline.forEach(function (t) { if (t.state === 'active') { t.state = 'done'; if (t.time === '—') t.time = now; } });
    UI.state.saveOrders(); UI.closeOverlays(); UI.rerender(); UI.toast('订单已标记为完成', 'success');
  };

  /* 评价管理 */
  A['ar-tab'] = function (el) { var s = UI.arState(); s.tab = el.getAttribute('data-tab'); s.page = 1; UI.rerender(); };
  A['ar-star'] = function (el) { var s = UI.arState(); s.star = el.value; s.page = 1; UI.rerender(); };
  A['ar-set'] = function (el) {
    var r = M.adminReviews.filter(function (x) { return x.id === el.getAttribute('data-id'); })[0]; if (!r) return;
    r.status = el.getAttribute('data-val'); UI.rerender();
    UI.toast(r.status === 'VISIBLE' ? '评价已设为展示' : '评价已隐藏', r.status === 'VISIBLE' ? 'success' : 'info');
  };
  A['ar-reply'] = function (el) { UI.openReviewReply(el.getAttribute('data-id')); };
  A['ar-reply-save'] = function (el) {
    var r = M.adminReviews.filter(function (x) { return x.id === el.getAttribute('data-id'); })[0]; if (!r) return;
    var text = ($('#ar-reply-text') ? $('#ar-reply-text').value : '').trim();
    if (!text) { UI.toast('请输入回复内容', 'warn'); return; }
    r.reply = text; UI.closeOverlays(); UI.rerender(); UI.toast('商家回复已发布', 'success');
  };
  A['ar-del'] = function (el) { confirmModal('删除评价', '删除后该评价将无法恢复，请确认是否为违规或无效评价。', '删除评价', 'ar-del-confirm', el.getAttribute('data-id'), true); };
  A['ar-del-confirm'] = function (el) {
    var id = el.getAttribute('data-id'); M.adminReviews = M.adminReviews.filter(function (r) { return r.id !== id; });
    UI.closeOverlays(); UI.rerender(); UI.toast('评价已删除', 'info');
  };

  /* ============================================================
     管理端：分类管理
     ============================================================ */
  A['cat-select'] = function (el) {
    var st = UI.catsState(), c = UI.cat(el.getAttribute('data-id'));
    st.id = c.id; st.sub = ''; st.icon = c.icon || 'grid';
    UI.rerender();
  };
  A['cat-sub'] = function (el) {
    var st = UI.catsState(), c = UI.cat(st.id);
    st.sub = el.getAttribute('data-name'); st.icon = c.icon || 'grid';
    UI.rerender();
  };
  A['cat-icon'] = function (el) {
    var st = UI.catsState(); st.icon = el.getAttribute('data-icon'); UI.rerender();
  };
  A['cat-reset'] = function () {
    var st = UI.catsState(), c = UI.cat(st.id);
    st.icon = c.icon || 'grid';
    UI.rerender(); UI.toast('已重置为当前分类数据', 'info');
  };
  A['cat-save'] = function () {
    var st = UI.catsState(), c = UI.cat(st.id);
    var name = val('cat-name');
    var rawSort = parseInt(val('cat-sort'), 10);
    var sort = isNaN(rawSort) ? 1 : Math.max(1, Math.min(99, rawSort));
    var statusEl = document.getElementById('cat-status');
    var on = statusEl ? statusEl.checked : true;
    var desc = val('cat-desc');
    if (!name) { UI.toast('请填写分类名称', 'warn'); return; }
    if (name.length < 2) { UI.toast('分类名称至少需要 2 个字符', 'warn'); return; }
    if (st.sub) {
      var old = st.sub;
      if (c.children.some(function (ch) { return ch.name !== old && ch.name === name; })) { UI.toast('当前一级分类下已存在二级分类「' + name + '」', 'danger'); return; }
      var idx = c.children.map(function (x) { return x.name; }).indexOf(old);
      if (idx > -1) {
        var ch = c.children.splice(idx, 1)[0];
        ch.name = name;
        c.children.splice(Math.max(0, Math.min(c.children.length, sort - 1)), 0, ch);
      }
      if (old !== name) {
        M.products.forEach(function (p) { if (p.cat === c.id && p.subcat === old) p.subcat = name; });
      }
      st.sub = name;
    } else {
      if (M.cats.some(function (x) { return x.id !== c.id && x.name === name; })) { UI.toast('已存在同名分类「' + name + '」', 'danger'); return; }
      c.name = name;
      var from = M.cats.indexOf(c);
      M.cats.splice(from, 1);
      M.cats.splice(Math.max(0, Math.min(M.cats.length, sort - 1)), 0, c);
    }
    c.icon = st.icon || c.icon;
    if (desc) c.desc = desc;
    c.status = on ? 'ON' : 'OFF';
    UI._cmap = null;
    UI.rerender(); UI.toast('分类「' + name + '」已保存（Mock）', 'success');
  };
  A['cat-del'] = function () {
    var st = UI.catsState(), c = UI.cat(st.id);
    if (st.sub) {
      var n = UI.catCount(c.id, st.sub);
      if (n > 0) { UI.toast('二级分类「' + st.sub + '」下仍有 ' + n + ' 件商品，无法删除', 'danger'); return; }
      confirmModal('删除二级分类', '确定删除二级分类「' + UI.esc(st.sub) + '」吗？删除后当前演示会话内不可恢复。', '确认删除', 'cat-del-confirm', st.sub, true);
    } else {
      var cnt = UI.catCount(c.id);
      if (M.cats.length <= 1) { UI.toast('至少需要保留一个一级分类', 'warn'); return; }
      if (cnt > 0) { UI.toast('分类「' + c.name + '」下仍有 ' + cnt + ' 件商品，无法删除', 'danger'); return; }
      confirmModal('删除一级分类', '确定删除一级分类「' + UI.esc(c.name) + '」吗？其下 ' + c.children.length + ' 个二级分类会一并删除。', '确认删除', 'cat-del-confirm', c.id, true);
    }
  };
  A['cat-del-confirm'] = function (el) {
    var st = UI.catsState(), id = el.getAttribute('data-id');
    var c = M.cats.filter(function (x) { return x.id === st.id; })[0]; if (!c) return;
    if (st.sub && id === st.sub) {
      var removed = st.sub;
      c.children = c.children.filter(function (ch) { return ch.name !== removed; });
      st.sub = ''; st.icon = c.icon || 'grid';
      UI.closeOverlays(); UI.rerender(); UI.toast('已删除二级分类「' + removed + '」', 'success');
    } else if (!st.sub && id === c.id) {
      M.cats = M.cats.filter(function (x) { return x.id !== c.id; });
      UI._cmap = null;
      st.id = M.cats[0].id; st.sub = ''; st.icon = M.cats[0].icon || 'grid';
      UI.closeOverlays(); UI.rerender(); UI.toast('已删除一级分类「' + c.name + '」', 'success');
    }
  };
  A['cat-add'] = function () {
    var maxNum = M.cats.reduce(function (m, c) { return Math.max(m, parseInt(c.id.replace(/\D/g, ''), 10) || 0); }, 0);
    var name = '新分类', k = 1;
    while (M.cats.some(function (c) { return c.name === name; })) { k++; name = '新分类 ' + k; }
    var cat = { id: 'c' + (maxNum + 1), name: name, icon: 'grid', desc: '', children: [], status: 'ON' };
    M.cats.push(cat);
    UI._cmap = null;
    var st = UI.catsState(); st.id = cat.id; st.sub = ''; st.icon = cat.icon;
    UI.rerender(); UI.toast('已新增一级分类，请在右侧完善名称与描述（Mock）', 'success');
  };

  /* ============================================================
     管理端：推荐运营
     ============================================================ */
  A['rec-scene'] = function (el) {
    var scene = el.getAttribute('data-scene');
    if (el.classList.contains('rec-weight')) return;
    UI.ui.rec.active = scene; UI.rerender();
  };
  A['rec-weight'] = function (el) {
    var st = UI.recState(), scene = st.scenes.filter(function (s) { return s.key === el.getAttribute('data-scene'); })[0]; if (!scene) return;
    var w = scene.weights.filter(function (x) { return x.k === el.getAttribute('data-k'); })[0]; if (!w) return;
    var v = el.value === '' ? 0 : Number(el.value);
    if (isNaN(v)) v = 0; v = Math.max(0, Math.min(100, Math.round(v)));
    w.v = v;
    var sum = UI.sceneSum(scene); var badge = $('[data-sum="' + scene.key + '"]');
    if (badge) { badge.textContent = sum === 100 ? '合计 100' : '合计 ' + sum + ' ≠ 100'; badge.classList.toggle('is-bad', sum !== 100); }
  };
  A['rec-param'] = function (el) {
    var st = UI.recState(); var p = st.params.filter(function (x) { return x.k === el.getAttribute('data-k'); })[0];
    if (p) p.v = el.value === '' ? 0 : Number(el.value);
  };
  A['rec-save-draft'] = function () { UI.toast('草稿已保存（Mock），发布后才会正式生效', 'success'); };
  A['rec-publish'] = function () {
    var st = UI.recState();
    var bad = st.scenes.filter(function (s) { return UI.sceneSum(s) !== 100; });
    if (bad.length) { UI.toast('发布失败：' + bad.map(function (s) { return s.name + '（' + UI.sceneSum(s) + '）'; }).join('、') + ' 的权重之和不等于 100', 'danger'); return; }
    var maxNum = st.versions.reduce(function (m, v) { return Math.max(m, parseInt(v.v.replace(/^v/i, ''), 10) || 0); }, 0);
    var nv = 'v' + (maxNum + 1);
    st.versions.forEach(function (v) { v.status = '历史'; });
    st.versions.unshift({ v: nv, status: '生效中', time: UI.nowText(), by: '管理员', note: '调整场景权重与通用参数（Mock 发布）' });
    st.currentVersion = nv; M.recommend.currentVersion = nv;
    UI.rerender(); UI.toast('推荐配置 ' + nv + ' 已发布并生效（Mock）', 'success');
  };
  A['rec-rollback'] = function (el) {
    var v = el.getAttribute('data-v'); var st = UI.recState();
    st.versions.forEach(function (x) { x.status = x.v === v ? '生效中' : '历史'; });
    st.currentVersion = v; M.recommend.currentVersion = v;
    UI.rerender(); UI.toast('已回滚至 ' + v + ' 配置（Mock）', 'info');
  };
  A['rec-reset'] = function () { UI.ui.rec = null; UI.rerender(); UI.toast('已恢复默认权重与参数', 'info'); };
  A['rec-eval'] = function () { UI.toast('离线评测任务已提交，可在任务中心查看（Mock）', 'info'); };

  /* ============================================================
     管理端：知识库
     ============================================================ */
  A['kb-select'] = function (el) { var st = UI.kbState(); st.doc = el.getAttribute('data-id'); st.tab = 'content'; UI.rerender(); };
  A['kb-tab'] = function (el) { UI.kbState().tab = el.getAttribute('data-tab'); UI.rerender(); };
  A['kb-cat'] = function (el) { UI.kbState().cat = el.value; UI.rerender(); };
  A['kb-new'] = function () { UI.openKbNewModal('new'); };
  A['kb-upload'] = function () { UI.openKbNewModal('upload'); };
  A['kb-pick-file'] = function () {
    var n = document.getElementById('kb-new-name');
    if (n && !n.value) n.value = '会员等级与权益说明';
    UI.toast('已选择演示文件《会员等级与权益说明.md》（Mock）', 'info');
  };
  A['kb-new-save'] = function () {
    var name = val('kb-new-name'), content = val('kb-new-content');
    if (!name) { UI.toast('请填写文档名称', 'warn'); return; }
    if (!content) { UI.toast('请填写文档正文', 'warn'); return; }
    var num = M.kbDocs.reduce(function (m, d) { return Math.max(m, parseInt(d.id.replace(/\D/g, ''), 10) || 0); }, 0) + 1;
    var id = 'k' + num;
    var cat = val('kb-new-cat'), type = val('kb-new-type');
    var iconMap = { '售后政策': 'file-text', '物流配送': 'truck', '支付退款': 'credit-card', '会员权益': 'award', '商品知识': 'book', '推荐规则': 'wand', '账号帮助': 'shield' };
    var colorMap = { '售后政策': 'brand', '物流配送': 'sky', '支付退款': 'green', '会员权益': 'yellow', '商品知识': 'brand', '推荐规则': 'green', '账号帮助': 'rose' };
    var doc = { id: id, name: name, cat: cat, type: type, icon: iconMap[cat] || 'file-text', color: colorMap[cat] || 'brand', version: 'v1', chunks: 0, status: 'DRAFT', updated: UI.nowText(), owner: '管理员', hits: 0, size: (content.length / 1000).toFixed(1) + ' KB', content: content, chunksArr: [], versions: [{ v: 'v1', status: '草稿', time: UI.nowText(), by: '管理员', note: '新建文档', error: '' }] };
    M.kbDocs.unshift(doc);
    var st = UI.kbState(); st.doc = id; st.tab = 'content'; st.cat = 'ALL'; st.q = '';
    UI.closeOverlays(); UI.rerender(); UI.toast('《' + name + '》已保存为草稿', 'success');
  };
  A['kb-publish'] = function (el) { UI.openKbPublish(el.getAttribute('data-id') || UI.kbState().doc); };
  A['kb-publish-confirm'] = function (el) {
    var id = el.getAttribute('data-id'), nv = el.getAttribute('data-ver');
    var doc = M.kbDocs.filter(function (d) { return d.id === id; })[0]; if (!doc) return;
    var note = val('kb-pub-note'), text = val('kb-pub-text');
    if (!note) { UI.toast('请填写版本说明', 'warn'); return; }
    if (!text) { UI.toast('请填写文档正文', 'warn'); return; }
    var now = UI.nowText();
    doc.versions.forEach(function (v) { v.status = '历史'; });
    doc.versions.unshift({ v: nv, status: '生效中', time: now, by: '管理员', note: note, error: '' });
    doc.version = nv; doc.status = 'PUBLISHED'; doc.content = text; doc.updated = now; doc.size = (text.length / 1000).toFixed(1) + ' KB';
    doc.chunks = doc.chunks || Math.max(1, Math.ceil(text.length / 110));
    if (!doc.chunksArr || !doc.chunksArr.length) {
      var arr = [], per = 130, idx = 1;
      for (var p = 0; p < text.length; p += per) { var seg = text.slice(p, p + per); arr.push({ no: id + '#' + String(idx).padStart(2, '0'), len: seg.length, tokens: Math.round(seg.length * 0.82), text: seg }); idx++; }
      doc.chunksArr = arr.slice(0, 4); doc.chunks = Math.max(doc.chunks, arr.length);
    }
    var st = UI.kbState(); st.doc = id; st.tab = 'versions';
    UI.closeOverlays(); UI.rerender(); UI.toast('《' + doc.name + '》' + nv + ' 已发布并完成索引', 'success');
  };
  A['kb-rollback'] = function (el) {
    var doc = M.kbDocs.filter(function (d) { return d.id === el.getAttribute('data-id'); })[0]; if (!doc) return;
    var v = el.getAttribute('data-v');
    doc.versions.forEach(function (x) { x.status = x.v === v ? '生效中' : '历史'; });
    doc.version = v; doc.status = 'PUBLISHED'; doc.updated = UI.nowText();
    UI.rerender(); UI.toast('已回滚至版本 ' + v + '，索引已同步更新（Mock）', 'info');
  };
  A['kb-reindex'] = function (el) {
    var doc = M.kbDocs.filter(function (d) { return d.id === el.getAttribute('data-id'); })[0]; if (!doc) return;
    doc.updated = UI.nowText(); UI.rerender();
    UI.toast('已提交重建索引任务，可在任务中心查看进度', 'info');
  };
  A['kb-offline'] = function (el) {
    var doc = M.kbDocs.filter(function (d) { return d.id === el.getAttribute('data-id'); })[0]; if (!doc) return;
    if (doc.status !== 'PUBLISHED') { UI.toast('该文档尚未发布，无需下线', 'warn'); return; }
    confirmModal('下线文档', '下线后《' + esc(doc.name) + '》将退回草稿状态，AI 客服不再引用该文档，直到重新发布。', '确认下线', 'kb-offline-confirm', doc.id, true);
  };
  A['kb-offline-confirm'] = function (el) {
    var doc = M.kbDocs.filter(function (d) { return d.id === el.getAttribute('data-id'); })[0]; if (!doc) return;
    doc.status = 'DRAFT';
    if (doc.versions[0]) doc.versions[0].status = '草稿';
    UI.closeOverlays(); UI.rerender(); UI.toast('《' + doc.name + '》已下线，退回草稿状态', 'info');
  };

  /* ============================================================
     管理端：AI 质量评测
     ============================================================ */
  A['qa-filter'] = function (el) { UI.qaState().filter = el.getAttribute('data-val'); UI.rerender(); };
  A['qa-select'] = function (el) {
    var st = UI.qaState(); var id = el.getAttribute('data-id');
    var c = M.qualityCases.filter(function (x) { return x.id === id; })[0];
    if (c && !c._conclusion) c._conclusion = c.conclusion || '';
    st.activeId = id; UI.rerender();
  };
  A['qa-verdict'] = function (el) {
    var st = UI.qaState();
    var c = M.qualityCases.filter(function (x) { return x.id === st.activeId; })[0]; if (!c) return;
    var val2 = el.getAttribute('data-val');
    var ta = document.getElementById('qa-conclusion');
    c.verdict = val2; c.status = 'DONE';
    c.conclusion = (ta && ta.value.trim()) || (val2 === 'PASS' ? '回答准确，引用有效，复核通过。' : '回答存在不足，已记录改进建议并同步知识库负责人。');
    UI.rerender(); UI.toast(val2 === 'PASS' ? '已标记为通过并完成复核' : '已标记为需要改进并完成复核', val2 === 'PASS' ? 'success' : 'info');
  };
  A['qa-goto-kb'] = function () { go('admin-ai-knowledge.html', 100); };

  /* ============================================================
     管理端：任务中心
     ============================================================ */
  A['job-filter'] = function (el) { UI.jobsState().filter = el.getAttribute('data-val'); UI.rerender(); };
  A['job-type'] = function (el) { UI.jobsState().type = el.value; UI.rerender(); };
  A['job-refresh'] = function () { UI.rerender(); UI.toast('任务列表已刷新', 'info'); };
  A['job-view'] = function (el) { UI.openJobDrawer(el.getAttribute('data-id')); };

  function runMockJob(job, onDone) {
    var st = UI.jobsState();
    job.status = 'RUNNING'; job.duration = '—'; job.start = UI.nowText();
    job.result = '{\n  "status": "RUNNING",\n  "progress": "0%"\n}';
    job.logs = ['[' + UI.nowText().slice(11) + '] 任务开始，读取配置与数据…'];
    setTimeout(function () {
      job.status = 'SUCCESS'; job.duration = (3 + Math.random() * 8).toFixed(1) + 's';
      job.result = UI.jobResultText(job.type, job.id);
      job.logs.push('[' + UI.nowText().slice(11) + '] 执行完成，结果已写入并通知相关模块');
      if (UI.current && UI.current.id === 'admin-jobs') UI.rerender();
      UI.toast('任务执行成功：' + job.label, 'success');
      if (onDone) onDone();
    }, 2100);
  }
  A['job-trigger'] = function (el) {
    var type = el.getAttribute('data-type'); var info = M.jobTypes.filter(function (t) { return t.type === type; })[0]; if (!info) return;
    var st = UI.jobsState();
    if (st.list.some(function (j) { return j.type === type && j.status === 'RUNNING'; })) { UI.toast('该任务正在运行中，请稍候', 'warn'); return; }
    var n = st.list.length + 1;
    var job = { id: 'JOB-20261219-' + String(900 + n).padStart(4, '0'), type: type, label: info.label, status: 'RUNNING', trigger: 'MANUAL', start: UI.nowText(), duration: '—', operator: '管理员', result: '', logs: [] };
    st.list.unshift(job); st.filter = 'ALL'; st.type = 'ALL';
    runMockJob(job); UI.rerender(); UI.toast('任务已触发：' + info.label, 'info');
  };
  A['job-retry'] = function (el) {
    var st = UI.jobsState();
    var job = st.list.filter(function (j) { return j.id === el.getAttribute('data-id'); })[0]; if (!job) return;
    if (job.status === 'RUNNING') { UI.toast('任务正在运行中，请稍候', 'warn'); return; }
    UI.closeOverlays(); runMockJob(job); UI.rerender(); UI.toast('已重新提交任务：' + job.label, 'info');
  };

  /* ============================================================
     商品卡支付方式选择 / 页内选择器（点击态）
     ============================================================ */
  document.addEventListener('click', function (e) {
    var pay = e.target.closest('[data-pay]');
    if (pay) {
      $$('[data-pay]', pay.parentNode).forEach(function (b) { b.classList.remove('is-active'); });
      pay.classList.add('is-active'); return;
    }
  });

  /* ============================================================
     全局事件委托
     ============================================================ */
  document.addEventListener('click', function (e) {
    var el = e.target.closest('[data-act]');
    if (!el) {
      if (!e.target.closest('.menu-pop') && !e.target.closest('[data-menu]')) closeMenus();
      return;
    }
    closeMenus();
    var tag = el.tagName;
    if (tag === 'INPUT' || tag === 'SELECT' || tag === 'TEXTAREA') return;
    var act = el.getAttribute('data-act');
    var fn = A[act] || (UI.portalActions && UI.portalActions[act]);
    if (fn) { e.preventDefault(); fn(el, e); }
    else if (window.console) console.warn('[mock] 未处理的操作：' + act);
  });

  document.addEventListener('change', function (e) {
    var el = e.target;
    var act = el.getAttribute && el.getAttribute('data-act');
    if (act) {
      if (act === 'rec-weight' || act === 'rec-param') return; // 由 input 处理
      var fn = A[act];
      if (fn) { fn(el, e); return; }
    }
    var model = el.getAttribute && el.getAttribute('data-model');
    if (model) applyModel(model, el.value);
    if (el.id === 'cat-status') { var t = document.getElementById('cat-status-text'); if (t) t.textContent = el.checked ? '启用（前台展示）' : '停用（前台隐藏）'; }
    if (el.id === 'reg-pwd') updatePwdMeter(el.value);
  });

  document.addEventListener('input', function (e) {
    var el = e.target;
    var act = el.getAttribute && el.getAttribute('data-act');
    if (act === 'rec-weight' || act === 'rec-param') { if (A[act]) A[act](el, e); return; }
    var model = el.getAttribute && el.getAttribute('data-model');
    if (model) applyModel(model, el.value);
    if (el.id === 'reg-pwd') updatePwdMeter(el.value);
  });

  function updatePwdMeter(v) {
    var meter = $('[data-pwd-meter]'); if (!meter) return;
    if (!v) { meter.hidden = true; return; }
    meter.hidden = false;
    var score = 0;
    if (v.length >= 8) score++; if (/[a-zA-Z]/.test(v) && /\d/.test(v)) score++; if (v.length >= 12) score++; if (/[^a-zA-Z0-9]/.test(v)) score++;
    var pct = Math.max(20, Math.min(100, score * 25));
    var bar = meter.querySelector('.progress__bar'); bar.style.width = pct + '%';
    meter.classList.toggle('progress--rose', score <= 1);
    meter.classList.toggle('progress--yellow', score === 2);
  }

  document.addEventListener('keydown', function (e) {
    var t = e.target;
    if (t.id === 'ai-input' && e.key === 'Enter' && !e.shiftKey && !e.isComposing) {
      e.preventDefault(); var b = document.getElementById('ai-send'); if (b) A['ai-send'](b); return;
    }
    if (t.matches && t.matches('[data-form="pref-brand"]') && e.key === 'Enter') {
      e.preventDefault();
      var v = t.value.trim(); if (!v) return;
      var arr = UI.profileState().brands;
      if (arr.length >= 8) { UI.toast('最多添加 8 个常购品牌', 'warn'); return; }
      if (arr.indexOf(v) > -1) { UI.toast('该品牌已在列表中', 'info'); return; }
      arr.push(v); UI.rerender();
      var inp = $('[data-form="pref-brand"]'); if (inp) inp.focus();
      return;
    }
    if (e.key === 'Enter' && (e.ctrlKey || e.metaKey) && t.closest && t.closest('.ticket-thread__foot')) {
      var btn = t.closest('.ticket-thread__foot').querySelector('[data-act="ticket-send"], [data-act="at-send"]');
      if (btn) { e.preventDefault(); btn.click(); }
      return;
    }
    if (e.key === 'Escape') closeMenus();
  });

  function handleSearchForm(form) {
    var input = form.querySelector('input'); var v = input ? input.value.trim() : '';
    if (!v) { UI.toast('请输入搜索关键词', 'warn'); return; }
    location.href = 'products.html?q=' + encodeURIComponent(v);
  }
  document.addEventListener('submit', function (e) {
    var form = e.target.closest('[data-form]'); if (!form) return;
    e.preventDefault();
    var name = form.getAttribute('data-form');
    if (name === 'search') { handleSearchForm(form); return; }
    if (name === 'login') {
      clearErrs(form);
      var phone = (form.querySelector('[name="phone"]').value || '').trim();
      var pwd = (form.querySelector('[name="password"]').value || '').trim();
      var ok = true;
      if (phone.length < 5) { setErr(form, 'phone', '请输入正确的手机号或邮箱'); ok = false; }
      if (pwd.length < 6) { setErr(form, 'password', '密码长度至少为 6 位'); ok = false; }
      if (!ok) { UI.toast('请检查填写的信息', 'warn'); return; }
      var btn = form.querySelector('[data-submit]'); if (btn) { btn.classList.add('is-disabled'); btn.innerHTML = ico('loader', 18, 'spin') + '登录中…'; }
      UI.toast('登录成功，欢迎回来，' + M.user.name, 'success'); go('home.html', 600); return;
    }
    if (name === 'register') {
      clearErrs(form);
      var nick = (form.querySelector('[name="nick"]').value || '').trim();
      var rphone = (form.querySelector('[name="phone"]').value || '').trim();
      var code = (form.querySelector('[name="code"]').value || '').trim();
      var rpwd = form.querySelector('[name="password"]').value || '';
      var rpwd2 = form.querySelector('[name="password2"]').value || '';
      var agree = form.querySelector('[name="agree"]').checked;
      var ok2 = true;
      if (nick.length < 2 || nick.length > 16) { setErr(form, 'nick', '昵称长度需为 2–16 个字符'); ok2 = false; }
      if (!/^1\d{10}$/.test(rphone)) { setErr(form, 'phone', '请输入正确的 11 位手机号'); ok2 = false; }
      if (!/^\d{4,6}$/.test(code)) { setErr(form, 'code', '请输入 4–6 位数字验证码'); ok2 = false; }
      if (rpwd.length < 8 || !/[a-zA-Z]/.test(rpwd) || !/\d/.test(rpwd)) { setErr(form, 'password', '密码至少 8 位，且需同时包含字母和数字'); ok2 = false; }
      if (rpwd2 !== rpwd || !rpwd2) { setErr(form, 'password2', '两次输入的密码不一致'); ok2 = false; }
      if (!agree) { setErr(form, 'agree', '请先阅读并同意服务协议与隐私政策'); ok2 = false; }
      if (!ok2) { UI.toast('请检查标红的字段', 'warn'); return; }
      if (UI.ui._codeTimer) clearInterval(UI.ui._codeTimer);
      UI.toast('注册成功，已为你自动登录', 'success'); go('home.html', 700); return;
    }
    var q = (form.querySelector('input[name="q"]') ? form.querySelector('input[name="q"]').value.trim() : '');
    var map = { 'au-search': UI.usersState, 'ap-search': UI.apState, 'ao-search': UI.aoState, 'ar-search': UI.arState };
    if (map[name]) { var st = map[name](); st.q = q; st.page = 1; UI.rerender(); return; }
    if (name === 'kb-search') { var kst = UI.kbState(); kst.q = q; UI.rerender(); return; }
  });

  /* 启动：等所有页面模板注册完毕后由 DOMContentLoaded 触发 */
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', function () { UI.boot(); });
  else UI.boot();

  UI.actions = A;
})();
