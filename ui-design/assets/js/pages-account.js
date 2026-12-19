/* ============================================================
   页面模板 · 个人中心（资料与偏好 / 收藏 / 评价 / 工单 / 工单详情）
   ============================================================ */
(function () {
  var UI = window.UI, M = window.MOCK, ico = window.icon;
  var esc = UI.esc;

  function nowText() {
    var d = new Date();
    var p = function (n) { return (n < 10 ? '0' : '') + n; };
    return '2026-12-19 ' + p(d.getHours()) + ':' + p(d.getMinutes());
  }
  UI.nowText = nowText;

  UI.accountSide = function (active) {
    var u = M.user;
    var openTickets = M.tickets.filter(function (t) { return t.status === 'OPEN' || t.status === 'IN_PROGRESS'; }).length;
    var nav = [
      ['account-profile', '个人资料与偏好', 'user', 'account-profile.html'],
      ['account-favorites', '我的收藏', 'heart', 'account-favorites.html'],
      ['account-reviews', '我的评价', 'star', 'account-reviews.html'],
      ['account-tickets', '我的工单', 'ticket', 'account-tickets.html']
    ];
    return '<aside class="account-side"><div class="account-side__user">' + UI.avatar(u.avatarText, 'user', 'lg') +
      '<div><div class="account-side__name">' + u.name + '</div><div class="account-side__meta">' + u.level + ' · ' + u.points + ' 积分</div></div></div>' +
      '<nav class="account-nav" aria-label="个人中心导航"><div class="account-nav__title">我的账户</div>' + nav.map(function (n) {
        var badge = n[0] === 'account-tickets' && openTickets ? '<span class="count-badge count-badge--soft">' + openTickets + '</span>' : '';
        if (n[0] === 'account-favorites') badge = '<span class="count-badge count-badge--soft">' + UI.state.favs.length + '</span>';
        return '<a href="' + n[3] + '" class="' + (active === n[0] ? 'is-active' : '') + '">' + ico(n[2], 17) + n[1] + badge + '</a>';
      }).join('') +
      '<div class="account-nav__title" style="margin-top:8px">快捷入口</div>' +
      '<a href="orders.html">' + ico('receipt', 17) + '我的订单</a>' +
      '<a href="assistant.html">' + ico('bot', 17) + 'AI 智能客服</a>' +
      '</nav></aside>';
  };

  UI.accountMain = function (navActive, content) {
    return UI.userHeader(navActive) + '<main class="page"><div class="container">' + content + '</div></main>' + UI.userFooter();
  };

  /* ============ 个人资料与偏好 ============ */
  function profileState() {
    if (!UI.ui.profile) {
      var u = M.user;
      UI.ui.profile = {
        nick: u.nick, email: u.email, gender: u.gender, birthday: u.birthday, bio: u.bio,
        cats: u.prefCats.slice(), prices: u.prefPrices.slice(), brands: u.prefBrands.slice(), times: u.prefTimes.slice(),
        personal: u.settings.personal, newExplore: u.settings.newExplore, emailNotice: u.settings.emailNotice
      };
    }
    return UI.ui.profile;
  }
  UI.profileState = profileState;

  var PRICE_BANDS = ['0-100', '100-300', '300-500', '500-1000', '1000+'];
  var TIME_BANDS = ['工作日 09:00–12:00', '工作日 14:00–18:00', '工作日 20:00–23:00', '周末全天'];

  UI.define('account-profile', {
    type: 'user', title: '个人资料与偏好', route: '/account/profile', nav: 'account-profile',
    notes: [
      { title: '布局与视觉', icon: 'layout', items: ['左侧为 236px 粘性账户导航，右侧为资料与偏好设置主体', '顶部会员信息横幅使用薄荷渐变，突出头像、等级与账户统计', '偏好设置按「品类 / 价格带 / 品牌 / 时段 / 策略开关」分区，分区之间用虚线分隔'] },
      { title: '交互与状态', icon: 'zap', items: ['点击品类、价格带、时段 Chip 可切换选中状态；品牌标签支持回车添加与点 × 删除', '三个推荐策略开关实时切换；底部固定展示「保存修改 / 重置」', '基本资料可编辑昵称、邮箱、性别、生日与简介，保存后同步到右上角用户信息', '收货地址支持新增 / 编辑 / 设为默认 / 删除，均通过弹窗完成'] },
      { title: '演示说明', icon: 'info', text: '偏好设置会即时影响首页推荐理由的说明文案（保存在当前会话内）；地址与资料修改仅保存在本地内存，不会提交服务器。' }
    ],
    render: function () {
      var st = profileState();
      var u = M.user;
      var openTickets = M.tickets.filter(function (t) { return t.status === 'OPEN' || t.status === 'IN_PROGRESS'; }).length;

      var hero = '<div class="profile-hero">' + UI.avatar(u.avatarText, 'user', 'xl') +
        '<div><div class="profile-hero__name">' + u.name + ' <span class="badge badge--brand">' + ico('award', 13) + u.level + '</span></div>' +
        '<div class="profile-hero__meta"><span>' + ico('phone', 13) + ' ' + u.phone + '</span><span>' + ico('mail', 13) + ' ' + u.email + '</span><span>' + ico('calendar', 13) + ' ' + u.joined + ' 加入</span></div></div>' +
        '<div class="profile-hero__stats">' +
        '<div><b>' + M.orders.length + '</b><span>累计订单</span></div>' +
        '<div><b>' + UI.state.favs.length + '</b><span>收藏商品</span></div>' +
        '<div><b>' + UI.fmt(u.points) + '</b><span>可用积分</span></div>' +
        '<div><b>' + u.coupons + '</b><span>优惠券</span></div>' +
        '</div></div>';

      var basic = '<div class="panel mb-4"><div class="panel__head"><h3>' + ico('user', 17) + '基本资料</h3><span class="caption">用于订单、工单与客服联系</span></div>' +
        '<div class="panel__body"><div class="avatar-edit mb-4">' + UI.avatar(u.avatarText, 'user', 'lg') +
        '<div class="avatar-edit__actions"><div class="row gap-2"><button class="btn btn-outline btn-sm" data-act="avatar-change">' + ico('upload', 14) + '更换头像</button>' +
        '<span class="hint">支持 JPG / PNG，建议 200×200 以上（演示环境为 Mock）</span></div></div></div>' +
        '<div class="form-grid">' +
        '<div class="field"><label class="label" for="pf-nick">昵称</label><input class="input" id="pf-nick" data-model="pf-nick" value="' + esc(st.nick) + '" maxlength="16" placeholder="2–16 个字符"></div>' +
        '<div class="field"><label class="label" for="pf-gender">性别</label><select class="select" id="pf-gender" data-model="pf-gender"><option' + (st.gender === '女' ? ' selected' : '') + '>女</option><option' + (st.gender === '男' ? ' selected' : '') + '>男</option><option' + (st.gender === '保密' ? ' selected' : '') + '>保密</option></select></div>' +
        '<div class="field"><label class="label" for="pf-phone">手机号</label><input class="input" id="pf-phone" value="' + u.phone + '" disabled><div class="hint">手机号已实名绑定，如需更换请联系人工客服</div></div>' +
        '<div class="field"><label class="label" for="pf-email">邮箱</label><input class="input" id="pf-email" type="email" data-model="pf-email" value="' + esc(st.email) + '" placeholder="用于接收订单与发票通知"></div>' +
        '<div class="field"><label class="label" for="pf-birth">生日</label><input class="input" id="pf-birth" type="date" data-model="pf-birth" value="' + esc(st.birthday) + '"><div class="hint">生日当月会收到专属券包（演示说明）</div></div>' +
        '<div class="field"><label class="label" for="pf-level">会员等级</label><input class="input" id="pf-level" value="' + u.level + ' · 再消费 ¥' + Math.max(0, 4000 - 2828) + ' 升级金卡" disabled></div>' +
        '<div class="field span-2"><label class="label" for="pf-bio">个人简介</label><textarea class="textarea textarea--sm" id="pf-bio" data-model="pf-bio" maxlength="80" placeholder="介绍一下你的购物偏好，方便 AI 客服更好地理解你">' + esc(st.bio) + '</textarea></div>' +
        '</div></div>' +
        '<div class="panel__foot" style="display:flex;justify-content:flex-end;gap:8px"><button class="btn btn-ghost btn-sm" data-act="profile-reset">重置</button><button class="btn btn-primary btn-sm" data-act="profile-save">' + ico('check', 15) + '保存基本资料</button></div></div>';

      var prefs = '<div class="panel mb-4"><div class="panel__head"><h3>' + ico('sliders', 17) + '推荐偏好设置</h3><span class="badge badge--brand badge--sm">' + ico('sparkles', 12) + '让推荐更懂你</span></div>' +
        '<div class="panel__body">' +
        '<div class="pref-block"><div class="pref-block__head"><h4>' + ico('grid', 15) + '偏好品类 <span class="hint">（已选 ' + st.cats.length + '/8）</span></h4><span class="hint">影响「偏好品类」「冷启动偏好」理由</span></div>' +
        '<div class="chip-select">' + M.cats.map(function (c) {
          var on = st.cats.indexOf(c.id) > -1;
          return '<button class="chip-option' + (on ? ' is-active' : '') + '" data-act="pref-cat" data-id="' + c.id + '">' + ico(c.icon, 15) + c.name + (on ? ico('check', 14) : '') + '</button>';
        }).join('') + '</div></div>' +
        '<div class="pref-block"><div class="pref-block__head"><h4>' + ico('tag', 15) + '常购价格带</h4><span class="hint">可多选，用于过滤明显超出预算的推荐</span></div>' +
        '<div class="chip-select">' + PRICE_BANDS.map(function (p) {
          var on = st.prices.indexOf(p) > -1;
          return '<button class="chip-option' + (on ? ' is-active' : '') + '" data-act="pref-price" data-val="' + p + '">¥' + p + (on ? ico('check', 14) : '') + '</button>';
        }).join('') + '</div></div>' +
        '<div class="pref-block"><div class="pref-block__head"><h4>' + ico('award', 15) + '常购品牌</h4><span class="hint">输入品牌名称后按回车添加，最多 8 个</span></div>' +
        '<div class="tag-input" data-tag-input>' + st.brands.map(function (b) {
          return '<span class="tag-edit">' + esc(b) + '<button type="button" data-act="pref-brand-del" data-val="' + esc(b) + '" aria-label="移除品牌 ' + esc(b) + '">' + ico('close', 11) + '</button></span>';
        }).join('') + '<input type="text" placeholder="' + (st.brands.length ? '继续添加品牌…' : '例如：云听') + '" data-form="pref-brand" aria-label="添加常购品牌"></div></div>' +
        '<div class="pref-block"><div class="pref-block__head"><h4>' + ico('clock', 15) + '活跃时段</h4><span class="hint">用于推送时机与新品探索的时段偏好</span></div>' +
        '<div class="chip-select">' + TIME_BANDS.map(function (t) {
          var on = st.times.indexOf(t) > -1;
          return '<button class="chip-option' + (on ? ' is-active' : '') + '" data-act="pref-time" data-val="' + t + '">' + ico('clock', 14) + t + (on ? ico('check', 14) : '') + '</button>';
        }).join('') + '</div></div>' +
        '<div class="pref-block"><div class="pref-block__head"><h4>' + ico('settings', 15) + '推荐策略开关</h4></div>' +
        '<div class="col gap-3">' +
        '<div class="row-between wrap gap-2"><div><div class="fw-600" style="color:var(--ink-800);font-size:13.5px">个性化推荐</div><div class="hint">基于浏览、收藏、加购与订单行为生成专属推荐；关闭后仅展示热销榜</div></div>' +
        '<label class="switch"><input type="checkbox" data-act="pref-switch" data-key="personal"' + (st.personal ? ' checked' : '') + '><span class="switch__track"></span></label></div>' +
        '<div class="row-between wrap gap-2"><div><div class="fw-600" style="color:var(--ink-800);font-size:13.5px">新品探索</div><div class="hint">在信息流中保留约 12% 的新品与冷门好物，帮助发现更多可能</div></div>' +
        '<label class="switch"><input type="checkbox" data-act="pref-switch" data-key="newExplore"' + (st.newExplore ? ' checked' : '') + '><span class="switch__track"></span></label></div>' +
        '<div class="row-between wrap gap-2"><div><div class="fw-600" style="color:var(--ink-800);font-size:13.5px">降价与补货提醒</div><div class="hint">收藏商品降价或有货时，通过站内信与邮箱提醒你</div></div>' +
        '<label class="switch"><input type="checkbox" data-act="pref-switch" data-key="emailNotice"' + (st.emailNotice ? ' checked' : '') + '><span class="switch__track"></span></label></div>' +
        '</div></div>' +
        '<div class="alert alert--brand mt-4">' + ico('info', 17) + '<div>当前偏好将影响推荐理由中的 <b>偏好品类、冷启动偏好、新品探索</b> 三类；保存后首页「为你推荐」的偏好标签会同步更新。</div></div>' +
        '</div>' +
        '<div class="panel__foot" style="display:flex;justify-content:space-between;gap:8px;flex-wrap:wrap"><span class="note">偏好数据仅用于生成推荐理由，可随时修改或关闭。</span>' +
        '<div class="row gap-2"><button class="btn btn-ghost btn-sm" data-act="pref-reset">恢复默认</button><button class="btn btn-primary btn-sm" data-act="pref-save">' + ico('check', 15) + '保存偏好设置</button></div></div></div>';

      var addrs = '<div class="panel"><div class="panel__head"><h3>' + ico('map-pin', 17) + '收货地址</h3><button class="btn btn-outline btn-sm" data-act="addr-modal">' + ico('plus', 14) + '新增地址</button></div>' +
        '<div class="panel__body"><div class="addr-manage-grid">' + M.addresses.map(function (a) {
          return '<div class="addr-manage' + (a.isDefault ? ' is-default' : '') + '"><div class="addr-manage__top"><span class="addr-manage__name">' + esc(a.name) + '</span><span class="num muted fs-12">' + esc(a.phone) + '</span>' +
            (a.isDefault ? '<span class="badge badge--brand badge--sm">默认地址</span>' : '') + (a.tag ? '<span class="tag">' + esc(a.tag) + '</span>' : '') + '</div>' +
            '<div class="addr-manage__text">' + esc(a.region) + '<br>' + esc(a.detail) + '</div>' +
            '<div class="addr-manage__ops">' + (!a.isDefault ? '<button class="link-btn" data-act="addr-default" data-id="' + a.id + '">设为默认</button>' : '<span class="mini-note">' + ico('check-circle', 14) + '默认收货地址</span>') +
            '<button class="link-btn" data-act="addr-edit" data-id="' + a.id + '">' + ico('edit', 14) + '编辑</button>' +
            (M.addresses.length > 1 && !a.isDefault ? '<button class="link-btn danger" data-act="addr-del" data-id="' + a.id + '">' + ico('trash', 14) + '删除</button>' : '') +
            '</div></div>';
        }).join('') +
        '<button class="addr-add-card" data-act="addr-modal"><span class="icon-wrap">' + ico('plus', 19) + '</span><span>新增收货地址</span><span class="hint">最多可保存 10 个地址</span></button>' +
        '</div></div></div>';

      var content = '<div class="account-layout">' + UI.accountSide('account-profile') +
        '<div class="account-main"><div class="account-head"><div><h2>个人资料与偏好</h2><p>完善资料与偏好设置，让每一条推荐理由都更贴近你的真实需求</p></div>' +
        '<span class="pill-soft">' + ico('shield', 12) + ' 资料仅用于演示</span></div>' +
        hero + basic + prefs + addrs + '</div></div>';

      return UI.accountMain('account-profile', content);
    }
  });

  /* 地址弹窗（新增 / 编辑） */
  UI.openAddrModal = function (editId) {
    var a = editId ? M.addresses.filter(function (x) { return x.id === editId; })[0] : null;
    var body = '<div class="form-grid">' +
      '<div class="field"><label class="label" for="ad-name">收货人 <span class="req">*</span></label><input class="input" id="ad-name" value="' + esc(a ? a.name : '') + '" placeholder="请输入收货人姓名"></div>' +
      '<div class="field"><label class="label" for="ad-phone">手机号 <span class="req">*</span></label><input class="input" id="ad-phone" value="' + esc(a ? a.phone : '') + '" placeholder="11 位手机号"></div>' +
      '<div class="field span-2"><label class="label" for="ad-region">所在地区 <span class="req">*</span></label><input class="input" id="ad-region" value="' + esc(a ? a.region : '') + '" placeholder="例如：浙江省 杭州市 西湖区"></div>' +
      '<div class="field span-2"><label class="label" for="ad-detail">详细地址 <span class="req">*</span></label><input class="input" id="ad-detail" value="' + esc(a ? a.detail : '') + '" placeholder="街道、门牌号、楼栋与房间号"></div>' +
      '<div class="field"><label class="label" for="ad-tag">地址标签</label><select class="select" id="ad-tag"><option' + (!a || a.tag === '家' ? ' selected' : '') + '>家</option><option' + (a && a.tag === '公司' ? ' selected' : '') + '>公司</option><option' + (a && a.tag === '家人' ? ' selected' : '') + '>家人</option><option' + (a && a.tag === '学校' ? ' selected' : '') + '>学校</option></select></div>' +
      '<div class="field" style="justify-content:flex-end"><label class="check" style="height:42px"><input type="checkbox" id="ad-default"' + (!a || a.isDefault ? ' checked' : '') + '><span class="check__box">' + ico('check', 12) + '</span></label></div>' +
      '</div>';
    UI.modal({
      title: a ? '编辑收货地址' : '新增收货地址', sub: '保存后可在结算页直接选择该地址',
      body: body,
      foot: '<button class="btn btn-ghost" data-close>取消</button><button class="btn btn-primary" data-act="addr-save" data-id="' + (a ? a.id : '') + '">' + ico('check', 16) + '保存地址</button>'
    });
  };

  /* ============ 我的收藏 ============ */
  UI.define('account-favorites', {
    type: 'user', title: '我的收藏', route: '/account/favorites', nav: 'account-favorites',
    notes: [
      { title: '布局与视觉', icon: 'layout', items: ['复用个人中心左侧导航与右侧内容区布局', '顶部标题与说明之后是「全部收藏 / 已降价 / 即将售罄」胶囊筛选与商品网格', '商品卡复用首页卡片，并固定展示推荐理由与库存状态'] },
      { title: '交互与状态', icon: 'zap', items: ['点击卡片右上角爱心可取消收藏并将卡片从列表移除，数量实时更新', '「加入购物车」会更新购物车角标并弹出提示', '筛选结果为空或全部取消收藏时展示对应的空状态', '支持通过「清空失效收藏」批量移除已下架或售罄商品'] },
      { title: 'Mock 交互', icon: 'info', text: '收藏状态与首页、商品详情页共享同一份本地状态并在浏览器中持久化，刷新后仍会保留。' }
    ],
    render: function () {
      var f = UI.ui.favFilter || (UI.ui.favFilter = 'all');
      var favs = UI.state.favs.map(UI.product).filter(Boolean);
      var counts = { all: favs.length, drop: favs.filter(function (p) { return p.origin > p.price; }).length, low: favs.filter(function (p) { return p.stock > 0 && p.stock <= 20; }).length };
      var list = favs.filter(function (p) {
        if (f === 'drop') return p.origin > p.price;
        if (f === 'low') return p.stock > 0 && p.stock <= 20;
        return true;
      });
      var invalidCount = favs.filter(function (p) { return p.stock <= 0 || p.status !== 'ON'; }).length;

      var tabs = '<div class="row-between wrap gap-3 mb-4"><div class="pill-tabs">' +
        '<button class="pill-tab' + (f === 'all' ? ' is-active' : '') + '" data-act="fav-filter" data-val="all">' + ico('heart', 14) + '全部收藏 ' + counts.all + '</button>' +
        '<button class="pill-tab' + (f === 'drop' ? ' is-active' : '') + '" data-act="fav-filter" data-val="drop">' + ico('trend-down', 14) + '已降价 ' + counts.drop + '</button>' +
        '<button class="pill-tab' + (f === 'low' ? ' is-active' : '') + '" data-act="fav-filter" data-val="low">' + ico('flame', 14) + '即将售罄 ' + counts.low + '</button></div>' +
        (invalidCount ? '<button class="btn btn-ghost btn-sm" data-act="fav-clear-invalid">' + ico('trash', 15) + '清空失效收藏（' + invalidCount + '）</button>' : '<span class="pill-soft">' + ico('sparkles', 12) + ' 收藏行为会提升相似推荐的权重</span>') + '</div>';

      var grid = list.length ? '<div class="p-grid">' + list.map(function (p) { return UI.productCard(p, { showReason: true }); }).join('') + '</div>' :
        '<div class="panel"><div class="empty"><div class="empty__art">' + ico('heart', 40) + '</div><h4>' + (favs.length ? '这个筛选下暂时没有商品' : '还没有收藏任何商品') + '</h4><p>逛逛为你推荐的商品，点击卡片右上角的爱心就可以收藏到这里。</p>' +
        '<div class="row gap-2 mt-2"><a class="btn btn-primary btn-sm" href="home.html">看看为你推荐</a><a class="btn btn-outline btn-sm" href="products.html">全部商品</a></div></div></div>';

      var content = '<div class="account-layout">' + UI.accountSide('account-favorites') +
        '<div class="account-main"><div class="account-head"><div><h2>我的收藏</h2><p>共 ' + favs.length + ' 件收藏 · 收藏、浏览与加购都会成为推荐理由的依据</p></div>' +
        '<a class="btn btn-outline btn-sm" href="products.html">' + ico('search', 15) + '发现更多好物</a></div>' + tabs + grid + '</div></div>';
      return UI.accountMain('account-favorites', content);
    }
  });

  /* ============ 我的评价 ============ */
  UI.openReviewModal = function (opts) {
    opts = opts || {};
    var p = UI.product(opts.pid); if (!p) return;
    var edit = opts.editId ? M.myReviews.done.filter(function (r) { return r.id === opts.editId; })[0] : null;
    var rating = edit ? edit.rating : 5;
    var starsHtml = '';
    for (var i = 1; i <= 5; i++) starsHtml += '<button type="button" class="ai-act" data-act="rv-star" data-v="' + i + '" aria-label="' + i + ' 星" style="width:36px;height:36px">' + ico('star', 26, i <= rating ? 'icon--star-on' : 'icon--star-off') + '</button>';
    var body = '<div class="row gap-3 card-pad-sm bg-soft" style="border-radius:14px;margin-bottom:14px">' +
      '<span class="order-item-row__img" style="width:56px;height:52px"><img src="' + UI.img(p.img) + '" alt="' + esc(p.name) + '"></span>' +
      '<div class="grow"><div class="fw-600" style="color:var(--ink-900)">' + esc(p.name) + '</div><div class="caption">' + esc(p.brand) + ' · ' + esc(p.subcat) + ' · ' + UI.money(p.price, 'price--sm') + '</div></div></div>' +
      '<div class="field"><span class="label">商品评分</span><div class="row gap-1" data-rv-stars data-v="' + rating + '">' + starsHtml + '<span class="caption" style="margin-left:8px" data-rv-text>' + ['', '很差', '一般', '还行', '满意', '非常满意'][rating] + '</span></div></div>' +
      '<div class="field mt-3"><label class="label" for="rv-text">评价内容 <span class="req">*</span></label><textarea class="textarea" id="rv-text" maxlength="200" placeholder="说说商品的质量、使用感受或建议，帮助其他用户做决定">' + esc(edit ? edit.text : '') + '</textarea><div class="hint" style="text-align:right">最多 200 字</div></div>' +
      '<div class="field mt-3"><span class="label">添加图片</span><button type="button" class="dropzone" data-act="rv-upload">' +
      '<span class="dropzone__icon">' + ico('image', 20) + '</span><b style="font-size:13px;color:var(--ink-700)">点击上传晒图</b><span class="hint">最多 3 张，每张不超过 5MB（演示环境为 Mock）</span></button></div>' +
      '<label class="check mt-3"><input type="checkbox" id="rv-anon"' + (edit && edit.anonymous ? ' checked' : '') + '><span class="check__box">' + ico('check', 12) + '</span>使用匿名昵称展示</label>';
    UI.modal({
      title: edit ? '编辑评价' : '评价商品', sub: '真实评价会展示在商品详情页，并影响商品口碑分', size: 'lg', body: body,
      foot: '<button class="btn btn-ghost" data-close>取消</button><button class="btn btn-primary" data-act="review-submit" data-pid="' + p.id + '" data-edit="' + (edit ? edit.id : '') + '">' + ico('send', 16) + (edit ? '保存修改' : '发布评价') + '</button>'
    });
    UI.ui.rvStar = rating;
  };

  UI.define('account-reviews', {
    type: 'user', title: '我的评价', route: '/account/reviews', nav: 'account-reviews',
    notes: [
      { title: '布局与视觉', icon: 'layout', items: ['顶部为数据概览（待评价 / 已评价 / 获得有用数）与「待评价 / 已评价」标签页', '待评价卡片展示订单内商品与规格，右侧直接给出「去评价」按钮', '已评价卡片展示评分、正文、晒图、商家回复与状态徽标'] },
      { title: '交互与状态', icon: 'zap', items: ['「去评价」打开评价弹窗，可点选 1–5 星、填写正文、上传晒图（Mock）与匿名开关', '发布后待评价数量减少、已评价新增一条并可继续编辑或删除', '删除评价前弹出二次确认，避免误操作'] },
      { title: 'Mock 交互', icon: 'info', text: '评价数据保存在内存中，操作会即时刷新当前页面；晒图上传为纯前端演示，不会读取真实文件。' }
    ],
    render: function () {
      var st = UI.ui.rv || (UI.ui.rv = { tab: 'pending' });
      var pend = M.myReviews.pending, done = M.myReviews.done;
      var likes = done.reduce(function (s, r) { return s + (r.likes || 0); }, 0);

      var stats = '<div class="grid-3 mb-4">' +
        '<div class="stat-card"><div class="stat-card__top"><span class="stat-card__label">待评价</span><span class="stat-card__icon stat-card__icon--yellow">' + ico('edit', 19) + '</span></div><div class="stat-card__value">' + pend.length + '<small>件</small></div><div class="stat-card__foot">确认收货后 30 天内可评价</div></div>' +
        '<div class="stat-card"><div class="stat-card__top"><span class="stat-card__label">已评价</span><span class="stat-card__icon">' + ico('star', 19) + '</span></div><div class="stat-card__value">' + done.length + '<small>条</small></div><div class="stat-card__foot">平均评分 <b class="num" style="color:var(--ink-800)">' + (done.length ? (done.reduce(function (s, r) { return s + r.rating; }, 0) / done.length).toFixed(1) : '—') + '</b></div></div>' +
        '<div class="stat-card"><div class="stat-card__top"><span class="stat-card__label">获得有用</span><span class="stat-card__icon stat-card__icon--green">' + ico('thumbs-up', 19) + '</span></div><div class="stat-card__value">' + likes + '<small>次</small></div><div class="stat-card__foot">优质评价会展示在商品详情页</div></div></div>';

      var tabs = '<div class="tabs mb-4" style="margin-bottom:16px">' +
        '<button class="tab' + (st.tab === 'pending' ? ' is-active' : '') + '" data-act="rv-tab" data-tab="pending">' + ico('edit', 15) + '待评价<span class="count">' + pend.length + '</span></button>' +
        '<button class="tab' + (st.tab === 'done' ? ' is-active' : '') + '" data-act="rv-tab" data-tab="done">' + ico('star', 15) + '已评价<span class="count">' + done.length + '</span></button></div>';

      var body = '';
      if (st.tab === 'pending') {
        body = pend.length ? pend.map(function (it) {
          var p = UI.product(it.productId), o = M.orders.filter(function (x) { return x.id === it.orderId; })[0];
          return '<div class="order-card"><div class="order-card__head"><span class="order-card__no">订单号 ' + (o ? o.no : '') + '</span><span class="badge badge--yellow">待评价</span><span class="order-card__time">签收 / 完成时间 ' + it.date + '</span></div>' +
            '<div class="order-card__body"><div class="order-card__items"><span class="order-thumb" style="width:64px;height:58px"><img src="' + UI.img(p.img) + '" alt="' + esc(p.name) + '"></span>' +
            '<div class="order-card__iteminfo"><div class="order-card__itemname" style="max-width:340px">' + esc(p.name) + '</div><div class="order-card__itemsum">' + esc(it.spec) + ' · 商品单价 ' + UI.money(p.price, 'price--sm') + '</div></div></div>' +
            '<div class="order-card__actions"><a class="btn btn-sm btn-ghost" href="product-detail.html?id=' + p.id + '">查看商品</a>' +
            '<button class="btn btn-sm btn-primary" data-act="review-write" data-pid="' + p.id + '" data-order="' + it.orderId + '">' + ico('edit', 14) + '去评价</button></div></div>' +
            '<div class="order-card__foot"><span class="order-card__hint">' + ico('info', 14) + '认真评价可获得 20 积分，优质评价还有机会被展示在商品详情页</span></div></div>';
        }).join('') : '<div class="panel"><div class="empty"><div class="empty__art">' + ico('check-circle', 40) + '</div><h4>所有订单都已评价</h4><p>感谢你的认真分享，你的评价会帮助更多用户做出选择。</p><button class="btn btn-outline btn-sm mt-2" data-act="rv-tab" data-tab="done">查看已评价</button></div></div>';
      } else {
        body = done.length ? done.map(function (r) {
          var p = UI.product(r.productId);
          return '<div class="order-card"><div class="order-card__head"><span class="order-card__no">' + p.brand + ' · ' + p.subcat + '</span><span class="badge badge--green">' + r.status + '</span>' +
            (r.anonymous ? '<span class="badge badge--gray">' + ico('eye-off', 12) + '匿名展示</span>' : '') + '<span class="order-card__time">' + r.date + ' 发布</span></div>' +
            '<div class="order-card__body" style="align-items:flex-start;gap:14px"><a class="order-thumb" href="product-detail.html?id=' + p.id + '"><img src="' + UI.img(p.img) + '" alt="' + esc(p.name) + '"></a>' +
            '<div class="grow"><div class="row-between wrap gap-2"><a class="fw-600" style="color:var(--ink-900)" href="product-detail.html?id=' + p.id + '">' + esc(p.name) + '</a>' + UI.money(p.price, 'price--sm') + '</div>' +
            '<div class="row gap-2 mt-2 wrap">' + UI.stars(r.rating) + '<span class="caption">' + r.rating + '.0 分 · ' + esc(r.spec) + '</span></div>' +
            '<div class="review-item__text mt-2">' + esc(r.text) + '</div>' +
            (r.imgs && r.imgs.length ? '<div class="review-item__imgs">' + r.imgs.map(function (im) { return '<span class="ri"><img src="' + UI.img(im) + '" alt="晒图"></span>'; }).join('') + '</div>' : '') +
            (r.reply ? '<div class="alert alert--brand mt-3" style="padding:9px 12px">' + ico('headset', 16) + '<div><b>商家回复：</b>' + esc(r.reply) + '</div></div>' : '') +
            '<div class="row gap-3 mt-3 wrap"><button class="link-btn muted-link" data-act="like-review">' + ico('thumbs-up', 14) + ' 有用 ' + (r.likes || 0) + '</button>' +
            '<button class="link-btn" data-act="review-edit" data-id="' + r.id + '">' + ico('edit', 14) + '编辑</button>' +
            '<button class="link-btn danger" data-act="review-del" data-id="' + r.id + '">' + ico('trash', 14) + '删除</button></div></div></div></div>';
        }).join('') : '<div class="panel"><div class="empty"><div class="empty__art">' + ico('message-square', 40) + '</div><h4>还没有发布过评价</h4><p>完成订单后，在「待评价」里写下你的真实体验吧。</p><button class="btn btn-primary btn-sm mt-2" data-act="rv-tab" data-tab="pending">去评价</button></div></div>';
      }

      var content = '<div class="account-layout">' + UI.accountSide('account-reviews') +
        '<div class="account-main"><div class="account-head"><div><h2>我的评价</h2><p>分享真实体验，帮助其他用户做决定，也让推荐更懂你</p></div></div>' + stats + tabs + body + '</div></div>';
      return UI.accountMain('account-reviews', content);
    }
  });

  /* ============ 工单（列表 + 详情共用） ============ */
  function tkState(initId) {
    if (!UI.ui.tk) UI.ui.tk = { filter: 'ALL', activeId: initId || 't1' };
    return UI.ui.tk;
  }

  function renderTickets(mode) {
    var idParam = UI.param('id');
    var st = tkState(idParam || (mode === 'detail' ? 't1' : 't1'));
    if (mode === 'detail' && idParam) st.activeId = idParam;
    if (!M.tickets.some(function (t) { return t.id === st.activeId; })) st.activeId = M.tickets.length ? M.tickets[0].id : '';
    var filters = [['ALL', '全部'], ['OPEN', '待处理'], ['IN_PROGRESS', '处理中'], ['RESOLVED', '已解决'], ['CLOSED', '已关闭']];
    var list = M.tickets.filter(function (t) { return st.filter === 'ALL' || t.status === st.filter; });
    var active = M.tickets.filter(function (t) { return t.id === st.activeId; })[0];

    var head = '<div class="page-title-row"><div><h1>' + (mode === 'detail' ? '工单详情' : '我的工单') + '</h1><div class="sub">' + (mode === 'detail' ? '查看工单处理进度、与客服留言沟通，并回顾 AI 会话摘要' : '由 AI 客服草稿确认或人工创建的售后 / 咨询工单，进度全程可追踪') + '</div></div>' +
      '<button class="btn btn-primary btn-sm" data-act="ticket-new">' + ico('plus', 15) + '新建工单</button></div>';

    var fbtn = '<div class="filter-pills mb-4">' + filters.map(function (f) {
      var c = f[0] === 'ALL' ? M.tickets.length : M.tickets.filter(function (t) { return t.status === f[0]; }).length;
      return '<button class="pill' + (st.filter === f[0] ? ' is-active' : '') + '" data-act="tk-filter" data-val="' + f[0] + '">' + f[1] + '<span class="count">' + c + '</span></button>';
    }).join('') + '<span class="pill-soft" style="margin-left:auto">' + ico('bot', 12) + ' 支持由 AI 草稿确认创建</span></div>';

    var listHtml = '<div class="ticket-list">' + (list.length ? list.map(function (t) {
      var pr = M.ticketPriority[t.priority] || { label: '', cls: 'badge--gray' };
      var last = t.messages[t.messages.length - 1];
      return '<button class="ticket-card' + (t.id === st.activeId ? ' is-active' : '') + '" data-act="tk-select" data-id="' + t.id + '">' +
        '<div class="ticket-card__top">' + UI.ticketBadge(t.status) + '<span class="tag">' + esc(t.type) + '</span>' + (t.priority === 'HIGH' ? '<span class="badge ' + pr.cls + ' badge--sm">高优先级</span>' : '') +
        '<span class="ticket-card__no">' + t.no + '</span></div>' +
        '<div class="ticket-card__subject">' + esc(t.subject) + '</div>' +
        '<div class="ticket-card__desc">' + esc(t.desc) + '</div>' +
        '<div class="ticket-card__foot">' + (t.fromAI ? '<span class="badge badge--sky badge--sm">' + ico('bot', 11) + ' AI 摘要</span>' : '<span class="badge badge--gray badge--sm">人工创建</span>') +
        '<span>' + t.messages.length + ' 条消息</span><span class="time">' + t.updatedAt.slice(5) + '</span></div></button>';
    }).join('') : '<div class="panel"><div class="empty" style="padding:32px 16px"><div class="empty__art" style="width:70px;height:70px;border-radius:22px">' + ico('ticket', 30) + '</div><h4>没有该状态的工单</h4><p>切换到其他状态，或新建一张工单。</p></div></div>') + '</div>';

    var threadHtml;
    if (!active) {
      threadHtml = '<div class="ticket-thread"><div class="empty" style="padding:70px 24px"><div class="empty__art">' + ico('message-square', 40) + '</div><h4>选择左侧工单查看详情</h4><p>或者点击右上角「新建工单」描述你遇到的问题。</p></div></div>';
    } else {
      var msgs = active.messages.map(function (m) {
        var me = m.from === 'user';
        return '<div class="ticket-msg' + (me ? ' ticket-msg--me' : '') + '">' +
          '<span class="ticket-msg__avatar ' + (me ? 'ticket-msg__avatar--me' : 'ticket-msg__avatar--admin') + '">' + (me ? '满' : '禾') + '</span>' +
          '<div class="ticket-msg__body"><div class="ticket-msg__meta">' + (me ? '' : '<span class="badge badge--sky badge--sm">客服</span>') + '<b>' + esc(me ? '我（' + m.name + '）' : m.name) + '</b><span class="num">' + m.time + '</span></div>' +
          '<div class="ticket-msg__bubble">' + esc(m.text) + '</div></div></div>';
      }).join('');

      var origin = active.snapshot ? '<div class="ticket-origin"><div class="ticket-origin__label">' + ico('bot', 14) + 'AI 会话摘要与引用（工单来源）</div>' + esc(active.snapshot) + '</div>' : '';
      var foot;
      if (active.status === 'CLOSED') {
        foot = '<div class="ticket-thread__foot"><div class="ticket-closed-bar">' + ico('lock', 15) + '工单已关闭。如问题仍未解决，请新建工单或联系 AI 智能客服。</div></div>';
      } else {
        var closedInfo = active.status === 'RESOLVED' ? '<div class="ticket-closed-bar" style="margin-bottom:10px;background:var(--green-50);color:var(--green-700);border-color:var(--green-100)">' + ico('check-circle', 15) + '客服已将工单标记为「已解决」。如仍有疑问，可以继续留言或重新打开。</div>' : '';
        foot = '<div class="ticket-thread__foot">' + closedInfo + '<div class="ai-composer"><textarea data-model="tk-reply" placeholder="输入留言内容，客服会在 12 小时内回复…" rows="2" aria-label="工单留言"></textarea>' +
          '<div class="ai-composer__foot"><span class="ai-composer__hint">' + ico('info', 13) + '按 Ctrl + Enter 发送 · 演示环境会自动模拟一条客服回复</span>' +
          '<div class="row gap-2"><button class="btn btn-ghost btn-sm" data-act="ticket-close" data-id="' + active.id + '">' + ico('check-circle', 14) + '关闭工单</button>' +
          '<button class="ai-composer__send" data-act="ticket-send" data-id="' + active.id + '" aria-label="发送留言">' + ico('send', 17) + '</button></div></div></div></div>';
      }

      threadHtml = '<div class="ticket-thread" id="ticket-thread">' +
        '<div class="ticket-thread__head"><div class="ticket-admin-head"><div><h3>' + esc(active.subject) + '</h3>' +
        '<div class="ticket-thread__meta">' + UI.ticketBadge(active.status) + '<span class="tag">' + esc(active.type) + '</span>' +
        (active.priority === 'HIGH' ? '<span class="badge ' + M.ticketPriority.HIGH.cls + ' badge--sm">' + ico('alert-triangle', 11) + ' 高优先级</span>' : '') +
        '<span class="mono">' + active.no + '</span>' + (active.orderNo ? '<a class="link-btn" href="order-detail.html" style="font-size:12px">' + ico('receipt', 13) + '关联订单 ' + active.orderNo + '</a>' : '') + '</div></div>' +
        '<div class="ticket-user-card">' + UI.avatar('满', 'user', 'sm') + '<div><div class="fw-600" style="font-size:12.5px;color:var(--ink-800)">' + M.user.name + '</div><div class="caption">' + M.user.phone + '</div></div></div></div></div>' +
        '<div class="ticket-thread__body">' + origin + msgs + '</div>' + foot + '</div>';
    }

    var layout = mode === 'detail' ?
      '<div class="ticket-layout" style="grid-template-columns:300px minmax(0,1fr)"><div><div class="card-title-row"><h3 style="font-size:14px">切换工单</h3><span class="caption">共 ' + M.tickets.length + ' 张</span></div>' + listHtml + '</div>' + threadHtml + '</div>' :
      '<div class="ticket-layout"><div>' + listHtml + '</div>' + threadHtml + '</div>';

    var content = (mode === 'detail' ? UI.crumbs([{ label: '首页', href: 'home.html' }, { label: '我的工单', href: 'account-tickets.html' }, { label: active ? active.no : '工单详情' }]) : '') + head + fbtn + layout;
    return UI.accountMain('account-tickets', content);
  }

  UI.openTicketModal = function () {
    var typeOpts = M.ticketTypes.map(function (t) { return '<option>' + t + '</option>'; }).join('');
    var orderOpts = '<option value="">不关联订单</option>' + M.orders.map(function (o) { return '<option value="' + o.no + '">' + o.no + ' · ' + (M.orderStatus[o.status] || {}).label + '</option>'; }).join('');
    var body = '<div class="form-grid">' +
      '<div class="field span-2"><label class="label" for="tk-subject">问题标题 <span class="req">*</span></label><input class="input" id="tk-subject" maxlength="40" placeholder="用一句话描述你遇到的问题，例如：耳机右耳偶发断连"></div>' +
      '<div class="field"><label class="label" for="tk-type">工单类型 <span class="req">*</span></label><select class="select" id="tk-type">' + typeOpts + '</select></div>' +
      '<div class="field"><label class="label" for="tk-priority">优先级</label><select class="select" id="tk-priority"><option value="NORMAL">普通</option><option value="HIGH">高（影响正常使用）</option><option value="LOW">低（咨询类）</option></select></div>' +
      '<div class="field span-2"><label class="label" for="tk-order">关联订单</label><select class="select" id="tk-order">' + orderOpts + '</select></div>' +
      '<div class="field span-2"><label class="label" for="tk-desc">问题描述 <span class="req">*</span></label><textarea class="textarea" id="tk-desc" maxlength="300" placeholder="请描述问题现象、出现时间以及你已经尝试过的处理方式，便于客服更快定位"></textarea></div>' +
      '</div><div class="alert alert--info mt-3">' + ico('info', 17) + '<div>提交后工单状态为「待处理」，客服通常会在 12 小时内回复；你也可以在 AI 智能客服中生成工单草稿再确认提交。</div></div>';
    UI.modal({
      title: '新建工单', sub: '描述你遇到的问题，我们会尽快为你处理', size: 'lg', body: body,
      foot: '<button class="btn btn-ghost" data-close>取消</button><button class="btn btn-primary" data-act="ticket-create">' + ico('send', 16) + '提交工单</button>'
    });
  };

  UI.define('account-tickets', {
    type: 'user', title: '我的工单', route: '/account/tickets', nav: 'account-tickets',
    notes: [
      { title: '布局与视觉', icon: 'layout', items: ['左侧 350px 工单列表 + 右侧对话线程，适合快速切换与连续沟通', '工单卡片包含状态、类型、高优先级标记、编号、标题、摘要与消息数', '对话区顶部展示 AI 会话摘要，明确工单的上下文来源'] },
      { title: '交互与状态', icon: 'zap', items: ['顶部状态胶囊可按待处理 / 处理中 / 已解决 / 已关闭筛选', '点击左侧卡片切换右侧线程；已关闭工单不再显示输入框', '发送留言后工单进入「处理中」，约 1 秒后自动出现一条模拟客服回复', '「关闭工单」会立即将状态更新为已关闭并展示关闭提示条'] },
      { title: 'Mock 交互', icon: 'info', text: '支持通过右上角「新建工单」创建新工单；所有工单数据保存在浏览器本地存储中。' }
    ],
    render: function () { return renderTickets('list'); }
  });

  UI.define('ticket-detail', {
    type: 'user', title: '工单详情', route: '/account/tickets/:id', nav: 'ticket-detail',
    notes: [
      { title: '页面定位', icon: 'ticket', items: ['独立路由 /account/tickets/:id，用于直接打开或分享某一张工单', '保留左侧精简的「切换工单」列表，右侧聚焦当前工单的完整对话', '与「我的工单」共用状态流转逻辑，数据完全一致'] },
      { title: '交互与状态', icon: 'zap', items: ['支持通过 ?id=t2 等参数定位具体工单，默认展示 t1', '工单关闭或解决后展示对应的提示条与后续操作引导', '客服回复会同步更新时间与状态，并反映在左侧列表中'] },
      { title: '演示说明', icon: 'info', text: '工单快照与对话均为 Mock 数据，用于展示 AI 草稿转工单、人工跟进与关闭的完整闭环。' }
    ],
    render: function () { return renderTickets('detail'); }
  });
})();
