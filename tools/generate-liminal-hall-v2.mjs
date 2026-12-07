import { readFileSync, writeFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
function buildHallV2(){
 const size=[15,9,19],palette=[],idx=new Map(),blocks=[];
 function add(x,y,z,name,properties,nbt){const s={Name:"minecraft:"+name};if(properties)s.Properties=properties;const k=JSON.stringify(s);if(!idx.has(k)){idx.set(k,palette.length);palette.push(s);}const v={pos:[x,y,z],state:idx.get(k)};if(nbt)v.nbt=nbt;blocks.push(v);}
 const signs=new Map();
 function sign(x,z,facing,lines){signs.set(`${x},2,${z}`,{properties:{facing,waterlogged:"false"},nbt:{id:"minecraft:sign",front_text:{messages:lines.map(text=>JSON.stringify({text})),color:"black"}}});}
 sign(5,4,"north",["02","대합실","WAITING ROOM",""]);sign(5,12,"north",["02","대합실","WAITING ROOM",""]);
 sign(9,6,"south",["02","대합실","WAITING ROOM",""]);sign(9,14,"south",["02","대합실","WAITING ROOM",""]);
 sign(4,7,"north",["위험 / DANGER","고온 바닥","HOT FLOOR","양측 우회"]);sign(10,11,"south",["위험 / DANGER","고온 바닥","HOT FLOOR","양측 우회"]);
 sign(5,1,"south",["출구","EXIT","",""]);sign(9,17,"north",["출구","EXIT","",""]);
 const stair=facing=>({facing,half:"bottom",shape:"straight",waterlogged:"false"});
 const slab={type:"bottom",waterlogged:"false"};
 for(let y=0;y<size[1];y++)for(let z=0;z<size[2];z++)for(let x=0;x<size[0];x++){
  const sg=signs.get(`${x},${y},${z}`);if(sg){add(x,y,z,"oak_wall_sign",sg.properties,sg.nbt);continue;}
  let name="air",props;
  if(y===0){
   if(x>=5&&x<=9&&z>=8&&z<=10)name="magma_block";
   else if(((x===4||x===10)&&z>=7&&z<=11)||((z===7||z===11)&&x>=4&&x<=10))name="yellow_concrete";
   else if([2,3,11,12].includes(x))name="polished_andesite";
   else name=(x+z)%2?"smooth_stone":"light_gray_concrete";
  }else if(y===6)name="smooth_stone";
  else if(y<6&&(x===0||x===14||z===0||z===18)){
   const door=(z===0||z===18)&&x>=6&&x<=8&&y<=3;
   if(!door){const window=y>=2&&y<=3&&((x===0||x===14)?[2,3,15,16].includes(z):[2,3,11,12].includes(x));name=window?"glass":y===1?"polished_andesite":"white_concrete";}
  }else if(y<=4&&(z===5||z===13)){
   const gap=[2,3,7,11,12].includes(x)&&y<=3;
   if(!gap)name=y===1?"polished_andesite":"white_concrete";
  }else if(y<=3&&((x===4&&z===8)||(x===10&&z===10)))name="yellow_concrete";
  else if(y===5&&[2,6,10,14,16].includes(z)&&[3,7,11].includes(x))name="sea_lantern";
  else if(y===1&&[1,13].includes(x)&&[2,3,15,16].includes(z))name="polished_andesite";
  else if(y===1&&x===1&&[4,14].includes(z))name="crafting_table";
  // The new facade uses a repeated structural bay rhythm. Keep original sign support cells.
  if(y>=1&&y<=5&&(x===0||x===14||z===0||z===18)){
   if(name==="air"){} 
   else if(y===1)name=(x+z)%6===0?"cracked_stone_bricks":"stone_bricks";
   else if(y===5)name="polished_deepslate";
   else if(name==="glass")name="tinted_glass";
   else if((x===0||x===14)?[0,4,8,10,14,18].includes(z):[0,4,5,9,10,14].includes(x))name="polished_deepslate";
   else if(y===4)name="gray_concrete";
  }
  // Two repeated interior portals; preserve original open gaps and signs.
  else if(y>=1&&y<=4&&[5,13].includes(z)){
   if(name!=="air"&&y===4)name="polished_deepslate";
   else if(name!=="air"&&[1,6,8,13].includes(x)&&y<=3)name="gray_concrete";
  }
  // Seating banks and luggage surfaces stay outside the safe aisles.
  else if(y===1&&[1,13].includes(x)&&[2,3,15,16].includes(z)){name="dark_oak_stairs";props=stair(x===1?"west":"east");}
  else if(y===1&&x===13&&[4,14].includes(z))name="polished_andesite";
  else if(y===3&&[1,13].includes(x)&&[2,3,15,16].includes(z)){name="dark_oak_slab";props=slab;}
  else if(y===1&&[1,13].includes(x)&&[6,12].includes(z))name="smooth_stone";
  else if(y===2&&[1,13].includes(x)&&[6,12].includes(z)){name="dark_oak_slab";props=slab;}
  else if(y===5&&[3,7,11].includes(x)&&[2,16].includes(z))name="ochre_froglight",props={axis:"y"};
  // Repeated crossbeams and a clear visual-anomaly strip at z=9.
  else if(y===5&&[4,8,10,14].includes(z)&&x>=1&&x<=13&&name==="air")name="polished_deepslate";
  else if(y===4&&[1,17].includes(z)&&x>=5&&x<=9)name="gray_concrete";
  // Raised longitudinal roof monitor. Original ceiling remains intact.
  else if(y===7){
   if(x===0||x===14||z===0||z===18)name="deepslate_tile_slab",props=slab;
   else if(x>=5&&x<=9&&z>=1&&z<=17)name=(x===5||x===9)&&[2,3,6,7,11,12,15,16].includes(z)?"tinted_glass":"gray_concrete";
   else if([4,14].includes(z)&&[1,13].includes(x))name="weathered_copper";
  }else if(y===8&&x>=5&&x<=9&&z>=1&&z<=17){
   name=x===5||x===9?"deepslate_tile_stairs":"deepslate_tiles";
   if(x===5||x===9)props=stair(x===5?"east":"west");
  }
  add(x,y,z,name,props);
 }
 const root={DataVersion:3955,size,palette,blocks,entities:[]};
 const bytes=[],byte=n=>bytes.push(n&255),int=n=>{byte(n>>>24);byte(n>>>16);byte(n>>>8);byte(n);};
 function utf(s){let a=[];for(const c of s){const cp=c.codePointAt(0);if(cp<128)a.push(cp);else if(cp<2048)a.push(192|(cp>>6),128|(cp&63));else if(cp<65536)a.push(224|(cp>>12),128|((cp>>6)&63),128|(cp&63));else throw Error("Non-BMP");}byte(a.length>>8);byte(a.length);for(const b of a)byte(b);}
 const type=v=>typeof v==="number"?3:typeof v==="string"?8:Array.isArray(v)?9:10;
 function value(v,t){if(t===3)int(v);else if(t===8)utf(v);else if(t===9){let sub=v.length?type(v[0]):10;byte(sub);int(v.length);for(const a of v){if(type(a)!==sub)throw Error("Mixed list");value(a,sub);}}else if(t===10){for(const [k,a] of Object.entries(v)){let sub=type(a);byte(sub);utf(k);value(a,sub);}byte(0);}else throw Error("NBT type");}
 byte(10);utf("");value(root,10);
 let gzip=[31,139,8,0,0,0,0,0,0,255],crc=0xffffffff;
 for(const v of bytes){crc^=v;for(let i=0;i<8;i++)crc=(crc>>>1)^((crc&1)?0xedb88320:0);}
 for(let p=0;p<bytes.length;){const n=Math.min(65535,bytes.length-p);gzip.push(p+n===bytes.length?1:0,n&255,n>>>8,(~n)&255,((~n)>>>8)&255);for(let i=0;i<n;i++)gzip.push(bytes[p+i]);p+=n;}
 for(const n of [(crc^0xffffffff)>>>0,bytes.length])for(let i=0;i<4;i++)gzip.push((n>>>(8*i))&255);
 return {gzip,root};
}
const target=fileURLToPath(new URL('../src/main/resources/data/whileaway/structure/repeated_waiting_hall_v2.nbt',import.meta.url));
const generated=Buffer.from(buildHallV2().gzip);
if(process.argv.includes('--check')){if(!readFileSync(target).equals(generated))throw Error('Hall revision differs');console.log('Hall revision reproducibility PASS');}else writeFileSync(target,generated);
