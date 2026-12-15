const START_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";
const glyph = {K:"♔",Q:"♕",R:"♖",B:"♗",N:"♘",P:"♙",k:"♚",q:"♛",r:"♜",b:"♝",n:"♞",p:"♟"};
const $ = id => document.getElementById(id);
let engine = null, ready = false, searching = false, latest = {}, selected = null;
function parseFen(fen) {
  const fields = fen.trim().split(/\s+/), rows = fields[0]?.split("/");
  if (rows?.length !== 8 || fields.length < 4) throw new Error("FEN tidak valid: format posisi tidak lengkap.");
  const squares = [];
  for (const row of rows) {
    let count = 0;
    for (const char of row) {
      if (/^[1-8]$/.test(char)) { count += Number(char); for(let i=0;i<Number(char);i++) squares.push(""); }
      else if (glyph[char]) { count++; squares.push(char); }
      else throw new Error("FEN berisi karakter bidak yang tidak dikenal.");
    }
    if (count !== 8) throw new Error("Setiap baris FEN harus berisi tepat 8 petak.");
  }
  if (!["w","b"].includes(fields[1])) throw new Error("Giliran FEN harus w atau b.");
  return {squares,fields};
}
function renderBoard() {
  let parsed;
  try { parsed = parseFen($("fen").value); } catch { return; }
  $("board").innerHTML = "";
  parsed.squares.forEach((piece,index) => {
    const row = Math.floor(index/8), col = index%8, square = document.createElement("div");
    square.className = "square " + ((row+col)%2 ? "dark":"light") + (selected===index?" selected":"");
    square.textContent = glyph[piece] || "";
    square.setAttribute("aria-label",String.fromCharCode(97+col)+(8-row));
    square.addEventListener("click",()=>{selected=index;renderBoard();});
    $("board").append(square);
  });
  $("turn-label").textContent = parsed.fields[1] === "w" ? "PUTIH JALAN":"HITAM JALAN";
  $("board-hint").textContent = "Papan visual · posisi dari FEN";
}
function message(text){$("message").textContent=text;}
function setReady(value){ready=value;$("engine-dot").classList.toggle("ready",value);$("connection").textContent=value?"Engine siap · lokal":"Engine belum siap";$("analyze").disabled=!value;}
function initEngine(){
  if (!("Worker" in window)) {message("Browser ini tidak mendukung Web Worker.");return;}
  try {
    engine = new Worker("./engine/stockfish-19-lite-single.js");
    engine.onmessage = event => {
      const line = typeof event.data === "string" ? event.data : "";
      if (line === "uciok") engine.postMessage("isready");
      if (line === "readyok") {setReady(true);message("Stockfish 19 siap. Analisis berjalan di perangkat ini.");}
      if (line.startsWith("info ")) parseInfo(line);
      if (line.startsWith("bestmove ")) {
        searching=false;$("stop").disabled=true;$("analyze").disabled=!ready;
        const move=line.split(/\s+/)[1];
        $("bestmove").textContent=move && move!=="(none)"?move:"Tidak ada langkah legal";
        message("Analisis selesai.");
      }
    };
    engine.onerror = () => {setReady(false);message("File engine WASM belum tersedia. Jalankan workflow Web Engine di GitHub Actions.");};
    engine.postMessage("uci");
  } catch { message("Gagal memulai engine browser."); }
}
function parseInfo(line){
  const depth=+(line.match(/\bdepth (\d+)/)||[])[1]||0;
  const multipv=+(line.match(/\bmultipv (\d+)/)||[])[1]||1;
  const score=line.match(/\bscore (cp|mate) (-?\d+)/);
  const time=+(line.match(/\btime (\d+)/)||[])[1]||0;
  const pv=(line.match(/\bpv (.+)$/)||[])[1]||"";
  if(!pv)return;
  latest[multipv]={depth,score:score?score[1]==="mate"?"M"+score[2]:(Number(score[2])/100).toFixed(2):"—",time,pv};
  if(multipv===1){
    $("eval").textContent=latest[1].score;$("depth-out").textContent=depth;$("time").textContent=time+" ms";
  }
  $("lines").innerHTML=Object.entries(latest).sort((a,b)=>Number(a[0])-Number(b[0])).map(([n,item])=>'<div class="line"><span>#'+n+' · '+item.score+'</span><span>'+item.pv.split(" ").slice(0,7).join(" ")+'</span></div>').join("");
}
$("analyze").addEventListener("click",()=>{
  if(!ready||!engine)return;
  try{parseFen($("fen").value);}catch(error){message(error.message);return;}
  latest={};$("lines").innerHTML="";$("bestmove").textContent="Analyzing…";$("eval").textContent="—";searching=true;
  $("analyze").disabled=true;$("stop").disabled=false;message("Stockfish sedang menganalisis posisi latihan/review…");
  engine.postMessage("setoption name Threads value 1");
  engine.postMessage("setoption name Hash value 32");
  engine.postMessage("setoption name MultiPV value "+$("multipv").value);
  engine.postMessage("position fen "+$("fen").value.trim());
  engine.postMessage("go depth "+$("depth").value);
});
$("stop").addEventListener("click",()=>{if(searching&&engine)engine.postMessage("stop");});
$("reset-board").addEventListener("click",()=>{$("fen").value=START_FEN;selected=null;renderBoard();});
$("fen").addEventListener("input",renderBoard);
renderBoard();
if("serviceWorker" in navigator) window.addEventListener("load",()=>navigator.serviceWorker.register("./sw.js").catch(()=>{}));
initEngine();