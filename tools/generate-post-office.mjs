import {readFileSync,writeFileSync} from 'node:fs';
function buildPost(){
 const size=[15,10,15],palette=[],idx=new Map(),blocks=[];
 function add(x,y,z,name,properties,nbt){const s={Name:"minecraft:"+name};if(properties)s.Properties=properties;const key=JSON.stringify(s);if(!idx.has(key)){idx.set(key,palette.length);palette.push(s);}const v={pos:[x,y,z],state:idx.get(key)};if(nbt)v.nbt=nbt;blocks.push(v);}
 const signs=new Map();
 function sign(x,z,facing,lines){signs.set(`${x},2,${z}`,{properties:{facing,waterlogged:"false"},nbt:{id:"minecraft:sign",front_text:{messages:lines.map(text=>JSON.stringify({text})),color:"black"}}});}
 sign(3,1,"south",["08","우편 분류소","POST","SORTING"]);
 sign(1,5,"east",["B-08","ACCEPTED 03","19:25","접수 3"]);
 sign(13,10,"west",["B-08","RECEIPTS 02","20:15","수령증 2"]);
 const slab={type:"bottom",waterlogged:"false"};
 const stair=facing=>({facing,half:"bottom",shape:"straight",waterlogged:"false"});
 const vertical={axis:"y"};
 for(let y=0;y<10;y++)for(let z=0;z<15;z++)for(let x=0;x<15;x++){
  const sg=signs.get(`${x},${y},${z}`);if(sg){add(x,y,z,"oak_wall_sign",sg.properties,sg.nbt);continue;}
  let n="air",p;
  const boundary=x===0||x===14||z===0||z===14;
  const aisle=x>=6&&x<=8;
  if(y===0)n=aisle?"polished_andesite":(x+z)%9===0?"cracked_stone_bricks":(z<6?"smooth_stone":"polished_deepslate");
  else if(y<=5&&boundary){
   const door=(z===0||z===14)&&aisle&&y<=3;
   if(!door){
    const pier=(x===0||x===14)?[0,4,9,14].includes(z):[0,4,10,14].includes(x);
    const window=(x===0||x===14)?[2,3,7,8,12,13].includes(z):[2,3,11,12].includes(x);
    if(y===1)n="stone_bricks";
    else if(y===5)n="polished_deepslate";
    else if(pier)n="stripped_dark_oak_log",p=vertical;
    else if(window&&(y===2||y===3))n="glass";
    else if(y===4)n="chiseled_stone_bricks";
    else n=(x+z)%11===0?"mud_bricks":"bricks";
   }
  }else if(y===6)n="dark_oak_planks";
  else if(y>=7){
   // Two pitched roof slopes and a raised ridge. The gable ends are filled.
   const rise=Math.min(x,14-x),roof=7+Math.min(2,Math.floor(rise/3));
   if(y===roof){
    if(y===9)n="deepslate_tiles";
    else n="deepslate_tile_stairs",p=stair(x<7?"east":"west");
   }else if(y<roof&&(z===0||z===14))n="dark_oak_planks";
   if(y===7&&(z===0||z===14)&&x>=6&&x<=8)n="weathered_cut_copper";
  }else if(y===4&&[3,7,11].includes(z))n=x===7?"sea_lantern":"stripped_spruce_log",p=x===7?undefined:{axis:"x"};
  else if(y===1&&z===4&&[2,3,4,10,11,12].includes(x))n="smooth_stone";
  else if(y===2&&z===4&&[2,12].includes(x))n="flower_pot";
  else if(y===1&&[1,13].includes(x)&&[2,3,6,8,9,11,12,13].includes(z))n="barrel";
  else if(y===2&&[1,13].includes(x)&&[6,8,9,11,12].includes(z))n="bookshelf";
  else if(y===3&&[1,13].includes(x)&&[6,8,9,11,12].includes(z))n="spruce_slab",p=slab;
  else if(y===1&&[3,11].includes(x)&&[8,11].includes(z))n="spruce_stairs",p=stair(x===3?"east":"west");
  else if(y===1&&x===4&&z===9)n="cartography_table";
  else if(y===1&&x===10&&z===10)n="crafting_table";
  else if(y===1&&[2,12].includes(x)&&z===13)n="hay_block",p={axis:"y"};
  add(x,y,z,n,p);
 }
 return {DataVersion:3955,size,palette,blocks,entities:[]};
}
function pack(root){
 const bytes=[],byte=n=>bytes.push(n&255),int=n=>{byte(n>>>24);byte(n>>>16);byte(n>>>8);byte(n);};
 function utf(s){let a=[];for(const c of s){const cp=c.codePointAt(0);if(cp<128)a.push(cp);else if(cp<2048)a.push(192|(cp>>6),128|(cp&63));else if(cp<65536)a.push(224|(cp>>12),128|((cp>>6)&63),128|(cp&63));else throw Error("Non-BMP");}byte(a.length>>8);byte(a.length);for(const b of a)byte(b);}
 const type=v=>typeof v==="number"?3:typeof v==="string"?8:Array.isArray(v)?9:10;
 function value(v,t){if(t===3)int(v);else if(t===8)utf(v);else if(t===9){let sub=v.length?type(v[0]):10;byte(sub);int(v.length);for(const a of v){if(type(a)!==sub)throw Error("Mixed list");value(a,sub);}}else if(t===10){for(const [k,a] of Object.entries(v)){let sub=type(a);byte(sub);utf(k);value(a,sub);}byte(0);}else throw Error("NBT type");}
 byte(10);utf("");value(root,10);let gzip=[31,139,8,0,0,0,0,0,0,255],crc=0xffffffff;
 for(const v of bytes){crc^=v;for(let i=0;i<8;i++)crc=(crc>>>1)^((crc&1)?0xedb88320:0);}
 for(let p=0;p<bytes.length;){const n=Math.min(65535,bytes.length-p);gzip.push(p+n===bytes.length?1:0,n&255,n>>>8,(~n)&255,(~n)>>>8&255);for(let i=0;i<n;i++)gzip.push(bytes[p+i]);p+=n;}
 for(const n of [(crc^0xffffffff)>>>0,bytes.length])for(let i=0;i<4;i++)gzip.push((n>>>(8*i))&255);return gzip;
}
const p=new URL('../src/main/resources/data/whileaway/structure/post_sorting_office.nbt',import.meta.url);
const bytes=Buffer.from(pack(buildPost()));
if(process.argv.includes('--check')){if(!readFileSync(p).equals(bytes))throw Error('Post office differs');console.log('Post office reproducibility PASS');}else writeFileSync(p,bytes);
