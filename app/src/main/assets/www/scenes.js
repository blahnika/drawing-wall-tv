/* The backgrounds. The TV draws them full size and the phone page draws small previews.
   Old-style JavaScript on purpose: TV browsers can be years behind.
   Animals need the same places in every scene: sky above y=330, ground from y=430, water around (640,676). */
var W=1280,H=720;
function rnd(a,b){return a+Math.random()*(b-a)}
function layer(){var c=document.createElement('canvas');c.width=W;c.height=H;return c}
function ell(b,x,y,rx,ry){b.save();b.translate(x,y);b.scale(rx,ry);b.beginPath();b.arc(0,0,1,0,7);b.restore();b.fill()}
function poly(b,col,p){b.fillStyle=col;b.beginPath();for(var i=0;i<p.length;i+=2)b.lineTo(p[i],p[i+1]);b.fill()}
function line(b,col,w,x,y,cx,cy,x2,y2){b.strokeStyle=col;b.lineWidth=w;b.lineCap='round';b.beginPath();b.moveTo(x,y);b.quadraticCurveTo(cx,cy,x2,y2);b.stroke()}
function hill(b,y,a,f,p,col){b.fillStyle=col;b.beginPath();b.moveTo(0,H);for(var x=0;x<=W;x+=10)b.lineTo(x,y+Math.sin(x*f+p)*a+Math.sin(x*f*2.3+p)*a*.4);b.lineTo(W,H);b.fill()}
function pond(b,rim,water,light){b.fillStyle=rim;ell(b,640,672,560,84);b.fillStyle=water;ell(b,640,676,540,72);b.fillStyle=light;ell(b,600,664,440,42)}
/* Calls f(x,y,k) for n spots scattered over the ground, never in the water. */
function scatter(n,f){for(var k=0;k<n;k++){var x=(k*197+40)%W,y=468+(k*83)%245,u=(x-640)/590,v=(y-672)/100;if(u*u+v*v>1)f(x,y,k)}}
function cloud(b,x,y,s){b.fillStyle='rgba(255,255,255,.75)';ell(b,x,y,s,s*.3);ell(b,x-s*.35,y-s*.18,s*.4,s*.3);ell(b,x+s*.2,y-s*.28,s*.48,s*.4)}
function fir(b,x,y,s){b.fillStyle='#6b4a35';b.fillRect(x-s*.06,y-s*.15,s*.12,s*.2);
 for(var k=0;k<3;k++){var t=y-s*(.12+k*.24),w=s*(.36-k*.08);poly(b,'#2f6b5e',[x-w,t,x,t-s*.42,x+w,t]);
  poly(b,'#fff',[x-w*.45,t-s*.23,x,t-s*.42,x+w*.45,t-s*.23,x+w*.15,t-s*.18,x-w*.15,t-s*.24])}}
function oak(b,x,y,s){b.fillStyle='#7a5236';b.fillRect(x-s*.06,y-s*.4,s*.12,s*.42);
 b.fillStyle='#3f8f4a';ell(b,x-s*.2,y-s*.5,s*.24,s*.22);ell(b,x+s*.2,y-s*.5,s*.24,s*.22);b.fillStyle='#55a95a';ell(b,x,y-s*.68,s*.3,s*.27)}
function palm(b,x,y,s,lean){var tx=x+s*lean,ty=y-s,k;line(b,'#9a6b41',s*.08,x,y,x,y-s*.6,tx,ty);
 for(k=0;k<7;k++){var a=-3.5+k*.63;line(b,k%2?'#2f8a55':'#43a566',s*.075,tx,ty,tx+Math.cos(a)*s*.3,ty+Math.sin(a)*s*.3-s*.12,tx+Math.cos(a)*s*.5,ty+Math.sin(a)*s*.2+s*.14)}
 b.fillStyle='#6b4630';ell(b,tx-s*.04,ty+s*.05,s*.045,s*.045);ell(b,tx+s*.05,ty+s*.04,s*.045,s*.045)}
function fern(b,x,y,s){for(var k=0;k<7;k++){var a=-2.9+k*.44;line(b,k%2?'#3d7a3a':'#58994a',s*.07,x,y,x+Math.cos(a)*s*.4,y+Math.sin(a)*s*.8,x+Math.cos(a)*s*.75,y+Math.sin(a)*s*.45)}}
function coral(b,x,y,s,col){line(b,col,s*.13,x,y,x,y-s*.5,x,y-s);line(b,col,s*.1,x,y-s*.3,x-s*.35,y-s*.35,x-s*.36,y-s*.78);line(b,col,s*.1,x,y-s*.45,x+s*.35,y-s*.5,x+s*.34,y-s*.95)}
function weed(b,x,y,s){for(var k=-1;k<2;k++){var X=x+k*s*.13;line(b,k?'#2f8a6a':'#46a87c',s*.07,X,y,X+s*.22,y-s*.4,X-s*.04,y-s*(.8+.15*k))}}

/* Each sky is [top, horizon, tint over the land, sun colour, sun x, sun y, sun size, stars]. The TV drifts through them. */
var DAY=['#3f8fb5','#f6dcc0','rgba(0,0,0,0)','#fff3d0',1040,130,52,0],
 SUNSET=['#4a4a86','#ff9a5c','rgba(150,60,70,.28)','#ffd27a',930,325,60,0],
 NIGHT=['#0a1230','#2b4272','rgba(12,22,62,.62)','#f2f0dc',470,120,40,130],
 DAWN=['#5b7fb8','#ffc7b0','rgba(120,80,130,.2)','#ffe3b0',330,330,54,0];
/* bits: what floats in the air. n = how many, v = speed (minus rises), r = size, c = colours, ring = bubbles. */
var SCENES={
 snow:{name:'Snowy forest',skies:[DAY,SUNSET,NIGHT,DAWN],bits:{n:70,v:34,r:2.7,c:['#fff']},land:function(b){
  hill(b,330,50,.006,1,'#8fb6c9');hill(b,385,30,.008,3,'#bcd7e2');hill(b,430,16,.007,5,'#eef6f9');
  [[60,455,170],[150,440,120],[235,450,145],[430,442,90],[820,440,95],[1010,445,130],[1110,455,175],[1220,460,205]].forEach(function(t){fir(b,t[0],t[1],t[2])});
  pond(b,'#d5e6ee','#2f8fa8','#46a9bf')}},
 meadow:{name:'Flower meadow',skies:[['#4aa3df','#d9f1f7','rgba(0,0,0,0)','#fff0a8',1040,130,52,0],SUNSET,NIGHT,DAWN],bits:{n:35,v:20,r:3.2,c:['#fff','#ffd0e0','#ffe680']},land:function(b){
  hill(b,335,45,.006,2,'#8fc4a0');hill(b,385,28,.008,4,'#79b96c');hill(b,432,14,.007,1,'#93cc6a');
  [[70,460,190],[190,448,130],[400,444,85],[870,444,95],[1080,450,140],[1205,462,200]].forEach(function(t){oak(b,t[0],t[1],t[2])});
  pond(b,'#7bb35a','#3a9cc4','#5bb5d6');
  scatter(70,function(x,y,k){var s=3+(y-460)/60,i;line(b,'#4f9444',2,x,y+s*3,x,y+s*2,x,y);b.fillStyle=['#ff6f91','#fff','#ffb13d','#a678de'][k%4];
   for(i=0;i<5;i++)ell(b,x+Math.cos(i*1.257)*s,y+Math.sin(i*1.257)*s,s*.7,s*.7);b.fillStyle='#ffe15a';ell(b,x,y,s*.6,s*.6)})}},
 beach:{name:'Sunny beach',skies:[['#38a5dc','#d4f3f5','rgba(0,0,0,0)','#fff0a8',1040,120,55,0],SUNSET,NIGHT,DAWN],bits:{n:0},land:function(b){
  cloud(b,250,110,95);cloud(b,720,75,70);b.fillStyle='#2c93b8';b.fillRect(0,330,W,150);b.fillStyle='#47b3c9';b.fillRect(0,385,W,95);
  for(var k=0;k<26;k++){b.fillStyle='rgba(255,255,255,.35)';b.fillRect((k*211)%W,342+(k*37)%72,30+k%4*14,2)}
  poly(b,'#8a4a32',[770,352,850,352,836,370,784,370]);poly(b,'#fff',[808,348,808,282,848,348]);poly(b,'#ffb13d',[802,348,802,295,776,348]);
  hill(b,430,9,.007,2,'#f7fbf4');hill(b,438,9,.007,2,'#f3dca6');
  palm(b,75,475,230,.25);palm(b,190,462,150,-.2);palm(b,1215,478,240,-.28);palm(b,1095,460,140,.15);
  pond(b,'#e2c583','#2f9fb8','#56bfcf');
  scatter(26,function(x,y,k){var c=['#ff8a70','#fff','#ffb9a3'][k%3],i;if(k%2){b.fillStyle=c;ell(b,x,y,8,6)}else for(i=0;i<5;i++)line(b,c,6,x,y,x,y,x+Math.cos(i*1.257-1.57)*10,y+Math.sin(i*1.257-1.57)*8)})}},
 dino:{name:'Dino valley',skies:[['#6fa8a0','#ffe0a3','rgba(0,0,0,0)','#fff0c0',1050,120,50,0],SUNSET,NIGHT,DAWN],bits:{n:40,v:-30,r:2.6,c:['#ff9d3d','#ffd23f','#ff6a3d']},land:function(b){
  b.fillStyle='rgba(95,80,85,.45)';ell(b,655,128,62,26);ell(b,705,88,85,32);ell(b,785,50,105,34);
  poly(b,'#7b5a58',[380,450,585,165,690,165,900,450]);poly(b,'#93706a',[380,450,585,165,625,165,560,450]);
  poly(b,'#ff7a2f',[585,165,690,165,676,195,668,262,650,214,640,325,622,222,606,248,602,190]);poly(b,'#ffd23f',[600,165,676,165,655,186,641,240,628,190]);
  hill(b,375,32,.008,2,'#8a9a55');hill(b,432,14,.007,4,'#b5a65c');
  palm(b,95,470,235,.12);palm(b,235,455,150,-.18);palm(b,1190,475,245,-.15);palm(b,1040,455,140,.2);
  pond(b,'#8f8448','#2f8d86','#49a89b');
  scatter(24,function(x,y,k){if(k%3)fern(b,x,y,24+(y-460)/5);else{b.fillStyle='#857a63';ell(b,x,y,20,12);b.fillStyle='#9d927a';ell(b,x-4,y-3,13,7)}})}},
 sea:{name:'Under the sea',sea:true,skies:[['#3cc0d6','#0f7fa8','rgba(0,0,0,0)','#fff',0,0,0,0],['#2a8fc4','#125a94','rgba(20,50,130,.2)','#fff',0,0,0,0],['#123f7a','#0a2756','rgba(8,20,80,.48)','#fff',0,0,0,0],['#35a99f','#126f86','rgba(20,110,110,.18)','#fff',0,0,0,0]],
  bits:{n:36,v:-45,r:6,c:['rgba(255,255,255,.65)'],ring:true},land:function(b){
  for(var k=0;k<5;k++)poly(b,'rgba(255,255,255,.08)',[130+k*240,0,210+k*240,0,120+k*240,H,-60+k*240,H]);
  hill(b,350,45,.007,1,'rgba(12,80,120,.55)');hill(b,400,26,.009,4,'rgba(20,105,135,.7)');hill(b,440,13,.007,2,'#e6cf98');hill(b,570,12,.006,5,'#dcc286');
  weed(b,60,480,230);weed(b,320,462,130);weed(b,910,460,120);weed(b,1235,485,240);
  coral(b,165,475,120,'#ff7a6b');coral(b,240,468,75,'#ffb13d');coral(b,1120,475,130,'#d873c4');coral(b,1035,464,80,'#ff7a6b');
  for(k=0;k<26;k++){var x=(k*197+40)%W,y=500+(k*83)%205;b.fillStyle=['#fff3d6','#c9ab6c','#ffc0a8'][k%3];ell(b,x,y,8,5)}}},
 space:{name:'Outer space',skies:[['#0b0b2b','#4a2a78','rgba(0,0,0,0)','#fff',0,0,0,190],['#071a33','#14606e','rgba(10,60,80,.2)','#fff',0,0,0,190],['#1d0a30','#8a2f62','rgba(90,20,70,.2)','#fff',0,0,0,190]],
  bits:{n:26,v:9,r:2,c:['#fff','#bfe8ff','#ffe9a8']},land:function(b){
  b.fillStyle='#f0a35e';ell(b,960,150,72,72);b.fillStyle='#e08748';ell(b,960,172,66,20);ell(b,952,122,54,10);line(b,'#ffe0b0',9,845,185,985,190,1075,112);
  b.fillStyle='#6fc7d9';ell(b,300,105,36,36);b.fillStyle='#8edb9a';ell(b,290,95,15,10);ell(b,313,117,12,8);
  hill(b,360,40,.007,1,'#5a4f86');hill(b,400,24,.009,4,'#7a6ea6');hill(b,436,12,.007,2,'#a89cc9');
  poly(b,'#e2503f',[100,455,130,385,150,455]);poly(b,'#e2503f',[220,455,190,385,170,455]);b.fillStyle='#f4f4fa';ell(b,160,365,36,92);
  b.save();b.beginPath();b.rect(110,260,100,52);b.clip();b.fillStyle='#e2503f';ell(b,160,365,36,92);b.restore();
  b.fillStyle='#35507e';ell(b,160,345,17,17);b.fillStyle='#8fd8f0';ell(b,160,345,12,12);
  pond(b,'#8a7db3','#1fa6a0','#4fe0c8');
  scatter(24,function(x,y,k){var s=14+k%4*7;b.fillStyle='#c0b5dd';ell(b,x,y,s*1.15,s*.5);b.fillStyle='#83769f';ell(b,x,y+2,s,s*.38)})}}
};
/* Paints one finished scene on canvas c. land is a layer already drawn by the scene. */
var tinted;
function paint(c,land,s){var b=c.getContext('2d'),i,G=b.createLinearGradient(0,0,0,430);
 G.addColorStop(0,s[0]);G.addColorStop(1,s[1]);b.fillStyle=G;b.fillRect(0,0,W,H);
 b.fillStyle='#fff';for(i=0;i<s[7];i++){b.globalAlpha=rnd(.3,1);var r=rnd(.8,2);ell(b,rnd(0,W),rnd(0,330),r,r)}b.globalAlpha=1;
 if(s[6]){b.fillStyle=s[3];ell(b,s[4],s[5],s[6],s[6])}
 tinted=tinted||layer();var d=tinted.getContext('2d');d.globalCompositeOperation='source-over';d.clearRect(0,0,W,H);d.drawImage(land,0,0);
 d.globalCompositeOperation='source-atop';d.fillStyle=s[2];d.fillRect(0,0,W,H);b.drawImage(tinted,0,0)}
/* Draws a scene's land. One layer is wiped and reused: on the TV emulator, a new layer could show bits of the last scene. */
var landLayer;
function newLand(id){landLayer=landLayer||layer();var b=landLayer.getContext('2d');b.clearRect(0,0,W,H);SCENES[id].land(b);return landLayer}
