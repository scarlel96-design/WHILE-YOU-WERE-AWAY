import { readFileSync, writeFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
function buildPassageV2(){
 const size=[17,9,21],palette=[],idx=new Map(),cells=new Map();
 function put(x,y,z,name,properties,nbt){if(x<0||x>=17||y<0||y>=9||z<0||z>=21)throw Error("bounds");const s={Name:"minecraft:"+name};if(properties)s.Properties=properties;const key=JSON.stringify(s);if(!idx.has(key)){idx.set(key,palette.length);palette.push(s);}const v={pos:[x,y,z],state:idx.get(key)};if(nbt)v.nbt=nbt;cells.set(`${x},${y},${z}`,v);}
 function box(x0,x1,y0,y1,z0,z1,name,props){for(let x=x0;x<=x1;x++)for(let y=y0;y<=y1;y++)for(let z=z0;z<=z1;z++)put(x,y,z,name,props);}
 const stair=facing=>({facing,half:"bottom",shape:"straight",waterlogged:"false"}),slab={type:"bottom",waterlogged:"false"};
 box(5,11,0,0,4,16,"stone_bricks");box(5,11,1,4,6,16,"stone_bricks");box(6,10,1,3,6,16,"air");
 box(5,11,5,5,7,16,"moss_block");box(6,10,1,6,0,5,"air");
 const steps=[[0,3],[1,3],[2,2],[3,1],[4,0],[5,0]];
 for(let [z,y] of steps)for(let x=7;x<=9;x++){
    put(x,y,z,"stone_brick_stairs",stair("north"));for(let below=0;below<y;below++)put(x,below,z,"cobblestone");
 }
 box(1,4,0,0,8,13,"cobblestone");box(1,4,1,3,8,13,"stone_bricks");box(2,4,1,2,9,12,"air");
 box(1,5,4,4,8,13,"stone_bricks");box(5,5,1,2,10,11,"air");box(5,5,1,4,12,14,"cracked_stone_bricks");
 put(2,1,10,"crafting_table");put(2,1,12,"barrel",{facing:"up",open:"false"});
 put(8,3,9,"lantern",{hanging:"true",waterlogged:"false"});put(3,3,10,"lantern",{hanging:"true",waterlogged:"false"});
 for(let z of [6,7,9,10,11,14])put(8,1,z,"rail",{shape:"north_south",waterlogged:"false"});
 box(7,9,1,2,17,17,"coal_ore");
 put(10,1,8,"weathered_copper_bulb",{lit:"false",powered:"false"});put(10,1,7,"lever",{face:"floor",facing:"south",powered:"false"});
 put(10,1,12,"oak_sign",{rotation:"0",waterlogged:"false"},{id:"minecraft:sign",front_text:{messages:["S-04","정비 통로","외측 보수 17","내측 각인 16"].map(text=>JSON.stringify({text})),color:"black"}});
 // The retaining walls border the three original stair lanes. Do not fill the route.
 for(let [z,y] of steps)for(let x of [6,10]){
    for(let up=0;up<=y;up++)put(x,up,z,up===y?"stone_bricks":"cobblestone");
    put(x,y+1,z,z===0||z===5?"mossy_stone_bricks":"stone_brick_slab",z===0||z===5?undefined:slab);
 }
 for(let x of [6,10]){put(x,5,0,"polished_andesite");put(x,4,5,"polished_andesite");}
 // Repeated dark support bays. Keep the rail, central passage and side doorway clear.
 for(let z=6;z<=16;z++)for(let x of [5,11]){
    if(x===5&&[10,11,12,13,14].includes(z))continue;
    put(x,1,z,z%3===0?"mossy_stone_bricks":"polished_andesite");
    if([6,9,12,15].includes(z)){put(x,2,z,"polished_deepslate");put(x,3,z,"polished_deepslate");}
    else if(z%2===0)put(x,2,z,"cracked_stone_bricks");
 }
 for(let z of [6,8,12,15]){
    for(let x=6;x<=10;x++)put(x,3,z,"stripped_dark_oak_log",{axis:"x"});
 }
 for(let z of [7,11,14])for(let x of [6,10])put(x,3,z,"stone_brick_slab",slab);
 // Aged exterior roof surface; preserve the original moss cap in the centre.
 for(let z=7;z<=16;z++)for(let x of [5,11])put(x,5,z,z%3===0?"mossy_stone_bricks":"stone_brick_slab",z%3===0?undefined:slab);
 // Side workshop: recessed shelves, equipment and seating outside the doorway.
 for(let z of [9,12])put(4,2,z,"spruce_slab",slab);
 put(2,2,9,"weathered_copper");put(2,1,9,"polished_andesite");put(3,1,12,"spruce_stairs",stair("south"));
 put(2,3,10,"stripped_spruce_log",{axis:"z"});put(3,3,12,"polished_andesite");
 for(let z of [8,13])for(let x=1;x<=4;x++)put(x,4,z,"cracked_stone_bricks");
 // Main side fittings are outside the two-block high centre and never occupy functional blocks.
 for(let z of [6,15]){put(6,1,z,"polished_andesite");put(6,2,z,"weathered_cut_copper");}
 put(10,1,14,"spruce_stairs",stair("east"));put(10,2,15,"spruce_slab",slab);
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
const target=fileURLToPath(new URL('../src/main/resources/data/whileaway/structure/rail_maintenance_passage_v2.nbt',import.meta.url));
const generated=Buffer.from(buildPassageV2().gzip);
if(process.argv.includes('--check')){if(!readFileSync(target).equals(generated))throw Error('Passage revision differs');console.log('Passage revision reproducibility PASS');}else writeFileSync(target,generated);
