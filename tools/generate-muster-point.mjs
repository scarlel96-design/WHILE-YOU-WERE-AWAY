import {readFileSync,writeFileSync} from 'node:fs';
function buildMuster(){
 const size=[13,8,15],palette=[],idx=new Map(),blocks=[];
 const add=(x,y,z,name,properties,nbt)=>{const s={Name:"minecraft:"+name};if(properties)s.Properties=properties;const k=JSON.stringify(s);if(!idx.has(k)){idx.set(k,palette.length);palette.push(s);}const b={pos:[x,y,z],state:idx.get(k)};if(nbt)b.nbt=nbt;blocks.push(b);};
 const signs=new Map();
 function sign(x,z,facing,lines){signs.set(`${x},2,${z}`,{properties:{facing,waterlogged:"false"},nbt:{id:"minecraft:sign",front_text:{messages:lines.map(text=>JSON.stringify({text})),color:"black"}}});}
 sign(3,1,"south",["E-02","대피 집결소","MUSTER","POINT"]);
 sign(1,3,"east",["E-02","OPEN 18:35","ROUTE B","집결 개시"]);
 sign(11,5,"west",["E-02","BATCH E2","ENTRY 9","접수 9"]);
 sign(1,11,"east",["E-02","BATCH E2","EXIT 6","출발 6"]);
 const stair=facing=>({facing,half:"bottom",shape:"straight",waterlogged:"false"});
 const slab={type:"bottom",waterlogged:"false"};
 for(let y=0;y<8;y++)for(let z=0;z<15;z++)for(let x=0;x<13;x++){
  const sg=signs.get(`${x},${y},${z}`);if(sg){add(x,y,z,"oak_wall_sign",sg.properties,sg.nbt);continue;}
  let n="air",p;
  const edge=x===0||x===12||z===0||z===14,aisle=x>=5&&x<=7;
  if(y===0)n=aisle?"polished_andesite":([4,8].includes(x)?"yellow_terracotta":(x+z)%7===0?"cracked_stone_bricks":"stone_bricks");
  else if(y<=4&&edge){
   if(!((z===0||z===14)&&aisle&&y<=3)){
    if(y===1)n="polished_deepslate";
    else if(y===4)n="stripped_spruce_log",p={axis:z===0||z===14?"x":"z"};
    else if((x===0||x===12?[0,4,8,12,14].includes(z):[0,3,9,12].includes(x)))n="stripped_spruce_log",p={axis:"y"};
    else if(y===3&&(x===0||x===12?[2,6,10,13].includes(z):[2,10].includes(x)))n="glass";
    else n=(x+z)%6===0?"cracked_stone_bricks":"light_gray_terracotta";
   }
  }else if(y===5)n="spruce_planks";
  else if(y>=6){
   const inset=Math.min(x,12-x),roof=inset>=3?7:6;
   if(y===roof){n=inset>=3?"deepslate_tile_slab":"deepslate_tile_stairs";p=inset>=3?slab:stair(x<6?"east":"west");}
   else if(y<roof&&(z===0||z===14))n="dark_oak_planks";
  }else if(y===4&&[3,7,11].includes(z))n=[2,6,10].includes(x)?"sea_lantern":"stripped_spruce_log",p=[2,6,10].includes(x)?undefined:{axis:"x"};
  else if(y===1&&[2,10].includes(x)&&[7,8,9,10].includes(z))n="spruce_stairs",p=stair(x===2?"west":"east");
  else if(y===1&&x===10&&[3,4,5].includes(z))n="smooth_stone";
  else if(y===1&&x===2&&[2,3].includes(z))n="barrel",p={facing:"up",open:"false"};
  else if(y===1&&x===3&&z===3)n="cartography_table";
  else if(y===1&&x===3&&z===4)n="lectern",p={facing:"east",has_book:"false",powered:"false"};
  else if(y===1&&x===10&&z===12)n="barrel",p={facing:"up",open:"false"};
  else if(y===1&&x===2&&z===12)n="smooth_stone";
  else if(y===2&&x===2&&z===12)n="lantern",p={hanging:"false",waterlogged:"false"};
  // Yellow threshold markers stand beside, never in, the clear through route.
  else if(y===1&&[4,8].includes(x)&&[2,12].includes(z))n="yellow_terracotta";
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
const p=new URL('../src/main/resources/data/whileaway/structure/muster_point.nbt',import.meta.url);
const bytes=Buffer.from(pack(buildMuster()));
if(process.argv.includes('--check')){if(!readFileSync(p).equals(bytes))throw Error('Muster point differs');console.log('Muster point reproducibility PASS');}else writeFileSync(p,bytes);
