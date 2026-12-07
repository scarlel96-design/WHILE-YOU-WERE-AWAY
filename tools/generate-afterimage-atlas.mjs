import {writeFileSync,readFileSync} from 'node:fs';
function buildArt(){
 const bones=[],rects=[];let u=0,v=0,row=0;
 const add=(name,parent,pivot,defs=[])=>{const q={name,pivot};if(parent)q.parent=parent;if(defs.length)q.cubes=defs.map(([origin,size,mat])=>{let [x,y,z]=size,W=2*(x+z),H=y+z;if(u+W>128){u=0;v+=row;row=0;}if(v+H>128)throw Error("atlas overflow");const uv=[u,v];rects.push({u,v,W,H,mat});u+=W+1;row=Math.max(row,H+1);return {origin,size,uv};});bones.push(q);};
 add("root",null,[0,0,0]);
 add("hips","root",[0,18,0],[[[-3,17,-2],[6,4,4],"cloth"]]);
 add("spine","hips",[0,21,0],[[[-3,21,-2],[6,10,4],"cloth"],[[-2,24,-3],[4,3,1],"metal"],[[-3,28,-3],[6,2,1],"metal"]]);
 add("left_ribs","spine",[3,28,0],[[[3,22,-2],[2,8,3],"metal"],[[5,26,-1],[2,2,2],"metal"]]);
 add("right_ribs","spine",[-3,28,0],[[[-5,23,-2],[2,7,3],"metal"],[[-7,27,-1],[2,2,2],"metal"]]);
 add("neck","spine",[0,31,0],[[[-1,31,-1],[2,5,2],"black"]]);
 add("head","neck",[0,36,0],[[[-3,35,-2],[6,5,4],"cloth"],[[-3,37,-3],[6,3,1],"ivory"]]);
 add("visor","head",[0,38,-3],[[[-2,37,-4],[4,1,1],"black"],[[-2,35,-4],[1,2,1],"ivory"],[[1,35,-4],[1,2,1],"ivory"]]);
 add("crown","head",[0,40,0],[[[-3,40,-1],[1,2,2],"metal"],[[2,40,-1],[1,1,2],"metal"]]);
 for(const [side,k] of [["left",1],["right",-1]]){
 const x=k===1?5:-7;
 add(side+"_arm","spine",[k*5,29,0],[[[x,19,-1],[2,10,2],"cloth"]]);
 add(side+"_forearm",side+"_arm",[k*6,19,0],[[[x,9,-1],[2,10,2],"metal"],[[x,11,1],[1,5,1],"ivory"]]);
 add(side+"_hand",side+"_forearm",[k*6,9,0],[[[x,6,-2],[2,3,3],"black"],[[x,2,-2],[1,4,1],"ivory"],[[x+1,3,-1],[1,3,1],"ivory"]]);
 const lx=k===1?1:-3;
 add(side+"_leg","hips",[k*2,18,0],[[[lx,9,-1],[2,9,3],"cloth"]]);
 add(side+"_shin",side+"_leg",[k*2,9,0],[[[lx,2,-1],[2,7,2],"metal"]]);
 add(side+"_foot",side+"_shin",[k*2,2,0],[[[lx,0,-3],[2,2,4],"black"]]);
 }
 const geo={format_version:"1.12.0","minecraft:geometry":[{description:{identifier:"geometry.afterimage",texture_width:128,texture_height:128,visible_bounds_width:4,visible_bounds_height:4,visible_bounds_offset:[0,1.4,0]},bones}]};
 const colors={cloth:[34,31,37],metal:[63,53,49],ivory:[129,119,99],black:[10,11,15]};
 const raw=[];for(let y=0;y<128;y++){raw.push(0);for(let x=0;x<128;x++){const a=rects.find(t=>x>=t.u&&x<t.u+t.W&&y>=t.v&&y<t.v+t.H);let c=a?colors[a.mat]:[0,0,0];let n=((x*79+y*137+x*y*19)>>>0)%19-9;let edge=a&&(x===a.u||y===a.v||x===a.u+a.W-1||y===a.v+a.H-1);let scar=a&&((x+2*y)%13===0);raw.push(...c.map(k=>Math.max(0,Math.min(255,k+n+(edge?14:0)-(scar?12:0)))),255);}}
 const u32=n=>[(n>>>24)&255,(n>>>16)&255,(n>>>8)&255,n&255];const crc=bytes=>{let c=0xffffffff;for(const b of bytes){c^=b;for(let i=0;i<8;i++)c=(c>>>1)^((c&1)?0xedb88320:0);}return(c^0xffffffff)>>>0;};const chunk=(name,bytes)=>{let a=[...name].map(x=>x.charCodeAt(0)).concat(bytes);return [...u32(bytes.length),...a,...u32(crc(a))];};
 let z=[0x78,0x01],a=1,bb=0;for(let i=0;i<raw.length;){let n=Math.min(65535,raw.length-i);z.push(i+n===raw.length?1:0,n&255,n>>>8,(~n)&255,((~n)>>>8)&255);for(let j=0;j<n;j++){let v=raw[i+j];z.push(v);a=(a+v)%65521;bb=(bb+a)%65521;}i+=n;}z.push(...u32((bb<<16)|a));
 return {geo,png:[137,80,78,71,13,10,26,10,...chunk("IHDR",[...u32(128),...u32(128),8,6,0,0,0]),...chunk("IDAT",z),...chunk("IEND",[])],rects};
}
const art=buildArt();const base=new URL('../src/main/resources/assets/whileaway/',import.meta.url);const p=new URL('textures/entity/afterimage.png',base);const data=Buffer.from(art.png);if(process.argv.includes('--check')){if(!readFileSync(p).equals(data))throw Error('atlas differs');console.log('Afterimage atlas reproducibility PASS');}else writeFileSync(p,data);
