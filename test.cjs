const {JSDOM}=require("jsdom"),fs=require('fs'),assert=require('node:assert/strict')
let guest=false,auth=false,paired=false,log=[],errors=[];
const read=n=>fs.readFileSync(''+n,'utf8');
const nap=()=>new Promise(r=>setTimeout(r,25));
async function start(url){
const d=new JSDOM(read('index.html'),{url,runScripts:'outside-only',pretendToBeVisual:true});
const w=d.window;w.scrollTo=()=>{};
if(url.startsWith('https'))Object.defineProperty(w.HTMLInputElement.prototype,'switch',{value:false});
else w.navigator.vibrate=ms=>{w.pulses=(w.pulses||[]).concat(ms)};w.addEventListener('error',e=>errors.push(e.message));
const p=w.HTMLDialogElement.prototype;p.showModal=function(){this.open=true};p.close=function(){this.open=false};
w.fetch=async (u,r)=>{
 assert.equal(u,'/api');assert.equal(r.headers['X-Lumo'],'1');let {action,value}=JSON.parse(r.body);log.push([action,value]);
 if(action==='login')auth=value==='123456';
 if(action==='join'&&value==='a'.repeat(36))guest=auth=true;
 if(action==='invite'&&auth)return {status:200,json:async()=>({bits:'1001',ticket:'a'.repeat(36)})};
 if(!auth)return {status:401,json:async()=>({error:'Введите код'})};
 if(action==='grant')paired=value==='4826';if(action==='forget')auth=false;
 return {status:200,json:async()=>({guest,mobile:700,level:70,scene:log.some(x=>x[0]==='scene')?'fire':'',strength:75,volume:14,total:10e9,free:2e9,os:'11',model:'TV',paired})};
};
w.eval(read('app.js'));await nap();
const el=q=>w.document.querySelector(q);
return {w,el,click:async q=>{assert.ok(el(q),q);el(q).click();await nap()}}
}
(async()=>{
 let {w,el,click}=await start('https://rakovvv1988-bit.github.io/lumo-tv/');
 await click('#link');el('#ip').value='example.com';await click('[data-do=open]');assert.ok(el('#feedback').textContent.includes('IPv4'))
 await click('[data-do=demo]');await click('[data-key=VolumeUp] .tickTarget');assert.ok(el('[data-key=VolumeUp] input').checked);assert.ok(!el('#palette .tickTarget'));assert.equal(el('#vol').textContent,'19');await click('[data-do=touch]');assert.ok(!el('#touch').hidden);assert.equal(log.length,0);w.close();
 ({w,el,click}=await start('http://192.168.1.15:8787/#123456'));assert.ok(el('#link.live'));assert.equal(w.location.hash,'');
 await click('[data-do=pair]');el('#pin').value='4826';await click('[data-do=grant]');assert.ok(paired);
 for(const q of ['[data-key=VolumeUp]','[data-key=Confirm]','[data-tab=light]','[data-light=GAME]','[data-tab=cast]'])await click(q);
 el('#url').value='http://bad';await click('[data-do=send]');assert.ok(!log.some(x=>x[0]==='video'));
 el('#url').value='https://example.org/a.mp4';await click('[data-do=send]');await click('[data-tab=system]');assert.ok(!el('[data-do=apps]'));assert.ok(!el('#storage').hidden);await click('[data-tab=light]');assert.equal(el('#actual').textContent,'70%');const delay=ms=>new Promise(r=>setTimeout(r,ms));
 const slide=(id,v)=>{el(id).value=v;el(id).dispatchEvent(new w.Event('input'))};
 for(let i=1;i<=86;i++)slide('#level',i);await delay(220);
 assert.equal(log.filter(x=>x[0]==='dim').at(-1)[1],'86');
 const pad=el('#palette');pad.getBoundingClientRect=()=>({left:0,top:0,width:300,height:100});pad.setPointerCapture=()=>{};
 const point=x=>({pointerId:1,clientX:x,clientY:0});
 pad.onpointerdown(point(0));assert.equal(el("#paint").value,"#ff0000");pad.onpointermove(point(100));assert.equal(el("#paint").value,"#00ff00");for(let i=1;i<200;i++)pad.onpointermove(point(i));pad.onpointerup(point(200));slide('#intensity',42);await delay(250);
 const colors=log.filter(x=>x[0]==='color');assert.ok(colors.length<=3);assert.equal(colors.at(-1)[1],'#0000ff:42');
 await click('[data-scene=fire]');const packet=log.find(x=>x[0]==='scene')[1];assert.ok(packet.startsWith('fire:75:'));assert.equal(Buffer.from(packet.split(':')[2],'base64').length,17280);assert.ok(packet.length<65000);
 assert.equal(el('#fireTuning').hidden,false);
 for(let i=1;i<=3;i+=.25)slide('#fireSpeed',i);
 slide('#fireDepth',100);await delay(450);
 const loops=log.filter(x=>x[0]==='scene');assert.equal(loops.length,2);
 assert.equal(Buffer.from(loops.at(-1)[1].split(':')[2],'base64').length,11520);
 assert.equal(w.localStorage.getItem('lumo.fireSpeed'),'3');
 slide('#fireSpeed',1);slide('#fireDepth',0);await delay(450);
 const flat=Buffer.from(log.filter(x=>x[0]==='scene').at(-1)[1].split(':')[2],'base64');
 assert.equal(flat.length,34560);assert.ok(flat.subarray(96).equals(flat.subarray(0,-96)));
 for(let i=1;i<90;i++)slide('#strength',i);await delay(250);assert.equal(log.filter(x=>x[0]==='strength').at(-1)[1],'89');await click('[data-tab=remote]');await click('[data-do=voice]');assert.equal(w.document.activeElement.id,'text');w.close();
 ({w,el,click}=await start('http://192.168.1.15:8787/'));assert.ok(el('#link.live'));assert.ok(!el('dialog').open);
 await click('[data-tab=system]');await click('[data-do=invite]');assert.ok(el('#shareQR path'));el('dialog').close();el('dialog').dispatchEvent(new w.Event('close'));await nap();assert.ok(log.find(x=>x[0]==='cancel'));
 w.confirm=()=>true;await click('[data-do=revoke]');assert.ok(log.find(x=>x[0]==='revoke'));
 assert.equal(log.filter(x=>x[0]==='login').length,1);await click('#link');await click('[data-do=forget]');w.close();
 ({w,el,click}=await start('http://192.168.1.15:8787/'));assert.ok(el('#code'));w.close();
 ({w,el,click}=await start('http://192.168.1.15:8787/#join='+'a'.repeat(36)));assert.ok(el('#link.live'));assert.equal(w.location.hash,'');assert.ok(el('#sharing').hidden);w.close();
 ({w,el,click}=await start('http://192.168.1.15:8787/'));await click('[data-key=VolumeUp]');assert.equal(w.pulses.join(), '7');await click('#intensity');await click('#strength');await click('#level');await click('#haptic');assert.equal(w.localStorage.getItem('lumo.ticks'),'off');await click('[data-key=VolumeDown]');assert.equal(w.pulses.length,1);w.close();
 assert.deepEqual(errors,[]);console.log('PASS',log.map(x=>x[0]).join(' '));
})().catch(e=>{console.error(e);process.exit(1)})
