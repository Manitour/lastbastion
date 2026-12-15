// S07 danger: hostile mobs grow with distance, the castle zone is quiet, liberated rings are safer. Numbers: s07_danger_config.js
// priority: 60
(() => {
  const $Mob = Java.loadClass('net.minecraft.world.entity.Mob')
  const $Enemy = Java.loadClass('net.minecraft.world.entity.monster.Enemy')
  const $ChunkPos = Java.loadClass('net.minecraft.world.level.ChunkPos')
  const $OwnableEntity = Java.loadClass('net.minecraft.world.entity.OwnableEntity')
  const $MobCategory = Java.loadClass('net.minecraft.world.entity.MobCategory')
  const $Attributes = Java.loadClass('net.minecraft.world.entity.ai.attributes.Attributes')
  const $Modifier = Java.loadClass('net.minecraft.world.entity.ai.attributes.AttributeModifier')
  const $Operation = Java.loadClass('net.minecraft.world.entity.ai.attributes.AttributeModifier$Operation')
  const $ResourceLocation = Java.loadClass('net.minecraft.resources.ResourceLocation')
  const $TagKey = Java.loadClass('net.minecraft.tags.TagKey')
  const $Registries = Java.loadClass('net.minecraft.core.registries.Registries')
  const $AABB = Java.loadClass('net.minecraft.world.phys.AABB')
  const $EntityTypeTest = Java.loadClass('net.minecraft.world.level.entity.EntityTypeTest')
  const $ArrayList = Java.loadClass('java.util.ArrayList')
  const $EventPriority = Java.loadClass('net.neoforged.bus.api.EventPriority')
  const $EntityJoin = Java.loadClass('net.neoforged.neoforge.event.entity.EntityJoinLevelEvent')
  const $AnimalTame = Java.loadClass('net.neoforged.neoforge.event.entity.living.AnimalTameEvent')
  const $Subordinates = Java.loadClass('io.github.manasmods.tensura.util.SubordinateHelper')

  const CONFIG = LB_DANGER
  const lb = LB
  const ZONE = CONFIG.castleZone
  const LIBERATED = CONFIG.liberatedRings
  const HEALTH_ID = $ResourceLocation.parse('lastbastion:distance_health')
  const DAMAGE_ID = $ResourceLocation.parse('lastbastion:distance_damage')
  const BOSSES = $TagKey.create($Registries.ENTITY_TYPE, $ResourceLocation.parse(CONFIG.scaling.bossTag))

  // --- kinds of mobs, looked up once per entity type ---
  const IGNORED = 0
  const HOSTILE = 1
  const BOSS = 2
  const kinds = {}
  const kindOf = mob => {
    const id = String(mob.type)
    const known = kinds[id]
    if (known !== undefined) return known
    const type = mob.entityType
    let kind = mob instanceof $Enemy || type.getCategory() === $MobCategory.MONSTER ? HOSTILE : IGNORED
    if (CONFIG.ignoredMods.indexOf(id.split(':')[0]) >= 0) kind = IGNORED
    else if (type['is(net.minecraft.tags.TagKey)'](BOSSES) || CONFIG.scaling.bosses.indexOf(id) >= 0) kind = BOSS
    kinds[id] = kind
    return kind
  }

  const isOwned = mob => (mob instanceof $OwnableEntity && mob.getOwnerUUID() !== null) || $Subordinates.getSubordinateOwnerUUID(mob) !== null

  // --- distance and rings ---
  const distanceOf = (level, mob) => Math.max(Math.abs(mob.getX()), Math.abs(mob.getZ())) * level.dimensionType().coordinateScale()
  const ringAt = distance => {
    const rings = LB_CONFIG.rings
    for (let i = 0; i < rings.length; i++) if (distance <= rings[i].border) return i + 1
    return rings.length + 1
  }

  // --- blocked spawns ---
  // Inside a structure that brings its own monsters. Vanilla's test (getStructureAt) loads the chunk the structure starts in, and a script must
  // never wait for a chunk: a structure whose first chunk is not loaded counts as "inside".
  const isStructureGuard = (level, pos) => {
    const found = level.structureManager().getAllStructuresAt(pos)
    if (found.isEmpty()) return false
    let guard = false
    found.forEach((structure, starts) => {
      if (guard || !structure.spawnOverrides().containsKey($MobCategory.MONSTER)) return
      const each = starts.iterator()
      while (!guard && each.hasNext()) {
        let packed = each.nextLong()
        let chunk = level.getChunkSource().getChunkNow($ChunkPos.getX(packed), $ChunkPos.getZ(packed))
        let start = chunk && chunk.getStartForStructure(structure)
        if (!chunk || (start && start.isValid() && start.getBoundingBox()['isInside(int,int,int)'](pos.getX(), pos.getY(), pos.getZ()))) guard = true
      }
    })
    return guard
  }

  // Hostile mobs around, counted once per 128 x 128 cell and kept for 200 ticks (a search over 384 x 384 blocks on every spawn try costs too much).
  // The count stops at the limit, and each allowed spawn adds one.
  const CROWD_TYPE = $EntityTypeTest.forClass($Mob)
  const counts = { cells: {}, size: 0, searches: 0, tries: 0 } // searches and tries: read by tests (lb.danger.stats)
  const crowdOf = (level, mob) => {
    const now = level.getServer().getTickCount()
    const cx = Math.floor(mob.getX() / 128)
    const cz = Math.floor(mob.getZ() / 128)
    const key = cx * 100000 + cz
    let cell = counts.cells[key]
    if (cell && cell.until >= now) return cell
    if (counts.size > 2000) {
      counts.cells = {}
      counts.size = 0
    }
    if (!cell) counts.size++
    const r = LIBERATED.nearbyRadius
    const x = cx * 128 + 64
    const z = cz * 128 + 64
    const box = new $AABB(x - r, level.getMinBuildHeight(), z - r, x + r, level.getMaxBuildHeight(), z + r)
    const found = new $ArrayList()
    level['getEntities(net.minecraft.world.level.entity.EntityTypeTest,net.minecraft.world.phys.AABB,java.util.function.Predicate,java.util.List,int)'](
      CROWD_TYPE, box, other => kindOf(other) !== IGNORED && !other.isPersistenceRequired() && !other.requiresCustomPersistence(), found, LIBERATED.maxNearby)
    counts.searches++
    cell = { count: found.size(), until: now + 200 }
    counts.cells[key] = cell
    return cell
  }
  // The castle area reaches this far from 0,0 (no need to look at it for mobs further out).
  const castleReach = server => {
    const area = lb.castle.areaOf(server)
    return area ? Math.max(Math.abs(area.x1), Math.abs(area.x2), Math.abs(area.z1), Math.abs(area.z2)) + 16 : -1
  }

  const isBlocked = (level, mob, kind, spawnType) => {
    const inZone = ZONE.spawnTypes.indexOf(spawnType) >= 0
    const inRing = LIBERATED.spawnTypes.indexOf(spawnType) >= 0
    if (!inZone && !inRing) return false
    const distance = distanceOf(level, mob)
    const overworld = lb.levelId(level) === 'minecraft:overworld'
    if (inZone && overworld && (distance <= ZONE.radius || (distance <= castleReach(level.getServer()) && lb.castle.isInside(level, mob.blockPosition())))) {
      return !(kind === BOSS && spawnType === 'EVENT')
    }
    if (!inRing || kind === BOSS || !overworld || ringAt(distance) >= lb.openRingOf(level.getServer())) return false
    if (Math.random() < LIBERATED.chance) {
      counts.tries++
      let cell = crowdOf(level, mob)
      if (cell.count < LIBERATED.maxNearby) {
        cell.count++
        return false
      }
    }
    return !isStructureGuard(level, mob.blockPosition())
  }

  // --- scaling ---
  const addOnce = (attribute, id, amount) => {
    if (attribute && !attribute.hasModifier(id)) attribute.addPermanentModifier(new $Modifier(id, amount, $Operation.ADD_MULTIPLIED_TOTAL))
  }
  const unscale = mob => {
    const health = mob.getAttribute($Attributes.MAX_HEALTH)
    if (!health || !health.hasModifier(HEALTH_ID)) return
    health['removeModifier(net.minecraft.resources.ResourceLocation)'](HEALTH_ID)
    const damage = mob.getAttribute($Attributes.ATTACK_DAMAGE)
    if (damage) damage['removeModifier(net.minecraft.resources.ResourceLocation)'](DAMAGE_ID)
    if (mob.getHealth() > mob.getMaxHealth()) mob.setHealth(mob.getMaxHealth())
  }
  const scale = (level, mob) => {
    const health = mob.getAttribute($Attributes.MAX_HEALTH)
    if (!health) return
    const steps = CONFIG.scaling.notIn.indexOf(lb.levelId(level)) >= 0 ? 0 : (distanceOf(level, mob) - CONFIG.scaling.startsAt) / 1000
    const done = health.hasModifier(HEALTH_ID)
    if (!done && steps <= 0) return
    if (isOwned(mob)) {
      unscale(mob)
      return
    }
    if (done || steps <= 0) return
    const share = mob.getHealth() / mob.getMaxHealth() // a hurt mob from before S07 stays hurt
    addOnce(health, HEALTH_ID, steps * CONFIG.scaling.healthPer1000)
    addOnce(mob.getAttribute($Attributes.ATTACK_DAMAGE), DAMAGE_ID, steps * CONFIG.scaling.damagePer1000)
    mob.setHealth(mob.getMaxHealth() * share)
  }

  // --- events ---
  // Both events run very often: everything that is not a hostile mob leaves in the first lines.
  let approved = -1 // the mob that just passed the first event, so the second one doesn't roll again
  // A mob is judged once: the same mob joins again as a new one when it goes through a portal.
  const JUDGED = 'lb_judged'

  // Called by startup_scripts/lb/s07_spawn_check.js, only on the server thread.
  global.lbSpawn.check = lb.safe('spawn check', event => {
    const level = event.getLevel()
    const mob = event.getEntity()
    const kind = kindOf(mob)
    if (kind === IGNORED) return
    if (isBlocked(level, mob, kind, String(event.getSpawnType()))) {
      event.setSpawnCancelled(true)
      event.setCanceled(true)
      // A raid waits 40 minutes for a raider that never came.
      let raid = mob.getCurrentRaid && mob.getCurrentRaid()
      if (raid) raid.stop()
    } else approved = mob.getId()
  })

  // Also catches mods that add mobs without the first event (Iron's ice spider patrols, Ascension's celestial events).
  NativeEvents.onEvent($EventPriority.LOWEST, $EntityJoin, lb.safe('mob scaling', event => {
    const mob = event.getEntity()
    if (!(mob instanceof $Mob)) return
    const level = event.getLevel()
    if (level.isClientSide()) return
    const kind = kindOf(mob)
    if (kind === IGNORED) return
    const data = mob.getPersistentData()
    if (!data.getBoolean(JUDGED)) {
      let spawnType = event.loadedFromDisk() || mob.getId() === approved || isOwned(mob) ? null : mob.getSpawnType()
      if (spawnType !== null && isBlocked(level, mob, kind, String(spawnType))) {
        // Raiders come here without the first event (Raid.joinRaid): the raid would wait 40 minutes for them.
        let raid = mob.getCurrentRaid && mob.getCurrentRaid()
        if (raid) raid.stop()
        event.setCanceled(true)
        return
      }
      data.putBoolean(JUDGED, true)
    }
    if (kind === HOSTILE && CONFIG.scaling.never.indexOf(String(mob.type)) < 0) scale(level, mob)
  }))

  NativeEvents.onEvent($EventPriority.LOWEST, $AnimalTame, lb.safe('taming', event => unscale(event.getAnimal())))

  lb.danger = { kindOf: kindOf, isBlocked: isBlocked, HOSTILE: HOSTILE, BOSS: BOSS, stats: counts }
})()
