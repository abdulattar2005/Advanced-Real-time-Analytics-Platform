import assert from "node:assert/strict";
import { test } from "node:test";
import { addPoint, backoffDelay } from "../series.js";

test("addPoint keeps the last N points per metric", () => {
  let s = {};
  for (let i = 0; i < 5; i++) s = addPoint(s, { name: "cpu", value: i }, 3);
  assert.deepEqual(s.cpu.map((p) => p.value), [2, 3, 4]);
});

test("backoffDelay doubles and is capped at 30s", () => {
  assert.equal(backoffDelay(0), 1000);
  assert.equal(backoffDelay(3), 8000);
  assert.equal(backoffDelay(10), 30000);
});
