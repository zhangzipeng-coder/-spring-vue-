/* ============================================================
   页面模板 · 管理端（经营概览 / 用户管理 / 分类管理）
   ============================================================ */
(function () {
  var UI = window.UI, M = window.MOCK, ico = window.icon;
  var esc = UI.esc;

  /* ---------- 手写 SVG 图表工具 ---------- */
  var gradSeq = 0;
  UI.lineChart = function (opts) {
    var W = 680, H = opts.height || 236, pl = 48, pr = 16, pt = 16, pb = 30;
    var labels = opts.labels, series = opts.series;
    var all = []; series.forEach(function (s) { all = all.concat(s.values); });
    var max = Math.max.apply(null, all) || 1;
    var mag = Math.pow(10, Math.floor(Math.log(max) / Math.LN10));
    var step = mag / 2; if (max / step <= 2) step = mag / 4;
    var niceMax = Math.ceil(max / step) * step;
    var plotW = W - pl - pr, plotH = H - pt - pb, base = H - pb;
    var xAt = function (i) { return pl + (labels.length <= 1 ? plotW / 2 : plotW * i / (labels.length - 1)); };
    var yAt = function (v) { return pt + (1 - v / niceMax) * plotH; };
    var fmt = function (v) { return v >= 10000 ? (v / 10000).toFixed(1).replace(/\.0$/, '') + '万' : (v >= 1000 ? (v / 1000).toFixed(v % 1000 ? 1 : 0) + 'k' : Math.round(v * 100) / 100); };

    var svg = '<svg viewBox="0 0 ' + W + ' ' + H + '" role="img" aria-label="' + esc(opts.title || '趋势图') + '"><defs>';
    series.forEach(function (s, si) {
      gradSeq++;
      s._gid = 'lg' + gradSeq;
      svg += '<linearGradient id="' + s._gid + '" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="' + s.color + '" stop-opacity="0.24"/><stop offset="1" stop-color="' + s.color + '" stop-opacity="0"/></linearGradient>';
    });
    svg += '</defs>';
    for (var g = 0; g <= 4; g++) {
      var gy = pt + plotH * g / 4;
      svg += '<line x1="' + pl + '" y1="' + gy.toFixed(1) + '" x2="' + (W - pr) + '" y2="' + gy.toFixed(1) + '" stroke="#E3EEEF" stroke-width="1" stroke-dasharray="' + (g === 4 ? '0' : '3 5') + '"/>';
      svg += '<text x="' + (pl - 8) + '" y="' + (gy + 3.5).toFixed(1) + '" text-anchor="end" font-size="10.5" fill="#879BA1" font-family="Inter,sans-serif">' + fmt(niceMax * (4 - g) / 4) + '</text>';
    }
    labels.forEach(function (lb, i) {
      svg += '<text x="' + xAt(i).toFixed(1) + '" y="' + (H - 9) + '" text-anchor="middle" font-size="10.5" fill="#879BA1" font-family="Inter,sans-serif">' + esc(lb) + '</text>';
    });
    series.forEach(function (s) {
      var pts = s.values.map(function (v, i) { return [xAt(i), yAt(v)]; });
      var line = pts.map(function (p, i) { return (i ? 'L' : 'M') + p[0].toFixed(1) + ' ' + p[1].toFixed(1); }).join(' ');
      if (s.area !== false) {
        svg += '<path d="' + line + ' L' + pts[pts.length - 1][0].toFixed(1) + ' ' + base + ' L' + pts[0][0].toFixed(1) + ' ' + base + ' Z" fill="url(#' + s._gid + ')"/>';
      }
      svg += '<path d="' + line + '" fill="none" stroke="' + s.color + '" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"/>';
      pts.forEach(function (p) {
        svg += '<circle cx="' + p[0].toFixed(1) + '" cy="' + p[1].toFixed(1) + '" r="3.4" fill="#fff" stroke="' + s.color + '" stroke-width="2"/>';
      });
    });
    return '<div class="chart-box">' + svg + '</div>';
  };

  UI.donut = function (segs, centerTop, centerBottom, size) {
    var s = size || 150, r = 52, sw = 18, c = 2 * Math.PI * r, cx = s / 2, cy = s / 2;
    var off = 0, circles = '';
    segs.forEach(function (g) {
      var len = c * g.value / 100;
      circles += '<circle cx="' + cx + '" cy="' + cy + '" r="' + r + '" fill="none" stroke="' + g.color + '" stroke-width="' + sw + '" stroke-dasharray="' + len.toFixed(2) + ' ' + (c - len).toFixed(2) + '" stroke-dashoffset="' + (-off).toFixed(2) + '"/>';
      off += len;
    });
    return '<svg width="' + s + '" height="' + s + '" viewBox="0 0 ' + s + ' ' + s + '" role="img">' +
      '<g transform="rotate(-90 ' + cx + ' ' + cy + ')"><circle cx="' + cx + '" cy="' + cy + '" r="' + r + '" fill="none" stroke="#EAF3F3" stroke-width="' + sw + '"/>' + circles + '</g>' +
      '<text x="' + cx + '" y="' + (cy - 1) + '" text-anchor="middle" font-size="21" font-weight="700" fill="#12292F" font-family="Inter,sans-serif">' + centerTop + '</text>' +
      '<text x="' + cx + '" y="' + (cy + 17) + '" text-anchor="middle" font-size="10.5" fill="#879BA1">' + centerBottom + '</text></svg>';
  };

  UI.kpiMini = function (label, value, small, icon) {
    return '<div class="kpi-mini"><span>' + (icon ? ico(icon, 13) : '') + label + '</span><b>' + value + (small ? '<small>' + small + '</small>' : '') + '</b></div>';
  };

  /* 简易分页条（供管理端复用） */
  UI.adminPager = function (total, page, per, act) {
    var pages = Math.max(1, Math.ceil(total / per));
    var btns = '';
    for (var i = 1; i <= pages; i++) btns += '<button class="page-btn' + (i === page ? ' is-active' : '') + '" data-act="' + act + '" data-page="' + i + '">' + i + '</button>';
    return '<div class="pagination"><span class="pagination__info">第 ' + (total ? (page - 1) * per + 1 : 0) + '–' + Math.min(total, page * per) + ' 条，共 ' + total + ' 条</span>' +
      '<button class="page-btn" data-act="' + act + '" data-page="' + (page - 1) + '"' + (page <= 1 ? ' disabled' : '') + ' aria-label="上一页">' + ico('chevron-left', 15) + '</button>' + btns +
      '<button class="page-btn" data-act="' + act + '" data-page="' + (page + 1) + '"' + (page >= pages ? ' disabled' : '') + ' aria-label="下一页">' + ico('chevron-right', 15) + '</button></div>';
  };

  /* ============ 经营概览 ============ */
  UI.define('admin', {
    type: 'admin', title: '经营概览', route: '/admin',
    notes: [
      { title: '布局与视觉', icon: 'layout', items: ['左侧 236px 管理端导航（概览 / 商品与交易 / 推荐与 AI 三组），顶部为面包屑、页面标题、全局搜索与管理员菜单', '首行 5 张核心指标卡，其后为「趋势图 + 占比环图」「场景效果表 + 热销榜」两行双栏布局', '底部并排展示推荐运营与 AI 服务两张摘要卡，以及最近任务与快捷入口'] },
      { title: '图表实现', icon: 'bar-chart', items: ['趋势折线图、占比环图均为手写内联 SVG，不依赖任何图表库或网络资源', '全部使用青绿、天空蓝、森绿、柠檬黄、玫红五个色系，避免紫色与橙色', '折线图带渐变面积与数据点，环图中心直接展示核心占比数值'] },
      { title: 'Mock 说明', icon: 'info', text: '页面顶部的时间范围切换、导出报表等操作会给出 Toast 提示；所有数值均为虚构演示数据。' }
    ],
    render: function () {
      var d = M.dashboard;
      var range = UI.ui.dashRange || (UI.ui.dashRange = '7d');

      var stats = '<div class="dash-stats">' + d.stats.map(function (s) {
        return '<div class="stat-card"><div class="stat-card__top"><span class="stat-card__label">' + s.label + '</span><span class="stat-card__icon stat-card__icon--' + s.tone + '">' + ico(s.icon, 19) + '</span></div>' +
          '<div class="stat-card__value">' + (s.prefix || '') + s.value + (s.unit ? '<small>' + s.unit + '</small>' : '') + '</div>' +
          '<div class="stat-card__foot"><span class="' + (s.up ? 'trend-up' : 'trend-down') + '">' + ico(s.up ? 'trend-up' : 'trend-down', 14) + s.delta + '</span><span>' + s.foot + '</span></div></div>';
      }).join('') + '</div>';

      var trendPanel = '<div class="panel"><div class="panel__head"><div><h3>' + ico('trend-up', 17) + '成交额趋势</h3><div class="caption" style="margin-top:2px">近 7 天全部成交额与推荐引导成交额（单位：元）</div></div>' +
        '<div class="chart-legend"><span><i class="lg-line" style="background:#14A89E;display:inline-block;width:14px;height:3px;border-radius:2px;margin-right:5px;vertical-align:3px"></i>全部成交额</span>' +
        '<span><i class="lg-line" style="background:#3494E6;display:inline-block;width:14px;height:3px;border-radius:2px;margin-right:5px;vertical-align:3px"></i>推荐引导成交额</span></div></div>' +
        '<div class="panel__body">' + UI.lineChart({
          labels: d.trend.labels, height: 250,
          series: [{ name: '全部成交额', color: '#14A89E', values: d.trend.all }, { name: '推荐引导成交额', color: '#3494E6', values: d.trend.rec }]
        }) + '</div></div>';

      var sharePanel = '<div class="panel"><div class="panel__head"><h3>' + ico('pie-chart', 17) + '推荐场景引导占比</h3><span class="badge badge--brand badge--sm">近 7 天</span></div>' +
        '<div class="panel__body"><div class="donut-wrap">' +
        UI.donut(d.share, '46%', '首页信息流占比', 156) +
        '<div class="donut-legend">' + d.share.map(function (s) {
          return '<div class="donut-legend__item"><i style="background:' + s.color + '"></i><span>' + s.name + '</span><b>' + s.value + '%</b></div>';
        }).join('') + '</div></div>' +
        '<div class="alert alert--brand mt-4" style="padding:10px 12px;font-size:12px">' + ico('info', 15) + '<div>推荐引导成交额占总成交额约 <b>39.8%</b>，较上周提升 2.4 个百分点。</div></div></div></div>';

      var sceneTable = '<div class="panel"><div class="panel__head"><h3>' + ico('target', 17) + '推荐场景效果</h3><a class="link-btn" href="admin-recommend.html">推荐运营' + ico('arrow-right', 14) + '</a></div>' +
        '<div class="table-scroll"><table class="table scene-table"><thead><tr><th>场景</th><th class="col-num">曝光</th><th class="col-num">点击</th><th class="col-num">CTR</th><th class="col-num">转化率</th><th class="col-num">引导订单</th><th class="col-num">引导 GMV</th></tr></thead><tbody>' +
        d.scenes.map(function (s) {
          return '<tr><td><div class="cell-main">' + s.name + '</div><div class="cell-sub mono">' + s.code + '</div></td>' +
            '<td class="col-num">' + UI.fmt(s.exposure) + '</td><td class="col-num">' + UI.fmt(s.click) + '</td>' +
            '<td class="col-num"><b>' + s.ctr + '</b> <span class="trend-up" style="font-size:11px">' + s.trend + '</span></td>' +
            '<td class="col-num">' + s.conv + '</td><td class="col-num">' + s.order + '</td><td class="col-num"><b>¥' + UI.fmt(s.gmv) + '</b></td></tr>';
        }).join('') + '</tbody></table></div></div>';

      var maxSales = Math.max.apply(null, d.top.map(function (id) { return UI.product(id).sales; }));
      var topPanel = '<div class="panel"><div class="panel__head"><h3>' + ico('flame', 17) + '热销商品 TOP 5</h3><a class="link-btn" href="admin-products.html">商品管理' + ico('arrow-right', 14) + '</a></div>' +
        '<div class="panel__body"><div class="rank-list">' + d.top.map(function (id, i) {
          var p = UI.product(id);
          return '<div class="rank-item"><span class="rank-no">' + (i + 1) + '</span><span class="rank-item__img"><img src="' + UI.img(p.img) + '" alt=""></span>' +
            '<span class="rank-item__name">' + esc(p.name) + '</span><span class="rank-item__val">¥' + UI.fmt(p.price * Math.round(p.sales / 100)) + '</span></div>' +
            '<div style="padding-left:32px;margin-top:-6px" class="row gap-2"><span class="rank-bar" style="max-width:calc(100% - 140px)"><i style="width:' + Math.round(p.sales / maxSales * 100) + '%"></i></span><span class="caption">已售 ' + UI.salesText(p.sales) + '</span></div>';
        }).join('') + '</div></div></div>';

      var recS = d.recSummary, aiS = d.aiSummary;
      var summary = '<div class="dash-summary mb-4">' +
        '<div class="summary-card summary-card--rec"><div class="summary-card__head"><h3>' + ico('target', 17) + '推荐运营摘要</h3><span class="badge badge--brand badge--sm">当前版本 ' + M.recommend.currentVersion + '</span></div>' +
        '<div class="summary-metrics"><div class="summary-metric"><span>推荐命中率</span><b>' + recS.hitRate + '</b></div><div class="summary-metric"><span>商品覆盖率</span><b>' + recS.coverage + '</b></div><div class="summary-metric"><span>多样性指数</span><b>' + recS.diversity + '</b></div></div>' +
        '<div class="summary-card__foot"><span class="trend-up">' + ico('trend-up', 14) + '命中率 ' + recS.hitDelta + '</span><a class="link-btn" href="admin-recommend.html">调整权重与版本' + ico('arrow-right', 14) + '</a></div></div>' +
        '<div class="summary-card summary-card--ai"><div class="summary-card__head"><h3>' + ico('bot', 17) + 'AI 服务摘要</h3><span class="badge badge--sky badge--sm">近 7 天</span></div>' +
        '<div class="summary-metrics"><div class="summary-metric"><span>AI 会话数</span><b>' + UI.fmt(aiS.sessions) + '</b></div><div class="summary-metric"><span>转人工工单率</span><b>' + aiS.ticketRate + '</b></div><div class="summary-metric"><span>知识命中率</span><b>' + aiS.hitRate + '</b></div></div>' +
        '<div class="summary-card__foot"><span class="trend-up">' + ico('trend-up', 14) + '会话量 ' + aiS.sessionsDelta + '</span><a class="link-btn" href="admin-ai-quality.html">查看质量评测' + ico('arrow-right', 14) + '</a></div></div></div>';

      var recentJobs = '<div class="panel"><div class="panel__head"><h3>' + ico('server', 17) + '最近任务</h3><a class="link-btn" href="admin-jobs.html">任务中心' + ico('arrow-right', 14) + '</a></div>' +
        '<div class="panel__body" style="padding-top:8px;padding-bottom:8px">' + M.jobs.slice(0, 4).map(function (j) {
          var st = M.jobStatus[j.status];
          return '<div class="version-item"><span class="version-item__v" style="' + (j.status === 'RUNNING' ? 'background:var(--sky-50);color:var(--sky-600)' : (j.status === 'FAILED' ? 'background:var(--rose-50);color:var(--rose-600)' : 'background:var(--green-50);color:var(--green-600)')) + '">' + ico(j.status === 'RUNNING' ? 'loader' : (j.status === 'FAILED' ? 'x-circle' : 'check-circle'), 17, j.status === 'RUNNING' ? 'spin' : '') + '</span>' +
            '<div class="version-item__body"><div class="version-item__title">' + esc(j.label) + ' <span class="mono" style="font-weight:400;color:var(--ink-400)">' + j.id + '</span></div><div class="version-item__meta">' + M.jobTrigger[j.trigger] + ' · ' + j.start + ' · 耗时 ' + j.duration + '</div></div>' +
            '<span class="badge ' + st.cls + ' badge--sm">' + (j.status === 'RUNNING' ? '<span class="dot"></span>' : '') + st.label + '</span></div>';
        }).join('') + '</div></div>';

      var quick = '<div class="panel"><div class="panel__head"><h3>' + ico('zap', 17) + '快捷入口</h3><span class="caption">常用运营操作</span></div><div class="panel__body">' +
        '<div class="job-trigger-grid">' +
        '<a class="job-trigger" href="admin-recommend.html"><span class="job-trigger__ic">' + ico('target', 17) + '</span><div class="grow"><b>推荐运营</b><span>权重 · 版本 · 评测</span></div>' + ico('chevron-right', 15, 'go') + '</a>' +
        '<a class="job-trigger" href="admin-ai-knowledge.html"><span class="job-trigger__ic">' + ico('book', 17) + '</span><div class="grow"><b>知识库</b><span>12 篇文档 · 1 篇失败</span></div>' + ico('chevron-right', 15, 'go') + '</a>' +
        '<a class="job-trigger" href="admin-ai-tickets.html"><span class="job-trigger__ic">' + ico('headset', 17) + '</span><div class="grow"><b>AI 工单</b><span>' + UI.adminCounts().tickets + ' 张待跟进</span></div>' + ico('chevron-right', 15, 'go') + '</a>' +
        '<a class="job-trigger" href="admin-ai-quality.html"><span class="job-trigger__ic">' + ico('shield', 17) + '</span><div class="grow"><b>AI 质量</b><span>案例复核与评测</span></div>' + ico('chevron-right', 15, 'go') + '</a>' +
        '</div><div class="divider"></div><div class="caption mb-2">站内热搜词</div><div class="portal-chips">' + d.hotSearch.map(function (w) { return '<span class="portal-chip">' + ico('search', 12) + w + '</span>'; }).join('') + '</div></div></div>';

      var content = '<div class="admin-page-head"><div><h2>今日经营概况</h2><div class="sub">数据更新于 ' + d.updatedAt + ' · 以下均为 Mock 演示数据</div></div>' +
        '<div class="row gap-2 wrap"><div class="pill-tabs">' + [['7d', '近 7 天'], ['30d', '近 30 天'], ['90d', '近 90 天']].map(function (r) {
          return '<button class="pill-tab' + (range === r[0] ? ' is-active' : '') + '" data-act="dash-range" data-val="' + r[0] + '">' + r[1] + '</button>';
        }).join('') + '</div><button class="btn btn-outline btn-sm" data-act="dash-export">' + ico('download', 15) + '导出报表</button></div></div>' +
        stats + '<div class="dash-row">' + trendPanel + sharePanel + '</div>' +
        '<div class="dash-row" style="grid-template-columns:minmax(0,1.65fr) minmax(0,1fr)">' + sceneTable + topPanel + '</div>' +
        summary + '<div class="dash-row" style="margin-bottom:0">' + recentJobs + quick + '</div>';

      return UI.adminShell('dashboard', { title: '经营概览', group: '概览' }, content);
    }
  });

  /* ============ 用户管理 ============ */
  function usersState() {
    if (!UI.ui.ausers) UI.ui.ausers = { q: '', status: 'ALL', role: 'ALL', page: 1 };
    return UI.ui.ausers;
  }
  UI.usersState = usersState;

  UI.define('admin-users', {
    type: 'admin', title: '用户管理', route: '/admin/users',
    notes: [
      { title: '布局与视觉', icon: 'layout', items: ['顶部 4 个紧凑指标（总用户、今日新增、近 7 日活跃、禁用账号）', '筛选工具条 + 数据表格 + 分页脚注，是管理端列表页的标准范式', '用户列展示头像、昵称、ID 与等级；偏好品类使用标签组呈现'] },
      { title: '交互与状态', icon: 'zap', items: ['支持按昵称 / 手机号 / 邮箱 / ID 搜索，并按状态、角色筛选', '「详情」打开右侧抽屉，展示账户信息、偏好品类与最近行为时间线', '「禁用 / 启用」即时切换账号状态，状态徽标与侧栏计数同步变化', '分页每页 8 条；切换筛选会自动回到第 1 页'] },
      { title: 'Mock 说明', icon: 'info', text: '用户数据为本地 Mock 列表，状态变更保存在当前页面内存中，刷新后恢复初始状态。' }
    ],
    render: function () {
      var s = usersState();
      var list = M.adminUsers.filter(function (u) {
        if (s.status !== 'ALL' && u.status !== s.status) return false;
        if (s.role !== 'ALL' && u.role !== s.role) return false;
        if (s.q) {
          var kw = s.q.toLowerCase();
          if ((u.name + u.phone + u.email + u.id).toLowerCase().indexOf(kw) < 0) return false;
        }
        return true;
      });
      var per = 8, pages = Math.max(1, Math.ceil(list.length / per));
      if (s.page > pages) s.page = pages;
      var cur = list.slice((s.page - 1) * per, s.page * per);
      var disabled = M.adminUsers.filter(function (u) { return u.status === 'DISABLED'; }).length;

      var kpis = '<div class="kpi-strip mb-4">' +
        UI.kpiMini('注册用户总数', '5,286', '人', 'users') +
        UI.kpiMini('今日新增', '64', '较昨日 +4.2%', 'user') +
        UI.kpiMini('近 7 日活跃', '1,842', '占比 34.8%', 'activity') +
        UI.kpiMini('禁用账号', String(disabled), '当前演示列表', 'ban') + '</div>';

      var toolbar = '<div class="admin-toolbar"><div class="admin-toolbar__left">' +
        '<form class="input-wrap" data-form="au-search" style="min-width:230px">' + ico('search', 16) +
        '<input class="input" type="search" name="q" value="' + esc(s.q) + '" placeholder="搜索昵称 / 手机号 / 邮箱 / ID" aria-label="搜索用户">' +
        '<button type="submit" class="input-wrap__btn" aria-label="提交搜索" style="right:20px">' + ico('arrow-right', 15) + '</button></form>' +
        '<select class="select select--sm" style="width:132px" data-act="au-status" aria-label="按状态筛选">' +
        [['ALL', '全部状态'], ['ACTIVE', '正常'], ['DISABLED', '已禁用']].map(function (o) { return '<option value="' + o[0] + '"' + (s.status === o[0] ? ' selected' : '') + '>' + o[1] + '</option>'; }).join('') + '</select>' +
        '<select class="select select--sm" style="width:132px" data-act="au-role" aria-label="按角色筛选">' +
        [['ALL', '全部角色'], ['USER', '普通用户'], ['ADMIN', '管理员']].map(function (o) { return '<option value="' + o[0] + '"' + (s.role === o[0] ? ' selected' : '') + '>' + o[1] + '</option>'; }).join('') + '</select>' +
        '</div><div class="row gap-2"><button class="btn btn-outline btn-sm" data-act="toast" data-msg="已导出用户列表（Mock CSV）">' + ico('download', 15) + '导出</button></div></div>';

      var rows = cur.length ? cur.map(function (u) {
        return '<tr><td><div class="table-product"><span class="avatar avatar--' + u.color + '">' + u.avatar + '</span><div><div class="cell-main">' + esc(u.name) + '</div><div class="cell-sub mono">' + u.id + ' · ' + esc(u.level) + '</div></div></div></td>' +
          '<td><div>' + u.phone + '</div><div class="cell-sub">' + esc(u.email) + '</div></td>' +
          '<td>' + (u.role === 'ADMIN' ? '<span class="badge badge--sky">ADMIN</span>' : '<span class="badge badge--brand">USER</span>') + '</td>' +
          '<td>' + (u.cats.length ? '<div class="tag-group">' + u.cats.map(function (c) { return '<span class="tag">' + esc(c) + '</span>'; }).join('') + '</div>' : '<span class="subtle">—</span>') + '</td>' +
          '<td class="col-num"><div class="cell-main">' + u.orders + ' 单</div><div class="cell-sub">¥' + UI.fmt(u.spent) + '</div></td>' +
          '<td>' + '<span class="badge ' + M.userStatus[u.status].cls + '"><span class="dot"></span>' + M.userStatus[u.status].label + '</span></td>' +
          '<td class="num" style="font-size:12.5px">' + u.joined + '</td>' +
          '<td><div class="table-actions"><button class="link-btn" data-act="au-view" data-id="' + u.id + '">详情</button>' +
          (u.role === 'USER' ? '<button class="link-btn ' + (u.status === 'ACTIVE' ? 'danger' : '') + '" data-act="au-toggle" data-id="' + u.id + '">' + (u.status === 'ACTIVE' ? '禁用' : '启用') + '</button>' : '') + '</div></td></tr>';
      }).join('') : '<tr><td colspan="8"><div class="empty" style="padding:36px 20px"><div class="empty__art" style="width:70px;height:70px;border-radius:22px">' + ico('users', 30) + '</div><h4>没有符合条件的用户</h4><p>试试调整搜索关键词或筛选条件。</p></div></td></tr>';

      var table = '<div class="admin-table-card"><div class="table-scroll"><table class="table"><thead><tr><th>用户</th><th>联系方式</th><th>角色</th><th>偏好品类</th><th class="col-num">订单 / 消费</th><th>状态</th><th>注册时间</th><th>操作</th></tr></thead><tbody>' + rows + '</tbody></table></div>' +
        '<div class="admin-table-foot"><span>共 ' + list.length + ' 位用户 · 每页 ' + per + ' 条</span>' + UI.adminPager(list.length, s.page, per, 'au-page') + '</div></div>';

      var content = '<div class="admin-page-head"><div><h2>用户管理</h2><div class="sub">查看注册用户、偏好品类与消费概况，可禁用异常账号</div></div>' +
        '<span class="pill-soft">' + ico('shield', 12) + ' 数据为演示用途</span></div>' + kpis + toolbar + table;

      return UI.adminShell('users', { title: '用户管理', group: '概览' }, content);
    }
  });

  UI.openUserDrawer = function (id) {
    var u = M.adminUsers.filter(function (x) { return x.id === id; })[0]; if (!u) return;
    var body = '<div class="row gap-3 mb-4">' + UI.avatar(u.avatar, u.color, 'lg') +
      '<div><div class="fw-700 fs-16" style="color:var(--ink-900)">' + esc(u.name) + ' <span class="badge ' + (u.role === 'ADMIN' ? 'badge--sky' : 'badge--brand') + ' badge--sm">' + u.role + '</span> <span class="badge ' + M.userStatus[u.status].cls + ' badge--sm">' + M.userStatus[u.status].label + '</span></div>' +
      '<div class="caption mt-1">' + u.id + ' · ' + esc(u.level) + ' · ' + u.joined + ' 注册</div></div></div>' +
      '<dl class="kv mb-4"><dt>手机号</dt><dd class="num">' + u.phone + '</dd><dt>邮箱</dt><dd>' + esc(u.email) + '</dd><dt>累计订单</dt><dd>' + u.orders + ' 单</dd><dt>累计消费</dt><dd class="num">¥' + UI.fmt(u.spent) + '</dd><dt>最近活跃</dt><dd class="num">' + u.last + '</dd></dl>' +
      '<div class="qd-block"><div class="qd-label">' + ico('heart', 14) + '偏好品类</div>' + (u.cats.length ? '<div class="tag-group">' + u.cats.map(function (c) { return '<span class="tag tag--brand">' + esc(c) + '</span>'; }).join('') + '</div>' : '<span class="subtle">未设置</span>') + '</div>' +
      '<div class="qd-block"><div class="qd-label">' + ico('activity', 14) + '最近行为</div><div class="timeline">' + u.behaviors.map(function (b, i) {
        var parts = b.split(' ');
        return '<div class="timeline__item ' + (i === 0 ? 'is-active' : 'is-done') + '"><span class="timeline__dot"></span><div class="timeline__title" style="font-weight:500">' + esc(parts.slice(1).join(' ')) + '</div><div class="timeline__time">' + esc(parts[0]) + '</div></div>';
      }).join('') + '</div></div>';
    UI.drawer({
      title: '用户详情', sub: '账号信息、推荐偏好与近期行为',
      body: body,
      foot: (u.role === 'USER' ? '<button class="btn ' + (u.status === 'ACTIVE' ? 'btn-danger-soft' : 'btn-primary') + ' btn-sm" data-act="au-toggle" data-id="' + u.id + '">' + (u.status === 'ACTIVE' ? ico('ban', 15) + '禁用账号' : ico('check', 15) + '启用账号') + '</button>' : '') +
        '<button class="btn btn-outline btn-sm" data-close>关闭</button>'
    });
  };

  /* ============ 分类管理 ============ */
  var ICON_CHOICES = ['grid', 'headphones', 'keyboard', 'bed', 'cup', 'drop', 'coffee', 'dumbbell', 'bag', 'lamp', 'book', 'toy', 'shoe', 'monitor', 'watch'];

  function catsState() {
    if (!UI.ui.acats) {
      var c = M.cats[2];
      UI.ui.acats = { id: c.id, sub: '灯具照明', icon: c.icon };
    }
    var st = UI.ui.acats;
    if (!M.cats.some(function (c) { return c.id === st.id; })) st.id = M.cats[0].id;
    return st;
  }
  UI.catsState = catsState;

  UI.define('admin-categories', {
    type: 'admin', title: '分类管理', route: '/admin/categories',
    notes: [
      { title: '布局与视觉', icon: 'layout', items: ['左侧 330px 分类树：一级分类卡片展开后以两列展示二级分类', '右侧为编辑表单面板，包含名称、上级分类、排序、状态、描述与图标选择器', '表单下方展示「分类商品分布」进度条，帮助运营判断分类健康度'] },
      { title: '交互与状态', icon: 'zap', items: ['点击一级分类或二级分类会切换当前编辑对象并回填表单', '图标选择器提供 14 个线性图标，点击即时切换选中态', '保存修改会更新分类树名称、图标与描述并弹出提示', '删除分类时若分类下仍有商品会阻止删除；空二级分类可删除', '支持新增一级分类，新增后可立即在表单中编辑'] },
      { title: 'Mock 说明', icon: 'info', text: '分类变更为本地内存修改，仅用于演示交互；商品与分类的统计数量实时根据 Mock 商品计算。' }
    ],
    render: function () {
      var st = catsState();
      var c = UI.cat(st.id);
      var editingSub = !!st.sub;
      var curName = editingSub ? st.sub : c.name;
      var curSort = (editingSub ? c.children.map(function (x) { return x.name; }).indexOf(st.sub) : M.cats.indexOf(c)) + 1;
      var statusOn = c.status !== 'OFF';
      var totalProducts = M.products.length;

      var tree = '<div class="cat-tree">' + M.cats.map(function (cat) {
        var isActive = cat.id === st.id;
        var cnt = UI.catCount(cat.id);
        return '<div class="cat-node' + (isActive ? ' is-active' : '') + '">' +
          '<button class="cat-node__head" data-act="cat-select" data-id="' + cat.id + '"><span class="cat-node__icon">' + ico(cat.icon, 17) + '</span>' +
          '<span class="cat-node__name">' + esc(cat.name) + '</span><span class="cat-node__meta">' + cat.children.length + ' 子类 · ' + cnt + ' 件</span>' + ico(isActive ? 'chevron-up' : 'chevron-down', 15) + '</button>' +
          (isActive && cat.children.length ? '<div class="cat-node__children">' + cat.children.map(function (ch) {
            var cc = UI.catCount(cat.id, ch.name);
            return '<button class="cat-child' + (st.sub === ch.name ? ' is-active' : '') + '" data-act="cat-sub" data-name="' + esc(ch.name) + '"><span>' + esc(ch.name) + '</span><span class="cnt">' + cc + '</span></button>';
          }).join('') + '</div>' : '') + '</div>';
      }).join('') + '</div>';

      var iconPicker = '<div class="icon-picker">' + ICON_CHOICES.map(function (n) {
        return '<button type="button" class="icon-pick' + (st.icon === n ? ' is-active' : '') + '" data-act="cat-icon" data-icon="' + n + '" title="' + n + '" aria-label="选择图标 ' + n + '">' + ico(n, 19) + '</button>';
      }).join('') + '</div>';

      var form = '<div class="form-panel"><div class="form-panel__head"><div><h3>' + ico('edit', 17) + ' 编辑分类</h3><div class="caption" style="margin-top:2px">' + (editingSub ? '当前编辑二级分类：' + ico('chevron-right', 12) + ' ' + esc(c.name) : '当前编辑一级分类') + '</div></div>' +
        '<span class="badge badge--brand badge--sm">' + (editingSub ? '二级分类' : '一级分类') + '</span></div>' +
        '<div class="form-grid">' +
        '<div class="field"><label class="label" for="cat-name">分类名称 <span class="req">*</span></label><input class="input" id="cat-name" value="' + esc(curName) + '" maxlength="12" placeholder="请输入分类名称"></div>' +
        '<div class="field"><label class="label" for="cat-parent">上级分类</label><select class="select" id="cat-parent"' + (editingSub ? ' disabled' : '') + '><option value="">无（作为一级分类）</option>' +
        M.cats.map(function (x) { return '<option value="' + x.id + '"' + (!editingSub && x.id === c.id ? ' selected' : '') + '>' + esc(x.name) + '</option>'; }).join('') + '</select></div>' +
        '<div class="field"><label class="label" for="cat-sort">排序值</label><input class="input" id="cat-sort" type="number" min="1" max="99" value="' + curSort + '"><div class="hint">数值越小越靠前，对应首页分类导航顺序</div></div>' +
        '<div class="field"><label class="label">分类状态</label><div style="height:42px;display:flex;align-items:center"><label class="switch"><input type="checkbox" id="cat-status"' + (statusOn ? ' checked' : '') + '><span class="switch__track"></span><span id="cat-status-text">' + (statusOn ? '启用（前台展示）' : '停用（前台隐藏）') + '</span></label></div></div>' +
        '<div class="field span-2"><label class="label">分类图标</label>' + iconPicker + '<div class="hint">图标将展示在首页分类导航与商品筛选栏中，全部为系统内置线性图标</div></div>' +
        '<div class="field span-2"><label class="label" for="cat-desc">分类描述</label><textarea class="textarea textarea--sm" id="cat-desc" maxlength="40" placeholder="一句话描述该分类涵盖的商品">' + esc(c.desc) + '</textarea></div>' +
        '</div>' +
        '<div class="row gap-2 mt-4 wrap"><button class="btn btn-primary" data-act="cat-save">' + ico('check', 16) + '保存修改</button>' +
        '<button class="btn btn-ghost" data-act="cat-reset">重置</button>' +
        '<button class="btn btn-danger-soft" style="margin-left:auto" data-act="cat-del">' + ico('trash', 15) + '删除' + (editingSub ? '二级分类' : '分类') + '</button></div></div>';

      var dist = '<div class="form-panel mt-4"><div class="form-panel__head"><h3>' + ico('bar-chart', 17) + ' 分类商品分布</h3><span class="caption">共 ' + totalProducts + ' 件商品</span></div>' +
        M.cats.map(function (x) {
          var n = UI.catCount(x.id), pct = Math.round(n / totalProducts * 100);
          return '<div class="meter-row" style="grid-template-columns:88px minmax(0,1fr) 72px;margin-bottom:10px"><span>' + esc(x.name) + '</span><div class="progress progress--sm"><div class="progress__bar" style="width:' + pct + '%"></div></div><span class="val">' + n + ' 件 · ' + pct + '%</span></div>';
        }).join('') + '</div>';

      var content = '<div class="admin-page-head"><div><h2>分类管理</h2><div class="sub">维护一级与二级分类、展示图标与排序，分类结构会同步影响前台筛选与推荐偏好</div></div>' +
        '<button class="btn btn-primary btn-sm" data-act="cat-add">' + ico('plus', 15) + '新增一级分类</button></div>' +
        '<div class="cat-admin-layout"><div>' + tree + '</div><div>' + form + dist + '</div></div>';

      return UI.adminShell('categories', { title: '分类管理', group: '商品与交易' }, content);
    }
  });
})();
