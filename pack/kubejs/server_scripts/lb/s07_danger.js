// S07 danger: hostile mobs grow with distance, the castle zone is quiet, liberated rings are safer. Numbers: s07_danger_config.js
// priority: 60
(() => {
  const $Mob = Java.loadClass('net.minecraft.world.entity.Mob')
  const $Enemy = Java.loadClass('net.minecraft.world.entity.monster.Enemy')
  const $ServerLevel = Java.loadClass('net.minecraft.server.level.ServerLevel')
  const $OwnableEntity = Java.loadClass('net.minecraft.world.entity.OwnableEntity')
  const $MobCategory = Java.loadClass('net.minecraft.world.entity.MobCategory')
  const $Attributes = Java.loadClass('net.minecraft.world.entity.ai.attributes.Attributes')
  const $Modifier = Java.loadClass('net.minecraft.world.entity.ai.attributes.AttributeModifier')
  const $Operation = Java.loadClass('net.minecraft.world.entity.ai.attributes.AttributeModifier$Operation')
  const $ResourceLocation = Java.loadClass('net.minecraft.resources.ResourceLocation')
  const $TagKey = Java.loadClass('net.minecraft.tags.TagKey')
  const $Registries = Java.loadClass('net.minecraft.core.registries.Registries')
  const $AABB = Java.loadClass('net.minecraft.world.phys.AABB')
  const $EventPriority = Java.loadClass('net.neoforged.bus.api.EventPriority')
  const $FinalizeSpawn = Java.loadClass('net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent')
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
  // Inside a structure that brings its own monsters (the same test as vanilla's spawner).
  const isStructureGuard = (level, pos) => {
    const manager = level.structureManager()
    const found = manager.getAllStructuresAt(pos)
    if (found.isEmpty()) return false
    let guard = false
    found.keySet().forEach(structure => {
      if (!guard && structure.spawnOverrides().containsKey($MobCategory.MONSTER) && manager.getStructureAt(pos, structure).isValid()) guard = true
    })
    return guard
  }

  const isCrowded = (level, mob) => {
    const r = LIBERATED.nearbyRadius
    const box = new $AABB(mob.getX() - r, level.getMinBuildHeight(), mob.getZ() - r, mob.getX() + r, level.getMaxBuildHeight(), mob.getZ() + r)
    const around = level.getEntitiesOfClass($Mob, box, other => kindOf(other) !== IGNORED && !other.isPersistenceRequired() && !other.requiresCustomPersistence())
    return around.size() >= LIBERATED.maxNearby
  }

  const isBlocked = (level, mob, kind, spawnType) => {
    const inZone = ZONE.spawnTypes.indexOf(spawnType) >= 0
    const inRing = LIBERATED.spawnTypes.indexOf(spawnType) >= 0
    if (!inZone && !inRing) return false
    const distance = distanceOf(level, mob)
    const atCastle = distance <= ZONE.radius && lb.levelId(level) === 'minecraft:overworld'
    if (inZone && (atCastle || lb.castle.isInside(level, mob.blockPosition()))) return !(kind === BOSS && spawnType === 'EVENT')
    if (!inRing || kind === BOSS || ringAt(distance) >= lb.openRingOf(level.getServer())) return false
    if (Math.random() < LIBERATED.chance && !isCrowded(level, mob)) return false
    return !isStructureGuard(level, mob.blockPosition())
  }

  // --- scaling ---
  const addOnce = (attribute, id, amount) => {
    if (attribute && !attribute.hasModifier(id)) attribute.addPermanentModifier(new $Modifier(id, amount, $Operation.ADD_MULTIPLIED_TOTAL))
  }
  const unscale = mob => {
    const health = mob.getAttribute($Attributes.MAX_HEALTH)
    if (!health || !health.hasModifier(HEALTH_ID)) return
    health.removeModifier(HEALTH_ID)
    const damage = mob.getAttribute($Attributes.ATTACK_DAMAGE)
    if (damage) damage.removeModifier(DAMAGE_ID)
    if (mob.getHealth() > mob.getMaxHealth()) mob.setHealth(mob.getMaxHealth())
  }
  const scale = (level, mob) => {
    const health = mob.getAttribute($Attributes.MAX_HEALTH)
    if (!health) return
    const steps = (distanceOf(level, mob) - CONFIG.scaling.startsAt) / 1000
    const done = health.hasModifier(HEALTH_ID)
    if (!done && steps <= 0) return
    if (isOwned(mob)) {
      unscale(mob)
      return
    }
    if (done) return
    const share = mob.getHealth() / mob.getMaxHealth() // a hurt mob from before S07 stays hurt
    addOnce(health, HEALTH_ID, steps * CONFIG.scaling.healthPer1000)
    addOnce(mob.getAttribute($Attributes.ATTACK_DAMAGE), DAMAGE_ID, steps * CONFIG.scaling.damagePer1000)
    mob.setHealth(mob.getMaxHealth() * share)
  }

  // --- events ---
  // Both events run very often: everything that is not a hostile mob leaves in the first lines.
  let approved = -1 // the mob that just passed the first event, so the second one doesn't roll again

  NativeEvents.onEvent($FinalizeSpawn, lb.safe('spawn check', event => {
    const level = event.getLevel()
    if (!(level instanceof $ServerLevel)) return // a chunk in generation, on another thread
    const mob = event.getEntity()
    const kind = kindOf(mob)
    if (kind === IGNORED) return
    if (isBlocked(level, mob, kind, String(event.getSpawnType()))) {
      event.setSpawnCancelled(true)
      event.setCanceled(true)
    } else approved = mob.getId()
  }))

  // Also catches mods that add mobs without the first event (Iron's ice spider patrols, Ascension's celestial events).
  NativeEvents.onEvent($EventPriority.LOWEST, $EntityJoin, lb.safe('mob scaling', event => {
    const mob = event.getEntity()
    if (!(mob instanceof $Mob)) return
    const level = event.getLevel()
    if (level.isClientSide()) return
    const kind = kindOf(mob)
    if (kind === IGNORED) return
    if (!event.loadedFromDisk() && mob.getId() !== approved) {
      const spawnType = mob.getSpawnType()
      if (spawnType !== null && isBlocked(level, mob, kind, String(spawnType))) {
        event.setCanceled(true)
        return
      }
    }
    if (kind === HOSTILE && CONFIG.scaling.never.indexOf(String(mob.type)) < 0) scale(level, mob)
  }))

  NativeEvents.onEvent($EventPriority.LOWEST, $AnimalTame, lb.safe('taming', event => unscale(event.getAnimal())))

  lb.danger = { kindOf: kindOf, isBlocked: isBlocked, HOSTILE: HOSTILE, BOSS: BOSS }
})()
