import urllib.request
import json
import base64

def get_head(category, keyword):
    url = f"https://minecraft-heads.com/scripts/api.php?cat={category}"
    req = urllib.request.Request(url, headers={'User-Agent': 'Mozilla/5.0'})
    resp = urllib.request.urlopen(req).read().decode('utf-8')
    data = json.loads(resp)
    for head in data:
        if keyword.lower() in head['name'].lower():
            return head['value']
    return None

gear = get_head('decoration', 'gear')
stats = get_head('decoration', 'book')
with open('heads_base64.txt', 'w') as f:
    f.write(f"Gear: {gear}\n")
    f.write(f"Stats: {stats}\n")
