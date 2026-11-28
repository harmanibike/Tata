#!/usr/bin/env python3
"""Create a bounded random-initialized Transformer stress fixture for Android PoC.

Synthetic software benchmark only; no training data or production language capability.
"""
from __future__ import annotations

import argparse
import hashlib
import sys
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT))

import torch
from tools.corpus.train_tokenizer import CharacterBPE
from tools.model.export_transformer_onnx import export
from tools.model.train_transformer import build_model_class
from tools.model.transformer_config import TransformerConfig


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("output", type=Path)
    parser.add_argument("--vocab-size", type=int, default=516)
    parser.add_argument("--hidden-size", type=int, default=128)
    parser.add_argument("--layers", type=int, default=2)
    parser.add_argument("--heads", type=int, default=4)
    parser.add_argument("--intermediate-size", type=int, default=512)
    parser.add_argument("--context-length", type=int, default=128)
    args = parser.parse_args()

    if not (8 <= args.vocab_size <= 2048):
        parser.error("vocab-size harus 8..2048 untuk stress fixture terbatas")
    if not (8 <= args.hidden_size <= 512):
        parser.error("hidden-size harus 8..512")
    if not (1 <= args.layers <= 4):
        parser.error("layers harus 1..4")
    if not (1 <= args.heads <= 8):
        parser.error("heads harus 1..8")
    if not (args.hidden_size % args.heads == 0):
        parser.error("hidden-size harus habis dibagi heads")
    if not (args.hidden_size <= args.intermediate_size <= 2048):
        parser.error("intermediate-size harus hidden-size..2048")
    if not (8 <= args.context_length <= 256):
        parser.error("context-length harus 8..256")

    alphabet_size = args.vocab_size - 4
    alphabet = [chr(0x1000 + index) for index in range(alphabet_size)]
    config = TransformerConfig(
        vocab_size=args.vocab_size,
        hidden_size=args.hidden_size,
        num_layers=args.layers,
        num_heads=args.heads,
        intermediate_size=args.intermediate_size,
        context_length=args.context_length,
        tie_embeddings=True,
    )
    config.validate()
    args.output.parent.mkdir(parents=True, exist_ok=True)

    with tempfile.TemporaryDirectory(prefix="tata-onnx-stress-") as directory:
        work = Path(directory)
        tokenizer_path = work / "tokenizer.json"
        checkpoint_path = work / "best.pt"
        CharacterBPE(alphabet, []).save(tokenizer_path)

        torch.manual_seed(20261129)
        model = build_model_class(torch)(config)
        tokenizer_hash = hashlib.sha256(tokenizer_path.read_bytes()).hexdigest()
        torch.save({
            "format": "tata-transformer-checkpoint",
            "format_version": 1,
            "checkpoint_role": "best_validation",
            "step": 0,
            "seed": 20261129,
            "config": config.report(),
            "model": model.state_dict(),
            "train_meta": {
                "corpus_sha256": "synthetic-stress-fixture-only",
                "tokenizer_sha256": tokenizer_hash,
                "source_register_sha256": "synthetic-stress-register",
            },
            "validation_meta": {
                "corpus_sha256": "synthetic-stress-fixture-only",
                "source_register_sha256": "synthetic-stress-register",
            },
            "training": {
                "initialization": "random",
                "pretrained_weights": False,
            },
        }, checkpoint_path)

        result = export(checkpoint_path, tokenizer_path, args.output)
        print(f"Generated bounded synthetic stress fixture: {result['model']}")
        print(f"Config: {config.report()}")
        print(f"Parameters: {config.parameter_count():,}")
        print(f"Estimated FP32 weights: {config.parameter_count() * 4 / (1024 * 1024):.2f} MiB")
        print(f"ONNX SHA-256: {result['sha256']}")


if __name__ == "__main__":
    main()
