import {readFileSync,writeFileSync} from 'node:fs';
function buildWaterworks(){
 const size=[11,8,11],palette=[],idx=new Map(),blocks=[];
 function add(x,y,z,name,properties,nbt){const s={Name:"minecraft:"+name};if(properties)s.Properties=properties;const key=JSON.stringify(s);if(!idx.has(key)){idx.set(key,palette.length);palette.push(s);}const v={pos:[x,y,z],state:idx.get(key)};if(nbt)v.nbt=nbt;blocks.push(v);}
 const signs=new Map();
 function sign(x,z,facing,lines){signs.set(`${x},2,${z}`,{properties:{facing,waterlogged:"false"},nbt:{id:"minecraft:sign",front_text:{messages:lines.map(text=>JSON.stringify({text})),color:"black"}}});}
 sign(2,1,"south",["W-03","용수 관리소","WATER","WORKS"]);
 sign(1,3,"east",["W-03","INLET 3","06:20","유입 3"]);
 sign(9,7,"west",["W-03","OUTLET 1","06:20","배출 1"]);
 const stair=facing=>({facing,half:"bottom",shape:"straight",waterlogged:"false"});
 for(let y=0;y<8;y++)for(let z=0;z<11;z++)for(let x=0;x<11;x++){
  const sg=signs.get(`${x},${y},${z}`);if(sg){add(x,y,z,"oak_wall_sign",sg.properties,sg.nbt);continue;}
  let n="air",p;const boundary=x===0||x===10||z===0||z===10,aisle=x>=4&&x<=6;
  if(y===0)n=aisle?"polished_andesite":(x+z)%5===0?"mossy_stone_bricks":"stone_bricks";
  else if(y===1&&((x===2&&z===4)||(x===8&&z===6)))n="water_cauldron",p={level:x===2?"1":"3"};
  else if(y<=4&&boundary){
   if(!((z===0||z===10)&&aisle&&y<=3)){
    if(y===1)n="mossy_cobblestone";
    else if(y===4)n="cut_copper";
    else if((x===0||x===10?[0,3,7,10].includes(z):[0,3,7,10].includes(x)))n="stripped_dark_oak_log",p={axis:"y"};
    else if(y===3&&(x===0||x===10?[2,5,8].includes(z):[2,8].includes(x)))n="glass";
    else n=(x+z)%7===0?"cracked_stone_bricks":"stone_bricks";
   }
  }else if(y===5)n="spruce_planks";
  else if(y>=6){
   const roof=Math.min(x,10-x)>=2?7:6;
   if(y===roof){n=y===7?"weathered_cut_copper":"deepslate_tile_stairs";if(y===6)p=stair(x<5?"east":"west");}
   else if(y<roof&&(z===0||z===10))n="spruce_planks";
  }else if(y===4&&[2,5,8].includes(z))n=x===5?"sea_lantern":"stripped_spruce_log",p=x===5?undefined:{axis:"x"};
  else if(y===1&&[1,9].includes(x)&&[2,5,8].includes(z))n="barrel";
  else if(y===1&&x===2&&z===7)n="crafting_table";
  else if(y===1&&x===8&&z===3)n="smooth_stone";
  else if(y===2&&((x===2&&z===3)||(x===8&&z===7)))n="iron_bars";
  else if(y===1&&[2,8].includes(x)&&[2,8].includes(z))n="spruce_stairs",p=stair(x===2?"east":"west");
  add(x,y,z,n,p);
 }
 return {DataVersion:3955,size,palette,blocks,entities:[]};
}
function pack(root){
 const bytes=[],byte=n=>bytes.push(n&255),int=n=>{byte(n>>>24);byte(n>>>16);byte(n>>>8);byte(n);};
 function utf(s){let a=[];for(const c of s){const cp=c.codePointAt(0);if(cp<128)a.push(cp);else if(cp<2048)a.push(192|(cp>>6),128|(cp&63));else if(cp<65536)a.push(224|(cp>>12),128|(cp>>6&63),128|(cp&63));else throw Error("Non-BMP");}byte(a.length>>8);byte(a.length);for(const b of a)byte(b);}
 const type=v=>typeof v==="number"?3:typeof v==="string"?8:Array.isArray(v)?9:10;
 function value(v,t){if(t===3)int(v);else if(t===8)utf(v);else if(t===9){let sub=v.length?type(v[0]):10;byte(sub);int(v.length);for(const a of v){if(type(a)!==sub)throw Error("Mixed list");value(a,sub);}}else if(t===10){for(const [k,a] of Object.entries(v)){let sub=type(a);byte(sub);utf(k);value(a,sub);}byte(0);}else throw Error("NBT type");}
 byte(10);utf("");value(root,10);let gzip=[31,139,8,0,0,0,0,0,0,255],crc=0xffffffff;
 for(const v of bytes){crc^=v;for(let i=0;i<8;i++)crc=(crc>>>1)^((crc&1)?0xedb88320:0);}
 for(let p=0;p<bytes.length;){const n=Math.min(65535,bytes.length-p);gzip.push(p+n===bytes.length?1:0,n&255,n>>>8,(~n)&255,(~n)>>>8&255);for(let i=0;i<n;i++)gzip.push(bytes[p+i]);p+=n;}
 for(const n of [(crc^0xffffffff)>>>0,bytes.length])for(let i=0;i<4;i++)gzip.push((n>>>(8*i))&255);return gzip;
}
const p=new URL('../src/main/resources/data/whileaway/structure/waterworks.nbt',import.meta.url);
const bytes=Buffer.from(pack(buildWaterworks()));
if(process.argv.includes('--check')){if(!readFileSync(p).equals(bytes))throw Error('Waterworks differs');console.log('Waterworks reproducibility PASS');}else writeFileSync(p,bytes);
