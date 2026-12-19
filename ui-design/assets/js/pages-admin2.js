/* ============================================================
   页面模板 · 管理端（商品管理 / 订单管理 / 评价管理）
   ============================================================ */
(function () {
  var UI = window.UI, M = window.MOCK, ico = window.icon;
  var esc = UI.esc;

  /* ============ 商品管理 ============ */
  function apState() {
    if (!UI.ui.aproducts) UI.ui.aproducts = { q: '', cat: 'ALL', stock: 'ALL', page: 1 };
    return UI.ui.aproducts;
  }
  UI.apState = apState;

  UI.define('admin-products', {
    type: 'admin', title: '商品管理', route: '/admin/products',
    notes: [
      { title: '布局与视觉', icon: 'layout', items: ['标准管理端列表页：页面标题 + 工具条 + 数据表格 + 分页脚注', '商品列使用「46px 缩略图 + 名称 + ID / 品牌」组合，价格同时展示原价删除线', '库存不足或售罄使用玫红文字与标签强调，状态列提供开关快速上下架'] },
      { title: '交互与状态', icon: 'zap', items: ['支持按名称 / 品牌 / ID 搜索，并按分类、库存状态筛选', '点击「在售」开关可即时上下架商品并刷新状态徽标与库存筛选结果', '「编辑」打开右侧抽屉，可修改基础信息、价格库存、标签、推荐理由与状态', '「新增商品」复用同一抽屉，保存后追加到列表首位'] },
      { title: 'Mock 说明', icon: 'info', text: '商品数据为本地 Mock 数组，编辑结果只保存在当前页面内存中；商品图使用 assets/img/products 下的本地 SVG 占位插画。' }
    ],
    render: function () {
      var s = apState();
      var list = M.products.filter(function (p) {
        if (s.cat !== 'ALL' && p.cat !== s.cat) return false;
        if (s.stock === 'LOW' && !(p.stock > 0 && p.stock <= 20)) return false;
        if (s.stock === 'OUT' && p.stock > 0) return false;
        if (s.stock === 'ON' && p.status !== 'ON') return false;
        if (s.q) {
          var kw = s.q.toLowerCase();
          if ((p.name + p.brand + p.id + p.subcat).toLowerCase().indexOf(kw) < 0) return false;
        }
        return true;
      });
      var per = 8, pages = Math.max(1, Math.ceil(list.length / per));
      if (s.page > pages) s.page = pages;
      var cur = list.slice((s.page - 1) * per, s.page * per);
      var onSale = M.products.filter(function (p) { return p.status === 'ON'; }).length;
      var lowCnt = M.products.filter(function (p) { return p.stock > 0 && p.stock <= 20; }).length;
      var outCnt = M.products.filter(function (p) { return p.stock <= 0; }).length;

      var kpis = '<div class="kpi-strip mb-4">' +
        UI.kpiMini('商品总数', String(M.products.length), '件', 'package') +
        UI.kpiMini('在售商品', String(onSale), '件', 'check-circle') +
        UI.kpiMini('库存紧张', String(lowCnt), '库存 ≤ 20', 'alert-triangle') +
        UI.kpiMini('已售罄', String(outCnt), '需补货或下架', 'ban') + '</div>';

      var toolbar = '<div class="admin-toolbar"><div class="admin-toolbar__left">' +
        '<form class="input-wrap" data-form="ap-search" style="min-width:220px">' + ico('search', 16) +
        '<input class="input" type="search" name="q" value="' + esc(s.q) + '" placeholder="搜索商品名称 / 品牌 / ID" aria-label="搜索商品">' +
        '<button type="submit" class="input-wrap__btn" aria-label="提交搜索" style="right:20px">' + ico('arrow-right', 15) + '</button></form>' +
        '<select class="select select--sm" style="width:140px" data-act="ap-cat" aria-label="按分类筛选"><option value="ALL">全部分类</option>' +
        M.cats.map(function (c) { return '<option value="' + c.id + '"' + (s.cat === c.id ? ' selected' : '') + '>' + c.name + '</option>'; }).join('') + '</select>' +
        '<select class="select select--sm" style="width:146px" data-act="ap-stock" aria-label="按库存筛选">' +
        [['ALL', '全部库存状态'], ['ON', '仅在售'], ['LOW', '库存紧张'], ['OUT', '已售罄']].map(function (o) { return '<option value="' + o[0] + '"' + (s.stock === o[0] ? ' selected' : '') + '>' + o[1] + '</option>'; }).join('') + '</select>' +
        '</div><div class="row gap-2"><button class="btn btn-outline btn-sm" data-act="toast" data-msg="已导出商品列表（Mock CSV）">' + ico('download', 15) + '导出</button>' +
        '<button class="btn btn-primary btn-sm" data-act="ap-new">' + ico('plus', 15) + '新增商品</button></div></div>';

      var rows = cur.length ? cur.map(function (p) {
        var on = p.status === 'ON';
        return '<tr><td><div class="table-product"><span class="table-product__img"><img src="' + UI.img(p.img) + '" alt=""></span>' +
          '<div><div class="cell-main">' + esc(p.name) + '</div><div class="cell-sub mono">' + p.id + ' · ' + esc(p.brand) + '</div></div></div></td>' +
          '<td><div>' + UI.cat(p.cat).name + '</div><div class="cell-sub">' + esc(p.subcat) + '</div></td>' +
          '<td class="col-num"><div class="cell-main">¥' + p.price + '</div><div class="cell-sub" style="text-decoration:line-through">¥' + p.origin + '</div></td>' +
          '<td class="col-num">' + (p.stock <= 0 ? '<span class="badge badge--rose badge--sm">已售罄</span>' : (p.stock <= 20 ? '<b class="c-rose">' + p.stock + '</b> <span class="caption">紧张</span>' : p.stock)) + '</td>' +
          '<td class="col-num">' + UI.salesText(p.sales) + '</td>' +
          '<td><span class="row gap-1" style="display:inline-flex">' + ico('star', 13, 'icon--star-on') + '<b class="num" style="font-size:12.5px;color:var(--ink-800)">' + p.rating.toFixed(1) + '</b></span></td>' +
          '<td><div class="row gap-2 nowrap">' + '<label class="switch" title="切换上下架"><input type="checkbox" data-act="ap-toggle" data-id="' + p.id + '"' + (on ? ' checked' : '') + '><span class="switch__track"></span></label>' +
          '<span class="badge ' + (on ? 'badge--green' : 'badge--gray') + ' badge--sm">' + (on ? '在售' : '已下架') + '</span></div></td>' +
          '<td class="num" style="font-size:12px;color:var(--ink-400)">' + p.createdAt + '</td>' +
          '<td><div class="table-actions"><button class="link-btn" data-act="ap-edit" data-id="' + p.id + '">' + ico('edit', 14) + '编辑</button>' +
          '<a class="link-btn muted-link" href="product-detail.html?id=' + p.id + '" target="_self">预览</a></div></td></tr>';
      }).join('') : '<tr><td colspan="9"><div class="empty" style="padding:36px 20px"><div class="empty__art" style="width:70px;height:70px;border-radius:22px">' + ico('package', 30) + '</div><h4>没有符合条件的商品</h4><p>试试清空关键词或切换分类、库存状态。</p></div></td></tr>';

      var table = '<div class="admin-table-card"><div class="table-scroll"><table class="table"><thead><tr><th>商品</th><th>分类</th><th class="col-num">价格</th><th class="col-num">库存</th><th class="col-num">销量</th><th>评分</th><th>上架状态</th><th>创建时间</th><th>操作</th></tr></thead><tbody>' + rows + '</tbody></table></div>' +
        '<div class="admin-table-foot"><span>共 ' + list.length + ' 件商品 · 每页 ' + per + ' 条</span>' + UI.adminPager(list.length, s.page, per, 'ap-page') + '</div></div>';

      var content = '<div class="admin-page-head"><div><h2>商品管理</h2><div class="sub">维护商品基础信息、价格库存、推荐理由标签与上下架状态</div></div>' +
        '<span class="pill-soft">' + ico('info', 12) + ' 修改仅保存在当前页面</span></div>' + kpis + toolbar + table;

      return UI.adminShell('products', { title: '商品管理', group: '商品与交易' }, content);
    }
  });

  UI.openProductDrawer = function (id) {
    var isNew = !id;
    var p = isNew ? {
      id: '', name: '', sub: '', brand: '拾光自营', cat: 'c3', subcat: '灯具照明', price: '', origin: '', stock: 100,
      img: 'bag', tags: [], desc: '', reasons: ['PREFERENCE_CATEGORY'], status: 'ON'
    } : UI.product(id);
    if (!p) return;
    var imgChoices = ['lamp', 'bag', 'headphone', 'keyboard', 'watch', 'cup', 'bottle', 'blanket', 'storage', 'skincare', 'snack', 'tea', 'book', 'toy', 'dumbbell', 'shoe'];
    var body = '<input type="hidden" id="apf-img" value="' + p.img + '">' +
      '<div class="form-grid">' +
      '<div class="field span-2"><label class="label" for="apf-name">商品名称 <span class="req">*</span></label><input class="input" id="apf-name" value="' + esc(p.name) + '" maxlength="30" placeholder="请输入商品名称"></div>' +
      '<div class="field span-2"><label class="label" for="apf-sub">卖点副标题</label><input class="input" id="apf-sub" value="' + esc(p.sub) + '" maxlength="50" placeholder="用 3 个短词概括核心卖点"></div>' +
      '<div class="field"><label class="label" for="apf-brand">品牌</label><input class="input" id="apf-brand" value="' + esc(p.brand) + '" maxlength="12"></div>' +
      '<div class="field"><label class="label" for="apf-cat">所属分类 <span class="req">*</span></label><select class="select" id="apf-cat">' +
      M.cats.map(function (c) { return '<option value="' + c.id + '"' + (c.id === p.cat ? ' selected' : '') + '>' + c.name + '</option>'; }).join('') + '</select></div>' +
      '<div class="field"><label class="label" for="apf-subcat">二级分类</label><input class="input" id="apf-subcat" value="' + esc(p.subcat) + '" maxlength="10"></div>' +
      '<div class="field"><label class="label" for="apf-stock">库存数量 <span class="req">*</span></label><input class="input" id="apf-stock" type="number" min="0" value="' + p.stock + '"></div>' +
      '<div class="field"><label class="label" for="apf-price">售价（元） <span class="req">*</span></label><input class="input" id="apf-price" type="number" min="0" step="1" value="' + p.price + '"></div>' +
      '<div class="field"><label class="label" for="apf-origin">原价（元）</label><input class="input" id="apf-origin" type="number" min="0" step="1" value="' + p.origin + '"></div>' +
      '<div class="field span-2"><label class="label" for="apf-tags">商品标签</label><input class="input" id="apf-tags" value="' + esc(p.tags.join('，')) + '" placeholder="多个标签用逗号分隔，例如：主动降噪，40h 续航"><div class="hint">最多展示 3 个标签，用于筛选与内容相似推荐</div></div>' +
      '<div class="field span-2"><label class="label" for="apf-desc">商品描述</label><textarea class="textarea textarea--sm" id="apf-desc" maxlength="300" placeholder="介绍商品的核心卖点与适用场景">' + esc(p.desc) + '</textarea></div>' +
      '<div class="field span-2"><label class="label">推荐理由标签</label><div class="tag-group">' + Object.keys(M.reasons).map(function (code) {
        var r = M.reasons[code];
        return '<label class="chip-option" style="height:32px;cursor:pointer"><input type="checkbox" name="apf-reason" value="' + code + '"' + (p.reasons.indexOf(code) > -1 ? ' checked' : '') + ' style="accent-color:var(--brand-500);margin:0">' + r.label + '</label>';
      }).join('') + '</div><div class="hint">勾选的理由会出现在首页、详情页推荐带的理由 Chip 中</div></div>' +
      '<div class="field span-2"><label class="label">商品主图</label><div class="upload-thumbs">' + imgChoices.map(function (im) {
        return '<button type="button" class="upload-thumb" data-act="apf-img" data-img="' + im + '" title="' + im + '" aria-label="选择主图 ' + im + '" style="cursor:pointer' + (im === p.img ? ';border:2px solid var(--brand-500);box-shadow:0 0 0 3px rgba(20,168,158,.15)' : '') + '"><img src="' + UI.img(im) + '" alt=""></button>';
      }).join('') + '</div><div class="hint">从本地 SVG 占位图中选择一张作为主图（Mock）</div></div>' +
      '<div class="field span-2"><label class="label">上架状态</label><div style="height:36px;display:flex;align-items:center"><label class="switch"><input type="checkbox" id="apf-status"' + (p.status === 'ON' ? ' checked' : '') + '><span class="switch__track"></span><span>' + (p.status === 'ON' ? '在售（前台可见）' : '已下架（前台不可购买）') + '</span></label></div></div>' +
      '</div>';
    UI.drawer({
      title: isNew ? '新增商品' : '编辑商品', sub: isNew ? '填写商品信息，保存后将追加到商品列表' : p.id + ' · ' + p.name, size: 'lg', body: body,
      foot: '<button class="btn btn-outline btn-sm" data-close>取消</button><button class="btn btn-primary btn-sm" data-act="ap-save" data-id="' + p.id + '">' + ico('check', 15) + (isNew ? '创建商品' : '保存修改') + '</button>'
    });
  };

  /* ============ 订单管理 ============ */
  function aoState() {
    if (!UI.ui.aorders) UI.ui.aorders = { q: '', status: 'ALL', page: 1 };
    return UI.ui.aorders;
  }
  UI.aoState = aoState;

  UI.define('admin-orders', {
    type: 'admin', title: '订单管理', route: '/admin/orders',
    notes: [
      { title: '布局与视觉', icon: 'layout', items: ['顶部 4 个订单指标，下方为搜索与状态筛选工具条', '表格列包含订单号、用户、商品摘要、金额、状态、下单时间与操作', '订单状态使用统一的语义徽标（待支付 / 待发货 / 待收货 / 已完成 / 已取消）'] },
      { title: '交互与状态', icon: 'zap', items: ['支持按订单号 / 用户 / 商品关键词搜索，并按订单状态筛选', '「详情」打开右侧抽屉，展示商品清单、金额明细、收货信息与进度时间线', '待发货订单可在抽屉内「立即发货」，发货后状态变为待收货并生成物流单号', '待支付订单可关闭，发货与关闭操作都会即时更新列表与侧栏角标'] },
      { title: 'Mock 说明', icon: 'info', text: '管理端订单与用户端订单共享同一份本地数据（含浏览器存储），在用户端支付成功的新订单也会出现在这里。' }
    ],
    render: function () {
      var s = aoState();
      var list = M.orders.filter(function (o) {
        if (s.status !== 'ALL' && o.status !== s.status) return false;
        if (s.q) {
          var kw = s.q.toLowerCase();
          var names = o.items.map(function (it) { var p = UI.product(it.id); return p ? p.name : ''; }).join(' ');
          if ((o.no + ' ' + o.address.name + ' ' + names + ' ' + o.id).toLowerCase().indexOf(kw) < 0) return false;
        }
        return true;
      });
      var per = 6, pages = Math.max(1, Math.ceil(list.length / per));
      if (s.page > pages) s.page = pages;
      var cur = list.slice((s.page - 1) * per, s.page * per);
      var count = function (st) { return M.orders.filter(function (o) { return o.status === st; }).length; };
      var gmv = M.orders.filter(function (o) { return ['PAID', 'SHIPPED', 'COMPLETED'].indexOf(o.status) > -1; }).reduce(function (sum, o) { return sum + UI.orderAmount(o); }, 0);

      var kpis = '<div class="kpi-strip mb-4">' +
        UI.kpiMini('今日订单', '186', '较昨日 +6.8%', 'receipt') +
        UI.kpiMini('待发货', String(count('PAID')), '演示订单中的待处理', 'package') +
        UI.kpiMini('待收货', String(count('SHIPPED')), '运输途中', 'truck') +
        UI.kpiMini('演示订单实收', '¥' + UI.moneyText(gmv), '共 ' + M.orders.length + ' 笔', 'wallet') + '</div>';

      var toolbar = '<div class="admin-toolbar"><div class="admin-toolbar__left">' +
        '<form class="input-wrap" data-form="ao-search" style="min-width:230px">' + ico('search', 16) +
        '<input class="input" type="search" name="q" value="' + esc(s.q) + '" placeholder="搜索订单号 / 用户 / 商品" aria-label="搜索订单">' +
        '<button type="submit" class="input-wrap__btn" aria-label="提交搜索" style="right:20px">' + ico('arrow-right', 15) + '</button></form>' +
        '<select class="select select--sm" style="width:140px" data-act="ao-status" aria-label="按订单状态筛选"><option value="ALL">全部状态</option>' +
        Object.keys(M.orderStatus).map(function (k) { return '<option value="' + k + '"' + (s.status === k ? ' selected' : '') + '>' + M.orderStatus[k].label + '</option>'; }).join('') + '</select>' +
        '<span class="pill-soft">' + ico('sliders', 12) + ' 下单时间：近 30 天</span></div>' +
        '<div class="row gap-2"><button class="btn btn-outline btn-sm" data-act="toast" data-msg="已导出订单列表（Mock CSV）">' + ico('download', 15) + '导出</button></div></div>';

      var rows = cur.length ? cur.map(function (o) {
        var first = UI.product(o.items[0].id);
        var n = o.items.reduce(function (sum, it) { return sum + it.qty; }, 0);
        return '<tr><td><div class="cell-main mono" style="font-size:12.5px">' + o.no + '</div><div class="cell-sub">' + (o.payMethod || '未支付') + '</div></td>' +
          '<td><div class="row gap-2">' + UI.avatar(o.address.name.charAt(0), 'brand', 'sm') + '<div><div class="cell-main">' + esc(o.address.name) + '</div><div class="cell-sub">' + esc(o.address.phone) + '</div></div></div></td>' +
          '<td><div class="table-product" style="min-width:200px"><span class="table-product__img" style="width:38px;height:38px"><img src="' + UI.img(first.img) + '" alt=""></span>' +
          '<div><div class="cell-main" style="max-width:200px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap">' + esc(first.name) + '</div><div class="cell-sub">' + (o.items.length > 1 ? '等 ' + o.items.length + ' 种，' : '') + '共 ' + n + ' 件</div></div></div></td>' +
          '<td class="col-num"><b>¥' + UI.moneyText(UI.orderAmount(o)) + '</b></td>' +
          '<td>' + UI.orderBadge(o.status) + '</td>' +
          '<td class="num" style="font-size:12px;color:var(--ink-500)">' + o.createdAt + '</td>' +
          '<td><div class="table-actions"><button class="link-btn" data-act="ao-view" data-id="' + o.id + '">详情</button>' +
          (o.status === 'PAID' ? '<button class="link-btn" data-act="ao-ship" data-id="' + o.id + '">发货</button>' : '') + '</div></td></tr>';
      }).join('') : '<tr><td colspan="7"><div class="empty" style="padding:36px 20px"><div class="empty__art" style="width:70px;height:70px;border-radius:22px">' + ico('receipt', 30) + '</div><h4>没有符合条件的订单</h4><p>试试切换订单状态或清空搜索关键词。</p></div></td></tr>';

      var table = '<div class="admin-table-card"><div class="table-scroll"><table class="table"><thead><tr><th>订单号</th><th>用户</th><th>商品</th><th class="col-num">金额</th><th>状态</th><th>下单时间</th><th>操作</th></tr></thead><tbody>' + rows + '</tbody></table></div>' +
        '<div class="admin-table-foot"><span>共 ' + list.length + ' 笔订单 · 每页 ' + per + ' 条</span>' + UI.adminPager(list.length, s.page, per, 'ao-page') + '</div></div>';

      var content = '<div class="admin-page-head"><div><h2>订单管理</h2><div class="sub">查看订单详情、处理发货与异常订单，数据与用户端实时同步</div></div>' +
        '<span class="pill-soft">' + ico('info', 12) + ' 含用户端模拟支付产生的新订单</span></div>' + kpis + toolbar + table;

      return UI.adminShell('orders', { title: '订单管理', group: '商品与交易' }, content);
    }
  });

  UI.openOrderDrawer = function (id) {
    var o = M.orders.filter(function (x) { return x.id === id; })[0]; if (!o) return;
    var goods = o.items.reduce(function (sum, it) { return sum + it.price * it.qty; }, 0);
    var n = o.items.reduce(function (sum, it) { return sum + it.qty; }, 0);
    var body = '<div class="row-between wrap gap-2 mb-3"><div class="row gap-2">' + UI.orderBadge(o.status) + '<span class="badge badge--outline">' + (o.payMethod || '未支付') + '</span></div><span class="num caption">' + o.no + '</span></div>' +
      '<div class="qd-block"><div class="qd-label">' + ico('package', 14) + '商品清单（' + n + ' 件）</div>' +
      o.items.map(function (it) {
        var p = UI.product(it.id);
        return '<div class="order-item-row"><span class="order-item-row__img" style="width:52px;height:48px"><img src="' + UI.img(p.img) + '" alt=""></span>' +
          '<div class="order-item-row__info"><div class="order-item-row__name">' + esc(p.name) + '</div><div class="order-item-row__sub">' + esc(p.brand) + ' · ¥' + UI.moneyText(it.price) + ' × ' + it.qty + '</div></div>' +
          '<div class="order-item-row__num">¥' + UI.moneyText(it.price * it.qty) + '</div></div>';
      }).join('') + '</div>' +
      '<div class="qd-block"><div class="qd-label">' + ico('receipt', 14) + '金额明细</div>' +
      '<div class="summary-line"><span>商品合计</span><b>¥' + UI.moneyText(goods) + '</b></div>' +
      '<div class="summary-line"><span>运费</span><b>' + (o.freight ? '¥' + UI.moneyText(o.freight) : '免运费') + '</b></div>' +
      '<div class="summary-line"><span>优惠</span><b class="' + (o.discount ? 'c-rose' : '') + '">-' + UI.moneyText(o.discount || 0) + '</b></div>' +
      '<div class="summary-line summary-line--total"><span class="label-t">' + (o.status === 'PENDING_PAYMENT' || o.status === 'CANCELLED' ? '订单金额' : '实收金额') + '</span>' + UI.money(UI.orderAmount(o)) + '</div></div>' +
      '<div class="qd-block"><div class="qd-label">' + ico('map-pin', 14) + '收货信息</div><div class="addr-snapshot"><b>' + ico('user', 15) + esc(o.address.name) + ' <span class="num" style="font-weight:500;color:var(--ink-500);font-size:12.5px">' + esc(o.address.phone) + '</span></b>' + esc(o.address.region) + ' ' + esc(o.address.detail) + '</div>' +
      (o.remark ? '<div class="mini-note mt-2">' + ico('message-square', 14) + '用户备注：' + esc(o.remark) + '</div>' : '') + '</div>' +
      (o.ship ? '<div class="qd-block"><div class="qd-label">' + ico('truck', 14) + '物流信息</div><div class="addr-snapshot"><b>' + esc(o.ship.company) + ' <span class="num" style="font-weight:500;color:var(--ink-500);font-size:12.5px">' + esc(o.ship.no) + '</span></b>' + esc(o.ship.info) + '</div></div>' : '') +
      '<div class="qd-block"><div class="qd-label">' + ico('activity', 14) + '订单进度</div><div class="timeline">' + o.timeline.map(function (t) {
        return '<div class="timeline__item ' + (t.state === 'active' ? 'is-active' : (t.state === 'done' ? 'is-done' : '')) + '"><span class="timeline__dot"></span><div class="timeline__title">' + esc(t.title) + '</div><div class="timeline__time">' + esc(t.time) + '</div><div class="timeline__desc">' + esc(t.desc) + '</div></div>';
      }).join('') + '</div></div>';

    var foot = '';
    if (o.status === 'PAID') foot += '<button class="btn btn-primary btn-sm" data-act="ao-ship" data-id="' + o.id + '">' + ico('truck', 15) + '立即发货</button>';
    if (o.status === 'PENDING_PAYMENT') foot += '<button class="btn btn-danger-soft btn-sm" data-act="ao-close" data-id="' + o.id + '">' + ico('x-circle', 15) + '关闭订单</button>';
    if (o.status === 'SHIPPED') foot += '<button class="btn btn-soft btn-sm" data-act="ao-finish" data-id="' + o.id + '">' + ico('check-circle', 15) + '标记已完成</button>';
    foot += '<button class="btn btn-outline btn-sm" data-close>关闭</button>';

    UI.drawer({
      title: '订单详情', sub: '下单时间 ' + o.createdAt + ' · 订单号 ' + o.no, body: body, foot: foot
    });
  };

  /* ============ 评价管理 ============ */
  function arState() {
    if (!UI.ui.areviews) UI.ui.areviews = { tab: 'ALL', q: '', star: 'ALL', page: 1 };
    return UI.ui.areviews;
  }
  UI.arState = arState;

  UI.define('admin-reviews', {
    type: 'admin', title: '评价管理', route: '/admin/reviews',
    notes: [
      { title: '布局与视觉', icon: 'layout', items: ['顶部 4 个评价指标与状态标签页（全部 / 待审核 / 已展示 / 已隐藏）', '评价内容列采用「头像 + 用户 + 星级 + 商品标签 + 正文 + 晒图」的复合排版', '待审核数量会同步显示在左侧导航「评价管理」的角标上'] },
      { title: '交互与状态', icon: 'zap', items: ['支持按评价内容 / 用户 / 商品搜索，并按星级筛选', '待审核评价可「通过并展示」或「隐藏」；已展示评价可隐藏，已隐藏评价可恢复展示', '「回复」打开弹窗填写商家回复，回复内容展示在评价下方', '「删除」需二次确认后移除评价'] },
      { title: 'Mock 说明', icon: 'info', text: '评价状态与回复保存在当前页面内存中；列表中包含一条广告引流评价与一条低分评价，方便演示审核场景。' }
    ],
    render: function () {
      var s = arState();
      var counts = { ALL: M.adminReviews.length };
      ['PENDING', 'VISIBLE', 'HIDDEN'].forEach(function (k) { counts[k] = M.adminReviews.filter(function (r) { return r.status === k; }).length; });
      var list = M.adminReviews.filter(function (r) {
        if (s.tab !== 'ALL' && r.status !== s.tab) return false;
        if (s.star === '5' && r.rating !== 5) return false;
        if (s.star === '4' && r.rating !== 4) return false;
        if (s.star === 'LOW' && r.rating > 3) return false;
        if (s.q) {
          var p = UI.product(r.productId);
          var kw = s.q.toLowerCase();
          if ((r.text + r.user + (p ? p.name : '')).toLowerCase().indexOf(kw) < 0) return false;
        }
        return true;
      });
      var per = 8, pages = Math.max(1, Math.ceil(list.length / per));
      if (s.page > pages) s.page = pages;
      var cur = list.slice((s.page - 1) * per, s.page * per);
      var avg = (M.adminReviews.reduce(function (a, r) { return a + r.rating; }, 0) / M.adminReviews.length).toFixed(1);
      var withImg = Math.round(M.adminReviews.filter(function (r) { return r.imgs.length; }).length / M.adminReviews.length * 100);

      var kpis = '<div class="kpi-strip mb-4">' +
        UI.kpiMini('平均评分', avg, '满分 5.0', 'star') +
        UI.kpiMini('待审核', String(counts.PENDING), '需人工复核', 'clock') +
        UI.kpiMini('已隐藏', String(counts.HIDDEN), '含违规 / 低质', 'ban') +
        UI.kpiMini('带图评价占比', withImg + '%', '共 ' + counts.ALL + ' 条评价', 'image') + '</div>';

      var tabs = '<div class="tabs mb-4">' + [['ALL', '全部评价'], ['PENDING', '待审核'], ['VISIBLE', '已展示'], ['HIDDEN', '已隐藏']].map(function (t) {
        return '<button class="tab' + (s.tab === t[0] ? ' is-active' : '') + '" data-act="ar-tab" data-tab="' + t[0] + '">' + t[1] + '<span class="count">' + counts[t[0]] + '</span></button>';
      }).join('') + '</div>';

      var toolbar = '<div class="admin-toolbar"><div class="admin-toolbar__left">' +
        '<form class="input-wrap" data-form="ar-search" style="min-width:230px">' + ico('search', 16) +
        '<input class="input" type="search" name="q" value="' + esc(s.q) + '" placeholder="搜索评价内容 / 用户 / 商品" aria-label="搜索评价">' +
        '<button type="submit" class="input-wrap__btn" aria-label="提交搜索" style="right:20px">' + ico('arrow-right', 15) + '</button></form>' +
        '<select class="select select--sm" style="width:136px" data-act="ar-star" aria-label="按星级筛选">' +
        [['ALL', '全部星级'], ['5', '5 星好评'], ['4', '4 星'], ['LOW', '3 星及以下']].map(function (o) { return '<option value="' + o[0] + '"' + (s.star === o[0] ? ' selected' : '') + '>' + o[1] + '</option>'; }).join('') + '</select>' +
        '<span class="pill-soft">' + ico('shield', 12) + ' 违规评价建议直接隐藏</span></div></div>';

      var rows = cur.length ? cur.map(function (r) {
        var p = UI.product(r.productId);
        return '<tr><td style="min-width:360px"><div class="review-admin-row">' + UI.avatar(r.user.charAt(0), r.color) +
          '<div class="review-admin-row__body"><div class="row gap-2 wrap"><span class="fw-600" style="color:var(--ink-900);font-size:13px">' + esc(r.user) + '</span>' + UI.stars(r.rating) +
          '<span class="tag">' + esc(p ? p.name : '') + '</span><span class="num caption" style="margin-left:auto">' + r.time + '</span></div>' +
          '<div class="review-admin-row__text">' + esc(r.text) + '</div>' +
          (r.imgs.length ? '<div class="review-admin-row__imgs">' + r.imgs.map(function (im) { return '<img src="' + UI.img(im) + '" alt="晒图">'; }).join('') + '</div>' : '') +
          (r.reply ? '<div class="alert alert--brand mt-2" style="padding:7px 10px;font-size:12px">' + ico('headset', 14) + '<div><b>商家回复：</b>' + esc(r.reply) + '</div></div>' : '') +
          '</div></div></td>' +
          '<td>' + '<span class="badge ' + M.reviewStatus[r.status].cls + '"><span class="dot"></span>' + M.reviewStatus[r.status].label + '</span></td>' +
          '<td class="col-num">' + (r.likes || 0) + '</td>' +
          '<td><div class="table-actions">' +
          (r.status === 'PENDING' ? '<button class="link-btn" data-act="ar-set" data-id="' + r.id + '" data-val="VISIBLE">' + ico('check', 14) + '通过</button>' : '') +
          (r.status !== 'HIDDEN' ? '<button class="link-btn muted-link" data-act="ar-set" data-id="' + r.id + '" data-val="HIDDEN">' + ico('eye-off', 14) + '隐藏</button>' : '<button class="link-btn" data-act="ar-set" data-id="' + r.id + '" data-val="VISIBLE">' + ico('eye', 14) + '恢复展示</button>') +
          '<button class="link-btn" data-act="ar-reply" data-id="' + r.id + '">' + ico('message-square', 14) + '回复</button>' +
          '<button class="link-btn danger" data-act="ar-del" data-id="' + r.id + '">' + ico('trash', 14) + '删除</button>' +
          '</div></td></tr>';
      }).join('') : '<tr><td colspan="4"><div class="empty" style="padding:36px 20px"><div class="empty__art" style="width:70px;height:70px;border-radius:22px">' + ico('star', 30) + '</div><h4>没有符合条件的评价</h4><p>试试切换状态标签或清空搜索条件。</p></div></td></tr>';

      var table = '<div class="admin-table-card"><div class="table-scroll"><table class="table"><thead><tr><th>评价内容</th><th>状态</th><th class="col-num">有用数</th><th>操作</th></tr></thead><tbody>' + rows + '</tbody></table></div>' +
        '<div class="admin-table-foot"><span>共 ' + list.length + ' 条评价 · 每页 ' + per + ' 条</span>' + UI.adminPager(list.length, s.page, per, 'ar-page') + '</div></div>';

      var content = '<div class="admin-page-head"><div><h2>评价管理</h2><div class="sub">审核用户评价、维护展示状态并以商家身份回复</div></div>' +
        '<span class="pill-soft">' + ico('alert-triangle', 12) + ' 广告 / 违规内容请及时隐藏</span></div>' + tabs + kpis + toolbar + table;

      return UI.adminShell('reviews', { title: '评价管理', group: '商品与交易' }, content);
    }
  });

  UI.openReviewReply = function (id) {
    var r = M.adminReviews.filter(function (x) { return x.id === id; })[0]; if (!r) return;
    var p = UI.product(r.productId);
    UI.modal({
      title: '回复评价', sub: esc(r.user) + ' 对「' + esc(p ? p.name : '') + '」的评价', size: 'lg',
      body: '<div class="card card-pad-sm bg-soft mb-3" style="border-radius:14px"><div class="row gap-2 mb-2">' + UI.stars(r.rating) + '<span class="caption">' + esc(r.user) + ' · ' + r.time + '</span></div><div style="font-size:13px;color:var(--ink-700);line-height:1.7">' + esc(r.text) + '</div></div>' +
        '<div class="field"><label class="label" for="ar-reply-text">商家回复内容</label><textarea class="textarea" id="ar-reply-text" maxlength="120" placeholder="感谢您的反馈，我们会持续改进…">' + esc(r.reply || '') + '</textarea><div class="hint">回复会公开展示在商品详情页该评价下方，请保持友善与专业</div></div>',
      foot: '<button class="btn btn-ghost" data-close>取消</button><button class="btn btn-primary" data-act="ar-reply-save" data-id="' + r.id + '">' + ico('send', 16) + '发布回复</button>'
    });
  };
})();
