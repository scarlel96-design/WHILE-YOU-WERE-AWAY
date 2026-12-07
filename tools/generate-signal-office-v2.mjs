import { readFileSync, writeFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
function buildOfficeV2(){
 const size=[19,10,17],palette=[],index=new Map(),cells=new Map();
 function put(x,y,z,name,properties,nbt){if(x<0||x>=19||y<0||y>=10||z<0||z>=17)throw Error("bounds");const s={Name:name.includes(":")?name:"minecraft:"+name};if(properties)s.Properties=properties;const k=JSON.stringify(s);if(!index.has(k)){index.set(k,palette.length);palette.push(s);}const v={pos:[x,y,z],state:index.get(k)};if(nbt)v.nbt=nbt;cells.set(`${x},${y},${z}`,v);}
 function box(x0,x1,y0,y1,z0,z1,name,props){for(let x=x0;x<=x1;x++)for(let y=y0;y<=y1;y++)for(let z=z0;z<=z1;z++)put(x,y,z,name,props);}
 const stair=facing=>({facing,half:"bottom",shape:"straight",waterlogged:"false"}),slab={type:"bottom",waterlogged:"false"};
 box(2,8,0,0,4,12,"stone_bricks");box(2,8,1,4,4,12,"bricks");box(3,7,1,4,5,11,"air");
 box(4,5,1,3,4,4,"air");box(4,6,0,0,1,3,"gravel");
 for(let x of [2,8]){
  for(let z of [4,12])box(x,x,1,4,z,z,"stripped_spruce_log",{axis:"y"});
  for(let z of [7,8])put(x,3,z,"glass_pane",{north:"true",south:"true",east:"false",west:"false",waterlogged:"false"});
 }
 for(let x=1;x<=9;x++){
  let y=5+Math.min(x-1,9-x,3);
  for(let z=3;z<=13;z++)put(x,y,z,"dark_oak_stairs",stair(x<5?"east":"west"));
  for(let z of [4,12])for(let j=5;j<y;j++)put(x,j,z,"bricks");
 }
 put(7,1,10,"crafting_table");put(3,1,10,"barrel",{facing:"up",open:"false"});put(6,1,11,"spruce_stairs",stair("north"));
 box(3,7,5,5,9,9,"stripped_spruce_log",{axis:"x"});put(5,4,9,"lantern",{hanging:"true",waterlogged:"false"});
 put(7,1,6,"weathered_copper_bulb",{lit:"false",powered:"false"});put(6,1,6,"lever",{face:"floor",facing:"east",powered:"false"});
 put(3,1,6,"oak_sign",{rotation:"0",waterlogged:"false"},{id:"minecraft:sign",front_text:{messages:["S-04","구내 신호표","저녁 순회","복귀 확인"].map(text=>'{"text": '+JSON.stringify(text)+'}'),color:"black"}});
 for(let x of [12,14])for(let z=0;z<17;z++){put(x,0,z,"gravel");if(![5,6,13].includes(z))put(x,1,z,"rail",{shape:"north_south",waterlogged:"false"});}
 for(let x of [10,16]){put(x,0,8,"stone_bricks");box(x,x,1,5,8,8,"stripped_dark_oak_log",{axis:"y"});}
 for(let n=0;n<7;n++)put(10+n,6,8,"whileaway:rail_memory_beam",{facing:"east",segment:String(n)});
 // Weathered masonry, recessed trim, roof ridge, restrained interior fittings.
 for(let x=2;x<=8;x++)for(let z=4;z<=12;z++)if(x===2||x===8||z===4||z===12)put(x,0,z,(x+z)%5===0?"mossy_stone_bricks":"stone_bricks");
 for(let x of [2,8])for(let z of [5,6,9,10,11]){
  put(x,1,z,(x+z)%3===0?"cracked_stone_bricks":"stone_bricks");
  if([6,10].includes(z)){put(x,2,z,"stripped_spruce_log",{axis:"y"});put(x,3,z,"stripped_spruce_log",{axis:"y"});}
  put(x,4,z,"stripped_dark_oak_log",{axis:"z"});
 }
 for(let x of [3,6,7])for(let z of [4,12]){put(x,1,z,"stone_bricks");put(x,4,z,"stripped_dark_oak_log",{axis:"x"});}
 for(let x of [3,7])for(let z of [4,12])put(x,3,z,"glass_pane",{north:"false",south:"false",east:"true",west:"true",waterlogged:"false"});
 for(let x=1;x<=9;x++){
  let y=5+Math.min(x-1,9-x,3);
  for(let z=3;z<=13;z++)put(x,y,z,x===4||x===5||x===6?"dark_oak_planks":(z===3||z===13?"deepslate_tile_stairs":"dark_oak_stairs"),x>=4&&x<=6?undefined:stair(x<5?"east":"west"));
 }
 for(let z=3;z<=13;z++)put(5,9,z,"deepslate_tile_slab",slab);
 for(let x of [3,7]){put(x,3,10,"spruce_slab",slab);put(x,3,11,"spruce_slab",slab);}
 put(3,1,8,"spruce_stairs",stair("west"));put(3,1,9,"spruce_stairs",stair("west"));
 put(7,1,8,"polished_andesite");put(7,2,8,"weathered_copper");put(7,1,9,"gray_carpet");
 for(let x of [10,16]){put(x,1,8,"polished_deepslate");put(x,2,8,"stripped_dark_oak_log",{axis:"y"});}
 // Avoid explicit air outside the original building; preserve the terrain between tracks.
 const blocks=[...cells.values()],root={DataVersion:3955,size,palette,blocks,entities:[]};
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
const target=fileURLToPath(new URL('../src/main/resources/data/whileaway/structure/rail_signal_office_v2.nbt',import.meta.url));
const generated=Buffer.from(buildOfficeV2().gzip);
if(process.argv.includes('--check')){if(!readFileSync(target).equals(generated))throw Error('Office revision differs');console.log('Office revision reproducibility PASS');}else writeFileSync(target,generated);
