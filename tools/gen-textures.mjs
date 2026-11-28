// Generates the 16x16 token item textures. Run from the repo root: node tools/gen-textures.mjs
// Every token is the same silver-rimmed coin with its own colour and a white emblem, so they read as one set.
import { writeFileSync, mkdirSync } from 'node:fs';
import { deflateSync } from 'node:zlib';

const OUT = 'common/src/main/resources/assets/tinkertokens/textures/item';

// 7x7 emblems ('#' = emblem pixel), centred on the coin.
const EMBLEMS = {
  sparkle: ['...#...', '...#...', '..###..', '#######', '..###..', '...#...', '...#...'],
  leaf: ['....###', '...##.#', '..##.##', '.##.##.', '.#.##..', '.#.....', '#......'],
  bolt: ['....##.', '...##..', '..##...', '.#####.', '...##..', '..##...', '.##....'],
  eye: ['.......', '..###..', '.#...#.', '#..#..#', '.#...#.', '..###..', '.......'],
  arrow: ['...#...', '..###..', '.#####.', '#######', '..###..', '..###..', '..###..'],
  double: ['...#...', '..###..', '.##.##.', '...#...', '..###..', '.##.##.', '##...##'],
  reset: ['..###..', '.#...#.', '#....#.', '#...###', '#....#.', '.#.....', '..###..'],
  swap: ['...##..', '######.', '...##..', '.......', '..##...', '.######', '..##...'],
  size: ['###.###', '#.....#', '#.....#', '.......', '#.....#', '#.....#', '###.###'],
  ball: ['..###..', '.#...#.', '#.....#', '##.#.##', '#.....#', '.#...#.', '..###..'],
  plus: ['...#...', '...#...', '...#...', '#######', '...#...', '...#...', '...#...'],
  diamond: ['...#...', '..#.#..', '.#...#.', '#..#..#', '.#...#.', '..#.#..', '...#...'],
  drop: ['...#...', '..###..', '..###..', '.#####.', '.#.###.', '.#####.', '..###..'],
  heart: ['.......', '.##.##.', '#######', '#######', '.#####.', '..###..', '...#...'],
};

// token id -> [coin colour, emblem]
const TOKENS = {
  shiny_token: [[0xd0, 0x98, 0x18], 'sparkle'],
  nature_token: [[0x4c, 0xa8, 0x4a], 'leaf'],
  ability_token: [[0x8a, 0x5c, 0xd0], 'bolt'],
  hidden_ability_token: [[0x4e, 0x2e, 0x8a], 'eye'],
  iv_token: [[0x3a, 0x7c, 0xd8], 'arrow'],
  perfect_iv_token: [[0x22, 0xa8, 0xc8], 'double'],
  ev_reset_token: [[0x6e, 0x80, 0x8c], 'reset'],
  gender_token: [[0xe0, 0x6c, 0xa8], 'swap'],
  size_token: [[0xe0, 0x84, 0x30], 'size'],
  ball_token: [[0xd0, 0x3c, 0x3c], 'ball'],
  level_token: [[0x5e, 0x96, 0x22], 'plus'],
  form_token: [[0x2c, 0xa0, 0x8c], 'diamond'],
  palette_token: [[0xc0, 0x5a, 0x30], 'drop'],
  friendship_token: [[0xe8, 0x50, 0x70], 'heart'],
};

const shade = (c, f) => c.map((v) => Math.max(0, Math.min(255, Math.round(v * f))));

function draw(colour, emblem) {
  const px = new Uint8Array(16 * 16 * 4);
  const set = (x, y, [r, g, b], a = 255) => {
    const i = (y * 16 + x) * 4;
    px[i] = r; px[i + 1] = g; px[i + 2] = b; px[i + 3] = a;
  };
  const cx = 7.5, cy = 7.5;
  for (let y = 0; y < 16; y++) {
    for (let x = 0; x < 16; x++) {
      const d = Math.hypot(x - cx, y - cy);
      if (d > 7.6) continue;
      if (d > 6.8) set(x, y, [0x46, 0x4a, 0x56]); // outline
      else if (d > 5.8) {
        // silver rim, lit from the top left
        const lit = (cx - x + cy - y) / 14;
        set(x, y, shade([0xc8, 0xcc, 0xd4], 0.85 + lit * 0.3));
      } else if (d > 5.0) set(x, y, shade(colour, 0.6)); // inner bevel
      else {
        const lit = (cx - x + cy - y) / 10;
        set(x, y, shade(colour, 1 + lit * 0.18));
      }
    }
  }
  const rows = EMBLEMS[emblem];
  for (let ey = 0; ey < 7; ey++) for (let ex = 0; ex < 7; ex++) if (rows[ey][ex] === '#') set(4 + ex, 4 + ey, [0xfb, 0xfb, 0xf6]);
  // a glint on the rim
  set(4, 2, [0xff, 0xff, 0xff]); set(3, 3, [0xf0, 0xf2, 0xf6]);
  return px;
}

function crc32(buf) {
  let c, crc = 0xffffffff;
  for (let n = 0; n < buf.length; n++) {
    c = (crc ^ buf[n]) & 0xff;
    for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
    crc = (crc >>> 8) ^ c;
  }
  return (crc ^ 0xffffffff) >>> 0;
}

function chunk(type, data) {
  const len = Buffer.alloc(4); len.writeUInt32BE(data.length);
  const td = Buffer.concat([Buffer.from(type), data]);
  const crc = Buffer.alloc(4); crc.writeUInt32BE(crc32(td));
  return Buffer.concat([len, td, crc]);
}

function png(px) {
  const raw = Buffer.alloc(16 * (16 * 4 + 1));
  for (let y = 0; y < 16; y++) {
    raw[y * 65] = 0;
    Buffer.from(px.buffer, y * 64, 64).copy(raw, y * 65 + 1);
  }
  const ihdr = Buffer.alloc(13);
  ihdr.writeUInt32BE(16, 0); ihdr.writeUInt32BE(16, 4);
  ihdr[8] = 8; ihdr[9] = 6; ihdr[10] = 0; ihdr[11] = 0; ihdr[12] = 0;
  return Buffer.concat([
    Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]),
    chunk('IHDR', ihdr), chunk('IDAT', deflateSync(raw)), chunk('IEND', Buffer.alloc(0)),
  ]);
}

mkdirSync(OUT, { recursive: true });
for (const [id, [colour, emblem]] of Object.entries(TOKENS)) {
  writeFileSync(`${OUT}/${id}.png`, png(draw(colour, emblem)));
}
console.log(`wrote ${Object.keys(TOKENS).length} textures to ${OUT}`);

// The mod list logo: the shiny token at 8x, nearest-neighbour.
{
  const src = draw(...TOKENS.shiny_token);
  const S = 8, W = 16 * S;
  const big = new Uint8Array(W * W * 4);
  for (let y = 0; y < W; y++) for (let x = 0; x < W; x++) {
    const s = ((y / S | 0) * 16 + (x / S | 0)) * 4, d = (y * W + x) * 4;
    big.set(src.subarray(s, s + 4), d);
  }
  const raw = Buffer.alloc(W * (W * 4 + 1));
  for (let y = 0; y < W; y++) Buffer.from(big.buffer, y * W * 4, W * 4).copy(raw, y * (W * 4 + 1) + 1);
  const ihdr = Buffer.alloc(13);
  ihdr.writeUInt32BE(W, 0); ihdr.writeUInt32BE(W, 4); ihdr[8] = 8; ihdr[9] = 6;
  writeFileSync('common/src/main/resources/tinkertokens_logo.png', Buffer.concat([
    Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]),
    chunk('IHDR', ihdr), chunk('IDAT', deflateSync(raw)), chunk('IEND', Buffer.alloc(0)),
  ]));
}
