import test from 'node:test';
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';

const root = new URL('../extension/', import.meta.url);
const readJson = (name) => JSON.parse(readFileSync(new URL(name, root), 'utf8'));

test('extension asks only for the two sites needed for the handoff', () => {
  const manifest = readJson('manifest.json');
  assert.equal(manifest.manifest_version, 3);
  assert.deepEqual(manifest.permissions, ['declarativeNetRequestWithHostAccess']);
  assert.deepEqual(manifest.host_permissions, [
    'https://www.bystrobank.ru/*',
    'https://t.me/*',
  ]);
  assert.equal(manifest.background, undefined);
  assert.equal(manifest.content_scripts, undefined);
  assert.deepEqual(manifest.declarative_net_request.rule_resources, [
    {id: 'bystrobank-sbp', enabled: true, path: 'rules.json'},
  ]);
});

test('only an exact top-level BystroBank SBP URL becomes a POLAR review link', () => {
  const rules = readJson('rules.json');
  assert.equal(rules.length, 1);
  const [rule] = rules;
  assert.equal(rule.action.type, 'redirect');
  assert.deepEqual(rule.condition.resourceTypes, ['main_frame']);
  assert.equal(rule.condition.isUrlFilterCaseSensitive, true);
  assert.doesNotMatch(rule.condition.regexFilter, /\{30\}/);
  const match = new RegExp(rule.condition.regexFilter);
  const id = 'BD' + 'A1'.repeat(15);
  const source = `https://www.bystrobank.ru/sbp/c2b//${id}`;
  const destination = source.replace(match, rule.action.redirect.regexSubstitution.replace('\\1', '$1'));
  assert.equal(destination, `https://t.me/PolarWallet_bot?startapp=bankqr_${id}`);

  for (const bad of [
    source + '/', source + '?sum=100', source + 'X',
    source.replace(id, id.toLowerCase()),
    source.replace('https:', 'http:'),
    source.replace('www.bystrobank.ru', 'bystrobank.ru'),
    source.replace('www.bystrobank.ru', 'www.bystrobank.ru.evil.example'),
    source.replace('/sbp/c2b//', '/sbp/c2b/'),
  ]) assert.equal(match.test(bad), false, bad);
});
