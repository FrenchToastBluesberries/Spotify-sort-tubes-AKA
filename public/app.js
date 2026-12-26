"use strict";
const $ = id => document.getElementById(id);
const algorithms = {
  "quick-rec": {name:"Quick Sort", version:"Rekursif", color:"#087e69", css:"qrec", dash:[]},
  "selection-iter": {name:"Selection Sort", version:"Iteratif", color:"#956ee3", css:"siter", dash:[5,3]}
};
const format = n => new Intl.NumberFormat("id-ID").format(n);
const ms = ns => (ns/1e6).toLocaleString("id-ID",{minimumFractionDigits:4,maximumFractionDigits:6});
const selected = () => [...document.querySelectorAll("[name=algo]:checked")].map(el=>el.value);
const selectedScenario = () => document.querySelector("[name=scenario]:checked")?.value||"average";
const scenarioLabels = {best:"Best Case",worst:"Worst Case",average:"Average Case"};
const scenarioHints = {
  best:"Quick Sort: pivot dipilih sedekat mungkin dengan median pada tiap partisi (durasi duplikat bisa mengurangi keseimbangan). Selection Sort: input menaik, tanpa pertukaran.",
  worst:"Quick Sort: input menaik membuat pivot terakhir selalu maksimum dan menghasilkan n(n−1)/2 perbandingan. Selection Sort: input menurun sebagai skenario uji; jumlah perbandingannya selalu sama.",
  average:"Input acak yang sama untuk kedua algoritma; satu sampel per ukuran dan seed. Ini pengujian kasus acak, bukan rata-rata dari seluruh kemungkinan input."
};
const maxSize = ids => ids.some(id=>id.startsWith("selection"))||selectedScenario()!=="average"?20000:250000;
let meta = null, data = null, view = "before", busy = false;
let previewId = null;
let timeLog=true, compLog=true;
const labels = id => algorithms[id].name+" "+algorithms[id].version;
const cell = (row,value,cls="") => { const td=document.createElement("td");td.textContent=value;if(cls)td.className=cls;row.append(td);return td; };
function element(tag, cls, text) { const e=document.createElement(tag);if(cls)e.className=cls;if(text!==undefined)e.textContent=text;return e; }
const DEFAULT_SIZES = "100, 500, 1000, 5000, 10000";
const MAX_UPLOAD_BYTES = 30 * 1024 * 1024;
function updateUploadButtons() {
  $("uploadCsv").disabled = busy || !meta || !$("csvFile").files.length;
  $("resetDataset").disabled = busy || !meta?.uploaded;
}
function updateLimit() {
  const scenario=selectedScenario();
  const hasSelection=selected().some(id=>id.startsWith("selection"));
  $("scenarioHint").textContent=scenarioHints[scenario];
  $("limitHint").textContent=scenario!=="average"?"Batas n = 20.000 untuk best/worst case (menghindari eksperimen kuadratik yang terlalu lama).":hasSelection?"Batas n = 20.000 jika Selection Sort dipilih.":"Batas n = 250.000 untuk Quick Sort; bootstrap jika n > "+format(meta?.rows ?? 114000)+".";
}
for(const el of document.querySelectorAll("[name=algo], [name=scenario]")) el.addEventListener("change",updateLimit);
function setBusy(on, operation="benchmark") {
  busy=on;$("run").disabled=on||!meta;$("progress").hidden=!on;
  $("run").textContent=on?(operation==="benchmark"?"Sedang mengukur...":"Mohon tunggu..."):"▶  Jalankan eksperimen";
  $("progressText").textContent=operation==="upload"?"Membaca CSV di Java...":operation==="reset"?"Mengaktifkan dataset bawaan...":"Menjalankan benchmark di Java. Mohon tunggu...";
  $("export").disabled=on||!data;
  for(const el of $("benchmarkForm").querySelectorAll("input,select"))el.disabled=on;
  updateUploadButtons();
}
function showError(message){$("error").textContent=message;$("error").hidden=false;}
function parseConfig(){
  const ids=selected();
  if(!ids.length)throw new Error("Pilih setidaknya satu implementasi algoritma.");
  const raw=$("sizes").value.split(",").map(t=>t.trim());
  const max=maxSize(ids);
  if(raw.length>8||raw.some(x=>!/^\d+$/.test(x)))throw new Error("Masukkan 1–8 ukuran data berupa bilangan bulat, dipisahkan koma.");
  const sizes=raw.map(Number);
  if(sizes.some(n=>n<1||n>max)||new Set(sizes).size!==sizes.length)throw new Error("Ukuran data harus unik dan antara 1–"+format(max)+".");
  const seed=$("seed").value;
  if(!/^-?\d+$/.test(seed)||!Number.isSafeInteger(Number(seed)))throw new Error("Masukkan random seed bilangan bulat yang valid.");
  const params = new URLSearchParams({sizes:sizes.join(","),algorithms:ids.join(","),scenario:selectedScenario(),seed,repeats:$("repeat").value});
  if (meta?.revision !== undefined) params.set("revision",meta.revision);
  return params;
}
async function run(){
  if(busy||!meta)return;
  $("error").hidden=true;
  let config;
  try{config=parseConfig();}catch(err){showError(err.message);return;}
  setBusy(true);
  try {
    const response=await fetch("/api/benchmark?"+config,{cache:"no-store"});
    const payload=await response.json();
    if(!response.ok)throw new Error(payload.error||"Gagal menjalankan benchmark.");
    data=payload;view="before";
    updatePreviewOptions();renderResults();renderTracks();
  } catch(err){showError(err.message||"Tidak dapat menghubungi backend Java.");} finally {setBusy(false);}
}
$("benchmarkForm").addEventListener("submit",e=>{e.preventDefault();run();});
function applyMeta(payload, chooseSize=false) {
  meta=payload;
  $("metaRows").textContent=format(meta.rows);
  $("metaGenres").textContent=format(meta.genres);
  $("server-status").textContent="Backend terhubung";
  $("java-label").textContent="Java "+meta.java;
  $("datasetSource").textContent=meta.sourceName;
  $("datasetSource").title=meta.sourceName;
  $("uploadStatus").textContent=(meta.uploaded?"CSV aktif · ":"Dataset bawaan · ")+meta.sourceName+" · "+format(meta.rows)+" record";
  if(chooseSize) {
    const max=maxSize(selected());
    $("sizes").value=meta.uploaded?String(Math.min(meta.rows,max)):DEFAULT_SIZES;
  }
  updateLimit();
  updateUploadButtons();
  renderTracks();
}
function clearResults() {
  data=null;
  view="before";
  updatePreviewOptions();
  $("afterBtn").disabled=true;
  $("export").disabled=true;
  $("result-sub").textContent="Jalankan eksperimen dengan dataset aktif untuk melihat hasil.";
  for(const id of ["fastest","least","valid"]) $(id).textContent="—";
  $("fastest-detail").textContent="Median running time";
  $("least-detail").textContent="Jumlah key comparisons";
  $("valid-detail").textContent="Urutan durasi ascending & data utuh";
  $("legend").replaceChildren();
  $("timeEmpty").hidden=false;
  $("compEmpty").hidden=false;
  const row=document.createElement("tr"), td=cell(row,"Jalankan eksperimen untuk melihat data.","empty-cell");
  td.colSpan=7;
  $("resultBody").replaceChildren(row);
}
function uploadError(message) {
  $("uploadError").textContent=message;
  $("uploadError").hidden=false;
}
$("csvFile").addEventListener("change",()=>{
  $("uploadError").hidden=true;
  updateUploadButtons();
});
$("uploadCsv").addEventListener("click",async()=>{
  if(busy||!meta)return;
  const file=$("csvFile").files[0];
  if(!file)return;
  $("uploadError").hidden=true;
  $("error").hidden=true;
  if(!/\.csv$/i.test(file.name))return uploadError("Pilih file berformat .csv.");
  if(file.size>MAX_UPLOAD_BYTES)return uploadError("Ukuran file maksimal 30 MB.");
  setBusy(true,"upload");
  try{
    const response=await fetch("/api/dataset/upload?"+new URLSearchParams({name:file.name}),{
      method:"POST",headers:{"Content-Type":"text/csv"},body:file
    });
    const payload=await response.json();
    if(!response.ok)throw new Error(payload.error||"CSV tidak dapat dibaca.");
    clearResults();
    applyMeta(payload,true);
    $("csvFile").value="";
  }catch(err){uploadError(err.message||"Upload CSV gagal.");}
  finally{setBusy(false);}
});
$("resetDataset").addEventListener("click",async()=>{
  if(busy)return;
  $("uploadError").hidden=true;
  $("error").hidden=true;
  setBusy(true,"reset");
  try{
    const response=await fetch("/api/dataset/reset",{method:"POST",headers:{"Content-Type":"application/json"},body:"{}"});
    const payload=await response.json();
    if(!response.ok)throw new Error(payload.error||"Tidak dapat mengaktifkan dataset bawaan.");
    clearResults();
    applyMeta(payload,true);
    $("csvFile").value="";
  }catch(err){uploadError(err.message||"Gagal mengaktifkan dataset bawaan.");}
  finally{setBusy(false);}
});
async function init(){
  try{
    const res=await fetch("/api/meta",{cache:"no-store"});
    if(!res.ok)throw new Error("Backend belum siap.");
    const payload=await res.json();
    // Saat membuka halaman, hanya muat metadata dan pratinjau.
    // Benchmark baru berjalan setelah pengguna mengirim form eksperimen.
    applyMeta(payload,payload.uploaded);
    $("run").disabled=false;
  }catch(err){$("server-status").textContent="Backend offline";showError("Backend Java belum terhubung. Jalankan server dari folder proyek lalu muat ulang halaman.");}
}
function renderResults(){
  const exps=data.experiments, last=exps[exps.length-1];
  const ids=last.results.map(r=>r.id);
  let fastest=last.results[0], least=last.results[0];
  for(const r of last.results){if(r.medianNs<fastest.medianNs)fastest=r;if(r.comparisons<least.comparisons)least=r;}
  const leastIds=last.results.filter(r=>r.comparisons===least.comparisons);
  $("fastest").textContent=labels(fastest.id);
  $("fastest-detail").textContent=ms(fastest.medianNs)+" ms · n = "+format(last.size);
  $("least").textContent=leastIds.length===1?labels(least.id):leastIds.map(r=>labels(r.id)).join(" & ")+" (seri)";
  $("least-detail").textContent=format(least.comparisons)+" perbandingan · n = "+format(last.size);
  const count=exps.reduce((sum,e)=>sum+e.results.length,0);
  const allSorted=exps.every(e=>e.results.every(r=>r.sorted));
  $("valid").textContent=allSorted?"Semua valid":"Perlu diperiksa";
  $("valid-detail").textContent=count+" hasil × "+data.repeats+" pengulangan diverifikasi";
  $("result-sub").textContent=(data.sourceName||meta?.sourceName||"dataset.csv")+" · "+(data.scenarioLabel||scenarioLabels[data.scenario]||"Average Case")+" · "+exps.length+" ukuran data · "+ids.length+" implementasi · "+data.repeats+" pengulangan · seed "+data.seed;
  $("legend").replaceChildren();
  for(const id of ids) {
    const content=element("span","");content.append(element("i","algo-dot "+algorithms[id].css),document.createTextNode(labels(id)));$("legend").append(content);
  }
  const body=$("resultBody");body.replaceChildren();
  for(const exp of exps)for(const r of exp.results){
    const row=document.createElement("tr"), a=algorithms[r.id];
    const n=cell(row,format(exp.size),"num");if(exp.sampling==="bootstrap")n.title="Bootstrap";
    const algoTd=cell(row,""), algo=element("span","algo-cell");
    algo.append(element("i","algo-dot "+a.css),document.createTextNode(a.name));algoTd.append(algo);
    cell(row,a.version);
    const scenarioCell=cell(row,data.scenarioLabel||"Average Case");
    scenarioCell.append(element("span","case-input",r.inputOrder||"Data acak (seed)"));
    const timing=cell(row,ms(r.medianNs),"num");
    timing.title="Waktu tiap percobaan (ms): "+r.timesNs.map(ms).join(" | ");
    cell(row,format(r.comparisons),"num");
    const status=cell(row,"");status.append(element("span",r.sorted?"badge":"",r.sorted?"Terurut":"Tidak terurut"));body.append(row);
  }
  $("export").disabled=false;
  $("afterBtn").disabled=false;
  $("timeEmpty").hidden=true;$("compEmpty").hidden=true;
  drawCharts();
}
function updatePreviewOptions() {
  const options=$("previewAlgorithm");
  options.replaceChildren();
  previewId=null;
  if (data?.previews?.length) {
    for(const p of data.previews) {
      const opt=element("option","",labels(p.id));
      opt.value=p.id;options.append(opt);
    }
    previewId=data.previews[0].id;
    options.value=previewId;
  }
  options.hidden=!data?.previews?.length;
}
$("previewAlgorithm").addEventListener("change",()=>{
  previewId=$("previewAlgorithm").value;
  renderTracks();
});
function renderTracks(){
  const preview=data?.previews?.find(p=>p.id===previewId);
  const rows=data?(preview?.[view]||data[view]):meta?.preview||[];
  $("beforeBtn").classList.toggle("active",view==="before");$("afterBtn").classList.toggle("active",view==="after");
  $("beforeBtn").setAttribute("aria-pressed",String(view==="before"));$("afterBtn").setAttribute("aria-pressed",String(view==="after"));
  $("previewLabel").textContent=data?(view==="before"?"Sebelum diurutkan":"Sesudah diurutkan (ascending)")+" · "+(data.scenarioLabel||"Average Case")+(preview?" · "+preview.inputOrder:"")+" · "+rows.length+" dari "+format(data.previewSize)+" record uji":rows.length+" contoh dari dataset aktif.";
  const body=$("trackBody");body.replaceChildren();
  rows.forEach((r,i)=>{
    const row=document.createElement("tr");cell(row,i+1,"num");
    const title=cell(row,"");
    const name=element("div","track-name",r.title||"(Judul kosong)");name.title=r.title;
    const artist=element("div","track-artist",r.artist||"(Artis kosong)");artist.title=r.artist;
    title.append(name,artist);cell(row,r.genre);
    const seconds=Math.floor(r.durationMs/1000);
    cell(row,Math.floor(seconds/60)+":"+String(seconds%60).padStart(2,"0"),"num");
    cell(row,format(r.durationMs),"num");body.append(row);
  });
}
$("beforeBtn").addEventListener("click",()=>{view="before";renderTracks();});
$("afterBtn").addEventListener("click",()=>{if(data){view="after";renderTracks();}});
$("export").addEventListener("click",()=>{
  if(!data)return;
  const csv=["dataset,n,sampling,algorithm,version,scenario,input_order,seed,repeats,median_ns,median_ms,comparisons,sorted,times_ns"];
  let sourceName=String(data.sourceName||"dataset.csv");
  // Cegah spreadsheet menafsirkan nama file sebagai formula.
  if (/^[=+@\-\t\r\n]/.test(sourceName)) sourceName="'"+sourceName;
  sourceName='"'+sourceName.replace(/"/g,'""')+'"';
  for(const exp of data.experiments)for(const r of exp.results){
    const a=algorithms[r.id];csv.push([sourceName,exp.size,exp.sampling,a.name,a.version,data.scenarioLabel||"Average Case",r.inputOrder||"Data acak (seed)",data.seed,data.repeats,r.medianNs,(r.medianNs/1e6).toFixed(6),r.comparisons,r.sorted,'"'+r.timesNs.join(";")+'"'].join(","));
  }
  const url=URL.createObjectURL(new Blob([csv.join("\r\n")],{type:"text/csv;charset=utf-8"}));
  const link=document.createElement("a");link.href=url;link.download="hasil-benchmark-"+(data.scenario||"average")+"-case.csv";link.click();setTimeout(()=>URL.revokeObjectURL(url),1000);
});
function drawCharts(){if(data){drawChart($("timeChart"),"medianNs",timeLog);drawChart($("compChart"),"comparisons",compLog);}}
function drawChart(canvas,key,log){
  const rect=canvas.getBoundingClientRect(),dpr=window.devicePixelRatio||1;
  if(!rect.width||!rect.height)return;
  const w=rect.width,h=rect.height;canvas.width=Math.round(w*dpr);canvas.height=Math.round(h*dpr);
  const ctx=canvas.getContext("2d");ctx.scale(dpr,dpr);
  const exps=data.experiments, ids=exps[0].results.map(r=>r.id);
  const val=r=>key==="medianNs"?r[key]/1e6:r[key];
  const values=exps.flatMap(e=>e.results.map(val));
  const max=Math.max(...values), minPos=Math.min(...values.filter(v=>v>0));
  const hasZero=values.some(v=>v===0);
  const tiny=key==="medianNs"?.000001:1;
  // For logarithmic charts zero has its own floor tick; all positive points stay logarithmic.
  const logFloor=Number.isFinite(minPos)?Math.floor(Math.log10(Math.max(tiny,minPos)))-(hasZero?1:0):0;
  let lower=log?logFloor:0;
  let upper=log?Math.max(lower+1,Math.ceil(Math.log10(Math.max(tiny,max)))):niceCeil(max||1);
  const left=w<370?46:58, right=15, top=14, bottom=35;
  const plotW=w-left-right,plotH=h-top-bottom;
  const x=i=>left+(exps.length===1?plotW/2:i/(exps.length-1)*plotW);
  const transform=v=>log?(v===0?lower:Math.log10(v)):v;
  const y=v=>top+(upper-transform(v))/(upper-lower)*plotH;
  ctx.font="10px system-ui";ctx.textAlign="right";ctx.textBaseline="middle";
  const ticks=log?Array.from({length:Math.min(7,upper-lower+1)},(_,i)=>lower+i*(upper-lower)/Math.min(6,upper-lower)):Array.from({length:5},(_,i)=>upper*i/4);
  for(const tick of ticks){
    const yy=top+(upper-tick)/(upper-lower)*plotH;
    ctx.strokeStyle="#e6ecf3";ctx.lineWidth=1;ctx.beginPath();ctx.moveTo(left,yy);ctx.lineTo(w-right,yy);ctx.stroke();
    const n=log?Math.pow(10,tick):tick;
    ctx.fillStyle="#78889d";ctx.fillText(log&&hasZero&&tick===lower?"0":tickFormat(n),left-7,yy);
  }
  ctx.textBaseline="top";ctx.textAlign="center";ctx.fillStyle="#78889d";
  exps.forEach((e,i)=>{
    if(exps.length>5&&w<420&&i%2===1&&i!==exps.length-1)return;
    ctx.fillText(tickFormat(e.size),x(i),h-bottom+9);
  });
  for(const id of ids){
    const a=algorithms[id];ctx.strokeStyle=a.color;ctx.fillStyle=a.color;ctx.lineWidth=2;ctx.setLineDash(a.dash);ctx.beginPath();
    exps.forEach((e,i)=>{const row=e.results.find(r=>r.id===id),xx=x(i),yy=y(val(row));if(i===0)ctx.moveTo(xx,yy);else ctx.lineTo(xx,yy);});
    ctx.stroke();ctx.setLineDash([]);
    exps.forEach((e,i)=>{const row=e.results.find(r=>r.id===id),xx=x(i),yy=y(val(row));ctx.beginPath();ctx.arc(xx,yy,3.5,0,Math.PI*2);ctx.fill();ctx.strokeStyle="#fff";ctx.lineWidth=1;ctx.stroke();});
  }
  canvas.onpointermove=e=>{
    const p=e.clientX-canvas.getBoundingClientRect().left;
    let best=0;for(let i=1;i<exps.length;i++)if(Math.abs(p-x(i))<Math.abs(p-x(best)))best=i;
    const sample=exps[best];
    canvas.title="n = "+format(sample.size)+"\n"+sample.results.map(r=>labels(r.id)+": "+(key==="medianNs"?ms(r.medianNs)+" ms":format(r.comparisons))).join("\n");
  };
}
function niceCeil(x){const pow=10**Math.floor(Math.log10(x)),scaled=x/pow;return (scaled<=1?1:scaled<=2?2:scaled<=5?5:10)*pow;}
function tickFormat(n){
  if(n>=1e9)return (n/1e9).toLocaleString("id-ID",{maximumFractionDigits:1})+" Mlr";
  if(n>=1e6)return (n/1e6).toLocaleString("id-ID",{maximumFractionDigits:1})+" jt";
  if(n>=1000)return (n/1000).toLocaleString("id-ID",{maximumFractionDigits:1})+" rb";
  return n.toLocaleString("id-ID",{maximumSignificantDigits:3,maximumFractionDigits:8});
}
$("timeScale").addEventListener("click",()=>{timeLog=!timeLog;$("timeScale").textContent=timeLog?"Log":"Linear";$("timeScale").classList.toggle("active",timeLog);$("timeScale").setAttribute("aria-pressed",String(timeLog));drawCharts();});
$("compScale").addEventListener("click",()=>{compLog=!compLog;$("compScale").textContent=compLog?"Log":"Linear";$("compScale").classList.toggle("active",compLog);$("compScale").setAttribute("aria-pressed",String(compLog));drawCharts();});
new ResizeObserver(drawCharts).observe($("timeChart").parentElement);
new ResizeObserver(drawCharts).observe($("compChart").parentElement);
for(const a of document.querySelectorAll(".nav a"))a.addEventListener("click",()=>{document.querySelectorAll(".nav a").forEach(n=>n.classList.toggle("active",n===a));});
const observer=new IntersectionObserver(entries=>{for(const entry of entries)if(entry.isIntersecting){document.querySelectorAll(".nav a").forEach(a=>a.classList.toggle("active",a.hash==="#"+entry.target.id));}},{rootMargin:"-15% 0px -65% 0px"});
document.querySelectorAll("main section").forEach(section=>observer.observe(section));
init();
