import {writeFileSync,readFileSync} from 'node:fs';
function buildArt(){
 const bones=[],rects=[];let u=0,v=0,row=0;
 const add=(name,parent,pivot,defs=[])=>{const q={name,pivot};if(parent)q.parent=parent;if(defs.length)q.cubes=defs.map(([origin,size,mat])=>{let [x,y,z]=size,W=2*(x+z),H=y+z;if(u+W>128){u=0;v+=row;row=0;}if(v+H>128)throw Error("atlas overflow");const uv=[u,v];rects.push({u,v,W,H,mat,x,y,z});u+=W+1;row=Math.max(row,H+1);return {origin,size,uv};});bones.push(q);};
 add("root",null,[0,0,0]);
 add("pelvis","root",[0,13,4],[[[-4,12,2],[8,5,6],"hide"]]);
 add("thorax","pelvis",[0,17,1],[[[-4,15,-6],[8,7,9],"hide"],[[-3,21,-4],[6,3,6],"bark"]]);
 add("spine","thorax",[0,22,1],[[[-1,23,-4],[2,3,2],"bone"],[[-1,22,0],[2,4,2],"bone"],[[-1,19,4],[2,4,2],"bone"]]);
 add("neck","thorax",[0,19,-5],[[[-2,17,-8],[4,5,4],"hide"]]);
 add("head","neck",[0,19,-8],[[[-3,17,-12],[6,6,5],"bark"],[[-2,18,-13],[4,4,1],"mask"]]);
 add("jaw","head",[0,17,-10],[[[-2,15,-12],[4,2,4],"dark"],[[-2,15,-13],[1,2,1],"bone"],[[1,15,-13],[1,2,1],"bone"]]);
 add("left_crown","head",[2,22,-9],[[[2,22,-10],[1,5,2],"bark"],[[3,25,-9],[2,2,1],"bone"]]);
 add("right_crown","head",[-2,22,-9],[[[-3,22,-10],[1,3,2],"bark"]]);
 for(const [side,k] of [["left",1],["right",-1]]){
  let x=k===1?4:-7;
  add(side+"_shoulder","thorax",[k*5,19,-4],[[[x,12,-6],[3,8,4],"hide"]]);
  add(side+"_forearm",side+"_shoulder",[k*5,12,-5],[[[x,3,-7],[2,10,3],"bark"]]);
  add(side+"_claw",side+"_forearm",[k*5,3,-6],[[[x,0,-8],[3,3,4],"dark"],[[x,0,-10],[1,2,2],"bone"],[[x+2,0,-9],[1,2,2],"bone"]]);
  x=k===1?2:-5;
  add(side+"_thigh","pelvis",[k*3,14,5],[[[x,8,3],[3,7,5],"hide"]]);
  add(side+"_shin",side+"_thigh",[k*3,8,7],[[[x,2,6],[2,7,3],"bark"]]);
  add(side+"_foot",side+"_shin",[k*3,2,8],[[[x,0,4],[3,2,5],"dark"]]);
 }
 const geo={format_version:"1.12.0","minecraft:geometry":[{description:{identifier:"geometry.thicket",texture_width:128,texture_height:128,visible_bounds_width:4,visible_bounds_height:3,visible_bounds_offset:[0,.9,0]},bones}]};
 const colors={hide:[40,45,34],bark:[67,54,38],bone:[146,137,107],mask:[108,112,85],dark:[19,22,18]};
 const raw=[];for(let y=0;y<128;y++){raw.push(0);for(let x=0;x<128;x++){const a=rects.find(t=>x>=t.u&&x<t.u+t.W&&y>=t.v&&y<t.v+t.H);let c=a?colors[a.mat]:[0,0,0];let n=((x*83+y*139+x*y*17)>>>0)%21-10;let grain=a&&((x-a.u+Math.floor((y-a.v)/5))%5===0);let edge=a&&(x===a.u||y===a.v||x===a.u+a.W-1||y===a.v+a.H-1);let moss=a&&a.mat==="bark"&&((x*17+y*23)%31<7);let crack=a&&a.mat==="mask"&&((x-a.u+2*(y-a.v))%11===0);raw.push(...c.map((k,i)=>Math.max(0,Math.min(255,k+n+(edge?10:0)-(grain?13:0)+(moss&&i===1?18:0)-(crack?42:0)))),255);}}
 const u32=n=>[(n>>>24)&255,(n>>>16)&255,(n>>>8)&255,n&255];const crc=bytes=>{let c=0xffffffff;for(const b of bytes){c^=b;for(let i=0;i<8;i++)c=(c>>>1)^((c&1)?0xedb88320:0);}return(c^0xffffffff)>>>0;};const chunk=(name,bytes)=>{let a=[...name].map(x=>x.charCodeAt(0)).concat(bytes);return [...u32(bytes.length),...a,...u32(crc(a))];};
 let z=[0x78,0x01],a=1,bb=0;for(let i=0;i<raw.length;){let n=Math.min(65535,raw.length-i);z.push(i+n===raw.length?1:0,n&255,n>>>8,(~n)&255,((~n)>>>8)&255);for(let j=0;j<n;j++){let v=raw[i+j];z.push(v);a=(a+v)%65521;bb=(bb+a)%65521;}i+=n;}z.push(...u32((bb<<16)|a));
 return {geo,png:[137,80,78,71,13,10,26,10,...chunk("IHDR",[...u32(128),...u32(128),8,6,0,0,0]),...chunk("IDAT",z),...chunk("IEND",[])],rects};
}
const art=buildArt();const base=new URL('../src/main/resources/assets/whileaway/',import.meta.url);const p=new URL('textures/entity/thicket.png',base);const g=new URL('geo/thicket.geo.json',base);const data=Buffer.from(art.png),geo=JSON.stringify(art.geo,null,2)+'\n';if(process.argv.includes('--check')){if(!readFileSync(p).equals(data)||readFileSync(g,'utf8')!==geo)throw Error('Thicket art differs');console.log('Thicket art reproducibility PASS');}else{writeFileSync(p,data);writeFileSync(g,geo);}
