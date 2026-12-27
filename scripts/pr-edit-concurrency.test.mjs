import assert from "node:assert/strict";
import { readdirSync, readFileSync } from "node:fs";
import { join } from "node:path";
import test from "node:test";
import { parse } from "yaml";

const workflowsDir = join(import.meta.dirname, "..", ".github", "workflows");
const workflows = readdirSync(workflowsDir)
  .filter((file) => file.endsWith(".yml"))
  .map((file) => ({ file, config: parse(readFileSync(join(workflowsDir, file), "utf8")) }));

// This fork never cancels an in-flight run: a newer push queues behind the running
// one instead of cancelling it (the shared group keeps only the newest pending run).
// The upstream expression — cancel on push, queue on a plain body/title edit — was
// changed so rapid commits to main cannot leave red cancelled checks behind.
const NEVER_CANCEL = false;
// Reads the PR body itself, so the newest edit should replace an older run.
const BODY_WORKFLOWS = new Set(["pr-captures.yml"]);

const editedWorkflows = workflows.filter(({ config }) =>
  config.on?.pull_request?.types?.includes("edited"),
);

test("the workflows that re-run on a PR edit are known", () => {
  assert.deepEqual(editedWorkflows.map(({ file }) => file).sort(), [
    "ci.yml",
    "pr-captures.yml",
    "regression.yml",
    "windows-render.yml",
  ]);
});

for (const { file, config } of editedWorkflows) {
  if (BODY_WORKFLOWS.has(file)) continue;
  test(`${file}: never cancels an in-flight run, including on a body or title edit`, () => {
    assert.equal(config.concurrency?.["cancel-in-progress"], NEVER_CANCEL);
  });
}
