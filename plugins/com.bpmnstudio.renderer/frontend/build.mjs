import * as esbuild from 'esbuild';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const outDir = path.resolve(__dirname, '../web/dist');

fs.mkdirSync(outDir, { recursive: true });

await esbuild.build({
  entryPoints: [path.join(__dirname, 'src/index.js')],
  bundle: true,
  minify: true,
  sourcemap: false,
  format: 'iife',
  target: ['es2020'],
  outfile: path.join(outDir, 'bpmn-studio-canvas.js'),
  loader: {
    '.css': 'css',
    '.woff': 'dataurl',
    '.woff2': 'dataurl',
    '.ttf': 'dataurl',
    '.eot': 'dataurl',
    '.svg': 'dataurl'
  }
});

const html = `<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <meta http-equiv="Content-Security-Policy" content="default-src 'none'; script-src 'self' 'unsafe-inline'; style-src 'self' 'unsafe-inline'; img-src 'self' data: blob:; font-src 'self' data:;">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>BPMN Studio Canvas</title>
  <link rel="stylesheet" href="bpmn-studio-canvas.css">
</head>
<body class="theme-light">
  <div id="readonly-banner" class="readonly-banner hidden" role="status" aria-live="polite"></div>
  <div id="canvas" class="canvas-root" tabindex="0" aria-label="BPMN 2.0 Diagram Canvas"></div>
  <script src="bpmn-studio-canvas.js"></script>
</body>
</html>
`;

fs.writeFileSync(path.join(outDir, 'index.html'), html, 'utf8');
console.log('Built offline bpmn-js renderer bundle in:', outDir);
