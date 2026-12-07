import { readFileSync, writeFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
function buildShelterV2(){
 const size=[9,8,11],palette=[],idx=new Map(),blocks=[];
 function add(x,y,z,name,properties,nbt){const s={Name:"minecraft:"+name};if(properties)s.Properties=properties;const key=JSON.stringify(s);if(!idx.has(key)){idx.set(key,palette.length);palette.push(s);}const v={pos:[x,y,z],state:idx.get(key)};if(nbt)v.nbt=nbt;blocks.push(v);}
 const signs=new Map();
 function sign(x,y,z,facing,lines){signs.set(`${x},${y},${z}`,{properties:{facing,waterlogged:"false"},nbt:{id:"minecraft:sign",front_text:{messages:lines.map(text=>JSON.stringify({text})),color:"black"}}});}
 sign(2,2,1,"south",["04","귀환 휴게소","RETURN SHELTER",""]);
 sign(1,2,7,"east",["03","06:10","CHECK PENDING","확인 보류"]);
 sign(7,2,7,"west",["03","06:10","NOT VERIFIED","미확인"]);
 const stair=(facing)=>({facing,half:"bottom",shape:"straight",waterlogged:"false"});
 const slab={type:"bottom",waterlogged:"false"};
 const pane=(x)=>({north:"true",south:"true",east:"false",west:"false",waterlogged:"false"});
 for(let y=0;y<size[1];y++)for(let z=0;z<size[2];z++)for(let x=0;x<size[0];x++){
  const sg=signs.get(`${x},${y},${z}`);if(sg){add(x,y,z,"oak_wall_sign",sg.properties,sg.nbt);continue;}
  let name="air",props;
  const edge=x===0||x===8||z===0||z===10;
  const roof=4+Math.min(x,8-x,3);
  if(y===0)name=x>=3&&x<=5?"polished_andesite":(edge?"stone_bricks":((z===2||z===8)?"dark_oak_planks":"spruce_planks"));
  else if(y===roof){
   if(x<=2||x>=6){name=(z===0||z===10)?"deepslate_tile_stairs":"dark_oak_stairs";props=stair(x<4?"east":"west");}
   else name=(z===0||z===10)?"deepslate_tiles":"dark_oak_planks";
  }
  else if(y>4&&y<roof&&(z===0||z===10))name=x===4?"stripped_spruce_log":"spruce_planks",props=x===4?{axis:"y"}:undefined;
  else if(y===4&&y<roof&&(z===0||z===10))name="stripped_dark_oak_log",props={axis:"x"};
  else if(y===4&&y<roof&&[2,5,8].includes(z))name=x===4?"sea_lantern":"stripped_spruce_log",props=x===4?undefined:{axis:"x"};
  else if(y<=3&&edge){
   if((z===0||z===10)&&x>=3&&x<=5)name="air";
   else if(y===1)name=(x+z)%7===0?"mossy_stone_bricks":(x+z)%5===0?"cracked_stone_bricks":"stone_bricks";
   else if((x===0||x===8)&&[2,5,8].includes(z)||[0,8].includes(x)&&[0,10].includes(z))name="stripped_spruce_log",props={axis:"y"};
   else if((x===0||x===8)&&[3,4,6,7].includes(z)&&!([6,7].includes(z)&&y===2))name="glass";
   else if((z===0||z===10)&&[1,7].includes(x))name="glass";
   else name="spruce_planks";
  }
  else if(y===1&&x===1&&z===2)name="crafting_table";
  else if(y===1&&x===7&&z===2)name="furnace";
  else if(y===1&&x===1&&z===4)name="barrel",props={facing:"up",open:"false"};
  else if(y===1&&x===7&&z===4)name="barrel",props={facing:"up",open:"false"};
  else if(y===1&&[1,7].includes(x)&&[8,9].includes(z))name="spruce_stairs",props=stair(x===1?"west":"east");
  else if(y===1&&[2,6].includes(x)&&[8,9].includes(z))name="spruce_slab",props=slab;
  else if(y===1&&[2,6].includes(x)&&z===5)name="dark_oak_fence",props={north:"false",east:"false",south:"false",west:"false",waterlogged:"false"};
  else if(y===2&&[2,6].includes(x)&&z===5)name="spruce_slab",props=slab;
  else if(y===1&&[2,6].includes(x)&&z===3)name="gray_carpet";
  else if(y===3&&[1,7].includes(x)&&z===2)name="spruce_slab",props=slab;
  else if(y===3&&[1,7].includes(x)&&z===4)name="spruce_slab",props=slab;
  else if(y===2&&[1,7].includes(x)&&z===6)name="lantern",props={hanging:"false",waterlogged:"false"};
  else if(y===1&&[1,7].includes(x)&&z===6)name="spruce_planks";
  add(x,y,z,name,props);
 }
 const root={DataVersion:3955,size,palette,blocks,entities:[]};
 const bytes=[],byte=n=>bytes.push(n&255),int=n=>{byte(n>>>24);byte(n>>>16);byte(n>>>8);byte(n);};
 function utf(s){let a=[];for(const c of s){const cp=c.codePointAt(0);if(cp<128)a.push(cp);else if(cp<2048)a.push(192|(cp>>6),128|(cp&63));else if(cp<65536)a.push(224|(cp>>12),128|((cp>>6)&63),128|(cp&63));else throw Error("Non-BMP");}if(a.length>65535)throw Error("Long string");byte(a.length>>8);byte(a.length);for(const b of a)byte(b);}
 const type=v=>typeof v==="number"?3:typeof v==="string"?8:Array.isArray(v)?9:10;
 function value(v,t){if(t===3)int(v);else if(t===8)utf(v);else if(t===9){let sub=v.length?type(v[0]):10;byte(sub);int(v.length);for(const a of v){if(type(a)!==sub)throw Error("Mixed list");value(a,sub);}}else if(t===10){for(const [k,a] of Object.entries(v)){let sub=type(a);byte(sub);utf(k);value(a,sub);}byte(0);}else throw Error("NBT type");}
 byte(10);utf("");value(root,10);
 let gzip=[31,139,8,0,0,0,0,0,0,255],crc=0xffffffff;
 for(const v of bytes){crc^=v;for(let i=0;i<8;i++)crc=(crc>>>1)^((crc&1)?0xedb88320:0);}
 for(let p=0;p<bytes.length;){const n=Math.min(65535,bytes.length-p);gzip.push(p+n===bytes.length?1:0,n&255,n>>>8,(~n)&255,((~n)>>>8)&255);for(let i=0;i<n;i++)gzip.push(bytes[p+i]);p+=n;}
 for(const n of [(crc^0xffffffff)>>>0,bytes.length])for(let i=0;i<4;i++)gzip.push((n>>>(8*i))&255);
 return {gzip,root};
}
const target=fileURLToPath(new URL('../src/main/resources/data/whileaway/structure/return_shelter_v2.nbt',import.meta.url));
const generated=Buffer.from(buildShelterV2().gzip);
if(process.argv.includes('--check')){if(!readFileSync(target).equals(generated))throw Error('Shelter revision differs');console.log('Shelter revision reproducibility PASS');}else writeFileSync(target,generated);
