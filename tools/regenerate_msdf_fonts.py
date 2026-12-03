#!/usr/bin/env python3
"""Generate, losslessly optimize, or verify CrystalConfig's shared MSDF atlas.

Generation: fonttools, Pillow, zopfli and msdf-atlas-gen. Optimization: Pillow
and zopfli only. Verification: Python standard library only.
"""

import argparse
from collections import defaultdict
from io import BytesIO
import json
import math
import os
from pathlib import Path
import re
import shutil
import struct
import subprocess
import tempfile
import traceback
import zipfile
import zlib

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "crystal-config/src/main/resources/assets/crystalconfig"
FONT_INPUTS = ROOT / "tools/fonts"
DESTINATION_JSON = ASSETS / "msdf/shared.json"
DESTINATION_PNG = ASSETS / "textures/msdf/shared.png"
FACES = {"regular": "text", "medium": "text", "semibold": "text",
         "fallback-symbols": "symbols", "media-brands": "media-brands"}
CHARSET_LINE = re.compile(r"(?:0x([0-9a-fA-F]+)|\[0x([0-9a-fA-F]+),\s*0x([0-9a-fA-F]+)\])")


# Horizontal OpenType PairPos formats 1/2, extension lookups, default language
# systems and legacy kern. This deliberately is not a shaping engine.
def _script_tag(cp):
    from fontTools.unicodedata import script, ot_tags_from_script
    value = script(chr(cp))
    if value in ('Zyyy', 'Zinh', 'Zzzz'):
        return None
    tags = ot_tags_from_script(value)
    if not tags:
        raise ValueError(f'No OpenType script tag for U+{cp:04X} ({value!r})')
    return tags[0]


def _active_lookups(gpos, tag):
    scripts = {record.ScriptTag: record.Script for record in gpos.ScriptList.ScriptRecord}
    selected = scripts.get(tag, scripts.get('DFLT'))
    if selected is None or selected.DefaultLangSys is None:
        return []
    lang = selected.DefaultLangSys
    feature_ids = list(lang.FeatureIndex)
    if lang.ReqFeatureIndex != 0xFFFF:
        feature_ids.append(lang.ReqFeatureIndex)
    indices = set()
    for index in feature_ids:
        feature = gpos.FeatureList.FeatureRecord[index]
        if feature.FeatureTag == 'kern':
            indices.update(feature.Feature.LookupListIndex)
    return [gpos.LookupList.Lookup[index] for index in sorted(indices)]


def _pair_subtables(lookup):
    for subtable in lookup.SubTable:
        if lookup.LookupType == 9:
            if subtable.ExtensionLookupType != 2:
                continue
            subtable = subtable.ExtSubTable
        elif lookup.LookupType != 2:
            continue
        yield subtable


def _ignored(font, lookup, glyph):
    if 'GDEF' not in font:
        return False
    gdef = font['GDEF'].table
    classes = getattr(gdef, 'GlyphClassDef', None)
    glyph_class = classes.classDefs.get(glyph, 0) if classes else 0
    flags = lookup.LookupFlag
    if glyph_class == 1 and flags & 2 or glyph_class == 2 and flags & 4:
        return True
    if glyph_class != 3:
        return False
    if flags & 8:
        return True
    if flags & 16:
        return glyph not in gdef.MarkGlyphSetsDef.Coverage[lookup.MarkFilteringSet].glyphs
    mark_type = flags >> 8
    mark_classes = getattr(gdef, 'MarkAttachClassDef', None)
    return bool(mark_type and (mark_classes is None or mark_classes.classDefs.get(glyph, 0) != mark_type))


def _advance(value1, value2):
    # The runtime implements an adjustment to the first glyph's advance. Do
    # not silently misinterpret placement or second-glyph positioning as that.
    for value, supported in ((value1, {'XAdvance'}), (value2, set())):
        if value is not None and any(v for key, v in vars(value).items() if key not in supported):
            return None
    return getattr(value1, 'XAdvance', 0) if value1 is not None else 0


def _lookup_pairs(font, lookup, glyphs):
    """Resolve the first matching subtable per glyph pair (OpenType lookup semantics)."""
    allowed = glyphs - {glyph for glyph in glyphs if _ignored(font, lookup, glyph)}
    matched = {}
    for sub in _pair_subtables(lookup):
        if sub.Format == 1:
            for left, pairset in zip(sub.Coverage.glyphs, sub.PairSet):
                if left not in allowed:
                    continue
                for pair in pairset.PairValueRecord:
                    if pair.SecondGlyph in allowed:
                        matched.setdefault((left, pair.SecondGlyph), _advance(pair.Value1, pair.Value2))
        elif sub.Format == 2:
            left_classes = sub.ClassDef1.classDefs
            right_classes = sub.ClassDef2.classDefs
            right_groups = defaultdict(list)
            for right in allowed:
                right_groups[right_classes.get(right, 0)].append(right)
            for left in set(sub.Coverage.glyphs) & allowed:
                row = sub.Class1Record[left_classes.get(left, 0)].Class2Record
                for cls, rights in right_groups.items():
                    value = _advance(row[cls].Value1, row[cls].Value2)
                    for right in rights:
                        matched.setdefault((left, right), value)
        else:
            raise ValueError(f'Unsupported GPOS PairPos format: {sub.Format}')
    return matched


def extract_kerning(path, points):
    """Return msdf-atlas-gen-style pair advances in em units."""
    from fontTools.ttLib import TTFont
    with TTFont(path) as font:
        cmap = font.getBestCmap()
        if cmap is None:
            raise ValueError(f"{path}: no Unicode cmap available")
        missing = points - cmap.keys()
        if missing:
            raise ValueError(f"{path}: missing Unicode glyphs: "
                             + ", ".join(f"U+{cp:04X}" for cp in sorted(missing)))
        by_cp = {cp: cmap[cp] for cp in sorted(points)}
        glyphs = set(by_cp.values())
        scripts = {cp: _script_tag(cp) for cp in by_cp}
        tags = {tag for tag in scripts.values() if tag} | {'DFLT'}
        units = font['head'].unitsPerEm
        legacy = defaultdict(int)
        if 'kern' in font:
            for table in font['kern'].kernTables:
                # Horizontal, non-cross-stream, non-minimum format 0 tables.
                if table.format != 0 or not table.coverage & 1 or table.coverage & 6:
                    continue
                for pair, amount in table.kernTable.items():
                    if table.coverage & 8:
                        legacy[pair] = amount
                    else:
                        legacy[pair] += amount
        tables = {}
        lookup_cache = {}
        for tag in tags:
            lookups = _active_lookups(font['GPOS'].table, tag) if 'GPOS' in font else []
            if not lookups:
                tables[tag] = legacy
                continue
            amounts = defaultdict(int)
            unsupported = set()
            for lookup in lookups:
                if id(lookup) not in lookup_cache:
                    lookup_cache[id(lookup)] = _lookup_pairs(font, lookup, glyphs)
                for pair, amount in lookup_cache[id(lookup)].items():
                    if amount is None:
                        unsupported.add(pair)
                    elif amount:
                        amounts[pair] += amount
            for pair in unsupported:
                amounts.pop(pair, None)
            tables[tag] = amounts
        result = []
        for left, left_glyph in by_cp.items():
            for right, right_glyph in by_cp.items():
                tag = scripts[left] or scripts[right] or 'DFLT'
                amount = tables[tag].get((left_glyph, right_glyph), 0)
                if amount:
                    result.append({'unicode1': left, 'unicode2': right, 'advance': amount / units})
        return result


def charset_points(path):
    points = set()
    for number, line in enumerate(path.read_text(encoding="utf-8-sig").splitlines(), 1):
        if not line.strip():
            continue
        match = CHARSET_LINE.fullmatch(line.strip())
        if match is None:
            raise ValueError(f"Invalid charset entry: {path}:{number}: {line}")
        first = int(match[1] or match[2], 16)
        last = int(match[1] or match[3], 16)
        if not 0 <= first <= last <= 0x10FFFF or first <= 0xDFFF and last >= 0xD800:
            raise ValueError(f"Invalid Unicode range: {path}:{number}: {line}")
        points.update(range(first, last + 1))
    return points


def unpack_kerning(face, *, required=True):
    """Expand shared adjustments to exact (left, right) -> em advance pairs."""
    keys = {glyph["unicode"] for glyph in face["glyphs"]}
    pairs = {}

    def add(left, right, advance):
        pair = (left, right)
        if pair in pairs or left not in keys or right not in keys or not math.isfinite(advance):
            raise ValueError(f"{face['name']}: invalid/duplicate kerning pair {pair}")
        pairs[pair] = advance

    if "kerningGroups" in face:
        if "kerning" in face:
            raise ValueError(f"{face['name']}: ambiguous kerning encoding")
        for advance, lefts, rights in face["kerningGroups"]:
            if not lefts or not rights or not advance or not math.isfinite(advance):
                raise ValueError(f"{face['name']}: invalid kerning group")
            for left in lefts:
                for right in rights:
                    add(left, right, advance)
    elif "kerning" in face:
        for pair in face["kerning"]:
            add(pair["unicode1"], pair["unicode2"], pair["advance"])
    elif required:
        raise ValueError(f"{face['name']}: missing kerning data")
    return pairs


def compact_kerning(face):
    pairs = unpack_kerning(face)
    # Several code points often share a glyph or GPOS class. Group by an exact
    # advance and identical sets of right code points. No rounding/quantization.
    by_left = defaultdict(list)
    for (left, right), advance in pairs.items():
        if advance:  # Zero is the runtime's default (no stored pair).
            by_left[left, advance].append(right)
    groups = defaultdict(list)
    for (left, advance), rights in sorted(by_left.items()):
        groups[advance, tuple(sorted(rights))].append(left)
    face.pop("kerning", None)
    face["kerningGroups"] = [[advance, lefts, list(rights)]
                             for (advance, rights), lefts in sorted(groups.items())]
    if unpack_kerning(face) != {key: value for key, value in pairs.items() if value}:
        raise ValueError(f"{face['name']}: kerning compaction changed a pair")


def png_dimensions(image):
    """Check PNG chunk integrity without requiring Pillow for CI verification."""
    data = image.read_bytes()
    if data[:8] != b"\x89PNG\r\n\x1a\n":
        raise ValueError(f"Invalid PNG signature: {image}")
    offset = 8
    dimensions = None
    has_idat = False
    while offset + 12 <= len(data):
        size, kind = struct.unpack_from(">I4s", data, offset)
        end = offset + 12 + size
        if end > len(data):
            raise ValueError(f"Truncated PNG chunk: {image}")
        payload = data[offset + 8:end - 4]
        if zlib.crc32(kind + payload) != struct.unpack_from(">I", data, end - 4)[0]:
            raise ValueError(f"Invalid PNG CRC: {image}")
        if dimensions is None:
            if kind != b"IHDR" or size != 13:
                raise ValueError(f"Invalid PNG header: {image}")
            dimensions = struct.unpack_from(">II", payload)
            if not all(dimensions):
                raise ValueError(f"Invalid PNG dimensions: {image}")
        elif kind == b"IHDR":
            raise ValueError(f"Duplicate PNG header: {image}")
        if kind == b"IDAT":
            has_idat = True
        if kind == b"IEND":
            if size or not has_idat or end != len(data):
                raise ValueError(f"Invalid PNG ending: {image}")
            return dimensions
        offset = end
    raise ValueError(f"Missing PNG ending: {image}")


def verify(metadata, image, *, require_kerning=True, require_compact=True,
           charset_dir=FONT_INPUTS / "charset", verbose=True):
    data = json.loads(metadata.read_text(encoding="utf-8-sig"))
    atlas = data["atlas"]
    if (atlas["type"] != "msdf" or atlas["distanceRange"] != 2
            or atlas.get("distanceRangeMiddle", 0) != 0
            or atlas["yOrigin"] != "bottom" or atlas["size"] != 24):
        raise ValueError(f"Incompatible atlas settings: {atlas}")
    width, height = png_dimensions(image)
    if (width, height) != (atlas["width"], atlas["height"]):
        raise ValueError("PNG/JSON atlas dimensions differ")
    variants = {face["name"]: face for face in data["variants"]}
    if len(variants) != len(data["variants"]) or set(variants) != set(FACES):
        raise ValueError("Shared atlas must contain exactly the five named font faces")
    for name, charset in FACES.items():
        variant = variants[name]
        expected = charset_points(charset_dir / (charset + ".charset"))
        actual = {glyph["unicode"] for glyph in variant["glyphs"]}
        if len(actual) != len(variant["glyphs"]):
            raise ValueError(f"{name}: duplicate Unicode entries")
        if expected != actual:
            missing, extra = expected - actual, actual - expected
            raise ValueError(f"{name}: missing={sorted(missing)}, unexpected={sorted(extra)}")
        metrics = variant["metrics"]
        if (not all(math.isfinite(metrics[key]) for key in ("ascender", "descender", "lineHeight"))
                or metrics["lineHeight"] <= 0):
            raise ValueError(f"{name}: invalid font metrics")
        for glyph in variant["glyphs"]:
            bounds = glyph.get("atlasBounds")
            plane = glyph.get("planeBounds")
            if not math.isfinite(glyph["advance"]) or (bounds is None) != (plane is None):
                raise ValueError(f"{name}: invalid advance/bounds for U+{glyph['unicode']:04X}")
            if bounds is not None and not (0 <= bounds["left"] < bounds["right"] <= width
                                           and 0 <= bounds["bottom"] < bounds["top"] <= height
                                           and all(math.isfinite(plane[key]) for key in ("left", "right", "top", "bottom"))
                                           and plane["left"] < plane["right"]
                                           and plane["bottom"] < plane["top"]):
                raise ValueError(f"{name}: invalid atlas bounds for U+{glyph['unicode']:04X}")
        pairs = unpack_kerning(variant, required=require_kerning)
        if require_compact and "kerningGroups" not in variant:
            raise ValueError(f"{name}: run --optimize-only to compact kerning")
        if verbose:
            print(f"{name}: {len(actual)} glyphs, {len(pairs)} kerning pairs", flush=True)
    if verbose:
        print(f"Shared atlas: {width}x{height}, coverage, PNG CRCs and bounds OK", flush=True)
    return data


def write_metadata(path, data):
    path.write_text(json.dumps(data, ensure_ascii=True, separators=(",", ":"), allow_nan=False) + "\n", encoding="utf-8", newline="\n")


def jar_cost(*files):
    # Estimate the DEFLATE-compressed ZIP payload (no entry/header overhead).
    # The actual release verifier reports exact JAR entry sizes.
    return sum(len(zlib.compress(path.read_bytes(), 6)) - 6 for path in files)


def optimize_png(path):
    from PIL import Image
    from zopfli.png import optimize
    before = path.read_bytes()
    candidate = optimize(before, filter_strategies="01234mepb", lossy_transparent=False,
                         lossy_8bit=False, keepchunks=["gAMA", "cHRM", "sRGB", "iCCP", "sBIT", "pHYs"])
    with Image.open(BytesIO(before)) as original, Image.open(BytesIO(candidate)) as optimized:
        if (original.size != optimized.size
                or original.convert("RGBA").tobytes() != optimized.convert("RGBA").tobytes()):
            raise ValueError("PNG optimizer changed decoded pixels")
    # Keep the original unless the candidate saves space in the JAR, too.
    if len(candidate) < len(before) and len(zlib.compress(candidate, 6)) <= len(zlib.compress(before, 6)):
        path.write_bytes(candidate)
    print(f"Lossless PNG optimization: {len(before):,} -> {path.stat().st_size:,} bytes", flush=True)


def install(metadata, image):
    verify(metadata, image)
    # Stage both validated assets beside their destinations before replacing
    # them. Each rename is atomic; do not generate while a build is running.
    staged = []
    try:
        for source, destination in ((image, DESTINATION_PNG), (metadata, DESTINATION_JSON)):
            destination.parent.mkdir(parents=True, exist_ok=True)
            with tempfile.NamedTemporaryFile(dir=destination.parent, delete=False) as output:
                staged_path = Path(output.name)
                staged.append((staged_path, destination))
                with source.open("rb") as input_file:
                    shutil.copyfileobj(input_file, output)
        for staged_path, destination in staged:
            os.replace(staged_path, destination)
    finally:
        for staged_path, _ in staged:
            staged_path.unlink(missing_ok=True)


def generate(generator, source_dir, temp, packing):
    import fontTools
    print(f"FontTools {fontTools.__version__}; font sources: {source_dir}", flush=True)
    command = [str(generator)]
    kerning = {}
    for index, (face, charset) in enumerate(FACES.items()):
        source = source_dir / f"{face}.ttf"
        if not source.is_file():
            raise FileNotFoundError(f"Missing source TTF: {source}")
        charset_file = FONT_INPUTS / "charset" / (charset + ".charset")
        print(f"Extracting kerning: {face} ({source.name})...", flush=True)
        kerning[face] = extract_kerning(source, charset_points(charset_file))
        print(f"{face}: {len(kerning[face]):,} kerning pairs", flush=True)
        if index:
            command.append("-and")
        command.extend(["-font", str(source), "-fontname", face, "-charset", str(charset_file)])

    candidates = []
    for layout in ("potr", "square4") if packing == "auto" else (packing,):
        print(f"Generating {layout} packing...", flush=True)
        metadata, image = temp / f"{layout}.json", temp / f"{layout}.png"
        subprocess.run(command + ["-type", "msdf", "-format", "png", "-json", str(metadata),
                                  "-imageout", str(image), "-size", "24", "-pxrange", "2",
                                  "-" + layout, "-nokerning"], check=True)
        data = verify(metadata, image, require_kerning=False, require_compact=False, verbose=False)
        for variant in data["variants"]:
            # Replace generator kerning, never double-apply it.
            variant["kerning"] = kerning[variant["name"]]
            compact_kerning(variant)
        write_metadata(metadata, data)
        optimize_png(image)
        verify(metadata, image, verbose=False)
        cost = jar_cost(metadata, image)
        width, height = png_dimensions(image)
        print(f"{layout}: {width}x{height}, PNG {image.stat().st_size:,} bytes, "
              f"estimated compressed atlas assets {cost:,} bytes", flush=True)
        candidates.append((cost, width * height, layout, metadata, image))
    _, _, layout, metadata, image = min(candidates)
    print(f"Selected {layout} packing by compressed JAR payload (then texture area).", flush=True)
    return metadata, image


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    default_generator = ROOT / "tools/msdf-atlas-gen" / ("msdf-atlas-gen.exe" if os.name == "nt" else "msdf-atlas-gen")
    parser.add_argument("--generator", type=Path, default=default_generator)
    sources = parser.add_mutually_exclusive_group()
    sources.add_argument("--source-dir", type=Path, default=FONT_INPUTS / "source")
    sources.add_argument("--source-zip", type=Path, help="ZIP containing all five TTF files at its root")
    modes = parser.add_mutually_exclusive_group()
    modes.add_argument("--verify-only", action="store_true", help="Validate the existing compact shared PNG/JSON")
    modes.add_argument("--optimize-only", action="store_true", help="Losslessly optimize the existing atlas, without TTFs or generator")
    parser.add_argument("--packing", choices=("auto", "potr", "square4"), default="auto",
                        help="Compare both packing modes by default; force one to speed up generation")
    args = parser.parse_args()
    if args.verify_only:
        verify(DESTINATION_JSON, DESTINATION_PNG)
        print(f"Estimated compressed atlas assets: {jar_cost(DESTINATION_JSON, DESTINATION_PNG):,} bytes")
        return

    if args.optimize_only and (args.source_zip is not None or args.packing != "auto"):
        parser.error("--optimize-only uses the existing PNG/JSON, not source fonts or packing options")
    with tempfile.TemporaryDirectory(prefix="crystalconfig-msdf-") as temp:
        temp = Path(temp)
        if args.optimize_only:
            metadata, image = temp / "shared.json", temp / "shared.png"
            shutil.copyfile(DESTINATION_JSON, metadata)
            shutil.copyfile(DESTINATION_PNG, image)
            data = verify(metadata, image, require_compact=False, verbose=False)
            for variant in data["variants"]:
                compact_kerning(variant)
            write_metadata(metadata, data)
            optimize_png(image)
        else:
            generator = args.generator.resolve()
            if not generator.is_file():
                parser.error(f"Generator not found: {generator}")
            if args.source_zip is not None:
                source_dir = temp / "source"
                source_dir.mkdir()
                with zipfile.ZipFile(args.source_zip) as archive:
                    for face in FACES:
                        name = f"{face}.ttf"
                        (source_dir / name).write_bytes(archive.read(name))
            else:
                source_dir = args.source_dir.resolve()
            metadata, image = generate(generator, source_dir, temp, args.packing)
        install(metadata, image)
        print(f"Installed PNG: {image.stat().st_size:,} bytes; JSON: {metadata.stat().st_size:,} bytes; "
              f"estimated compressed JAR payload: {jar_cost(metadata, image):,} bytes.")


if __name__ == "__main__":
    try:
        main()
    except ImportError as exc:
        raise SystemExit(f"Install build-only dependencies: python -m pip install -r tools/fonts/requirements.txt ({exc})") from exc
    except (OSError, ValueError, TypeError, KeyError, subprocess.CalledProcessError, zipfile.BadZipFile) as exc:
        traceback.print_exc()
        raise SystemExit(f"MSDF generation/verification failed: {exc}") from None
