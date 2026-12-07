import {readFileSync,writeFileSync} from 'node:fs';
import {fileURLToPath} from 'node:url';
function makeAtlas(){
 const raw=[];for(let y=0;y<128;y++){raw.push(0);for(let x=0;x<128;x++){
 let n=((x*79+y*137+x*y*19)>>>0)%17;let m=((x*11+y*23+x*y*3)>>>0)%9;let c=[19+n,22+n,29+n];
 if((x+2*y)%17===0)c=c.map(v=>Math.max(0,v-8));
 if(y>=12&&y<30&&x<26){let ribs=(y%4===1);c=ribs?[47+n,43+n,49+n]:[23+n,25+n,32+n];}
 if(y>=34&&y<48){let vein=((x+Math.floor(y/2))%9===0);c=vein?[51+n,43+n,48+n]:[24+n,26+n,34+n];}
 if(y<6&&x>=55&&x<67){c=[98+n*2,87+n*2,74+n];if(y===2&&x>=56&&x<=59)c=[12+m,13+m,17+m];if(x===58&&y>=3)c=[42+n,34+n,33+n];}
 if(y>=80&&y<90&&x<44)c=[61+n,52+n,48+n];
 if(y>=80&&y<90&&x>=56&&x<90)c=[86+n,73+n,63+n];
 if(y>=80&&y<90&&x>=90)c=[65+n,56+n,52+n];
 if(y>=92&&y<100&&x<18)c=[51+n,44+n,48+n];
 raw.push(...c,255);}}
 const u32=n=>[(n>>>24)&255,(n>>>16)&255,(n>>>8)&255,n&255];const crc=bytes=>{let c=0xffffffff;for(const b of bytes){c^=b;for(let i=0;i<8;i++)c=(c>>>1)^((c&1)?0xedb88320:0);}return(c^0xffffffff)>>>0;};const chunk=(name,bytes)=>{let a=[...name].map(x=>x.charCodeAt(0)).concat(bytes);return [...u32(bytes.length),...a,...u32(crc(a))];};
 let z=[0x78,0x01],a=1,b=0;for(let i=0;i<raw.length;){let n=Math.min(65535,raw.length-i);z.push(i+n===raw.length?1:0,n&255,n>>>8,(~n)&255,((~n)>>>8)&255);for(let j=0;j<n;j++){let v=raw[i+j];z.push(v);a=(a+v)%65521;b=(b+a)%65521;}i+=n;}z.push(...u32((b<<16)|a));return [137,80,78,71,13,10,26,10,...chunk("IHDR",[...u32(128),...u32(128),8,6,0,0,0]),...chunk("IDAT",z),...chunk("IEND",[])];
}
const p=fileURLToPath(new URL('../src/main/resources/assets/whileaway/textures/entity/umbra.png',import.meta.url));
const generated=Buffer.from(makeAtlas());
if(process.argv.includes('--check')){if(!readFileSync(p).equals(generated))throw Error('Umbra atlas differs');console.log('Umbra atlas reproducibility PASS');}else writeFileSync(p,generated);
