#!/usr/bin/env python3
"""Decrypt an explicit Tata Learning Lab candidate export to a local review file.

This tool does not upload data, approve records, create a training corpus, or train a model.
"""
from __future__ import annotations

import argparse
import base64
import getpass
import hashlib
import json
import os
import tempfile
from pathlib import Path
from typing import Any

from cryptography.hazmat.primitives import hashes
from cryptography.hazmat.primitives.ciphers.aead import AESGCM
from cryptography.hazmat.primitives.kdf.pbkdf2 import PBKDF2HMAC

BACKUP_FORMAT = "tata-knowledge-backup"
BACKUP_VERSION = 1
BACKUP_AAD = b"tata-knowledge-backup:1"
CANDIDATE_FORMAT = "tata-training-candidates"
CANDIDATE_VERSION = 1
MAX_ENVELOPE_BYTES = 7_200_000
MAX_PLAINTEXT_BYTES = 5_000_000
MAX_CANDIDATES = 5_000
MIN_ITERATIONS = 100_000
MAX_ITERATIONS = 500_000


def _b64_field(envelope: dict[str, Any], name: str, expected: int | None = None) -> bytes:
    try:
        value = base64.b64decode(envelope[name], validate=True)
    except (KeyError, ValueError, TypeError) as exc:
        raise ValueError(f"Metadata enkripsi '{name}' tidak valid.") from exc
    if expected is not None and len(value) != expected:
        raise ValueError(f"Panjang metadata enkripsi '{name}' tidak valid.")
    return value


def decrypt_backup(envelope_text: str, password: str) -> str:
    encoded = envelope_text.encode("utf-8")
    if len(encoded) > MAX_ENVELOPE_BYTES:
        raise ValueError("Ukuran file terenkripsi melebihi batas.")
    try:
        envelope = json.loads(envelope_text)
    except json.JSONDecodeError as exc:
        raise ValueError("File bukan JSON cadangan Tata yang valid.") from exc
    if not isinstance(envelope, dict) or envelope.get("format") != BACKUP_FORMAT or envelope.get("version") != BACKUP_VERSION:
        raise ValueError("Format cadangan Tata tidak dikenal.")
    if envelope.get("kdf") != "PBKDF2WithHmacSHA256":
        raise ValueError("Metode derivasi kunci tidak didukung.")
    iterations = envelope.get("iterations")
    if not isinstance(iterations, int) or not MIN_ITERATIONS <= iterations <= MAX_ITERATIONS:
        raise ValueError("Pengaturan iterasi PBKDF2 tidak valid.")
    salt = _b64_field(envelope, "salt", 16)
    nonce = _b64_field(envelope, "iv", 12)
    ciphertext = _b64_field(envelope, "ciphertext")
    if not 16 <= len(ciphertext) <= MAX_PLAINTEXT_BYTES + 16:
        raise ValueError("Ukuran isi cadangan tidak valid.")
    key = PBKDF2HMAC(
        algorithm=hashes.SHA256(), length=32, salt=salt, iterations=iterations
    ).derive(password.encode("utf-8"))
    try:
        plaintext = AESGCM(key).decrypt(nonce, ciphertext, BACKUP_AAD)
    except Exception as exc:
        raise ValueError("Kata sandi salah atau file cadangan telah diubah.") from exc
    if len(plaintext) > MAX_PLAINTEXT_BYTES:
        raise ValueError("Isi cadangan melebihi batas.")
    try:
        return plaintext.decode("utf-8")
    except UnicodeDecodeError as exc:
        raise ValueError("Isi cadangan bukan teks UTF-8 yang valid.") from exc


def _normalize(value: str) -> str:
    return " ".join(value.lower().split())


def _candidate_fingerprint(question: str, correction: str) -> str:
    canonical = _normalize(question) + "\x00" + _normalize(correction)
    return hashlib.sha256(canonical.encode("utf-8")).hexdigest()


def validate_candidate_payload(plaintext: str) -> dict[str, Any]:
    try:
        payload = json.loads(plaintext)
    except json.JSONDecodeError as exc:
        raise ValueError("Isi cadangan bukan JSON kandidat Tata yang valid.") from exc
    if not isinstance(payload, dict) or payload.get("format") != CANDIDATE_FORMAT:
        raise ValueError("File bukan paket kandidat pelatihan Tata.")
    if payload.get("schemaVersion") != CANDIDATE_VERSION:
        raise ValueError("Versi paket kandidat tidak didukung.")
    expected_payload_fields = {
        "format", "schemaVersion", "exportedAt", "candidateCount", "excludedCount",
        "payloadSha256", "candidates", "training_started", "note",
    }
    if set(payload) != expected_payload_fields:
        raise ValueError("Struktur bidang paket kandidat tidak valid.")
    if payload.get("training_started") is not False:
        raise ValueError("Paket kandidat tidak boleh menandai pelatihan sudah dimulai.")
    exported_at = payload.get("exportedAt")
    if isinstance(exported_at, bool) or not isinstance(exported_at, int) or exported_at <= 0:
        raise ValueError("Waktu ekspor tidak valid.")
    candidates = payload.get("candidates")
    if not isinstance(candidates, list) or len(candidates) > MAX_CANDIDATES:
        raise ValueError("Daftar kandidat tidak valid atau melebihi batas.")
    if isinstance(payload.get("candidateCount"), bool) or payload.get("candidateCount") != len(candidates):
        raise ValueError("Jumlah kandidat tidak cocok.")
    excluded = payload.get("excludedCount")
    if isinstance(excluded, bool) or not isinstance(excluded, int) or not 0 <= excluded <= MAX_CANDIDATES:
        raise ValueError("Jumlah catatan yang dikecualikan tidak valid.")
    if not isinstance(payload.get("note"), str) or len(payload["note"]) > 2000:
        raise ValueError("Catatan paket tidak valid.")
    canonical_rows = json.dumps(candidates, ensure_ascii=False, separators=(",", ":"))
    digest = hashlib.sha256(canonical_rows.encode("utf-8")).hexdigest()
    declared_digest = payload.get("payloadSha256")
    if not isinstance(declared_digest, str) or len(declared_digest) != 64 or declared_digest != digest:
        raise ValueError("Hash isi kandidat tidak cocok; file mungkin berubah.")
    seen: set[str] = set()
    required_fields = {
        "candidateId", "question", "correction", "source_note", "record_status",
        "created_at", "training_consent", "training_consent_at", "privacy_review",
        "quality_review", "split", "source_metadata_complete",
    }
    for index, item in enumerate(candidates, 1):
        if not isinstance(item, dict) or set(item) != required_fields:
            raise ValueError(f"Kandidat ke-{index}: struktur bidang tidak valid.")
        for field, maximum in (("candidateId", 64), ("question", 10000), ("correction", 20000), ("source_note", 1000), ("record_status", 32)):
            value = item.get(field)
            if not isinstance(value, str) or len(value) > maximum:
                raise ValueError(f"Kandidat ke-{index}: {field} tidak valid atau terlalu panjang.")
        if not item["question"].strip() or not item["correction"].strip():
            raise ValueError(f"Kandidat ke-{index}: pertanyaan/koreksi kosong.")
        if item["record_status"] not in {"diterima", "diterapkan", "sudah_diuji"}:
            raise ValueError(f"Kandidat ke-{index}: status tidak memenuhi syarat.")
        created_at = item.get("created_at")
        consent_at = item.get("training_consent_at")
        if any(isinstance(value, bool) or not isinstance(value, int) or value <= 0 for value in (created_at, consent_at)):
            raise ValueError(f"Kandidat ke-{index}: waktu catatan/izin tidak valid.")
        if item.get("training_consent") != "granted":
            raise ValueError(f"Kandidat ke-{index}: bukti izin pelatihan tidak valid.")
        if item.get("privacy_review") != "pending" or item.get("quality_review") != "pending":
            raise ValueError(f"Kandidat ke-{index}: pemeriksaan harus tetap pending.")
        if item.get("split") != "unassigned" or item.get("source_metadata_complete") is not False:
            raise ValueError(f"Kandidat ke-{index}: metadata tidak boleh dianggap siap latih.")
        expected_id = _candidate_fingerprint(item["question"], item["correction"])
        if item["candidateId"] != expected_id or expected_id in seen:
            raise ValueError(f"Kandidat ke-{index}: identitas/hash tidak valid atau duplikat.")
        seen.add(expected_id)
    return payload


def decrypt_and_validate(envelope_text: str, password: str) -> str:
    plaintext = decrypt_backup(envelope_text, password)
    validate_candidate_payload(plaintext)
    return plaintext


def write_new_private_file(path: Path, content: str) -> None:
    if path.exists():
        raise FileExistsError("File tujuan sudah ada; pilih nama file baru agar tidak menimpa data.")
    path.parent.mkdir(parents=True, exist_ok=True)
    descriptor = os.open(path, os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600)
    try:
        with os.fdopen(descriptor, "w", encoding="utf-8") as handle:
            handle.write(content)
            handle.write("\n")
            handle.flush()
            os.fsync(handle.fileno())
    except Exception:
        try:
            path.unlink(missing_ok=True)
        except OSError:
            pass
        raise


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--input", required=True, type=Path, help="file kandidat terenkripsi dari Tata")
    parser.add_argument("--output", required=True, type=Path, help="file JSON lokal baru untuk pemeriksaan")
    args = parser.parse_args()
    try:
        if args.input.stat().st_size > MAX_ENVELOPE_BYTES:
            raise ValueError("Ukuran file terenkripsi melebihi batas.")
        envelope = args.input.read_text(encoding="utf-8")
        password = getpass.getpass("Kata sandi ekspor Tata: ")
        plaintext = decrypt_and_validate(envelope, password)
        payload = json.loads(plaintext)
        write_new_private_file(args.output, plaintext)
    except (OSError, UnicodeError, ValueError, FileExistsError) as exc:
        parser.error(str(exc))
    print(json.dumps({
        "status": "decrypted_for_local_review",
        "candidates": payload["candidateCount"],
        "excluded": payload["excludedCount"],
        "output": str(args.output),
        "file_mode": "0600",
        "uploaded": False,
        "training_started": False,
        "next_step": "Lengkapi register sumber dan lakukan pemeriksaan privasi, kualitas, dan lisensi secara manual."
    }, ensure_ascii=False, indent=2))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
