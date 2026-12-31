#!/usr/bin/env python3
"""Generate Origins Forge layer/origin definitions from the Worlds Beyond race catalogue."""
import json, shutil, sys
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
CATALOG=ROOT/"src/main/resources/data/worldsbeyond/races/catalog.json"
STAGES=["Пробуждение","Закалка","Возвышение","Превосходство","Легендарная форма","Истинное наследие"]
def write(path,payload):
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(payload,ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
def main():
    if len(sys.argv)!=2: raise SystemExit("usage: generate_race_origins.py <output-dir>")
    out=Path(sys.argv[1])
    if out.exists(): shutil.rmtree(out)
    root=out/"data"
    catalog=json.loads(CATALOG.read_text(encoding="utf-8"))
    races=catalog["races"]
    if len(races)!=14: raise SystemExit("Race catalogue must contain exactly 14 races.")
    layer={"order":0,"enabled":True,"replace":True,"loading_priority":10000,
           "name":"Происхождение","missing_name":"Не выбрано",
           "missing_description":"Выбери одно из четырнадцати происхождений Worlds Beyond.",
           "allow_random":False,"auto_choose":False,
           "origins":[f"worldsbeyond:{r['id']}" for r in races]}
    write(root/"origins/origin_layers/origin.json",layer)
    count=0
    for order,race in enumerate(races):
        if len(race["branches"])!=4: raise SystemExit(f"{race['id']} needs 4 branches.")
        write(root/f"worldsbeyond/origins/{race['id']}.json",{
            "powers":[],"icon":{"item":race["icon"]},"order":order,"impact":2,
            "name":race["name"],"description":race["description"],"loading_priority":10000})
        count+=1
        for stage,label in enumerate(STAGES,1):
            floor=stage*15
            for branch in race["branches"]:
                form=f"{race['id']}_t{floor}_{branch['id']}"
                write(root/f"worldsbeyond/origins/{form}.json",{
                    "powers":[],"icon":{"item":branch.get("icon",race["icon"])},
                    "unchoosable":True,"impact":2,
                    "name":f"{branch['name']} — {label}",
                    "description":f"{branch['description']} Этап {stage}/6, рубеж {floor}-го этажа. Предыдущие выборы сохраняются.",
                    "loading_priority":100})
                count+=1
    print(f"Generated {count} Origins definitions: 14 races and {count-14} hidden evolutionary forms.")
if __name__=="__main__": main()
