#!/usr/bin/env python3
"""Synthetic ONNX autoregressive runtime smoke test; not a language-quality test."""
from __future__ import annotations

import argparse
import json
import time

import numpy as np
import onnxruntime as ort


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--model", required=True)
    parser.add_argument("--steps", type=int, default=64)
    parser.add_argument("--context", type=int, default=128)
    parser.add_argument("--vocab-size", type=int, default=516)
    args = parser.parse_args()
    if not 1 <= args.steps <= 256:
        parser.error("steps must be 1..256")
    if not 2 <= args.context <= 256:
        parser.error("context must be 2..256")

    opts = ort.SessionOptions()
    opts.intra_op_num_threads = 2
    opts.inter_op_num_threads = 1
    opts.graph_optimization_level = ort.GraphOptimizationLevel.ORT_ENABLE_ALL
    session = ort.InferenceSession(args.model, sess_options=opts, providers=["CPUExecutionProvider"])
    assert session.get_providers()[0] == "CPUExecutionProvider"
    assert session.get_inputs()[0].name == "input_ids"
    assert session.get_outputs()[0].name == "logits"

    tokens = [4, 5, 6, 7]
    latencies = []
    for step in range(args.steps):
        window = tokens[-args.context:]
        input_ids = np.asarray([window], dtype=np.int64)
        started = time.perf_counter()
        logits = session.run(["logits"], {"input_ids": input_ids})[0]
        latencies.append((time.perf_counter() - started) * 1000)
        if logits.shape != (1, len(window), args.vocab_size):
            raise RuntimeError(f"bad logits shape at step {step}: {logits.shape}")
        if not np.isfinite(logits).all():
            raise RuntimeError(f"non-finite logits at step {step}")
        next_id = int(np.argmax(logits[0, -1, :]))
        if not 0 <= next_id < args.vocab_size:
            raise RuntimeError(f"token id out of range: {next_id}")
        tokens.append(next_id)

    report = {
        "status": "passed",
        "provider": session.get_providers()[0],
        "steps": args.steps,
        "generated_token_count": args.steps,
        "final_context_tokens": len(tokens[-args.context:]),
        "median_step_latency_ms": round(float(np.median(latencies)), 4),
        "p95_step_latency_ms": round(float(np.percentile(latencies, 95)), 4),
        "note": "Synthetic random weights; proves iterative tensor/runtime path only, not meaningful text generation.",
    }
    print(json.dumps(report, indent=2))
    session = None
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
