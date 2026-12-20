// Checks that the game inside the app is complete and never reaches for the network.
// Run with: node tools/check-assets.js
const fs = require('fs');
const path = require('path');
const vm = require('vm');

const dir = path.join(__dirname, '..', 'app', 'src', 'main', 'assets');
const problems = [];
const html = fs.readFileSync(path.join(dir, 'index.html'), 'utf8');

// every file the page loads must be bundled, not fetched
const refs = [...html.matchAll(/<(?:script|link)\b[^>]*?\b(?:src|href)="([^"]+)"/g)].map(m => m[1]);
for (const ref of refs) {
  if (/^(https?:)?\/\//.test(ref)) problems.push(`index.html loads ${ref} from the network`);
  else if (!fs.existsSync(path.join(dir, ref))) problems.push(`index.html loads ${ref}, which is not in assets`);
}
const css = fs.readFileSync(path.join(dir, 'fonts.css'), 'utf8');
for (const m of css.matchAll(/url\(([^)]+)\)/g)) {
  const ref = m[1].replace(/['"]/g, '');
  if (/^(https?:)?\/\//.test(ref)) problems.push(`fonts.css loads ${ref} from the network`);
  else if (!fs.existsSync(path.join(dir, ref))) problems.push(`fonts.css loads ${ref}, which is not in assets`);
}
if (!refs.includes('three.min.js')) problems.push('index.html does not load the bundled three.min.js');

// the game script must at least parse
const inline = [...html.matchAll(/<script>([\s\S]*?)<\/script>/g)].map(m => m[1]);
if (!inline.length) problems.push('index.html has no game script');
for (const code of inline) {
  try { new vm.Script(code); } catch (e) { problems.push(`game script does not parse: ${e.message}`); }
}
// the hooks the Android side relies on
for (const name of ['riftwingBack', 'riftwingPause', 'RiftwingNative']) {
  if (!html.includes(name)) problems.push(`index.html no longer mentions ${name}, which MainActivity uses`);
}

if (problems.length) {
  console.error(problems.map(p => 'FAIL  ' + p).join('\n'));
  process.exit(1);
}
console.log(`ok: ${refs.length} bundled files referenced, ${inline.length} script parsed, no network loads`);
