// 教程识别探针 v1.1.0 —— 全功能覆盖，功能表来自插件清单 decl.features，判定全在插件 JS。
// 宿主注入 window.AFFLinkHost = { state:{alive,foreground,lastActivity,lastAt,fresh}, args:{查询参数}, decl:{清单 probe 声明} }
// 判定后调 AFFLink.done(ok, callbackUrl)，宿主只做 manifest 白名单二次校验后打开回调页。

(function () {
  try {
    var H = window.AFFLinkHost || {};
    var state = H.state || {};
    var args = H.args || {};
    var decl = H.decl || {};
    var features = decl.features || {};
    var cb = args.cb || '';
    var want = args.feature || '';        // 期望功能（可空：任意已知功能均可）
    var last = state.lastActivity || '';   // 宿主最后停留的 Activity 全类名（兼容简单名）
    var simpleLast = last.split('.').pop();

    function done(ok, url) {
      try { window.AFFLink && window.AFFLink.done(ok, url || ''); } catch (e) {}
    }

    // 1) App 必须存活且状态新鲜（30 分钟内有前台活动）
    if (!state.alive || !state.fresh) { done(false); return; }

    // 2) 功能表非空、功能值必须已知
    var known = Object.keys(features);
    if (!known.length) { done(false); return; }
    if (want && !(want in features)) { done(false); return; }

    // 3) 当前必须停留在目标功能页：优先全类名，再退回简单名；不指定功能时任意已知功能均可
    var key = null;
    if (last in features) key = last;
    else if (simpleLast in features) key = simpleLast;
    if (!key) { done(false); return; }
    if (want && want !== key && want !== simpleLast) { done(false); return; }

    // 4) 满足条件：拼回调 URL，带上识别到的功能标识与教程页
    var meta = features[key] || {};
    var sep = cb.indexOf('?') >= 0 ? '&' : '?';
    var url = cb + sep + 'ok=1'
            + '&feature=' + encodeURIComponent(simpleLast)
            + '&activity=' + encodeURIComponent(last)
            + '&title=' + encodeURIComponent(meta.title || simpleLast)
            + '&tutorial=' + encodeURIComponent(meta.tutorial || '')
            + '&from=' + encodeURIComponent('affprobe');
    done(true, url);
  } catch (e) {
    done(false);
  }
})();
