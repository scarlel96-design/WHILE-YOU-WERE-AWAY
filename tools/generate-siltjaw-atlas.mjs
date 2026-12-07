import {writeFileSync,readFileSync} from 'node:fs';
function buildArt(){
 const bones=[],rects=[];let u=0,v=0,row=0;
 const add=(name,parent,pivot,defs=[])=>{const q={name,pivot};if(parent)q.parent=parent;if(defs.length)q.cubes=defs.map(([origin,size,mat])=>{let [x,y,z]=size,W=2*(x+z),H=y+z;if(u+W>128){u=0;v+=row;row=0;}if(v+H>128)throw Error("atlas overflow");const uv=[u,v];rects.push({u,v,W,H,mat,x,y,z});u+=W+1;row=Math.max(row,H+1);return {origin,size,uv};});bones.push(q);};
 add("root",null,[0,0,0]);
 add("mantle","root",[0,7,0],[[[-5,4,-6],[10,7,12],"skin"],[[-4,10,-4],[8,2,9],"ridge"]]);
 add("skull","mantle",[0,7,-5],[[[-5,5,-13],[10,6,8],"skin"],[[-4,7,-14],[8,3,1],"mask"],[[-4,4,-14],[8,2,2],"void"]]);
 add("jaw","skull",[0,4,-7],[[[-4,2,-14],[8,2,7],"ridge"],[[-4,4,-14],[1,3,1],"tooth"],[[-1,4,-15],[1,2,1],"tooth"],[[2,4,-14],[1,3,1],"tooth"]]);
 add("tail_base","mantle",[0,6,5],[[[-3,4,5],[6,5,8],"skin"]]);
 add("tail_tip","tail_base",[0,6,12],[[[-2,4,12],[4,4,8],"ridge"],[[-1,1,17],[2,10,4],"fin"]]);
 for(const [side,k] of [["left",1],["right",-1]]){
  const x=k===1?4:-9;
  add(side+"_flank","mantle",[k*4,7,-2],[[[x,5,-3],[5,2,7],"fin"],[[x,4,1],[5,1,5],"ridge"]]);
  add(side+"_gill","skull",[k*4,7,-7],[[[k===1?5:-6,6,-10],[1,4,4],"gill"]]);
  add(side+"_tendril","skull",[k*3,4,-10],[[[k===1?3:-4,0,-13],[1,4,4],"void"],[[k===1?3:-4,0,-16],[1,1,3],"tooth"]]);
 }
 const geo={format_version:"1.12.0","minecraft:geometry":[{description:{identifier:"geometry.siltjaw",texture_width:128,texture_height:128,visible_bounds_width:4,visible_bounds_height:2,visible_bounds_offset:[0,.4,0]},bones}]};
 const colors={skin:[34,49,48],ridge:[67,78,71],mask:[91,108,101],void:[10,19,23],fin:[25,38,43],gill:[86,42,48],tooth:[143,149,128]};
 const raw=[];for(let y=0;y<128;y++){raw.push(0);for(let x=0;x<128;x++){const a=rects.find(t=>x>=t.u&&x<t.u+t.W&&y>=t.v&&y<t.v+t.H);let c=a?colors[a.mat]:[0,0,0];let n=((x*83+y*139+x*y*17)>>>0)%21-10;let grain=a&&((x-a.u+Math.floor((y-a.v)/5))%5===0);let edge=a&&(x===a.u||y===a.v||x===a.u+a.W-1||y===a.v+a.H-1);let moss=a&&a.mat==="skin"&&((x*17+y*23)%31<7);let crack=a&&a.mat==="mask"&&((x-a.u+2*(y-a.v))%11===0);raw.push(...c.map((k,i)=>Math.max(0,Math.min(255,k+n+(edge?10:0)-(grain?13:0)+(moss&&i===1?18:0)-(crack?42:0)))),255);}}
 const u32=n=>[(n>>>24)&255,(n>>>16)&255,(n>>>8)&255,n&255];const crc=bytes=>{let c=0xffffffff;for(const b of bytes){c^=b;for(let i=0;i<8;i++)c=(c>>>1)^((c&1)?0xedb88320:0);}return(c^0xffffffff)>>>0;};const chunk=(name,bytes)=>{let a=[...name].map(x=>x.charCodeAt(0)).concat(bytes);return [...u32(bytes.length),...a,...u32(crc(a))];};
 let z=[0x78,0x01],a=1,bb=0;for(let i=0;i<raw.length;){let n=Math.min(65535,raw.length-i);z.push(i+n===raw.length?1:0,n&255,n>>>8,(~n)&255,((~n)>>>8)&255);for(let j=0;j<n;j++){let v=raw[i+j];z.push(v);a=(a+v)%65521;bb=(bb+a)%65521;}i+=n;}z.push(...u32((bb<<16)|a));
 return {geo,png:[137,80,78,71,13,10,26,10,...chunk("IHDR",[...u32(128),...u32(128),8,6,0,0,0]),...chunk("IDAT",z),...chunk("IEND",[])],rects};
}
const art=buildArt();const base=new URL('../src/main/resources/assets/whileaway/',import.meta.url);const p=new URL('textures/entity/siltjaw.png',base);const g=new URL('geo/siltjaw.geo.json',base);const data=Buffer.from(art.png),geo=JSON.stringify(art.geo,null,2)+'\n';if(process.argv.includes('--check')){if(!readFileSync(p).equals(data)||readFileSync(g,'utf8')!==geo)throw Error('Siltjaw art differs');console.log('Siltjaw art reproducibility PASS');}else{writeFileSync(p,data);writeFileSync(g,geo);}
