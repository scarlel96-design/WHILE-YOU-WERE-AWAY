import {readFileSync,writeFileSync} from 'node:fs';
function buildTransfer(){
 const size=[15,9,13],palette=[],idx=new Map(),blocks=[];
 const add=(x,y,z,name,properties,nbt)=>{const s={Name:"minecraft:"+name};if(properties)s.Properties=properties;const k=JSON.stringify(s);if(!idx.has(k)){idx.set(k,palette.length);palette.push(s);}const b={pos:[x,y,z],state:idx.get(k)};if(nbt)b.nbt=nbt;blocks.push(b);};
 const signs=new Map();
 function sign(x,z,facing,lines){signs.set(`${x},2,${z}`,{properties:{facing,waterlogged:"false"},nbt:{id:"minecraft:sign",front_text:{messages:lines.map(text=>JSON.stringify({text})),color:"black"}}});}
 sign(3,1,"south",["T-05","인계 연락소","TRANSFER","OFFICE"]);
 sign(1,4,"east",["T-05","ROUTE B","INTAKE 4","인계 4"]);
 sign(13,5,"west",["T-05","BATCH T5","HOLD 2","보류 2"]);
 sign(1,10,"east",["T-05","BATCH T5","DEST UNSET","목적지 미기입"]);
 const stair=facing=>({facing,half:"bottom",shape:"straight",waterlogged:"false"});
 const slab={type:"bottom",waterlogged:"false"};
 for(let y=0;y<9;y++)for(let z=0;z<13;z++)for(let x=0;x<15;x++){
  const sg=signs.get(`${x},${y},${z}`);if(sg){add(x,y,z,"oak_wall_sign",sg.properties,sg.nbt);continue;}
  let n="air",p;const edge=x===0||x===14||z===0||z===12,aisle=x>=6&&x<=8;
  if(y===0)n=aisle?"polished_andesite":([5,9].includes(x)?"blue_terracotta":(x+z)%9===0?"cracked_stone_bricks":"stone_bricks");
  else if(y<=4&&edge){if(!((z===0||z===12)&&aisle&&y<=3)){
    if(y===1)n="polished_deepslate";
    else if(y===4)n="stripped_dark_oak_log",p={axis:z===0||z===12?"x":"z"};
    else if((x===0||x===14?[0,3,6,9,12].includes(z):[0,4,10,14].includes(x)))n="stripped_dark_oak_log",p={axis:"y"};
    else if(y===3&&(x===0||x===14?[2,5,8,11].includes(z):[2,5,9,12].includes(x)))n="glass";
    else n=(x+z)%7===0?"cracked_stone_bricks":"bricks";
  }}else if(y===5)n="dark_oak_planks";
  else if(y>=6){const inset=Math.min(z,12-z),roof=inset>=4?8:inset>=2?7:6;
   if(y===roof){n=inset>=4?"deepslate_tile_slab":"deepslate_tile_stairs";p=inset>=4?slab:stair(z<6?"south":"north");}
   else if(y<roof&&(x===0||x===14))n="dark_oak_planks";
  }else if(y===4&&[3,6,9].includes(z))n=[3,7,11].includes(x)?"sea_lantern":"stripped_dark_oak_log",p=[3,7,11].includes(x)?undefined:{axis:"x"};
  else if(y===1&&[2,12].includes(x)&&[7,8,9].includes(z))n="spruce_stairs",p=stair(x===2?"west":"east");
  else if(y===1&&x===11&&[3,4,5].includes(z))n="smooth_stone";
  else if(y===1&&x===3&&[3,4].includes(z))n="barrel",p={facing:"up",open:"false"};
  else if(y===1&&x===4&&z===3)n="cartography_table";
  else if(y===1&&x===4&&z===4)n="lectern",p={facing:"east",has_book:"false",powered:"false"};
  else if(y===1&&[5,9].includes(x)&&[2,10].includes(z))n="blue_terracotta";
  else if(y===1&&x===12&&z===10)n="barrel",p={facing:"up",open:"false"};
  else if(y===1&&x===3&&z===11)n="smooth_stone";
  else if(y===2&&x===3&&z===11)n="lantern",p={hanging:"false",waterlogged:"false"};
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
const p=new URL('../src/main/resources/data/whileaway/structure/transfer_station.nbt',import.meta.url);
const bytes=Buffer.from(pack(buildTransfer()));
if(process.argv.includes('--check')){if(!readFileSync(p).equals(bytes))throw Error('Transfer station differs');console.log('Transfer station reproducibility PASS');}else writeFileSync(p,bytes);
