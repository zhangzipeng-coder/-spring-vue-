/* ============================================================
   页面模板 · 设计门户（页面总览 / 设计规范 / 图标库）
   ============================================================ */
(function () {
  var UI = window.UI, M = window.MOCK, ico = window.icon;
  var esc = UI.esc;

  UI.portalActions = UI.portalActions || {};
  UI.portalActions['copy-icon'] = function (el) {
    var name = el.getAttribute('data-name');
    var body = (window.ICON_PATHS || {})[name] || '';
    var svg = '<svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">' + body + '</svg>';
    UI.copyText(svg, '已复制 ' + name + '.svg 的 SVG 代码');
  };
  UI.portalActions['ds-modal'] = function () {
    UI.modal({
      title: '确认取消订单', sub: '标准弹窗（Modal）组件示例', size: 'sm',
      body: '<p style="font-size:13.5px;color:var(--ink-600);line-height:1.8">取消后订单将无法恢复，占用的库存会立即释放。弹窗支持点击遮罩、关闭按钮或按 Esc 键关闭。</p>',
      foot: '<button class="btn btn-ghost" data-close>再想想</button><button class="btn btn-primary" data-act="ds-toast" data-msg="已确认操作（组件示例）">确认取消</button>'
    });
  };
  UI.portalActions['ds-drawer'] = function () {
    UI.drawer({
      title: '订单详情抽屉', sub: '右侧滑出，适合承载表单编辑与详情查看',
      body: '<div class="form-grid"><div class="field span-2"><label class="label">收货人</label><input class="input" value="林小满"></div>' +
        '<div class="field"><label class="label">手机号</label><input class="input" value="138****6621"></div>' +
        '<div class="field"><label class="label">邮编</label><input class="input" value="310012"></div>' +
        '<div class="field span-2"><label class="label">详细地址</label><textarea class="textarea textarea--sm">浙江省杭州市西湖区文三路 478 号拾光大厦 2 幢 602 室</textarea></div></div>' +
        '<div class="alert alert--info mt-4">' + ico('info', 17) + '<div>抽屉宽度默认 560px，可通过 <code>.drawer--lg</code> 扩展为 720px。</div></div>',
      foot: '<button class="btn btn-outline btn-sm" data-close>取消</button><button class="btn btn-primary btn-sm" data-act="ds-toast" data-msg="抽屉示例：已保存">保存</button>'
    });
  };
  UI.portalActions['ds-toast'] = function (el) { UI.toast(el.getAttribute('data-msg') || '操作成功', el.getAttribute('data-type') || 'success'); };
  UI.portalActions.filterIcons = function (q) {
    q = (q || '').trim().toLowerCase();
    var tiles = $$('.icon-tile'); var shown = 0;
    tiles.forEach(function (t) {
      var hit = !q || t.getAttribute('data-search').indexOf(q) > -1;
      t.hidden = !hit; if (hit) shown++;
    });
    $$('.icon-group').forEach(function (g) {
      var any = $$('.icon-tile', g).some(function (t) { return !t.hidden; });
      g.hidden = !any;
    });
    var c = document.getElementById('icon-count'); if (c) c.textContent = shown;
    var e = document.getElementById('icon-empty'); if (e) e.hidden = shown > 0;
    var t2 = document.getElementById('icon-total'); if (t2) t2.textContent = tiles.length;
  };
  function $$(sel, root) { return Array.prototype.slice.call((root || document).querySelectorAll(sel)); }

  /* ============ 页面总览 ============ */
  UI.define('index', {
    type: 'portal', navKey: 'index', title: '页面总览', route: 'index.html',
    render: function () {
      var users = UI.pageList.filter(function (p) { return p.group === 'user'; });
      var admins = UI.pageList.filter(function (p) { return p.group === 'admin'; });
      var states = UI.pageList.filter(function (p) { return p.group === 'state'; });

      function linkCards(list) {
        return '<div class="link-grid">' + list.map(function (p) {
          return '<a class="page-link-card" href="' + p.href + '" title="' + esc(p.desc) + '"><span class="page-link-card__ic">' + ico(p.icon, 19) + '</span>' +
            '<span class="page-link-card__body"><b>' + p.title + '</b><span>' + p.route + ' · ' + esc(p.desc) + '</span></span>' +
            '<span class="page-link-card__go">' + ico('arrow-up-right', 15) + '</span></a>';
        }).join('') + '</div>';
      }

      var hero = '<section class="portal-hero"><div class="portal-hero__inner"><div>' +
        '<span class="eyebrow">' + ico('sparkles', 15) + '商品推荐系统 · UI 设计稿 v1.0</span>' +
        '<h1>拾光优选 · <em>商品推荐系统</em><br>UI 设计稿与可演示 Mock</h1>' +
        '<p>一套「浅色、青绿 + 天空蓝」的完整产品界面：覆盖用户端购物与售后、AI 智能客服、管理端经营与推荐运营，共 28 个独立页面设计稿，每个页面都可以直接打开并交互演示。</p>' +
        '<div class="portal-hero__actions"><a class="btn btn-primary btn-lg" href="pages/home.html">' + ico('external-link', 18) + '打开用户端首页</a>' +
        '<a class="btn btn-white btn-lg" href="pages/admin.html">' + ico('shield', 18) + '进入管理后台</a>' +
        '<a class="btn btn-white btn-lg" href="design-system.html">' + ico('sliders', 18) + '设计规范</a></div>' +
        '<div class="portal-hero__meta"><div><b>28</b><span>页面设计稿</span></div><div><b>' + window.ICON_LIB.length + '</b><span>线性图标</span></div><div><b>24</b><span>Mock 商品</span></div><div><b>0</b><span>外部依赖</span></div></div>' +
        '</div><div class="palette-stack" aria-hidden="true">' +
        '<div class="palette-strip"><b>主色 青绿</b>' + ['#EAFBF8', '#D2F6F1', '#A6ECE4', '#6FDCD2', '#38C4B9', '#14A89E', '#0C8C84', '#0C6F6A'].map(function (c) { return '<i style="background:' + c + '"></i>'; }).join('') + '</div>' +
        '<div class="palette-strip"><b>辅助 天空蓝</b>' + ['#EDF7FF', '#DBEEFF', '#BCE1FF', '#8FCCFF', '#5DB0F5', '#3494E6', '#2276C9', '#1D4E82'].map(function (c) { return '<i style="background:' + c + '"></i>'; }).join('') + '</div>' +
        '<div class="palette-strip"><b>语义色</b>' + ['#EDFAF3', '#1CA36B', '#FEFCEB', '#E5BF30', '#FFF2F4', '#EC4C6F', '#F2F9F9', '#47616A'].map(function (c) { return '<i style="background:' + c + '"></i>'; }).join('') + '</div>' +
        '<div class="palette-strip" style="justify-content:space-between"><span class="portal-chip">' + ico('check', 13) + '无紫色</span><span class="portal-chip">' + ico('check', 13) + '无橙色</span><span class="portal-chip">' + ico('check', 13) + '无深色主题</span><span class="portal-chip">' + ico('check', 13) + '离线可演示</span></div>' +
        '</div></div></section>';

      var chips = '<div class="portal-chips">' + [
        ['sparkles', '青绿 #14A89E 主色'], ['sliders', '手写 SVG 图表'], ['bot', 'AI 流式回答模拟'], ['wand', '9 类可解释推荐理由'], ['shield', '无 CDN / 无外链图片'], ['refresh', 'localStorage 持久化'], ['check', '中文界面'], ['layers', '本地 SVG 商品占位图']
      ].map(function (c) { return '<span class="portal-chip">' + ico(c[0], 13) + c[1] + '</span>'; }).join('') + '</div>';

      var principles = '<section class="portal-section"><div class="portal-section__head"><div><h2>设计原则</h2><p>四条贯穿全部页面的设计约束</p></div></div><div class="grid-4">' +
        '<div class="spec-card"><div class="card-title-row"><h3 style="font-size:15px">' + ico('shield', 18) + '浅色、清爽、无紫无橙</h3></div><p class="note" style="font-size:12.5px;line-height:1.8">以青绿为品牌主色、天空蓝为辅助色；售价与警示使用玫红，提醒使用柠檬黄；全站避免紫色、橙色与任何深色大面积背景。</p></div>' +
        '<div class="spec-card"><div class="card-title-row"><h3 style="font-size:15px">' + ico('wand', 18) + '推荐必须可解释</h3></div><p class="note" style="font-size:12.5px;line-height:1.8">每一张推荐商品卡都带理由 Chip，理由代码与需求文档一致；首页、详情、购物车、AI 对话分别对应四个推荐场景。</p></div>' +
        '<div class="spec-card"><div class="card-title-row"><h3 style="font-size:15px">' + ico('bot', 18) + 'AI 有温度也有边界</h3></div><p class="note" style="font-size:12.5px;line-height:1.8">工具轨迹与引用来源全程可见；工单草稿必须经用户确认才会创建，支付、删除等敏感操作均有二次确认或明确提示。</p></div>' +
        '<div class="spec-card"><div class="card-title-row"><h3 style="font-size:15px">' + ico('zap', 18) + '可演示、可离线</h3></div><p class="note" style="font-size:12.5px;line-height:1.8">零外部字体、图片、CDN；商品图为本地 SVG 插画，Mock 交互状态保存在浏览器本地，双击任意 HTML 即可演示。</p></div>' +
        '</div></section>';

      var pages = '<section class="portal-section"><div class="portal-section__head"><div><h2>页面总览</h2><p>共 28 个独立设计稿，点击任意卡片在新页面打开；每个设计稿顶部都有画板工具栏与设计说明</p></div></div>' +
        '<div class="portal-section__head" style="margin-top:6px;margin-bottom:10px"><div><h3 style="font-size:16px;display:flex;align-items:center;gap:8px">' + ico('shopping-bag', 17) + '用户端 <span class="badge badge--brand">' + users.length + ' 个页面</span></h3></div><span class="caption">登录 / 注册、首页、商品、交易、个人中心、AI 客服与工单</span></div>' + linkCards(users) +
        '<div class="portal-section__head" style="margin-top:26px;margin-bottom:10px"><div><h3 style="font-size:16px;display:flex;align-items:center;gap:8px">' + ico('shield', 17) + '管理端 <span class="badge badge--sky">' + admins.length + ' 个页面</span></h3></div><span class="caption">经营概览、用户、分类、商品、订单、评价、推荐运营与 AI 管理</span></div>' + linkCards(admins) +
        '<div class="portal-section__head" style="margin-top:26px;margin-bottom:10px"><div><h3 style="font-size:16px;display:flex;align-items:center;gap:8px">' + ico('compass', 17) + '公共状态页 <span class="badge badge--gray">' + states.length + ' 个页面</span></h3></div><span class="caption">无权限与页面不存在</span></div>' + linkCards(states) +
        '</section>';

      var assets = '<section class="portal-section"><div class="portal-section__head"><div><h2>设计资产与演示说明</h2><p>设计规范、图标库和可复用的资产文件</p></div></div><div class="link-grid">' +
        '<a class="page-link-card" href="design-system.html"><span class="page-link-card__ic">' + ico('sliders', 19) + '</span><span class="page-link-card__body"><b>设计规范 · Design System</b><span>色彩 / 字体 / 间距 / 圆角 / 阴影 / 组件展示</span></span><span class="page-link-card__go">' + ico('arrow-up-right', 15) + '</span></a>' +
        '<a class="page-link-card" href="icons.html"><span class="page-link-card__ic" style="background:var(--sky-50);color:var(--sky-600)">' + ico('sparkles', 19) + '</span><span class="page-link-card__body"><b>图标库 · ' + window.ICON_LIB.length + ' 个线性图标</b><span>可搜索、可预览尺寸、点击复制 SVG；同时输出 assets/icons/*.svg</span></span><span class="page-link-card__go">' + ico('arrow-up-right', 15) + '</span></a>' +
        '<a class="page-link-card" href="pages/assistant.html"><span class="page-link-card__ic" style="background:var(--green-50);color:var(--green-600)">' + ico('bot', 19) + '</span><span class="page-link-card__body"><b>AI 智能客服演示</b><span>流式回答、工具轨迹、引用预览与工单草稿确认</span></span><span class="page-link-card__go">' + ico('arrow-up-right', 15) + '</span></a>' +
        '</div>' +
        '<div class="grid-2 mt-5" style="margin-top:20px">' +
        '<div class="spec-card"><div class="card-title-row"><h3 style="font-size:15px">' + ico('info', 17) + 'Mock 演示指南</h3><span class="pill-soft">离线运行</span></div>' +
        '<ul style="display:flex;flex-direction:column;gap:8px;font-size:13px;color:var(--ink-600);line-height:1.7">' +
        '<li><b style="color:var(--ink-800)">1. 打开方式：</b>直接用浏览器打开 <span class="mono">ui-design/index.html</span>，或打开 <span class="mono">pages/</span> 下的任意设计稿。</li>' +
        '<li><b style="color:var(--ink-800)">2. 角色切换：</b>设计稿顶部工具栏可一键切换「用户端 / 管理端」；登录页的快捷登录也可进入对应角色。</li>' +
        '<li><b style="color:var(--ink-800)">3. 数据联动：</b>购物车、收藏、订单、工单在页面间共享，保存在浏览器 <span class="mono">localStorage</span>（键前缀 <span class="mono">sg_v1_</span>）。</li>' +
        '<li><b style="color:var(--ink-800)">4. 重置数据：</b>清除本站点数据，或在浏览器控制台执行 <span class="mono">localStorage.clear()</span> 后刷新。</li>' +
        '</ul></div>' +
        '<div class="spec-card"><div class="card-title-row"><h3 style="font-size:15px">' + ico('folder', 17) + '目录结构</h3><span class="pill-soft">assets</span></div>' +
        '<div class="code-block">ui-design/\n├─ index.html            页面总览（本页）\n├─ design-system.html    设计规范\n├─ icons.html            图标库\n├─ pages/*.html          28 个独立页面设计稿\n└─ assets/\n   ├─ css/  tokens · base · components · layout · pages\n   ├─ js/   icons-data · icons · mock-data · shell · pages-* · app\n   ├─ icons/*.svg        单独图标文件与 sprite.svg\n   └─ img/products/*.svg 18 张本地商品占位插画</div></div>' +
        '</div></section>';

      return hero + '<div class="mt-4">' + chips + '</div>' + principles + pages + assets +
        '<div style="text-align:center;font-size:12px;color:var(--ink-400);margin-top:36px;line-height:1.8">拾光优选 · 商品推荐系统 UI 设计稿 · 浅色主题（青绿 + 天空蓝）· 所有页面数据均为虚构 Mock 演示<br>配色约束：不使用紫色与橙色，不启用深色配色</div>';
    }
  });

  /* ============ 设计规范 ============ */
  var SHADES = {
    brand: [['25', '#F5FDFC'], ['50', '#EAFBF8'], ['100', '#D2F6F1'], ['200', '#A6ECE4'], ['300', '#6FDCD2'], ['400', '#38C4B9'], ['500', '#14A89E'], ['600', '#0C8C84'], ['700', '#0C6F6A'], ['900', '#0F4846']],
    sky: [['25', '#F6FBFF'], ['50', '#EDF7FF'], ['100', '#DBEEFF'], ['200', '#BCE1FF'], ['300', '#8FCCFF'], ['400', '#5DB0F5'], ['500', '#3494E6'], ['600', '#2276C9'], ['700', '#1F5FA0'], ['800', '#1D4E82']],
    rose: [['50', '#FFF2F4'], ['100', '#FFE2E7'], ['200', '#FFC8D2'], ['300', '#FF9FB0'], ['400', '#F97390'], ['500', '#EC4C6F'], ['600', '#D63459'], ['700', '#B12648'], ['800', '#8E203B'], ['900', '#6F1830']],
    green: [['50', '#EDFAF3'], ['100', '#D5F4E3'], ['200', '#A9E8C7'], ['300', '#6FD8A6'], ['400', '#34BC85'], ['500', '#1CA36B'], ['600', '#158756'], ['700', '#116C46'], ['800', '#0D5638'], ['900', '#0A432C']],
    yellow: [['50', '#FEFCEB'], ['100', '#FDF6C8'], ['200', '#FBEA8E'], ['300', '#F7DC5C'], ['400', '#F1CE3D'], ['500', '#E5BF30'], ['600', '#C29E1F'], ['700', '#7F6412'], ['800', '#5F4A0E'], ['900', '#44350A']],
    ink: [['200', '#D5E1E4'], ['300', '#B2C2C7'], ['400', '#879BA1'], ['500', '#627B83'], ['600', '#47616A'], ['700', '#2E4A52'], ['800', '#1C3A42'], ['900', '#12292F'], ['line', '#E1ECEE'], ['canvas', '#F3F8F8']]
  };

  UI.define('design-system', {
    type: 'portal', navKey: 'design-system', title: '设计规范', route: 'design-system.html',
    render: function () {
      var colorRows = '<div class="spec-card"><div class="card-title-row"><h3>' + ico('layers', 18) + '品牌与语义色阶</h3><span class="pill-soft">悬停色块查看 HEX</span></div>' +
        [['brand', '青绿 Brand（主色）'], ['sky', '天空蓝 Sky（辅助）'], ['rose', '玫红 Rose（售价 / 危险）'], ['green', '森绿 Green（成功）'], ['yellow', '柠檬黄 Yellow（提醒）'], ['ink', '灰青 Ink（中性色）']].map(function (r) {
          return '<div class="swatch-row"><div class="swatch-row__label">' + r[1] + '<span>--' + r[0] + '-*</span></div><div class="swatch-row__shades">' +
            SHADES[r[0]].map(function (s) { return '<div class="shade" style="background:' + s[1] + '" data-hex="--' + r[0] + '-' + s[0] + ' · ' + s[1] + '"></div>'; }).join('') + '</div></div>';
        }).join('') + '</div>';

      var semantic = '<div class="spec-card"><div class="card-title-row"><h3>' + ico('sliders', 18) + '语义化令牌</h3><span class="pill-soft">tokens.css</span></div><div class="swatch-grid">' +
        [['--canvas', '#F3F8F8', '页面画布'], ['--surface', '#FFFFFF', '卡片表面'], ['--surface-soft', '#F8FBFB', '柔和表面'], ['--line', '#E1ECEE', '常规描边'], ['--line-strong', '#CBDCDF', '强描边'], ['--ink-900', '#12292F', '主文字'], ['--ink-600', '#47616A', '次文字'], ['--ink-400', '#879BA1', '辅助文字']].map(function (t) {
          return '<div class="swatch"><div class="swatch__color" style="background:' + t[1] + ';border-bottom:1px solid var(--line)"><span>' + t[1] + '</span></div><div class="swatch__meta"><b>' + t[2] + '</b>' + t[0] + '</div></div>';
        }).join('') + '</div>' +
        '<div class="alert alert--brand mt-4">' + ico('shield', 17) + '<div><b>配色红线：</b>全站不使用紫色与橙色系；售价与危险使用玫红，提醒使用柠檬黄；全部页面采用浅色主题，不提供深色配色。</div></div></div>';

      var typo = '<div class="spec-card"><div class="card-title-row"><h3>' + ico('file-text', 18) + '字体与排版</h3><span class="pill-soft">--font-sans / --font-num</span></div>' +
        [['拾光优选 · 懂你的商品推荐', '40px / 700 / -0.025em', 'font-size:40px;font-weight:700;letter-spacing:-0.025em;line-height:1.25'],
         ['页面主标题 H1', '32px / 700', 'font-size:32px;font-weight:700;line-height:1.3'],
         ['区块标题 H2', '24px / 650', 'font-size:24px;font-weight:650'],
         ['卡片标题 H3', '18px / 650', 'font-size:18px;font-weight:650'],
         ['正文 Body · 推荐理由让选择更简单', '14px / 400 / 1.6', 'font-size:14px;line-height:1.6;color:var(--ink-700)'],
         ['辅助说明 Caption · 数据更新于 2026-12-19 09:30', '12px / 400', 'font-size:12px;color:var(--ink-500)'],
         ['数字与价格 ¥1,286.00 · 18.6%', '24px / 700 / 等宽数字', 'font-size:24px;font-weight:700;font-family:var(--font-num)'],
         ['代码与参数 MODEL_NAME', '12px / mono', 'font-family:var(--font-mono);font-size:12px']
        ].map(function (t) {
          return '<div class="type-card"><div style="' + t[2] + '">' + esc(t[0]) + '</div><div class="type-card__spec">' + t[1] + '</div></div>';
        }).join('') + '</div>';

      var tokens = '<div class="grid-2"><div class="spec-card"><div class="card-title-row"><h3>' + ico('sliders', 18) + '间距 Spacing</h3><span class="pill-soft">4px 基准</span></div>' +
        '<div class="space-row">' + [['4', 'var(--space-1)'], ['8', 'var(--space-2)'], ['12', 'var(--space-3)'], ['16', 'var(--space-4)'], ['20', 'var(--space-5)'], ['24', 'var(--space-6)'], ['32', 'var(--space-8)'], ['40', 'var(--space-10)'], ['48', 'var(--space-12)'], ['64', 'var(--space-16)']].map(function (s) {
          return '<div class="space-item"><i style="--w:' + s[1] + '"></i>' + s[0] + 'px</div>';
        }).join('') + '</div>' +
        '<div class="spec-label" style="margin-top:20px">圆角 Radius</div>' +
        '<div class="radius-row">' + [['8', '--r-xs'], ['10', '--r-sm'], ['14', '--r-md'], ['18', '--r-lg'], ['24', '--r-xl'], ['30', '--r-2xl']].map(function (r) {
          return '<div class="radius-item" style="border-radius:' + r[0] + 'px">' + r[0] + '<span>' + r[1] + '</span></div>';
        }).join('') + '</div>' +
        '<div class="spec-label" style="margin-top:20px">阴影 Shadow</div>' +
        '<div class="shadow-row">' + [['xs', '--shadow-xs'], ['sm', '--shadow-sm'], ['md', '--shadow-md'], ['lg', '--shadow-lg'], ['brand', '--shadow-brand']].map(function (s) {
          return '<div class="shadow-item" style="box-shadow:var(' + s[1] + ')">shadow-' + s[0] + '</div>';
        }).join('') + '</div></div>' +
        '<div class="spec-card"><div class="card-title-row"><h3>' + ico('target', 18) + '动效与栅格</h3><span class="pill-soft">--ease</span></div>' +
        '<dl class="kv" style="grid-template-columns:120px minmax(0,1fr);row-gap:12px">' +
        '<dt>缓动曲线</dt><dd>标准 <span class="mono">cubic-bezier(.22,.61,.36,1)</span><br>弹性 <span class="mono">cubic-bezier(.34,1.4,.64,1)</span></dd>' +
        '<dt>时长</dt><dd>fast 140ms · base 220ms · slow 380ms</dd>' +
        '<dt>页面容器</dt><dd>最大宽度 <b>1240px</b>，左右内边距 24px（移动端 16px）</dd>' +
        '<dt>管理端外壳</dt><dd>侧边导航 <b>236px</b> + 顶部栏 <b>68px</b>，内容区内边距 24px 28px</dd>' +
        '<dt>商品网格</dt><dd>桌面端 4 列，间距 18px；设计稿画板 1440px 桌面基准</dd>' +
        '<dt>响应式断点</dt><dd>1180px / 960px / 640px（侧栏折叠为图标栏，导航隐藏）</dd>' +
        '<dt>无障碍</dt><dd>焦点可见描边 2px 青绿；状态均有文字与图标，不只依赖颜色</dd>' +
        '</dl>' +
        '<div class="demo-canvas mt-4" style="align-items:flex-start">' + UI.productCard('p07', { reason: 'NEW_EXPLORE', showReason: true }) + UI.productCard('p01', { reason: 'HOT_GLOBAL', showReason: true }) + '</div>' +
        '<div class="note mt-2">↑ 直接使用页面真实商品卡组件渲染的示例（含推荐理由 Chip 与悬停动效）。</div></div></div>';

      var reasonMap = Object.keys(M.reasons).map(function (code) {
        return '<div class="row-between" style="padding:7px 0;border-bottom:1px dashed var(--line-soft)"><span class="mono" style="font-size:11.5px">' + code + '</span>' + UI.reasonChip(code) + '</div>';
      }).join('');

      var components1 = '<div class="grid-2">' +
        '<div class="spec-card"><div class="spec-label">按钮 Button</div><div class="spec-block" style="margin-top:0;padding-top:0;border:0">' +
        '<div class="spec-row"><button class="btn btn-primary">' + ico('shopping-bag', 17) + '主要按钮</button><button class="btn btn-soft">柔和按钮</button><button class="btn btn-outline">描边按钮</button><button class="btn btn-ghost">幽灵按钮</button><button class="btn btn-sky">天空蓝</button><button class="btn btn-white">白色按钮</button></div>' +
        '<div class="spec-row mt-3"><button class="btn btn-danger btn-sm">' + ico('trash', 15) + '危险操作</button><button class="btn btn-danger-soft btn-sm">危险柔和</button><button class="btn btn-primary btn-xs">超小按钮</button><button class="btn btn-primary btn-sm" disabled>禁用状态</button><button class="btn btn-primary"><span class="icon-slot">' + ico('loader', 17, 'spin') + '</span>加载中</button><button class="icon-btn is-active" aria-label="图标按钮">' + ico('heart', 18) + '</button></div></div></div>' +
        '<div class="spec-card"><div class="spec-label">徽标 / 标签 / 推荐理由 Chip</div>' +
        '<div class="spec-row"><span class="badge badge--brand">' + ico('check', 13) + '已发布</span><span class="badge badge--sky"><span class="dot"></span>待发货</span><span class="badge badge--green">已完成</span><span class="badge badge--yellow">待支付</span><span class="badge badge--rose">已禁用</span><span class="badge badge--gray">草稿</span><span class="badge badge--solid">-20%</span><span class="badge badge--outline">拾光自营</span></div>' +
        '<div class="spec-row mt-3"><span class="tag tag--brand">主动降噪</span><span class="tag tag--sky">三模连接</span><span class="tag tag--rose">仅剩 8 件</span><span class="tag">40h 续航</span><span class="tag">18L 容量</span></div>' +
        '<div class="spec-row mt-3">' + Object.keys(M.reasons).map(function (c) { return UI.reasonChip(c); }).join('') + '</div></div></div>';

      var forms = '<div class="spec-card mt-4"><div class="spec-label">表单 Form</div><div class="form-grid form-grid--3">' +
        '<div class="field"><label class="label" for="ds-i1">普通输入框</label><input class="input" id="ds-i1" placeholder="请输入商品关键词"></div>' +
        '<div class="field"><label class="label" for="ds-i2">错误状态 <span class="req">*</span></label><input class="input is-error" id="ds-i2" value="abc"><div class="field-error">' + ico('alert-circle', 13) + ' 请输入正确的手机号</div></div>' +
        '<div class="field"><label class="label" for="ds-i3">带图标输入框</label><div class="input-wrap">' + ico('search', 17) + '<input class="input" id="ds-i3" placeholder="搜索订单、商品或用户"></div></div>' +
        '<div class="field"><label class="label" for="ds-s1">下拉选择</label><select class="select" id="ds-s1"><option>全部状态</option><option>待支付</option><option>待发货</option></select></div>' +
        '<div class="field span-2"><label class="label" for="ds-t1">多行文本</label><textarea class="textarea textarea--sm" id="ds-t1" placeholder="描述你遇到的问题…"></textarea></div>' +
        '<div class="field"><span class="label">复选框 / 单选框</span><div class="row gap-4" style="height:36px"><label class="check"><input type="checkbox" checked><span class="check__box">' + ico('check', 12) + '</span>记住我</label><label class="check check--radio"><input type="radio" name="ds-r" checked><span class="check__box"></span>标准配送</label><label class="check check--radio"><input type="radio" name="ds-r"><span class="check__box"></span>次日达</label></div></div>' +
        '<div class="field"><span class="label">开关 / 数量步进</span><div class="row gap-4" style="height:36px"><label class="switch"><input type="checkbox" checked><span class="switch__track"></span>个性化推荐</label><div class="qty"><button type="button" aria-label="减少">' + ico('minus', 14) + '</button><span>1</span><button type="button" aria-label="增加">' + ico('plus', 14) + '</button></div></div></div>' +
        '<div class="field"><span class="label">上传 Upload</span><button type="button" class="dropzone" style="padding:10px"><span class="dropzone__icon" style="width:32px;height:32px;border-radius:10px">' + ico('upload', 16) + '</span><b style="font-size:12px;color:var(--ink-700)">点击上传图片</b></button></div>' +
        '</div></div>';

      var navComps = '<div class="grid-2 mt-4">' +
        '<div class="spec-card"><div class="spec-label">标签页 / 胶囊 / 步骤条</div>' +
        '<div class="tabs mb-3"><button class="tab is-active">' + ico('bot', 15) + '全部会话<span class="count">12</span></button><button class="tab">待处理<span class="count">3</span></button><button class="tab">已完成<span class="count">9</span></button></div>' +
        '<div class="row gap-3 wrap mb-3"><div class="pill-tabs"><button class="pill-tab is-active">为你推荐</button><button class="pill-tab">热销榜单</button><button class="pill-tab">新品探索</button></div><div class="filter-pills"><button class="pill is-active">全部<span class="count">24</span></button><button class="pill">数码影音<span class="count">6</span></button><button class="pill">居家日用<span class="count">5</span></button></div></div>' +
        '<div class="steps"><span class="step is-done"><span class="step__num">' + ico('check', 13) + '</span>购物车</span><span class="step__line"></span><span class="step is-active"><span class="step__num">2</span>确认订单</span><span class="step__line"></span><span class="step"><span class="step__num">3</span>模拟支付</span><span class="step__line"></span><span class="step"><span class="step__num">4</span>下单完成</span></div></div>' +
        '<div class="spec-card"><div class="spec-label">头像 / 评分 / 时间线</div><div class="spec-row">' + UI.avatar('满', 'user') + UI.avatar('周', 'sky') + UI.avatar('陈', 'yellow') + UI.avatar('苏', 'rose') + UI.avatar('泽', 'green', 'lg') +
        '<span class="avatar-group"><span class="avatar avatar--user">满</span><span class="avatar avatar--sky">周</span><span class="avatar avatar--green">陈</span></span></div>' +
        '<div class="spec-row mt-3">' + UI.stars(5, { lg: true }) + '<b class="num">4.8</b><span class="caption">2,361 条评价</span><span class="badge badge--green badge--sm">好评率 96%</span></div>' +
        '<div class="timeline mt-3"><div class="timeline__item is-done"><span class="timeline__dot"></span><div class="timeline__title">提交订单</div><div class="timeline__time">12-18 21:40</div></div>' +
        '<div class="timeline__item is-done"><span class="timeline__dot"></span><div class="timeline__title">支付成功</div><div class="timeline__time">12-18 21:42</div></div>' +
        '<div class="timeline__item is-active"><span class="timeline__dot"></span><div class="timeline__title">仓库备货中</div><div class="timeline__time">12-19 08:30</div><div class="timeline__desc">预计 24 小时内发出</div></div></div></div></div>';

      var feedback = '<div class="grid-2 mt-4">' +
        '<div class="spec-card"><div class="spec-label">警告提示 Alert</div><div class="col gap-2">' +
        '<div class="alert alert--info">' + ico('info', 18) + '<div><b>提示：</b>答主内容由 AI 生成，请核对重要信息。</div></div>' +
        '<div class="alert alert--brand">' + ico('sparkles', 18) + '<div><b>推荐说明：</b>该商品来自你偏好的「居家日用」品类。</div></div>' +
        '<div class="alert alert--success">' + ico('check-circle', 18) + '<div><b>支付成功：</b>仓库将在 24 小时内为你发货。</div></div>' +
        '<div class="alert alert--warn">' + ico('alert-triangle', 18) + '<div><b>大促提醒：</b>物流预计比日常延迟 1–3 天送达。</div></div>' +
        '<div class="alert alert--danger">' + ico('alert-circle', 18) + '<div><b>索引失败：</b>第 3 节表格结构不完整，请修正后重新发布。</div></div></div>' +
        '<div class="spec-label" style="margin-top:18px">进度条 / 骨架屏</div>' +
        '<div class="meter-row"><span>商品评分</span><div class="progress progress--sm"><div class="progress__bar" style="width:86%"></div></div><span class="val">86%</span></div>' +
        '<div class="meter-row"><span>库存健康</span><div class="progress progress--sm progress--yellow"><div class="progress__bar" style="width:42%"></div></div><span class="val">42%</span></div>' +
        '<div class="spec-row mt-3"><div class="skeleton" style="width:80px;height:62px"></div><div style="flex:1"><div class="skeleton skeleton--text" style="width:65%"></div><div class="skeleton skeleton--text" style="width:90%"></div><div class="skeleton skeleton--text" style="width:40%;margin-bottom:0"></div></div></div></div>' +
        '<div class="spec-card"><div class="spec-label">浮层与反馈（可点击体验）</div>' +
        '<div class="spec-row"><button class="btn btn-outline btn-sm" data-act="ds-modal">' + ico('message-square', 15) + '打开弹窗 Modal</button>' +
        '<button class="btn btn-outline btn-sm" data-act="ds-drawer">' + ico('list', 15) + '打开抽屉 Drawer</button>' +
        '<button class="btn btn-outline btn-sm" data-act="ds-toast" data-msg="操作成功（Toast 示例）">' + ico('check-circle', 15) + '成功 Toast</button>' +
        '<button class="btn btn-outline btn-sm" data-act="ds-toast" data-type="info" data-msg="这是一条提示信息">' + ico('info', 15) + '信息 Toast</button>' +
        '<button class="btn btn-outline btn-sm" data-act="ds-toast" data-type="danger" data-msg="操作失败，请稍后重试">' + ico('x-circle', 15) + '错误 Toast</button></div>' +
        '<div class="spec-label" style="margin-top:18px">空状态 Empty / 分页 Pagination</div>' +
        '<div class="empty" style="padding:18px 12px"><div class="empty__art" style="width:64px;height:64px;border-radius:20px">' + ico('shopping-bag', 28) + '</div><h4>购物车还是空的</h4><p>去首页看看为你准备的推荐吧。</p></div>' +
        '<div class="pagination" style="padding-top:10px"><span class="pagination__info">第 1–8 条，共 24 条</span><button class="page-btn" disabled aria-label="上一页">' + ico('chevron-left', 15) + '</button><button class="page-btn is-active">1</button><button class="page-btn">2</button><button class="page-btn">3</button><button class="page-btn" aria-label="下一页">' + ico('chevron-right', 15) + '</button></div></div></div>';

      return '<div class="portal-section" style="margin-top:0"><div class="portal-section__head"><div><span class="eyebrow">' + ico('sliders', 15) + 'Design System</span><h2 style="margin-top:6px">拾光优选 · 设计规范</h2><p>设计令牌来自 assets/css/tokens.css，本页所有示例直接引用真实组件样式</p></div></div>' +
        colorRows + '<div class="mt-4">' + semantic + '</div></div>' +
        '<div class="portal-section">' + typo + '</div>' +
        '<div class="portal-section">' + tokens + '</div>' +
        '<div class="portal-section"><div class="portal-section__head"><div><h2>组件展示</h2><p>按钮、表单、导航、反馈与浮层，全部为可复用的真实样式</p></div></div>' + components1 + forms + navComps + feedback +
        '<div class="spec-card mt-4"><div class="card-title-row"><h3>' + ico('wand', 18) + '可解释推荐理由配色规则</h3><span class="pill-soft">9 类理由</span></div><div class="grid-3" style="gap:0 28px">' + reasonMap + '</div>' +
        '<div class="alert alert--brand mt-4">' + ico('info', 17) + '<div>理由代码与需求文档保持一致：热销类使用玫红（hot），探索类使用柠檬黄（explore），AI 筛选使用天空蓝（ai），偏好类使用森绿（pref），行为 / 内容 / 共现类使用品牌青绿。</div></div></div>' +
        '</div>';
    }
  });

  /* ============ 图标库 ============ */
  UI.define('icons', {
    type: 'portal', navKey: 'icons', title: '图标库', route: 'icons.html',
    mount: function () {
      var input = document.getElementById('icon-search');
      if (input) {
        input.addEventListener('input', function () { UI.portalActions.filterIcons(input.value); });
      }
    },
    render: function () {
      var groups = [], order = [];
      window.ICON_LIB.forEach(function (it) {
        if (order.indexOf(it.group) < 0) { order.push(it.group); groups.push({ name: it.group, items: [] }); }
        groups[order.indexOf(it.group)].items.push(it);
      });
      var sizes = [16, 20, 24, 32, 40];
      return '<div class="portal-section" style="margin-top:0"><div class="portal-section__head"><div><span class="eyebrow">' + ico('sparkles', 15) + 'Icon Library</span><h2 style="margin-top:6px">线性图标库 · <span id="icon-total">' + window.ICON_LIB.length + '</span> 个</h2>' +
        '<p>24×24 网格、1.8px 线宽、<span class="mono">stroke="currentColor"</span>，随文字颜色自动适配；点击任意图标即可复制 SVG 代码</p></div>' +
        '<div class="icon-search-row" style="margin:0"><div class="input-wrap">' + ico('search', 17) + '<input class="input" id="icon-search" type="search" placeholder="搜索图标名称、中文含义或分组…" aria-label="搜索图标"></div></div></div>' +
        '<div class="row-between wrap gap-3 mb-4"><div class="portal-chips">' +
        '<span class="portal-chip">' + ico('check', 13) + '当前显示 <b id="icon-count">' + window.ICON_LIB.length + '</b> 个</span>' +
        '<span class="portal-chip">' + ico('folder', 13) + '独立文件：assets/icons/{name}.svg</span>' +
        '<span class="portal-chip">' + ico('layers', 13) + '雪碧图：assets/icons/sprite.svg</span>' +
        '<span class="portal-chip">' + ico('sliders', 13) + '调用：window.icon(name, size, cls)</span></div></div>' +
        '<div class="grid-2 mb-4">' +
        '<div class="spec-card"><div class="spec-label">尺寸预览（16 / 20 / 24 / 32 / 40）</div><div class="icon-tile__size-demo">' +
        sizes.map(function (s) {
          return '<div class="text-center"><div style="display:inline-grid;place-items:center;width:' + (s + 28) + 'px;height:' + (s + 28) + 'px;border-radius:14px;background:var(--grad-brand-soft);color:var(--brand-700)">' + ico('sparkles', s) + '</div><div class="caption mt-1 mono">' + s + 'px</div></div>';
        }).join('') +
        '<div style="margin-left:8px" class="portal-chips">' + [['brand', 'var(--brand-600)'], ['sky', 'var(--sky-600)'], ['green', 'var(--green-600)'], ['yellow', 'var(--yellow-700)'], ['rose', 'var(--rose-500)'], ['ink', 'var(--ink-500)']].map(function (c) {
          return '<span style="color:' + c[1] + ';display:inline-grid;place-items:center;width:38px;height:38px;border-radius:11px;background:var(--surface-soft);border:1px solid var(--line-soft)">' + ico('heart', 20) + '</span>';
        }).join('') + '</div></div></div>' +
        '<div class="spec-card"><div class="spec-label">使用示例</div><div class="code-block">&lt;script src="assets/js/icons-data.js"&gt;&lt;/script&gt;\n&lt;script src="assets/js/icons.js"&gt;&lt;/script&gt;\n&lt;span class="icon-slot"&gt;$' + '{window.icon("shopping-bag", 20)}&lt;/span&gt;\n\n// 或直接引用独立文件\n&lt;img src="assets/icons/shopping-bag.svg" width="20" height="20" alt=""&gt;</div></div></div>' +
        '<div id="icon-empty" class="panel" hidden><div class="empty"><div class="empty__art">' + ico('search', 40) + '</div><h4>没有找到匹配的图标</h4><p>试试更短的关键词，例如「heart」「推荐」「订单」。</p></div></div>' +
        groups.map(function (g) {
          return '<section class="icon-group"><div class="icon-group__head"><span class="bar"></span><h3>' + esc(g.name) + '</h3><span class="badge badge--gray badge--sm">' + g.items.length + ' 个</span></div>' +
            '<div class="icon-grid">' + g.items.map(function (it) {
              return '<button class="icon-tile" data-act="copy-icon" data-name="' + it.name + '" data-search="' + esc((it.name + ' ' + it.label + ' ' + it.group).toLowerCase()) + '" title="点击复制 ' + it.name + '.svg">' +
                ico(it.name, 26) + '<b>' + it.name + '</b><span>' + esc(it.label) + '</span></button>';
            }).join('') + '</div></section>';
        }).join('') +
        '<div class="note mt-6" style="text-align:center;margin-top:30px">新增图标：在 <span class="mono">assets/js/icons-data.js</span> 的 <span class="mono">ICON_LIB</span> 中追加一条记录（name / label / group / body），再重新生成独立 SVG 文件即可。</div></div>';
    }
  });
})();
