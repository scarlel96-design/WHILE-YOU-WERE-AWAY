"""Validate actual server survey markers. Zero starts is a valid observation."""
import argparse
import json
import re
from pathlib import Path

REGIONS = {(0, 0), (1, 0), (0, 1), (-1, -1), (2, -1), (-1, 2)}
ANNEX_REGIONS = REGIONS | {(2, 0), (0, 2), (1, 1), (-1, 0), (0, -1), (2, 2)}
TYPES = {"rail_signal_office", "rail_maintenance_passage", "repeated_waiting_hall", "observation_annex", "return_shelter", "abandoned_excavation", "abandoned_station", "dispatch_archive", "weather_station", "post_sorting_office", "lost_property_depot", "waterworks", "communal_kitchen", "muster_point", "transfer_station"}
SEEDS = {203, 1482, 81057}
SAMPLE = re.compile(
    r"RAIL_BATCH_SAMPLE seed=(-?\d+) type=(\w+) region=(-?\d+),(-?\d+) "
    r"chunk=(-?\d+),(-?\d+) biome=([\w:./-]+) start=([01]) physical=([01])\s*$"
)
APPROACH = re.compile(r"RAIL_BATCH_EXCAVATION_APPROACH seed=(-?\d+) region=(-?\d+),(-?\d+) status=(NO_START|OPEN|BLOCKED)\s*$")
COLUMN = re.compile(
    r"RAIL_BATCH_EXCAVATION_COLUMN seed=(-?\d+) region=(-?\d+),(-?\d+) "
    r"end=(-?\d+) side=(-?\d+) step=(\d+) x=(-?\d+) y=(-?\d+) z=(-?\d+) "
    r"noise=([ARX]{15}) final=([ARX]{15})\s*$"
)
COLUMN_KEYS = {(end, side, step) for end in (-1, 1)
               for side in (-1, 0, 1) for step in (1, 2)}
FLOOR = 12

def classify_column(profile):
    """Nearest lower rock with two air cells; not a path or a provenance claim."""
    for i in range(FLOOR, -1, -1):
        if profile[i:i+3] == "RAA":
            return FLOOR-i
    return None

def summarize_columns(columns, approach):
    if set(columns) != COLUMN_KEYS:
        raise ValueError("incomplete excavation column set")
    if len({(c["x"], c["y"], c["z"]) for c in columns.values()}) != 12:
        raise ValueError("duplicate excavation column coordinate")
    if len({c["y"] for c in columns.values()}) != 1:
        raise ValueError("inconsistent excavation floor elevation")
    # Verify both opposing 3-by-2 mouth rectangles and their coordinate labels.
    for axis in ("x", "z"):
        lateral = "z" if axis == "x" else "x"
        center = columns[(-1,0,1)]
        opposite = columns[(1,0,1)]
        if opposite[axis]-center[axis] != 12 or opposite[lateral]!=center[lateral]:
            continue
        if all(c[axis] == (center[axis] if end == -1 else opposite[axis])+end*(step-1)
               and c[lateral] == center[lateral]+side
               for (end,side,step),c in columns.items()):
            break
    else:
        raise ValueError("invalid excavation mouth geometry")
    ends = []
    for end in (-1, 1):
        rows = [c for (e,_,_),c in sorted(columns.items()) if e == end]
        predicted = all(c["noise"][FLOOR-2:FLOOR+3]=="RRRAA" for c in rows)
        opened = all(c["final"][FLOOR:FLOOR+3]=="RAA" for c in rows)
        for c in rows:
            c["nearest_final_standable_drop"] = classify_column(c["final"])
        drops = [c["nearest_final_standable_drop"] for c in rows]
        ends.append(dict(end=end,predicted_supported=predicted,final_open=opened,
                         lost_floor=sum(c["noise"][FLOOR]=="R" and c["final"][FLOOR]!="R" for c in rows),
                         standable_drops=drops,columns=rows))
    if any(e["final_open"] for e in ends) != (approach == "OPEN"):
        raise ValueError("excavation profile/approach disagreement")
    return ends

DONE = re.compile(r"RAIL_BATCH_DONE seed=(-?\d+) samples=(\d+)\s*$")


DIAGNOSTIC = re.compile(
    r"RAIL_BATCH_DIAGNOSTIC seed=(-?\d+) type=(\w+) region=(-?\d+),(-?\d+) "
    r"placement=(ALLOWED|REJECTED) layout=(ACCEPTED|LAYOUT_EMPTY|PIECE_COUNT|"
    r"FOOTPRINT_REJECTED|SUBSTRATE_REJECTED|ENTRANCE_REJECTED|HEIGHTMAP_MISMATCH|RELIEF_REJECTED|BIOME_REJECTED)\s*$"
)


def expected_samples():
    return {(kind, region) for kind in TYPES
            for region in (ANNEX_REGIONS if kind in {'observation_annex','rail_signal_office','abandoned_excavation','dispatch_archive','weather_station','post_sorting_office','lost_property_depot','waterworks','communal_kitchen','muster_point','transfer_station'} else REGIONS)}


def parse(log, seed):
    if seed not in SEEDS:
        raise ValueError("unexpected seed")
    expected = expected_samples()
    seen, chunks, rows, done = set(), set(), [], []
    diagnostics = {}
    approaches = {}
    profiles = {}
    for line in log.splitlines():
        if "RAIL_BATCH_SAMPLE" in line:
            m = SAMPLE.search(line)
            if not m:
                raise ValueError("malformed sample marker")
            s, kind, rx, rz, cx, cz, biome, start, physical = m.groups()
            region = (int(rx), int(rz))
            chunk = (int(cx), int(cz))
            key = (kind, region)
            chunk_key = (kind, chunk)
            if int(s) != seed or key not in expected or key in seen or chunk_key in chunks:
                raise ValueError("wrong seed, duplicate or unexpected sample")
            if biome == "unknown" or (physical == "1" and start != "1"):
                raise ValueError("invalid observation")
            seen.add(key)
            chunks.add(chunk_key)
            rows.append(dict(type=kind, region=region, chunk=chunk,
                             surface_biome=biome, start=int(start), physical=int(physical)))
        elif "RAIL_BATCH_EXCAVATION_COLUMN" in line:
            m = COLUMN.search(line)
            if not m:
                raise ValueError("malformed excavation column")
            s,rx,rz,end,side,step,x,y,z,noise,final = m.groups()
            region=(int(rx),int(rz))
            k=(int(end),int(side),int(step))
            if int(s)!=seed or region not in ANNEX_REGIONS or k not in COLUMN_KEYS:
                raise ValueError("unexpected excavation column")
            site=profiles.setdefault(region,{})
            if k in site:
                raise ValueError("duplicate excavation column")
            site[k]=dict(end=k[0],side=k[1],step=k[2],x=int(x),y=int(y),z=int(z),
                         noise=noise,final=final)
        elif "RAIL_BATCH_EXCAVATION_APPROACH" in line:
            m = APPROACH.search(line)
            if not m:
                raise ValueError("malformed excavation approach marker")
            s, rx, rz, status = m.groups()
            key = (int(rx), int(rz))
            if int(s) != seed or key not in ANNEX_REGIONS or key in approaches:
                raise ValueError("wrong seed, duplicate or unexpected approach")
            approaches[key] = status
        elif "RAIL_BATCH_DIAGNOSTIC" in line:
            m = DIAGNOSTIC.search(line)
            if not m:
                raise ValueError("malformed diagnostic marker")
            s, kind, rx, rz, placement, layout = m.groups()
            key = (kind, (int(rx), int(rz)))
            if int(s) != seed or key not in expected or key in diagnostics:
                raise ValueError("wrong seed, duplicate or unexpected diagnostic")
            diagnostics[key] = (placement, layout)
        elif "RAIL_BATCH_DONE" in line:
            m = DONE.search(line)
            if not m:
                raise ValueError("malformed completion marker")
            done.append(tuple(map(int, m.groups())))
    if seen != expected or done != [(seed, len(expected))]:
        raise ValueError("incomplete survey or missing/duplicate completion marker")
    if diagnostics.keys() != expected:
        raise ValueError("incomplete diagnostic set")
    if approaches.keys() != ANNEX_REGIONS:
        raise ValueError("incomplete excavation approach set")
    started_excavations={row["region"] for row in rows
                         if row["type"]=="abandoned_excavation" and row["start"]}
    if set(profiles)!=started_excavations:
        raise ValueError("excavation profile/start mismatch")
    for row in rows:
        if row["type"] == "abandoned_excavation":
            status = approaches[row["region"]]
            if (status == "NO_START") == bool(row["start"]):
                raise ValueError("approach/start mismatch")
            row["final_approach"] = status
            if row["start"]:
                row["mouth_profiles"] = summarize_columns(profiles[row["region"]],status)
        placement, layout = diagnostics[(row["type"], row["region"])]
        row["placement_replay"] = placement
        row["layout_replay"] = layout
        predicted = placement == "ALLOWED" and layout == "ACCEPTED"
        row["replay_matches_start"] = predicted == bool(row["start"])
    missing = [row for row in rows if row["start"] and not row["physical"]]
    return dict(seed=seed, samples=len(rows), starts=sum(r["start"] for r in rows),
                physical_signatures=sum(r["physical"] for r in rows),
                missing_signatures=missing, rows=rows,
                replay_mismatches=sum(not r["replay_matches_start"] for r in rows),
                excavation_open_approaches=sum(r.get("final_approach")=="OPEN" for r in rows),
                excavation_blocked_approaches=sum(r.get("final_approach")=="BLOCKED" for r in rows),
                measurement="PLACEMENT_CANDIDATES_ONLY", human_discovery="NOT_TESTED")


def self_test():
    lines = []
    for i, (kind, (x, z)) in enumerate(sorted(expected_samples())):
        lines.append(f"RAIL_BATCH_SAMPLE seed=203 type={kind} region={x},{z} "
                     f"chunk={i},0 biome=minecraft:plains start=0 physical=0")
        lines.append(f"RAIL_BATCH_DIAGNOSTIC seed=203 type={kind} region={x},{z} "
                     "placement=ALLOWED layout=RELIEF_REJECTED")
        if kind == "abandoned_excavation":
            lines.append(f"RAIL_BATCH_EXCAVATION_APPROACH seed=203 region={x},{z} status=NO_START")
    marker = f"RAIL_BATCH_DONE seed=203 samples={len(expected_samples())}"
    full = "\n".join(lines + [marker])
    assert len(expected_samples()) == 156
    assert parse(full, 203)["starts"] == 0
    assert parse(full, 203)["replay_mismatches"] == 0
    region=sorted(ANNEX_REGIONS)[0]
    rx,rz=region
    # Floor at index 12, rock at indices 10..12. Both mouths share a 3x2 geometry.
    good="R"*13+"AA"
    bad="R"*10+"AAAAA"
    def columns(final):
        return "\n".join(f"RAIL_BATCH_EXCAVATION_COLUMN seed=203 region={rx},{rz} "
                         f"end={end} side={side} step={step} x={100+side} y=-13 "
                         f"z={200+end*(step-1)+(12 if end==1 else 0)} noise={good} final={final}"
                         for end,side,step in sorted(COLUMN_KEYS))
    positive = full.replace("start=0 physical=0", "start=1 physical=1", 1).replace("status=NO_START", "status=OPEN", 1)+"\n"+columns(good)
    assert parse(positive, 203)["physical_signatures"] == 1
    assert parse(positive, 203)["replay_mismatches"] == 1
    assert parse(positive, 203)["excavation_open_approaches"] == 1
    missing = full.replace("start=0 physical=0", "start=1 physical=0", 1).replace("status=NO_START", "status=BLOCKED", 1)+"\n"+columns(bad)
    assert len(parse(missing, 203)["missing_signatures"]) == 1
    blocked = parse(missing,203)
    assert blocked["excavation_blocked_approaches"] == 1
    row=next(r for r in blocked["rows"] if r["start"])
    assert all(m["lost_floor"]==6 and m["standable_drops"]==[3]*6
               and m["predicted_supported"] and not m["final_open"] for m in row["mouth_profiles"])
    assert classify_column("A"*15) is None
    assert classify_column(good)==0
    assert classify_column("R"+"A"*14)==12
    for invalid_profile in (positive+"\n"+columns(good).splitlines()[0],
                            positive.rsplit("\n",1)[0],
                            positive.replace("final="+good,"final="+bad),
                            full+"\n"+columns(good),
                            positive.replace(" x=99 y=-13"," x=98 y=-13",1),
                            positive.replace("noise="+good,"noise=Y"+good[1:],1)):
        try:
            parse(invalid_profile,203)
        except ValueError:
            continue
        raise AssertionError("invalid excavation column evidence accepted")
    for invalid in ("\n".join(lines[:-1] + [marker]),
                    full + "\n" + lines[0], full + "\n" + marker,
                    full + "\n" + lines[1],
                    full.replace("layout=RELIEF_REJECTED", "layout=UNKNOWN", 1),
                    full.replace("seed=203", "seed=1482", 1),
                    full.replace("start=0 physical=0", "start=0 physical=1", 1),
                    full.replace("minecraft:plains", "unknown", 1),
                    full.replace("chunk=1,0", "chunk=0,0", 1),
                    full.replace("status=NO_START", "status=OPEN", 1),
                    full.replace("status=NO_START", "status=UNKNOWN", 1)):
        try:
            parse(invalid, 203)
        except ValueError:
            continue
        raise AssertionError("invalid evidence was accepted")
    print("RAIL_BATCH_PARSER_SELF_TEST PASS (synthetic evidence only)")


if __name__ == "__main__":
    p = argparse.ArgumentParser()
    p.add_argument("--self-test", action="store_true")
    p.add_argument("--seed", type=int)
    p.add_argument("--log", type=Path)
    p.add_argument("--output", type=Path)
    a = p.parse_args()
    if a.self_test:
        self_test()
    else:
        if a.seed is None or a.log is None or a.output is None:
            p.error("--seed, --log and --output are required")
        report = parse(a.log.read_text(encoding="utf-8", errors="replace"), a.seed)
        a.output.write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
        print(f"Survey seed={a.seed}: {report['samples']} candidates, "
              f"{report['starts']} starts, {report['physical_signatures']} signatures")
        if report["missing_signatures"] or report["excavation_blocked_approaches"]:
            raise SystemExit("Missing signatures or blocked excavation approaches require investigation")
