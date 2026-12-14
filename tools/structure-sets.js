// S05 Small buildings give way to large ones. Writes structure sets and tags into pack/kubejs/data. Run: node tools/structure-sets.js [server folder]
// Each small set gets Integrated API's placement type: no start within RANGE chunks of a place of a LARGE set. That also hits places where the large one
// never appears (wrong biome), so the grid gets a little tighter (DENSER) and the number of buildings stays the same.
// Copies of the mods' files (read from the jars of the AI server, or of the folder given): run it again after an update of one of these mods.
const fs = require('fs'), path = require('path'), zlib = require('zlib')
const root = path.join(__dirname, '..'), out = path.join(root, 'pack/kubejs/data'), RANGE = 2, DENSER = 0.76
const LARGE = ['minecraft:villages', 'minecraft:woodland_mansions', 'dungeons_arise:major_structures', 'idas:idas_rare', 'irons_spellbooks:evoker_fort',
  'tensura:labyrinth/labyrinth_tree', 'tensura:villages/dwarf_village', 'tensura:villages/goblin_village', 'tensura:villages/lizardmen_village',
  'tensura:villages/orc_village', 'terralith:rare_village']
const SMALL = ['apotheosis:towers', 'dungeons_arise:minor_structures', 'irons_spellbooks:mangrove_hut', 'irons_spellbooks:mountain_tower',
  'irons_spellbooks:pyromancer_tower', 'tensura:ruin/wizard_tower', 'terralith:regular', 'terralith:rubble', 'terralith:underground', 'minecraft:desert_pyramids', 'minecraft:igloos',
  'minecraft:jungle_temples', 'minecraft:pillager_outposts', 'minecraft:ruined_portals', 'minecraft:swamp_huts']
const IDAS = ['common', 'small'] // IDAS already works like this: its avoid lists only get more entries, and the grid is tighter too

function files(jar) { // all structure sets and their tags in a zip, through the central directory
  const b = fs.readFileSync(jar), all = {}; let e = b.length - 22; while (b.readUInt32LE(e) !== 0x06054b50) e--
  for (let i = 0, p = b.readUInt32LE(e + 16); i < b.readUInt16LE(e + 10); i++) {
    const n = b.readUInt16LE(p + 28), size = b.readUInt32LE(p + 20), at = b.readUInt32LE(p + 42), name = b.toString('utf8', p + 46, p + 46 + n)
    if (/^data\/.*worldgen\/structure_set\/.*json$/.test(name)) { const s = at + 30 + b.readUInt16LE(at + 26) + b.readUInt16LE(at + 28), d = b.subarray(s, s + size); all[name.slice(5)] = parse((b.readUInt16LE(p + 10) ? zlib.inflateRawSync(d) : d).toString('utf8')) }
    p += 46 + n + b.readUInt16LE(p + 30) + b.readUInt16LE(p + 32)
  }
  return all
}
const parse = t => JSON.parse(t.replace(/^\s*\/\/.*$/gm, '').replace(/([,{[\]}\s])\/\/.*$/gm, '$1'))
const server = path.resolve(root, process.argv[2] || 'C:/lastbastion-ai/server')
const mc = path.join(server, 'libraries/net/minecraft/server'), mods = path.join(server, 'mods')
const jars = [...fs.readdirSync(mods).filter(f => f.endsWith('.jar')).map(f => path.join(mods, f)),
  ...fs.readdirSync(mc).flatMap(v => fs.readdirSync(path.join(mc, v)).filter(f => f.endsWith('-extra.jar')).map(f => path.join(mc, v, f)))].map(files)
const write = (file, json) => { const f = path.join(out, file); fs.mkdirSync(path.dirname(f), { recursive: true }); fs.writeFileSync(f, JSON.stringify(json, null, 2) + '\n') }

for (const id of [...SMALL, ...IDAS.map(t => `idas:idas_${t}`)]) {
  const [ns, name] = id.split(':'), file = `${ns}/worldgen/structure_set/${name}.json`, hits = jars.map(j => j[file]).filter(Boolean)
  if (hits.length !== 1) throw new Error(`${id}: found ${hits.length} times`)
  const set = hits[0], p = set.placement
  if (p.type === 'minecraft:random_spread') { p.type = 'integrated_api:advanced_random_spread'; p.super_exclusion_zone = { other_set: '#lastbastion:large', chunk_count: RANGE } }
  else if (!id.startsWith('idas:')) throw new Error(`${id}: ${p.type}`)
  p.spacing = Math.round(p.spacing * DENSER); p.separation = Math.min(p.spacing - 1, Math.round(p.separation * DENSER))
  write(file, set)
}
write('lastbastion/tags/worldgen/structure_set/large.json', { values: LARGE })
for (const t of IDAS) write(`idas/tags/worldgen/structure_set/${t}_avoid.json`, { values: LARGE.filter(s => s !== 'idas:idas_rare' || t === 'small') })
// The rare IDAS buildings are large ones: they don't give way to the small ones any more.
write('idas/tags/worldgen/structure_set/rare_avoid.json', { replace: true, values: ['minecraft:villages', 'idas:idas_underground', 'idas:idas_underground_rare'] })

// Two sets that avoid each other end in an endless loop, and then the chunk never gets ready.
const sets = {}, tags = {}, id = f => f.replace(/worldgen\/structure_set\//, '').replace('/', ':').slice(0, -5)
const mine = {}; const walk = d => fs.readdirSync(d, { withFileTypes: true }).forEach(e => { const f = path.join(d, e.name); if (e.isDirectory()) walk(f); else if (/worldgen.structure_set.*json$/.test(f)) mine[path.relative(out, f).replace(/\\/g, '/')] = parse(fs.readFileSync(f, 'utf8')) }); walk(out)
for (const j of [...jars, mine]) for (const f in j) {
  if (!f.includes('/tags/')) { sets[id(f)] = j[f]; continue }
  const t = '#' + id(f.replace('tags/', '')); tags[t] = [...(j[f].replace ? [] : tags[t] || []), ...j[f].values.map(v => v.id || v)]
}
const resolve = v => [v].flat().flatMap(x => x[0] === '#' ? resolve(tags[x] || []) : [x])
const avoids = s => { const p = (sets[s] || {}).placement || {}; return [p.super_exclusion_zone, p.exclusion_zone, ...(p.exclusion_zones || [])].filter(Boolean).flatMap(z => resolve(z.other_set)) }
const visit = (s, way) => { if (way.includes(s)) throw new Error('These sets avoid each other: ' + [...way, s].join(' > ')); avoids(s).forEach(n => visit(n, [...way, s])) }
Object.keys(sets).forEach(s => visit(s, []))
console.log(`${SMALL.length + IDAS.length} structure sets and ${IDAS.length + 2} tags written`)
