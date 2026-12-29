"""Import a private LinkedIn preview from JSON on stdin, never publish it."""
import base64
import json
import sys

from main import Item, Proposal, create, db, propose, store_image


def submit(c, data):
    images = data["images"]
    if not 1 <= len(images) <= 10:
        raise ValueError("Informe de uma a dez imagens")
    refs = [store_image(c, base64.b64decode(x, validate=True)) for x in images]
    item = Item(category="LinkedIn", subcategory=data["subcategory"],
                title=data["title"], model="Codex", body="Revisão de prévia")
    proposal = Proposal(action="publish", target=data["target"], body=data["body"], media=refs)
    key = data["reference"]
    if not isinstance(key, str) or not 1 <= len(key) <= 120:
        raise ValueError("Referência inválida")
    i = create(item, (c, None))["id"]
    c.execute("insert into preview_refs values (%s,%s)", (key, i))
    digest = propose(c, i, proposal)
    return {"id": str(i), "digest": digest, "images": len(refs)}


if __name__ == "__main__":
    with db() as connection:
        result = submit(connection, json.load(sys.stdin))
    print(json.dumps(result))
