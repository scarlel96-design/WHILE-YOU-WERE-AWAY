import { readFileSync, writeFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
function makeAtlas(){
 const raw=[];for(let y=0;y<128;y++){raw.push(0);for(let x=0;x<128;x++){let n=((x*73+y*151+x*y*17)>>>0)%13;let c=[36+n,41+n,39+n];if(y<18&&x>=80&&x<110)c=[91+n,85+n,67+n];if(y>=18&&y<31&&x>=80)c=[126+n,113+n,72+n];if((x%9===0||y%11===0)&&x<78)c=c.map(v=>v-9);raw.push(...c,255);}}
 const u32=n=>[(n>>>24)&255,(n>>>16)&255,(n>>>8)&255,n&255];const crc=bytes=>{let c=0xffffffff;for(const b of bytes){c^=b;for(let i=0;i<8;i++)c=(c>>>1)^((c&1)?0xedb88320:0);}return(c^0xffffffff)>>>0;};const chunk=(name,bytes)=>{let a=[...name].map(x=>x.charCodeAt(0)).concat(bytes);return [...u32(bytes.length),...a,...u32(crc(a))];};
 let z=[0x78,0x01];let adA=1,adB=0;for(let i=0;i<raw.length;){let n=Math.min(65535,raw.length-i);z.push(i+n===raw.length?1:0,n&255,n>>>8,(~n)&255,((~n)>>>8)&255);for(let j=0;j<n;j++){let v=raw[i+j];z.push(v);adA=(adA+v)%65521;adB=(adB+adA)%65521;}i+=n;}z.push(...u32((adB<<16)|adA));
 return [137,80,78,71,13,10,26,10,...chunk("IHDR",[...u32(128),...u32(128),8,6,0,0,0]),...chunk("IDAT",z),...chunk("IEND",[])];
}
const path=fileURLToPath(new URL('../src/main/resources/assets/whileaway/textures/entity/listener.png',import.meta.url));
const generated=Buffer.from(makeAtlas());
if(process.argv.includes('--check')){if(!readFileSync(path).equals(generated))throw Error('Listener atlas differs');console.log('Listener atlas reproducibility PASS');}else writeFileSync(path,generated);
