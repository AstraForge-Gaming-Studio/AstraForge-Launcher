#!/usr/bin/env python3
"""Verify that a launcher packages the verified Sentrix renderer.

AGP may strip debug/symbol sections while packaging native libraries. Comparing
whole .so files would therefore reject a valid package. This checker compares
all allocated PROGBITS/NOBITS sections instead, while requiring the generated
files to be exact copies of entries in the checksum-verified renderer APK.
"""
from __future__ import annotations

import argparse
import hashlib
from pathlib import Path
import struct
import sys
import zipfile

OLD_VERSION_MARKER = b"Sentrix Renderer 0.1.0"
LIBRARIES = ("libsentrix.so", "libsentrix_legacy.so")
LICENSES = ("Sentrix-LICENSE.txt", "gl4es-LICENSE.txt")
SHF_ALLOC = 0x2
SHT_NOBITS = 8
SHT_PROGBITS = 1


def sha256(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def elf_fingerprint(data: bytes) -> tuple[tuple[int, int, int], dict[str, str]]:
    """Return ELF identity and hashes of allocated code/data sections."""
    if len(data) < 52 or data[:4] != b"\x7fELF":
        raise ValueError("not an ELF file")
    elf_class, encoding = data[4], data[5]
    if elf_class not in (1, 2) or encoding not in (1, 2):
        raise ValueError("unsupported ELF class or byte order")
    endian = "<" if encoding == 1 else ">"
    if elf_class == 2:
        header_format = endian + "HHIQQQIHHHHHH"
        section_format = endian + "IIQQQQIIQQ"
    else:
        header_format = endian + "HHIIIIIHHHHHH"
        section_format = endian + "IIIIIIIIII"
    header = struct.unpack_from(header_format, data, 16)
    section_offset = header[5]
    section_entry_size = header[10]
    section_count = header[11]
    names_index = header[12]
    section_size = struct.calcsize(section_format)
    if section_entry_size < section_size or section_count == 0:
        raise ValueError("invalid ELF section table")
    if names_index >= section_count:
        raise ValueError("invalid ELF section-name table")

    def section(index: int) -> tuple[int, ...]:
        offset = section_offset + index * section_entry_size
        if offset + section_size > len(data):
            raise ValueError("ELF section lies outside the file")
        return struct.unpack_from(section_format, data, offset)

    names_header = section(names_index)
    names_offset, names_size = names_header[4], names_header[5]
    if names_offset + names_size > len(data):
        raise ValueError("ELF section names lie outside the file")
    names = data[names_offset : names_offset + names_size]

    sections: dict[str, str] = {}
    for index in range(section_count):
        item = section(index)
        name_offset, section_type, flags = item[0], item[1], item[2]
        offset, size = item[4], item[5]
        if name_offset >= len(names):
            raise ValueError("invalid ELF section name")
        end = names.find(b"\0", name_offset)
        if end < 0:
            raise ValueError("unterminated ELF section name")
        name = names[name_offset:end].decode("ascii")
        if not flags & SHF_ALLOC:
            continue
        if section_type == SHT_NOBITS:
            # There are no file bytes for BSS; its size is still significant.
            payload = b""
        elif section_type == SHT_PROGBITS:
            if offset + size > len(data):
                raise ValueError(f"section {name} lies outside the file")
            payload = data[offset : offset + size]
        else:
            # Dynamic tables and notes can be rewritten by native tooling.
            continue
        digest = hashlib.sha256()
        digest.update(name.encode("ascii"))
        digest.update(struct.pack(endian + "III", section_type, flags, size))
        digest.update(payload)
        if name in sections:
            raise ValueError(f"duplicate ELF section {name}")
        sections[name] = digest.hexdigest()
    if ".text" not in sections:
        raise ValueError("ELF file has no allocated .text section")
    return (elf_class, encoding, header[1]), sections


def entry(apk: zipfile.ZipFile, name: str) -> bytes:
    try:
        return apk.read(name)
    except KeyError as error:
        raise ValueError(f"missing required entry {name}") from error


def compare_sections(abi: str, library: str, original: bytes, packaged: bytes) -> None:
    original_identity, original_sections = elf_fingerprint(original)
    packaged_identity, packaged_sections = elf_fingerprint(packaged)
    if original_identity != packaged_identity:
        raise ValueError(f"{abi}/{library}: ELF identity changed during packaging")
    if original_sections != packaged_sections:
        changed = sorted(
            name
            for name in set(original_sections) | set(packaged_sections)
            if original_sections.get(name) != packaged_sections.get(name)
        )
        raise ValueError(
            f"{abi}/{library}: packaged ELF code/data differs; changed sections: "
            + ", ".join(changed)
        )


def verify(
    renderer_path: Path,
    launcher_path: Path,
    generated: Path,
    abis: list[str],
    expected_version: str,
    expected_sha256: str,
) -> None:
    expected_sha256 = expected_sha256.lower()
    if len(expected_sha256) != 64 or any(c not in "0123456789abcdef" for c in expected_sha256):
        raise ValueError("invalid expected renderer SHA-256")
    if sha256(renderer_path.read_bytes()) != expected_sha256:
        raise ValueError("renderer APK does not match the verified release SHA-256")
    version_marker = f"Sentrix Renderer {expected_version}".encode()
    with zipfile.ZipFile(renderer_path) as renderer, zipfile.ZipFile(launcher_path) as launcher:
        for abi in abis:
            for library in LIBRARIES:
                name = f"lib/{abi}/{library}"
                original = entry(renderer, name)
                generated_file = generated / "jniLibs" / abi / library
                if not generated_file.is_file() or generated_file.read_bytes() != original:
                    raise ValueError(f"{name}: generated file is not an exact renderer entry")
                packaged = entry(launcher, name)
                if library == "libsentrix.so":
                    if version_marker not in original or version_marker not in packaged:
                        raise ValueError(f"{name}: Sentrix {expected_version} marker is missing")
                    if OLD_VERSION_MARKER in packaged:
                        raise ValueError(f"{name}: rejected Sentrix 0.1.0 was packaged")
                compare_sections(abi, library, original, packaged)
                print(f"OK: {name} matches the verified {expected_version} renderer's ELF code/data")
        for license_name in LICENSES:
            name = f"assets/licenses/{license_name}"
            original = entry(renderer, name)
            generated_file = generated / "assets" / "licenses" / license_name
            if not generated_file.is_file() or generated_file.read_bytes() != original:
                raise ValueError(f"{name}: generated license is not an exact renderer entry")
            if entry(launcher, name) != original:
                raise ValueError(f"{name}: packaged license differs from the renderer")
            print(f"OK: {name} matches the verified renderer")


def read_properties(path: Path) -> dict[str, str]:
    properties: dict[str, str] = {}
    for raw in path.read_text(encoding="utf-8").splitlines():
        line = raw.strip()
        if not line or line.startswith("#"):
            continue
        key, separator, value = line.partition("=")
        if not separator or not key:
            raise ValueError(f"invalid renderer property line: {raw}")
        properties[key] = value
    return properties


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--renderer", type=Path, required=True)
    parser.add_argument("--launcher", type=Path, required=True)
    parser.add_argument("--generated", type=Path, required=True)
    parser.add_argument("--properties", type=Path)
    parser.add_argument("--version")
    parser.add_argument("--sha256")
    parser.add_argument("--abis", nargs="+", required=True)
    args = parser.parse_args()
    try:
        properties = read_properties(args.properties) if args.properties else {}
        expected_version = args.version or properties.get("version")
        expected_sha256 = args.sha256 or properties.get("sourceApkSha256")
        if not expected_version or not expected_sha256:
            raise ValueError("provide --version/--sha256 or --properties with verified metadata")
        if args.properties:
            if properties.get("version") != expected_version:
                raise ValueError("renderer properties version does not match the requested version")
            if properties.get("sourceApkSha256", "").lower() != expected_sha256.lower():
                raise ValueError("renderer properties checksum does not match the requested checksum")
        verify(
            args.renderer,
            args.launcher,
            args.generated,
            args.abis,
            expected_version,
            expected_sha256,
        )
    except (OSError, ValueError, zipfile.BadZipFile, struct.error) as error:
        print(f"Sentrix verification failed: {error}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
