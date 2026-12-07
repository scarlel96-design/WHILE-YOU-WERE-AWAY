import { readFileSync, writeFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
function buildStationV2(){
 const size=[19,10,19],palette=[],idx=new Map(),cells=new Map();
 function put(x,y,z,name,properties,nbt){if(x<0||x>=19||y<0||y>=10||z<0||z>=19)throw Error("bounds");const s={Name:name.includes(":")?name:"minecraft:"+name};if(properties)s.Properties=properties;const key=JSON.stringify(s);if(!idx.has(key)){idx.set(key,palette.length);palette.push(s);}const v={pos:[x,y,z],state:idx.get(key)};if(nbt)v.nbt=nbt;cells.set(`${x},${y},${z}`,v);}
 const stair=facing=>({facing,half:"bottom",shape:"straight",waterlogged:"false"}),slab={type:"bottom",waterlogged:"false"};
 for(let x=0;x<19;x++)for(let z=0;z<19;z++){
  put(x,0,z,(x+z)%7?"stone_bricks":"mossy_stone_bricks");for(let y=1;y<9;y++)put(x,y,z,"air");
 }
 for(let x=2;x<=10;x++)for(let z=3;z<=15;z++){
  if(x===2||x===10||z===3||z===15)for(let y=1;y<=5;y++)put(x,y,z,y===1?[10,11,12].includes(z)?"cracked_stone_bricks":"stone_bricks":"bricks");
 }
 for(let x of [2,10]){
  for(let z of [3,9,15])for(let y=2;y<=5;y++)put(x,y,z,"stripped_spruce_log",{axis:"y"});
  for(let z of [6,7,11,12])for(let y of [3,4])put(x,y,z,"glass_pane",{north:"true",south:"true",east:"false",west:"false",waterlogged:"false"});
 }
 for(let x=1;x<=11;x++){
  let y=5+Math.min(x-1,11-x,4);
  for(let z=2;z<=16;z++)put(x,y,z,[5,6,7].includes(x)?"dark_oak_slab":"dark_oak_stairs",[5,6,7].includes(x)?slab:stair(x<6?"east":"west"));
  for(let z of [3,15])for(let up=6;up<y;up++)put(x,up,z,"bricks");
 }
 for(let z of [3,15])for(let y of [6,7])put(6,y,z,"glass_pane",{east:"true",west:"true",north:"false",south:"false",waterlogged:"false"});
 for(let z of [5,13])for(let x=3;x<=9;x++)put(x,6,z,"stripped_spruce_log",{axis:"x"});
 for(let z=0;z<19;z++)for(let x of [14,16])put(x,1,z,"rail",{shape:"north_south",waterlogged:"false"});
 for(let z of [2,9,16]){
  for(let y=1;y<=5;y++)put(12,y,z,"stripped_dark_oak_log",{axis:"y"});
  for(let x=12;x<19;x++)put(x,5,z,"stripped_dark_oak_log",{axis:"x"});
  put(13,4,z,"lantern",{hanging:"true",waterlogged:"false"});
 }
 for(let x=11;x<19;x++)for(let z=1;z<=17;z++)put(x,6,z,"dark_oak_slab",slab);
 for(let [x,z] of [[4,5],[8,13]])put(x,5,z,"lantern",{hanging:"true",waterlogged:"false"});
 put(8,1,10,"crafting_table");put(3,1,14,"barrel",{facing:"up",open:"false"});put(8,2,10,"flower_pot");
 for(let x of [5,6])for(let y=1;y<=3;y++)put(x,y,3,"air");
 put(6,1,9,"whileaway:station_anchor",undefined,{id:"whileaway:station_anchor"});
 put(3,1,6,"whileaway:warning_note");put(3,1,11,"whileaway:evacuation_note");put(8,1,13,"whileaway:personal_note");put(8,1,6,"whileaway:signal_relay");
 put(7,1,13,"chest",{facing:"north",type:"single",waterlogged:"false"},{id:"minecraft:chest",LootTable:"whileaway:chests/station"});
 for(let x=4;x<=6;x++)put(x,1,12,"spruce_stairs",stair("north"));
 // Art additions retain original size, entrances and story equipment.
 for(let x of [2,10])for(let z=4;z<=14;z++){
  if([3,9,15].includes(z))continue;
  put(x,2,z,z%3===0?"cracked_stone_bricks":"stone_bricks");
  put(x,5,z,"stripped_dark_oak_log",{axis:"z"});
 }
 for(let z of [3,15]){
  for(let x of [3,8,9]){put(x,1,z,"polished_andesite");put(x,5,z,"stripped_dark_oak_log",{axis:"x"});}
  for(let x of [3,9])put(x,3,z,"glass_pane",{east:"true",west:"true",north:"false",south:"false",waterlogged:"false"});
 }
 for(let x of [4,7])for(let y=1;y<=4;y++)put(x,y,3,"stripped_spruce_log",{axis:"y"});
 for(let x=4;x<=7;x++)put(x,4,3,"stripped_dark_oak_log",{axis:"x"});
 for(let x=1;x<=11;x++){
  let y=5+Math.min(x-1,11-x,4);
  for(let z of [2,16])if(![5,6,7].includes(x))put(x,y,z,"deepslate_tile_stairs",stair(x<6?"east":"west"));
 }
 for(let z=2;z<=16;z++)put(6,9,z,"deepslate_tile_slab",slab);
 for(let z of [2,9,16]){
  put(12,1,z,"polished_deepslate");put(18,1,z,"polished_deepslate");
  for(let y=2;y<=4;y++)put(18,y,z,"stripped_dark_oak_log",{axis:"y"});
 }
 for(let z=1;z<=17;z++){put(18,6,z,"deepslate_tile_slab",slab);put(11,6,z,"deepslate_tile_slab",slab);}
 for(let z of [4,5,10,11,14,15])put(11,0,z,"cracked_stone_bricks");
 for(let z of [7,8,10,11])put(3,2,z,"spruce_slab",slab);
 put(3,1,8,"spruce_stairs",stair("west"));put(3,1,9,"spruce_stairs",stair("west"));
 put(9,1,8,"polished_andesite");put(9,2,8,"weathered_copper");
 put(9,1,9,"spruce_stairs",stair("east"));put(9,3,10,"spruce_slab",slab);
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
const target=fileURLToPath(new URL('../src/main/resources/data/whileaway/structure/abandoned_station_v2.nbt',import.meta.url));
const generated=Buffer.from(buildStationV2().gzip);
if(process.argv.includes('--check')){if(!readFileSync(target).equals(generated))throw Error('Station revision differs');console.log('Station revision reproducibility PASS');}else writeFileSync(target,generated);
