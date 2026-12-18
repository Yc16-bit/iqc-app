/* IQC 个人云版 PWA SW：外壳预缓存，离线可开；数据离线由 IndexedDB 承担 */
const C = 'iqc-cloud-pwa-v34';
const SHELL = ['./', './index.html', './manifest.json', './icon-192.png', './icon-512.png', './icon-maskable-512.png'];
const FALLBACK = '<!doctype html><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>IQC 质量平台</title><body style="font-family:system-ui;padding:32px 22px;background:#f5f7fb;color:#22314a"><h3>暂时连不上外壳页面</h3><p style="line-height:1.8;color:#5b6b84">网络刚刚中断了一下。已缓存的数据不受影响，点下面按钮重试即可；若多次失败，切换 Wi-Fi / 流量后再试。</p><button onclick="location.reload()" style="padding:12px 22px;border:0;border-radius:10px;background:#2f6bff;color:#fff;font-size:16px">重新打开</button></body>';
self.addEventListener('install', e => {
  e.waitUntil(caches.open(C).then(c => c.addAll(SHELL)).then(() => self.skipWaiting()));
});
self.addEventListener('activate', e => {
  e.waitUntil(caches.keys().then(ks => Promise.all(ks.filter(k => k !== C).map(k => caches.delete(k)))).then(() => self.clients.claim()));
});
self.addEventListener('fetch', e => {
  const req = e.request;
  if (req.method !== 'GET') return;
  const u = new URL(req.url);
  if (u.origin !== location.origin) return; // GitHub API 不缓存，走 IndexedDB
  if (req.mode === 'navigate') {
    e.respondWith(fetch(req).then(r => { const cp = r.clone(); caches.open(C).then(c => c.put('./index.html', cp)); return r; }).catch(() => caches.match('./index.html').then(h => h || caches.match('./')).then(h => h || new Response(FALLBACK, { headers: { 'Content-Type': 'text/html; charset=utf-8' } }))));
    return;
  }
  // 静态资源网络优先，离线回缓存，避免旧图标/旧外壳卡住
  e.respondWith(fetch(req).then(r => { if (r.ok) { const cp = r.clone(); caches.open(C).then(c => c.put(req, cp)); } return r; }).catch(() => caches.match(req).then(h => h || fetch(req))));
});
