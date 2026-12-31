#!/usr/bin/env python3
"""Generate the branching four-stage Origins tree from the Worlds Beyond race catalogue."""
import json, shutil, sys
from pathlib import Path

ROOT=Path(__file__).resolve().parents[1]
CATALOG=ROOT/"src/main/resources/data/worldsbeyond/races/catalog.json"
STAGES=["Пробуждение","Закалка","Возвышение","Превосходство"]
CHILDREN={
 2:[
  ("assault","Закалённый разрушитель","Усиление наступления и прямого давления.","minecraft:iron_sword"),
  ("warden","Непоколебимый страж","Развитие стойкости и защитных способностей.","minecraft:shield"),
  ("scout","Быстрый следопыт","Развитие скорости, ловкости и исследования.","minecraft:feather")],
 3:[
  ("assault","Мастер натиска","Совершенствует натиск до мастерства.","minecraft:diamond_sword"),
  ("warden","Хранитель бастиона","Создаёт почти непреодолимую защиту.","minecraft:shield"),
  ("scout","Теневой странник","Оттачивает скрытность и движение.","minecraft:phantom_membrane")],
 4:[
  ("assault","Легендарный чемпион","Достигает предела наступательной силы.","minecraft:netherite_sword"),
  ("warden","Несокрушимый оплот","Достигает предела стойкости и защиты.","minecraft:netherite_chestplate"),
  ("scout","Призрачный первопроходец","Достигает предела скорости и исследования.","minecraft:elytra")]
}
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
    floors=catalog["evolution_floors"]
    if len(races)!=14 or len(floors)!=4 or catalog["max_evolution_stage"]!=4:
        raise SystemExit("Race catalogue must contain 14 races and exactly four evolution milestones.")
    layer={"order":0,"enabled":True,"replace":True,"loading_priority":10000,
           "name":"Происхождение","missing_name":"Не выбрано",
           "missing_description":"Выбери одно из четырнадцати происхождений Worlds Beyond.",
           "allow_random":False,"auto_choose":False,
           "origins":[f"worldsbeyond:{r['id']}" for r in races]}
    write(root/"origins/origin_layers/origin.json",layer)
    total=0
    for order,race in enumerate(races):
        roots=race["branches"]
        if len(roots)!=4 or sum(1 for b in roots if not b["patrons"])!=3 or sum(1 for b in roots if b["patrons"])!=1:
            raise SystemExit(f"{race['id']} needs three ordinary root branches and one patron branch.")
        write(root/f"worldsbeyond/origins/{race['id']}.json",{
            "powers":[],"icon":{"item":race["icon"]},"order":order,"impact":2,
            "name":race["name"],"description":race["description"],"loading_priority":10000})
        total+=1
        parents=[{"path":b["id"],"name":b["name"],"description":b["description"],
                  "icon":b.get("icon",race["icon"])} for b in roots]
        divine=next(b for b in roots if b["patrons"])
        for stage,floor in enumerate(floors,1):
            count=0
            next_parents=[]
            for parent in parents:
                if stage==1:
                    options=roots
                    for option in options:
                        node={"path":option["id"],"name":option["name"],
                              "description":option["description"],"icon":option.get("icon",race["icon"])}
                        form=f"{race['id']}_t{floor}_{node['path']}"
                        write(root/f"worldsbeyond/origins/{form}.json",{
                            "powers":[],"icon":{"item":node["icon"]},"unchoosable":True,"impact":2,
                            "name":f"{node['name']} — {STAGES[stage-1]}",
                            "description":f"{node['description']} Этап {stage}/4, рубеж {floor}-го этажа.",
                            "loading_priority":100})
                        next_parents.append(node);count+=1
                else:
                    options=[]
                    for suffix,label,desc,icon in CHILDREN[stage]:
                        options.append({"path":parent["path"]+"-"+suffix,
                                        "name":parent["name"]+" — "+label,
                                        "description":parent["description"]+" "+desc,
                                        "icon":icon})
                    options.append({"path":parent["path"]+"-divine",
                                    "name":parent["name"]+" — "+divine["name"],
                                    "description":parent["description"]+" "+divine["description"],
                                    "icon":divine.get("icon",race["icon"])})
                    for node in options:
                        form=f"{race['id']}_t{floor}_{node['path']}"
                        write(root/f"worldsbeyond/origins/{form}.json",{
                            "powers":[],"icon":{"item":node["icon"]},"unchoosable":True,"impact":2,
                            "name":f"{node['name']} — {STAGES[stage-1]}",
                            "description":f"{node['description']} Этап {stage}/4, рубеж {floor}-го этажа. Предыдущие выборы сохранены.",
                            "loading_priority":100})
                        next_parents.append(node);count+=1
            total+=count
            expected=4**stage
            if count!=expected:
                raise SystemExit(f"{race['id']} stage {stage}: expected {expected} forms, got {count}")
            parents=next_parents
    expected_total=14+14*(4+16+64+256)
    if total!=expected_total:
        raise SystemExit(f"Expected {expected_total} Origins definitions, generated {total}.")
    print(f"Generated {total} Origins definitions: 14 starting races and {total-14} branching forms.")
if __name__=="__main__": main()
