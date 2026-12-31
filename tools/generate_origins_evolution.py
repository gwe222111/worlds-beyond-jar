#!/usr/bin/env python3
"""Build native Origins race/patron choices and 7,800 deity-evolution forms."""
import json, re, sys
from collections import defaultdict
from itertools import product
from pathlib import Path

NS = "worldsbeyond"
# Three deity-specific spiritual aspects. The full route is retained in every child form.
THEMES = {
"zeus": ("Громовержец", "Небесный владыка", "Грозовой суд"),
"athena": ("Мудрость", "Эгида", "Тактика"),
"ares": ("Ярость", "Кровавый натиск", "Победа"),
"poseidon": ("Прилив", "Морская бездна", "Шторм"),
"apollo": ("Сияние", "Исцеление", "Пророчество"),
"hephaestus": ("Кузня", "Закалка", "Пламя"),
"hermes": ("Скорость", "Путь вестника", "Уловка"),
"hades": ("Подземное царство", "Тени", "Суд мёртвых"),
"hecate": ("Тройная луна", "Колдовство", "Перекрёсток"),
"odin": ("Руны", "Всевидение", "Мудрость Всеотца"),
"thor": ("Гром", "Мьёльнир", "Буря"),
"freya": ("Сейд", "Любовь и жизнь", "Соколиный полёт"),
"tyr": ("Клятва", "Правосудие", "Доблесть"),
"heimdall": ("Биврёст", "Бдительность", "Стража"),
"loki": ("Обман", "Перевоплощение", "Хаос"),
"baldr": ("Свет", "Нерушимость", "Возрождение"),
"hel": ("Холод смерти", "Загробный мир", "Неотвратимость"),
"ra": ("Солнце", "Полдень", "Жар пустыни"),
"anubis": ("Погребальный страж", "Весы суда", "Путь души"),
"isis": ("Исцеление", "Магия уз", "Крылья защиты"),
"set": ("Пустынная буря", "Хаос", "Разрушение"),
"horus": ("Соколиный взор", "Небесная власть", "Защита царя"),
"thoth": ("Знание", "Письмена", "Лунный разум"),
"hathor": ("Жизненная песнь", "Радость", "Материнская сила"),
"sobek": ("Крокодилья мощь", "Речная броня", "Хищник глубин"),
"amaterasu": ("Солнечный свет", "Очищение", "Золотое сияние"),
"susanoo": ("Шторм", "Меч бури", "Громовой натиск"),
"tsukuyomi": ("Лунная тень", "Ночная тайна", "Лунное затмение"),
"izanagi": ("Сотворение", "Жизненный поток", "Первозданный порядок"),
"izanami": ("Ёми", "Духовный мир", "Тихая смерть"),
"inari": ("Кицунэ", "Лисья удача", "Духовное пламя"),
"raijin": ("Барабаны грома", "Молнии", "Грозовой танец"),
"fuujin": ("Ветер", "Воздушный поток", "Небесный вихрь"),
"perun": ("Громовержец", "Дубовая сила", "Молниеносный суд"),
"veles": ("Подземная мудрость", "Звериная магия", "Золотой путь"),
"mokosh": ("Нить судьбы", "Земная защита", "Жизненная ткань"),
"svarog": ("Небесная кузня", "Закалка", "Первый огонь"),
"dazhbog": ("Солнечный дар", "Изобилие", "Золотой рассвет"),
"stribog": ("Ветер", "Свободный полёт", "Штормовой зов"),
"mara": ("Морок", "Зимний сон", "Туман смерти"),
"yarilo": ("Весенний жар", "Рост", "Солнечный натиск"),
"dagda": ("Изобилие", "Дубовая мощь", "Котёл жизни"),
"morrigan": ("Воронья тень", "Боевая судьба", "Королева битвы"),
"lugh": ("Мастерство", "Солнечное копьё", "Искусство победы"),
"cernunnos": ("Дикий лес", "Рога жизни", "Звериный владыка"),
"jade_emperor": ("Небесный мандат", "Золотой приказ", "Императорская эгида"),
"nezha": ("Колесо ветра", "Божественное копьё", "Алый лотос"),
"dragon_king": ("Владыка прилива", "Драконья чешуя", "Морской шторм"),
"sun_wukong": ("Облачный прыжок", "Золотой посох", "72 превращения"),
"shiva": ("Третий глаз", "Танец разрушения", "Космическое обновление"),
"vishnu": ("Хранитель миров", "Аватара", "Небесная защита"),
"durga": ("Львиная мощь", "Божественное оружие", "Победа над тьмой"),
"ganesha": ("Мудрость", "Устранение преград", "Благословение пути"),
"quetzalcoatl": ("Пернатый змей", "Небесный ветер", "Знание рассвета"),
"huitzilopochtli": ("Солнечный воин", "Огненный щит", "Воинский рассвет"),
"tezcatlipoca": ("Дымящееся зеркало", "Ночная власть", "Судьба и хаос"),
"tlaloc": ("Грозовой дождь", "Живая вода", "Горный источник"),
"marduk": ("Победитель хаоса", "Царская власть", "Драконья буря"),
"ishtar": ("Звезда войны", "Любовь и страсть", "Небесная власть"),
"enki": ("Мудрость бездны", "Воды созидания", "Тайное знание"),
"shamash": ("Солнечный суд", "Открытое зрение", "Правда света"),
"maui": ("Герой-полубог", "Крюк созидания", "Сила океана"),
"pele": ("Вулканический огонь", "Лава", "Пепельное возрождение"),
"tangaroa": ("Океан", "Морская жизнь", "Первозданный прилив"),
"tane": ("Лесной свет", "Древо мира", "Рост жизни"),
}
# Race -> compatible pantheons. Beastfolk are deliberately Japanese-only.
RACES = {
"human": ("Люди", "Гибкость и обучаемость", ["greek","egyptian","norse"], "minecraft:iron_sword", "minecraft:generic.attack_damage", 0.15),
"elf": ("Эльфы", "Чуткость к природе и магии", ["celtic","norse","slavic","japanese"], "minecraft:bow", "minecraft:generic.movement_speed", 0.008),
"dwarf": ("Дварфы", "Крепкое телосложение и мастерство кузни", ["norse","greek","slavic","mesopotamian"], "minecraft:iron_pickaxe", "minecraft:generic.armor", 0.8),
"orc": ("Орки", "Сила и стойкость в бою", ["slavic","aztec","hindu","norse"], "minecraft:iron_axe", "minecraft:generic.attack_damage", 0.3),
"beastfolk": ("Зверолюди", "Инстинкты, ловкость и связь с японскими ками", ["japanese"], "minecraft:fox_spawn_egg", "minecraft:generic.movement_speed", 0.009),
"dragonborn": ("Драконорождённые", "Драконья кровь и врождённая стойкость", ["chinese","aztec","greek","polynesian"], "minecraft:dragon_head", "minecraft:generic.max_health", 1.0),
"fairy": ("Феи", "Лёгкость, природная магия и быстрый полёт", ["celtic","japanese","greek","norse"], "minecraft:allay_spawn_egg", "minecraft:generic.movement_speed", 0.012),
"undead": ("Нежить", "Сопротивление смерти и связь с загробным миром", ["egyptian","greek","japanese","norse"], "minecraft:skeleton_skull", "minecraft:generic.armor", 0.5),
"construct": ("Конструкты", "Руническая прочность и точность механизмов", ["chinese","greek","mesopotamian","slavic"], "minecraft:iron_block", "minecraft:generic.max_health", 1.2),
"sea_folk": ("Морской народ", "Приспособленность к воде и морским глубинам", ["polynesian","greek","japanese","aztec"], "minecraft:trident", "minecraft:generic.armor", 0.3),
"winged": ("Крылатые", "Контроль высоты и воздушная манёвренность", ["egyptian","greek","norse","celtic"], "minecraft:feather", "minecraft:generic.movement_speed", 0.009),
"giant_descendant": ("Потомки великанов", "Мощь древней крови и выносливость", ["norse","greek","polynesian","slavic"], "minecraft:stone", "minecraft:generic.max_health", 1.0),
"shadowborn": ("Рождённые тенью", "Скрытность и связь с ночными силами", ["greek","egyptian","japanese","mesopotamian"], "minecraft:ender_eye", "minecraft:generic.movement_speed", 0.006),
"demonborn": ("Демонорождённые", "Сила хаоса и сопротивление адскому пламени", ["mesopotamian","hindu","aztec","egyptian"], "minecraft:blaze_powder", "minecraft:generic.attack_damage", 0.25),
}
PANTHEONS = {"GREEK":"greek","NORSE":"norse","EGYPTIAN":"egyptian","JAPANESE":"japanese",
"SLAVIC":"slavic","CELTIC":"celtic","CHINESE":"chinese","HINDU":"hindu","AZTEC":"aztec",
"MESOPOTAMIAN":"mesopotamian","POLYNESIAN":"polynesian"}
FOCUS = {
"COMBAT": ("minecraft:generic.attack_damage", 0.15),
"MAGIC": ("minecraft:generic.max_health", 0.25),
"DEFENSE": ("minecraft:generic.armor", 0.25),
"RECOVERY": ("minecraft:generic.max_health", 0.35),
"EXPLORATION": ("minecraft:generic.movement_speed", 0.003),
"ELEMENTAL": ("minecraft:generic.attack_damage", 0.10),
"BALANCED": ("minecraft:generic.armor", 0.15),
}
PHASES = {1:"Пробуждение",2:"Возвышение",3:"Трансценденция",4:"Воплощение"}
ROLE = {
"dominion": ("Власть","minecraft:generic.attack_damage",(0.20,0.25,0.30,0.35),"minecraft:lightning_rod"),
"ward": ("Эгида","minecraft:generic.armor",(0.25,0.35,0.45,0.55),"minecraft:shield"),
"grace": ("Грация","minecraft:generic.movement_speed",(0.003,0.004,0.005,0.006),"minecraft:feather"),
}
def put(root, rel, value):
    path = root / rel
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
def oid(path): return f"{NS}:{path}"
def pid(path): return f"{NS}:{path}"
def origin_cond(origin, layer): return {"type":"origins:origin","origin":origin,"layer":layer}
def floor_cond(level): return {"type":"origins:resource","resource":pid("floor_progress"),"comparison":">=","compare_to":level}
def and_cond(items): return items[0] if len(items)==1 else {"type":"origins:and","conditions":items}
def attr_power(attr, value, label):
    return {"type":"origins:attribute","modifier":{"attribute":attr,"operation":"addition","value":value,"name":label}}
def main(out, catalog):
    source = catalog.read_text(encoding="utf-8")
    entries = re.findall(r'deity\(\s*"([^"]+)"\s*,\s*"([^"]+)"\s*,\s*Pantheon\.([A-Z_]+)\s*,\s*Focus\.([A-Z_]+)', source)
    if len(entries) != 65 or len({e[0] for e in entries}) != 65:
        raise SystemExit(f"DivineCatalog mismatch: expected 65 unique entries, got {len(entries)}")
    deities = []
    for deity_id, name, pantheon, focus in entries:
        slug = PANTHEONS.get(pantheon)
        if slug is None or deity_id not in THEMES:
            raise SystemExit(f"Missing theme/pantheon mapping for {deity_id}/{pantheon}")
        deities.append((deity_id, name, slug, focus))
    if set(THEMES) != {d[0] for d in deities}:
        raise SystemExit("THEMES and DivineCatalog IDs are not identical")
    out.mkdir(parents=True, exist_ok=True)
    data, lang_ru, lang_en = out/"data", {}, {}
    put(data, f"{NS}/powers/floor_progress.json", {"type":"origins:resource","min":1,"max":100,"start_value":1,"hud_render":{"should_render":False}})
    race_ids = []
    for i, (race, (name, desc, _pantheons, icon, attr, val)) in enumerate(RACES.items()):
        rid = oid(f"races/{race}"); race_ids.append(rid)
        put(data, f"{NS}/powers/races/{race}_heritage.json", attr_power(attr,val,f"Наследие: {name}"))
        put(data, f"{NS}/powers/races/{race}_open_patron.json", {
            "type":"origins:action_on_callback",
            "entity_action_chosen":{"type":"origins:execute_command","command":"worldsbeyond deity prompt_patron","permission_level":4}})
        put(data, f"{NS}/origins/races/{race}.json", {"powers":[pid("floor_progress"),pid(f"races/{race}_heritage"),pid(f"races/{race}_open_patron")],"icon":icon,"order":i,"impact":1})
        lang_ru[f"origin.worldsbeyond.races/{race}.name"] = name
        lang_ru[f"origin.worldsbeyond.races/{race}.description"] = desc
        lang_en[f"origin.worldsbeyond.races/{race}.name"] = race.replace("_"," ").title()
        lang_en[f"origin.worldsbeyond.races/{race}.description"] = desc
    put(data,"origins/origin_layers/origin.json",{"replace":True,"order":0,"name":"layer.origins.origin.name","origins":race_ids})
    lang_ru["layer.origins.origin.name"]="расы Worlds Beyond"
    lang_en["layer.origins.origin.name"]="Worlds Beyond races"
    eligible = defaultdict(list)
    for race, (_n,_d,pantheons,*_rest) in RACES.items():
        for deity_id, name, pantheon, focus in deities:
            if pantheon in pantheons: eligible[race].append(oid(f"patrons/{deity_id}"))
    patron_groups=[]
    for race, origins in eligible.items():
        patron_groups.append({"condition":origin_cond(oid(f"races/{race}"),"origins:origin"),"origins":origins})
    put(data,f"{NS}/origin_layers/patron.json",{"order":1,"name":"layer.worldsbeyond.patron.name","origins":patron_groups,"allow_random":False})
    lang_ru["layer.worldsbeyond.patron.name"]="божественного покровителя"
    lang_en["layer.worldsbeyond.patron.name"]="divine patron"
    for index,(deity_id,name,pantheon,focus) in enumerate(deities):
        aspects=THEMES[deity_id]
        attr,val=FOCUS[focus]
        dp=f"patrons/{deity_id}_boon"
        sp=f"patrons/{deity_id}_sync"
        put(data,f"{NS}/powers/{dp}.json",attr_power(attr,val,f"Дар {name}"))
        action={"type":"origins:execute_command","command":f"worldsbeyond deity origins_sync {deity_id}","permission_level":4}
        put(data,f"{NS}/powers/{sp}.json",{"type":"origins:action_on_callback","entity_action_gained":action,"entity_action_added":action,"entity_action_chosen":action})
        path=f"patrons/{deity_id}"
        put(data,f"{NS}/origins/{path}.json",{"powers":[pid(dp),pid(sp)],"icon":"minecraft:amethyst_shard","order":index,"impact":1})
        lang_ru[f"origin.worldsbeyond.{path}.name"]=name
        lang_ru[f"origin.worldsbeyond.{path}.description"]=f"Покровительство {name}. Четыре фазы, 81 завершённый путь. Направления: {', '.join(aspects)}."
        lang_en[f"origin.worldsbeyond.{path}.name"]=name
        lang_en[f"origin.worldsbeyond.{path}.description"]=f"Patronage of {name}. Four phases and 81 completed paths. Aspects: {', '.join(aspects)}."
    for phase in range(1,5):
        action={"type":"origins:execute_command","command":f"worldsbeyond deity evolution_chosen {phase}","permission_level":4}
        put(data,f"{NS}/powers/evolution/phase_{phase}_chosen.json",{"type":"origins:action_on_callback","entity_action_gained":action,"entity_action_added":action,"entity_action_chosen":action})
    phase_layers={p:[] for p in range(1,5)}
    phase_counts=defaultdict(int)
    for deity_id,name,pantheon,focus in deities:
        aspects=THEMES[deity_id]
        for phase in range(1,5):
            for role,(label,attribute,values,icon) in ROLE.items():
                put(data,f"{NS}/powers/evolution/{deity_id}/phase_{phase}_{role}.json",
                    attr_power(attribute,values[phase-1],f"{name}: {label} — фаза {phase}"))
        for phase in range(1,5):
            threshold=phase*15
            parents=[""] if phase==1 else ["".join(map(str,p)) for p in product((1,2,3),repeat=phase-1)]
            for parent in parents:
                children=[]
                for branch,(role,(label,attribute,values,icon)) in enumerate(ROLE.items(),start=1):
                    code=f"{parent}{branch}"
                    path=f"divine/{deity_id}/p{phase}_{code}"
                    children.append(oid(path))
                    route=[aspects[int(ch)-1] for ch in code]
                    name_key=" → ".join(route)
                    title=f"{PHASES[phase]}: {route[-1]} [{' / '.join(route)}]"
                    put(data,f"{NS}/origins/{path}.json",{"powers":[pid(f"evolution/{deity_id}/phase_{phase}_{role}"),pid(f"evolution/phase_{phase}_chosen")],"icon":icon,"order":branch-1,"impact":1})
                    lang_ru[f"origin.worldsbeyond.{path}.name"]=title
                    lang_ru[f"origin.worldsbeyond.{path}.description"]=f"Этаж {threshold}. {name}: {name_key}. Выбор продолжает именно эту ветвь."
                    lang_en[f"origin.worldsbeyond.{path}.name"]=f"{PHASES[phase]}: {route[-1]} [{' / '.join(route)}]"
                    lang_en[f"origin.worldsbeyond.{path}.description"]=f"Floor {threshold}. {name}: {name_key}. This form continues this exact branch."
                    phase_counts[phase]+=1
                conditions=[origin_cond(oid(f"patrons/{deity_id}"),f"{NS}:patron"),floor_cond(threshold)]
                if phase>1:
                    conditions.append(origin_cond(oid(f"divine/{deity_id}/p{phase-1}_{parent}"),f"{NS}:divine_evolution_{phase-1}"))
                phase_layers[phase].append({"condition":and_cond(conditions),"origins":children})
    for phase in range(1,5):
        layer=f"divine_evolution_{phase}"
        put(data,f"{NS}/origin_layers/{layer}.json",{"order":phase+1,"name":f"layer.{NS}.{layer}.name","origins":phase_layers[phase],"allow_random":False})
        lang_ru[f"layer.{NS}.{layer}.name"]=f"божественной эволюции — фаза {phase}"
        lang_en[f"layer.{NS}.{layer}.name"]=f"divine evolution — phase {phase}"
    assets=out/"assets"/NS/"lang"; assets.mkdir(parents=True,exist_ok=True)
    (assets/"ru_ru.json").write_text(json.dumps(lang_ru,ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
    (assets/"en_us.json").write_text(json.dumps(lang_en,ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
    expected={1:195,2:585,3:1755,4:5265}
    for phase,count in expected.items():
        if phase_counts[phase]!=count: raise SystemExit(f"Phase {phase}: {phase_counts[phase]} != {count}")
    parent_counts={p:len(phase_layers[p]) for p in range(1,5)}
    if parent_counts!={1:65,2:195,3:585,4:1755}: raise SystemExit(f"Parent group counts wrong: {parent_counts}")
    if len(eligible["beastfolk"])!=8: raise SystemExit("Beastfolk must be Japanese-only (8 gods in current catalogue)")
    manifest={"races":14,"deities":65,"forms_per_deity":120,"completed_paths_per_deity":81,
        "completed_deity_paths":5265,"evolution_forms":7800,"phase_forms":expected,
        "layer_parent_groups":parent_counts,"generated_evolution_powers":780}
    (out/"origins_evolution_manifest.json").write_text(json.dumps(manifest,ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
    print(json.dumps(manifest,ensure_ascii=False))
if __name__=="__main__":
    if len(sys.argv)<3: raise SystemExit("usage: generate_origins_evolution.py OUTPUT_DIR DIVINE_CATALOG_JAVA")
    main(Path(sys.argv[1]),Path(sys.argv[2]))
