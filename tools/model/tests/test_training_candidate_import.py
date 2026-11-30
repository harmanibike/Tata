from __future__ import annotations

import base64
import hashlib
import json
import tempfile
import unittest
from pathlib import Path

from cryptography.hazmat.primitives import hashes
from cryptography.hazmat.primitives.ciphers.aead import AESGCM
from cryptography.hazmat.primitives.kdf.pbkdf2 import PBKDF2HMAC

from tools.model.import_training_candidates import (
    decrypt_and_validate,
    validate_candidate_payload,
    write_new_private_file,
)


PASSWORD = "a-long-test-password"
AAD = b"tata-knowledge-backup:1"


def make_candidate(question="Halo Tata", correction="Halo juga") -> dict:
    normalize = lambda value: " ".join(value.lower().split())
    candidate_id = hashlib.sha256(
        (normalize(question) + "\x00" + normalize(correction)).encode("utf-8")
    ).hexdigest()
    return {
        "candidateId": candidate_id,
        "question": question,
        "correction": correction,
        "source_note": "Sumber dicatat pengguna",
        "record_status": "diterapkan",
        "created_at": 1000,
        "training_consent": "granted",
        "training_consent_at": 1200,
        "privacy_review": "pending",
        "quality_review": "pending",
        "split": "unassigned",
        "source_metadata_complete": False,
    }


def make_plaintext() -> str:
    candidates = [make_candidate()]
    compact = json.dumps(candidates, ensure_ascii=False, separators=(",", ":"))
    return json.dumps({
        "format": "tata-training-candidates",
        "schemaVersion": 1,
        "exportedAt": 2000,
        "candidateCount": len(candidates),
        "excludedCount": 2,
        "payloadSha256": hashlib.sha256(compact.encode("utf-8")).hexdigest(),
        "candidates": candidates,
        "training_started": False,
        "note": "Local candidate only",
    }, ensure_ascii=False, separators=(",", ":"))


def encrypt_like_android(plaintext: str, password: str = PASSWORD) -> str:
    salt = bytes(range(16))
    nonce = bytes(range(12))
    key = PBKDF2HMAC(
        algorithm=hashes.SHA256(), length=32, salt=salt, iterations=210_000
    ).derive(password.encode("utf-8"))
    ciphertext = AESGCM(key).encrypt(nonce, plaintext.encode("utf-8"), AAD)
    return json.dumps({
        "format": "tata-knowledge-backup",
        "version": 1,
        "kdf": "PBKDF2WithHmacSHA256",
        "iterations": 210_000,
        "salt": base64.b64encode(salt).decode("ascii"),
        "iv": base64.b64encode(nonce).decode("ascii"),
        "ciphertext": base64.b64encode(ciphertext).decode("ascii"),
    })


class TrainingCandidateImportTests(unittest.TestCase):
    def test_decrypts_android_compatible_envelope_and_validates_candidate(self):
        plaintext = make_plaintext()
        envelope = encrypt_like_android(plaintext)
        self.assertEqual(plaintext, decrypt_and_validate(envelope, PASSWORD))

    def test_wrong_password_is_rejected(self):
        with self.assertRaisesRegex(ValueError, "Kata sandi salah"):
            decrypt_and_validate(encrypt_like_android(make_plaintext()), "wrong-password")

    def test_payload_hash_mismatch_is_rejected(self):
        payload = json.loads(make_plaintext())
        payload["candidates"][0]["correction"] = "Changed after export"
        with self.assertRaisesRegex(ValueError, "Hash isi kandidat tidak cocok"):
            validate_candidate_payload(json.dumps(payload, ensure_ascii=False))

    def test_rejects_unexpected_top_level_fields(self):
        payload = json.loads(make_plaintext())
        payload["device_id"] = "must-not-be-imported"
        with self.assertRaisesRegex(ValueError, "Struktur bidang paket kandidat tidak valid"):
            validate_candidate_payload(json.dumps(payload, ensure_ascii=False))

    def test_candidate_with_pending_privacy_is_preserved_but_not_approved(self):
        payload = json.loads(make_plaintext())
        validate_candidate_payload(json.dumps(payload, ensure_ascii=False))
        self.assertEqual("pending", payload["candidates"][0]["privacy_review"])
        self.assertEqual("unassigned", payload["candidates"][0]["split"])

    def test_ineligible_status_is_rejected(self):
        payload = json.loads(make_plaintext())
        payload["candidates"][0]["record_status"] = "perlu_ditinjau"
        compact = json.dumps(payload["candidates"], ensure_ascii=False, separators=(",", ":"))
        payload["payloadSha256"] = hashlib.sha256(compact.encode("utf-8")).hexdigest()
        with self.assertRaisesRegex(ValueError, "status tidak memenuhi syarat"):
            validate_candidate_payload(json.dumps(payload, ensure_ascii=False))

    def test_rejects_boolean_consent_timestamp(self):
        payload = json.loads(make_plaintext())
        payload["candidates"][0]["training_consent_at"] = True
        compact = json.dumps(payload["candidates"], ensure_ascii=False, separators=(",", ":"))
        payload["payloadSha256"] = hashlib.sha256(compact.encode("utf-8")).hexdigest()
        with self.assertRaisesRegex(ValueError, "waktu catatan/izin tidak valid"):
            validate_candidate_payload(json.dumps(payload, ensure_ascii=False))

    def test_rejects_invalid_export_timestamp(self):
        payload = json.loads(make_plaintext())
        payload["exportedAt"] = True
        with self.assertRaisesRegex(ValueError, "Waktu ekspor tidak valid"):
            validate_candidate_payload(json.dumps(payload, ensure_ascii=False))

    def test_rejects_unexpected_candidate_fields(self):
        payload = json.loads(make_plaintext())
        payload["candidates"][0]["device_id"] = "must-not-be-imported"
        compact = json.dumps(payload["candidates"], ensure_ascii=False, separators=(",", ":"))
        payload["payloadSha256"] = hashlib.sha256(compact.encode("utf-8")).hexdigest()
        with self.assertRaisesRegex(ValueError, "struktur bidang tidak valid"):
            validate_candidate_payload(json.dumps(payload, ensure_ascii=False))

    def test_rejects_oversized_candidate_text(self):
        payload = json.loads(make_plaintext())
        payload["candidates"][0]["question"] = "x" * 10001
        compact = json.dumps(payload["candidates"], ensure_ascii=False, separators=(",", ":"))
        payload["payloadSha256"] = hashlib.sha256(compact.encode("utf-8")).hexdigest()
        with self.assertRaisesRegex(ValueError, "question tidak valid atau terlalu panjang"):
            validate_candidate_payload(json.dumps(payload, ensure_ascii=False))

    def test_output_file_is_private_and_never_overwritten(self):
        with tempfile.TemporaryDirectory() as directory:
            output = Path(directory) / "candidate-review.json"
            write_new_private_file(output, make_plaintext())
            self.assertEqual(make_plaintext(), output.read_text(encoding="utf-8").strip())
            self.assertEqual(0o600, output.stat().st_mode & 0o777)
            with self.assertRaises(FileExistsError):
                write_new_private_file(output, "{}")


if __name__ == "__main__":
    unittest.main()
