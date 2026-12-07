"""Verify exact-stage experimental observations against the R43 final reference.
A stage transition is not evidence of an individual carver or feature identity.
"""
import argparse
import json
import re
from pathlib import Path

STAGES=("noise","surface","carvers","full")
COORDS={(x,z) for x in (99,100,101) for z in (850,851,863,864)}
ROW=re.compile(r"EXC_STAGE seed=203 stage=(?:minecraft:)?(noise|surface|carvers|full) x=(\d+) y=-13 z=(\d+) profile=([ARX]{15})\s*$")
DONE=re.compile(r"EXC_STAGE_DONE seed=203 physical=([01]) open=([01])\s*$")
REFERENCE={(x,z):("R"*10+"A"*5 if z<852 else "R"*5+"A"*10)
           for x,z in COORDS}
REFERENCE[99,864]="R"*5+"A"*9+"R"

def parse(log):
    seen={}
    done=[]
    order=[]
    for line in log.splitlines():
        if "EXC_STAGE_DONE" in line:
            m=DONE.search(line)
            if not m:
                raise ValueError("malformed completion")
            done.append(m.groups())
        elif "EXC_STAGE " in line:
            m=ROW.search(line)
            if not m:
                raise ValueError("malformed stage row")
            stage,x,z,profile=m.groups()
            coord=(int(x),int(z))
            key=(stage,coord)
            if coord not in COORDS or key in seen or done:
                raise ValueError("unexpected or duplicate stage row")
            seen[key]=profile
            order.append(stage)
    if set(seen)!={(s,c) for s in STAGES for c in COORDS} or done!=[("1","0")]:
        raise ValueError("incomplete stage or original defect not reproduced")
    if order!=[s for s in STAGES for _ in COORDS]:
        raise ValueError("stage order mismatch")
    if any(seen["full",c]!=REFERENCE[c] for c in COORDS):
        raise ValueError("final profile differs from R43 reference")
    rows=[]
    counts={}
    for c in sorted(COORDS):
        profiles={s:seen[s,c] for s in STAGES}
        floor={s:profiles[s][12] for s in STAGES}
        lost=[]
        for before,after in zip(STAGES,STAGES[1:]):
            if floor[before]=="R" and floor[after]!="R":
                lost.append(after)
                counts[after]=counts.get(after,0)+1
        rows.append(dict(x=c[0],y=-13,z=c[1],profiles=profiles,
                         rock_floor_loss_transitions=lost))
    return dict(seed=203,columns=len(rows),reference_match=True,
                transitions=counts,rows=rows,
                causal_feature="UNDETERMINED",scope="EXACT_STAGE_SNAPSHOT_ONLY")

def self_test():
    lines=[]
    for stage in STAGES:
        for x,z in sorted(COORDS):
            p=REFERENCE[x,z] if stage in ("carvers","full") else "R"*13+"AA"
            lines.append(f"EXC_STAGE seed=203 stage={stage} x={x} y=-13 z={z} profile={p}")
    good="\n".join(lines+["EXC_STAGE_DONE seed=203 physical=1 open=0"])
    assert parse(good)["transitions"]=={"carvers":12}
    for bad in (good.replace("stage=noise","stage=surface",1),
                good.replace("x=99","x=98",1),
                good.replace("physical=1 open=0","physical=1 open=1"),
                "\n".join(lines[:-1]+["EXC_STAGE_DONE seed=203 physical=1 open=0"]),
                good.replace("stage=full x=99 y=-13 z=850 profile="+REFERENCE[99,850],
                             "stage=full x=99 y=-13 z=850 profile="+"A"*15)):
        try:
            parse(bad)
        except ValueError:
            continue
        raise AssertionError("invalid stage evidence accepted")
    print("EXC_STAGE_PARSER_SELF_TEST PASS (synthetic only)")

if __name__=="__main__":
    p=argparse.ArgumentParser()
    p.add_argument("--self-test",action="store_true")
    p.add_argument("--log",type=Path)
    p.add_argument("--output",type=Path)
    a=p.parse_args()
    if a.self_test:
        self_test()
    else:
        if not a.log or not a.output:
            p.error("--log and --output required")
        report=parse(a.log.read_text(encoding="utf-8",errors="replace"))
        a.output.write_text(json.dumps(report,indent=2)+"\n",encoding="utf-8")
        print("EXC_STAGE_REFERENCE_MATCH PASS",report["transitions"])
