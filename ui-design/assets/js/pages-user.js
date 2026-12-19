/* ============================================================
   页面模板 · 用户端（登录 / 注册 / 首页 / 商品列表 / 商品详情）
   ============================================================ */
(function () {
  var UI = window.UI, M = window.MOCK, ico = window.icon;
  var esc = UI.esc;

  /* ============ 登录 ============ */
  UI.define('login', {
    type: 'auth', title: '登录', route: '/login', nav: 'login',
    notes: [
      { title: '布局与视觉', icon: 'layout', items: ['左侧品牌视觉区展示可解释推荐、AI 客服与售后保障三项核心能力', '右侧为单一任务登录表单，主按钮使用青绿→天空蓝渐变', '背景使用薄荷色渐变与两处柔和光斑，无深色块与紫色、橙色'] },
      { title: '交互与状态', icon: 'zap', items: ['输入框聚焦时出现青绿描边光晕；密码可点击眼睛图标切换显示', '空提交或格式错误时输入框变红并显示字段级错误提示', '点击「演示账号快捷登录」可直接以普通用户或管理员身份进入对应端'] },
      { title: '演示说明', icon: 'info', text: '演示环境不校验真实密码，任何符合格式的输入都可以登录；快捷登录按钮用于在设计稿中快速体验不同角色。' }
    ],
    render: function () {
      return '<div class="auth-page">' +
        '<section class="auth-visual">' +
        '<div class="auth-visual__inner">' + UI.brand('home.html') +
        '<h1 class="auth-visual__title">每一次推荐，<br>都有<em>可以解释</em>的理由。</h1>' +
        '<p class="auth-visual__desc">拾光优选基于 SpringBoot + Vue 构建，把「猜你喜欢」变成「懂你喜欢」。登录后即可查看专属推荐、收藏、订单与 AI 智能客服。</p>' +
        '<div class="auth-feature-list">' +
        '<div class="auth-feature"><span class="auth-feature__icon">' + ico('target', 17) + '</span><div><b>可解释的个性化推荐</b><span>每条推荐都附带「相似行为」「偏好品类」等理由标签，拒绝黑盒</span></div></div>' +
        '<div class="auth-feature"><span class="auth-feature__icon">' + ico('bot', 17) + '</span><div><b>有温度的 AI 智能客服</b><span>支持商品咨询、政策问答、订单查询，并可一键生成售后工单草稿</span></div></div>' +
        '<div class="auth-feature"><span class="auth-feature__icon">' + ico('shield', 17) + '</span><div><b>安心购物与透明售后</b><span>7 天无理由退货、15 天质量问题换货，工单进度全程可查</span></div></div>' +
        '</div></div>' +
        '<div class="auth-visual__quote">' +
        '<span class="avatar-group"><span class="avatar avatar--user">满</span><span class="avatar avatar--sky">周</span><span class="avatar avatar--green">陈</span><span class="avatar avatar--yellow">苏</span></span>' +
        '<span>已有 <b style="color:var(--ink-800)">5,286</b> 位用户在这里找到心仪好物</span></div>' +
        '</section>' +
        '<section class="auth-panel"><div class="auth-card">' +
        '<div class="auth-card__head"><h1>欢迎回来</h1><p>登录你的拾光优选账号，继续发现适合你的好物。</p></div>' +
        '<form class="auth-form" data-form="login" novalidate>' +
        '<div class="field"><label class="label" for="login-phone">手机号 / 邮箱</label>' +
        '<div class="input-wrap">' + ico('user', 17) + '<input class="input" id="login-phone" name="phone" type="text" placeholder="请输入手机号或邮箱" autocomplete="username" value="13800006621"></div>' +
        '<div class="field-error" data-err="phone" hidden></div></div>' +
        '<div class="field"><label class="label" for="login-pwd">密码</label>' +
        '<div class="input-wrap">' + ico('lock', 17) + '<input class="input" id="login-pwd" name="password" type="password" placeholder="请输入登录密码" autocomplete="current-password" value="shiguang123" style="padding-right:44px">' +
        '<button type="button" class="input-wrap__btn" data-act="toggle-pwd" data-target="login-pwd" aria-label="显示或隐藏密码">' + ico('eye', 17) + '</button></div>' +
        '<div class="field-error" data-err="password" hidden></div></div>' +
        '<div class="auth-form__row"><label class="check"><input type="checkbox" name="remember" checked><span class="check__box">' + ico('check', 12) + '</span>记住我</label>' +
        '<button type="button" class="auth-link" data-act="forgot-pwd">忘记密码？</button></div>' +
        '<button class="btn btn-primary btn-lg btn-block auth-submit" type="submit" data-submit>登录' + ico('arrow-right', 18) + '</button>' +
        '</form>' +
        '<div class="auth-divider">演示账号 · 免密码快捷进入</div>' +
        '<div class="quick-login-grid">' +
        '<button type="button" class="quick-login" data-act="quick-login" data-role="user">' + UI.avatar('满', 'brand') + '<span><b>普通用户 · 林小满</b><span>浏览推荐、下单与 AI 客服</span></span></button>' +
        '<button type="button" class="quick-login quick-login--admin" data-act="quick-login" data-role="admin">' + UI.avatar('管', 'sky') + '<span><b>管理员 · admin</b><span>经营概览与推荐运营后台</span></span></button>' +
        '</div>' +
        '<div class="auth-badge-row"><span class="tag tag--brand">' + ico('sparkles', 13) + ' 可解释推荐</span><span class="tag tag--sky">' + ico('bot', 13) + ' AI 智能客服</span><span class="tag">' + ico('shield', 13) + ' 浅色安全主题</span></div>' +
        '<div class="auth-foot">还没有账号？<a class="auth-link" href="register.html">立即注册</a></div>' +
        '<p class="auth-terms">登录即表示同意《用户服务协议》与《隐私政策》。本页面为 UI 设计稿，演示数据均为虚构。</p>' +
        '</div></section></div>';
    }
  });

  /* ============ 注册 ============ */
  UI.define('register', {
    type: 'auth', title: '注册', route: '/register', nav: 'register',
    notes: [
      { title: '布局与视觉', icon: 'layout', items: ['与登录页共用左右分栏结构，保持品牌一致性', '表单字段按「昵称 → 手机号 → 验证码 → 密码 → 确认密码」顺序排列', '右侧说明卡片列出注册后可获得的推荐与客服能力'] },
      { title: '交互与状态', icon: 'zap', items: ['验证码按钮点击后进入 60 秒倒计时，防止重复发送', '密码实时显示强度条；两次密码不一致时给出字段级错误', '必须勾选服务协议后才能提交；成功后跳转首页并提示'] },
      { title: '演示说明', icon: 'info', text: '验证码为任意 4–6 位数字；演示环境不会真正发送短信或写入账号。' }
    ],
    render: function () {
      return '<div class="auth-page">' +
        '<section class="auth-visual">' +
        '<div class="auth-visual__inner">' + UI.brand('home.html') +
        '<h1 class="auth-visual__title">注册拾光优选，<br>让好物<em>主动找到你</em>。</h1>' +
        '<p class="auth-visual__desc">只需 30 秒完成注册。告诉我们你偏好的品类与价格带，推荐引擎会从第一刻起就为你提供带理由的个性化推荐。</p>' +
        '<div class="auth-feature-list">' +
        '<div class="auth-feature"><span class="auth-feature__icon">' + ico('compass', 17) + '</span><div><b>冷启动也能懂你</b><span>注册时选择偏好的品类与价格带，立即获得初始推荐</span></div></div>' +
        '<div class="auth-feature"><span class="auth-feature__icon">' + ico('heart', 17) + '</span><div><b>收藏与浏览都会让推荐更准</b><span>每一次浏览、收藏与加购都会沉淀为可解释的推荐理由</span></div></div>' +
        '<div class="auth-feature"><span class="auth-feature__icon">' + ico('headset', 17) + '</span><div><b>AI 客服 + 人工工单双保障</b><span>售前咨询交给 AI，售后问题一键生成工单并可追踪进度</span></div></div>' +
        '</div></div>' +
        '<div class="auth-visual__quote"><span class="avatar-group"><span class="avatar avatar--sky">禾</span><span class="avatar avatar--brand">顾</span><span class="avatar avatar--rose">苏</span></span>' +
        '<span>专业客服与 AI 助手共同为你服务</span></div>' +
        '</section>' +
        '<section class="auth-panel"><div class="auth-card">' +
        '<div class="auth-card__head"><h1>创建账号</h1><p>注册后自动登录，开启你的个性化推荐之旅。</p></div>' +
        '<form class="auth-form" data-form="register" novalidate>' +
        '<div class="field"><label class="label" for="reg-nick">昵称 <span class="req">*</span></label>' +
        '<div class="input-wrap">' + ico('user', 17) + '<input class="input" id="reg-nick" name="nick" type="text" placeholder="2–16 个字符，例如：小满" autocomplete="nickname"></div>' +
        '<div class="field-error" data-err="nick" hidden></div></div>' +
        '<div class="field"><label class="label" for="reg-phone">手机号 <span class="req">*</span></label>' +
        '<div class="input-wrap">' + ico('phone', 17) + '<input class="input" id="reg-phone" name="phone" type="tel" placeholder="请输入 11 位手机号" autocomplete="tel" maxlength="11"></div>' +
        '<div class="field-error" data-err="phone" hidden></div></div>' +
        '<div class="field"><label class="label" for="reg-code">验证码 <span class="req">*</span></label>' +
        '<div class="input-group"><div class="input-wrap grow">' + ico('shield', 17) + '<input class="input" id="reg-code" name="code" type="text" inputmode="numeric" maxlength="6" placeholder="6 位验证码" style="padding-right:14px"></div>' +
        '<button type="button" class="btn btn-soft" data-act="send-code" style="height:46px;min-width:112px">获取验证码</button></div>' +
        '<div class="field-error" data-err="code" hidden></div></div>' +
        '<div class="field"><label class="label" for="reg-pwd">设置密码 <span class="req">*</span></label>' +
        '<div class="input-wrap">' + ico('lock', 17) + '<input class="input" id="reg-pwd" name="password" type="password" placeholder="至少 8 位，包含字母和数字" autocomplete="new-password" style="padding-right:44px">' +
        '<button type="button" class="input-wrap__btn" data-act="toggle-pwd" data-target="reg-pwd" aria-label="显示或隐藏密码">' + ico('eye', 17) + '</button></div>' +
        '<div class="progress progress--sm" style="margin-top:2px" hidden data-pwd-meter><div class="progress__bar" style="width:0"></div></div>' +
        '<div class="field-error" data-err="password" hidden></div></div>' +
        '<div class="field"><label class="label" for="reg-pwd2">确认密码 <span class="req">*</span></label>' +
        '<div class="input-wrap">' + ico('lock', 17) + '<input class="input" id="reg-pwd2" name="password2" type="password" placeholder="请再次输入密码" autocomplete="new-password"></div>' +
        '<div class="field-error" data-err="password2" hidden></div></div>' +
        '<label class="check" style="font-size:12.5px;color:var(--ink-600)"><input type="checkbox" name="agree"><span class="check__box">' + ico('check', 12) + '</span>' +
        '<span>我已阅读并同意 <a class="auth-link" href="javascript:void(0)" data-act="show-terms">《用户服务协议》</a> 与 <a class="auth-link" href="javascript:void(0)" data-act="show-terms">《隐私政策》</a></span></label>' +
        '<div class="field-error" data-err="agree" hidden></div>' +
        '<button class="btn btn-primary btn-lg btn-block auth-submit" type="submit">注册并登录' + ico('arrow-right', 18) + '</button>' +
        '</form>' +
        '<div class="auth-foot">已有账号？<a class="auth-link" href="login.html">直接登录</a></div>' +
        '<p class="auth-terms">本页面为 UI 设计稿，注册流程为 Mock 演示，不会创建真实账号或发送短信。</p>' +
        '</div></section></div>';
    }
  });

  /* ============ 首页 ============ */
  var HOME_FEEDS = {
    foryou: [
      { id: 'p01', reason: 'SIMILAR_BEHAVIOR' }, { id: 'p07', reason: 'NEW_EXPLORE' },
      { id: 'p03', reason: 'HOT_CATEGORY' }, { id: 'p09', reason: 'PREFERENCE_CATEGORY' },
      { id: 'p12', reason: 'HOT_GLOBAL' }, { id: 'p11', reason: 'SIMILAR_BEHAVIOR' },
      { id: 'p19', reason: 'PREFERENCE_CATEGORY' }, { id: 'p05', reason: 'CART_COOCCUR' },
      { id: 'p13', reason: 'PREFERENCE_CATEGORY' }, { id: 'p10', reason: 'CONTENT_SIMILAR' },
      { id: 'p18', reason: 'HOT_CATEGORY' }, { id: 'p24', reason: 'NEW_EXPLORE' }
    ],
    hot: [
      { id: 'p01', reason: 'HOT_GLOBAL' }, { id: 'p12', reason: 'HOT_GLOBAL' },
      { id: 'p11', reason: 'HOT_GLOBAL' }, { id: 'p05', reason: 'HOT_GLOBAL' },
      { id: 'p03', reason: 'HOT_CATEGORY' }, { id: 'p13', reason: 'HOT_CATEGORY' },
      { id: 'p18', reason: 'HOT_CATEGORY' }, { id: 'p08', reason: 'HOT_CATEGORY' },
      { id: 'p21', reason: 'HOT_CATEGORY' }, { id: 'p09', reason: 'CART_COOCCUR' },
      { id: 'p02', reason: 'HOT_CATEGORY' }, { id: 'p17', reason: 'HOT_CATEGORY' }
    ],
    fresh: [
      { id: 'p07', reason: 'NEW_EXPLORE' }, { id: 'p22', reason: 'NEW_EXPLORE' },
      { id: 'p16', reason: 'NEW_EXPLORE' }, { id: 'p06', reason: 'CONTENT_SIMILAR' },
      { id: 'p10', reason: 'PREFERENCE_CATEGORY' }, { id: 'p21', reason: 'PREFERENCE_CATEGORY' },
      { id: 'p24', reason: 'CONTENT_SIMILAR' }, { id: 'p14', reason: 'CART_COOCCUR' },
      { id: 'p09', reason: 'NEW_EXPLORE' }, { id: 'p18', reason: 'HOT_CATEGORY' },
      { id: 'p02', reason: 'NEW_EXPLORE' }, { id: 'p13', reason: 'PREFERENCE_CATEGORY' }
    ]
  };
  UI.HOME_FEEDS = HOME_FEEDS;

  UI.define('home', {
    type: 'user', title: '首页', route: '/', nav: 'home',
    notes: [
      { title: '信息架构', icon: 'layout', items: ['首屏 Hero 用一句话讲清「可解释推荐」的价值，并给出逛商品与问 AI 两个主入口', '信任条 → 分类导航 → AI 客服横幅 → 推荐信息流，自上而下完成「建立信任 → 找到品类 → 发现商品」', '推荐流默认 4 列 × 2 行，共 8 个商品，兼顾信息密度与呼吸感'] },
      { title: '推荐可解释设计', icon: 'wand', items: ['每张商品卡底部固定展示推荐理由 Chip，颜色按理由类型区分：热销玫红、探索柠檬黄、AI 天空蓝、偏好森绿、行为青绿', '理由标签旁提供「不感兴趣」轻量入口，点击后当前卡片移除并提示将减少此类推荐', '支持在「为你推荐 / 热销榜单 / 新品探索」之间切换，以及「换一批」轮换候选集'] },
      { title: 'Mock 交互', icon: 'zap', items: ['收藏、加入购物车为真实可交互状态，并与购物车角标、购物车页联动', '点击商品标题或图片进入对应商品详情设计稿；顶部搜索框提交后跳转商品列表并带上关键词', '所有角色与数据均为本地 Mock，不发送任何网络请求'] }
    ],
    render: function () {
      var st = UI.ui.home || (UI.ui.home = { tab: 'foryou', offset: 0, dismissed: {} });
      var u = M.user;
      var tabs = [['foryou', '为你推荐', 'sparkles'], ['hot', '热销榜单', 'flame'], ['fresh', '新品探索', 'compass']];
      var feed = HOME_FEEDS[st.tab] || HOME_FEEDS.foryou;
      var items = [];
      for (var i = 0; i < 8; i++) items.push(feed[(i + st.offset) % feed.length]);
      items = items.filter(function (it) { return !st.dismissed[st.tab + ':' + it.id]; });

      var hero = '<section class="hero"><div class="hero__inner">' +
        '<div><span class="hero__eyebrow">' + ico('sparkles', 16) + '可解释推荐 · 每一件都有理由</span>' +
        '<h1 class="hero__title">懂你的<em>商品推荐</em>，<br>也懂你的生活节奏。</h1>' +
        '<p class="hero__desc">你好，' + u.name + '。根据你最近浏览的居家灯具、保温杯与数码影音，我们为你准备了 8 件刚好合适的商品，每一件都写明了推荐理由。</p>' +
        '<div class="hero__tags">' +
        '<span class="hero-pref">' + ico('bed', 14) + '偏好品类：居家日用</span>' +
        '<span class="hero-pref">' + ico('cup', 14) + '水杯茶具</span>' +
        '<span class="hero-pref">' + ico('sliders', 14) + '价格带 ¥100–500</span>' +
        '</div>' +
        '<div class="hero__actions"><a class="btn btn-primary btn-lg" href="products.html">' + ico('grid', 18) + '逛逛全部商品</a>' +
        '<a class="btn btn-white btn-lg" href="assistant.html">' + ico('bot', 18) + '问问 AI 购物助手</a></div>' +
        '<div class="hero-metrics">' +
        '<div class="hero-metric"><b>24</b><span>精选演示好物</span></div>' +
        '<div class="hero-metric"><b>4</b><span>推荐场景</span></div>' +
        '<div class="hero-metric"><b>9</b><span>可解释理由类型</span></div>' +
        '<div class="hero-metric"><b>100%</b><span>推荐附带理由</span></div>' +
        '</div></div>' +
        '<div class="hero__visual" aria-hidden="true">' +
        '<span class="hv-deco" style="width:190px;height:130px;left:50%;top:14px;transform:translateX(-50%) rotate(5deg)"></span>' +
        '<span class="hv-deco" style="width:130px;height:130px;right:34px;bottom:0;border-radius:50%"></span>' +
        '<div class="hv-card hv-main"><div class="hv-img"><img src="' + UI.img('lamp') + '" alt=""></div>' +
        '<h4>暮光 护眼阅读台灯</h4><div class="row-between">' + UI.money(189, 'price--sm') + '<span class="reason-chip reason-chip--explore">' + ico('sparkles', 12) + '新品探索</span></div></div>' +
        '<div class="hv-card hv-float hv-a"><span class="icon-wrap">' + ico('heart', 16) + '</span><div><b>偏好品类命中</b><span>居家日用 · 匹配度 96%</span></div></div>' +
        '<div class="hv-card hv-float hv-b"><span class="icon-wrap">' + ico('bot', 16) + '</span><div><b>AI 客服在线</b><span>平均 1 秒内响应</span></div></div>' +
        '<div class="hv-card hv-float hv-c"><span class="icon-wrap">' + ico('truck', 16) + '</span><div><b>满 99 包邮</b><span>48 小时内发货</span></div></div>' +
        '<div class="hv-card hv-float hv-d"><span class="icon-wrap">' + ico('shield', 16) + '</span><div><b>7 天无理由</b><span>15 天质量问题换货</span></div></div>' +
        '</div></div></section>';

      var trust = '<section class="trust-row">' +
        '<div class="trust-item"><span class="trust-item__icon">' + ico('shield', 20) + '</span><div><b>正品保障</b><span>官方直供 · 假一赔四</span></div></div>' +
        '<div class="trust-item"><span class="trust-item__icon">' + ico('truck', 20) + '</span><div><b>极速发货</b><span>支付后 24 小时内出库</span></div></div>' +
        '<div class="trust-item"><span class="trust-item__icon">' + ico('refresh', 20) + '</span><div><b>7 天无理由退货</b><span>售后工单进度全程可查</span></div></div>' +
        '<div class="trust-item"><span class="trust-item__icon">' + ico('target', 20) + '</span><div><b>专属推荐</b><span>每条推荐都附带理由</span></div></div>' +
        '</section>';

      var cats = '<section class="mb-6"><div class="section-head"><div><h2>按分类逛逛</h2><div class="sub">8 大品类 · 24 件演示商品，覆盖居家、数码、食品与运动</div></div>' +
        '<a class="link-btn" href="products.html">全部商品' + ico('arrow-right', 15) + '</a></div>' +
        '<div class="cat-grid">' + M.cats.map(function (c) {
          return '<a class="cat-card" href="products.html?cat=' + c.id + '"><span class="cat-card__icon">' + ico(c.icon, 22) + '</span><b>' + c.name + '</b><span>' + UI.catCount(c.id) + ' 件好物</span></a>';
        }).join('') + '</div></section>';

      var aiBanner = '<a class="home-ai-card mb-6" href="assistant.html"><span class="home-ai-card__icon">' + ico('bot', 24) + '</span>' +
        '<div class="grow"><h3>不知道买什么？让 AI 购物助手帮你挑</h3><p>告诉我预算和使用场景，我会从知识库与商品库中筛选，并附上推荐理由与引用来源；售后问题还能一键生成工单草稿。</p></div>' +
        '<span class="btn btn-primary btn-sm">' + ico('chat', 15) + '去咨询</span></a>';

      var grid = items.length ? '<div class="p-grid">' + items.map(function (it) {
        return UI.productCard(it.id, { reason: it.reason, dismiss: true });
      }).join('') + '</div>' :
        '<div class="panel"><div class="empty"><div class="empty__art">' + ico('compass', 40) + '</div><h4>这一批推荐都被你跳过了</h4><p>点击「换一批」看看新的候选商品，或到全部商品里按分类慢慢挑。</p>' +
        '<div class="row gap-2 mt-2"><button class="btn btn-primary btn-sm" data-act="home-refresh">' + ico('refresh', 15) + '换一批</button><a class="btn btn-outline btn-sm" href="products.html">全部商品</a></div></div></div>';

      var rec = '<section><div class="section-head"><div><h2>' + ico('sparkles', 22) + '为你推荐</h2><div class="sub">基于你的浏览、收藏、加购与偏好实时生成 · 每条推荐均可解释</div></div>' +
        '<div class="rec-toolbar">' +
        '<div class="pill-tabs" role="tablist">' + tabs.map(function (t) {
          return '<button class="pill-tab' + (st.tab === t[0] ? ' is-active' : '') + '" data-act="home-tab" data-tab="' + t[0] + '" role="tab">' + ico(t[2], 14) + t[1] + '</button>';
        }).join('') + '</div>' +
        '<button class="btn btn-outline btn-sm" data-act="home-refresh">' + ico('refresh', 15) + '换一批</button>' +
        '</div></div>' +
        '<div class="row-between mb-3 wrap gap-2"><span class="rec-note">' + ico('info', 14) + '推荐结果由本地 Mock 推荐引擎生成，仅用于设计演示' + (st.tab === 'fresh' ? ' · 新品探索占比 12%' : '') + '</span>' +
        '<div class="filter-pills"><span class="pill-soft">' + ico('target', 12) + ' 场景 HOME_FEED</span><span class="pill-soft">' + ico('refresh', 12) + ' 已轮换 ' + st.offset + ' 次</span></div></div>' +
        grid + '</section>';

      return UI.userHeader('home') + '<main class="page"><div class="container">' + hero + trust + cats + aiBanner + rec + '</div></main>' + UI.userFooter();
    }
  });

  /* ============ 商品列表 / 搜索 ============ */
  var SORTS = [['default', '综合推荐', 'sparkles'], ['sales', '销量优先', 'flame'], ['price_asc', '价格从低到高', 'sort'], ['price_desc', '价格从高到低', 'sort'], ['rating', '好评优先', 'star']];

  function productsState() {
    if (!UI.ui.products) {
      UI.ui.products = {
        cat: UI.param('cat') || '', sub: '', q: UI.param('q') || '', min: '', max: '', rating: 0, inStock: false,
        sort: 'default', page: 1, priceDraft: { min: '', max: '' }
      };
    }
    return UI.ui.products;
  }
  UI.productsState = productsState;

  UI.filteredProducts = function () {
    var s = productsState();
    var list = M.products.filter(function (p) {
      if (s.cat && p.cat !== s.cat) return false;
      if (s.sub && p.subcat !== s.sub) return false;
      if (s.q) {
        var kw = s.q.toLowerCase();
        var hay = (p.name + ' ' + p.sub + ' ' + p.brand + ' ' + p.subcat + ' ' + p.tags.join(' ')).toLowerCase();
        if (hay.indexOf(kw) < 0) return false;
      }
      if (s.min !== '' && p.price < Number(s.min)) return false;
      if (s.max !== '' && p.price > Number(s.max)) return false;
      if (s.rating && p.rating < s.rating) return false;
      if (s.inStock && (p.stock <= 0 || p.status !== 'ON')) return false;
      return true;
    });
    if (s.sort === 'sales') list.sort(function (a, b) { return b.sales - a.sales; });
    else if (s.sort === 'price_asc') list.sort(function (a, b) { return a.price - b.price; });
    else if (s.sort === 'price_desc') list.sort(function (a, b) { return b.price - a.price; });
    else if (s.sort === 'rating') list.sort(function (a, b) { return b.rating - a.rating || b.reviews - a.reviews; });
    return list;
  };

  UI.define('products', {
    type: 'user', title: '商品列表 / 搜索', route: '/products', nav: 'products',
    notes: [
      { title: '布局与视觉', icon: 'layout', items: ['左侧固定 228px 筛选栏（分类 / 价格区间 / 评分 / 库存），右侧为结果区', '右侧依次为排序工具条、已选筛选条件、结果统计与 4 列商品网格', '分页固定在网格下方，默认每页 12 件，共 24 件演示商品'] },
      { title: '交互与状态', icon: 'zap', items: ['分类支持一级与二级联动筛选，选中项高亮并显示数量', '排序支持综合推荐、销量、价格升降序与好评优先', '价格区间需要点击「确定」后生效；条件 chip 可单独移除或一键清空', '支持从首页分类卡片、顶部搜索框带参进入（?cat=c1 / ?q=关键词）'] },
      { title: 'Mock 交互', icon: 'info', text: '筛选、排序、分页全部在前端即时计算；缺货商品会显示「已售罄」蒙层与禁用加购按钮，便于演示边界状态。' }
    ],
    render: function () {
      var s = productsState();
      var list = UI.filteredProducts();
      var per = 12;
      var pages = Math.max(1, Math.ceil(list.length / per));
      if (s.page > pages) s.page = pages;
      var cur = list.slice((s.page - 1) * per, s.page * per);
      var activeCat = s.cat ? UI.cat(s.cat) : null;

      var chips = [];
      if (s.q) chips.push('<span class="active-filter">' + ico('search', 11) + ' 搜索：' + esc(s.q) + '<button data-act="clear-filter" data-key="q" aria-label="移除搜索条件">' + ico('close', 11) + '</button></span>');
      if (s.cat) chips.push('<span class="active-filter">' + ico('grid', 11) + ' ' + activeCat.name + (s.sub ? ' / ' + esc(s.sub) : '') + '<button data-act="clear-filter" data-key="cat" aria-label="移除分类条件">' + ico('close', 11) + '</button></span>');
      if (s.min !== '' || s.max !== '') chips.push('<span class="active-filter">' + ico('tag', 11) + ' 价格：' + (s.min !== '' ? '¥' + s.min : '不限') + ' – ' + (s.max !== '' ? '¥' + s.max : '不限') + '<button data-act="clear-filter" data-key="price" aria-label="移除价格条件">' + ico('close', 11) + '</button></span>');
      if (s.rating) chips.push('<span class="active-filter">' + ico('star', 11) + ' ' + s.rating + ' 分以上<button data-act="clear-filter" data-key="rating" aria-label="移除评分条件">' + ico('close', 11) + '</button></span>');
      if (s.inStock) chips.push('<span class="active-filter">' + ico('package', 11) + ' 仅看有货<button data-act="clear-filter" data-key="stock" aria-label="移除库存条件">' + ico('close', 11) + '</button></span>');

      var side = '<aside class="filter-side" aria-label="商品筛选">' +
        '<div class="filter-group"><div class="filter-group__title"><span>商品分类</span>' + ico('grid', 14) + '</div><div class="filter-list">' +
        '<button class="filter-link' + (!s.cat ? ' is-active' : '') + '" data-act="filter-cat" data-id=""><span>全部商品</span><span class="cnt">' + M.products.length + '</span></button>' +
        M.cats.map(function (c) {
          var row = '<button class="filter-link' + (s.cat === c.id && !s.sub ? ' is-active' : '') + '" data-act="filter-cat" data-id="' + c.id + '"><span>' + c.name + '</span><span class="cnt">' + UI.catCount(c.id) + '</span></button>';
          if (s.cat === c.id) {
            row += '<div class="filter-children">' + c.children.map(function (ch) {
              var n = UI.catCount(c.id, ch.name);
              return '<button class="filter-link' + (s.sub === ch.name ? ' is-active' : '') + '" data-act="filter-sub" data-id="' + esc(ch.name) + '"><span>' + ch.name + '</span><span class="cnt">' + n + '</span></button>';
            }).join('') + '</div>';
          }
          return row;
        }).join('') + '</div></div>' +
        '<div class="filter-group"><div class="filter-group__title"><span>价格区间</span>' + ico('tag', 14) + '</div>' +
        '<div class="price-range"><input class="input" type="number" min="0" placeholder="最低价" data-filter="min" value="' + esc(s.priceDraft.min) + '" aria-label="最低价"><span>—</span>' +
        '<input class="input" type="number" min="0" placeholder="最高价" data-filter="max" value="' + esc(s.priceDraft.max) + '" aria-label="最高价"></div>' +
        '<button class="btn btn-soft btn-sm btn-block mt-2" data-act="apply-price">' + ico('check', 14) + '确定</button>' +
        '<div class="filter-pills mt-2">' + [['0', '100'], ['100', '300'], ['300', '600'], ['600', '']].map(function (r) {
          return '<button class="pill" style="height:28px;padding:0 10px;font-size:12px" data-act="quick-price" data-min="' + r[0] + '" data-max="' + r[1] + '">' + (r[1] ? '¥' + r[0] + '–' + r[1] : '¥' + r[0] + ' 以上') + '</button>';
        }).join('') + '</div></div>' +
        '<div class="filter-group"><div class="filter-group__title"><span>用户评分</span>' + ico('star', 14) + '</div><div class="filter-list">' +
        [['0', '全部评分'], ['4.5', '4.5 分以上'], ['4.7', '4.7 分以上']].map(function (r) {
          return '<button class="filter-link' + (String(s.rating) === r[0] ? ' is-active' : '') + '" data-act="filter-rating" data-val="' + r[0] + '"><span>' + r[1] + '</span><span class="cnt">' + M.products.filter(function (p) { return p.rating >= Number(r[0]); }).length + '</span></button>';
        }).join('') + '</div></div>' +
        '<div class="filter-group"><div class="filter-group__title"><span>库存状态</span>' + ico('package', 14) + '</div>' +
        '<label class="check"><input type="checkbox" data-act="filter-stock"' + (s.inStock ? ' checked' : '') + '><span class="check__box">' + ico('check', 12) + '</span>仅看有货商品</label></div>' +
        '</aside>';

      var toolbar = '<div class="shop-toolbar"><div class="sort-tabs">' + SORTS.map(function (t) {
        return '<button class="sort-tab' + (s.sort === t[0] ? ' is-active' : '') + '" data-act="sort" data-sort="' + t[0] + '">' + ico(t[2], 14) + t[1] + '</button>';
      }).join('') + '</div>' +
        '<span class="caption">共 <b class="num" style="color:var(--brand-700)">' + list.length + '</b> 件商品</span></div>';

      var meta = '<div class="result-meta"><span>' + (s.q ? '「' + esc(s.q) + '」的搜索结果' : (activeCat ? activeCat.name + (s.sub ? ' · ' + esc(s.sub) : '') : '全部商品')) + '，找到 <b>' + list.length + '</b> 件</span>' +
        (chips.length ? chips.join('') + '<button class="link-btn muted-link" data-act="clear-all">清空全部</button>' : '<span class="subtle">· 可按分类、价格与评分进一步筛选</span>') + '</div>';

      var body = cur.length ? '<div class="p-grid">' + cur.map(function (p) {
        return UI.productCard(p, { reason: p.reasons[0], showReason: false });
      }).join('') + '</div>' : '';

      if (!cur.length) {
        body = '<div class="card"><div class="empty"><div class="empty__art">' + ico('search', 40) + '</div><h4>没有找到匹配的商品</h4><p>换一个关键词，或者放宽价格与评分条件试试看。</p>' +
          '<div class="row gap-2 mt-2"><button class="btn btn-primary btn-sm" data-act="clear-all">清空筛选条件</button><a class="btn btn-outline btn-sm" href="assistant.html">' + ico('bot', 15) + '让 AI 客服帮我找</a></div></div></div>';
      }

      var pager = '';
      if (list.length) {
        var btns = '';
        for (var i = 1; i <= pages; i++) btns += '<button class="page-btn' + (i === s.page ? ' is-active' : '') + '" data-act="page" data-page="' + i + '">' + i + '</button>';
        pager = '<div class="pagination"><span class="pagination__info">第 ' + ((s.page - 1) * per + 1) + '–' + Math.min(list.length, s.page * per) + ' 条，共 ' + list.length + ' 条</span>' +
          '<button class="page-btn" data-act="page" data-page="' + (s.page - 1) + '"' + (s.page <= 1 ? ' disabled' : '') + ' aria-label="上一页">' + ico('chevron-left', 15) + '</button>' + btns +
          '<button class="page-btn" data-act="page" data-page="' + (s.page + 1) + '"' + (s.page >= pages ? ' disabled' : '') + ' aria-label="下一页">' + ico('chevron-right', 15) + '</button></div>';
      }

      var content = '<div class="page-title-row"><div><h1>全部商品</h1><div class="sub">发现 8 大品类里的 24 件精选好物，每件商品都带有可解释的推荐理由</div></div>' +
        '<div class="row gap-2 wrap"><span class="pill-soft">' + ico('sparkles', 12) + ' 综合推荐 = 偏好 + 热度 + 探索</span>' +
        '<a class="btn btn-soft btn-sm" href="assistant.html">' + ico('bot', 15) + '让 AI 帮我挑</a></div></div>' +
        '<div class="shop-layout">' + side + '<div class="shop-main">' + toolbar + meta + body + pager + '</div></div>';

      return UI.userHeader('products') + '<main class="page"><div class="container">' + content + '</div></main>' + UI.userFooter();
    }
  });

  /* ============ 商品详情 ============ */
  function pdState(id) {
    if (!UI.ui.pd || UI.ui.pd.id !== id) UI.ui.pd = { id: id, img: 0, qty: 1, tab: 'desc' };
    return UI.ui.pd;
  }
  UI.pdState = pdState;

  UI.define('product-detail', {
    type: 'user', title: '商品详情', route: '/products/:id', nav: 'product-detail',
    notes: [
      { title: '布局与视觉', icon: 'layout', items: ['上半部分左图右文：左侧粘性图集，右侧为标题、评分、价格、服务与购买操作', '价格区使用浅玫红渐变突出售价，但整体仍保持浅色低饱和', '下半部分依次为商品介绍、规格参数、用户评价、推荐说明与「看了又看」推荐带'] },
      { title: '交互与状态', icon: 'zap', items: ['图集缩略图点击切换主图；数量步进器受库存上限约束', '加入购物车后购物车角标即时更新；立即购买会直接进入结算页', '收藏按钮可切换状态并同步到「我的收藏」', '通过 ?id=p07 可切换任意商品，缺货商品会展示缺货提示与禁用按钮'] },
      { title: '推荐可解释设计', icon: 'wand', items: ['右侧面板逐条解释「为什么推荐给你」，与推荐带中的理由 Chip 一一对应', '「看了又看」与「经常一起买」分别对应 PRODUCT_SIMILAR 与 CART_COOCCUR 场景', '推荐带中的「不感兴趣」可即时移除该商品'] }
    ],
    render: function () {
      var id = UI.param('id') || 'p01';
      var p = UI.product(id) || UI.product('p01');
      var st = pdState(p.id);
      var fav = UI.state.isFav(p.id);
      var c = UI.cat(p.cat);
      var soldOut = p.stock <= 0 || p.status !== 'ON';

      var galleryPool = [p.img].concat(M.products.filter(function (x) { return x.id !== p.id && x.img !== p.img; }).slice(0, 2).map(function (x) { return x.img; }));
      var gallery = [galleryPool[0]];
      for (var gi = 1; gi < galleryPool.length; gi++) if (gallery.indexOf(galleryPool[gi]) < 0) gallery.push(galleryPool[gi]);
      while (gallery.length < 4) gallery.push(gallery[gallery.length - 1]);
      if (st.img >= gallery.length) st.img = 0;

      var related = M.products.filter(function (x) { return x.cat === p.cat && x.id !== p.id; });
      M.products.forEach(function (x) { if (x.id !== p.id && related.indexOf(x) < 0) related.push(x); });
      var simRecs = [related[0], related[1], related[2]].filter(Boolean);
      var simReasons = ['CONTENT_SIMILAR', 'SIMILAR_BEHAVIOR', 'HOT_CATEGORY'];
      var strip = related.slice(3, 7);
      if (related.length < 7) strip = related.slice(0, 4);
      var stripPool = strip.concat(related.slice(0, 4)).slice(0, 8);
      var stripOff = (st.strip || 0) % Math.max(1, strip.length);
      var stripView = [];
      for (var si = 0; si < 4; si++) stripView.push(strip.length ? strip[(si + stripOff) % strip.length] : related[si % related.length]);
      UI.ui.pdDismissed = UI.ui.pdDismissed || {};
      stripView = stripView.filter(function (x) { return x && !UI.ui.pdDismissed[x.id]; });
      var stripReasons = ['CART_COOCCUR', 'CART_COOCCUR', 'PREFERENCE_CATEGORY', 'SIMILAR_BEHAVIOR'];

      var mainReviews = M.productReviews[p.id] || [
        { user: '陈**', avatar: '陈', color: 'brand', rating: 5, date: '2026-12-08', spec: '默认规格', text: '实物和描述一致，做工细节不错，物流也很快，整体很满意。', imgs: [], likes: 12 },
        { user: '周**', avatar: '周', color: 'sky', rating: 4, date: '2026-11-29', spec: '默认规格', text: '用了几天来追评，性价比不错，包装也很用心。', imgs: [], likes: 6 },
        { user: '阿泽', avatar: '泽', color: 'green', rating: 5, date: '2026-11-16', spec: '默认规格', text: '第二次回购了，推荐给朋友也说很好用。', imgs: [], likes: 4 }
      ];
      var goodRate = Math.min(99, Math.round(p.rating / 5 * 100));

      var thumbs = gallery.map(function (g, i) {
        return '<button class="pd-thumb' + (i === st.img ? ' is-active' : '') + '" data-act="pd-thumb" data-idx="' + i + '" aria-label="查看第 ' + (i + 1) + ' 张图"><img src="' + UI.img(g) + '" alt="' + esc(p.name) + ' 图 ' + (i + 1) + '"></button>';
      }).join('') + '<button class="pd-thumb pd-thumb--more" data-act="pd-more-img">' + ico('image', 18) + '</button>';

      var galleryHtml = '<div class="pd-gallery"><div class="pd-main-img">' +
        '<div class="pd-main-img__badges">' + (soldOut ? '<span class="badge badge--gray">暂时缺货</span>' : (p.badge ? '<span class="badge badge--solid-rose">' + esc(p.badge) + '</span>' : '') + '<span class="badge badge--outline">' + c.name + '</span>') + '</div>' +
        '<img src="' + UI.img(gallery[st.img]) + '" alt="' + esc(p.name) + '">' +
        '<span class="pill-soft" style="position:absolute;right:14px;bottom:14px;background:rgba(255,255,255,.9)">' + ico('image', 12) + ' ' + (st.img + 1) + ' / ' + gallery.length + ' · 本地矢量示意</span></div>' +
        '<div class="pd-thumbs">' + thumbs + '</div>' +
        '<div class="alert alert--brand mt-3" style="align-items:center">' + ico('info', 18) + '<div>商品图为本地生成的 SVG 占位插画，用于设计稿演示，不代表真实商品实拍。</div></div></div>';

      var infoHtml = '<div class="pd-info">' +
        '<span class="pd-brand">' + ico('award', 14) + p.brand + ' · 拾光自营</span>' +
        '<h1 class="pd-title">' + esc(p.name) + '</h1>' +
        '<div class="pd-subtitle">' + esc(p.sub) + '</div>' +
        '<div class="pd-rating-row">' + UI.stars(p.rating, { lg: true }) + '<b>' + p.rating.toFixed(1) + '</b><span>' + UI.fmt(p.reviews) + ' 条评价</span><span class="sep"></span><span>已售 ' + UI.salesText(p.sales) + '+</span><span class="sep"></span><span class="c-green fw-600">好评率 ' + goodRate + '%</span></div>' +
        '<div class="pd-price-box"><div><div class="row gap-2" style="align-items:baseline">' + UI.money(p.price, 'price--xl') + '<span class="price-origin" style="font-size:13px">¥' + p.origin + '</span>' +
        (p.origin > p.price ? '<span class="badge badge--rose badge--sm">直降 ¥' + (p.origin - p.price) + '</span>' : '') + '</div>' +
        '<div class="caption mt-1">价格已含税 · 满 99 元包邮</div></div>' +
        '<div class="pd-price-box__right">积分可抵 <b>' + Math.floor(p.price) + '</b> 分<br>支持 <b>7 天无理由退货</b></div></div>' +
        '<div class="pd-tags">' + p.tags.map(function (t) { return '<span class="tag tag--brand">' + ico('check', 12) + ' ' + esc(t) + '</span>'; }).join('') + '</div>' +
        '<div class="pd-service"><span>' + ico('shield', 15) + '正品保障</span><span>' + ico('truck', 15) + '48 小时内发货</span><span>' + ico('refresh', 15) + '7 天无理由退货</span><span>' + ico('award', 15) + '15 天质量问题换货</span></div>' +
        '<div class="pd-buy-row"><span class="caption">购买数量</span>' +
        '<div class="qty qty--lg"><button data-act="pd-qty" data-d="-1"' + (st.qty <= 1 ? ' disabled' : '') + ' aria-label="减少数量">' + ico('minus', 14) + '</button>' +
        '<span>' + st.qty + '</span><button data-act="pd-qty" data-d="1"' + (soldOut || st.qty >= p.stock ? ' disabled' : '') + ' aria-label="增加数量">' + ico('plus', 14) + '</button></div>' +
        '<span class="pd-stock">' + (soldOut ? '<span class="c-rose fw-600">暂时缺货，补货中</span>' : '库存 <b>' + p.stock + '</b> 件' + (p.stock <= 20 ? ' · <span class="c-rose">库存紧张</span>' : '')) + '</span></div>' +
        '<div class="pd-actions">' +
        (soldOut ?
          '<button class="btn btn-primary btn-lg" data-act="notify-restock">' + ico('bell', 18) + '到货提醒我</button>' +
          '<button class="btn btn-outline btn-lg" data-act="pd-buy" disabled>' + ico('credit-card', 18) + '立即购买</button>' :
          '<button class="btn btn-primary btn-lg" data-act="pd-add">' + ico('shopping-bag', 18) + '加入购物车</button>' +
          '<button class="btn btn-soft btn-lg" data-act="pd-buy">' + ico('zap', 18) + '立即购买</button>') +
        '<button class="btn btn-outline btn-lg pd-fav-btn' + (fav ? ' is-on' : '') + '" data-act="fav" data-id="' + p.id + '" style="flex:0 0 auto;min-width:0;padding:0 18px" aria-label="收藏">' + ico('heart', 18) + '</button>' +
        '<button class="icon-btn btn-outline" data-act="share" data-id="' + p.id + '" aria-label="分享" title="分享商品" style="width:48px;height:48px;border-radius:14px">' + ico('share', 18) + '</button>' +
        '</div>' +
        '<div class="alert alert--info mt-4" style="align-items:center">' + ico('bot', 18) + '<div class="grow">对规格或使用场景还有疑问？<a class="auth-link" href="assistant.html">问问 AI 客服</a>，平均 1 秒内给出带引用的回答。</div></div>' +
        '</div>';

      var detail = '<section class="pd-section"><h3>' + ico('file-text', 18) + '商品详情</h3><div class="pd-desc">' + esc(p.desc) + '</div>' +
        '<div class="spec-row mt-4">' + p.tags.map(function (t) { return '<span class="tag tag--brand">' + ico('sparkles', 12) + ' ' + esc(t) + '</span>'; }).join('') + '<span class="tag tag--sky">品牌：' + esc(p.brand) + '</span><span class="tag">上架时间：' + p.createdAt + '</span></div></section>';

      var attrs = '<section class="pd-section"><h3>' + ico('list', 18) + '规格参数</h3><div class="attr-table">' + p.attrs.map(function (a) {
        return '<div class="attr-row"><dt>' + esc(a[0]) + '</dt><dd>' + esc(a[1]) + '</dd></div>';
      }).join('') + '</div></section>';

      var reviewHtml = '<section class="pd-section"><h3>' + ico('star', 18) + '用户评价 <span class="count">' + UI.fmt(p.reviews) + ' 条</span>' +
        '<a class="link-btn" href="account-reviews.html" style="margin-left:auto;font-size:12.5px">写评价</a></h3>' +
        '<div class="review-summary"><div><div class="review-summary__score">' + p.rating.toFixed(1) + '</div><div class="review-summary__meta">综合评分</div></div>' +
        '<div style="min-width:110px"><div style="font-size:12px;color:var(--ink-500);margin-bottom:4px">' + UI.stars(p.rating) + ' <span class="c-green fw-600" style="font-size:12px">' + goodRate + '% 好评</span></div>' +
        '<div class="note">' + UI.fmt(p.reviews) + ' 位用户参与评价</div></div>' +
        '<div class="grow" style="min-width:220px">' +
        '<div class="meter-row"><span>5 星</span><div class="progress progress--sm"><div class="progress__bar" style="width:78%"></div></div><span class="val">78%</span></div>' +
        '<div class="meter-row"><span>4 星</span><div class="progress progress--sm"><div class="progress__bar" style="width:15%"></div></div><span class="val">15%</span></div>' +
        '<div class="meter-row"><span>3 星及以下</span><div class="progress progress--sm progress--yellow"><div class="progress__bar" style="width:7%"></div></div><span class="val">7%</span></div>' +
        '</div></div>' +
        '<div class="filter-pills mb-3"><span class="pill is-active">全部评价</span><span class="pill">有图</span><span class="pill">好评</span><span class="pill">追评</span></div>' +
        mainReviews.map(function (r) {
          return '<div class="review-item">' + UI.avatar(r.avatar, r.color) + '<div class="review-item__body">' +
            '<div class="review-item__head"><span class="review-item__name">' + esc(r.user) + '</span>' + UI.stars(r.rating) + '<span class="tag">' + esc(r.spec) + '</span><span class="review-item__date">' + r.date + '</span></div>' +
            '<div class="review-item__text">' + esc(r.text) + '</div>' +
            (r.imgs && r.imgs.length ? '<div class="review-item__imgs">' + r.imgs.map(function (im) { return '<span class="ri"><img src="' + UI.img(im) + '" alt="评价配图"></span>'; }).join('') + '</div>' : '') +
            '<div class="row gap-3 mt-2"><button class="link-btn muted-link" data-act="like-review">' + ico('thumbs-up', 14) + ' 有用 ' + (r.likes || 0) + '</button><button class="link-btn muted-link" data-act="reply-review">' + ico('message-square', 14) + ' 回复</button></div>' +
            '</div></div>';
        }).join('') + '</section>';

      var whyHtml = '<div class="panel"><div class="panel__head"><h3>' + ico('wand', 17) + '为什么推荐给你</h3><span class="badge badge--brand badge--sm">PRODUCT_SIMILAR</span></div>' +
        '<div class="panel__body"><div class="chip-select mb-3">' + p.reasons.map(function (rc) { return UI.reasonChip(rc); }).join('') + '</div>' +
        '<p style="font-size:13px;color:var(--ink-600);line-height:1.8">这件商品来自你偏好的「' + c.name + ' · ' + p.subcat + '」品类。你近期浏览过同类商品并收藏了相似风格的单品，同时它在同品类中近 7 天销量与好评率均排名前列。</p>' +
        '<div class="divider"></div><div class="row-between"><span class="caption">推荐匹配度</span><b class="num c-brand">96%</b></div>' +
        '<div class="progress progress--sm mt-2"><div class="progress__bar" style="width:96%"></div></div>' +
        '<div class="note mt-3">' + ico('info', 13) + ' 推荐理由会随你的浏览、收藏与购买行为实时变化。</div></div></div>' +
        '<div class="panel mt-4"><div class="panel__head"><h3>' + ico('layers', 17) + '看了又看</h3><span class="caption">相似推荐</span></div>' +
        '<div class="panel__body col gap-2">' + simRecs.map(function (x, i) { return UI.aiProductCard(x, simReasons[i % simReasons.length]); }).join('') + '</div></div>';

      var stripHtml = '<section class="pd-section mt-6" style="margin-top:24px"><div class="section-head" style="margin-bottom:14px"><div><h3 style="font-size:17px;display:flex;align-items:center;gap:8px">' + ico('shopping-bag', 18) + '经常一起买</h3><div class="sub" style="font-size:12.5px;color:var(--ink-500);margin-top:4px">来自 CART_COOCCUR 场景：历史订单中经常与当前商品一同出现的搭配</div></div>' +
        '<button class="btn btn-outline btn-sm" data-act="pd-refresh-strip">' + ico('refresh', 15) + '换一批搭配</button></div>' +
        '<div class="rec-strip">' + stripView.map(function (x, i) { return UI.productCard(x, { reason: stripReasons[i % stripReasons.length], dismiss: true }); }).join('') + '</div></section>';

      var content = UI.crumbs([{ label: '首页', href: 'home.html' }, { label: '全部商品', href: 'products.html' }, { label: c.name, href: 'products.html?cat=' + c.id }, { label: p.name }]) +
        '<div class="pd-layout">' + galleryHtml + infoHtml + '</div>' + detail +
        '<div class="pd-detail-grid"><div>' + attrs + reviewHtml + '</div><div>' + whyHtml + '</div></div>' + stripHtml;

      return UI.userHeader('product-detail') + '<main class="page"><div class="container">' + content + '</div></main>' + UI.userFooter();
    }
  });
})();
