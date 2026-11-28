#!/usr/bin/env python3
"""Compare FP32 and dynamic INT8 ONNX model size, validity, and CPU latency.

Uses synthetic weights. INT8 output similarity here is a numerical smoke check,
not a language-quality or production accuracy evaluation.
"""
from __future__ import annotations

import argparse
import json
import statistics
import time
from pathlib import Path

import numpy as np
import onnxruntime as ort
from onnxruntime.quantization import QuantType, quantize_dynamic


def make_session(path: Path) -> ort.InferenceSession:
    options = ort.SessionOptions()
    options.intra_op_num_threads = 2
    options.inter_op_num_threads = 1
    options.graph_optimization_level = ort.GraphOptimizationLevel.ORT_ENABLE_ALL
    return ort.InferenceSession(str(path), sess_options=options, providers=["CPUExecutionProvider"])


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--model", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--vocab-size", type=int, default=516)
    parser.add_argument("--context", type=int, default=128)
    parser.add_argument("--warmup", type=int, default=5)
    parser.add_argument("--repeats", type=int, default=20)
    args = parser.parse_args()

    if not args.model.is_file():
        parser.error(f"model not found: {args.model}")
    args.output.parent.mkdir(parents=True, exist_ok=True)
    quantize_dynamic(
        model_input=str(args.model),
        model_output=str(args.output),
        weight_type=QuantType.QInt8,
        op_types_to_quantize=["MatMul", "Gemm"],
    )

    fp32 = make_session(args.model)
    int8 = make_session(args.output)
    lengths = sorted(set([1, min(32, args.context), min(64, args.context), args.context]))
    results = []
    for length in lengths:
        ids = (np.arange(length, dtype=np.int64) % (args.vocab_size - 4) + 4)[None, :]
        feed = {"input_ids": ids}
        base = fp32.run(["logits"], feed)[0]
        quant = int8.run(["logits"], feed)[0]
        if base.shape != quant.shape or not np.isfinite(quant).all():
            raise RuntimeError(f"invalid INT8 output at sequence length {length}")
        diff = np.abs(base - quant)
        denom = float(np.linalg.norm(base) * np.linalg.norm(quant))
        cosine = float(np.sum(base * quant) / denom) if denom else 1.0

        for session in (fp32, int8):
            for _ in range(args.warmup):
                session.run(["logits"], feed)
        timings = {}
        for label, session in (("fp32", fp32), ("int8", int8)):
            samples = []
            for _ in range(args.repeats):
                start = time.perf_counter()
                session.run(["logits"], feed)
                samples.append((time.perf_counter() - start) * 1000)
            timings[label] = {
                "median_ms": round(statistics.median(samples), 4),
                "p95_ms": round(float(np.percentile(samples, 95)), 4),
            }
        results.append({
            "sequence": length,
            "max_abs_error": round(float(diff.max()), 6),
            "mean_abs_error": round(float(diff.mean()), 6),
            "cosine_similarity": round(cosine, 6),
            "timings": timings,
        })

    fp_size = args.model.stat().st_size
    int8_size = args.output.stat().st_size
    report = {
        "status": "passed",
        "fp32_model": str(args.model),
        "int8_model": str(args.output),
        "fp32_size_bytes": fp_size,
        "int8_size_bytes": int8_size,
        "size_reduction_percent": round((1 - int8_size / fp_size) * 100, 2),
        "note": "Synthetic random weights; numeric smoke test only, not a quality evaluation.",
        "results": results,
    }
    print(json.dumps(report, indent=2))
    fp32 = None
    int8 = None
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
