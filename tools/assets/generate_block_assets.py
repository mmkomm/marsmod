"""Generates the asset and data files of the blocks and items of the mod.

Textures come from art/; block states and shapes follow the vanilla blocks of the same kind.

Writes block states, models, item models, textures, sounds, English names, loot tables, crafting
recipes (with the advancements that show them in the recipe book) and tags into src/main/resources/.

Input (from Minecraft 26.2, not stored in the repository):
  CLIENT_JAR  the vanilla client jar; Gradle keeps it as
              ~/.gradle/caches/neoformruntime/artifacts/minecraft_26.2_client.jar

Usage (needs the Python package Pillow):
  python generate_block_assets.py CLIENT_JAR
"""
import json
import os
import shutil
import sys
import zipfile

from PIL import Image

M = "marsmod"
ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
ART = os.path.join(ROOT, "art")
RES = os.path.join(ROOT, "src", "main", "resources")
ASSETS = os.path.join(RES, "assets", M)
DATA = os.path.join(RES, "data", M)

COLORS = ["white", "black", "brown", "cyan", "gold", "purple", "red", "yellow"]

names = {}        # language file entries
self_drops = []   # blocks that drop themselves
tags = {}         # "block/mineable/pickaxe" -> list of ids
vanilla = None


# ---------- helpers ----------
def write_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def texture(source, target):
    """Copies a texture from art/ without its colour profile, which the game does not need."""
    image = Image.open(os.path.join(ART, source)).convert("RGBA")
    path = os.path.join(ASSETS, "textures", target + ".png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    image.save(path, icc_profile=None, optimize=True)


def art(source):
    """An image of art/ without half transparent pixels (left over from erasing)."""
    image = Image.open(os.path.join(ART, source)).convert("RGBA")
    image.putalpha(image.getchannel("A").point(lambda a: 255 if a >= 128 else 0))
    return image


def save_texture(image, target):
    path = os.path.join(ASSETS, "textures", target + ".png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    image.save(path, optimize=True)


def block_id(name):
    return f"{M}:block/{name}"


def block_model(name, parent, **textures):
    write_json(os.path.join(ASSETS, "models", "block", name + ".json"), {"parent": parent, "textures": textures})


def item_model(name, model):
    write_json(os.path.join(ASSETS, "items", name + ".json"), {"model": {"type": "minecraft:model", "model": model}})


def flat_item(name, layer=None, parent="minecraft:item/generated"):
    write_json(os.path.join(ASSETS, "models", "item", name + ".json"), {"parent": parent, "textures": {"layer0": layer or f"{M}:item/{name}"}})
    item_model(name, f"{M}:item/{name}")


def block_state(name, data):
    write_json(os.path.join(ASSETS, "blockstates", name + ".json"), data)


def vanilla_state(vanilla_name, name, full_block=None, uvlock=True):
    """The block state file of a vanilla block, with the models of ours. full_block: model of the double slab."""
    text = vanilla.read(f"assets/minecraft/blockstates/{vanilla_name}.json").decode("utf-8")
    text = text.replace(f'"minecraft:block/{vanilla_name}', f'"{M}:block/{name}')
    if full_block:
        text = text.replace('"minecraft:block/stone"', f'"{block_id(full_block)}"')
    assert "minecraft:" not in text, (vanilla_name, "model left over")
    data = json.loads(text)
    if not uvlock:
        for variant in data["variants"].values():
            variant.pop("uvlock", None)
    block_state(name, data)


def vanilla_models(vanilla_name, name, **textures):
    """The models of a vanilla block (all files it uses) with our textures."""
    prefix = f"assets/minecraft/models/block/{vanilla_name}"
    state = vanilla.read(f"assets/minecraft/blockstates/{vanilla_name}.json").decode("utf-8")
    item = vanilla.read(f"assets/minecraft/items/{vanilla_name}.json").decode("utf-8")
    for path in vanilla.namelist():
        if path.startswith(prefix) and path.endswith(".json"):
            model = path[len("assets/minecraft/models/block/"):-len(".json")]
            if f'"minecraft:block/{model}"' in state + item:
                suffix = model[len(vanilla_name):]
                block_model(name + suffix, json.loads(vanilla.read(path))["parent"], **textures)


def drops_itself(*blocks):
    self_drops.extend(blocks)


def tag(path, *blocks):
    tags.setdefault(path, []).extend(f"{M}:{b}" for b in blocks)


def named(kind, entries):
    for key, name in entries.items():
        names[f"{kind}.{M}.{key}"] = name


# ---------- recipes ----------
def recipe_book(name, group, ingredients):
    """Shows the recipe in the recipe book as soon as the player has one of the ingredients."""
    criteria = {"has_the_recipe": {"conditions": {"recipe": f"{M}:{name}"}, "trigger": "minecraft:recipe_unlocked"}}
    for i in ingredients:
        criteria["has_" + i.split(":")[1]] = {"conditions": {"items": [{"items": i}]}, "trigger": "minecraft:inventory_changed"}
    write_json(os.path.join(DATA, "advancement", "recipes", name + ".json"), {
        "parent": "minecraft:recipes/root", "criteria": criteria, "requirements": [list(criteria)], "rewards": {"recipes": [f"{M}:{name}"]}})


def shaped(name, pattern, key, count=1, category="misc", result=None):
    key = {k: f"{M}:{v}" for k, v in key.items()}
    assert set("".join(pattern)) - {" "} == set(key), name
    output = {"id": f"{M}:{result or name}"}
    if count > 1:
        output["count"] = count
    write_json(os.path.join(DATA, "recipe", name + ".json"), {
        "type": "minecraft:crafting_shaped", "category": category, "key": key, "pattern": pattern, "result": output})
    recipe_book(name, category, dict.fromkeys(key.values()))


def unpack(item, storage):
    name = f"{item}_from_{storage}"
    write_json(os.path.join(DATA, "recipe", name + ".json"), {
        "type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [f"{M}:{storage}"], "result": {"count": 9, "id": f"{M}:{item}"}})
    recipe_book(name, "misc", [f"{M}:{storage}"])


# ---------- transparent blocks ----------
# Stairs and slabs are built from the eight 8 x 8 x 8 corners of the block. Only the faces that are visible from
# outside are made, and each takes the quarter of the texture that has the frame on its free edges, so that the
# frame follows the outline and no lines appear inside the glass.
FACES = {  # face: (axis, direction along it, u axis, u flipped, v axis, v flipped), as the game maps textures
    "down": (1, -1, 0, False, 2, True), "up": (1, 1, 0, False, 2, False),
    "north": (2, -1, 0, True, 1, True), "south": (2, 1, 0, False, 1, True),
    "west": (0, -1, 2, False, 1, True), "east": (0, 1, 2, True, 1, True)}


def transparent_model(name, corners, stairs_display):
    corners = set(corners)

    def visible(corner, axis, direction):
        n = list(corner)
        n[axis] += direction
        return corner in corners and tuple(n) not in corners

    elements = []
    for corner in sorted(corners):
        faces = {}
        for face, (axis, direction, u_axis, u_flip, v_axis, v_flip) in FACES.items():
            if not visible(corner, axis, direction):
                continue
            u = 1 - corner[u_axis] if u_flip else corner[u_axis]
            v = 1 - corner[v_axis] if v_flip else corner[v_axis]

            def open_edge(edge_axis):   # no glass of the same surface on the other side of the middle line
                n = list(corner)
                n[edge_axis] = 1 - n[edge_axis]
                return not visible(tuple(n), axis, direction)

            line_v, line_h = open_edge(u_axis), open_edge(v_axis)
            parts = [(u * 8, v * 8, u * 8 + 8, v * 8 + 8, "split_v" if line_v else "split_h" if line_h else "block")]
            if line_v and line_h:       # both lines: the row of pixels next to the middle comes from the other texture
                row = 7 if v == 0 else 8
                rest = (0, 7) if v == 0 else (9, 16)
                parts = [(u * 8, rest[0], u * 8 + 8, rest[1], "split_v"), (u * 8, row, u * 8 + 8, row + 1, "split_h")]
            faces[face] = (parts, axis, direction, u_axis, u_flip, v_axis, v_flip)
        for face, (parts, axis, direction, u_axis, u_flip, v_axis, v_flip) in faces.items():
            for u0, v0, u1, v1, sprite in parts:
                start, end = [0, 0, 0], [0, 0, 0]
                start[axis] = end[axis] = corner[axis] * 8 + (8 if direction > 0 else 0)
                start[u_axis], end[u_axis] = (16 - u1, 16 - u0) if u_flip else (u0, u1)
                start[v_axis], end[v_axis] = (16 - v1, 16 - v0) if v_flip else (v0, v1)
                data = {"uv": [u0, v0, u1, v1], "texture": "#" + sprite}
                if start[axis] in (0, 16):
                    data["cullface"] = face
                elements.append({"from": start, "to": end, "faces": {face: data}})
    sprites = {s: {"sprite": block_id("transparent_" + s), "force_translucent": True} for s in ("block", "split_h", "split_v")}
    model = {"parent": "minecraft:block/block", "textures": {"particle": block_id("transparent_block"), **sprites}, "elements": elements}
    if stairs_display:
        model["display"] = json.loads(vanilla.read("assets/minecraft/models/block/stairs.json"))["display"]
    write_json(os.path.join(ASSETS, "models", "block", name + ".json"), model)


def transparent_blocks():
    for part in ("block", "split_h", "split_v", "pane_edge"):
        texture(f"blocks/transparent_{part}.png", f"block/transparent_{part}")
    glass = {"sprite": block_id("transparent_block"), "force_translucent": True}
    edge = {"sprite": block_id("transparent_pane_edge"), "force_translucent": True}

    block_model("transparent_block", "minecraft:block/cube_all", all=glass)
    block_state("transparent_block", {"variants": {"": {"model": block_id("transparent_block")}}})
    item_model("transparent_block", block_id("transparent_block"))

    bottom = [(x, 0, z) for x in (0, 1) for z in (0, 1)]
    transparent_model("transparent_slab", bottom, False)
    transparent_model("transparent_slab_top", [(x, 1, z) for x, _, z in bottom], False)
    vanilla_state("stone_slab", "transparent_slab", "transparent_block")
    item_model("transparent_slab", block_id("transparent_slab"))

    transparent_model("transparent_stairs", bottom + [(1, 1, 0), (1, 1, 1)], True)
    transparent_model("transparent_stairs_inner", bottom + [(1, 1, 0), (1, 1, 1), (0, 1, 1)], True)
    transparent_model("transparent_stairs_outer", bottom + [(1, 1, 1)], True)
    vanilla_state("stone_stairs", "transparent_stairs", uvlock=False)   # the frame turns with the stairs
    item_model("transparent_stairs", block_id("transparent_stairs"))

    vanilla_state("glass_pane", "transparent_pane")
    for part in ("post", "side", "side_alt", "noside", "noside_alt"):
        textures = {"pane": glass} if part.startswith("noside") else {"pane": glass, "edge": edge}
        block_model("transparent_pane_" + part, "minecraft:block/template_glass_pane_" + part, **textures)
    flat_item("transparent_pane", block_id("transparent_block"))


# ---------- models made in Blockbench ----------
def blockbench_model(source, name, offset=(0, 0, 0), texture_name=None, turn=0, display=False):
    """A "Java Block/Item" project of art/models as a block model, moved by offset, and turned clockwise (seen
    from above) by turn degrees around the middle of the block. display: how it is held, from the project."""
    with open(os.path.join(ART, "models", source + ".bbmodel"), encoding="utf-8") as f:
        project = json.load(f)
    width, height = project["resolution"]["width"], project["resolution"]["height"]
    elements = []
    for cube in project["elements"]:
        grow = cube.get("inflate", 0)
        start = [round(a - grow + o, 4) for a, o in zip(cube["from"], offset)]
        end = [round(a + grow + o, 4) for a, o in zip(cube["to"], offset)]
        assert min(start) >= -16 and max(end) <= 32, (name, start, end, "outside of what the game allows")
        faces = {}
        for side, face in cube["faces"].items():
            u0, v0, u1, v1 = face["uv"]
            if face.get("texture") is None or u0 == u1 or v0 == v1:
                continue
            faces[side] = {"uv": [u0 * 16 / width, v0 * 16 / height, u1 * 16 / width, v1 * 16 / height], "texture": "#texture"}
            if face.get("rotation"):
                faces[side]["rotation"] = face["rotation"]
        element = {"from": start, "to": end, "faces": faces}
        if any(cube.get("rotation") or ()):
            x, y, z = cube["rotation"]
            assert not turn, name
            element["rotation"] = {"origin": [a + o for a, o in zip(cube["origin"], offset)], "x": x, "y": y, "z": z}
        if turn:
            element["rotation"] = {"origin": [8, 0, 8], "axis": "y", "angle": -turn}
        elements.append(element)
    sprite = block_id(texture_name or name)
    model = {"parent": "minecraft:block/block", "textures": {"particle": sprite, "texture": sprite}, "elements": elements}
    if display:
        model["display"] = project["display"]
    write_json(os.path.join(ASSETS, "models", "block", name + ".json"), model)


def lantern():
    texture("models/lantern.png", "block/lantern")
    texture("items/lantern.png", "item/lantern")
    # The model stands in the middle of the block (x 7..10, z 7.5..9.5, up to y 3.7)
    blockbench_model("lantern", "lantern_floor", (-0.5, 0, -0.5), "lantern")
    blockbench_model("lantern", "lantern_wall", (-0.5, 6, 6.5), "lantern")      # its back against the wall in the south
    blockbench_model("lantern", "lantern_ceiling", (-0.5, 12.3, -0.5), "lantern")
    turns = {"north": 0, "east": 90, "south": 180, "west": 270}
    variants = {}
    for face in ("floor", "wall", "ceiling"):
        for facing, y in turns.items():
            variants[f"face={face},facing={facing}"] = {"model": block_id("lantern_" + face), **({"y": y} if y else {})}
    block_state("lantern", {"variants": variants})
    flat_item("lantern")


def flag():
    """Two blocks high: the lower half shows the whole model. 16 directions, like a sign."""
    texture("models/flag.png", "block/flag")
    for step in range(4):
        blockbench_model("flag", f"flag_rot_{step}", texture_name="flag", turn=step * 22.5, display=step == 0)
    write_json(os.path.join(ASSETS, "models", "block", "flag_upper.json"), {"textures": {"particle": block_id("flag")}})
    variants = {}
    for rotation in range(16):
        y = rotation // 4 * 90
        variants[f"half=lower,rotation={rotation}"] = {"model": block_id(f"flag_rot_{rotation % 4}"), **({"y": y} if y else {})}
        variants[f"half=upper,rotation={rotation}"] = {"model": block_id("flag_upper")}
    block_state("flag", {"variants": variants})
    item_model("flag", block_id("flag_rot_0"))


# ---------- bed, box, sign ----------
def bed():
    """art/blocks/bed.png has the old layout, with the bed as one box of 16 x 32 x 6; the game now wants a texture per face."""
    sheet = art("blocks/bed.png")
    leg = sheet.crop((0, 41, 12, 44))
    flip, up, left, right = Image.Transpose.FLIP_TOP_BOTTOM, Image.Transpose.ROTATE_180, Image.Transpose.ROTATE_90, Image.Transpose.ROTATE_270
    west, east = sheet.crop((0, 6, 6, 38)).transpose(left), sheet.crop((22, 6, 28, 38)).transpose(right)     # 32 x 6
    sides = {"head_west": west.crop((0, 0, 16, 6)), "foot_west": west.crop((16, 0, 32, 6)),
             "foot_east": east.crop((0, 0, 16, 6)), "head_east": east.crop((16, 0, 32, 6)),
             "head_north": sheet.crop((6, 0, 22, 6)).transpose(up), "foot_south": sheet.crop((22, 0, 38, 6)).transpose(flip)}
    for name, side in sides.items():        # the side in rows 7 to 12, the legs below
        face = Image.new("RGBA", (16, 16))
        face.paste(side, (0, 7))
        face.paste(leg, (0, 13)), face.paste(leg.crop((0, 0, 4, 3)), (12, 13))
        save_texture(face, f"block/bed_{name}")
    save_texture(sheet.crop((6, 6, 22, 22)), "block/bed_head_up")
    save_texture(sheet.crop((6, 22, 22, 38)), "block/bed_foot_up")
    save_texture(sheet.crop((28, 6, 44, 22)), "block/bed_down")
    common = {"particle": block_id("bed_down"), "down": block_id("bed_down")}
    block_model("bed_head", "minecraft:block/template_bed_head", **common, **{f: block_id("bed_head_" + f) for f in ("north", "east", "west", "up")})
    block_model("bed_foot", "minecraft:block/template_bed_foot", **common, **{f: block_id("bed_foot_" + f) for f in ("south", "east", "west", "up")})
    vanilla_state("white_bed", "bed")
    texture("items/bed.png", "item/bed")
    flat_item("bed")
    write_json(os.path.join(DATA, "loot_table", "blocks", "bed.json"), json.loads(
        vanilla.read("data/minecraft/loot_table/blocks/white_bed.json").decode("utf-8").replace("minecraft:white_bed", f"{M}:bed").replace("minecraft:blocks/white_bed", f"{M}:blocks/bed")))


def unfold(width, height, depth, u, v):
    """The six faces of a box in a model texture."""
    return {"down": (u + depth, v, width, depth), "up": (u + depth + width, v, width, depth),
            "west": (u, v + depth, depth, height), "north": (u + depth, v + depth, width, height),
            "east": (u + depth + width, v + depth, depth, height), "south": (u + 2 * depth + width, v + depth, width, height)}


def chest_textures(sheet, width, halves):
    """The chest textures of art/ have the layout from before Minecraft 1.15, where the model stood upside down and
    was turned around the x axis: top and bottom, and front and back, change places, and the images are turned.
    halves: {texture: (first column, width of its part)}; a large chest is cut into two."""
    textures = {name: Image.new("RGBA", (64, 64)) for name in halves}
    for box_width, height, depth, u, v in ((width, 5, 14, 0, 0), (width, 10, 14, 0, 19), (2, 4, 1, 0, 0)):
        old = unfold(box_width, height, depth, u, v)
        for face, other in {"down": "up", "up": "down", "north": "south", "south": "north", "west": "west", "east": "east"}.items():
            x, y, w, h = old[other]
            turn = Image.Transpose.FLIP_TOP_BOTTOM if face in ("down", "up") else Image.Transpose.ROTATE_180
            image = sheet.crop((x, y, x + w, y + h)).transpose(turn)
            for name, (first, part) in halves.items():
                if box_width == 2 and len(halves) == 2:     # the lock: one column for each half
                    first, part = (0, 1) if first == 0 else (1, 1)
                elif box_width == 2:
                    first, part = 0, 2
                if face in ("west", "east"):
                    if len(halves) == 2 and (face == "west") != (first == 0):
                        continue
                    piece = image
                else:                                       # the columns of the back run the other way
                    start = w - first - part if face == "south" else first
                    piece = image.crop((start, 0, start + part, h))
                textures[name].paste(piece, unfold(part, height, depth, u, v)[face][:2])
    for name, image in textures.items():
        save_texture(image, f"entity/chest/{name}")


def box():
    chest_textures(art("blocks/chest.png"), 14, {"box": (0, 14)})
    chest_textures(art("blocks/chest_double.png"), 30, {"box_right": (0, 15), "box_left": (15, 15)})
    texture("gui/box.png", "gui/box")
    write_json(os.path.join(ASSETS, "models", "block", "box.json"), {"textures": {"particle": block_id("white_plastic")}})
    block_state("box", {"variants": {"": {"model": block_id("box")}}})
    write_json(os.path.join(ASSETS, "models", "item", "box.json"), {"parent": "minecraft:item/template_chest", "textures": {"particle": block_id("white_plastic")}})
    write_json(os.path.join(ASSETS, "items", "box.json"), {"model": {
        "type": "minecraft:special", "base": f"{M}:item/box", "model": {"type": "minecraft:chest", "texture": f"{M}:box"}}})


def sign():
    """A board of plastic on a post of light metal."""
    plastic, metal = art("blocks/plastic_white_foritemgeneration.png"), art("blocks/metal_sides.png")
    edge = Image.new("RGBA", (1, 1), tuple(int(c * 0.8) for c in plastic.getpixel((8, 8))[:3]) + (255,))

    def board(width, height, frame=True):
        image = Image.new("RGBA", (width, height))
        for x in range(0, width, 16):
            for y in range(0, height, 16):
                image.paste(plastic, (x, y))
        if frame:
            for x in range(width):
                image.paste(edge, (x, 0)), image.paste(edge, (x, height - 1))
            for y in range(height):
                image.paste(edge, (0, y)), image.paste(edge, (width - 1, y))
        return image

    sheet = board(32, 32, False)
    sheet.paste(board(24, 12), (0, 2)), sheet.paste(board(24, 12), (0, 16))
    sheet.paste(metal.crop((0, 0, 4, 16)), (28, 0)), sheet.paste(metal.crop((0, 0, 4, 16)), (28, 16))
    save_texture(sheet, "block/plastic_sign")

    screen = Image.new("RGBA", (24, 26))                    # behind the text while writing
    screen.paste(board(24, 12), (0, 0)), screen.paste(metal.crop((0, 0, 2, 14)), (11, 12))
    save_texture(screen, "gui/signs/plastic")

    icon = Image.new("RGBA", (16, 16))
    dark = Image.new("RGBA", (1, 1), (70, 70, 74, 255))
    outline = [(x, y) for x in range(1, 15) for y in (1, 10)] + [(x, y) for x in (1, 14) for y in range(1, 11)]
    icon.paste(board(12, 8, False), (2, 2))
    for y in (4, 6):                                        # two lines of writing
        for x in range(4, 12 if y == 4 else 9):
            icon.paste(edge, (x, y))
    icon.paste(metal.crop((0, 0, 2, 4)), (7, 11))
    for x, y in outline + [(6, y) for y in range(11, 15)] + [(9, y) for y in range(11, 15)] + [(7, 15), (8, 15)]:
        icon.paste(dark, (x, y))
    save_texture(icon, "item/plastic_sign")
    flat_item("plastic_sign")

    for ours, theirs in {"plastic_sign": "oak_sign", "plastic_wall_sign": "oak_wall_sign"}.items():
        vanilla_state(theirs, ours)
    for step in range(4):
        block_model(f"plastic_sign_rot_{step}", f"minecraft:block/template_sign_rot_{step}", all=block_id("plastic_sign"), particle=block_id("plastic_plain"))
    block_model("plastic_wall_sign", "minecraft:block/template_wall_sign", all=block_id("plastic_sign"), particle=block_id("plastic_plain"))


# ---------- energy ----------
def animation(target, **data):
    write_json(os.path.join(ASSETS, "textures", target + ".png.mcmeta"), {"animation": data})


def cable():
    """Lines of 2 x 1 pixels on the ground: a straight piece, or a knot with an arm to each connected side."""
    for part in ("straight", "crossing"):
        for suffix in ("", "_active"):
            texture(f"blocks/cable_{part}{suffix}.png", f"block/cable_{part}{suffix}")
    texture("items/cable_item.png", "item/cable")
    flat_item("cable")
    parts = []
    connected = "side|up"
    for suffix, powered in {"": "false", "_active": "true"}.items():
        line, knot = block_id("cable_straight" + suffix), block_id("cable_crossing" + suffix)
        along, end = {"uv": [0, 7, 16, 8], "texture": "#line"}, {"uv": [0, 7, 1, 8], "texture": "#line"}

        def model(name, sprite, *elements):
            write_json(os.path.join(ASSETS, "models", "block", f"cable_{name}{suffix}.json"),
                       {"ambientocclusion": False, "textures": {"particle": line, "line": line, "knot": sprite}, "elements": list(elements)})

        model("line", line, {"from": [0, 0, 7], "to": [16, 1, 9], "faces": {          # from west to east
            "up": {"uv": [0, 7, 16, 9], "texture": "#line"}, "north": along, "south": along, "west": end, "east": end}})
        half = {"uv": [0, 7, 7, 8], "texture": "#line"}
        model("arm", knot, {"from": [7, 0, 0], "to": [9, 1, 7], "faces": {            # to the north
            "up": {"uv": [7, 0, 9, 7], "texture": "#knot"}, "west": half, "east": {"uv": [7, 7, 0, 8], "texture": "#line"}, "north": end}})
        rim = {"uv": [6, 7, 10, 8], "texture": "#line"}
        model("knot", knot, {"from": [6, 0, 6], "to": [10, 1.5, 10], "faces": {
            "up": {"uv": [6, 6, 10, 10], "texture": "#knot"}, **{side: rim for side in ("north", "south", "west", "east")}}})
        wall = {"uv": [0, 7, 16, 8], "texture": "#line", "rotation": 90}
        model("wall", knot, {"from": [7, 0, 0], "to": [9, 16, 1], "faces": {          # up the block in the north
            "south": {"uv": [0, 7, 16, 9], "texture": "#line", "rotation": 90}, "west": wall, "east": wall, "up": end}})

        def part(name, when, y=0):
            terms = [{**w, "powered": powered} for w in when]
            parts.append({"apply": {"model": block_id(f"cable_{name}{suffix}"), **({"y": y} if y else {})}, "when": terms[0] if len(terms) == 1 else {"OR": terms}})

        sides = ["north", "east", "south", "west"]
        part("line", [{"east": connected, "west": connected, "north": "none", "south": "none"}])
        part("line", [{"north": connected, "south": connected, "east": "none", "west": "none"}], 90)
        part("knot", [dict.fromkeys(sides, "none")] + [{a: connected, b: connected} for a in ("north", "south") for b in ("east", "west")]
             + [{side: connected, **{other: "none" for other in sides if other != side}} for side in sides])
        for i, side in enumerate(sides):
            left, opposite, right = sides[i - 1], sides[(i + 2) % 4], sides[(i + 1) % 4]
            part("arm", [{side: connected, left: connected}, {side: connected, right: connected}, {side: connected, opposite: "none"}], i * 90)
            part("wall", [{side: "up"}], i * 90)
    block_state("cable", {"multipart": parts})


def solar_panel():
    texture("models/solar_clean.png", "block/solar_panel")
    blockbench_model("solar", "solar_panel", display=True)         # its panel faces south
    turns = {"south": 0, "west": 90, "north": 180, "east": 270}
    block_state("solar_panel", {"variants": {f"facing={f}": {"model": block_id("solar_panel"), **({"y": y} if y else {})} for f, y in turns.items()}})
    item_model("solar_panel", block_id("solar_panel"))


def battery():
    sides = art("blocks/battery_sides.png")                         # from 100 % at the top to 0 %
    texture("blocks/battery_top.png", "block/battery_top")
    for charge in range(5):
        save_texture(sides.crop((0, (4 - charge) * 16, 16, (5 - charge) * 16)), f"block/battery_side_{charge}")
        block_model(f"battery_{charge}", "minecraft:block/cube_column", side=block_id(f"battery_side_{charge}"), end=block_id("battery_top"))
    block_state("battery", {"variants": {f"charge={c}": {"model": block_id(f"battery_{c}")} for c in range(5)}})
    models = [{"type": "minecraft:model", "model": block_id(f"battery_{c}")} for c in range(5)]
    write_json(os.path.join(ASSETS, "items", "battery.json"), {"model": {
        "type": "minecraft:range_dispatch", "property": f"{M}:charge_step", "fallback": models[0],
        "entries": [{"threshold": c, "model": models[c]} for c in range(1, 5)]}})
    write_json(os.path.join(DATA, "loot_table", "blocks", "battery.json"), {
        "type": "minecraft:block",
        "pools": [{"rolls": 1.0, "entries": [{"type": "minecraft:item", "name": f"{M}:battery", "functions": [
            {"function": "minecraft:copy_components", "include": [f"{M}:charge"], "source": "block_entity"}]}],
            "conditions": [{"condition": "minecraft:survives_explosion"}]}],
        "random_sequence": f"{M}:blocks/battery"})


def powered_light():
    for suffix in ("_idle", "_active"):
        for part in ("sides", "top_bottom"):
            texture(f"blocks/poweredlight_{part}{suffix}.png", f"block/powered_light_{part}{suffix}")
        block_model("powered_light" + suffix, "minecraft:block/cube_column", side=block_id("powered_light_sides" + suffix), end=block_id("powered_light_top_bottom" + suffix))
    animation("block/powered_light_sides_active", frametime=10)
    block_state("powered_light", {"variants": {"active=false": {"model": block_id("powered_light_idle")}, "active=true": {"model": block_id("powered_light_active")}}})
    item_model("powered_light", block_id("powered_light_idle"))


def signal_beacon():
    """Lit for 0.1 s, dark for 2 s. The lit pixels are a second, glowing layer, so that the blinking is seen at night."""
    texture("models/beacon_idle.png", "block/signal_beacon")
    sheet = art("models/beacon_active.png")
    lit, dark = sheet.crop((0, 0, 16, 16)), sheet.crop((0, 16, 16, 32))
    light = Image.new("RGBA", (16, 32))
    for x in range(16):
        for y in range(16):
            if lit.getpixel((x, y)) != dark.getpixel((x, y)):
                light.putpixel((x, y), lit.getpixel((x, y)))
    save_texture(light, "block/signal_beacon_light")
    animation("block/signal_beacon_light", frames=[{"index": 0, "time": 2}, {"index": 1, "time": 40}])
    blockbench_model("beacon", "signal_beacon", display=True)
    path = os.path.join(ASSETS, "models", "block", "signal_beacon.json")
    with open(path, encoding="utf-8") as f:
        model = json.load(f)
    model["display"]["gui"] = {"rotation": [30, 45, 0], "translation": [0, 6, 0], "scale": [1.6, 1.6, 1.6]}     # it is small
    write_json(path, model)
    glow = json.loads(json.dumps(model["elements"][0]))
    glow["from"], glow["to"] = [a - 0.02 for a in glow["from"]], [a + 0.02 for a in glow["to"]]
    glow["light_emission"] = 15
    glow["shade"] = False
    for face in glow["faces"].values():
        face["texture"] = "#light"
    model["textures"]["light"] = block_id("signal_beacon_light")
    model["elements"].append(glow)
    write_json(os.path.join(ASSETS, "models", "block", "signal_beacon_active.json"), model)
    block_state("signal_beacon", {"variants": {"active=false": {"model": block_id("signal_beacon")}, "active=true": {"model": block_id("signal_beacon_active")}}})
    item_model("signal_beacon", block_id("signal_beacon"))


def navigation_tool():
    """Works like the compass of the game, which has one image for each of 32 directions."""
    sheet = art("items/compass_atlas.png")
    for step in range(32):
        save_texture(sheet.crop((0, step * 16, 16, step * 16 + 16)), f"item/navigation_tool_{step:02d}")
        write_json(os.path.join(ASSETS, "models", "item", f"navigation_tool_{step:02d}.json"),
                   {"parent": "minecraft:item/generated", "textures": {"layer0": f"{M}:item/navigation_tool_{step:02d}"}})
    compass = json.loads(vanilla.read("assets/minecraft/items/compass.json").decode("utf-8").replace("minecraft:item/compass_", f"{M}:item/navigation_tool_"))
    write_json(os.path.join(ASSETS, "items", "navigation_tool.json"), {"model": compass["model"]["on_true"]})


# ---------- the blocks ----------
def building_blocks(block, name, side, end):
    """Full block, stairs and slab with the same textures."""
    if side == end:
        block_model(block, "minecraft:block/cube_all", all=side)
    else:
        block_model(block, "minecraft:block/cube_column", side=side, end=end)
    block_state(block, {"variants": {"": {"model": block_id(block)}}})
    textures = {"side": side, "bottom": end, "top": end}
    for suffix, parent in {"_stairs": "stairs", "_stairs_inner": "inner_stairs", "_stairs_outer": "outer_stairs", "_slab": "slab", "_slab_top": "slab_top"}.items():
        block_model(name + suffix, "minecraft:block/" + parent, **textures)
    vanilla_state("stone_stairs", name + "_stairs")
    vanilla_state("stone_slab", name + "_slab", block)
    for item in (block, name + "_stairs", name + "_slab"):
        item_model(item, block_id(item))


def family(block, name, title, mineable=True):
    blocks = (block, name + "_stairs", name + "_slab")
    named("block", {blocks[0]: title, blocks[1]: title.replace(" Block", "") + " Stairs", blocks[2]: title.replace(" Block", "") + " Slab"})
    drops_itself(blocks[0], blocks[1])
    write_json(os.path.join(DATA, "loot_table", "blocks", blocks[2] + ".json"), json.loads(
        vanilla.read("data/minecraft/loot_table/blocks/stone_slab.json").decode("utf-8").replace("minecraft:stone_slab", f"{M}:{blocks[2]}").replace("minecraft:blocks/stone_slab", f"{M}:blocks/{blocks[2]}")))
    tag("block/stairs", blocks[1]), tag("item/stairs", blocks[1])
    tag("block/slabs", blocks[2]), tag("item/slabs", blocks[2])
    if mineable:
        tag("block/mineable/pickaxe", *blocks)
    shaped(blocks[1], ["#  ", "## ", "###"], {"#": block}, 4, "building")
    shaped(blocks[2], ["###"], {"#": block}, 6, "building")


def simple_block(name, title, parent="minecraft:block/cube_all", **textures):
    block_model(name, parent, **textures)
    block_state(name, {"variants": {"": {"model": block_id(name)}}})
    item_model(name, block_id(name))
    named("block", {name: title})
    drops_itself(name)


def main():
    # ----- Work Package 1 blocks: only their tags and names are kept here -----
    tag("block/mineable/pickaxe", "rock", "ice")
    tag("block/mineable/shovel", "regolith_dry", "regolith_loose", "regolith_compact")

    # ----- compact regolith -----
    texture("blocks/regolith_compacted.png", "block/regolith_compact")
    simple_block("regolith_compact", "Compact Regolith", "minecraft:block/cube_column", side=block_id("regolith_compact"), end=block_id("regolith"))
    shaped("regolith_compact", ["##", "##"], {"#": "regolith_loose"}, 1, "building")

    # ----- materials and their storage blocks -----
    materials = {"iron": ("iron", "Iron"), "silicon": ("silicon", "Silicon"), "light_metal": ("lightmetal", "Light Metal")}
    for material, (art, title) in materials.items():
        texture(f"items/{art}.png", f"item/{material}")
        texture(f"blocks/{art}_storage.png", f"block/{material}_storage")
        simple_block(material + "_storage", f"Raw {title} Block", all=block_id(material + "_storage"))
    texture("items/container_plastic.png", "item/plastic")      # placeholder until there is an icon of plastic granules
    for part in ("top", "bottom", "sides"):
        texture(f"blocks/plasticstorage_{part}.png", f"block/plastic_storage_{part}")
    simple_block("plastic_storage", "Plastic Storage Block", "minecraft:block/cube_bottom_top",
                 top=block_id("plastic_storage_top"), bottom=block_id("plastic_storage_bottom"), side=block_id("plastic_storage_sides"))
    for material in (*materials, "plastic"):
        flat_item(material)
        tag("block/mineable/pickaxe", material + "_storage")
        shaped(material + "_storage", ["###"] * 3, {"#": material}, 1, "building")
        unpack(material, material + "_storage")
    texture("items/electronics.png", "item/electronics")
    flat_item("electronics")
    named("item", {"iron": "Iron", "silicon": "Silicon", "light_metal": "Light Metal", "plastic": "Plastic", "electronics": "Electronics"})

    # ----- tanks -----
    for tank, (art, title) in {"empty_tank": ("empty", "Empty Tank"), "water_tank": ("water", "Water Tank"), "carbon_dioxide_tank": ("carbondioxide", "Carbon Dioxide Tank"),
                               "oxygen_tank": ("oxygen", "Oxygen Tank"), "methane_tank": ("methane", "Methane Tank")}.items():
        texture(f"items/container_{art}.png", f"item/{tank}")
        flat_item(tank)
        named("item", {tank: title})
    shaped("empty_tank_from_light_metal", ["#", "#"], {"#": "light_metal"}, result="empty_tank")
    shaped("empty_tank_from_iron", ["#", "#"], {"#": "iron"}, result="empty_tank")

    # ----- tools -----
    for tool, title in {"shovel": "Shovel", "hammer": "Hammer"}.items():
        texture(f"items/{tool}.png", f"item/{tool}")
        flat_item(tool, parent="minecraft:item/handheld")
        named("item", {tool: title})
    texture("items/brush.png", "item/brush")
    brush_item = vanilla.read("assets/minecraft/items/brush.json").decode("utf-8").replace('"minecraft:item/', f'"{M}:item/')
    write_json(os.path.join(ASSETS, "items", "brush.json"), json.loads(brush_item))
    for suffix in ("", "_brushing_0", "_brushing_1", "_brushing_2"):
        model = json.loads(vanilla.read(f"assets/minecraft/models/item/brush{suffix}.json"))
        model["textures"]["layer0"] = f"{M}:item/brush"
        write_json(os.path.join(ASSETS, "models", "item", f"brush{suffix}.json"), model)
    named("item", {"brush": "Brush"})
    shaped("shovel", ["I", "P", "P"], {"I": "iron", "P": "plastic"}, 1, "equipment")
    shaped("hammer", ["II", "P ", "P "], {"I": "iron", "P": "plastic"}, 1, "equipment")
    shaped("brush", ["P", "L"], {"P": "plastic", "L": "light_metal"}, 1, "equipment")
    tags["item/mars_tool_materials"] = [f"{M}:iron"]
    for path, item in {"item/shovels": "shovel", "item/pickaxes": "hammer", "item/enchantable/durability": "brush"}.items():
        tag(path, item)

    # ----- building blocks -----
    # The full blocks are made in the EPU processor; their stairs and slabs are cut in the crafting grid.
    for part in ("sides", "top_bottom"):
        texture(f"blocks/metal_{part}.png", f"block/metal_{part}")
        texture(f"blocks/composite_{part}.png", f"block/composite_{part}")
    for name, title in {"metal": "Metal Block", "composite": "Composite Block"}.items():
        building_blocks(name + "_block", name, block_id(name + "_sides"), block_id(name + "_top_bottom"))
        family(name + "_block", name, title)
    for color in COLORS:
        name = color + "_plastic"
        texture(f"blocks/plastic_{color}.png", f"block/{name}")
        building_blocks(name, name, block_id(name), block_id(name))
        family(name, name, f"{color.capitalize()} Plastic Block")
    transparent_blocks()
    family("transparent_block", "transparent", "Transparent Block")
    named("block", {"transparent_pane": "Transparent Pane"})
    drops_itself("transparent_pane")
    tag("block/mineable/pickaxe", "transparent_pane")
    tag("block/impermeable", "transparent_block")

    # ----- parts of plastic: plain texture, as the small shapes would show pieces of the pattern of the block -----
    texture("blocks/plastic_white_foritemgeneration.png", "block/plastic_plain")
    plain = block_id("plastic_plain")
    for ours, (theirs, title) in {"plastic_fence": ("oak_fence", "Plastic Fence"), "plastic_fence_gate": ("oak_fence_gate", "Plastic Fence Gate"),
                                  "plastic_pressure_plate": ("stone_pressure_plate", "Plastic Pressure Plate"), "plastic_button": ("stone_button", "Plastic Button")}.items():
        vanilla_state(theirs, ours)
        vanilla_models(theirs, ours, texture=plain)
        item_model(ours, block_id(ours + ("_inventory" if ours in ("plastic_fence", "plastic_button") else "")))
        named("block", {ours: title})
        drops_itself(ours)
        tag("block/mineable/pickaxe", ours)
    texture("blocks/ladder.png", "block/plastic_ladder")
    vanilla_state("ladder", "plastic_ladder")
    ladder = json.loads(vanilla.read("assets/minecraft/models/block/ladder.json"))
    ladder["textures"] = {"particle": block_id("plastic_ladder"), "texture": block_id("plastic_ladder")}
    write_json(os.path.join(ASSETS, "models", "block", "plastic_ladder.json"), ladder)
    flat_item("plastic_ladder", block_id("plastic_ladder"))
    named("block", {"plastic_ladder": "Plastic Ladder"})
    drops_itself("plastic_ladder")
    tag("block/mineable/pickaxe", "plastic_ladder")
    tag("block/climbable", "plastic_ladder")
    for kind in ("block", "item"):
        tag(kind + "/fences", "plastic_fence"), tag(kind + "/fence_gates", "plastic_fence_gate"), tag(kind + "/buttons", "plastic_button")
        tag(kind + "/doors", "door"), tag(kind + "/trapdoors", "trapdoor")
    tag("block/pressure_plates", "plastic_pressure_plate")
    tag("block/mob_interactable_doors", "door")
    shaped("plastic_fence", ["P P"] * 3, {"P": "plastic"}, 6)
    shaped("plastic_fence_gate", ["P P", "PPP"], {"P": "plastic"})
    shaped("plastic_pressure_plate", ["PP"], {"P": "plastic"})
    shaped("plastic_button", ["P"], {"P": "plastic"})
    shaped("plastic_ladder", ["P P", "PPP", "P P"], {"P": "plastic"}, 3)

    # ----- door and trapdoor -----
    for half in ("top", "bottom"):
        texture(f"blocks/door_{half}.png", f"block/door_{half}")
    vanilla_state("iron_door", "door")
    vanilla_models("iron_door", "door", top=block_id("door_top"), bottom=block_id("door_bottom"))
    texture("items/door.png", "item/door")
    flat_item("door")
    texture("blocks/trapdoor.png", "block/trapdoor")
    vanilla_state("oak_trapdoor", "trapdoor")
    vanilla_models("oak_trapdoor", "trapdoor", texture=block_id("trapdoor"))
    item_model("trapdoor", block_id("trapdoor_bottom"))
    named("block", {"door": "Door", "trapdoor": "Trapdoor"})
    write_json(os.path.join(DATA, "loot_table", "blocks", "door.json"), json.loads(
        vanilla.read("data/minecraft/loot_table/blocks/iron_door.json").decode("utf-8").replace("minecraft:iron_door", f"{M}:door").replace("minecraft:blocks/iron_door", f"{M}:blocks/door")))
    drops_itself("trapdoor")
    tag("block/mineable/pickaxe", "door", "trapdoor")
    shaped("door", ["##"] * 3, {"#": "iron"}, 3)
    shaped("trapdoor", ["##"] * 2, {"#": "iron"})

    # ----- truss and lantern -----
    texture("models/lattice.png", "block/truss")
    blockbench_model("lattice", "truss")
    block_state("truss", {"variants": {"": {"model": block_id("truss")}}})
    item_model("truss", block_id("truss"))
    lantern()
    named("block", {"truss": "Truss", "lantern": "Lantern"})
    drops_itself("truss", "lantern")
    tag("block/mineable/pickaxe", "truss", "lantern")
    shaped("truss", ["###"] * 2, {"#": "iron"}, 12, "building")
    shaped("lantern", ["P", "E"], {"P": "plastic", "E": "electronics"}, 32)

    # ----- furniture -----
    flag(), bed(), box(), sign()
    named("block", {"flag": "Flag", "bed": "Bed", "box": "Box", "plastic_sign": "Plastic Sign"})
    names[f"container.{M}.large_box"] = "Large Box"
    door_loot = vanilla.read("data/minecraft/loot_table/blocks/iron_door.json").decode("utf-8")
    write_json(os.path.join(DATA, "loot_table", "blocks", "flag.json"), json.loads(
        door_loot.replace("minecraft:iron_door", f"{M}:flag").replace("minecraft:blocks/iron_door", f"{M}:blocks/flag")))
    write_json(os.path.join(DATA, "loot_table", "blocks", "box.json"), json.loads(
        vanilla.read("data/minecraft/loot_table/blocks/chest.json").decode("utf-8").replace("minecraft:chest", f"{M}:box").replace("minecraft:blocks/chest", f"{M}:blocks/box")))
    drops_itself("plastic_sign")
    tag("block/mineable/pickaxe", "flag", "bed", "box", "plastic_sign", "plastic_wall_sign")
    tag("block/beds", "bed"), tag("item/beds", "bed")
    tag("block/standing_signs", "plastic_sign"), tag("block/wall_signs", "plastic_wall_sign"), tag("item/signs", "plastic_sign")
    shaped("flag", ["PP", "L ", "L "], {"P": "plastic", "L": "light_metal"})
    shaped("bed", ["PPP", "L L"], {"P": "plastic", "L": "light_metal"})
    shaped("box", ["PPP", "P P", "PPP"], {"P": "plastic"})
    shaped("plastic_sign", ["PPP", "PPP", " L "], {"P": "plastic", "L": "light_metal"}, 3)

    # ----- energy -----
    cable(), solar_panel(), battery(), powered_light(), signal_beacon(), navigation_tool()
    named("block", {"cable": "Cable", "solar_panel": "Solar Panel", "battery": "Battery", "powered_light": "Powered Light", "signal_beacon": "Signal Beacon"})
    named("item", {"navigation_tool": "Navigation Tool"})
    named("message", {"power": "Energy: produces %s, needs %s", "power.batteries": ", batteries %s%%", "power.none": "Not connected to any device",
                      "battery": "This battery: %s%%. ", "navigation": "Nearest signal beacon: %s blocks away", "navigation.none": "No signal beacon found"})
    named("tooltip", {"battery": "Charge: %s%%"})
    drops_itself("cable", "solar_panel", "powered_light", "signal_beacon")
    tag("block/mineable/pickaxe", "solar_panel", "battery", "powered_light", "signal_beacon")
    shaped("cable", ["PPP", "LLL", "PPP"], {"P": "plastic", "L": "light_metal"}, 12)
    shaped("solar_panel", ["SSS", "SES", "LLL"], {"S": "silicon", "E": "electronics", "L": "light_metal"})
    shaped("battery", ["PPP", "IEI", "PPP"], {"P": "plastic", "I": "iron", "E": "electronics"})
    shaped("powered_light", ["GGG", "GEG", "GGG"], {"G": "transparent_pane", "E": "electronics"})
    shaped("signal_beacon", ["E", "P", "P"], {"E": "electronics", "P": "plastic"})
    shaped("navigation_tool", [" L ", "LEL", " L "], {"L": "light_metal", "E": "electronics"}, 1, "equipment")

    # ----- sounds -----
    os.makedirs(os.path.join(ASSETS, "sounds", "block"), exist_ok=True)
    sounds = {}
    for action, subtitle in {"open": "Door opens", "close": "Door closes"}.items():
        shutil.copyfile(os.path.join(ART, "sounds", f"door_{action}.ogg"), os.path.join(ASSETS, "sounds", "block", f"door_{action}.ogg"))
        sounds[f"block.door.{action}"] = {"sounds": [f"{M}:block/door_{action}"], "subtitle": f"subtitles.{M}.block.door.{action}"}
        names[f"subtitles.{M}.block.door.{action}"] = subtitle
    for loop, (event, subtitle) in {"power_loop": ("block.power", "Energy buzzes")}.items():
        shutil.copyfile(os.path.join(ART, "sounds", loop + ".ogg"), os.path.join(ASSETS, "sounds", "block", loop + ".ogg"))
        sounds[event] = {"sounds": [f"{M}:block/{loop}"], "subtitle": f"subtitles.{M}.{event}"}
        names[f"subtitles.{M}.{event}"] = subtitle
    write_json(os.path.join(ASSETS, "sounds.json"), sounds)

    # ----- loot tables, tags, names -----
    for block in self_drops:
        write_json(os.path.join(DATA, "loot_table", "blocks", block + ".json"), {
            "type": "minecraft:block",
            "pools": [{"rolls": 1.0, "entries": [{"type": "minecraft:item", "name": f"{M}:{block}"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}],
            "random_sequence": f"{M}:blocks/{block}"})
    for path, values in tags.items():
        namespace = M if path == "item/mars_tool_materials" else "minecraft"
        write_json(os.path.join(RES, "data", namespace, "tags", *path.split("/")) + ".json", {"values": values})
    language = os.path.join(ASSETS, "lang", "en_us.json")
    with open(language, encoding="utf-8") as f:
        existing = json.load(f)
    existing.update(names)
    write_json(language, existing)


if __name__ == "__main__":
    with zipfile.ZipFile(sys.argv[1]) as vanilla:
        main()
