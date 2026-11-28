import { describe, expect, it } from "vitest";
import { addPoint } from "../hooks/useMetricStream.js";
import { formatValue } from "../components/MetricCards.jsx";

describe("addPoint", () => {
  it("appends and keeps only the latest N points per metric", () => {
    let s = {};
    for (let i = 0; i < 5; i++) s = addPoint(s, { name: "cpu", value: i }, 3);
    expect(s.cpu.map((p) => p.value)).toEqual([2, 3, 4]);
  });
  it("keeps metrics independent", () => {
    const s = addPoint(addPoint({}, { name: "a", value: 1 }), { name: "b", value: 2 });
    expect(Object.keys(s)).toEqual(["a", "b"]);
  });
});

describe("formatValue", () => {
  it("formats integers and decimals with unit", () => {
    expect(formatValue({ value: 42, unit: "ms" })).toBe("42 ms");
    expect(formatValue({ value: 3.14159, unit: "%" })).toBe("3.1 %");
  });
});
