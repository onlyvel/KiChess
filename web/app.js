import { Chess } from "./vendor/chess.js";
const $ = id => document.getElementById(id);
const START_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";
const glyph = {wk:"♔",wq:"♕",wr:"♖",wb:"♗",wn:"♘",wp:"♙",bk:"♚",bq:"♛",br:"♜",bb:"♝",bn:"♞",bp:"♟"};
let game = new Chess(), engine = null, ready = false, searching = false, latest = {}, selected = null, flipped = false, legalTargets = [];
function message(text){$("message").textContent=text;}
function setReady(value){ready=value;$("engine-dot").classList.toggle("ready",value);$("connection").textContent=value?"Engine siap · lokal":"Engine belum siap";$("analyze").disabled=!value;}
function renderBoard(){
  const board=$("board"); board.innerHTML="";
  const grid=game.board(), files=flipped?["h","g","f","e","d","c","b","a"]:["a","b","c","d","e","f","g","h"];
  const ranks=flipped?[1,2,3,4,5,6,7,8]:[8,7,6,5,4,3,2,1];
  const last=game.history({verbose:true}).at(-1);
  for(const rank of ranks) for(const file of files){
    const squareName=file+rank, row=8-rank,col=file.charCodeAt(0)-97,piece=grid[row][col];
    const cell=document.createElement("div");
    cell.className="square "+((row+col)%2?"dark":"light");
    if(selected===squareName)cell.classList.add("selected");
    if(legalTargets.includes(squareName))cell.classList.add("legal");
    if(piece)cell.classList.add("has-piece");
    if(last&&(last.from===squareName||last.to===squareName))cell.classList.add("last");
    if(piece)cell.textContent=glyph[piece.color+piece.type];
    cell.dataset.square=squareName;cell.setAttribute("aria-label",squareName);
    cell.addEventListener("click",()=>tapSquare(squareName));
    cell.addEventListener("dragover",e=>e.preventDefault());
    cell.addEventListener("drop",e=>{e.preventDefault();const from=e.dataTransfer.getData("text/plain");if(from)makeMove(from,squareName);});
    if(piece){cell.draggable=true;cell.addEventListener("dragstart",e=>{e.dataTransfer.setData("text/plain",squareName);selected=squareName;legalTargets=game.moves({square:squareName,verbose:true}).map(m=>m.to);});}
    board.append(cell);
  }
  $("turn-label").textContent=game.turn()==="w"?"PUTIH JALAN":"HITAM JALAN";
  $("fen").value=game.fen();
  renderMoves();
}
function renderMoves(){
  const moves=game.history();
  if(!moves.length){$("move-list").innerHTML='<span class="muted">Belum ada langkah.</span>';return;}
  let out="";
  for(let i=0;i<moves.length;i+=2){out+='<span class="move-pair"><span class="move-no">'+(i/2+1)+'.</span><span>'+(moves[i]||"")+'</span><span>'+(moves[i+1]||"")+'</span></span>';}
  $("move-list").innerHTML=out;
}
function tapSquare(square){
  const piece=game.get(square);
  if(selected&&legalTargets.includes(square)){makeMove(selected,square);return;}
  if(piece&&piece.color===game.turn()){selected=square;legalTargets=game.moves({square,verbose:true}).map(m=>m.to);}
  else{selected=null;legalTargets=[];}
  renderBoard();
}
function makeMove(from,to){
  try{
    const target=game.get(to),moving=game.get(from);
    const promotion=moving?.type==="p"&&((moving.color==="w"&&to.endsWith("8"))||(moving.color==="b"&&to.endsWith("1")))?(window.prompt("Promosi bidak: q, r, b, n","q")||"q").toLowerCase():"q";
    game.move({from,to,promotion});selected=null;legalTargets=[];renderBoard();message(target?"Bidak berhasil ditukar.":"Langkah tercatat untuk review.");
  }catch{selected=null;legalTargets=[];renderBoard();}
}
function loadFen(){
  try{game.load($("fen").value.trim());selected=null;legalTargets=[];renderBoard();message("Posisi FEN berhasil dimuat.");}
  catch{message("FEN tidak valid atau posisi tidak sah.");}
}
function initEngine(){
  if(!("Worker" in window)){message("Browser ini tidak mendukung Web Worker.");return;}
  try{
    engine=new Worker("./engine/stockfish-19-lite-single.js");
    engine.onmessage=event=>{
      const line=typeof event.data==="string"?event.data:"";
      if(line==="uciok")engine.postMessage("isready");
      if(line==="readyok"){setReady(true);message("Stockfish 19 siap. Engine berjalan lokal.");}
      if(line.startsWith("info "))parseInfo(line);
      if(line.startsWith("bestmove ")){
        searching=false;$("stop").disabled=true;$("analyze").disabled=!ready;
        const move=line.split(/\s+/)[1];$("bestmove").textContent=move&&move!=="(none)"?move:"Tidak ada langkah legal";message("Analisis selesai.");
      }
    };
    engine.onerror=()=>{setReady(false);message("Engine gagal dimuat. Pastikan file WASM dan worker tersedia.");};
    engine.postMessage("uci");
  }catch{message("Gagal memulai engine browser.");}
}
function parseInfo(line){
  const depth=+(line.match(/\bdepth (\d+)/)||[])[1]||0,multipv=+(line.match(/\bmultipv (\d+)/)||[])[1]||1;
  const score=line.match(/\bscore (cp|mate) (-?\d+)/),time=+(line.match(/\btime (\d+)/)||[])[1]||0,pv=(line.match(/\bpv (.+)$/)||[])[1]||"";
  if(!pv)return;
  latest[multipv]={depth,score:score?(score[1]==="mate"?"M"+score[2]:(Number(score[2])/100).toFixed(2)):"—",time,pv};
  if(multipv===1){$("eval").textContent=latest[1].score;$("depth-out").textContent=depth;$("time").textContent=time+" ms";}
  $("lines").innerHTML=Object.entries(latest).sort((a,b)=>Number(a[0])-Number(b[0])).map(([n,v])=>'<div class="line"><span>#'+n+' · '+v.score+'</span><span>'+v.pv.split(" ").slice(0,8).join(" ")+'</span></div>').join("");
}
$("analyze").addEventListener("click",()=>{
  if(!ready||!engine)return;
  latest={};$("lines").innerHTML="";$("bestmove").textContent="Analyzing…";$("eval").textContent="—";searching=true;
  $("analyze").disabled=true;$("stop").disabled=false;message("Menganalisis posisi untuk latihan/review…");
  engine.postMessage("setoption name Hash value 32");engine.postMessage("setoption name MultiPV value "+$("multipv").value);
  engine.postMessage("position fen "+game.fen());engine.postMessage("go depth "+$("depth").value);
});
$("stop").addEventListener("click",()=>{if(searching&&engine)engine.postMessage("stop");});
$("undo").addEventListener("click",()=>{if(game.undo()){selected=null;legalTargets=[];renderBoard();message("Langkah terakhir dibatalkan.");}});
$("reset-board").addEventListener("click",()=>{game.reset();selected=null;legalTargets=[];renderBoard();message("Papan direset.");});
$("flip").addEventListener("click",()=>{flipped=!flipped;renderBoard();});
$("load-fen").addEventListener("click",loadFen);
$("fen").addEventListener("change",loadFen);
$("load-pgn").addEventListener("click",()=>{try{game.loadPgn($("pgn").value);selected=null;legalTargets=[];renderBoard();message("PGN berhasil dimuat untuk review.");}catch{message("PGN tidak valid atau tidak dapat dibaca.");}});
renderBoard();
if("serviceWorker" in navigator)window.addEventListener("load",()=>navigator.serviceWorker.register("./sw.js").catch(()=>{}));
initEngine();