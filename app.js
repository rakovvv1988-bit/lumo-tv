'use strict';
const MOBILE=702;
let touched=false;
for(const event of ['pointerdown','keydown','input'])document.addEventListener(event,()=>{touched=true},{capture:true});
const $=q=>document.querySelector(q), all=q=>[...document.querySelectorAll(q)];
const SITE='https://rakovvv1988-bit.github.io/lumo-tv/';
const local=location.port==='8787' && location.protocol==='http:';
const icons={mic:'M9 5a3 3 0 0 1 6 0v7a3 3 0 0 1-6 0zM5 10v2a7 7 0 0 0 14 0v-2M12 19v3M9 22h6',
power:'M12 2v10 M6.5 5a9 9 0 1 0 11 0',plus:'M4 12h16M12 4v16',minus:'M4 12h16',
up:'m6 15 6-6 6 6',down:'m6 9 6 6 6-6',prev:'m15 6-6 6 6 6',next:'m9 6 6 6-6 6',
sound:'M3 9h4l5-4v14l-5-4H3z M16 9q3 3 0 6M19 6q6 6 0 12',
back:'M9 5 3 11l6 6M3 11h12q6 0 6 5v2',home:'m3 10 9-7 9 7v9q0 2-2 2h-4v-7H9v7H5q-2 0-2-2z',
keyboard:'M4 5h16q2 0 2 2v10q0 2-2 2H4q-2 0-2-2V7q0-2 2-2M6 9h.1M10 9h.1M14 9h.1M18 9h.1M6 12h.1M10 12h.1M14 12h.1M18 12h.1M8 16h8',
input:'M4 8V5h17v14H4v-3M2 12h12m-4-4 4 4-4 4',rewind:'M12 12 21 5v14l-9-7V5l-9 7 9 7z',forward:'M12 12 3 5v14l9-7V5l9 7-9 7z',play:'M4 5v14l10-7zM17 6v12M21 6v12',stop:'M5 5h14v14H5z',more:'M5 12h.5M12 12h.5M19 12h.5',
remote:'M9 2h6q3 0 3 3v14q0 3-3 3H9q-3 0-3-3V5q0-3 3-3M12 6a2.5 2.5 0 1 0 .1 0M10 15h4M10 18h4',
sun:'M12 7a5 5 0 1 0 .01 0M12 2v2M12 20v2M2 12h2M20 12h2M5 5l1 1M18 18l1 1M5 19l1-1M18 6l1-1',
cast:'M2 8V5q0-1 1-1h18q1 0 1 1v14q0 1-1 1h-6M2 11q9 0 9 9M2 15q5 0 5 5M2 19v1h1',
settings:'M4 6h4m4 0h8M4 12h10m4 0h2M4 18h3m4 0h9M10 4a2 2 0 1 0 .01 0M16 10a2 2 0 1 0 .01 0M9 16a2 2 0 1 0 .01 0',
x:'M6 6l12 12M6 18 18 6',mirror:'M2 15V4h15v3M7 9h15v11H7z',finger:'M6 13V5q6-5 12 0v8M9 15V8q3-4 6 0v9M12 10v11M3 10v4M21 10v4'
};
all('[data-i]').forEach(n=>n.innerHTML='<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-linecap="round" stroke-linejoin="round" stroke-width="'+(n.dataset.i==='more'?3.2:1.75)+'" aria-hidden="true"><path d="'+icons[n.dataset.i]+'"/></svg>');
const dialog=$('dialog'), link=$('#link');
let demo=false, live=false, info={}, demoVolume=18,timer,mirror;
function toast(msg){clearTimeout(timer);let el=dialog.open?$('#feedback'):$('#notice');el.textContent=msg;timer=setTimeout(()=>el.textContent='',3600)}
function show(title,html){$('#notice').textContent='';$('#content').innerHTML='<h2>'+title+'</h2>'+html+'<p id="feedback" role="status"></p>';bindTicks(dialog);if(!dialog.open)dialog.showModal()}
$('#x').onclick=()=>dialog.close();
dialog.onclick=e=>{if(e.target===dialog)dialog.close()};
const btn=(a,t,cls='secondary')=>'<button class="'+cls+'" data-do="'+a+'">'+t+'</button>';
const key=(a,t)=>'<button data-key="'+a+'">'+t+'</button>';
const store={get(k){try{return localStorage.getItem('lumo1.'+k)||''}catch{return ''}},set(k,v){try{localStorage.setItem('lumo1.'+k,v)}catch{}}};
let token=local;
function render(){
 $('#webUpdate').hidden=!live||demo;
 $('#webVersion').textContent='Мобильный пульт · '+MOBILE;
 const newer=info.mobile>MOBILE;
 $('#webStatus').textContent=newer?'Готова версия '+info.mobile+'. Она откроется при следующем запуске.':info.updateState||'';
 $('[data-do=reloadWeb]').hidden=!newer;
 if(newer&&!Array.from(document.querySelectorAll('input[type="text"],input[type="url"],textarea')).some(i=>i.value)&&live&&!demo&&!touched&&!dialog.open&&!document.hidden&&!mirror&&!location.hash)location.reload();
 $('#sharing').hidden=live&&!!info.guest;
 $('[data-do=revoke]').hidden=!live||demo;
 link.className=demo?'demo':live?'live':'';
 $('#link span').textContent=demo?'Демо':live?'Подключено':'Подключить ТВ';
 $('#model').textContent=demo?'ДЕМО · БЕЗ ТЕЛЕВИЗОРА':live?'PHILIPS · ANDROID '+info.os:'PHILIPS · ANDROID TV';
 $('#vol').textContent=demo?demoVolume:live?info.muted?'Выкл':info.volume:'';
 $('#about').textContent=live?'Android '+info.os+' · '+(info.paired?'Кнопки Philips сопряжены':'Нужен PIN для навигации'):'Подключись, чтобы увидеть версию Android и свободное место.';
 $('#tvModel').textContent=live?info.model:'Philips · Гостиная';
 $('#storage').hidden=!live;
 if(live){$('#storage').innerHTML='<p></p><progress></progress>';$('#storage p').textContent='Доступно '+(info.free/1073741824).toFixed(1)+' из '+(info.total/1073741824).toFixed(1)+' ГБ';$('progress').max=info.total;$('progress').value=info.total-info.free}
 $('#player').textContent=live?info.player:'';
 if(!demo&&!inflight&&!waiting.length)sceneView(live?info.scene||'':'');
}
async function rpc(action,value=''){
 if(!local)throw Error('Нужна домашняя сеть');
 const ctl=new AbortController(),t=setTimeout(()=>ctl.abort(),12500);
 try{
 const r=await fetch('/api',{method:'POST',cache:'no-store',headers:{'Content-Type':'application/json','X-Lumo':'1'},body:JSON.stringify({action,value}),signal:ctl.signal});
 if(r.status===401){token='';live=false;render()}
 const v=await r.json();if(v.error)throw Error(v.error);return v;
 }catch(e){if(e.name==='AbortError'||e.name==='TypeError'){live=false;render();throw Error('Нет ответа. Открой Lumo на ТВ и проверь Wi-Fi.')}throw e}finally{clearTimeout(t)}
}
async function refresh(){if(!token||demo)return;info=await rpc('status');live=true;render()}
function connect(){
 let html='';
 if(!local)html='<ol><li>Установи <a href="./Lumo-TV.apk" download>Lumo TV для Android TV</a> на телевизор и открой его.</li><li>Подключи iPhone к той же сети. Отсканируй QR-код на ТВ или введи IP ниже.</li><li>В Safari добавь открывшийся локальный пульт на экран «Домой».</li></ol><input id="ip" placeholder="Например, 192.168.1.15" inputmode="decimal" aria-label="IP телевизора">'+btn('open','Открыть пульт в домашней сети','primary')+'<p>Переход на локальный HTTP-адрес. Используй только доверенную сеть.</p>';
 else if(live)html='<p>Есть связь с Lumo TV. '+(info.paired?'Сопряжение Philips сохранено.':'Громкость уже можно проверить. Для навигации и Ambilight запусти сопряжение.')+'</p>'+(info.guest?'':btn('pair',info.paired?'Повторить сопряжение Philips':'Получить PIN Philips','primary'))+btn('forget','Отключить этот iPhone');
 else html='<p>Открой Lumo на ТВ. Введи шестизначный код с экрана телевизора.</p><input id="code" type="text" inputmode="numeric" maxlength="6" placeholder="Код Lumo">'+btn('login','Подключиться','primary')+(token?btn('retry','Проверить связь'):'');
 if(local&&live)html+='<p>Добавь эту страницу на экран «Домой». Пульт запомнит привязку. В роутере лучше закрепить адрес телевизора.</p>';
 if(!live)html+=btn('demo',demo?'Выйти из демо':'Попробовать без ТВ');
 show('Подключение',html);if($('#ip'))$('#ip').value=store.get('ip');
}
function ready(){if(!live&&!demo){connect();return false}return true}
function validIP(ip){const a=ip.split('.');return a.length===4&&a.every(x=>/^\d{1,3}$/.test(x)&&String(+x)===x&&+x<256)&&(a[0]==='10'||a[0]==='192'&&a[1]==='168'||a[0]==='172'&&+a[1]>=16&&+a[1]<=31)}
const names={VolumeUp:'Громче',VolumeDown:'Тише',Confirm:'OK',CursorUp:'Вверх',CursorDown:'Вниз',CursorLeft:'Влево',CursorRight:'Вправо',Home:'Домой',Mute:'Звук',Back:'Назад',ChannelStepUp:'Канал +',ChannelStepDown:'Канал −',Source:'Источники',Rewind:'Назад',FastForward:'Вперёд',PlayPause:'Пуск / пауза'};
async function execute(action,value='',label='Команда отправлена'){
 if(!ready())return;
 if(demo){if(value==='VolumeUp'||value==='VolumeDown'){demoVolume=Math.max(0,Math.min(100,demoVolume+(value==='VolumeUp'?1:-1)));render();label='Громкость '+demoVolume}toast('Демо · '+label);return}
 const r=await rpc(action,value);
 if(r.needPair){connect();return}
 if(r.message)toast(r.message);else if(action!=='key')toast(label);
 if(r.os){info=r;render()}else refresh().catch(()=>{});
}
function controls(mode){$('#disc').hidden=mode;$('#touch').hidden=!mode;all('.mode button').forEach((b,i)=>b.classList.toggle('selected',i===+mode))}
let invitation='',countdown;
function endInvite(){
 clearInterval(countdown);
 const old=invitation;invitation='';
 if(old)rpc('cancel',old).catch(()=>{});
}
dialog.addEventListener('close',endInvite);
const actions={
 async checkWeb(){info=await rpc('checkWeb');render()},
 reloadWeb(){location.reload()},
 async invite(){
  if(!live||demo)return show('Семейный доступ','<p>Открой подключённый пульт в домашней сети. Здесь появится QR-код для второго телефона.</p>');
  endInvite();
  const {bits,ticket}=await rpc('invite');
  invitation=ticket;
  const n=Math.sqrt(bits.length);
  let path='';
  for(let i=0;i<bits.length;i++)if(bits[i]==='1')path+='M'+(i%n)+' '+Math.floor(i/n)+'h1v1h-1z';
  show('Поделиться пультом','<p>На втором iPhone подключись к тому же Wi-Fi. Наведи камеру на код и открой ссылку. Доступ получит первый, кто её откроет.</p><svg id="shareQR" viewBox="0 0 '+n+' '+n+'" shape-rendering="crispEdges"><path fill="black" d="'+path+'"/></svg><p id="expiry"></p>');
  const until=Date.now()+120000;
  function tick(){
   const left=Math.ceil((until-Date.now())/1000);
   if(!$('#expiry'))return endInvite();
   if(left<=0){endInvite();show('Время истекло',btn('invite','Новый QR-код'));return}
   $('#expiry').textContent='Одноразовый код · '+left+' с. Закрой окно для отмены.';
  }
  countdown=setInterval(tick,1000);tick();
 },
 async revoke(){
  if(!confirm('Отключить все телефоны, добавленные по приглашению?'))return;
  await rpc('revoke');toast('Семейный доступ отключён');
 },
 connect,arrows:()=>controls(false),touch:()=>controls(true),
 open(){const ip=$('#ip').value.trim();if(!validIP(ip))return toast('Введи локальный IPv4 с экрана ТВ');store.set('ip',ip);location.href='http://'+ip+':8787/'},
 async login(){const c=$('#code').value.trim();if(!/^\d{6}$/.test(c))return toast('Введи 6 цифр');await rpc('login',c);token=true;demo=false;await refresh();connect()},
 async retry(){token=true;await refresh();connect()},
 async forget(){await rpc('forget');token='';live=false;render();dialog.close()},
 async pair(){await rpc('pair');show('PIN Philips','<p>Введи код из системного сообщения Philips. Это отдельный код для кнопок пульта.</p><input id="pin" inputmode="numeric" maxlength="8" placeholder="PIN Philips">'+btn('grant','Подтвердить','primary'))},
 async grant(){await rpc('grant',$('#pin').value.trim());await refresh();dialog.close();toast('Philips подключён')},
 demo(){demo=!demo;dialog.close();render();if(!demo)refresh().catch(()=>{})},
 power(){if(ready())show('Режим ожидания','<p>После перехода в сон связь с пультом может прерваться. Для пробуждения может понадобиться штатный пульт.</p>'+btn('standby','Перевести ТВ в сон','primary'))},
 standby(){dialog.close();return execute('key','Standby','Режим ожидания')},
 digits(){if(ready())show('Канал','<div class="grid digits">'+[1,2,3,4,5,6,7,8,9,0].map(i=>key('Digit'+i,i)).join('')+key('Back','Назад')+key('Confirm','OK')+'</div>')},
 voice(){if(!ready())return;actions.keyboard();$('#text').focus()},
 keyboard(){if(ready())show('Текст и диктовка','<p>Открой поиск на ТВ. Коснись поля ниже и нажми микрофон на клавиатуре iPhone. Проверь распознанный текст. Не вводи пароли. Ввод текста зависит от приложения.</p><input id="text" maxlength="48" autocomplete="off" placeholder="Поиск">'+btn('type','Передать текст','primary'))},
 type(){const t=$('#text').value.trim();if(t)return execute('text',t,'Текст передан')},
 more(){if(ready())show('Ещё','<div class="grid">'+key('QuickMenu','Быстрое меню')+key('Options','Опции')+key('Info','Информация')+key('TV','Телевидение')+key('AmbilightOnOff','Ambilight')+key('Source','Входы')+'</div>'+btn('youtube','YouTube'))},
 openSettings:()=>execute('settings'),youtube:()=>execute('youtube'),apps:()=>execute('apps'),storage:()=>execute('storage'),
 send(){let url;try{url=new URL($('#url').value);if(url.protocol!=='https:'||url.username||url.password)throw Error()}catch{return toast('Нужна прямая ссылка https://…')};return execute('video',url.href,'Запрос воспроизведения')},
 stop(){mirror?.close();return execute('stop','','Остановка')},
 mirror(){if(!ready())return;if(demo)return toast('Демо · Для передачи нужен телевизор');mirror=window.open(SITE+'mirror.html#'+location.host,'lumoShare');$('#mirrorNote').textContent=mirror?'Вернись сюда после завершения показа.':'Разреши всплывающие окна в Safari.'}
};
window.addEventListener('message',async e=>{
 if(!local||!mirror||e.source!==mirror||e.origin!==new URL(SITE).origin)return;
 try{if(e.data?.offer){await rpc('offer',e.data.offer);for(let n=0;n<40;n++){await new Promise(r=>setTimeout(r,500));const v=await rpc('answer');if(v.answer){e.source.postMessage(v,e.origin);return}}throw Error('Открой Lumo на телевизоре и повтори.')}
 if(e.data?.stop)await rpc('stop')}catch(err){e.source.postMessage({error:err.message},e.origin)}
});
const speed=$('#fireSpeed'),depth=$('#fireDepth');
let fireTimer;
function fireLabels(){
 $('#speedText').textContent=speed.value.replace('.',',')+'×';
 $('#depthText').textContent=depth.value+'%';
}
for(const slider of [speed,depth]){
 const key='lumo.'+slider.id;
 try{const saved=localStorage.getItem(key);if(saved!==null)slider.value=saved}catch{}
 slider.oninput=()=>{
  fireLabels();
  try{localStorage.setItem(key,slider.value)}catch{}
  clearTimeout(fireTimer);
  // APK 0.7 restarts the loop on replacement. Send only the settled settings.
  if(activeScene==='fire'&&live&&!demo)fireTimer=setTimeout(()=>{
   if(activeScene==='fire'&&live&&!demo)enqueue('scene',scenePayload('fire',$('#strength').value));
  },270);
 };
}
fireLabels();
// Preserve full cycles at 12 samples per second, with TV-side interpolation.
function scenePayload(k,level){
 if(k!=='fire'||!info.mobile)return k+':'+level;
 let bytes='';
 const {sin,cos,PI,round}=Math;
 const frames=round(360/Number(speed.value)),contrast=Number(depth.value)/50;
 for(let f=0;f<frames;f++){
  const t=2*PI*f/frames;
  for(let i=0;i<32;i++){
   const p=i/31,h=Math.min(1,4*p,4*(1-p)),x=2*p-.5;
   const rise=t-.20*h,d=x+.055*sin(8*t+3*x)+.025*sin(12*t-4*x);
   const bed=.5+.5*cos(3.1*(x-.5));
   const large=.5+.27*sin(12*rise+5.1*d)+.23*cos(16*rise-6.7*d);
   const tip=.5+.32*sin(25*rise+12*d)+.18*cos(35*rise-16*d);
   const change=.61*(large-.5)+.23*(tip-.5);
   const heat=.16*bed+.42+change*contrast/(1+Math.max(0,contrast-1)*Math.abs(change)/.42),g=(.39+.61*h*(2-h))*(.71+.29*heat);
   bytes+=String.fromCharCode(round(255*g),round((36+(.38+.62*h)*(106*heat+77*heat*heat))*g),round((3+35*heat**3)*g));
  }
 }
 return k+':'+level+':'+btoa(bytes);
}
const scenes={fire:'Камин',ice:'Холодный лёд',hot:'Горячий лёд',red:'Красный',blue:'Синий',green:'Зелёный'};
const hues={fire:'#ff6e21',ice:'#67deff',hot:'#f58cfa',red:'#f74853',blue:'#4476ff',green:'#37d893'};
let activeScene='',readVersion=0;
function resetLevel(){readVersion++;$('#level').disabled=true;$('#actual').textContent='—';$('#levelNote').textContent='Нажми «Узнать яркость» для текущего режима.'}
function sceneView(kind){
 activeScene=kind;
 $('#fireTuning').hidden=kind!=='fire'||(!demo&&!info.mobile);
 if(kind!=='fire')clearTimeout(fireTimer);
 $('#sceneNote').textContent=info.fault||(kind?(demo?'Демо · ':'Сцена · ')+scenes[kind]+(kind==='fire'&&live&&info.rate?' · '+info.rate+' команд/с':''):'Выбери переливы для трёх сторон ТВ.');
 all('[data-scene]').forEach(x=>x.setAttribute('aria-pressed',String(kind===x.dataset.scene)));
 if(live&&kind&&document.activeElement!==$('#strength')){$('#strength').value=info.strength;$('#spct').textContent=info.strength+'%'}
 if(kind)resetLevel();
}
async function level(v=''){
 if(!ready())return;
 if(activeScene){$('#levelNote').textContent='Для сцены используй ползунок под палитрой.';return}
 const seq=++readVersion;
 $('#levelNote').textContent='Проверяю яркость…';
 try{
 const r=demo?{level:Number(v||60)}:await rpc('level',v);
 if(seq!==readVersion)return;
 if(r.needPair){resetLevel();connect();return}
 if(!Number.isFinite(r.level))throw Error();
 $('#level').disabled=false;$('#level').value=r.level;$('#actual').textContent=r.level+'%';$('#levelNote').textContent=demo?'Демо · пример регулировки':'Значение подтверждено телевизором.';
 }catch(e){if(seq===readVersion){resetLevel();$('#levelNote').textContent=e.message||'Philips не вернул значение яркости.'}}
}
actions.readLevel=()=>level();
$('#scenes').innerHTML=Object.entries(scenes).map(([k,t])=>'<button data-scene="'+k+'" style="--h:'+hues[k]+'">'+t+'</button>').join('');
$('#scenes').onclick=async e=>{
 const k=e.target.dataset.scene;if(!k||!ready())return;
 await switchMode();try{const r=demo?{scene:k}:await rpc('scene',scenePayload(k,$('#strength').value));if(r.needPair)return connect();info.fault='';sceneView(r.scene);if(!demo)await refresh()}catch(err){$('#sceneNote').textContent=err.message}
};
const lights={STANDARD:'Видео',NATURAL:'Природа',GAME:'Игра',VIVID:'Яркий',AUDIO:'Музыка',OFF:'Выключить'};
$('#styles').innerHTML=Object.entries(lights).map(([v,t])=>'<button data-light="'+v+'">'+t+'</button>').join('');
function paint(){let v=$('#paint').value;$('#tv').style.setProperty('--left',v);$('#tv').style.setProperty('--right',v);$('#tv').style.opacity=.3+.007*$('#intensity').value;$('#pct').textContent=$('#intensity').value+'%'}
const palette=$('#palette'),swatch=$('#paint'),cursor=$('#cursor');
let finger=null, waiting=[], inflight=false, nextAt=0, clock, edit=0, dim=0;
function rgbAt(x,y){
 const c=1-y,h=x*6;
 return '#'+[5,3,1].map(n=>{const k=(h+n)%6;return Math.round(255*(1-c*Math.max(0,Math.min(1,k,4-k)))).toString(16).padStart(2,'0')}).join('');
}
function preview(){
 paint();$('#hex').textContent=swatch.value.toUpperCase();
 $('#sample').style.background=swatch.value;
}
function enqueue(action,value){
 if(!live||demo)return;
 const item={action,value,id:++edit};
 waiting=waiting.filter(q=>q.action!==action);
 waiting.push(item);
 drain();
}
async function drain(){
 if(inflight||!waiting.length)return;
 clearTimeout(clock);
 if(Date.now()<nextAt){clock=setTimeout(drain,nextAt-Date.now());return}
 const q=waiting.shift();
 if(!live||demo){waiting=[];return}
 inflight=true;nextAt=Date.now()+95;
 try{
 const r=await rpc(q.action,q.value);
 if(r.needPair){waiting=[];connect();return}
 if(q.action==='color'){info.scene='';info.fault='';sceneView('')}
 if(edit===q.id)$('#liveNote').textContent='Команда отправлена';
 }catch(e){if(edit===q.id){$('#liveNote').textContent=e.message;toast(e.message)}}
 finally{inflight=false;drain()}
}
async function switchMode(){
 clearTimeout(fireTimer);clearTimeout(dim);waiting=[];edit++;readVersion++;
 while(inflight)await new Promise(r=>setTimeout(r,25));
}
function choose(){
 clearTimeout(fireTimer);waiting=waiting.filter(q=>q.action!=='scene');
 preview();
 if(!live&&!demo){$('#liveNote').textContent='Предпросмотр · подключи ТВ для передачи';return}
 if(demo){sceneView('');$('#liveNote').textContent='Демо · предпросмотр';return}
 $('#liveNote').textContent='Передаю цвет…';
 enqueue('color',swatch.value+':'+$('#intensity').value);
}
let px=.53,py=.26;
function position(x,y){
 px=Math.max(0,Math.min(1,x));py=Math.max(0,Math.min(1,y));
 cursor.style.left=px*100+'%';cursor.style.top=py*100+'%';
 swatch.value=rgbAt(px,py);choose();
}
function point(e){
 const b=palette.getBoundingClientRect();
 position((e.clientX-b.left)/b.width,(e.clientY-b.top)/b.height);
}
palette.addEventListener('touchmove',e=>{if(e.cancelable)e.preventDefault()},{passive:false});
palette.onpointerdown=e=>{if(finger!==null)return;finger=e.pointerId;palette.setPointerCapture(finger);point(e)};
palette.onpointermove=e=>{if(e.pointerId===finger)point(e)};
palette.onpointerup=e=>{if(e.pointerId===finger){point(e);finger=null}};
palette.onlostpointercapture=palette.onpointercancel=e=>{if(e.pointerId===finger)finger=null};
palette.onkeydown=e=>{const m={ArrowRight:[.005,0],ArrowLeft:[-.005,0],ArrowUp:[0,-.02],ArrowDown:[0,.02]}[e.key];if(m){e.preventDefault();position(px+m[0],py+m[1])}};
$('#intensity').oninput=choose;
$('#strength').oninput=e=>{
 $('#spct').textContent=e.target.value+'%';
 if(activeScene){info.strength=Number(e.target.value);enqueue('strength',e.target.value)}
};
$('#level').oninput=e=>{
 const value=e.target.value;
 ++readVersion;$('#actual').textContent=value+'%';
 $('#levelNote').textContent=demo?'Демо · яркость режима':'Меняю яркость…';
 clearTimeout(dim);enqueue('dim',value);
 const id=edit;
 if(live)dim=setTimeout(async()=>{
 while(inflight||waiting.length)await new Promise(r=>setTimeout(r,40));
 if(id===edit&&!activeScene&&live)await level();
 },450);
};
preview();

let queue=Promise.resolve(),pending=0;
const feedbackSwitch=$('#haptic');
let ticks=true;
try{ticks=localStorage.getItem('lumo.ticks')!=='off'}catch{}
function paintTicks(){
 feedbackSwitch.setAttribute('aria-checked',String(ticks));
 document.body.classList.toggle('ticks',ticks);
}
feedbackSwitch.onclick=()=>{
 ticks=!ticks;paintTicks();
 try{localStorage.setItem('lumo.ticks',ticks?'on':'off')}catch{}
};
const tvButtons='button[data-key],button[data-do="standby"]';
function bindTicks(root){
 if(typeof navigator.vibrate==='function'||!('switch' in document.createElement('input')))return;
 for(const button of root.querySelectorAll(tvButtons)){
  if(button.querySelector('.tickTarget'))continue;
  // A real tap on the label lets WebKit provide its native switch tick.
  const label=document.createElement('label'),input=document.createElement('input');
  label.className='tickTarget';label.setAttribute('aria-hidden','true');
  input.type='checkbox';input.setAttribute('switch','');input.tabIndex=-1;
  input.addEventListener('click',e=>e.stopPropagation());
  label.append(input);button.append(label);
 }
}
paintTicks();bindTicks(document);
document.addEventListener('click',e=>{
 if(ticks&&e.target.closest(tvButtons)&&typeof navigator.vibrate==='function'){
  try{navigator.vibrate(7)}catch{}
 }
},true);
function sendKey(k,label){if(!ready()||pending>=4)return;pending++;queue=queue.then(()=>execute('key',k,label||names[k]||k)).catch(e=>toast(e.message)).finally(()=>pending--)}
document.addEventListener('click',async e=>{
 const b=e.target.closest('button');if(!b)return;const {tab,key:k,do:a,light}=b.dataset;
 try{
 if(tab){all('section').forEach(s=>s.hidden=s.id!==tab);all('nav button').forEach(n=>n.classList.toggle('current',n===b));scrollTo(0,0);if(tab==='system')await refresh();if(tab==='light'&&(live||demo))await actions.readLevel();return}
 if(k){if(dialog.open&&!b.closest('.digits'))dialog.close();return sendKey(k,b.textContent||names[k])}
 if(light){if(!ready())return;await switchMode();await execute('light',light,lights[light]);if(demo)sceneView('');resetLevel();return}
 if(a){b.disabled=true;await actions[a]()}
 }catch(err){toast(err.message)}finally{b.disabled=false}
});
let start;
const touch=$('#touch');
touch.onpointerdown=e=>{touch.setPointerCapture(e.pointerId);start=[e.clientX,e.clientY]};
touch.onpointercancel=()=>start=null;
touch.onpointerup=e=>{if(!start)return;const x=e.clientX-start[0],y=e.clientY-start[1];start=null;sendKey(Math.max(Math.abs(x),Math.abs(y))<14?'Confirm':'Cursor'+(Math.abs(x)>Math.abs(y)?x>0?'Right':'Left':y>0?'Down':'Up'))};
window.addEventListener('keydown',e=>{if(dialog.open||$('#remote').hidden)return;const k=({ArrowUp:'CursorUp',ArrowDown:'CursorDown',ArrowLeft:'CursorLeft',ArrowRight:'CursorRight',Enter:'Confirm',Escape:'Back'})[e.key];if(k&&e.target.tagName!=='BUTTON'){e.preventDefault();sendKey(k)}});
if(local){
 $('#download').href=SITE+'Lumo-TV.apk';
 const c=location.hash.slice(1);history.replaceState(null,'','/');
 if(/^join=[a-f0-9-]{36}$/.test(c)){
  token=false;
  rpc('join',c.slice(5)).then(async()=>{token=true;await refresh();toast('Пульт подключён')}).catch(e=>show('Подключение', '<p id="joinError"></p>'+btn('retry','Проверить подключение'))||($('#joinError').textContent=e.message));
 }else refresh().catch(()=>{connect();if(/^\d{6}$/.test(c)){$('#code').value=c;actions.login().catch(e=>toast(e.message))}});
 setInterval(()=>{if(!document.hidden&&token&&!demo&&!pending)refresh().catch(()=>{})},7000);
 document.addEventListener('visibilitychange',()=>{if(!document.hidden&&token&&!demo){
  if(!dialog.open&&!pending&&!inflight&&!waiting.length&&!mirror&&!document.querySelector('input:not([type=range]):not([type=checkbox]):not([type=color]):not([type=hidden]):focus'))touched=false;
  refresh().catch(()=>{})
 }})
}else if('serviceWorker'in navigator&&location.protocol==='https:')navigator.serviceWorker.register('./sw.js').catch(()=>{});
render();
