/* ============================================================
   页面模板 · AI 智能客服（/assistant）
   ============================================================ */
(function () {
  var UI = window.UI, M = window.MOCK, ico = window.icon;
  var esc = UI.esc;

  function aiState() {
    if (!UI.ui.ai) UI.ui.ai = { activeId: 's1', streaming: false, run: null };
    if (!M.sessions.some(function (s) { return s.id === UI.ui.ai.activeId; })) UI.ui.ai.activeId = M.sessions[0].id;
    return UI.ui.ai;
  }
  UI.aiState = aiState;

  UI.aiScrollBottom = function () {
    var chat = document.getElementById('ai-chat');
    if (chat) chat.scrollTop = chat.scrollHeight;
  };

  UI.activeSession = function () {
    var st = aiState();
    return M.sessions.filter(function (s) { return s.id === st.activeId; })[0];
  };

  function toolStepHtml(t, i) {
    var cls = t.state === 'done' ? 'is-done' : (t.state === 'failed' ? 'is-failed' : 'is-running');
    var ic = t.state === 'done' ? 'check' : (t.state === 'failed' ? 'x-circle' : 'loader');
    var label = t.state === 'done' ? '完成' : (t.state === 'failed' ? '失败' : '执行中…');
    return '<div class="tool-step ' + cls + '" data-tool="' + i + '">' +
      '<span class="tool-step__icon">' + ico(ic, 13, t.state === 'running' ? 'spin' : '') + '</span>' +
      '<b>' + esc(t.name) + '</b><span>' + label + '</span>' +
      (t.ms ? '<span class="tool-step__ms">' + t.ms + 'ms</span>' : '') + '</div>';
  }

  function draftHtml(d, sid, mid) {
    if (d.submitted) {
      return '<div class="ai-draft is-submitted" data-mid="' + mid + '"><div class="ai-draft-done">' + ico('check-circle', 17) +
        '<span>已创建工单 <b class="num">' + esc(d.ticketNo) + '</b>，状态为「待处理」，客服会在 12 小时内回复。</span>' +
        '<a class="link-btn" href="account-tickets.html" style="margin-left:auto">查看工单' + ico('arrow-right', 14) + '</a></div></div>';
    }
    var typeOpts = M.ticketTypes.map(function (t) { return '<option' + (t === d.type ? ' selected' : '') + '>' + t + '</option>'; }).join('');
    var orderOpts = '<option value="">不关联订单</option>' + M.orders.map(function (o) {
      return '<option value="' + o.no + '"' + (o.no === d.orderNo ? ' selected' : '') + '>' + o.no + ' · ' + (M.orderStatus[o.status] || {}).label + '</option>';
    }).join('');
    return '<div class="ai-draft" data-sid="' + sid + '" data-mid="' + mid + '">' +
      '<div class="ai-draft__head"><span class="ic">' + ico('ticket', 15) + '</span><div><b>工单草稿 · 待你确认</b><span>只有点击「确认创建工单」才会正式提交给人工客服</span></div>' +
      '<span class="badge badge--brand badge--sm" style="margin-left:auto">' + ico('bot', 11) + ' AI 生成</span></div>' +
      '<div class="ai-draft__field"><span>主题</span><input class="input" data-draft="subject" value="' + esc(d.subject) + '" maxlength="40" aria-label="工单主题"></div>' +
      '<div class="ai-draft__field"><span>类型</span><select class="select" data-draft="type" aria-label="工单类型">' + typeOpts + '</select></div>' +
      '<div class="ai-draft__field"><span>关联订单</span><select class="select" data-draft="orderNo" aria-label="关联订单">' + orderOpts + '</select></div>' +
      '<div class="ai-draft__field" style="align-items:start"><span style="padding-top:8px">问题描述</span><textarea class="textarea" data-draft="desc" rows="3" aria-label="问题描述">' + esc(d.description) + '</textarea></div>' +
      '<div class="ai-draft__foot"><span class="hint">' + ico('info', 13) + ' 提交后可在「我的工单」中查看进度与客服回复</span>' +
      '<button class="btn btn-ghost btn-sm" data-act="draft-cancel" data-sid="' + sid + '" data-mid="' + mid + '">暂不创建</button>' +
      '<button class="btn btn-primary btn-sm" data-act="draft-confirm" data-sid="' + sid + '" data-mid="' + mid + '">' + ico('check', 15) + '确认创建工单</button></div></div>';
  }

  UI.aiMsgHtml = function (msg, sid, mid) {
    if (msg.role === 'user') {
      return '<div class="ai-msg ai-msg--user">' + UI.avatar('满', 'user') +
        '<div class="ai-msg__body"><div class="ai-msg__meta"><b>我</b><span class="time">' + esc(msg.time) + '</span></div>' +
        '<div class="ai-bubble-user">' + esc(msg.text) + '</div></div></div>';
    }
    var tools = msg.tools && msg.tools.length ? '<div class="ai-tools"><div class="ai-msg__meta" style="margin-bottom:2px">' + ico('zap', 12) + '<span>工具调用轨迹</span></div>' + msg.tools.map(toolStepHtml).join('') + '</div>' : '';
    var products = msg.products && msg.products.length ? '<div class="ai-products"><div class="ai-products__label">' + ico('shopping-bag', 14) + '为你筛选的商品（' + msg.products.length + '）· 来自 AI_CHAT 场景</div>' +
      '<div class="ai-products__grid">' + msg.products.map(function (it) { return UI.aiProductCard(it.id, it.reasonCode || 'AI_FILTER'); }).join('') + '</div></div>' : '';
    var cites = msg.citations && msg.citations.length ? '<div class="ai-cites-row">' + msg.citations.map(function (c) {
      return '<button class="ai-cite-chip" data-act="ai-cite" data-doc="' + esc(c.doc) + '" data-n="' + c.n + '" title="查看引用来源：' + esc(c.title) + '"><span class="n">' + c.n + '</span><span class="t">' + esc(c.title) + '</span>' + ico('arrow-up-right', 12) + '</button>';
    }).join('') + '</div>' : '';
    var draft = msg.draft ? draftHtml(msg.draft, sid, mid) : '';
    var stopped = msg.stopped ? '<span class="ai-stopped-tag">' + ico('stop', 12) + ' 已停止生成</span>' : '';
    var actions = '<div class="ai-msg__actions">' +
      '<button class="ai-act" data-act="ai-copy" data-sid="' + sid + '" data-mid="' + mid + '" title="复制回答" aria-label="复制回答">' + ico('copy', 15) + '</button>' +
      '<button class="ai-act' + (msg.feedback === 'up' ? ' is-on-up' : '') + '" data-act="ai-feedback" data-val="up" data-sid="' + sid + '" data-mid="' + mid + '" title="有帮助" aria-label="有帮助">' + ico('thumbs-up', 15) + '</button>' +
      '<button class="ai-act' + (msg.feedback === 'down' ? ' is-on-down' : '') + '" data-act="ai-feedback" data-val="down" data-sid="' + sid + '" data-mid="' + mid + '" title="需要改进" aria-label="需要改进">' + ico('thumbs-down', 15) + '</button>' +
      '<button class="ai-act ai-act--text" data-act="ai-regen" data-sid="' + sid + '" data-mid="' + mid + '" title="重新生成">' + ico('refresh', 14) + '重新生成</button>' +
      stopped + '</div>';
    return '<div class="ai-msg" data-mid="' + mid + '"><span class="ai-msg__avatar ai-msg__avatar--ai">' + ico('bot', 17) + '</span>' +
      '<div class="ai-msg__body"><div class="ai-msg__meta"><b>拾光 AI 助手</b><span class="badge badge--sky badge--sm">' + ico('sparkles', 11) + ' Mock 引擎</span><span class="time">' + esc(msg.time) + '</span></div>' +
      '<div class="ai-card">' + tools +
      '<div class="ai-card__text">' + msg.text + '</div>' + products +
      (msg.moreText ? '<div class="ai-card__text" style="margin-top:9px">' + msg.moreText + '</div>' : '') +
      cites + draft + '</div>' + actions + '</div></div>';
  };

  UI.define('assistant', {
    type: 'user', title: 'AI 智能客服', route: '/assistant', nav: 'assistant',
    notes: [
      { title: '布局与视觉', icon: 'layout', items: ['276px 会话侧栏 + 自适应对话主区，整体高度固定为 820px，内部独立滚动', '侧栏展示新建会话、历史会话与「知识库 + 商品库」提示，底部可跳转我的工单', 'AI 消息采用「头像 + 元信息 + 卡片 + 操作栏」结构，卡片内可包含工具轨迹、商品卡、引用与工单草稿'] },
      { title: '核心体验', icon: 'bot', items: ['工具调用轨迹逐步展示、可折叠地呈现理解意图 → 检索偏好 → 搜索商品 → 预算过滤的过程', '回答文本逐字流式输出，生成中发送按钮变为「停止生成」，可随时中止', '引用以角标与来源 Chip 双重呈现，点击可预览知识库原文片段', '工单草稿必须由用户确认后才会创建，防止 AI 越权写入'] },
      { title: 'Mock 交互', icon: 'zap', items: ['输入任意问题并发送即可触发流式回答：命中「推荐 / 预算 / 商品词」会返回带理由的商品卡，命中「退货 / 换货 / 工单」会生成工单草稿，命中「订单 / 物流」会返回物流说明', '回答下方的复制、点赞、点踩、重新生成与「停止生成」均可交互', '确认工单草稿后会真实出现在「我的工单」与「管理端 AI 工单」中'] }
    ],
    render: function () {
      var st = aiState();
      var session = UI.activeSession();
      var activeId = session.id;

      var sessionsHtml = M.sessions.map(function (s) {
        var lastAi = s.messages.filter(function (m) { return m.role === 'ai'; }).pop();
        return '<div class="ai-session' + (s.id === activeId ? ' is-active' : '') + '" data-act="ai-session" data-id="' + s.id + '" role="button" tabindex="0">' +
          '<div class="ai-session__title">' + esc(s.title) + '</div>' +
          '<div class="ai-session__meta"><span>' + esc(s.updatedAt) + '</span><span class="dot"></span><span>' + s.messages.length + ' 条消息</span>' +
          (lastAi && lastAi.draft && lastAi.draft.submitted ? '<span class="dot dot--green"></span><span>已建工单</span>' : '') + '</div>' +
          '<button class="ai-session__more" data-act="ai-session-more" data-id="' + s.id + '" aria-label="会话更多操作">' + ico('more-horizontal', 15) + '</button></div>';
      }).join('');

      var side = '<aside class="ai-side"><div class="ai-side__head">' +
        '<div class="row-between" style="padding:0 2px 10px"><div class="ai-side__title" style="padding:0">' + ico('chat', 17) + '对话记录</div>' +
        '<button class="btn btn-primary btn-sm" data-act="ai-new">' + ico('plus', 14) + '新建会话</button></div>' +
        '<div class="ai-usage-row"><div class="ai-usage"><b>' + (12 + Math.max(0, M.sessions.length - 3)) + '</b>本周对话</div><div class="ai-usage"><b>' + M.tickets.filter(function (t) { return t.fromAI; }).length + '</b>AI 转工单</div></div></div>' +
        '<div class="ai-side__list">' + sessionsHtml + '</div>' +
        '<div class="ai-side__foot"><div class="ai-side__tip">' + ico('shield', 15) + '<div>回答基于知识库（9 篇已发布文档）与商品库生成，商品推荐均附带可解释理由；重要信息请以页面为准。</div></div>' +
        '<a class="btn btn-outline btn-sm btn-block mt-3" href="account-tickets.html">' + ico('ticket', 15) + '查看我的工单</a></div></aside>';

      var chatBody;
      if (!session.messages.length) {
        chatBody = '<div class="ai-chat__welcome"><div class="orb">' + ico('sparkles', 27) + '</div>' +
          '<h3>你好，' + M.user.name + '，我是拾光 AI 购物助手</h3>' +
          '<p>可以告诉我你的预算、使用场景或想解决的问题，我会结合你的偏好从商品库中筛选，并附上推荐理由与知识库引用；售后问题还能帮你生成工单草稿。</p>' +
          '<div class="ai-suggest" style="justify-content:center;margin-top:16px">' + M.aiSuggestions.map(function (s) {
            return '<button class="suggest-chip" data-act="ai-suggest" data-text="' + esc(s) + '">' + ico('sparkles', 13) + esc(s) + '</button>';
          }).join('') + '</div></div>';
      } else {
        chatBody = session.messages.map(function (m, i) { return UI.aiMsgHtml(m, activeId, i); }).join('');
      }

      var main = '<div class="ai-main"><div class="ai-topbar">' +
        '<span class="ai-topbar__avatar">' + ico('bot', 19) + '</span>' +
        '<div class="ai-topbar__title"><h3>AI 购物助手 <span class="badge badge--brand badge--sm">Beta</span></h3>' +
        '<p><span class="dot dot--green"></span>在线 · 知识库同步于 2026-12-19 08:30 · 平均响应 0.8s</p></div>' +
        '<div class="ai-topbar__actions"><span class="ai-model-pill">' + ico('target', 13) + 'AI_CHAT 场景 · Mock 引擎</span>' +
        '<button class="btn btn-outline btn-sm" data-act="ai-human">' + ico('headset', 15) + '转人工客服</button>' +
        '<button class="icon-btn tooltip-host" data-tip="清空当前会话" data-act="ai-clear" aria-label="清空当前会话">' + ico('trash', 17) + '</button></div></div>' +
        '<div class="ai-chat" id="ai-chat">' + chatBody + '</div>' +
        '<div class="ai-composer-wrap">' +
        '<div class="ai-suggest">' + M.aiSuggestions.map(function (s) {
          return '<button class="suggest-chip" data-act="ai-suggest" data-text="' + esc(s) + '">' + ico('sparkles', 13) + esc(s) + '</button>';
        }).join('') + '</div>' +
        '<div class="ai-composer"><textarea id="ai-input" rows="1" placeholder="描述你的需求，例如：200 元以内适合小户型的阅读灯…" aria-label="输入消息"></textarea>' +
        '<div class="ai-composer__foot"><span class="ai-composer__hint">' + ico('info', 13) + 'Enter 发送 · Shift + Enter 换行 · 内容由 Mock 引擎生成</span>' +
        '<button class="ai-composer__send" id="ai-send" data-act="ai-send" aria-label="发送消息" title="发送">' + ico('send', 18) + '</button></div></div>' +
        '<div class="ai-disclaimer">AI 可能会出错，请核对重要信息；涉及售后与退款时，请以工单中客服的最终确认为准。</div>' +
        '</div></div>';

      return UI.userHeader('assistant') + '<main class="page" style="padding:18px 0 26px"><div class="container"><div class="ai-shell">' + side + main + '</div></div></main>';
    },
    mount: function () { UI.aiScrollBottom(); }
  });
})();
