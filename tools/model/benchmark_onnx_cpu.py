#!/usr/bin/env python3
"""Benchmark a local ONNX Transformer on the current CPU runner.

Synthetic-model benchmark only. Results are specific to the GitHub runner and
must not be presented as Redmi 14C measurements.
"""
from __future__ import annotations

import argparse
import csv
import json
import statistics
import time
from pathlib import Path

import numpy as np
import onnxruntime as ort
import psutil


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--model", type=Path, required=True)
    parser.add_argument("--profile", required=True)
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--context", type=int, required=True)
    parser.add_argument("--vocab-size", type=int, default=516)
    parser.add_argument("--warmup", type=int, default=5)
    parser.add_argument("--repeats", type=int, default=20)
    args = parser.parse_args()

    process = psutil.Process()
    rss_before = process.memory_info().rss
    options = ort.SessionOptions()
    options.intra_op_num_threads = 2
    options.inter_op_num_threads = 1
    options.graph_optimization_level = ort.GraphOptimizationLevel.ORT_ENABLE_ALL
    start = time.perf_counter()
    session = ort.InferenceSession(str(args.model), sess_options=options, providers=["CPUExecutionProvider"])
    session_open_ms = (time.perf_counter() - start) * 1000
    rss_after_session = process.memory_info().rss

    manifest_path = args.model.with_suffix(args.model.suffix + ".manifest.json")
    manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
    parameters = manifest["architecture"]["derived"]["total_parameters"]

    rows = []
    for sequence in sorted(set([1, min(32, args.context), min(64, args.context), args.context])):
        inputs = np.tile((np.arange(sequence, dtype=np.int64) % (args.vocab_size - 4) + 4), (1, 1))
        feed = {"input_ids": inputs}
        for _ in range(args.warmup):
            session.run(["logits"], feed)
        samples = []
        for _ in range(args.repeats):
            begin = time.perf_counter()
            outputs = session.run(["logits"], feed)
            samples.append((time.perf_counter() - begin) * 1000)
        output = outputs[0]
        if output.shape != (1, sequence, args.vocab_size) or not np.isfinite(output).all():
            raise RuntimeError(f"Invalid output for sequence={sequence}: shape={output.shape}")
        rows.append({
            "profile": args.profile,
            "sequence": sequence,
            "median_latency_ms": round(statistics.median(samples), 4),
            "p95_latency_ms": round(float(np.percentile(samples, 95)), 4),
            "output_shape": json.dumps(list(output.shape)),
            "rss_after_inference_mb": round(process.memory_info().rss / (1024 * 1024), 2),
        })

    args.output.parent.mkdir(parents=True, exist_ok=True)
    write_header = not args.output.exists()
    with args.output.open("a", newline="", encoding="utf-8") as handle:
        writer = csv.DictWriter(handle, fieldnames=[
            "profile", "model_size_bytes", "parameters", "session_open_ms",
            "rss_before_mb", "rss_after_session_mb", "sequence",
            "median_latency_ms", "p95_latency_ms", "output_shape",
            "rss_after_inference_mb",
        ])
        if write_header:
            writer.writeheader()
        model_size = args.model.stat().st_size
        for row in rows:
            writer.writerow({
                **row,
                "model_size_bytes": model_size,
                "parameters": parameters,
                "session_open_ms": round(session_open_ms, 4),
                "rss_before_mb": round(rss_before / (1024 * 1024), 2),
                "rss_after_session_mb": round(rss_after_session / (1024 * 1024), 2),
            })

    print(json.dumps({
        "profile": args.profile,
        "model_size_bytes": args.model.stat().st_size,
        "session_open_ms": round(session_open_ms, 3),
        "rss_before_mb": round(rss_before / (1024 * 1024), 2),
        "rss_after_session_mb": round(rss_after_session / (1024 * 1024), 2),
        "measurements": rows,
        "note": "GitHub runner CPU only; not a device benchmark."
    }, indent=2))
    session = None
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
