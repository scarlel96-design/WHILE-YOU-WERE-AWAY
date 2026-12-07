import { readFileSync, writeFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
function buildAnnexV2(){
 const size=[13,9,15],palette=[],index=new Map(),blocks=[];
 function add(x,y,z,name,props,nbt){const s={Name:"minecraft:"+name};if(props)s.Properties=props;const k=JSON.stringify(s);if(!index.has(k)){index.set(k,palette.length);palette.push(s);}const v={pos:[x,y,z],state:index.get(k)};if(nbt)v.nbt=nbt;blocks.push(v);}
 const signs=new Map();
 function sign(x,z,facing,lines){signs.set(`${x},2,${z}`,{props:{facing,waterlogged:"false"},nbt:{id:"minecraft:sign",front_text:{messages:lines.map(text=>JSON.stringify({text})),color:"black"}}});}
 sign(5,4,"east",["03","06:10","OCCUPIED","재실"]);
 sign(7,10,"west",["03","06:10","EMPTY","공실"]);
 sign(3,1,"south",["관측실","OBSERVATION","표시등 일치","MATCH LIGHTS"]);
 sign(9,13,"north",["출구","EXIT","",""]);
 const slab={type:"bottom",waterlogged:"false"};
 const stair=facing=>({facing,half:"bottom",shape:"straight",waterlogged:"false"});
 for(let y=0;y<size[1];y++)for(let z=0;z<size[2];z++)for(let x=0;x<size[0];x++){
  const sg=signs.get(`${x},${y},${z}`);if(sg){add(x,y,z,"oak_wall_sign",sg.props,sg.nbt);continue;}
  if(y===1&&z===7&&(x===4||x===8)){add(x,y,z,"copper_bulb",{lit:x===4?"true":"false",powered:"false"});continue;}
  if(y===1&&z===7&&(x===5||x===7)){add(x,y,z,"lever",{face:"wall",facing:x===5?"east":"west",powered:"false"});continue;}
  let name="air",props;
  if(y===0)name=x===6?"polished_andesite":(x+z)%2?"smooth_stone":"light_gray_concrete";
  else if(y===5)name="smooth_stone";
  else if(y<5&&(x===0||x===12||z===0||z===14)){
    if(!((z===0||z===14)&&x>=5&&x<=7&&y<=3))name=y===1?"polished_andesite":"white_concrete";
  }else if(y<5&&(x===4||x===8)&&z>=3&&z<=11)name=y>=2&&y<=3&&z>=5&&z<=9?"glass":"white_concrete";
  else if(y<5&&(z===3||z===11)&&(x<=4||x>=8))name="white_concrete";
  else if(y===4&&x===6&&[2,12].includes(z))name="sea_lantern";
  else if(y===1&&x===2&&z===7)name="polished_andesite";
  else if(y===1&&x===2&&z===2)name="crafting_table";
  else if(y===1&&x===10&&z===12)name="crafting_table";
  // Keep the complete sealed booth envelope and the original floor/roof plane.
  if(y>=6){
   if(y===6&&(x===0||x===12||z===0||z===14))name="polished_deepslate";
   else if(y===6&&(z===3||z===11))name="deepslate_tile_slab",props=slab;
   else if(y===6&&x>=4&&x<=8&&z>=4&&z<=10)name="smooth_stone";
   else if(y===7&&x>=4&&x<=8&&z>=4&&z<=10&&(x===4||x===8||z===4||z===10))name="gray_concrete";
   else if(y===7&&x>=5&&x<=7&&z>=5&&z<=9)name=(z===5||z===9)?"weathered_copper":"iron_block";
   else if(y===8&&x>=4&&x<=8&&z>=4&&z<=10){
    name=x===4||x===8?"deepslate_tile_stairs":(z===4||z===10?"deepslate_tiles":"weathered_cut_copper");
    if(x===4||x===8)props=stair(x===4?"east":"west");
   }
   else if(y===7&&[1,11].includes(x)&&[2,12].includes(z))name="lightning_rod",props={facing:"up",powered:"false",waterlogged:"false"};
   else if(y===6&&[1,11].includes(x)&&[2,12].includes(z))name="iron_block";
  }
  // Ribbed entry facades and recessed inner portal.
  else if(y>=1&&y<=4&&(z===0||z===14)){
   if([4,8].includes(x)||[0,12].includes(x))name="polished_deepslate";
   else if(y===4&&x>=4&&x<=8)name="deepslate_tiles";
   else if(y===1&&(x<4||x>8))name=(x+z)%4===0?"cracked_stone_bricks":"stone_bricks";
   else if(y===2||y===3){if([2,10].includes(x))name="tinted_glass";else if([1,3,9,11].includes(x))name="light_gray_concrete";}
  }
  else if(y>=1&&y<=4&&(x===0||x===12)&&(z<3||z>11)){
   if(y===1)name="stone_bricks";
   else if(z===1||z===13)name="gray_concrete";
   else if(y>=2&&y<=3)name="tinted_glass";
  }
  else if(y===4&&[1,13].includes(z)&&x>=4&&x<=8)name=x===6?"sea_lantern":"polished_deepslate";
  else if(y===4&&[4,10].includes(z)&&x>=5&&x<=7)name="polished_deepslate";
  else if(y===4&&[6,8].includes(z)&&x===6)name="gray_concrete";
  // Vestibule equipment and benches outside the three-block route.
  else if(y===1&&[1,11].includes(x)&&[1,13].includes(z))name="barrel",props={facing:"up",open:"false"};
  else if(y===1&&[2,3,9,10].includes(x)&&[1,13].includes(z))name="polished_deepslate_stairs",props=stair(z===1?"north":"south");
  else if(y===3&&[1,11].includes(x)&&[2,12].includes(z))name="sea_lantern";
  else if(y===1&&[1,11].includes(x)&&[4,10].includes(z))name="iron_block";
  else if(y===2&&[1,11].includes(x)&&[4,10].includes(z))name="weathered_copper";
  else if(y===1&&[1,11].includes(x)&&z===6)name="smooth_stone";
  else if(y===2&&[1,11].includes(x)&&z===6)name="stone_brick_slab",props=slab;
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
const target=fileURLToPath(new URL('../src/main/resources/data/whileaway/structure/observation_annex_v2.nbt',import.meta.url));
const generated=Buffer.from(buildAnnexV2().gzip);
if(process.argv.includes('--check')){if(!readFileSync(target).equals(generated))throw Error('Annex revision differs');console.log('Annex revision reproducibility PASS');}else writeFileSync(target,generated);
