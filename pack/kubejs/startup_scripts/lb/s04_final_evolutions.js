// S04 final evolutions with infinite regeneration need the stage lastbastion:late_ring
// Their items also drive normal evolutions and some need no item at all, so the evolution itself is blocked, not the items.
const $RaceEvents = Java.loadClass('io.github.manasmods.manascore.race.api.RaceEvents')
const $SetRaceEvent = Java.loadClass('io.github.manasmods.manascore.race.api.RaceEvents$SetRaceEvent')
const $EventResult = Java.loadClass('dev.architectury.event.EventResult')
const $StagesAPI = Java.loadClass('com.enviouse.progressivestages.common.api.ProgressiveStagesAPI')
const $ServerPlayer = Java.loadClass('net.minecraft.server.level.ServerPlayer')

const LATE_RING = 'lastbastion:late_ring'
const FINAL_RACES = [
  'tensura:demon_slime', 'tensura:god_slime', 'tensura:divine_vampire',
  'ascension:divine_angel', 'ascension:fallen_angel', 'ascension:cosmic_deity', 'ascension:chaotic_deity',
  'ascension:progenitor_bloodfiend',
  'ascension:ascended_djinn', 'ascension:sovereign_djinn', 'ascension:infinite_djinn', 'ascension:omniversal_djinn',
  'ascension:chaos_dragon',
  'ascension:nine_tail_fox', 'ascension:divine_kitsune',
  'ascension:frog_monarch', 'ascension:death_tyrant', 'ascension:sun_wukong',
  'mysticism:rimeblight_hydra'
]

$RaceEvents.SET_RACE.register(Java.cast($SetRaceEvent, (oldRace, entity, newRace, evolution, teleport, message) => {
  if (!(entity instanceof $ServerPlayer) || !newRace) return $EventResult.pass()
  if (FINAL_RACES.indexOf(String(newRace.getRaceId())) < 0) return $EventResult.pass()
  if ($StagesAPI.hasStage(entity, LATE_RING)) return $EventResult.pass()
  entity.displayClientMessage(Text.red('This final evolution unlocks with a later ring.'), true)
  return $EventResult.interruptFalse()
}))
