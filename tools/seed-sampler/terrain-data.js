// S05: writes the terrain overrides in pack/kubejs/data/tectonic (they replace Tectonic 3.0.28's own files, so check them after a Tectonic update).
// Run from the repo: node tools/seed-sampler/terrain-data.js [output folder] ['{"hill":0.2}']   Then sync, build the sampler, /lbstat and /lbmap.
const fs=require('fs'),path=require('path');
const out=process.argv[2]||'pack/kubejs/data/tectonic/worldgen/density_function';
const p=(l,v,d=0)=>({location:l,value:v,derivative:d});
const s=(c,...pts)=>({coordinate:c,points:pts});
const cache=a=>({type:'minecraft:flat_cache',argument:{type:'minecraft:cache_2d',argument:a}});
const spl=x=>({type:'minecraft:spline',spline:x});
const R='tectonic:noise/continent/ridges',F='tectonic:noise/continent/ridges_folded',T='tectonic:noise/temperature_index',V='tectonic:noise/vegetation_index',LT='tectonic:region/spade/lower_tier',UT='tectonic:region/spade/upper_tier',BR='tectonic:region/club/badlands_ridge',H='tectonic:region/heart/rolling_hills';
const ref=f=>s('tectonic:region/club/'+f,p(0,0,1));
const tier=(a,b)=>s(LT,p(0,a),p(.35,b));
const W=(f,o)=>{const q=path.join(out,f+'.json');fs.mkdirSync(path.dirname(q),{recursive:true});fs.writeFileSync(q,JSON.stringify(o,null,2)+'\n');};
const C=JSON.parse(process.argv[3]||'{}');
// mt: half width of the mountain belts (Tectonic .35). hill: height of the rolling hills. lake*, wet*: lower = more water. sel: width of the region borders (Tectonic .1)
const k=Object.assign({wetScale:.4,mt:.32,hill:.13,lakeLo:.2,lakeHi:.4,lake:-.07,lakeScale:.15,wetLo:.32,wetHi:.46,sel:.25},C);
const river=[p(-.1,.01),p(-.03,-.06,-.5),p(.03,-.06,.5),p(.1,.01)];
const neg=[p(-.56,.25,-.1),p(-.44,tier(.1,.22),-.3),p(-.16,.03,-.3)], pos=[p(.16,.03,.3),p(.44,tier(.135,.28),.3),p(.56,.35,.1)];
// valley: the plateau edge lies close to the river and falls again behind it
const val=[p(.1,.02,.3),p(.28,tier(.135,.28),.5),p(.38,.33),p(.62,.03)], valn=[p(-.62,.03),p(-.38,.24),p(-.28,tier(.1,.22),-.5),p(-.1,.02,-.3)];
W('region/club/plateau_spline',spl(s(R,...neg,...river,...pos)));
W('region/club/single_valley_spline',spl(s(R,...neg,...river.slice(0,3),...val)));
W('region/club/double_valley_spline',spl(s(R,...valn,p(-.03,-.06,-.5),p(.03,-.06,.5),...val)));
const mesa=s(F,p(0,-.15,2.5),p(.1,.04),p(.22,s(BR,p(.35,.05),p(.55,.15,.6),p(.72,.185,.2))),p(.4,s(BR,p(.35,.05),p(.55,.2,1),p(.72,.5,.2))));
W('region/club',cache(spl(s(T,p(1,ref('plateau_spline')),
 p(2,s(V,p(1,ref('single_valley_spline')),p(2,ref('plateau_spline')))),
 p(3,s(V,p(2,ref('single_valley_spline')),p(3,ref('plateau_spline')),p(4,ref('plateau_spline')),p(5,ref('double_valley_spline')))),
 p(4,ref('plateau_spline')),p(5,mesa)))));
W('region/club_weak',cache(spl(s(T,p(4,s(R,p(-.56,.13,-.1),p(-.44,tier(.05,.11),-.15),p(-.16,.03,-.1),...river,p(.16,.03,.1),p(.44,tier(.07,.14),.15),p(.56,.17,.1))),p(5,mesa)))));
W('region/spade',cache(spl(s(T,p(4,s(F,p(.03,-.06,.5),p(.1,.01),p(.16,.03,.3),p(.42,tier(.1,.22),.4),p(.52,.25,.4),p(.7,s(UT,p(0,.25),p(.35,.45)),.2),p(.8,.5))),
 p(5,s(F,p(.025,-.075,.03),p(.1,.03,.3),p(.24,.2,.8),p(.32,.26,.7),p(.55,.6,.5),p(.75,.7),p(.92,.4),p(1,.4),p(1.1,.04)))))));
W('region/spade_weak',cache(spl(s(T,p(4,s(F,p(.03,-.06,.5),p(.1,.01),p(.16,.03,.2),p(.44,.2,.3),p(.6,.25,.1))),
 p(5,s(F,p(.025,-.075,.03),p(.1,.03,.2),p(.24,.14,.5),p(.5,.3,.2),p(.75,.3),p(.92,.23),p(1,.23),p(1.1,.04)))))));
// low land: rolling hills in every climate, lakes between them, wider and deeper wetlands
const noise=x=>({type:'minecraft:noise',noise:'tectonic:region/diamond/wetland',xz_scale:x,y_scale:0});
const hill=d=>s(H,p(0,.01,d));
const lakes=(d,sc=k.lakeScale,lo=k.lakeLo,hi=k.lakeHi,w=k.lake)=>s(noise(sc),p(-hi,w,0),p(-lo,hill(d)),p(lo,hill(d)),p(hi,w,0));
const low=(v,f=s)=>s(F,p(.03,-.06,.5),p(.1,.01),p(.22,v));
const jungle=s(V,p(3,low(lakes(k.hill))),
 p(4,s(R,p(-.75,.05),p(-.175,.015),p(-.125,.01),p(-.04,-.06,-.7),p(.04,-.06,.7),p(.125,.01))),
 p(5,s(F,p(.04,-.06,.7),p(.125,.01),p(.175,.015),p(.75,.05),p(.8,.6))));
W('region/heart',cache(spl(s(T,p(3,s(V,p(2,low(hill(k.hill))),p(3,low(lakes(k.hill))))),p(4,jungle),p(5,low(hill(k.hill*.8)))))));
W('region/diamond',cache(spl(s(T,p(4,s(V,p(2,low(hill(k.hill))),p(3,s(F,p(.03,-.06,.5),p(.1,.01),p(.17,lakes(k.hill*.6,k.wetScale,k.wetLo,k.wetHi,-.04)))))),p(5,s(F,p(.03,-.06,.5),p(.1,.01,.15)))))));
// rivers: ridge_scale makes them denser and narrower, this gives them their old width back
W('noise/continent/ridges',{type:'minecraft:flat_cache',argument:spl(s('tectonic:__constants/noise/ridge',p(-.25,-.25,1),p(-.1,-.078,.8),p(.1,.078,.8),p(.25,.25,1)))});
// mountains: slightly narrower belts, same heights
W('noise/continent/erosion',{type:'minecraft:flat_cache',argument:spl(s('tectonic:noise/continent/erosion_raw',p(-k.mt,-.4,.6),p(-k.mt*.4,-.1,.4),p(k.mt*.4,.1,.4),p(k.mt,.4,.6)))});
// region borders: the change from plateau over weak plateau to low land takes twice the distance
const sel=(...q)=>s('tectonic:noise/region_selector',...q.map(([l,f])=>p(l,s('tectonic:region/'+f,p(0,0,1)))));
W('terrain_spline/offset/regions',cache({type:'minecraft:mul',argument1:{type:'minecraft:clamp',input:{type:'minecraft:add',argument1:1.2,argument2:{type:'minecraft:mul',argument1:.4,argument2:{type:'minecraft:noise',noise:'tectonic:region/height_multiplier',xz_scale:.25,y_scale:0}}},min:.8,max:1.6},
 argument2:spl(s('tectonic:noise/continent/erosion',p(-.06,sel([-k.sel,'club'],[0,'club_weak'],[k.sel,'heart'])),p(.08,sel([-k.sel,'spade'],[0,'spade_weak'],[k.sel,'diamond']))))}));
W('terrain_spline/offset/regions_weak',cache(spl(s('tectonic:noise/continent/erosion',p(-.06,sel([-.12,'club'],[.12,'heart'])),p(.08,sel([-.1,'spade'],[.12,'diamond']))))));
