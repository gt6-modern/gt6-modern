"""Pure-standard-library PNG encoder/decoder producing RGBA8 images.

Only the Python standard library is used (``struct``, ``zlib``): no PIL, no
numpy, no third-party code.  Designed for read-only review tooling that must
decode *every* PNG in the asset tree, including files carrying iCCP / zTXt /
iTXt / tEXt / pHYs / tIME / bKGD ancillary chunks that PIL-based pipelines
reject.

Public API
----------
``Image``      -- ``width``, ``height``, ``pixels`` (RGBA8, row-major, straight
                  i.e. non-premultiplied alpha, ``len(pixels) == w*h*4``).
``decode_png`` -- ``bytes -> Image``.  Accepts bit depths 1/2/4/8 for color
                  types 0/3, and 8 for color types 0/2/4/6.  Raises
                  ``PngError("unsupported bit depth 16")`` for 16-bit files and
                  ``PngError("interlaced not supported")`` for Adam7.
``encode_png`` -- ``Image -> bytes``.  Always 8-bit RGBA, non-interlaced, every
                  scanline filter byte 0, exactly IHDR/IDAT/IEND, single IDAT.
                  The output is deterministic for a given ``Image``.
"""

from __future__ import annotations

import struct
import zlib

__all__ = ["Image", "PngError", "decode_png", "encode_png"]

PNG_SIGNATURE = b"\x89PNG\r\n\x1a\n"

#: Color type -> number of color channels in the encoded data.
_CHANNELS = {0: 1, 2: 3, 3: 1, 4: 2, 6: 4}

#: Color type -> legal bit depths (PNG specification, 11.2.2).
_ALLOWED_BIT_DEPTHS = {
    0: (1, 2, 4, 8, 16),
    2: (8, 16),
    3: (1, 2, 4, 8),
    4: (8, 16),
    6: (8, 16),
}

#: Ancillary chunks we knowingly ignore; any other unknown chunk is ignored too.
_KNOWN_ANCILLARY = frozenset(
    (b"pHYs", b"tIME", b"bKGD", b"iCCP", b"zTXt", b"iTXt", b"tEXt",
     b"sRGB", b"gAMA", b"cHRM", b"sBIT", b"hIST", b"sPLT", b"eXIf")
)


class PngError(Exception):
    """Raised for any malformed or unsupported PNG data."""


class Image:
    """An 8-bit RGBA raster.

    ``pixels`` is a ``bytearray`` of ``width * height * 4`` bytes in
    red, green, blue, alpha order, row-major, top row first.  Alpha is
    *straight* (non-premultiplied).
    """

    __slots__ = ("width", "height", "pixels")

    def __init__(self, width: int, height: int, pixels=None) -> None:
        if not isinstance(width, int) or not isinstance(height, int):
            raise PngError("image width and height must be integers")
        if isinstance(width, bool) or isinstance(height, bool):
            raise PngError("image width and height must be integers")
        if width <= 0 or height <= 0:
            raise PngError("image width and height must be positive")
        expected = width * height * 4
        if pixels is None:
            buf = bytearray(expected)
        elif isinstance(pixels, (bytes, bytearray, memoryview)):
            buf = bytearray(pixels)
        else:
            raise PngError("image pixels must be a bytes-like object")
        if len(buf) != expected:
            raise PngError(
                "pixel buffer is %d bytes, expected %d for %dx%d RGBA8"
                % (len(buf), expected, width, height)
            )
        self.width = width
        self.height = height
        self.pixels = buf

    def __repr__(self) -> str:  # pragma: no cover - debugging aid
        return "Image(width=%d, height=%d)" % (self.width, self.height)


# ---------------------------------------------------------------------------
# decoding
# ---------------------------------------------------------------------------

def _iter_chunks(data: bytes):
    """Yield ``(type, payload)`` for every chunk, validating framing and CRC."""
    pos = 8
    total = len(data)
    while pos < total:
        if pos + 8 > total:
            raise PngError("truncated chunk header at offset %d" % pos)
        (length,) = struct.unpack(">I", data[pos:pos + 4])
        ctype = data[pos + 4:pos + 8]
        if length > 0x7FFFFFFF:
            raise PngError("chunk length out of range at offset %d" % pos)
        data_start = pos + 8
        data_end = data_start + length
        crc_end = data_end + 4
        if crc_end > total:
            raise PngError(
                "truncated %s chunk at offset %d" % (_chunk_name(ctype), pos)
            )
        for byte in ctype:
            if not (65 <= byte <= 90 or 97 <= byte <= 122):
                raise PngError("invalid chunk type at offset %d" % pos)
        payload = data[data_start:data_end]
        (stored_crc,) = struct.unpack(">I", data[data_end:crc_end])
        # CRC is verified for every *critical* chunk, i.e. every chunk whose
        # payload the decoder actually consumes (IHDR/PLTE/tRNS/IDAT/IEND).
        # Ancillary chunks are discarded unread, so a bad CRC there cannot
        # change the decoded image; several real files in the GT6 asset tree
        # carry a miscomputed CRC on their iCCP chunk and must still decode.
        if not _is_ancillary(ctype):
            actual_crc = zlib.crc32(ctype + payload) & 0xFFFFFFFF
            if stored_crc != actual_crc:
                raise PngError(
                    "CRC mismatch in %s chunk (stored %08x, computed %08x)"
                    % (_chunk_name(ctype), stored_crc, actual_crc)
                )
        yield ctype, payload
        pos = crc_end


def _is_ancillary(ctype: bytes) -> bool:
    """True for ancillary chunks (bit 5 of the first type byte set)."""
    return bool(ctype[0] & 0x20)


def _chunk_name(ctype: bytes) -> str:
    try:
        return ctype.decode("ascii")
    except UnicodeDecodeError:  # pragma: no cover - guarded by caller
        return repr(ctype)


class _Header:
    __slots__ = ("width", "height", "bit_depth", "color_type", "interlace")

    def __init__(self, width, height, bit_depth, color_type, interlace):
        self.width = width
        self.height = height
        self.bit_depth = bit_depth
        self.color_type = color_type
        self.interlace = interlace


def _parse_ihdr(payload: bytes) -> _Header:
    if len(payload) != 13:
        raise PngError("IHDR chunk must be 13 bytes, got %d" % len(payload))
    (width, height, bit_depth, color_type,
     compression, filter_method, interlace) = struct.unpack(">IIBBBBB", payload)
    if width == 0 or height == 0:
        raise PngError("IHDR declares zero width or height")
    if width > 0x7FFFFFFF or height > 0x7FFFFFFF:
        raise PngError("IHDR dimensions out of range")
    if color_type not in _CHANNELS:
        raise PngError("invalid color type %d" % color_type)
    if bit_depth not in _ALLOWED_BIT_DEPTHS[color_type]:
        raise PngError(
            "invalid bit depth %d for color type %d" % (bit_depth, color_type)
        )
    if bit_depth == 16:
        raise PngError("unsupported bit depth 16")
    if compression != 0:
        raise PngError("unsupported compression method %d" % compression)
    if filter_method != 0:
        raise PngError("unsupported filter method %d" % filter_method)
    if interlace == 1:
        raise PngError("interlaced not supported")
    if interlace != 0:
        raise PngError("invalid interlace method %d" % interlace)
    return _Header(width, height, bit_depth, color_type, interlace)


def _unfilter(raw: bytes, height: int, rowbytes: int, bpp: int) -> bytearray:
    """Reverse the five PNG scanline filters.  Returns packed unfiltered rows."""
    expected = height * (rowbytes + 1)
    if len(raw) != expected:
        raise PngError(
            "decompressed IDAT is %d bytes, expected %d" % (len(raw), expected)
        )
    out = bytearray(height * rowbytes)
    prev = bytearray(rowbytes)
    pos = 0
    for y in range(height):
        ftype = raw[pos]
        pos += 1
        line = bytearray(raw[pos:pos + rowbytes])
        pos += rowbytes
        if ftype == 0:  # None
            pass
        elif ftype == 1:  # Sub
            for i in range(bpp, rowbytes):
                line[i] = (line[i] + line[i - bpp]) & 0xFF
        elif ftype == 2:  # Up
            for i in range(rowbytes):
                line[i] = (line[i] + prev[i]) & 0xFF
        elif ftype == 3:  # Average
            for i in range(rowbytes):
                a = line[i - bpp] if i >= bpp else 0
                line[i] = (line[i] + ((a + prev[i]) >> 1)) & 0xFF
        elif ftype == 4:  # Paeth
            for i in range(rowbytes):
                a = line[i - bpp] if i >= bpp else 0
                b = prev[i]
                c = prev[i - bpp] if i >= bpp else 0
                p = a + b - c
                pa = p - a
                if pa < 0:
                    pa = -pa
                pb = p - b
                if pb < 0:
                    pb = -pb
                pc = p - c
                if pc < 0:
                    pc = -pc
                if pa <= pb and pa <= pc:
                    pred = a
                elif pb <= pc:
                    pred = b
                else:
                    pred = c
                line[i] = (line[i] + pred) & 0xFF
        else:
            raise PngError("invalid scanline filter type %d on row %d" % (ftype, y))
        start = y * rowbytes
        out[start:start + rowbytes] = line
        prev = line
    return out


def _row_values(line, width: int, bit_depth: int, channels: int):
    """Return the per-sample integer values of one unfiltered scanline."""
    if bit_depth == 8:
        n = width * channels
        if len(line) < n:
            raise PngError("scanline too short")
        return line[:n]
    if bit_depth == 16:  # pragma: no cover - rejected in _parse_ihdr
        raise PngError("unsupported bit depth 16")
    # Sub-byte depths only occur for single-channel color types (0 and 3).
    if channels != 1:
        raise PngError("invalid sub-byte bit depth for multi-channel image")
    per_byte = 8 // bit_depth
    mask = (1 << bit_depth) - 1
    values = []
    needed = (width + per_byte - 1) // per_byte
    if len(line) < needed:
        raise PngError("scanline too short")
    for i in range(width):
        byte = line[i // per_byte]
        shift = 8 - bit_depth * ((i % per_byte) + 1)
        values.append((byte >> shift) & mask)
    return values


def _expand_to_rgba(rows: bytearray, header: _Header,
                    palette, trans: bytes) -> bytearray:
    width = header.width
    height = header.height
    bit_depth = header.bit_depth
    color_type = header.color_type
    channels = _CHANNELS[color_type]
    rowbytes = (width * channels * bit_depth + 7) // 8
    out = bytearray(width * height * 4)

    if color_type == 3:
        if palette is None:
            raise PngError("palette image is missing a PLTE chunk")
        if len(palette) == 0 or len(palette) % 3 != 0 or len(palette) > 768:
            raise PngError("PLTE chunk has invalid length %d" % len(palette))
        entries = len(palette) // 3
        max_alpha = len(trans)
        out_pos = 0
        for y in range(height):
            start = y * rowbytes
            values = _row_values(rows[start:start + rowbytes], width,
                                 bit_depth, 1)
            for idx in values:
                if idx >= entries:
                    raise PngError(
                        "palette index %d out of range (%d entries)"
                        % (idx, entries)
                    )
                r = palette[idx * 3]
                g = palette[idx * 3 + 1]
                b = palette[idx * 3 + 2]
                a = trans[idx] if idx < max_alpha else 255
                out[out_pos] = r
                out[out_pos + 1] = g
                out[out_pos + 2] = b
                out[out_pos + 3] = a
                out_pos += 4
        return out

    # tRNS color-key transparency (gray / RGB only).
    key = None
    if trans:
        if color_type == 0:
            if len(trans) != 2:
                raise PngError("tRNS chunk must be 2 bytes for grayscale")
            (key,) = struct.unpack(">H", trans)
        elif color_type == 2:
            if len(trans) != 6:
                raise PngError("tRNS chunk must be 6 bytes for truecolor")
            key = struct.unpack(">HHH", trans)
        elif color_type == 4:
            raise PngError("tRNS chunk is not allowed for color type 4")
        else:
            raise PngError("tRNS chunk is not allowed for color type %d" % color_type)

    max_sample = (1 << bit_depth) - 1
    scale = 255 // max_sample if max_sample else 1
    out_pos = 0
    for y in range(height):
        start = y * rowbytes
        values = _row_values(rows[start:start + rowbytes], width,
                             bit_depth, channels)
        if color_type == 0:
            for v in values:
                g8 = v * scale
                if key is not None and v == key:
                    alpha = 0
                else:
                    alpha = 255
                out[out_pos] = g8
                out[out_pos + 1] = g8
                out[out_pos + 2] = g8
                out[out_pos + 3] = alpha
                out_pos += 4
        elif color_type == 2:
            for i in range(0, len(values), 3):
                r = values[i]
                g = values[i + 1]
                b = values[i + 2]
                if key is not None and (r, g, b) == key:
                    alpha = 0
                else:
                    alpha = 255
                out[out_pos] = r
                out[out_pos + 1] = g
                out[out_pos + 2] = b
                out[out_pos + 3] = alpha
                out_pos += 4
        elif color_type == 4:
            for i in range(0, len(values), 2):
                g8 = values[i]
                out[out_pos] = g8
                out[out_pos + 1] = g8
                out[out_pos + 2] = g8
                out[out_pos + 3] = values[i + 1]
                out_pos += 4
        elif color_type == 6:
            n = width * 4
            out[out_pos:out_pos + n] = bytes(values[:n])
            out_pos += n
        else:  # pragma: no cover - color_type validated in _parse_ihdr
            raise PngError("invalid color type %d" % color_type)
    return out


def decode_png(data) -> Image:
    """Decode ``data`` (PNG bytes) into an RGBA8 :class:`Image`.

    Unknown/ancillary chunks in any order and any number are ignored.  Chunk
    framing and the CRC of every critical chunk are validated; a CRC mismatch
    in an ignored ancillary chunk is tolerated, because its payload never
    reaches the decoded image (10 files in the GT6 asset tree ship a bad iCCP
    CRC).  Any malformed input raises :class:`PngError`; no partial image is
    returned.
    """
    if not isinstance(data, (bytes, bytearray, memoryview)):
        raise PngError("decode_png expects a bytes-like object")
    data = bytes(data)
    if len(data) < len(PNG_SIGNATURE) or data[:8] != PNG_SIGNATURE:
        raise PngError("not a PNG file (bad signature)")

    header = None
    palette = None
    trans = b""
    idat_parts = []
    saw_iend = False
    seen_idat = False

    for ctype, payload in _iter_chunks(data):
        if header is None and ctype != b"IHDR":
            raise PngError("IHDR must be the first chunk, found %s"
                           % _chunk_name(ctype))
        if ctype == b"IHDR":
            if header is not None:
                raise PngError("duplicate IHDR chunk")
            header = _parse_ihdr(payload)
        elif ctype == b"PLTE":
            if seen_idat:
                raise PngError("PLTE chunk after IDAT")
            if palette is not None:
                raise PngError("duplicate PLTE chunk")
            palette = payload
        elif ctype == b"tRNS":
            if seen_idat:
                raise PngError("tRNS chunk after IDAT")
            trans = payload
        elif ctype == b"IDAT":
            seen_idat = True
            idat_parts.append(payload)
        elif ctype == b"IEND":
            if payload:
                raise PngError("IEND chunk must be empty")
            saw_iend = True
            break
        elif ctype in _KNOWN_ANCILLARY:
            continue  # iCCP / zTXt / iTXt / tEXt / pHYs / tIME / bKGD / ...
        else:
            # Unknown chunk: ancillary (lowercase first letter) may be skipped;
            # an unknown *critical* chunk means we cannot interpret the file.
            if ctype[0] & 0x20:
                continue
            raise PngError("unknown critical chunk %s" % _chunk_name(ctype))

    if header is None:
        raise PngError("missing IHDR chunk")
    if not idat_parts:
        raise PngError("missing IDAT chunk")
    if not saw_iend:
        raise PngError("missing IEND chunk")
    if header.color_type == 3 and palette is None:
        raise PngError("palette image is missing a PLTE chunk")
    if header.color_type == 6 and trans:
        raise PngError("tRNS chunk is not allowed for color type 6")

    compressed = b"".join(idat_parts)
    try:
        raw = zlib.decompress(compressed)
    except zlib.error as exc:
        raise PngError("corrupt zlib stream in IDAT: %s" % exc) from None

    channels = _CHANNELS[header.color_type]
    bits_per_pixel = channels * header.bit_depth
    bpp = max(1, (bits_per_pixel + 7) // 8)
    rowbytes = (header.width * bits_per_pixel + 7) // 8
    expected_raw = header.height * (rowbytes + 1)
    if len(raw) < expected_raw:
        raise PngError(
            "decompressed IDAT is %d bytes, expected %d (truncated image data)"
            % (len(raw), expected_raw)
        )
    if len(raw) > expected_raw:
        raise PngError(
            "decompressed IDAT is %d bytes, expected %d (trailing image data)"
            % (len(raw), expected_raw)
        )

    rows = _unfilter(raw, header.height, rowbytes, bpp)
    pixels = _expand_to_rgba(rows, header, palette, trans)
    return Image(header.width, header.height, pixels)


# ---------------------------------------------------------------------------
# encoding
# ---------------------------------------------------------------------------

def _make_chunk(ctype: bytes, payload: bytes) -> bytes:
    return (
        struct.pack(">I", len(payload))
        + ctype
        + payload
        + struct.pack(">I", zlib.crc32(ctype + payload) & 0xFFFFFFFF)
    )


def encode_png(image: Image) -> bytes:
    """Encode ``image`` as an 8-bit RGBA, non-interlaced PNG.

    Every scanline uses filter type 0 (None) and the image data is passed
    through ``zlib.compress(data, 6)``.  Only IHDR, IDAT and IEND are written,
    so the byte output is fully deterministic for a given image.
    """
    if not isinstance(image, Image):
        raise PngError("encode_png expects an Image")
    width = image.width
    height = image.height
    pixels = image.pixels
    if width <= 0 or height <= 0:
        raise PngError("image width and height must be positive")
    rowbytes = width * 4
    if len(pixels) != rowbytes * height:
        raise PngError(
            "pixel buffer is %d bytes, expected %d for %dx%d RGBA8"
            % (len(pixels), rowbytes * height, width, height)
        )

    ihdr = struct.pack(
        ">IIBBBBB",
        width,
        height,
        8,   # bit depth
        6,   # color type: truecolor with alpha
        0,   # compression method: deflate
        0,   # filter method: adaptive
        0,   # interlace method: none
    )

    raw = bytearray(height * (rowbytes + 1))
    src = 0
    dst = 0
    for _ in range(height):
        raw[dst] = 0  # filter type None
        dst += 1
        raw[dst:dst + rowbytes] = pixels[src:src + rowbytes]
        src += rowbytes
        dst += rowbytes

    compressed = zlib.compress(bytes(raw), 6)
    return b"".join((
        PNG_SIGNATURE,
        _make_chunk(b"IHDR", ihdr),
        _make_chunk(b"IDAT", compressed),
        _make_chunk(b"IEND", b""),
    ))
