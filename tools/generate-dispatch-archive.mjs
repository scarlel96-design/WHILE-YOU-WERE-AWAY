import { readFileSync, writeFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
function buildArchive(){
 const size=[13,8,13],palette=[],idx=new Map(),blocks=[];
 function add(x,y,z,name,properties,nbt){const s={Name:"minecraft:"+name};if(properties)s.Properties=properties;const key=JSON.stringify(s);if(!idx.has(key)){idx.set(key,palette.length);palette.push(s);}const v={pos:[x,y,z],state:idx.get(key)};if(nbt)v.nbt=nbt;blocks.push(v);}
 const signs=new Map();
 function sign(x,z,facing,lines){signs.set(`${x},2,${z}`,{properties:{facing,waterlogged:"false"},nbt:{id:"minecraft:sign",front_text:{messages:lines.map(text=>JSON.stringify({text})),color:"black"}}});}
 sign(1,5,"east",["06","22:40","DEPARTED 01","출발 1"]);
 sign(11,5,"west",["06","22:40","ARRIVED 00","도착 0"]);
 sign(3,1,"south",["06","운행 기록소","DISPATCH","ARCHIVE"]);
 const stair=facing=>({facing,half:"bottom",shape:"straight",waterlogged:"false"}),slab={type:"bottom",waterlogged:"false"};
 for(let y=0;y<8;y++)for(let z=0;z<13;z++)for(let x=0;x<13;x++){
  const sg=signs.get(`${x},${y},${z}`);if(sg){add(x,y,z,"oak_wall_sign",sg.properties,sg.nbt);continue;}
  let n="air",p;
  if(y===0)n=x>=5&&x<=7?"polished_andesite":(x+z)%7===0?"cracked_stone_bricks":"stone_bricks";
  else if(y<=4&&(x===0||x===12||z===0||z===12)){
   if(!((z===0||z===12)&&x>=5&&x<=7&&y<=3)){
    n=y===1?"polished_deepslate":(x===0||x===12)&&[2,8,10].includes(z)||[0,12].includes(z)&&[2,10].includes(x)?"stripped_spruce_log":y===4?"polished_deepslate":(x===0||x===12)&&[3,9].includes(z)&&[2,3].includes(y)?"tinted_glass":"bricks";
    if(n==="stripped_spruce_log")p={axis:"y"};
   }
  }else if(y===5)n="dark_oak_planks";
  else if(y===6&&([0,12].includes(x)||[0,12].includes(z))){n="deepslate_tile_slab";p=slab;}
  else if(y===6&&x>=4&&x<=8&&z>=1&&z<=11)n=[4,8].includes(x)&&[3,4,8,9].includes(z)?"tinted_glass":"gray_concrete";
  else if(y===7&&x>=4&&x<=8&&z>=1&&z<=11){n=[4,8].includes(x)?"deepslate_tile_stairs":"deepslate_tiles";if([4,8].includes(x))p=stair(x===4?"east":"west");}
  else if(y===4&&[3,9].includes(z)){n=x===6?"sea_lantern":"stripped_dark_oak_log";if(x!==6)p={axis:"x"};}
  else if(y===1&&[3,9].includes(x)&&z===9){n="weathered_copper_bulb";p={lit:"false",powered:"false"};}
  else if(y===1&&[3,9].includes(x)&&z===8){n="lever";p={face:"floor",facing:"south",powered:"false"};}
  else if(y===1&&[2,4,8,10].includes(x)&&z===9)n="polished_deepslate";
  else if(y===2&&[2,4,8,10].includes(x)&&z===9)n="weathered_cut_copper";
  else if(y===1&&[2,10].includes(x)&&[2,3].includes(z))n="barrel";
  else if(y===1&&x===2&&z===7)n="crafting_table";
  else if(y===1&&[1,11].includes(x)&&[7,8].includes(z)){n="spruce_stairs";p=stair(x===1?"west":"east");}
  else if(y===3&&[1,11].includes(x)&&[2,3,7,8].includes(z)){n="spruce_slab";p=slab;}
  add(x,y,z,n,p);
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
const target=fileURLToPath(new URL('../src/main/resources/data/whileaway/structure/dispatch_archive.nbt',import.meta.url));
const generated=Buffer.from(buildArchive().gzip);
if(process.argv.includes('--check')){if(!readFileSync(target).equals(generated))throw Error('Archive differs');console.log('Archive reproducibility PASS');}else writeFileSync(target,generated);
