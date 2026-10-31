"""TSL -- texture sprite layout: an image-as-text mirror format.

Purpose: turn one texture's pixels into readable, diff-friendly text that a
reviewer can read, and render that text back to pixels that are identical to
the source, byte for byte.

Scope: text format and renderer only.  No image codec is imported here; the
caller decodes the PNG and hands over raw RGBA8 bytes.

Pixel form (codec independent): ``(width, height, pixels)`` where ``pixels`` is
RGBA8, row-major, non-premultiplied, ``len(pixels) == width * height * 4``.

Standard library only (``json``).
"""

import json

#: The one colour that never consumes an alphabet slot: fully transparent.
TRANSPARENT = "00000000"
TRANSPARENT_SLOT = "."

#: Fixed slot alphabet for ``encoding == "char"``; candidate slot 0 is "0".
CHAR_ALPHABET = (
    "0123456789"
    "abcdefghijklmnopqrstuvwxyz"
    "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
    "#+-*/%@=<>!?~^:;,_|&"
)

#: Non-transparent colours per sprite that still fit ``char`` encoding.
CHAR_LIMIT = 61

#: ``index`` tokens are two hex digits, so at most 256 palette slots exist.
INDEX_SLOT_LIMIT = 256

#: ``index4`` tokens are four hex digits, so at most 65536 palette slots exist.
#: Needed by the fluid animation strips: measured up to 2763 distinct colours.
WIDE_SLOT_LIMIT = 0x10000


def _token_width(encoding):
    """Characters per palette token: 1 for char, 2 for index, 4 for index4."""
    if encoding == "char":
        return 1
    if encoding == "index":
        return 2
    if encoding == "index4":
        return 4
    raise ValueError(
        "unknown encoding %r (expected 'char', 'index' or 'index4')" % (encoding,)
    )

BLEND_MODES = ("normal", "multiply", "mask")

_HEX_DIGITS = "0123456789abcdefABCDEF"

_EMPTY = b"\x00\x00\x00\x00"


# --------------------------------------------------------------------------
# small helpers
# --------------------------------------------------------------------------

def _hex_rgba(pixels, offset):
    """Return one pixel as an upper case ``RRGGBBAA`` string."""
    return "%02X%02X%02X%02X" % (
        pixels[offset],
        pixels[offset + 1],
        pixels[offset + 2],
        pixels[offset + 3],
    )


def _parse_hex(value):
    """Validate ``RRGGBBAA`` (either case) and return a 4-tuple of ints."""
    if not isinstance(value, str) or len(value) != 8:
        raise ValueError(
            "palette colour must be an 8 digit RRGGBBAA hex string, got %r" % (value,)
        )
    for char in value:
        if char not in _HEX_DIGITS:
            raise ValueError("palette colour %r is not hexadecimal" % (value,))
    return (
        int(value[0:2], 16),
        int(value[2:4], 16),
        int(value[4:6], 16),
        int(value[6:8], 16),
    )


def _parse_size(size):
    """Turn ``"<w>x<h>"`` into ``(w, h)``."""
    if not isinstance(size, str):
        raise ValueError("size must be a string like '16x16', got %r" % (size,))
    parts = size.split("x")
    if len(parts) != 2:
        raise ValueError("size must look like '<w>x<h>', got %r" % (size,))
    try:
        width = int(parts[0])
        height = int(parts[1])
    except ValueError:
        raise ValueError("size must look like '<w>x<h>', got %r" % (size,)) from None
    if width < 1 or height < 1:
        raise ValueError("size must be positive, got %r" % (size,))
    return width, height


def _is_int(value):
    return isinstance(value, int) and not isinstance(value, bool)


def _int_field(args, key, what):
    if not isinstance(args, dict) or key not in args:
        raise ValueError("%s needs %r" % (what, key))
    value = args[key]
    if not _is_int(value):
        raise ValueError("%s field %r must be an integer, got %r" % (what, key, value))
    return value


def _colour_field(args, palette, what):
    if not isinstance(args, dict) or "color" not in args:
        raise ValueError("%s needs 'color'" % (what,))
    slot = args["color"]
    if slot not in palette:
        raise ValueError("%s refers to palette slot %r which does not exist" % (what, slot))
    return _parse_hex(palette[slot])


# --------------------------------------------------------------------------
# pixels -> sprite definition
# --------------------------------------------------------------------------

def sprite_from_pixels(sprite_id, width, height, pixels):
    """Build a sprite definition from RGBA8 pixels.

    Palette slots follow first appearance, row-major; ``00000000`` always owns
    slot ``"."`` and never consumes an alphabet slot.
    """
    if not isinstance(sprite_id, str) or not sprite_id:
        raise ValueError("sprite_id must be a non-empty string")
    if not _is_int(width) or not _is_int(height):
        raise ValueError("width and height must be integers")
    if width < 1 or height < 1:
        raise ValueError("width and height must be positive")
    if len(pixels) != width * height * 4:
        raise ValueError(
            "pixels must hold %d bytes for %dx%d RGBA8, got %d"
            % (width * height * 4, width, height, len(pixels))
        )

    order = []
    seen = set()
    for offset in range(0, len(pixels), 4):
        colour = _hex_rgba(pixels, offset)
        if colour not in seen:
            seen.add(colour)
            order.append(colour)

    colours = [colour for colour in order if colour != TRANSPARENT]
    if len(colours) <= CHAR_LIMIT:
        encoding = "char"
    elif len(colours) + 1 <= INDEX_SLOT_LIMIT:
        encoding = "index"
    else:
        encoding = "index4"

    if encoding == "char":
        if len(colours) > len(CHAR_ALPHABET):
            raise ValueError("char encoding needs at most %d colours" % (len(CHAR_ALPHABET),))
        palette = {TRANSPARENT_SLOT: TRANSPARENT}
        for index, colour in enumerate(colours):
            palette[CHAR_ALPHABET[index]] = colour
    else:
        # Every pixel, transparent included, becomes a fixed width hex token, so
        # the transparent slot is "00" / "0000" rather than ".".
        token_width = _token_width(encoding)
        palette = {"0" * token_width: TRANSPARENT}
        if len(colours) + 1 > WIDE_SLOT_LIMIT:
            raise ValueError(
                "%s encoding holds at most %d palette slots, got %d"
                % (encoding, WIDE_SLOT_LIMIT, len(colours) + 1)
            )
        for index, colour in enumerate(colours):
            palette["%0*X" % (token_width, index + 1)] = colour

    tokens = {colour: slot for slot, colour in palette.items()}
    rows = []
    for y in range(height):
        base = y * width * 4
        rows.append("".join(tokens[_hex_rgba(pixels, base + x * 4)] for x in range(width)))

    return {
        "kind": "sprite",
        "id": sprite_id,
        "size": "%dx%d" % (width, height),
        "encoding": encoding,
        "palette": palette,
        "layers": [
            {"name": "base", "blend": "normal", "ops": [{"grid": rows}]},
        ],
    }


# --------------------------------------------------------------------------
# validation
# --------------------------------------------------------------------------

def _validate_op(op, width, height, palette, encoding):
    if not isinstance(op, dict) or len(op) != 1:
        raise ValueError("an op must be an object with exactly one key, got %r" % (op,))
    (name, args), = op.items()

    if name == "grid":
        token_width = _token_width(encoding)
        if not isinstance(args, list) or len(args) != height:
            raise ValueError(
                "grid op needs exactly %d rows for size height %d" % (height, height)
            )
        for row in args:
            if not isinstance(row, str):
                raise ValueError("grid rows must be strings, got %r" % (row,))
            if len(row) != width * token_width:
                raise ValueError(
                    "grid row needs %d characters for %dx%d with encoding %r, got %r"
                    % (width * token_width, width, height, encoding, row)
                )
            for start in range(0, len(row), token_width):
                token = row[start:start + token_width]
                if token not in palette:
                    raise ValueError("grid uses palette slot %r which does not exist" % (token,))
        return

    if name == "fill":
        if not isinstance(args, str) or args not in palette:
            raise ValueError("fill uses palette slot %r which does not exist" % (args,))
        return

    if name == "mirror":
        if args not in ("x", "y"):
            raise ValueError("mirror axis must be 'x' or 'y', got %r" % (args,))
        return

    if name == "pixel":
        _int_field(args, "x", "pixel")
        _int_field(args, "y", "pixel")
        _colour_field(args, palette, "pixel")
        return

    if name in ("rect", "erase"):
        for key in ("x", "y", "w", "h"):
            _int_field(args, key, name)
        if name == "rect":
            _colour_field(args, palette, "rect")
        return

    if name == "line":
        for key in ("x1", "y1", "x2", "y2"):
            _int_field(args, key, "line")
        _colour_field(args, palette, "line")
        return

    raise ValueError("unknown op %r" % (name,))


def _validate_sprite(sprite):
    """Check the documented shape; return ``(width, height)``."""
    if not isinstance(sprite, dict):
        raise ValueError("sprite must be an object, got %r" % (type(sprite).__name__,))
    for key in ("kind", "id", "size", "encoding", "palette", "layers"):
        if key not in sprite:
            raise ValueError("sprite is missing key %r" % (key,))
    if sprite["kind"] != "sprite":
        raise ValueError("sprite kind must be 'sprite', got %r" % (sprite["kind"],))
    if not isinstance(sprite["id"], str):
        raise ValueError("sprite id must be a string")

    width, height = _parse_size(sprite["size"])

    encoding = sprite["encoding"]
    if encoding not in ("char", "index", "index4"):
        raise ValueError(
            "unknown encoding %r (expected 'char', 'index' or 'index4')" % (encoding,)
        )

    palette = sprite["palette"]
    if not isinstance(palette, dict) or not palette:
        raise ValueError("palette must be a non-empty object")
    token_width = _token_width(encoding)
    for slot, colour in palette.items():
        if not isinstance(slot, str) or len(slot) != token_width:
            raise ValueError(
                "palette slot %r must be %d character(s) for encoding %r"
                % (slot, token_width, encoding)
            )
        _parse_hex(colour)

    layers = sprite["layers"]
    if not isinstance(layers, list) or not layers:
        raise ValueError("layers must be a non-empty list")
    for index, layer in enumerate(layers):
        if not isinstance(layer, dict):
            raise ValueError("layer %d must be an object" % (index,))
        for key in ("name", "blend", "ops"):
            if key not in layer:
                raise ValueError("layer %d is missing key %r" % (index, key))
        if not isinstance(layer["name"], str):
            raise ValueError("layer %d name must be a string" % (index,))
        if layer["blend"] not in BLEND_MODES:
            raise ValueError(
                "layer %d has unknown blend %r (expected one of %s)"
                % (index, layer["blend"], ", ".join(BLEND_MODES))
            )
        ops = layer["ops"]
        if not isinstance(ops, list):
            raise ValueError("layer %d ops must be a list" % (index,))
        for op in ops:
            _validate_op(op, width, height, palette, encoding)

    return width, height


# --------------------------------------------------------------------------
# text form
# --------------------------------------------------------------------------

def sprite_to_text(sprite):
    """Serialise a sprite as JSON text: 2-space indent, deterministic bytes."""
    _validate_sprite(sprite)
    return json.dumps(sprite, indent=2, ensure_ascii=True) + "\n"


def sprite_from_text(text):
    """Parse sprite text, validating its shape."""
    if not isinstance(text, str):
        raise ValueError("sprite text must be a string")
    try:
        sprite = json.loads(text)
    except json.JSONDecodeError as error:
        raise ValueError("sprite text is not valid JSON: %s" % (error,)) from error
    _validate_sprite(sprite)
    return sprite


# --------------------------------------------------------------------------
# raster primitives (integer only, pixel exact, silently clipped)
# --------------------------------------------------------------------------

def _fill(buffer, colour):
    buffer[:] = colour * (len(buffer) // 4)


def _put(buffer, width, height, x, y, colour):
    if 0 <= x < width and 0 <= y < height:
        offset = (y * width + x) * 4
        buffer[offset:offset + 4] = colour


def _rect(buffer, width, height, x, y, rect_width, rect_height, colour):
    """Fill a rectangle; right and bottom edges are open intervals."""
    x0 = max(0, x)
    y0 = max(0, y)
    x1 = min(width, x + rect_width)
    y1 = min(height, y + rect_height)
    for row in range(y0, y1):
        base = row * width * 4
        for column in range(x0, x1):
            offset = base + column * 4
            buffer[offset:offset + 4] = colour


def _line_points(x1, y1, x2, y2):
    """Bresenham, both endpoints included, integer only."""
    dx = abs(x2 - x1)
    dy = abs(y2 - y1)
    step_x = 1 if x1 < x2 else -1
    step_y = 1 if y1 < y2 else -1
    error = dx - dy
    while True:
        yield x1, y1
        if x1 == x2 and y1 == y2:
            return
        double = 2 * error
        if double > -dy:
            error -= dy
            x1 += step_x
        if double < dx:
            error += dx
            y1 += step_y


def _mirror(buffer, width, height, axis):
    """Copy the first half of the layer onto the opposite half."""
    if axis == "x":
        for y in range(height):
            row = y * width * 4
            for x in range(width // 2):
                source = row + x * 4
                target = row + (width - 1 - x) * 4
                buffer[target:target + 4] = buffer[source:source + 4]
    else:
        stride = width * 4
        for y in range(height // 2):
            source = y * stride
            target = (height - 1 - y) * stride
            buffer[target:target + stride] = buffer[source:source + stride]


def _apply_op(buffer, width, height, op, palette, encoding):
    (name, args), = op.items()

    if name == "grid":
        token_width = _token_width(encoding)
        for y, row in enumerate(args):
            base = y * width * 4
            for x in range(width):
                token = row[x * token_width:(x + 1) * token_width]
                offset = base + x * 4
                buffer[offset:offset + 4] = palette[token]
        return

    if name == "fill":
        _fill(buffer, palette[args])
        return

    if name == "pixel":
        _put(buffer, width, height, args["x"], args["y"], palette[args["color"]])
        return

    if name == "rect":
        _rect(
            buffer, width, height,
            args["x"], args["y"], args["w"], args["h"],
            palette[args["color"]],
        )
        return

    if name == "erase":
        _rect(buffer, width, height, args["x"], args["y"], args["w"], args["h"], _EMPTY)
        return

    if name == "line":
        colour = palette[args["color"]]
        for x, y in _line_points(args["x1"], args["y1"], args["x2"], args["y2"]):
            _put(buffer, width, height, x, y, colour)
        return

    if name == "mirror":
        _mirror(buffer, width, height, args)
        return

    raise ValueError("unknown op %r" % (name,))


# --------------------------------------------------------------------------
# layer compositing (integer arithmetic only; no anti-aliasing anywhere)
# --------------------------------------------------------------------------

def _composite(canvas, layer, blend):
    """Compose one layer buffer onto the canvas, bottom to top."""
    total = len(canvas)
    offset = 0
    if blend == "normal":
        # src-over, non-premultiplied:
        #   out_a = sa + da*(255-sa)/255
        #   out_c = (sc*sa*255 + dc*da*(255-sa)) / (out_a*255)
        while offset < total:
            source_alpha = layer[offset + 3]
            target_alpha = canvas[offset + 3]
            if target_alpha == 0:
                canvas[offset:offset + 4] = layer[offset:offset + 4]
                offset += 4
                continue
            backdrop = target_alpha * (255 - source_alpha)
            out_alpha = source_alpha + (2 * backdrop + 255) // 510
            denominator = out_alpha * 255
            for channel in range(3):
                numerator = (
                    layer[offset + channel] * source_alpha * 255
                    + canvas[offset + channel] * backdrop
                )
                canvas[offset + channel] = (numerator + denominator // 2) // denominator
            canvas[offset + 3] = out_alpha
            offset += 4
        return

    if blend == "multiply":
        # RGB multiplied, alpha taken from the source layer.
        while offset < total:
            source_alpha = layer[offset + 3]
            if source_alpha:
                for channel in range(3):
                    canvas[offset + channel] = (
                        layer[offset + channel] * canvas[offset + channel] + 127
                    ) // 255
                canvas[offset + 3] = source_alpha
            offset += 4
        return

    if blend == "mask":
        # Only the source alpha is taken; destination RGB is kept.
        while offset < total:
            source_alpha = layer[offset + 3]
            if source_alpha:
                canvas[offset + 3] = source_alpha
            offset += 4
        return

    raise ValueError("unknown blend mode %r" % (blend,))


# --------------------------------------------------------------------------
# sprite definition -> pixels
# --------------------------------------------------------------------------

def render(sprite):
    """Render a sprite definition to ``(width, height, bytearray)``."""
    width, height = _validate_sprite(sprite)
    encoding = sprite["encoding"]
    palette = {slot: bytes(_parse_hex(colour)) for slot, colour in sprite["palette"].items()}

    canvas = bytearray(width * height * 4)
    for layer in sprite["layers"]:
        buffer = bytearray(width * height * 4)
        for op in layer["ops"]:
            _apply_op(buffer, width, height, op, palette, encoding)
        _composite(canvas, buffer, layer["blend"])

    return width, height, canvas
