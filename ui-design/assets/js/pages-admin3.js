/* ============================================================
   页面模板 · 管理端（推荐运营 / 知识库 / AI 工单 / AI 质量 / 任务中心）
   ============================================================ */
(function () {
  var UI = window.UI, M = window.MOCK, ico = window.icon;
  var esc = UI.esc;

  /* ============ 推荐运营 ============ */
  function recState() {
    if (!UI.ui.rec) {
      var clone = JSON.parse(JSON.stringify({ scenes: M.recommend.scenes, params: M.recommend.params, versions: M.recommend.versions, currentVersion: M.recommend.currentVersion }));
      UI.ui.rec = { active: 'HOME_FEED', scenes: clone.scenes, params: clone.params, versions: clone.versions, currentVersion: clone.currentVersion };
    }
    return UI.ui.rec;
  }
  UI.recState = recState;
  UI.sceneSum = function (scene) { return scene.weights.reduce(function (s, w) { return s + (Number(w.v) || 0); }, 0); };

  UI.define('admin-recommend', {
    type: 'admin', title: '推荐运营', route: '/admin/recommend',
    notes: [
      { title: '布局与视觉', icon: 'layout', items: ['顶部 4 个核心指标（生效版本、点击率、覆盖率、多样性）', '左侧为主操作区：4 个场景的权重卡片 + 通用参数 + 离线评测对比表', '右侧为版本记录与离线评测指标条，方便发布前快速判断收益与风险'] },
      { title: '交互与状态', icon: 'zap', items: ['每个场景卡片的权重行可直接修改，卡片右上角实时显示权重之和；不等于 100 时显示玫红「需等于 100」', '任一场景权重不合法时点击「发布新版本」会被阻止并给出提示', '发布成功后自动生成新版本号（v4），旧版本转为历史并支持一键回滚', '支持恢复默认、保存草稿、重新评测（给出 Toast 提示）'] },
      { title: 'Mock 说明', icon: 'info', text: '推荐场景、理由代码与参数均与需求文档保持一致；权重修改仅保存在当前页面会话中。' }
    ],
    render: function () {
      var st = recState();
      var rec = M.recommend;
      var activeScene = st.scenes.filter(function (s) { return s.key === st.active; })[0] || st.scenes[0];

      var head = '<div class="admin-page-head"><div><h2>推荐运营</h2><div class="sub">配置各推荐场景的召回权重、通用参数，并管理配置版本与离线评测</div></div>' +
        '<div class="row gap-2 wrap"><button class="btn btn-outline btn-sm" data-act="rec-save-draft">' + ico('file-text', 15) + '保存草稿</button>' +
        '<button class="btn btn-primary btn-sm" data-act="rec-publish">' + ico('upload', 15) + '发布新版本</button></div></div>';

      var top = '<div class="rec-top">' +
        UI.kpiMini('当前生效版本', st.currentVersion, '发布后立即生效', 'layers') +
        UI.kpiMini('平均点击率 CTR', rec.ctr, '较上周 +2.1pt', 'target') +
        UI.kpiMini('推荐覆盖率', rec.coverage, '较上周 +4.8pt', 'pie-chart') +
        UI.kpiMini('多样性指数', rec.diversity, '较上周 -0.01', 'bar-chart') + '</div>';

      var tabs = '<div class="pill-tabs">' + st.scenes.map(function (s) {
        return '<button class="pill-tab' + (s.key === st.active ? ' is-active' : '') + '" data-act="rec-scene" data-scene="' + s.key + '">' + ico(s.key === 'AI_CHAT' ? 'bot' : 'target', 14) + s.name + '</button>';
      }).join('') + '</div>';

      var weightCards = '<div class="weight-grid" style="margin-top:14px">' + st.scenes.map(function (s) {
        var sum = UI.sceneSum(s);
        var bad = sum !== 100;
        return '<div class="weight-card' + (s.key === st.active ? ' weight-card--active' : '') + '" data-scene-card="' + s.key + '" data-act="rec-scene" data-scene="' + s.key + '" style="cursor:pointer">' +
          '<div class="weight-card__head"><b>' + ico('sliders', 14) + s.name + '</b><span class="sum' + (bad ? ' is-bad' : '') + '" data-sum="' + s.key + '">' + (bad ? '合计 ' + sum + ' ≠ 100' : '合计 100') + '</span></div>' +
          '<div class="caption" style="margin:-4px 0 10px">' + s.desc + ' <span class="mono">' + s.key + '</span></div>' +
          s.weights.map(function (w) {
            return '<div class="w-row"><span class="w-label"><i class="w-dot" style="background:' + w.color + '"></i>' + w.label + '</span>' +
              '<input type="number" min="0" max="100" step="1" value="' + w.v + '" data-act="rec-weight" data-scene="' + s.key + '" data-k="' + w.k + '" aria-label="' + s.name + ' ' + w.label + '权重" title="' + w.k + '">' +
              '<span class="num" style="text-align:right;color:var(--ink-400)">%</span></div>';
          }).join('') + '<div class="note mt-2" style="font-family:var(--font-mono);font-size:10.5px">' + s.weights.map(function (w) { return w.k; }).join(' · ') + '</div></div>';
      }).join('') + '</div>';

      var params = '<div class="config-section"><div class="config-section__title">' + ico('sliders', 15) + '通用参数</div><div class="config-inline">' +
        st.params.map(function (p) {
          return '<div class="field"><label class="label">' + p.label + '</label><div class="row gap-1"><input class="input" type="number" value="' + p.v + '" step="' + (p.k === 'minRating' ? '0.1' : '1') + '" min="0" data-act="rec-param" data-k="' + p.k + '" data-label="' + p.label + '" aria-label="' + p.label + '"><span class="caption nowrap">' + p.unit + '</span></div></div>';
        }).join('') + '</div></div>';

      var configPanel = '<div class="panel"><div class="panel__head"><h3>' + ico('target', 17) + '场景权重与参数</h3>' + tabs + '</div>' +
        '<div class="panel__body">' + weightCards + params +
        '<div class="alert alert--brand mt-4">' + ico('info', 17) + '<div>每个场景下的权重之和必须等于 <b>100</b>，否则无法发布；权重对应理由代码与推荐理由说明保持一致。当前正在编辑：<b>' + activeScene.name + '</b>（<span class="mono">' + activeScene.key + '</span>）。</div></div></div>' +
        '<div class="panel__foot" style="display:flex;align-items:center;justify-content:space-between;gap:8px;flex-wrap:wrap"><span class="note">' + ico('clock', 13) + ' 上次发布时间：' + st.versions[0].time + ' · 发布后约 1 分钟内全量生效</span>' +
        '<button class="btn btn-ghost btn-sm" data-act="rec-reset">' + ico('rotate-ccw', 15) + '恢复默认配置</button></div></div>';

      var versions = '<div class="panel mb-4"><div class="panel__head"><h3>' + ico('layers', 17) + '版本记录</h3><span class="caption">共 ' + st.versions.length + ' 个版本</span></div>' +
        '<div class="panel__body" style="padding-top:4px;padding-bottom:6px">' + st.versions.map(function (v) {
          var on = v.status === '生效中';
          return '<div class="version-item' + (on ? ' is-active' : '') + '"><span class="version-item__v"><small>V</small><b>' + v.v.replace(/^v/i, '') + '</b></span>' +
            '<div class="version-item__body"><div class="version-item__title">' + esc(v.note) + '</div><div class="version-item__meta">' + v.time + ' · ' + esc(v.by) + '</div></div>' +
            (on ? '<span class="badge badge--green badge--sm"><span class="dot"></span>生效中</span>' : '<button class="btn btn-outline btn-sm" data-act="rec-rollback" data-v="' + v.v + '">' + ico('rotate-ccw', 14) + '回滚</button>') + '</div>';
        }).join('') + '</div></div>';

      var evalPanel = '<div class="panel"><div class="card-title-row" style="padding:18px 22px 0;margin-bottom:4px"><h3>' + ico('bar-chart', 17) + '离线评测对比（v2 → ' + st.currentVersion + '）</h3><span class="sub">' + rec.evalTime + '</span></div>' +
        '<div class="panel__body"><div class="eval-bars">' + rec.evalBars.map(function (b) {
          return '<div class="eval-bar-row"><span class="name"><i style="background:' + b.color + '"></i>' + b.code + '</span><div class="track"><i style="width:' + (b.v * 100).toFixed(1) + '%;background:' + b.color + '"></i></div><span class="val">' + b.v.toFixed(3) + '</span></div>';
        }).join('') + '</div>' +
        '<div class="divider"></div><div class="note">评测样本：1,200 条用户交互 · 指标口径：Top-10 推荐结果</div>' +
        '<button class="btn btn-soft btn-sm btn-block mt-3" data-act="rec-eval">' + ico('refresh', 15) + '触发离线评测任务</button></div></div>';

      var evalTable = '<div class="panel mt-4"><div class="panel__head"><h3>' + ico('file-text', 17) + '离线评测报告</h3><span class="badge badge--green badge--sm">' + ico('check-circle', 12) + ' v3 全面优于 v2（多样性略降）</span></div>' +
        '<div class="table-scroll"><table class="table"><thead><tr><th>指标</th><th>含义</th><th class="col-num">v2</th><th class="col-num">' + st.currentVersion + '</th><th class="col-num">变化</th><th>结论</th></tr></thead><tbody>' +
        rec.evalRows.map(function (r) {
          return '<tr><td class="cell-main" style="font-family:var(--font-mono);font-size:12.5px">' + r.metric + '</td><td>' + r.desc + '</td><td class="col-num">' + r.v2 + '</td><td class="col-num"><b>' + r.v3 + '</b></td>' +
            '<td class="col-num"><span class="' + (r.good ? 'trend-up' : 'trend-down') + '">' + (r.good ? ico('trend-up', 14) : ico('trend-down', 14)) + r.delta + '</span></td>' +
            '<td><span class="badge ' + (r.good ? 'badge--green' : 'badge--yellow') + ' badge--sm">' + (r.good ? '提升' : '需关注') + '</span></td></tr>';
        }).join('') + '</tbody></table></div></div>';

      var content = head + top + '<div class="rec-dash-grid"><div>' + configPanel + evalTable + '</div><div>' + versions + evalPanel + '</div></div>';
      return UI.adminShell('recommend', { title: '推荐运营', group: '推荐与 AI' }, content);
    }
  });

  /* ============ 知识库管理 ============ */
  function kbState() {
    if (!UI.ui.kb) UI.ui.kb = { doc: 'k1', tab: 'content', cat: 'ALL', q: '' };
    if (!M.kbDocs.some(function (d) { return d.id === UI.ui.kb.doc; })) UI.ui.kb.doc = M.kbDocs[0].id;
    return UI.ui.kb;
  }
  UI.kbState = kbState;

  UI.define('admin-ai-knowledge', {
    type: 'admin', title: '知识库管理', route: '/admin/ai/knowledge',
    notes: [
      { title: '布局与视觉', icon: 'layout', items: ['顶部 4 个知识库指标（文档总数、已发布、分块总数、索引健康度）', '左侧为文档表格（含分类筛选与搜索），右侧为粘性详情面板', '详情面板通过「正文内容 / 分块预览 / 版本记录」三个标签切换查看'] },
      { title: '交互与状态', icon: 'zap', items: ['点击文档行切换右侧详情；支持按分类与关键词筛选文档', '「发布新版本」在弹窗中填写版本说明与正文，发布后自动生成新版本并重新索引', '历史版本可一键回滚；草稿与索引失败文档给出明确的状态提示', '支持新建文档与上传文档（Mock 上传），新文档默认保存为草稿', '「下线」将已发布文档退回草稿状态，不再被 AI 客服引用'] },
      { title: 'Mock 说明', icon: 'info', text: 'AI 客服在回答中展示的引用来源即来自本页面的已发布文档；索引失败文档 k12 用于演示异常状态。' }
    ],
    render: function () {
      var st = kbState();
      var docs = M.kbDocs.filter(function (d) {
        if (st.cat !== 'ALL' && d.cat !== st.cat) return false;
        if (st.q && (d.name + d.cat + d.id).toLowerCase().indexOf(st.q.toLowerCase()) < 0) return false;
        return true;
      });
      var doc = M.kbDocs.filter(function (d) { return d.id === st.doc; })[0] || M.kbDocs[0];
      st.doc = doc.id;
      var published = M.kbDocs.filter(function (d) { return d.status === 'PUBLISHED'; }).length;
      var totalChunks = M.kbDocs.reduce(function (s, d) { return s + d.chunks; }, 0);

      var stats = '<div class="kb-stats">' +
        UI.kpiMini('文档总数', String(M.kbDocs.length), '篇', 'book') +
        UI.kpiMini('已发布文档', String(published), '篇可被检索', 'check-circle') +
        UI.kpiMini('分块总数', String(totalChunks), '个', 'layers') +
        UI.kpiMini('索引健康度', '98.6', '% · 1 篇失败', 'activity') + '</div>';

      var toolbar = '<div class="admin-toolbar" style="padding:14px 16px 0;margin-bottom:4px"><div class="admin-toolbar__left">' +
        '<select class="select select--sm" style="width:132px" data-act="kb-cat" aria-label="按分类筛选知识文档"><option value="ALL">全部分类</option>' +
        M.kbCats.map(function (c) { return '<option' + (st.cat === c ? ' selected' : '') + '>' + c + '</option>'; }).join('') + '</select>' +
        '<form class="input-wrap" data-form="kb-search" style="min-width:170px">' + ico('search', 16) +
        '<input class="input" type="search" name="q" value="' + esc(st.q) + '" placeholder="搜索文档名称 / ID" aria-label="搜索知识文档">' +
        '<button type="submit" class="input-wrap__btn" aria-label="提交搜索" style="right:20px">' + ico('arrow-right', 15) + '</button></form></div>' +
        '<div class="row gap-2"><button class="btn btn-outline btn-sm" data-act="kb-upload">' + ico('upload', 15) + '上传文档</button>' +
        '<button class="btn btn-primary btn-sm" data-act="kb-new">' + ico('plus', 15) + '新建文档</button></div></div>';

      var rows = docs.length ? docs.map(function (d) {
        var on = d.id === doc.id;
        return '<tr data-act="kb-select" data-id="' + d.id + '" style="cursor:pointer' + (on ? ';background:var(--brand-25)' : '') + '">' +
          '<td><div class="kb-doc-title"><span class="kb-doc-ic kb-doc-ic--' + d.color + '">' + ico(d.icon, 16) + '</span>' +
          '<div><div class="kb-doc-name">' + esc(d.name) + '</div><div class="kb-doc-sub"><span class="mono">' + d.id + '</span><span>·</span><span>' + esc(d.type) + '</span><span>·</span><span>' + d.size + '</span></div></div></div></td>' +
          '<td><span class="tag">' + esc(d.cat) + '</span></td>' +
          '<td class="num">' + d.version + '</td>' +
          '<td class="col-num">' + d.chunks + '</td>' +
          '<td><span class="badge ' + M.kbStatus[d.status].cls + ' badge--sm"><span class="dot"></span>' + M.kbStatus[d.status].label + '</span></td>' +
          '<td class="num" style="font-size:12px;color:var(--ink-500)">' + d.updated.slice(5) + '</td>' +
          '<td><button class="link-btn" data-act="kb-select" data-id="' + d.id + '">查看</button></td></tr>';
      }).join('') : '<tr><td colspan="7"><div class="empty" style="padding:30px 16px"><div class="empty__art" style="width:64px;height:64px;border-radius:20px">' + ico('book', 28) + '</div><h4>没有匹配的文档</h4><p>调整分类或搜索关键词试试。</p></div></td></tr>';

      var table = '<div class="admin-table-card">' + toolbar + '<div class="table-scroll" style="margin-top:8px"><table class="table"><thead><tr><th>文档</th><th>分类</th><th>版本</th><th class="col-num">分块</th><th>状态</th><th>更新时间</th><th>操作</th></tr></thead><tbody>' + rows + '</tbody></table></div>' +
        '<div class="admin-table-foot"><span>共 ' + docs.length + ' 篇文档 · 点击任意行查看详情</span><span class="pill-soft">' + ico('info', 12) + ' 仅「已发布」文档参与检索</span></div></div>';

      var detailBody = '';
      if (st.tab === 'content') {
        detailBody = (doc.status === 'FAILED' ? '<div class="alert alert--danger mb-3">' + ico('alert-circle', 17) + '<div><b>索引失败：</b>' + esc((doc.versions[0] || {}).error || '解析异常') + '</div></div>' : '') +
          (doc.status === 'DRAFT' ? '<div class="alert alert--warn mb-3">' + ico('alert-triangle', 17) + '<div><b>草稿状态：</b>尚未发布，AI 客服不会检索该文档。发布后会自动分块并写入向量索引。</div></div>' : '') +
          '<div class="kb-meta-grid"><div class="kb-meta-item">文档分类<b>' + esc(doc.cat) + '</b></div><div class="kb-meta-item">当前版本<b>' + doc.version + ' · ' + M.kbStatus[doc.status].label + '</b></div><div class="kb-meta-item">分块 / 字符<b>' + doc.chunks + ' 块 · ' + doc.size + '</b></div><div class="kb-meta-item">最近更新<b>' + doc.updated + '</b></div></div>' +
          '<div class="kb-doc-content">' + esc(doc.content) + '</div>';
      } else if (st.tab === 'chunks') {
        detailBody = doc.chunksArr && doc.chunksArr.length ?
          '<div class="kb-diff-note">' + ico('check-circle', 14) + '共 ' + doc.chunks + ' 个分块（当前展示前 ' + doc.chunksArr.length + ' 个），分块会用于向量检索与引用定位</div>' +
          doc.chunksArr.map(function (c) {
            return '<div class="kb-chunk"><div class="kb-chunk__head"><span>' + esc(c.no) + '</span><span>' + c.len + ' 字 · ' + c.tokens + ' tokens</span></div><div class="kb-chunk__text">' + esc(c.text) + '</div></div>';
          }).join('') :
          '<div class="empty" style="padding:30px 12px"><div class="empty__art" style="width:66px;height:66px;border-radius:20px">' + ico('layers', 28) + '</div><h4>尚未生成分块</h4><p>该文档还没有可检索的分块，发布后会自动完成分块与向量化。</p><button class="btn btn-primary btn-sm mt-2" data-act="kb-publish" data-id="' + doc.id + '">' + ico('upload', 15) + '发布并索引</button></div>';
      } else {
        detailBody = doc.versions.map(function (v) {
          var cls = v.status === '生效中' ? 'badge--green' : (v.status === '历史' ? 'badge--gray' : (v.status === '草稿' ? 'badge--yellow' : 'badge--rose'));
          return '<div class="kb-version-row"><span class="kb-version-row__v">' + v.v + '</span>' +
            '<div class="kb-version-row__body"><div class="row gap-2 wrap"><span class="badge ' + cls + ' badge--sm">' + v.status + '</span><span style="color:var(--ink-700)">' + esc(v.note) + '</span></div>' +
            '<div class="kb-version-row__meta">' + v.time + ' · ' + esc(v.by) + '</div>' +
            (v.error ? '<div class="kb-version-row__err">' + ico('alert-circle', 12) + ' ' + esc(v.error) + '</div>' : '') + '</div>' +
            (v.status === '历史' ? '<button class="btn btn-outline btn-sm" data-act="kb-rollback" data-id="' + doc.id + '" data-v="' + v.v + '">' + ico('rotate-ccw', 14) + '回滚至此版本</button>' : '') + '</div>';
        }).join('');
      }

      var detail = '<div class="kb-detail"><div class="kb-detail__head"><div class="row-between gap-2" style="align-items:flex-start"><h3>' + esc(doc.name) + '</h3><span class="badge ' + M.kbStatus[doc.status].cls + ' badge--sm" style="flex:none"><span class="dot"></span>' + M.kbStatus[doc.status].label + '</span></div>' +
        '<div class="kb-detail__meta"><span class="mono">' + doc.id + '</span><span>·</span><span>' + esc(doc.cat) + '</span><span>·</span><span>' + doc.version + '</span><span>·</span><span>' + esc(doc.owner) + '</span><span>·</span><span>近 30 天命中 ' + UI.fmt(doc.hits) + ' 次</span></div></div>' +
        '<div class="kb-detail__tabs"><div class="tabs" style="gap:22px">' +
        [['content', '正文内容', 'file-text'], ['chunks', '分块预览', 'layers'], ['versions', '版本记录', 'clock']].map(function (t) {
          return '<button class="tab' + (st.tab === t[0] ? ' is-active' : '') + '" data-act="kb-tab" data-tab="' + t[0] + '">' + ico(t[2], 15) + t[1] + '<span class="count">' + (t[0] === 'chunks' ? doc.chunks : (t[0] === 'versions' ? doc.versions.length : doc.size)) + '</span></button>';
        }).join('') + '</div></div>' +
        '<div class="kb-detail__body">' + detailBody + '</div>' +
        '<div class="kb-detail__foot"><button class="btn btn-primary btn-sm" data-act="kb-publish" data-id="' + doc.id + '">' + ico('upload', 15) + '发布新版本</button>' +
        '<button class="btn btn-outline btn-sm" data-act="kb-reindex" data-id="' + doc.id + '">' + ico('refresh', 15) + '重新索引</button>' +
        '<button class="btn btn-danger-soft btn-sm" style="margin-left:auto" data-act="kb-offline" data-id="' + doc.id + '"' + (doc.status === 'PUBLISHED' ? '' : ' disabled') + '>' + ico('ban', 15) + '下线</button></div></div>';

      var content = '<div class="admin-page-head"><div><h2>知识库管理</h2><div class="sub">维护 AI 客服使用的政策与商品知识文档，支持分块预览、版本发布与回滚</div></div>' +
        '<span class="pill-soft">' + ico('shield', 12) + ' 引用均来自已发布文档</span></div>' + stats +
        '<div class="kb-layout"><div>' + table + '</div><div>' + detail + '</div></div>';

      return UI.adminShell('knowledge', { title: '知识库管理', group: '推荐与 AI' }, content);
    }
  });

  /* 新建 / 上传文档弹窗 */
  UI.openKbNewModal = function (mode) {
    var isUpload = mode === 'upload';
    var body = (isUpload ? '<button type="button" class="dropzone mb-3" data-act="kb-pick-file" style="width:100%"><span class="dropzone__icon">' + ico('upload', 20) + '</span><b style="font-size:13px;color:var(--ink-700)">点击选择或拖拽 Markdown / TXT / PDF 文件</b><span class="hint">单个文件不超过 5MB（演示环境不会真正读取文件）</span></button>' : '') +
      '<div class="form-grid"><div class="field span-2"><label class="label" for="kb-new-name">文档名称 <span class="req">*</span></label><input class="input" id="kb-new-name" maxlength="30" placeholder="例如：会员等级与权益说明"></div>' +
      '<div class="field"><label class="label" for="kb-new-cat">文档分类</label><select class="select" id="kb-new-cat">' + M.kbCats.map(function (c) { return '<option>' + c + '</option>'; }).join('') + '</select></div>' +
      '<div class="field"><label class="label" for="kb-new-type">文档类型</label><select class="select" id="kb-new-type"><option>政策文件</option><option>说明文档</option><option>规则文档</option><option>FAQ 合集</option></select></div>' +
      '<div class="field span-2"><label class="label" for="kb-new-content">文档正文</label><textarea class="textarea" id="kb-new-content" style="min-height:150px" placeholder="输入文档正文内容，发布后系统会自动分块并写入向量索引">' + (isUpload ? '' : '一、适用会员\n银卡会员、金卡会员与黑金会员…') + '</textarea></div></div>' +
      '<div class="alert alert--info mt-3">' + ico('info', 17) + '<div>新建的文档将以「草稿」状态保存，不会立即被 AI 客服引用；请在右侧点击「发布新版本」后生效。</div></div>';
    UI.modal({
      title: isUpload ? '上传文档' : '新建文档', sub: isUpload ? '上传后将以草稿保存，发布前请先校对内容' : '可直接编写文档内容，保存为草稿', size: 'lg', body: body,
      foot: '<button class="btn btn-ghost" data-close>取消</button><button class="btn btn-primary" data-act="kb-new-save">' + ico('check', 16) + '保存为草稿</button>'
    });
  };

  UI.openKbPublish = function (docId) {
    var doc = M.kbDocs.filter(function (d) { return d.id === docId; })[0]; if (!doc) return;
    var maxVer = doc.versions.reduce(function (m, v) { m = Math.max(m, parseInt(v.v.replace(/^v/i, ''), 10) || 0); return m; }, 0);
    var nextVer = 'v' + (maxVer + 1);
    var body = '<div class="row gap-2 mb-3 wrap"><span class="badge badge--brand">' + esc(doc.name) + '</span><span class="badge badge--outline">当前 ' + doc.version + '</span>' + ico('arrow-right', 14) + '<span class="badge badge--green">新版本 ' + nextVer + '</span>' +
      '<span class="badge ' + M.kbStatus[doc.status].cls + ' badge--sm">' + M.kbStatus[doc.status].label + '</span></div>' +
      '<div class="field"><label class="label" for="kb-pub-note">版本说明 <span class="req">*</span></label><input class="input" id="kb-pub-note" maxlength="40" placeholder="简要说明本次修改内容，例如：补充大促期间退款时效说明" value="' + (doc.status === 'PUBLISHED' ? '' : '补充文档内容并完成发布') + '"></div>' +
      '<div class="field mt-3"><label class="label" for="kb-pub-text">文档正文 <span class="req">*</span></label><textarea class="textarea" id="kb-pub-text" style="min-height:200px" placeholder="发布后将覆盖当前正文并重新分块索引">' + esc(doc.content) + '</textarea><div class="hint">发布后旧版本会保留在版本记录中，可随时回滚</div></div>' +
      '<div class="alert alert--brand mt-3">' + ico('info', 17) + '<div>发布后 AI 客服将使用新版本回答问题，引用来源会显示为 <b>' + esc(doc.name) + ' ' + nextVer + '</b>。</div></div>';
    UI.modal({
      title: '发布新版本', sub: '确认正文与版本说明后发布，发布会自动重新分块并更新索引', size: 'lg', body: body,
      foot: '<button class="btn btn-ghost" data-close>取消</button><button class="btn btn-primary" data-act="kb-publish-confirm" data-id="' + doc.id + '" data-ver="' + nextVer + '">' + ico('upload', 16) + '发布 ' + nextVer + '</button>'
    });
  };

  /* ============ AI 工单管理 ============ */
  function atState() {
    if (!UI.ui.at) UI.ui.at = { filter: 'ALL', activeId: 't1' };
    return UI.ui.at;
  }
  UI.atState = atState;

  UI.define('admin-ai-tickets', {
    type: 'admin', title: 'AI 工单管理', route: '/admin/ai/tickets',
    notes: [
      { title: '布局与视觉', icon: 'layout', items: ['顶部 4 个工单指标，下方为左列表 + 右对话线程的双栏结构', '工单卡片展示状态、类型、高优先级、编号、标题、摘要与来源（AI 摘要 / 人工创建）', '线程头展示用户信息卡，正文先展示 AI 会话快照，再展示完整对话记录'] },
      { title: '交互与状态', icon: 'zap', items: ['支持按状态筛选工单；点击卡片切换当前处理的工单', '快捷回复 Chip 可一键填入输入框，发送后工单转为「处理中」并追加客服消息', '「标记已解决」将状态改为已解决并写入一条系统提示；「关闭工单」后仅可重新打开', '用户端新建的工单与 AI 草稿确认生成的工单会实时出现在列表中'] },
      { title: 'Mock 说明', icon: 'info', text: '工单数据与用户端「我的工单」共享同一份本地数据，客服回复会同步显示在用户端。' }
    ],
    render: function () {
      var st = atState();
      if (!M.tickets.some(function (t) { return t.id === st.activeId; })) st.activeId = M.tickets.length ? M.tickets[0].id : '';
      var filters = [['ALL', '全部'], ['OPEN', '待处理'], ['IN_PROGRESS', '处理中'], ['RESOLVED', '已解决'], ['CLOSED', '已关闭']];
      var count = function (k) { return k === 'ALL' ? M.tickets.length : M.tickets.filter(function (t) { return t.status === k; }).length; };
      var list = M.tickets.filter(function (t) { return st.filter === 'ALL' || t.status === st.filter; });
      var t = M.tickets.filter(function (x) { return x.id === st.activeId; })[0];

      var kpis = '<div class="kpi-strip mb-4">' +
        UI.kpiMini('待处理', String(count('OPEN')), '需尽快响应', 'clock') +
        UI.kpiMini('处理中', String(count('IN_PROGRESS')), '等待用户或仓库反馈', 'loader') +
        UI.kpiMini('今日新建', '8', '含 AI 草稿转工单 5 张', 'ticket') +
        UI.kpiMini('平均首次响应', '6.2', '分钟 · 近 7 日', 'activity') + '</div>';

      var pills = '<div class="filter-pills mb-3">' + filters.map(function (f) {
        return '<button class="pill' + (st.filter === f[0] ? ' is-active' : '') + '" data-act="at-filter" data-val="' + f[0] + '" style="height:30px;font-size:12.5px">' + f[1] + '<span class="count">' + count(f[0]) + '</span></button>';
      }).join('') + '</div>';

      var listHtml = '<div class="ticket-list">' + (list.length ? list.map(function (x) {
        return '<button class="ticket-card' + (x.id === st.activeId ? ' is-active' : '') + '" data-act="at-select" data-id="' + x.id + '">' +
          '<div class="ticket-card__top">' + UI.ticketBadge(x.status) + '<span class="tag">' + esc(x.type) + '</span>' + (x.priority === 'HIGH' ? '<span class="badge badge--rose badge--sm">高优先级</span>' : '') + '<span class="ticket-card__no">' + x.no + '</span></div>' +
          '<div class="ticket-card__subject">' + esc(x.subject) + '</div><div class="ticket-card__desc">' + esc(x.desc) + '</div>' +
          '<div class="ticket-card__foot">' + (x.fromAI ? '<span class="badge badge--sky badge--sm">' + ico('bot', 11) + ' AI 摘要</span>' : '<span class="badge badge--gray badge--sm">人工创建</span>') +
          '<span>用户：' + M.user.name + '</span><span class="time">' + x.updatedAt.slice(5) + '</span></div></button>';
      }).join('') : '<div class="panel"><div class="empty" style="padding:30px 14px"><div class="empty__art" style="width:64px;height:64px;border-radius:20px">' + ico('ticket', 28) + '</div><h4>没有该状态的工单</h4></div></div>') + '</div>';

      var thread;
      if (!t) {
        thread = '<div class="ticket-thread"><div class="empty" style="padding:70px 24px"><div class="empty__art">' + ico('message-square', 40) + '</div><h4>暂无工单</h4></div></div>';
      } else {
        var msgs = t.messages.map(function (m) {
          var me = m.from === 'user';
          return '<div class="ticket-msg' + (me ? ' ticket-msg--me' : '') + '"><span class="ticket-msg__avatar ' + (me ? 'ticket-msg__avatar--me' : 'ticket-msg__avatar--admin') + '">' + (me ? '满' : '禾') + '</span>' +
            '<div class="ticket-msg__body"><div class="ticket-msg__meta">' + (me ? '<span class="badge badge--brand badge--sm">用户</span>' : '<span class="badge badge--sky badge--sm">客服</span>') + '<b>' + esc(m.name) + '</b><span class="num">' + m.time + '</span></div>' +
            '<div class="ticket-msg__bubble">' + esc(m.text) + '</div></div></div>';
        }).join('');
        var origin = t.snapshot ? '<div class="ticket-origin"><div class="ticket-origin__label">' + ico('bot', 14) + 'AI 会话快照与引用（供客服参考）</div>' + esc(t.snapshot) + '</div>' : '';
        var foot;
        if (t.status === 'CLOSED') {
          foot = '<div class="ticket-thread__foot"><div class="ticket-closed-bar">' + ico('lock', 15) + '工单已关闭，用户无法继续留言。如需跟进可重新打开工单。<button class="btn btn-outline btn-sm" style="margin-left:10px" data-act="at-reopen" data-id="' + t.id + '">' + ico('rotate-ccw', 14) + '重新打开</button></div></div>';
        } else {
          var closedInfo = t.status === 'RESOLVED' ? '<div class="ticket-closed-bar mb-3" style="background:var(--green-50);color:var(--green-700);border-color:var(--green-100)">' + ico('check-circle', 15) + '工单已标记为「已解决」，用户仍可继续留言，留言后会重新进入处理中。</div>' : '';
          foot = '<div class="ticket-thread__foot">' + closedInfo +
            '<div class="ai-suggest"><button class="suggest-chip" data-act="at-quick" data-text="您好，已收到您的反馈，我们正在为您核实，请稍候。">' + ico('chat', 13) + '已收到，正在核实</button>' +
            '<button class="suggest-chip" data-act="at-quick" data-text="您好，已为您登记处理。请按短信中的地址寄回商品，仓库签收后会在 48 小时内为您发出新机，运费由平台承担。">' + ico('truck', 13) + '登记换货并告知寄回</button>' +
            '<button class="suggest-chip" data-act="at-quick" data-text="感谢您的耐心等待，问题已为您处理完成，工单将标记为已解决。如后续还有疑问，欢迎随时联系我们。">' + ico('check-circle', 13) + '处理完成，关闭引导</button></div>' +
            '<div class="ai-composer"><textarea id="at-reply" rows="2" placeholder="输入回复内容，发送后同步展示在用户端「我的工单」中…" aria-label="客服回复"></textarea>' +
            '<div class="ai-composer__foot"><span class="ai-composer__hint">' + ico('info', 13) + '以「客服专员 · 小禾」身份回复 · Ctrl + Enter 发送</span>' +
            '<div class="row gap-2"><button class="btn btn-ghost btn-sm" data-act="at-close" data-id="' + t.id + '">' + ico('lock', 14) + '关闭工单</button>' +
            '<button class="btn btn-soft btn-sm" data-act="at-resolve" data-id="' + t.id + '">' + ico('check-circle', 14) + '标记已解决</button>' +
            '<button class="ai-composer__send" data-act="at-send" data-id="' + t.id + '" aria-label="发送回复">' + ico('send', 17) + '</button></div></div></div></div>';
        }
        thread = '<div class="ticket-thread">' +
          '<div class="ticket-thread__head"><div class="ticket-admin-head"><div><h3>' + esc(t.subject) + '</h3>' +
          '<div class="ticket-thread__meta">' + UI.ticketBadge(t.status) + '<span class="tag">' + esc(t.type) + '</span>' + (t.priority === 'HIGH' ? '<span class="badge badge--rose badge--sm">' + ico('alert-triangle', 11) + ' 高优先级</span>' : '') +
          '<span class="mono">' + t.no + '</span>' + (t.orderNo ? '<span class="tag">' + ico('receipt', 12) + ' ' + t.orderNo + '</span>' : '') + '<span class="num">创建 ' + t.createdAt + '</span></div></div>' +
          '<div class="ticket-user-card">' + UI.avatar('满', 'user', 'sm') + '<div><div class="fw-600" style="font-size:12.5px;color:var(--ink-800)">' + M.user.name + ' <span class="badge badge--brand badge--sm">' + M.user.level + '</span></div><div class="caption">' + M.user.phone + ' · 累计 6 单</div></div></div></div></div>' +
          '<div class="ticket-thread__body">' + origin + msgs + '</div>' + foot + '</div>';
      }

      var content = '<div class="admin-page-head"><div><h2>AI 工单管理</h2><div class="sub">处理由 AI 客服草稿确认或用户手动创建的工单，回复会实时同步到用户端</div></div>' +
        '<span class="pill-soft">' + ico('bot', 12) + ' 工单来源：AI 摘要 / 人工创建</span></div>' + kpis +
        '<div class="ticket-layout"><div>' + pills + listHtml + '</div>' + thread + '</div>';

      return UI.adminShell('ai-tickets', { title: 'AI 工单管理', group: '推荐与 AI' }, content);
    }
  });

  /* ============ AI 质量评测 ============ */
  function qaState() {
    if (!UI.ui.qa) UI.ui.qa = { filter: 'ALL', activeId: 'QA-20261219-01' };
    if (!M.qualityCases.some(function (c) { return c.id === UI.ui.qa.activeId; })) UI.ui.qa.activeId = M.qualityCases[0].id;
    return UI.ui.qa;
  }
  UI.qaState = qaState;

  UI.define('admin-ai-quality', {
    type: 'admin', title: 'AI 质量评测', route: '/admin/ai/quality',
    notes: [
      { title: '布局与视觉', icon: 'layout', items: ['顶部 5 个质量指标（评测样本、回答通过率、引用准确率、好评率、首字延迟）', '中部为「通过率 / 好评率趋势折线图」与「用户反馈分布环图」', '底部左案例列表 + 右案例详情：问题、回答、工具轨迹、引用核验、反馈与复核结论'] },
      { title: '交互与状态', icon: 'zap', items: ['案例列表支持按「全部 / 待复核 / 已复核 / 低分反馈」筛选', '点击案例切换右侧详情，引用核验用「核验通过 / 待核验」标签区分', '复核结论可填写说明并点击「标记通过」或「需要改进」，案例状态随即变为已复核', '低分案例用于演示幻觉、过期政策与反馈闭环'] },
      { title: 'Mock 说明', icon: 'info', text: '指标与案例均为虚构演示数据，用于展示 AI 客服效果评测与人工复核流程。' }
    ],
    render: function () {
      var st = qaState();
      var filters = [['ALL', '全部案例'], ['PENDING', '待复核'], ['DONE', '已复核'], ['LOW', '低分反馈']];
      var list = M.qualityCases.filter(function (c) {
        if (st.filter === 'LOW') return c.feedback === 'down';
        if (st.filter !== 'ALL') return c.status === st.filter;
        return true;
      });
      var c = M.qualityCases.filter(function (x) { return x.id === st.activeId; })[0] || M.qualityCases[0];
      st.activeId = c.id;

      var top = '<div class="quality-top">' +
        UI.kpiMini('评测样本', '120', '近 7 天抽样', 'database') +
        UI.kpiMini('回答通过率', '91.7', '% 较上周 +1.2pt', 'check-circle') +
        UI.kpiMini('引用准确率', '94.2', '% 较上周 +0.8pt', 'quote') +
        UI.kpiMini('用户好评率', '87.5', '% 较上周 +1.4pt', 'thumbs-up') +
        UI.kpiMini('平均首字延迟', '0.84', '秒 目标 ≤ 1.2s', 'clock') + '</div>';

      var trend = '<div class="panel"><div class="panel__head"><h3>' + ico('trend-up', 17) + '回答通过率与好评率趋势</h3>' +
        '<div class="chart-legend"><span><i style="background:#14A89E"></i>回答通过率</span><span><i style="background:#3494E6"></i>用户好评率</span></div></div>' +
        '<div class="panel__body">' + UI.lineChart({
          labels: ['12-13', '12-14', '12-15', '12-16', '12-17', '12-18', '12-19'], height: 230,
          series: [
            { name: '回答通过率', color: '#14A89E', values: [90.2, 90.8, 91.0, 91.4, 91.1, 91.5, 91.7], area: false },
            { name: '用户好评率', color: '#3494E6', values: [84.0, 85.2, 85.8, 86.4, 86.9, 87.2, 87.5] }
          ]
        }) + '</div></div>';

      var feedback = [{ name: '好评（有用）', value: 68, color: '#14A89E' }, { name: '未反馈', value: 22, color: '#3494E6' }, { name: '点踩（需改进）', value: 10, color: '#EC4C6F' }];
      var donut = '<div class="panel"><div class="panel__head"><h3>' + ico('pie-chart', 17) + '用户反馈分布</h3><span class="badge badge--sky badge--sm">近 7 天</span></div>' +
        '<div class="panel__body"><div class="donut-wrap">' + UI.donut(feedback, '87.5%', '用户好评率', 150) +
        '<div class="donut-legend">' + feedback.map(function (f) { return '<div class="donut-legend__item"><i style="background:' + f.color + '"></i><span>' + f.name + '</span><b>' + f.value + '%</b></div>'; }).join('') + '</div></div>' +
        '<div class="alert alert--warn mt-4" style="padding:10px 12px;font-size:12px">' + ico('alert-triangle', 15) + '<div>点踩反馈集中在「库存信息过期」与「政策时效遗漏」，建议同步更新知识库 k6 / k9。</div></div></div></div>';

      var pills = '<div class="filter-pills mb-3">' + filters.map(function (f) {
        var n = f[0] === 'ALL' ? M.qualityCases.length : (f[0] === 'LOW' ? M.qualityCases.filter(function (x) { return x.feedback === 'down'; }).length : M.qualityCases.filter(function (x) { return x.status === f[0]; }).length);
        return '<button class="pill' + (st.filter === f[0] ? ' is-active' : '') + '" data-act="qa-filter" data-val="' + f[0] + '" style="height:30px;font-size:12.5px">' + f[1] + '<span class="count">' + n + '</span></button>';
      }).join('') + '</div>';

      var casesHtml = list.length ? '<div class="quality-cases">' + list.map(function (x) {
        var fb = x.feedback === 'up' ? '<span class="badge badge--green badge--sm">' + ico('thumbs-up', 11) + '好评</span>' : (x.feedback === 'down' ? '<span class="badge badge--rose badge--sm">' + ico('thumbs-down', 11) + '点踩</span>' : '<span class="badge badge--gray badge--sm">无反馈</span>');
        return '<button class="quality-case' + (x.id === c.id ? ' is-active' : '') + '" data-act="qa-select" data-id="' + x.id + '" style="text-align:left;width:100%">' +
          '<div class="quality-case__top"><span class="badge ' + M.qualityVerdict[x.verdict].cls + ' badge--sm">' + M.qualityVerdict[x.verdict].label + '</span>' +
          '<span class="badge ' + (x.status === 'DONE' ? 'badge--green' : 'badge--yellow') + ' badge--sm">' + (x.status === 'DONE' ? '已复核' : '待复核') + '</span>' +
          x.tags.map(function (tg) { return '<span class="tag">' + esc(tg) + '</span>'; }).join('') + fb + '<span class="quality-case__meta">' + x.time.slice(5) + '</span></div>' +
          '<div class="quality-case__q">' + esc(x.question) + '</div><div class="quality-case__a">' + esc(x.answer) + '</div>' +
          '<div class="quality-case__foot"><span class="mono">' + x.id + '</span><span>·</span><span>用户 ' + esc(x.user) + '</span><span>·</span><span>首字 ' + x.latency + '</span><span>·</span><span>' + x.tools.length + ' 次工具调用</span></div></button>';
      }).join('') + '</div>' : '<div class="panel"><div class="empty" style="padding:34px 16px"><div class="empty__art" style="width:66px;height:66px;border-radius:20px">' + ico('shield', 28) + '</div><h4>没有符合条件的案例</h4><p>切换到其他筛选条件查看。</p></div></div>';

      var cites = c.citations.length ? c.citations.map(function (ct) {
        return '<div class="qd-trace">' + ico(ct.valid ? 'check-circle' : 'alert-circle', 14) + '<b>' + esc(ct.title) + '</b><span class="badge ' + (ct.valid ? 'badge--green' : 'badge--yellow') + ' badge--sm" style="margin-left:auto">' + (ct.valid ? '核验通过' : '待核验') + '</span></div>';
      }).join('') : '<div class="note">本次回答未引用知识库文档（纯商品数据检索）。</div>';

      var detail = '<div class="quality-detail"><div class="quality-detail__head"><div class="row-between gap-2 wrap"><div class="row gap-2 wrap"><span class="badge ' + M.qualityVerdict[c.verdict].cls + '">' + M.qualityVerdict[c.verdict].label + '</span>' +
        '<span class="badge ' + (c.status === 'DONE' ? 'badge--green' : 'badge--yellow') + '">' + (c.status === 'DONE' ? '已复核' : '待复核') + '</span>' + c.tags.map(function (tg) { return '<span class="tag">' + esc(tg) + '</span>'; }).join('') + '</div>' +
        '<span class="quality-case__meta">' + c.id + '</span></div>' +
        '<div class="caption mt-2">' + c.time + ' · 用户 ' + esc(c.user) + ' · 首字延迟 ' + c.latency + ' · 输出 ' + c.tokens + ' tokens</div></div>' +
        '<div class="quality-detail__body">' +
        '<div class="qd-block"><div class="qd-label">' + ico('chat', 14) + '用户问题</div><div class="qd-text">' + esc(c.question) + '</div></div>' +
        '<div class="qd-block"><div class="qd-label">' + ico('bot', 14) + 'AI 回答</div><div class="qd-text">' + esc(c.answer) + '</div></div>' +
        '<div class="qd-block"><div class="qd-label">' + ico('zap', 14) + '工具调用轨迹</div>' + c.tools.map(function (tl) {
          return '<div class="qd-trace">' + ico('check', 14) + '<b>' + esc(tl.name) + '</b><span>完成</span><span class="tool-step__ms">' + tl.ms + 'ms</span></div>';
        }).join('') + '</div>' +
        '<div class="qd-block"><div class="qd-label">' + ico('quote', 14) + '引用与核验</div>' + cites + '</div>' +
        '<div class="qd-block"><div class="qd-label">' + ico('thumbs-up', 14) + '用户反馈</div>' +
        '<div class="row gap-2 wrap">' + (c.feedback === 'up' ? '<span class="badge badge--green">' + ico('thumbs-up', 13) + ' 有帮助</span>' : (c.feedback === 'down' ? '<span class="badge badge--rose">' + ico('thumbs-down', 13) + ' 需要改进</span>' : '<span class="badge badge--gray">未反馈</span>')) +
        (c.comment ? '<span style="font-size:13px;color:var(--ink-700)">「' + esc(c.comment) + '」</span>' : '') + '</div></div>' +
        '<div class="qd-block"><div class="qd-label">' + ico('shield', 14) + '人工复核结论</div>' +
        (c.status === 'DONE' ? '<div class="alert alert--success mb-3">' + ico('check-circle', 17) + '<div><b>已复核：</b>' + (c.conclusion ? esc(c.conclusion) : '复核完成') + '</div></div>' :
          '<textarea class="textarea textarea--sm mb-3" id="qa-conclusion" placeholder="填写复核结论或改进建议（选填），例如：补充大促期间退款顺延说明，并更新知识库引用" aria-label="复核结论"></textarea>') +
        '<div class="row gap-2 wrap"><button class="btn btn-soft btn-sm" data-act="qa-verdict" data-val="PASS">' + ico('check-circle', 15) + '标记通过</button>' +
        '<button class="btn btn-danger-soft btn-sm" data-act="qa-verdict" data-val="LOW">' + ico('alert-triangle', 15) + '需要改进</button>' +
        '<button class="btn btn-ghost btn-sm" data-act="qa-goto-kb">' + ico('book', 15) + '去知识库修改</button></div></div>' +
        '</div></div>';

      var content = '<div class="admin-page-head"><div><h2>AI 质量评测</h2><div class="sub">监控 AI 客服回答质量、引用准确性与用户反馈，并对低分案例进行人工复核</div></div>' +
        '<div class="row gap-2"><button class="btn btn-outline btn-sm" data-act="toast" data-msg="已导出评测报告（Mock）">' + ico('download', 15) + '导出评测报告</button>' +
        '<button class="btn btn-primary btn-sm" data-act="toast" data-msg="已抽取 20 条最新会话进入评测队列">' + ico('refresh', 15) + '抽检最新会话</button></div></div>' +
        top + '<div class="quality-charts">' + trend + donut + '</div>' +
        '<div class="quality-layout"><div>' + pills + casesHtml + '</div>' + detail + '</div>';

      return UI.adminShell('ai-quality', { title: 'AI 质量评测', group: '推荐与 AI' }, content);
    }
  });

  /* ============ 任务中心 ============ */
  function jobsState() {
    if (!UI.ui.jobs) UI.ui.jobs = { filter: 'ALL', type: 'ALL', list: M.jobs.slice() };
    return UI.ui.jobs;
  }
  UI.jobsState = jobsState;

  UI.jobResultText = function (type, id) {
    if (type === 'REC_SIMILARITY') return '{\n  "status": "SUCCESS",\n  "items": 24,\n  "pairs": 552,\n  "updated": 276\n}';
    if (type === 'REC_HOT_RANK') return '{\n  "status": "SUCCESS",\n  "scannedOrders": 186,\n  "rankedProducts": 24,\n  "topCategory": "数码影音"\n}';
    if (type === 'REC_EVAL') return '{\n  "status": "SUCCESS",\n  "version": "' + UI.recState().currentVersion + '",\n  "precisionAt10": 0.412,\n  "ndcgAt10": 0.358,\n  "coverage": 0.762\n}';
    return '{\n  "status": "SUCCESS",\n  "deletedRows": 3640,\n  "retentionDays": 30\n}';
  };

  UI.define('admin-jobs', {
    type: 'admin', title: '任务中心', route: '/admin/jobs',
    notes: [
      { title: '布局与视觉', icon: 'layout', items: ['顶部 4 个任务指标（运行中、今日成功、今日失败、平均耗时）', '中部「手动触发任务」面板以 2×2 图标按钮呈现 4 个可手动执行的推荐任务', '下方任务列表包含任务 ID、类型、状态、触发方式、开始时间、耗时与操作'] },
      { title: '交互与状态', icon: 'zap', items: ['点击触发按钮会在列表顶部新增一条「运行中」任务，约 2 秒后自动变为成功并更新统计', '支持按状态胶囊与任务类型筛选任务', '「查看结果」打开抽屉展示执行结果 JSON 与执行日志，支持重新执行', '运行中任务使用旋转加载图标与天空蓝状态徽标'] },
      { title: 'Mock 说明', icon: 'info', text: '任务执行过程完全由前端定时器模拟，不会调用任何后端任务接口。' }
    ],
    render: function () {
      var st = jobsState();
      var list = st.list.filter(function (j) {
        if (st.filter !== 'ALL' && j.status !== st.filter) return false;
        if (st.type !== 'ALL' && j.type !== st.type) return false;
        return true;
      });
      var count = function (k) { return st.list.filter(function (j) { return j.status === k; }).length; };

      var summary = '<div class="job-summary">' +
        UI.kpiMini('运行中', String(count('RUNNING')), '实时刷新', 'loader') +
        UI.kpiMini('今日成功', String(count('SUCCESS')), '含定时与手动', 'check-circle') +
        UI.kpiMini('今日失败', String(count('FAILED')), '需人工重试', 'alert-circle') +
        UI.kpiMini('平均耗时', '14.2', '秒 · 近 24 小时', 'clock') + '</div>';

      var triggers = '<div class="panel mb-4"><div class="panel__head"><div><h3>' + ico('zap', 17) + '手动触发任务</h3><div class="caption" style="margin-top:2px">触发后将在任务列表顶部新增一条「运行中」任务，约 2 秒后自动完成</div></div><span class="badge badge--brand badge--sm">' + ico('info', 12) + ' Mock 执行</span></div>' +
        '<div class="panel__body"><div class="job-trigger-grid">' + M.jobTypes.map(function (t) {
          return '<button class="job-trigger" data-act="job-trigger" data-type="' + t.type + '"><span class="job-trigger__ic">' + ico(t.icon, 17) + '</span><div class="grow"><b>' + t.label + '</b><span>' + t.type + '</span></div>' + ico('play', 15, 'go') + '</button>';
        }).join('') + '</div></div></div>';

      var toolbar = '<div class="admin-toolbar"><div class="admin-toolbar__left filter-pills">' + [['ALL', '全部'], ['RUNNING', '运行中'], ['SUCCESS', '成功'], ['FAILED', '失败']].map(function (f) {
        return '<button class="pill' + (st.filter === f[0] ? ' is-active' : '') + '" data-act="job-filter" data-val="' + f[0] + '" style="height:32px;font-size:12.5px">' + f[1] + '<span class="count">' + (f[0] === 'ALL' ? st.list.length : count(f[0])) + '</span></button>';
      }).join('') + '</div><div class="row gap-2"><select class="select select--sm" style="width:186px" data-act="job-type" aria-label="按任务类型筛选"><option value="ALL">全部任务类型</option>' +
        Array.from(new Set(st.list.map(function (j) { return j.type; }))).map(function (tp) { return '<option value="' + tp + '"' + (st.type === tp ? ' selected' : '') + '>' + tp + '</option>'; }).join('') + '</select>' +
        '<button class="btn btn-outline btn-sm" data-act="job-refresh">' + ico('refresh', 15) + '刷新列表</button></div></div>';

      var rows = list.length ? list.map(function (j) {
        var stt = M.jobStatus[j.status];
        return '<tr><td class="col-num" style="text-align:left"><span class="cell-main mono" style="font-size:12px">' + j.id + '</span></td>' +
          '<td><span class="job-type">' + ico('zap', 13) + j.type + '</span><div class="cell-sub" style="margin-top:4px">' + esc(j.label) + '</div></td>' +
          '<td><span class="badge ' + stt.cls + '"><span class="dot"></span>' + (j.status === 'RUNNING' ? ico('loader', 12, 'spin') : '') + stt.label + '</span></td>' +
          '<td>' + (j.trigger === 'MANUAL' ? '<span class="badge badge--brand badge--sm">手动触发</span>' : '<span class="badge badge--gray badge--sm">' + ico('clock', 11) + ' 定时调度</span>') + '</td>' +
          '<td class="num" style="font-size:12.5px">' + j.start + '</td>' +
          '<td class="col-num">' + j.duration + '</td>' +
          '<td class="num" style="font-size:12px">' + esc(j.operator) + '</td>' +
          '<td><div class="table-actions"><button class="link-btn" data-act="job-view" data-id="' + j.id + '">查看结果</button>' +
          (j.status === 'FAILED' ? '<button class="link-btn" data-act="job-retry" data-id="' + j.id + '">' + ico('refresh', 14) + '重试</button>' : '') + '</div></td></tr>';
      }).join('') : '<tr><td colspan="8"><div class="empty" style="padding:36px 20px"><div class="empty__art" style="width:70px;height:70px;border-radius:22px">' + ico('server', 30) + '</div><h4>没有符合条件的任务</h4><p>切换状态或任务类型筛选试试。</p></div></td></tr>';

      var table = '<div class="admin-table-card"><div class="table-scroll"><table class="table"><thead><tr><th style="text-align:left">任务 ID</th><th>任务类型</th><th>状态</th><th>触发方式</th><th>开始时间</th><th class="col-num">耗时</th><th>操作人</th><th>操作</th></tr></thead><tbody>' + rows + '</tbody></table></div>' +
        '<div class="admin-table-foot"><span>共 ' + list.length + ' 条任务记录 · 自动刷新间隔 5 秒（Mock）</span><span class="pill-soft">' + ico('info', 12) + ' 结果保存在当前页面</span></div></div>';

      var content = '<div class="admin-page-head"><div><h2>任务中心</h2><div class="sub">查看推荐计算、知识库索引与数据清理等后台任务的执行状态，并支持手动触发</div></div>' +
        '<span class="pill-soft">' + ico('server', 12) + ' 本页演示 8 类后台任务</span></div>' + summary + triggers + toolbar + table;

      return UI.adminShell('jobs', { title: '任务中心', group: '推荐与 AI' }, content);
    }
  });

  UI.openJobDrawer = function (id) {
    var st = jobsState();
    var j = st.list.filter(function (x) { return x.id === id; })[0]; if (!j) return;
    var stt = M.jobStatus[j.status];
    var body = '<div class="row gap-2 wrap mb-3"><span class="badge ' + stt.cls + '">' + stt.label + '</span><span class="job-type">' + ico('zap', 13) + j.type + '</span><span class="badge badge--outline">' + M.jobTrigger[j.trigger] + '</span></div>' +
      '<dl class="kv mb-4"><dt>任务 ID</dt><dd class="mono">' + j.id + '</dd><dt>任务名称</dt><dd>' + esc(j.label) + '</dd><dt>开始时间</dt><dd class="num">' + j.start + '</dd><dt>耗时</dt><dd class="num">' + j.duration + '</dd><dt>操作人</dt><dd>' + esc(j.operator) + '</dd></dl>' +
      '<div class="qd-block"><div class="qd-label">' + ico('file-text', 14) + '执行结果（JSON）</div><div class="job-result-pre">' + esc(j.result) + '</div></div>' +
      '<div class="qd-block"><div class="qd-label">' + ico('list', 14) + '执行日志</div><div class="code-block">' + esc(j.logs.join('\n')) + '</div></div>';
    UI.drawer({
      title: j.label, sub: '任务执行结果与日志', body: body,
      foot: '<button class="btn btn-outline btn-sm" data-close>关闭</button><button class="btn btn-primary btn-sm" data-act="job-retry" data-id="' + j.id + '">' + ico('refresh', 15) + '重新执行</button>'
    });
  };
})();
