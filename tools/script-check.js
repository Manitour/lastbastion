// Script check: the KubeJS scripts of the pack without a server, in about a second. tools/server-check.ps1 runs it first.
// Usage: node tools/script-check.js [--pack pack] [--rhino <rhino jar>] [--java <java.exe>] [--tests tools/tests/scripts]
// Prints ERROR and WARN lines and one summary line. Exit code 1 when there is an ERROR.
//   parse   every script with the pack's own Rhino (Parse.java). Spread ({...a}, [...a], (...args)) and class don't parse there.
//   traps   Rhino keeps `const` per function, not per block: in a loop it keeps its first value or throws, in try it throws, in an if it
//           throws once a closure holds it. So `const` only directly in a function body (or at the top of a file); in blocks use `let`.
//           Closures over a `for (let i...)` counter all see its last value (WARN).
//   names   the same top-level name in two files of one folder throws when the second loads.
//   lang    every literal key 'lastbastion.x' must be in assets/lastbastion/lang/en_us.json (unused keys: WARN).
//   data    every ring, good and boss has all its parts (stage files, texts, coins, advancement, gateway).
'use strict'
const fs = require('fs')
const path = require('path')
const { execFileSync } = require('child_process')

const arg = (name, fallback) => {
  const i = process.argv.indexOf(`--${name}`)
  return i > 0 ? process.argv[i + 1] : fallback
}
const repo = path.resolve(__dirname, '..')
const pack = path.resolve(repo, arg('pack', 'pack'))
const kubejs = path.join(pack, 'kubejs')
const testsDir = path.resolve(repo, arg('tests', 'tools/tests/scripts'))
const out = { error: [], warn: [] }
const error = m => out.error.push(m)
const warn = m => out.warn.push(m)

const walk = dir => {
  const found = []
  if (!fs.existsSync(dir)) return found
  for (const name of fs.readdirSync(dir).sort()) {
    const p = path.join(dir, name)
    if (fs.statSync(p).isDirectory()) found.push(...walk(p))
    else if (name.endsWith('.js')) found.push(p)
  }
  return found
}
const folders = ['startup_scripts', 'server_scripts', 'client_scripts'].map(f => ({ name: f, files: walk(path.join(kubejs, f)) }))
const tests = walk(testsDir)
const all = folders.flatMap(f => f.files).concat(tests)
const rel = p => path.relative(repo, p).replace(/\\/g, '/')
const source = {}
all.forEach(p => { source[p] = fs.readFileSync(p, 'utf8') })

// --- parse ---
const findRhino = () => {
  const given = arg('rhino', '')
  if (given) return given
  const mods = 'C:/lastbastion-ai/server/mods'
  const jar = fs.existsSync(mods) ? fs.readdirSync(mods).find(f => /^rhino-.*\.jar$/.test(f)) : null
  return jar ? path.join(mods, jar) : ''
}
const rhino = findRhino()
if (!rhino || !fs.existsSync(rhino)) warn('parse skipped: no Rhino jar (pass --rhino, or sync the AI server)')
else {
  try {
    const text = execFileSync(arg('java', 'java'), ['-cp', rhino, path.join(__dirname, 'script-check', 'Parse.java')].concat(all), { encoding: 'utf8' })
    text.split(/\r?\n/).filter(l => l.startsWith('FAIL ')).forEach(l => error(`parse ${rel(l.slice(5).split(': ')[0])}: ${l.split(': ').slice(1).join(': ')}`))
  } catch (e) {
    warn(`parse skipped: ${String(e.message).split('\n')[0]}`)
  }
}

// --- a small tokenizer: code without comments, strings, template text and regex literals (all kept as spaces, so lines stay) ---
const blank = s => s.replace(/[^\n]/g, ' ')
const strip = src => {
  let o = ''
  let i = 0
  const tpl = [] // brace depth inside each open ${ }
  let last = '' // last significant character of code
  let lastWord = ''
  while (i < src.length) {
    const c = src[i]
    const n = src[i + 1]
    if (tpl.length && c === '}' && tpl[tpl.length - 1] === 0) { tpl.pop(); o += ' '; i++; i = template(i); continue }
    if (c === '/' && n === '/') { const e = src.indexOf('\n', i); const end = e < 0 ? src.length : e; o += blank(src.slice(i, end)); i = end; continue }
    if (c === '/' && n === '*') { const e = src.indexOf('*/', i + 2); const end = e < 0 ? src.length : e + 2; o += blank(src.slice(i, end)); i = end; continue }
    if (c === '\'' || c === '"') {
      let j = i + 1
      while (j < src.length && src[j] !== c && src[j] !== '\n') j += src[j] === '\\' ? 2 : 1
      o += '_' + blank(src.slice(i + 1, j)) + '_'; i = j + 1; last = '_'; continue
    }
    if (c === '`') { o += ' '; i = template(i + 1); last = '_'; continue }
    if (c === '/' && (/[(,=:[!&|?{};+\-*%<>~^]/.test(last) || last === '' || /^(return|typeof|case)$/.test(lastWord))) {
      let j = i + 1
      let cls = false
      while (j < src.length && src[j] !== '\n' && (cls || src[j] !== '/')) { if (src[j] === '\\') j++; else if (src[j] === '[') cls = true; else if (src[j] === ']') cls = false; j++ }
      j++
      while (/[a-z]/.test(src[j] || '')) j++
      o += '_' + blank(src.slice(i + 1, j)); i = j; last = '_'; continue
    }
    if (tpl.length && c === '{') tpl[tpl.length - 1]++
    if (tpl.length && c === '}') tpl[tpl.length - 1]--
    o += c
    if (!/\s/.test(c)) {
      last = c
      if (/[\w$]/.test(c)) { lastWord = /[\w$]/.test(src[i - 1] || '') ? lastWord + c : c } else lastWord = ''
    }
    i++
  }
  return o
  function template (j) {
    while (j < src.length) {
      if (src[j] === '\\') { o += '  '; j += 2; continue }
      if (src[j] === '`') { o += ' '; return j + 1 }
      if (src[j] === '$' && src[j + 1] === '{') { o += '  '; tpl.push(0); return j + 2 }
      o += src[j] === '\n' ? '\n' : ' '
      j++
    }
    return j
  }
}

// --- traps and top-level names ---
const KEYWORD_BLOCK = { if: 'if', for: 'loop', while: 'loop', catch: 'catch', switch: 'switch', with: 'block' }
const scan = (file) => {
  const code = strip(source[file])
  const stack = [] // kinds of open blocks
  const parens = [] // word in front of each open (
  let lastParen = ''
  let line = 1
  const top = []
  const loops = [] // { depth, counter, closures }
  for (let i = 0; i < code.length; i++) {
    const c = code[i]
    if (c === '\n') { line++; continue }
    if (c === '(') {
      const before = code.slice(Math.max(0, i - 40), i)
      const m = before.match(/([\w$]+)\s*$/)
      parens.push(m ? m[1] : '')
    } else if (c === ')') lastParen = parens.pop() || ''
    else if (c === '{') {
      const before = code.slice(Math.max(0, i - 40), i)
      let kind = 'obj'
      if (/=>\s*$/.test(before)) kind = 'fn'
      else if (/\btry\s*$/.test(before)) kind = 'try'
      else if (/\bfinally\s*$/.test(before)) kind = 'try'
      else if (/\belse\s*$/.test(before)) kind = 'if'
      else if (/\bdo\s*$/.test(before)) kind = 'loop'
      else if (/\)\s*$/.test(before)) kind = KEYWORD_BLOCK[lastParen] || 'fn'
      else if (/[;{}]\s*$/.test(before) || before.trim() === '') kind = 'block'
      stack.push(kind)
      if (kind === 'loop') {
        const head = code.slice(Math.max(0, code.lastIndexOf('for', i) - 1), i)
        const m = head.match(/for\s*\(\s*let\s+([\w$]+)/)
        if (m && lastParen === 'for') loops.push({ depth: stack.length, counter: m[1], line: line, closure: false })
      }
    } else if (c === '}') {
      const loop = loops[loops.length - 1]
      if (loop && loop.depth === stack.length) {
        if (loop.closure) warn(`trap ${rel(file)}:${loop.line}: a closure inside "for (let ${loop.counter} ...)" sees the last value of ${loop.counter}; copy it into a let first`)
        loops.pop()
      }
      stack.pop()
    } else if (c === '=' && code[i + 1] === '>' && loops.length) {
      const loop = loops[loops.length - 1]
      const tail = code.slice(i + 2, i + 400)
      if (new RegExp(`(?<![\\w$.])${loop.counter.replace('$', '\\$')}(?![\\w$])`).test(tail.split('\n')[0])) loop.closure = true
    } else if (/[a-z]/.test(c) && !/[\w$.]/.test(code[i - 1] || '')) {
      const word = code.slice(i).match(/^[a-z]+/)[0]
      if (word === 'const') {
        const open = stack.slice(stack.lastIndexOf('fn') + 1).filter(k => k !== 'obj')
        if (open.length) error(`trap ${rel(file)}:${line}: const inside ${open.join(' > ')} block (Rhino: use let there)`)
      }
      if ((word === 'const' || word === 'let' || word === 'var' || word === 'function') && stack.length === 0) {
        const m = code.slice(i).match(/^(?:const|let|var|function)\s+([\w$]+)/)
        if (m) top.push({ name: m[1], line: line })
      }
      i += word.length - 1
    }
  }
  return top
}
const topNames = {}
all.forEach(file => {
  const folder = tests.indexOf(file) >= 0 ? 'server_scripts' : folders.find(f => f.files.indexOf(file) >= 0).name
  scan(file).forEach(t => {
    const key = `${folder} ${t.name}`
    if (topNames[key]) error(`names: ${t.name} at the top of ${rel(topNames[key])} and ${rel(file)}:${t.line} (the second one throws)`)
    else topNames[key] = file
  })
})

// --- lang ---
const langFile = path.join(kubejs, 'assets/lastbastion/lang/en_us.json')
const lang = JSON.parse(fs.readFileSync(langFile, 'utf8'))
const packCode = folders.flatMap(f => f.files).map(p => source[p]).join('\n')
for (const m of packCode.matchAll(/'(lastbastion\.[a-z0-9_.]+)'/g)) if (lang[m[1]] === undefined) error(`lang: '${m[1]}' is used, but missing in en_us.json`)
const jsonText = (function all (dir) {
  let text = ''
  if (!fs.existsSync(dir)) return text
  for (const name of fs.readdirSync(dir)) {
    const p = path.join(dir, name)
    if (fs.statSync(p).isDirectory()) text += all(p)
    else if (name.endsWith('.json')) text += fs.readFileSync(p, 'utf8')
  }
  return text
})(path.join(kubejs, 'data')) + (() => {
  const quests = path.join(pack, 'config/ftbquests')
  return fs.existsSync(quests) ? walk(quests).map(p => fs.readFileSync(p, 'utf8')).join('') : ''
})()
const templates = [...packCode.matchAll(/`(lastbastion\.[^`]*)`/g)].map(m => new RegExp('^' + m[1].replace(/\./g, '\\.').replace(/\$\{[^}]*\}/g, '.+') + '$'))
// Gateways take their name from their id: lastbastion:memory_heart => lastbastion.memory_heart
const gatewayDir = path.join(kubejs, 'data/lastbastion/gateways')
const gateways = (fs.existsSync(gatewayDir) ? fs.readdirSync(gatewayDir) : []).filter(f => f.endsWith('.json')).map(f => `lastbastion.${path.basename(f, '.json')}`)
const unused = Object.keys(lang).filter(key => key.startsWith('lastbastion.') && !packCode.includes(`'${key}'`) && !jsonText.includes(`"${key}"`) &&
  !templates.some(r => r.test(key)) && gateways.indexOf(key) < 0)
if (unused.length) warn(`lang: ${unused.length} keys look unused (items, gateways and quests use some by name): ${unused.join(' ')}`)

// --- data ---
const vm = require('vm')
const configs = {}
vm.createContext(configs)
folders[1].files.filter(p => /_config\.js$/.test(p)).forEach(p => {
  try { vm.runInContext(source[p].replace(/^const (LB_\w+)/m, 'var $1'), configs, { filename: rel(p) }) } catch (e) { error(`data: ${rel(p)} does not run: ${e.message}`) }
})
const exists = p => fs.existsSync(path.join(pack, p))
const R = configs.LB_CONFIG
const B = configs.LB_BOSSES
const C = configs.LB_COINS
if (R && B && C) {
  R.rings.forEach((ring, i) => {
    const n = i + 1
    if (ring.stage) {
      const dir = `config/progressivestages/stages/${ring.stage.split(':')[1]}`
      if (!exists(`${dir}/stage.toml`)) error(`data: ring ${n}: ${dir}/stage.toml missing`)
      else if (exists(`${dir}/rules.toml`)) {
        const rules = fs.readFileSync(path.join(pack, dir, 'rules.toml'), 'utf8')
        ring.dimensions.forEach(d => { if (!rules.includes(d)) error(`data: ring ${n}: ${d} is not in ${dir}/rules.toml`) })
      }
    }
    if (n > 1 && lang[`lastbastion.ring.chat.${n}`] === undefined) error(`data: ring ${n}: lang lastbastion.ring.chat.${n} missing`)
    const goods = Object.keys(ring.depot)
    if (goods.length > 2) warn(`data: ring ${n}: a depot sign shows only the first 2 goods`)
    if (goods.length === 0) warn(`data: ring ${n} has no goods, so its civilians' key can never turn`)
    goods.forEach(good => {
      if (good !== 'food' && !R.goods[good]) error(`data: good ${good}: no item list in LB_CONFIG.goods`)
      ;['', '.sign'].forEach(end => { if (lang[`lastbastion.good.${good}${end}`] === undefined) error(`data: good ${good}: lang lastbastion.good.${good}${end} missing`) })
      if (!C.depot.batch[good]) error(`data: good ${good}: no batch in LB_COINS.depot, it pays no coins`)
    })
    if (!Object.keys(B.bosses).some(id => B.bosses[id].ring === n)) warn(`data: ring ${n} has no boss, so its warriors' key can never turn`)
  })
  Object.keys(B.bosses).forEach(id => {
    const boss = B.bosses[id]
    const keys = ['name', 'summon', 'half', 'death', 'chat'].concat(boss.gateway || id === 'dead_king' ? ['altar'] : [])
    keys.forEach(k => { if (lang[`lastbastion.boss.${id}.${k}`] === undefined) error(`data: boss ${id}: lang lastbastion.boss.${id}.${k} missing`) })
    if (!exists(`kubejs/data/lastbastion/advancement/${id}.json`)) error(`data: boss ${id}: kubejs/data/lastbastion/advancement/${id}.json missing`)
    if (boss.gateway && !exists(`kubejs/data/${boss.gateway.split(':')[0]}/gateways/${boss.gateway.split(':')[1]}.json`)) error(`data: boss ${id}: gateway ${boss.gateway} missing`)
  })
} else error('data: LB_CONFIG, LB_BOSSES or LB_COINS not found')

out.error.forEach(m => console.log(`ERROR ${m}`))
out.warn.forEach(m => console.log(`WARN  ${m}`))
console.log(`script-check: ${all.length} scripts, ${out.error.length} errors, ${out.warn.length} warnings`)
process.exit(out.error.length ? 1 : 0)
