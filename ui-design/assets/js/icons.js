/* 图标渲染工具：window.icon(name, size, extraClass) */
(function () {
  window.icon = function (name, size, cls) {
    var body = window.ICON_PATHS && window.ICON_PATHS[name];
    if (!body) { body = '<circle cx="12" cy="12" r="8"/><path d="M12 8v4M12 16h.01"/>'; }
    var s = size || 20;
    return '<svg class="icon' + (cls ? ' ' + cls : '') + '" width="' + s + '" height="' + s +
      '" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' + body + '</svg>';
  };
  window.iconPath = function (name) { return window.ICON_PATHS[name] || ''; };
})();
