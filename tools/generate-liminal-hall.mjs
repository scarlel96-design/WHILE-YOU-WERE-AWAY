import { readFileSync, writeFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

function buildHall() {
  const size=[15,7,19], palette=[], index=new Map(), blocks=[];
  function state(name,properties) {
    const p={Name:"minecraft:"+name}; if(properties)p.Properties=properties;
    const key=JSON.stringify(p);
    if(!index.has(key)){index.set(key,palette.length);palette.push(p);}
    return index.get(key);
  }
  function add(x,y,z,name,props,nbt) {
    const item={pos:[x,y,z],state:state(name,props)};
    if(nbt)item.nbt=nbt; blocks.push(item);
  }
  const signs=new Map();
  function sign(x,z,facing,lines){
    signs.set(`${x},2,${z}`,{props:{facing,waterlogged:"false"},nbt:{
      id:"minecraft:sign",front_text:{messages:lines.map(text=>JSON.stringify({text})),color:"black"}
    }});
  }
  sign(5,4,"north",["02","대합실","WAITING ROOM",""]);
  sign(5,12,"north",["02","대합실","WAITING ROOM",""]);
  sign(9,6,"south",["02","대합실","WAITING ROOM",""]);
  sign(9,14,"south",["02","대합실","WAITING ROOM",""]);
  sign(4,7,"north",["위험 / DANGER","고온 바닥","HOT FLOOR","양측 우회"]);
  sign(10,11,"south",["위험 / DANGER","고온 바닥","HOT FLOOR","양측 우회"]);
  sign(5,1,"south",["출구","EXIT","",""]);
  sign(9,17,"north",["출구","EXIT","",""]);
  for(let y=0;y<size[1];y++)for(let z=0;z<size[2];z++)for(let x=0;x<size[0];x++){
    const at=signs.get(`${x},${y},${z}`);
    if(at){add(x,y,z,"oak_wall_sign",at.props,at.nbt);continue;}
    let name="air";
    if(y===0) {
      if(x>=5&&x<=9&&z>=8&&z<=10)name="magma_block";
      else if(((x===4||x===10)&&z>=7&&z<=11)||((z===7||z===11)&&x>=4&&x<=10))name="yellow_concrete";
      else if(x===2||x===3||x===11||x===12)name="polished_andesite";
      else name=(x+z)%2?"smooth_stone":"light_gray_concrete";
    } else if(y===6) name="smooth_stone";
    else if(x===0||x===14||z===0||z===18){
      const door=(z===0||z===18)&&x>=6&&x<=8&&y<=3;
      if(!door){
        const window=y>=2&&y<=3&&((x===0||x===14)?[2,3,15,16].includes(z):[2,3,11,12].includes(x));
        name=window?"glass":y===1?"polished_andesite":"white_concrete";
      }
    } else if((z===5||z===13)&&y<=4){
      const gap=([2,3,7,11,12].includes(x))&&y<=3;
      if(!gap)name=y===1?"polished_andesite":"white_concrete";
    } else if(y<=3&&((x===4&&z===8)||(x===10&&z===10)))name="yellow_concrete";
    else if(y===5&&[2,6,10,14,16].includes(z)&&[3,7,11].includes(x))name="sea_lantern";
    else if(y===1&&[1,13].includes(x)&&[2,3,15,16].includes(z))name="polished_andesite";
    else if(y===1&&x===1&&[4,14].includes(z))name="crafting_table";
    add(x,y,z,name);
  }
  // Preserve full air volume to make the interior traversable.
  const root={DataVersion:3955,size,palette,blocks,entities:[]};
  const bytes=[];
  const byte=n=>bytes.push(n&255);
  const int=n=>{byte(n>>>24);byte(n>>>16);byte(n>>>8);byte(n);};
  function utf(s){
    const out=[];
    for(const c of s){const cp=c.codePointAt(0);if(cp<128)out.push(cp);else if(cp<2048)out.push(192|(cp>>6),128|(cp&63));else if(cp<65536)out.push(224|(cp>>12),128|((cp>>6)&63),128|(cp&63));else throw Error("Non-BMP text not supported");}
    if(out.length>65535)throw Error("String too long");
    byte(out.length>>8);byte(out.length);for(const b of out)byte(b);
  }
  function type(v){return typeof v==="number"?3:typeof v==="string"?8:Array.isArray(v)?9:10;}
  function value(v,t){
    if(t===3)int(v);
    else if(t===8)utf(v);
    else if(t===9){const sub=v.length?type(v[0]):10;byte(sub);int(v.length);for(const a of v){if(type(a)!==sub)throw Error("Mixed list");value(a,sub);}}
    else if(t===10){for(const [k,a] of Object.entries(v)){const sub=type(a);byte(sub);utf(k);value(a,sub);}byte(0);}
    else throw Error("Unsupported NBT type");
  }
  byte(10);utf("");value(root,10);
  // Deterministic gzip stream using stored DEFLATE blocks.
  const gzip=[31,139,8,0,0,0,0,0,0,255];
  let crc=0xffffffff;
  for(const v of bytes){crc^=v;for(let i=0;i<8;i++)crc=(crc>>>1)^((crc&1)?0xedb88320:0);}
  for(let p=0;p<bytes.length;){const n=Math.min(65535,bytes.length-p),last=p+n===bytes.length;
    gzip.push(last?1:0,n&255,n>>>8,(~n)&255,((~n)>>>8)&255);
    for(let i=0;i<n;i++)gzip.push(bytes[p+i]);p+=n;}
  for(const n of [(crc^0xffffffff)>>>0,bytes.length])for(let i=0;i<4;i++)gzip.push((n>>>(8*i))&255);
  return {gzip,root};
}

const target = fileURLToPath(new URL('../src/main/resources/data/whileaway/structure/repeated_waiting_hall.nbt', import.meta.url));
const generated = Buffer.from(buildHall().gzip);
if (process.argv.includes('--check')) {
  if (!readFileSync(target).equals(generated)) throw Error('Waiting hall asset differs from generator');
  console.log('Waiting hall reproducibility PASS');
} else writeFileSync(target, generated);
