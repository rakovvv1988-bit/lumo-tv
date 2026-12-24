const nameCache='lumo-web-702';
const files=['./','index.html','app.js','style.css','app.webmanifest','mirror.html','small.png','icon.png','icon.svg'];
self.addEventListener('install',e=>e.waitUntil(caches.open(nameCache).then(c=>c.addAll(files)).then(()=>self.skipWaiting())));
self.addEventListener('activate',e=>e.waitUntil(self.clients.claim()));
self.addEventListener('fetch',e=>{
 if(e.request.method==='GET'&&files.some(f=>e.request.url===new URL(f,self.registration.scope).href))
 e.respondWith(fetch(e.request).then(async r=>{if(r.ok)await (await caches.open(nameCache)).put(e.request,r.clone());return r}).catch(()=>caches.match(e.request)));
});
