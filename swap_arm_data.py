import json, shutil, os
A = r"C:\Users\12570\Desktop\better-z1\src\main\resources\assets\better-z1\animations\zombie_king.animation.json"
BK = r"C:\Users\12570\Desktop\better-z1\backups"
os.makedirs(BK, exist_ok=True)
shutil.copy2(A, os.path.join(BK, "zombie_king_animation_臂互换before.json"))

a = json.load(open(A, encoding="utf-8"))
for aname, spec in a["animations"].items():
    b = spec["bones"]
    l = b.get("arm_left")
    r = b.get("arm_right")
    if l is None or r is None:
        print(aname, "跳过（缺一边）"); continue
    b["arm_left"], b["arm_right"] = r, l
    print(f"{aname}: arm_left <- 原arm_right {r.get('rotation')} | arm_right <- 原arm_left {l.get('rotation')}")
json.dump(a, open(A, "w", encoding="utf-8"), ensure_ascii=False, indent="\t")
print("已写入")
