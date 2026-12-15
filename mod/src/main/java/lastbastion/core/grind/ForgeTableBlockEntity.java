package lastbastion.core.grind;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lastbastion.core.gear.GearApi;
import lastbastion.core.gear.GearData;
import lastbastion.core.gear.WeaponData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * MF ForgingTableBlockEntity with +N instead of quality. Slot 4 (centre) holds the weapon, the outer slots the fee.
 * A session: the first strike pays the fee of the start level and rolls the bar; each +N row's fee is paid once per
 * session, the first time the session reaches that level (missing: the level stays, strikes wait for the fee); strikes move the bar (>= 100: +1, < 0: -1); the last
 * allowed crack shatters; a water bucket quenches; right-click with a hammer finalizes (+N written via GearApi).
 * A grid that matches a crafting recipe for a forging hammer is forged into that hammer by one strike.
 */
public class ForgeTableBlockEntity extends BlockEntity {
    public static final int CENTER = 4;
    public static final int FINISH_TICKS = 28;

    private final NonNullList<ItemStack> gridItems = NonNullList.withSize(9, ItemStack.EMPTY);
    private ItemStack targetPreview = ItemStack.EMPTY;
    private boolean hammerRecipe = false;
    private boolean forgingStarted = false;
    private int forgeLevel = 0;
    private int startLevel = 0;
    private int enhancement = 0;
    private int cracks = 0;
    private int quenchCount = 0;
    private int maxQuenchLimit = 5;
    private boolean quenchedBuffActive = false;
    private int totalStrikes = 0;
    private HammerTier activeHammerTier = HammerTier.IRON;
    private final List<ItemStack> paid = new ArrayList<>();
    /** Highest +N whose fee is paid in this session (-1: none). */
    private int paidLevel = -1;
    private int finishingTicks = 0;
    private ItemStack finalizedResult = ItemStack.EMPTY;
    @Nullable
    private UUID finishingPlayerUuid = null;
    private long lastStrikeTick = -1000L;
    private int clientHitAnimTicks = 0;
    private int clientQuenchAnimTicks = 0;
    private int clientAscensionTicks = 0;
    private float prevConvergence = 0.0F;
    private float clientConvergence = 0.0F;

    public ForgeTableBlockEntity(BlockPos pos, BlockState state) {
        super(GrindInit.TABLE_BE.get(), pos, state);
    }

    private static GearData.Grind data() {
        return GearApi.data().grind();
    }

    // ------------------------------------------------------------------ tick (MF tick)

    public static void tick(Level level, BlockPos pos, BlockState state, ForgeTableBlockEntity be) {
        if (be.clientHitAnimTicks > 0) be.clientHitAnimTicks--;
        if (be.clientQuenchAnimTicks > 0) be.clientQuenchAnimTicks--;
        if (be.clientAscensionTicks > 0) be.clientAscensionTicks--;
        be.prevConvergence = be.clientConvergence;
        float targetConv = !be.forgingStarted && be.finishingTicks <= 0 ? 0.0F : 1.0F;
        be.clientConvergence = Mth.lerp(0.14F, be.clientConvergence, targetConv);
        if (be.finishingTicks > 0) {
            be.finishingTicks--;
            if (level.isClientSide) {
                double progress = (FINISH_TICKS - be.finishingTicks) / (double) FINISH_TICKS;
                double angle = progress * Math.PI * 6.0;
                double radius = 0.38 * (1.0 - progress * 0.5);
                double px = pos.getX() + 0.5 + Math.cos(angle) * radius;
                double py = pos.getY() + 1.2 + progress * 0.45;
                double pz = pos.getZ() + 0.5 + Math.sin(angle) * radius;
                level.addParticle(ParticleTypes.TOTEM_OF_UNDYING, px, py, pz, 0.0, 0.03, 0.0);
                level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.5 - Math.cos(angle) * radius, py, pos.getZ() + 0.5 - Math.sin(angle) * radius, 0.0, 0.02, 0.0);
                if (be.finishingTicks == 1 && !be.finalizedResult.isEmpty()) lastbastion.core.grind.client.GrindClient.totem(be.finalizedResult.copy());
            } else if (be.finishingTicks == 0 && !be.finalizedResult.isEmpty()) {
                ItemStack toGive = be.finalizedResult.copy();
                be.finalizedResult = ItemStack.EMPTY;
                Player target = be.finishingPlayerUuid != null ? level.getPlayerByUUID(be.finishingPlayerUuid) : null;
                be.finishingPlayerUuid = null;
                boolean added = false;
                if (target != null && target.isAlive()) {
                    added = target.getInventory().add(toGive);
                    level.playSound(null, target.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.8F, 1.0F);
                    level.playSound(null, target.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.45F, 1.35F);
                }
                if (!added && !toGive.isEmpty()) {
                    ItemEntity e = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 1.25, pos.getZ() + 0.5, toGive);
                    e.setNoPickUpDelay();
                    level.addFreshEntity(e);
                }
                be.resetForgingState();
                be.syncToClient();
            }
        } else if (level.isClientSide && be.forgingStarted) {
            RandomSource rand = level.random;
            if (be.enhancement >= 65 && rand.nextFloat() < be.enhancement / 180.0F) {
                level.addParticle(ParticleTypes.LAVA, pos.getX() + 0.38 + rand.nextDouble() * 0.24, pos.getY() + 1.18 + rand.nextDouble() * 0.15,
                        pos.getZ() + 0.38 + rand.nextDouble() * 0.24, 0.0, 0.01, 0.0);
            }
            if (be.cracks > 0 && rand.nextFloat() < 0.25F) {
                level.addParticle(dust(0.9F, 0.1F, 0.1F, 1.0F), pos.getX() + 0.35 + rand.nextDouble() * 0.3,
                        pos.getY() + 1.05 + rand.nextDouble() * 0.15, pos.getZ() + 0.35 + rand.nextDouble() * 0.3, 0.0, 0.02, 0.0);
            }
            int look = ForgeLook.of(be.forgeLevel);
            if (look >= ForgeLook.EPIC) {
                double spiral = level.getGameTime() * 0.18 % (Math.PI * 2);
                double radius = 0.34;
                double sx = pos.getX() + 0.5 + Math.cos(spiral) * radius;
                double sy = pos.getY() + 1.04 + (level.getGameTime() % 20L) / 20.0 * 0.38;
                double sz = pos.getZ() + 0.5 + Math.sin(spiral) * radius;
                double ox = pos.getX() + 0.5 - Math.cos(spiral) * radius;
                double oz = pos.getZ() + 0.5 - Math.sin(spiral) * radius;
                switch (look) {
                    case ForgeLook.EPIC -> {
                        if (rand.nextFloat() < 0.55F) level.addParticle(dust(0.8F, 0.28F, 1.0F, 0.85F), sx, sy, sz, 0.0, 0.02, 0.0);
                    }
                    case ForgeLook.LEGENDARY -> {
                        if (rand.nextFloat() < 0.7F) {
                            level.addParticle(dust(1.0F, 0.82F, 0.18F, 0.95F), sx, sy, sz, 0.0, 0.025, 0.0);
                            if (rand.nextFloat() < 0.25F) level.addParticle(ParticleTypes.WAX_ON, sx, sy, sz, 0.0, 0.02, 0.0);
                        }
                    }
                    case ForgeLook.MYTHIC -> {
                        level.addParticle(dust(1.0F, 0.18F, 0.28F, 1.0F), sx, sy, sz, 0.0, 0.03, 0.0);
                        if (rand.nextFloat() < 0.35F) level.addParticle(ParticleTypes.FLAME, ox, sy, oz, 0.0, 0.015, 0.0);
                    }
                    default -> {
                        level.addParticle(dust(1.0F, 0.88F, 0.32F, 1.05F), sx, sy, sz, 0.0, 0.03, 0.0);
                        if (rand.nextBoolean()) level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, ox, sy, oz, 0.0, 0.018, 0.0);
                        else level.addParticle(ParticleTypes.END_ROD, ox, sy, oz, 0.0, 0.015, 0.0);
                    }
                }
            }
        }
    }

    private static DustParticleOptions dust(float r, float g, float b, float size) {
        return new DustParticleOptions(new Vector3f(r, g, b), size);
    }

    // ------------------------------------------------------------------ grid (MF interactWithSlot)

    public boolean interactWithSlot(Player player, InteractionHand hand, int slot) {
        if (this.level == null || slot < 0 || slot >= 9 || finishingTicks > 0) return false;
        if (forgingStarted) {
            if (addFeeDuringSession(player, hand, slot)) return true;
            if (!this.level.isClientSide) player.displayClientMessage(Component.translatable("message.lastbastion_core.forge.forging_in_progress").withStyle(ChatFormatting.RED), true);
            return true;
        }
        ItemStack held = player.getItemInHand(hand);
        ItemStack inSlot = gridItems.get(slot);
        if (player.isShiftKeyDown() && held.isEmpty()) {
            boolean any = false;
            for (int i = 0; i < 9; i++) {
                if (gridItems.get(i).isEmpty()) continue;
                if (!this.level.isClientSide) giveOrDrop(player, gridItems.set(i, ItemStack.EMPTY));
                any = true;
            }
            if (any) {
                if (!this.level.isClientSide) {
                    this.level.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.8F, 1.0F);
                    refreshRecipePreview();
                    syncToClient();
                }
                return true;
            }
        }
        if (!inSlot.isEmpty()) {
            // the same fee item on an outer slot: add to that stack instead of taking it out
            if (slot != CENTER && !held.isEmpty() && ItemStack.isSameItemSameComponents(held, inSlot) && inSlot.getCount() < inSlot.getMaxStackSize()) {
                if (!this.level.isClientSide) {
                    int n = Math.min(held.getCount(), inSlot.getMaxStackSize() - inSlot.getCount());
                    inSlot.grow(n);
                    if (!player.getAbilities().instabuild) held.shrink(n);
                    this.level.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.8F, 1.0F);
                    refreshRecipePreview();
                    syncToClient();
                }
                return true;
            }
            if (!this.level.isClientSide) {
                giveOrDrop(player, gridItems.set(slot, ItemStack.EMPTY));
                this.level.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.8F, 1.1F);
                refreshRecipePreview();
                syncToClient();
            }
            return true;
        }
        if (!held.isEmpty()) {
            if (!this.level.isClientSide) {
                // centre and hammer recipes: one item (MF); outer slots: the whole stack (the fee)
                int n = slot == CENTER || held.getMaxStackSize() == 1 || isRecipeIngredient(held) ? 1 : held.getCount();
                gridItems.set(slot, held.copyWithCount(n));
                if (!player.getAbilities().instabuild) held.shrink(n);
                this.level.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.8F, 1.0F);
                refreshRecipePreview();
                syncToClient();
            }
            return true;
        }
        return false;
    }

    /** During a session the grid is locked, but fee items may still go on an outer slot (empty or the same item). */
    private boolean addFeeDuringSession(Player player, InteractionHand hand, int slot) {
        ItemStack held = player.getItemInHand(hand);
        if (slot == CENTER || held.isEmpty() || isRecipeIngredient(held)) return false;
        ItemStack inSlot = gridItems.get(slot);
        if (!inSlot.isEmpty() && (!ItemStack.isSameItemSameComponents(held, inSlot) || inSlot.getCount() >= inSlot.getMaxStackSize())) return false;
        if (!this.level.isClientSide) {
            int n = inSlot.isEmpty() ? held.getCount() : Math.min(held.getCount(), inSlot.getMaxStackSize() - inSlot.getCount());
            if (inSlot.isEmpty()) gridItems.set(slot, held.copyWithCount(n));
            else inSlot.grow(n);
            if (!player.getAbilities().instabuild) held.shrink(n);
            this.level.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.8F, 1.0F);
            syncToClient();
        }
        return true;
    }

    /** Fee items go on as a whole stack; anything that is not in a fee tag goes on one by one (hammer recipes, like MF). */
    private boolean isRecipeIngredient(ItemStack held) {
        for (GearData.Level row : data().levels()) for (GearData.Cost c : row.fee()) if (held.is(c.tag())) return false;
        return true;
    }

    private void giveOrDrop(Player player, ItemStack s) {
        if (s.isEmpty()) return;
        if (!player.getInventory().add(s) && !s.isEmpty()) {
            Containers.dropItemStack(this.level, worldPosition.getX() + 0.5, worldPosition.getY() + 1.1, worldPosition.getZ() + 0.5, s);
        }
    }

    /** The weapon on the centre slot, or a forging hammer when the grid matches its crafting recipe. */
    public void refreshRecipePreview() {
        if (this.level == null) return;
        hammerRecipe = false;
        Optional<ItemStack> hammer = hammerRecipeResult();
        if (hammer.isPresent()) {
            hammerRecipe = true;
            targetPreview = hammer.get();
            return;
        }
        ItemStack c = gridItems.get(CENTER);
        targetPreview = !c.isEmpty() && GearApi.isWeapon(c) ? c.copy() : ItemStack.EMPTY;
    }

    private Optional<ItemStack> hammerRecipeResult() {
        boolean any = false;
        List<ItemStack> items = new ArrayList<>(9);
        for (ItemStack s : gridItems) {
            items.add(s.isEmpty() ? ItemStack.EMPTY : s.copyWithCount(1));
            any |= !s.isEmpty();
        }
        if (!any) return Optional.empty();
        CraftingInput input = CraftingInput.of(3, 3, items);
        Optional<RecipeHolder<CraftingRecipe>> r = this.level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, this.level);
        if (r.isEmpty()) return Optional.empty();
        ItemStack out = r.get().value().assemble(input, this.level.registryAccess());
        return out.getItem() instanceof ForgeHammerItem ? Optional.of(out.copy()) : Optional.empty();
    }

    /** Fee items on the outer slots, per cost of the row. */
    public int[] feeHave(GearData.Level row) {
        int[] have = new int[row == null ? 0 : row.fee().size()];
        if (row == null) return have;
        for (int c = 0; c < have.length; c++) {
            GearData.Cost cost = row.fee().get(c);
            for (int i = 0; i < 9; i++) if (i != CENTER && gridItems.get(i).is(cost.tag())) have[c] += gridItems.get(i).getCount();
        }
        return have;
    }

    public boolean feeOk(GearData.Level row) {
        int[] have = feeHave(row);
        for (int c = 0; c < have.length; c++) if (have[c] < row.fee().get(c).count()) return false;
        return true;
    }

    /** Takes the row's fee from the outer slots; the items join paid (the shatter refund covers every fee of the session). */
    private void payFee(GearData.Level row) {
        for (GearData.Cost cost : row.fee()) {
            int left = cost.count();
            for (int i = 0; i < 9 && left > 0; i++) {
                ItemStack s = gridItems.get(i);
                if (i == CENTER || !s.is(cost.tag())) continue;
                int n = Math.min(left, s.getCount());
                paid.add(s.copyWithCount(n));
                s.shrink(n);
                if (s.isEmpty()) gridItems.set(i, ItemStack.EMPTY);
                left -= n;
            }
        }
    }

    /** Pays the fee of every level above paidLevel up to target (below +10). False: a fee is missing, paidLevel stays below it. */
    private boolean payUpTo(int target) {
        GearData.Grind g = data();
        for (int lv = paidLevel + 1; lv <= Math.min(target, WeaponData.MAX_LEVEL - 1); lv++) {
            GearData.Level row = g.level(lv);
            if (row != null) {
                if (!feeOk(row)) return false;
                payFee(row);
            }
            paidLevel = lv;
        }
        return true;
    }

    /** Highest +N whose fee this session has paid (-1 outside a session); the HUD shows the next one as due. */
    public int getPaidLevel() { return paidLevel; }

    private void feeChat(Player player, int lv, boolean ok) {
        GearData.Level row = data().level(lv);
        if (row == null || row.fee().isEmpty()) return;
        player.displayClientMessage(Component.translatable(ok ? "message.lastbastion_core.forge.fee_level_paid" : "message.lastbastion_core.forge.fee_level_missing", lv, feeText(row))
                .withStyle(ok ? ChatFormatting.GRAY : ChatFormatting.RED), false);
    }

    /** After a level-up (or before a strike): pay the fees owed up to forgeLevel, one chat line per paid level or the missing one. */
    private boolean settleFees(Player player) {
        if (forgeLevel <= paidLevel || forgeLevel >= WeaponData.MAX_LEVEL) return true;
        int from = paidLevel + 1;
        boolean ok = payUpTo(forgeLevel);
        for (int lv = from; lv <= paidLevel; lv++) feeChat(player, lv, true);
        if (!ok) feeChat(player, paidLevel + 1, false);
        return ok;
    }

    // ------------------------------------------------------------------ strike (MF onHammerStrike)

    public void onHammerStrike(Player player, ItemStack hammerStack, ForgeHammerItem hammerItem) {
        if (this.level == null || this.level.isClientSide || finishingTicks > 0) return;
        GearData.Grind g = data();
        long now = this.level.getGameTime();
        if (now - lastStrikeTick < g.session().cooldown()) return;
        lastStrikeTick = now;
        if (!forgingStarted) refreshRecipePreview();
        ServerLevel sl = (ServerLevel) this.level;
        if (targetPreview.isEmpty()) {
            invalid(player, Component.translatable("message.lastbastion_core.forge.invalid_recipe"));
            return;
        }
        RandomSource random = sl.random;
        HammerTier tier = hammerItem.tier();
        if (!forgingStarted && hammerRecipe) {
            activeHammerTier = tier;
            forgeHammer(sl, player, hammerStack, hammerItem);
            return;
        }
        if (!forgingStarted) {
            ItemStack weapon = gridItems.get(CENTER);
            int lv = GearApi.get(weapon).level();
            GearData.Level row = g.level(lv);
            if (lv >= WeaponData.MAX_LEVEL) {
                invalid(player, Component.translatable("message.lastbastion_core.forge.max_level"));
                return;
            }
            if (row == null || g.hammers().size() != 6) {
                invalid(player, Component.translatable("message.lastbastion_core.forge.not_loaded"));
                return;
            }
            if (!feeOk(row)) {
                invalid(player, Component.translatable("message.lastbastion_core.forge.fee_missing", feeText(row)));
                return;
            }
            paid.clear();
            payFee(row);
            paidLevel = lv;
            activeHammerTier = tier;
            clientHitAnimTicks = 14;
            forgingStarted = true;
            startLevel = lv;
            forgeLevel = lv;
            enhancement = ForgeCalc.startBar(g, random, tier);
            cracks = 0;
            quenchCount = 0;
            quenchedBuffActive = false;
            totalStrikes = 1;
            maxQuenchLimit = g.session().quenchLimit() + g.hammer(tier.ordinal()).quench();
            int look = ForgeLook.of(forgeLevel);
            sl.playSound(null, worldPosition, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1.0F, 0.9F + look * 0.1F);
            spawnQualityStrikeSparks(sl, look, true);
            if (look >= ForgeLook.LEGENDARY) playAscensionEffect(sl);
            player.displayClientMessage(Component.translatable("message.lastbastion_core.forge.first_strike_prefix").withStyle(ChatFormatting.YELLOW)
                    .append(ForgeLook.badge(forgeLevel))
                    .append(Component.translatable("message.lastbastion_core.forge.first_strike_suffix", enhancement).withStyle(ChatFormatting.WHITE)), true);
            handleHammerMasteryProgress(player, hammerStack, hammerItem);
            syncToClient();
            return;
        }
        if (forgeLevel >= WeaponData.MAX_LEVEL) {
            invalid(player, Component.translatable("message.lastbastion_core.forge.max_level_finalize"));
            return;
        }
        // a fee missing at a level-up blocks the strikes until it lies on the outer slots (finalize still works)
        if (forgeLevel > paidLevel && !settleFees(player)) {
            this.level.playSound(null, worldPosition, SoundEvents.ANVIL_HIT, SoundSource.BLOCKS, 0.5F, 1.6F);
            syncToClient();
            return;
        }
        activeHammerTier = tier;
        clientHitAnimTicks = 14;
        totalStrikes++;
        ItemStack offhand = player.getOffhandItem();
        ForgeCalc.Stone stone = ForgeCalc.Stone.of(offhand);
        boolean iceSaved = false;
        int outcome;
        if (stone == ForgeCalc.Stone.ICE) {
            outcome = ForgeCalc.roll(random, ForgeCalc.odds(g, forgeLevel, enhancement, tier, quenchedBuffActive, ForgeCalc.Stone.NONE));
            // a crack is stopped with chance ice_save (one stone used); otherwise it happens and the stone stays
            if (outcome == ForgeCalc.CRACK && random.nextDouble() < g.session().iceSave()) {
                outcome = ForgeCalc.DOWN;
                iceSaved = true;
                if (!player.getAbilities().instabuild) offhand.shrink(1);
                sl.playSound(null, worldPosition, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 1.0F, 1.5F);
                particles(sl, ParticleTypes.SNOWFLAKE, 1.15, 25, 0.25, 0.2, 0.25, 0.08);
            }
        } else if (stone == ForgeCalc.Stone.FIRE) {
            outcome = ForgeCalc.roll(random, ForgeCalc.odds(g, forgeLevel, enhancement, tier, quenchedBuffActive, ForgeCalc.Stone.FIRE));
            if (!player.getAbilities().instabuild) offhand.shrink(1);
            sl.playSound(null, worldPosition, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.65F, 1.2F);
            particles(sl, ParticleTypes.FLAME, 1.15, 16, 0.25, 0.15, 0.25, 0.06);
        } else {
            outcome = ForgeCalc.roll(random, ForgeCalc.odds(g, forgeLevel, enhancement, tier, quenchedBuffActive, ForgeCalc.Stone.NONE));
        }
        lastOutcome = outcome;
        quenchedBuffActive = false;
        GearData.Gains gains = g.gains();
        switch (outcome) {
            case ForgeCalc.GREAT, ForgeCalc.UP -> {
                boolean great = outcome == ForgeCalc.GREAT;
                int gain = great ? ForgeCalc.between(random, gains.greatMin(), gains.greatMax()) : ForgeCalc.between(random, gains.upMin(), gains.upMax());
                int oldEnh = enhancement;
                int oldLevel = forgeLevel;
                enhancement += gain;
                while (enhancement >= 100 && forgeLevel < WeaponData.MAX_LEVEL) {
                    enhancement -= 100;
                    forgeLevel++;
                }
                if (forgeLevel >= WeaponData.MAX_LEVEL && enhancement > 100) enhancement = 100;
                if (forgeLevel >= WeaponData.MAX_LEVEL) enhancement = 100;
                boolean ascended = forgeLevel > oldLevel;
                if (great) {
                    sl.playSound(null, worldPosition, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1.0F, 1.45F);
                    sl.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.2F, 1.2F);
                } else {
                    sl.playSound(null, worldPosition, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.9F, 1.2F);
                }
                spawnQualityStrikeSparks(sl, ForgeLook.of(forgeLevel), great);
                if (ascended) {
                    playAscensionEffect(sl);
                    player.displayClientMessage(Component.translatable(great ? "message.lastbastion_core.forge.great_ascend_prefix" : "message.lastbastion_core.forge.success_ascend_prefix", gain)
                            .withStyle(great ? ChatFormatting.GOLD : ChatFormatting.GREEN, ChatFormatting.BOLD)
                            .append(ForgeLook.badge(oldLevel))
                            .append(Component.translatable("message.lastbastion_core.forge.ascend_to"))
                            .append(ForgeLook.badge(forgeLevel))
                            .append(Component.translatable("message.lastbastion_core.forge.ascend_suffix", enhancement).withStyle(great ? ChatFormatting.GREEN : ChatFormatting.AQUA)), true);
                    settleFees(player);
                } else {
                    player.displayClientMessage(Component.translatable(great ? "message.lastbastion_core.forge.great_success" : "message.lastbastion_core.forge.success", gain, oldEnh, enhancement)
                            .withStyle(great ? ChatFormatting.GOLD : ChatFormatting.GREEN).append(ForgeLook.badge(forgeLevel)), true);
                }
            }
            case ForgeCalc.HOLD -> {
                sl.playSound(null, worldPosition, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.8F, 0.95F);
                particles(sl, ParticleTypes.SMOKE, 1.08, 10, 0.15, 0.05, 0.15, 0.02);
                player.displayClientMessage(Component.translatable("message.lastbastion_core.forge.maintain", enhancement).withStyle(ChatFormatting.GRAY), true);
            }
            case ForgeCalc.DOWN -> {
                int penalty = ForgeCalc.between(random, gains.downMin(), gains.downMax());
                int oldEnh = enhancement;
                int oldLevel = forgeLevel;
                enhancement -= penalty;
                boolean downgraded = false;
                if (enhancement < 0) {
                    if (forgeLevel > 0) {
                        forgeLevel--;
                        enhancement = Math.max(0, 100 + enhancement);
                        downgraded = true;
                    } else {
                        enhancement = 0;
                    }
                }
                sl.playSound(null, worldPosition, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.9F, 0.55F);
                particles(sl, ParticleTypes.ANGRY_VILLAGER, 1.15, 6, 0.2, 0.15, 0.2, 0.02);
                if (iceSaved) {
                    player.displayClientMessage(Component.translatable("message.lastbastion_core.forge.ice_stone_saved", penalty, enhancement).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), true);
                } else if (downgraded) {
                    player.displayClientMessage(Component.translatable("message.lastbastion_core.forge.downgrade_prefix", penalty).withStyle(ChatFormatting.GOLD)
                            .append(ForgeLook.badge(oldLevel))
                            .append(Component.translatable("message.lastbastion_core.forge.downgrade_to"))
                            .append(ForgeLook.badge(forgeLevel))
                            .append(Component.translatable("message.lastbastion_core.forge.ascend_suffix", enhancement)), true);
                } else {
                    player.displayClientMessage(Component.translatable("message.lastbastion_core.forge.loss", penalty, oldEnh, enhancement).withStyle(ChatFormatting.GOLD), true);
                }
            }
            default -> {
                cracks++;
                int max = getMaxCracksAllowed();
                if (cracks >= max) {
                    handleShatterAndRefund(sl, player);
                    handleHammerMasteryProgress(player, hammerStack, hammerItem);
                    return;
                }
                sl.playSound(null, worldPosition, SoundEvents.ITEM_BREAK, SoundSource.BLOCKS, 1.0F, 0.65F);
                sl.playSound(null, worldPosition, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 0.8F, 0.6F);
                particles(sl, ParticleTypes.LAVA, 1.1, 14, 0.2, 0.1, 0.2, 0.08);
                player.displayClientMessage(Component.translatable("message.lastbastion_core.forge.crack_warning", cracks, max).withStyle(ChatFormatting.RED, ChatFormatting.BOLD), true);
            }
        }
        handleHammerMasteryProgress(player, hammerStack, hammerItem);
        syncToClient();
    }

    /** Outcome of the last strike (ForgeCalc.GREAT..CRACK, -1 before any), for the tests. */
    private int lastOutcome = -1;

    public int getLastOutcome() {
        return lastOutcome;
    }

    private void invalid(Player player, Component msg) {
        player.displayClientMessage(msg.copy().withStyle(ChatFormatting.RED), true);
        this.level.playSound(null, worldPosition, SoundEvents.ANVIL_HIT, SoundSource.BLOCKS, 0.5F, 1.6F);
    }

    /** "4 x Ring 1 material" for messages and the HUD. */
    public static MutableComponent feeText(GearData.Level row) {
        MutableComponent c = Component.empty();
        for (int i = 0; i < row.fee().size(); i++) {
            GearData.Cost cost = row.fee().get(i);
            if (i > 0) c.append(", ");
            String key = "tag.item." + cost.tag().location().getNamespace() + "." + cost.tag().location().getPath().replace('/', '.');
            c.append(Component.translatable("message.lastbastion_core.forge.fee_item", cost.count(), Component.translatableWithFallback(key, cost.tag().location().toString())));
        }
        return c;
    }

    /** A grid that matches a forging hammer recipe: one strike forges it (finalize effects, the hammer pops out after the animation). */
    private void forgeHammer(ServerLevel sl, Player player, ItemStack hammerStack, ForgeHammerItem hammerItem) {
        ItemStack result = targetPreview.copy();
        for (int i = 0; i < 9; i++) {
            ItemStack s = gridItems.get(i);
            if (s.isEmpty()) continue;
            ItemStack rest = s.getCraftingRemainingItem();
            s.shrink(1);
            if (s.isEmpty()) gridItems.set(i, rest.isEmpty() ? ItemStack.EMPTY : rest.copy());
            else if (!rest.isEmpty()) Containers.dropItemStack(sl, worldPosition.getX() + 0.5, worldPosition.getY() + 1.1, worldPosition.getZ() + 0.5, rest.copy());
        }
        clientHitAnimTicks = 14;
        sl.playSound(null, worldPosition, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1.2F, 0.95F);
        sl.playSound(null, worldPosition, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 1.0F, 1.2F);
        particles(sl, ParticleTypes.WAX_OFF, 1.15, 25, 0.25, 0.2, 0.25, 0.1);
        player.displayClientMessage(Component.translatable("message.lastbastion_core.forge.hammer_forged").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                .append(result.getHoverName().copy().withStyle(ChatFormatting.AQUA)), false);
        finalizedResult = result;
        finishingTicks = FINISH_TICKS;
        finishingPlayerUuid = player.getUUID();
        handleHammerMasteryProgress(player, hammerStack, hammerItem);
        syncToClient();
    }

    // ------------------------------------------------------------------ quench, finalize, shatter (MF)

    public boolean onWaterQuench(Player player, InteractionHand hand) {
        if (this.level == null || !forgingStarted || finishingTicks > 0) return false;
        if (this.level.isClientSide) return true;
        if (quenchCount >= maxQuenchLimit) {
            player.displayClientMessage(Component.translatable("message.lastbastion_core.forge.quench_limit", quenchCount, maxQuenchLimit).withStyle(ChatFormatting.RED), true);
            this.level.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 0.8F, 0.6F);
            return true;
        }
        if (enhancement <= 0) {
            player.displayClientMessage(Component.translatable("message.lastbastion_core.forge.quench_zero").withStyle(ChatFormatting.YELLOW), true);
            return true;
        }
        ServerLevel sl = (ServerLevel) this.level;
        GearData.Gains gains = data().gains();
        int reduce = ForgeCalc.between(sl.random, gains.quenchMin(), gains.quenchMax());
        int oldEnh = enhancement;
        enhancement = Math.max(0, enhancement - reduce);
        quenchCount++;
        quenchedBuffActive = true;
        clientQuenchAnimTicks = 20;
        if (!player.getAbilities().instabuild) player.setItemInHand(hand, new ItemStack(Items.BUCKET));
        sl.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 1.1F);
        sl.playSound(null, worldPosition, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.7F, 1.3F);
        particles(sl, ParticleTypes.CLOUD, 1.1, 22, 0.22, 0.15, 0.22, 0.03);
        particles(sl, ParticleTypes.CAMPFIRE_COSY_SMOKE, 1.15, 8, 0.15, 0.1, 0.15, 0.02);
        int risk = (int) Math.round(getCurrentProbabilities().negative() * 100.0);
        player.displayClientMessage(Component.translatable("message.lastbastion_core.forge.quench_success",
                oldEnh - enhancement, oldEnh, enhancement, risk, maxQuenchLimit - quenchCount, maxQuenchLimit).withStyle(ChatFormatting.AQUA), true);
        syncToClient();
        return true;
    }

    public boolean onFinalize(Player player) {
        if (this.level == null || !forgingStarted || finishingTicks > 0) return false;
        if (this.level.isClientSide) return true;
        ItemStack weapon = gridItems.get(CENTER);
        if (weapon.isEmpty()) return false;
        ServerLevel sl = (ServerLevel) this.level;
        ItemStack result = weapon.copy();
        GearApi.set(result, GearApi.get(result).withLevel(forgeLevel));
        int look = ForgeLook.of(forgeLevel);
        sl.playSound(null, worldPosition, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1.2F, 0.95F);
        sl.playSound(null, worldPosition, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 1.0F, 1.2F);
        if (look >= ForgeLook.MYTHIC) {
            sl.playSound(null, worldPosition, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 1.0F, 1.0F);
            particles(sl, ParticleTypes.END_ROD, 1.2, 40, 0.3, 0.3, 0.3, 0.12);
        } else {
            particles(sl, ParticleTypes.WAX_OFF, 1.15, 25, 0.25, 0.2, 0.25, 0.1);
        }
        player.displayClientMessage(Component.translatable("message.lastbastion_core.forge.finalize_prefix").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                .append(ForgeLook.badge(forgeLevel)).append(" ")
                .append(result.getHoverName().copy().withStyle(ForgeLook.chat(look)))
                .append(Component.translatable("message.lastbastion_core.forge.finalize_suffix", startLevel, forgeLevel, totalStrikes).withStyle(ChatFormatting.YELLOW)), false);
        GearData.Grind g = data();
        if (player instanceof ServerPlayer sp) {
            if (forgeLevel >= g.announceFrom() && forgeLevel != startLevel) {
                GearApi.announce(sp.server, Component.translatable("lastbastion_core.grind.announce.finalize", sp.getDisplayName(), result.getHoverName(), forgeLevel)
                        .withStyle(forgeLevel > startLevel ? ChatFormatting.GOLD : ChatFormatting.GRAY));
            }
            if (forgeLevel >= WeaponData.MAX_LEVEL && startLevel < WeaponData.MAX_LEVEL) GearApi.recordMax(sp, result);
        }
        gridItems.set(CENTER, ItemStack.EMPTY);
        paid.clear();
        finalizedResult = result;
        finishingTicks = FINISH_TICKS;
        finishingPlayerUuid = player.getUUID();
        clientHitAnimTicks = 14;
        syncToClient();
        return true;
    }

    private void handleShatterAndRefund(ServerLevel sl, Player player) {
        GearData.Grind g = data();
        double refundChance = g.session().refund() / 100.0;
        int total = 0;
        int refunded = 0;
        for (ItemStack s : paid) {
            total += s.getCount();
            int back = 0;
            for (int i = 0; i < s.getCount(); i++) if (sl.random.nextDouble() < refundChance) back++;
            refunded += back;
            if (back > 0) sl.addFreshEntity(new ItemEntity(sl, worldPosition.getX() + 0.5, worldPosition.getY() + 1.15, worldPosition.getZ() + 0.5, s.copyWithCount(back)));
        }
        paid.clear();
        ItemStack weapon = gridItems.get(CENTER);
        int gemsBefore = GearApi.gemCount(weapon);
        List<ItemStack> gems = weapon.isEmpty() ? List.of() : GearApi.popGems(weapon, sl.random, (float) (g.session().gemPop() / 100.0));
        for (ItemStack gem : gems) giveOrDrop(player, gem.copy());
        Component name = weapon.getHoverName();
        gridItems.set(CENTER, ItemStack.EMPTY);
        int lostLevel = forgeLevel;
        resetForgingState();
        syncToClient();
        sl.playSound(null, worldPosition, SoundEvents.ANVIL_DESTROY, SoundSource.BLOCKS, 1.2F, 0.8F);
        sl.playSound(null, worldPosition, SoundEvents.SHIELD_BREAK, SoundSource.BLOCKS, 1.2F, 0.7F);
        particles(sl, ParticleTypes.LARGE_SMOKE, 1.1, 30, 0.25, 0.2, 0.25, 0.06);
        particles(sl, ParticleTypes.LAVA, 1.1, 20, 0.25, 0.2, 0.25, 0.1);
        player.displayClientMessage(Component.translatable("message.lastbastion_core.forge.shattered", refunded, total, gems.size(), gemsBefore)
                .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD), false);
        lastShatter = new int[]{refunded, total, gems.size(), gemsBefore};
        if (player instanceof ServerPlayer sp && lostLevel >= g.announceFrom()) {
            GearApi.announce(sp.server, Component.translatable("lastbastion_core.grind.announce.shatter", sp.getDisplayName(), name, lostLevel).withStyle(ChatFormatting.GRAY));
        }
    }

    /** refunded, paid, gems kept, gems before of the last shatter (tests). */
    private int[] lastShatter = new int[4];

    public int[] getLastShatter() {
        return lastShatter;
    }

    private void handleHammerMasteryProgress(Player player, ItemStack hammerStack, ForgeHammerItem hammerItem) {
        int strikes = ForgeHammerItem.strikes(hammerStack) + 1;
        hammerStack.set(GrindInit.HAMMER_STRIKES.get(), strikes);
        HammerTier tier = hammerItem.tier();
        if (tier.mastered()) return;
        int req = data().hammer(tier.ordinal()).mastery();
        if (req <= 0 || strikes < req) return;
        ItemStack mastered = hammerItem.createMasteredStack(hammerStack);
        player.setItemInHand(InteractionHand.MAIN_HAND, mastered);
        if (this.level != null) this.level.playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.15F);
        player.displayClientMessage(Component.translatable("message.lastbastion_core.forge.hammer_mastered_prefix").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD)
                .append(tier.title().withStyle(ChatFormatting.WHITE))
                .append(Component.translatable("message.lastbastion_core.forge.hammer_mastered_mid"))
                .append(mastered.getHoverName().copy().withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                .append(Component.translatable("message.lastbastion_core.forge.hammer_mastered_suffix")), false);
    }

    // ------------------------------------------------------------------ effects (MF spawnQualityStrikeSparks, playAscensionEffect)

    private void particles(ServerLevel sl, ParticleOptions p, double dy, int count, double dx, double ddy, double dz, double speed) {
        sl.sendParticles(p, worldPosition.getX() + 0.5, worldPosition.getY() + dy, worldPosition.getZ() + 0.5, count, dx, ddy, dz, speed);
    }

    private void spawnQualityStrikeSparks(ServerLevel sl, int look, boolean big) {
        double cx = worldPosition.getX() + 0.5;
        double cy = worldPosition.getY() + 1.12;
        double cz = worldPosition.getZ() + 0.5;
        int count = big ? 24 : 14;
        switch (look) {
            case ForgeLook.EPIC -> {
                sl.sendParticles(ParticleTypes.WITCH, cx, cy, cz, count, 0.25, 0.15, 0.25, 0.1);
                sl.sendParticles(ParticleTypes.ENCHANT, cx, cy + 0.2, cz, count, 0.3, 0.2, 0.3, 0.45);
                sl.sendParticles(dust(0.82F, 0.25F, 1.0F, 1.15F), cx, cy, cz, count, 0.24, 0.14, 0.24, 0.08);
            }
            case ForgeLook.LEGENDARY -> {
                sl.sendParticles(ParticleTypes.WAX_ON, cx, cy, cz, count, 0.26, 0.16, 0.26, 0.25);
                sl.sendParticles(ParticleTypes.FLAME, cx, cy, cz, count / 2, 0.22, 0.12, 0.22, 0.07);
                sl.sendParticles(dust(1.0F, 0.84F, 0.18F, 1.25F), cx, cy, cz, count, 0.25, 0.15, 0.25, 0.08);
                if (big) sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, cx, cy, cz, 16, 0.25, 0.2, 0.25, 0.15);
            }
            case ForgeLook.MYTHIC -> {
                sl.sendParticles(ParticleTypes.FLAME, cx, cy, cz, count, 0.26, 0.16, 0.26, 0.09);
                sl.sendParticles(ParticleTypes.LAVA, cx, cy, cz, big ? 10 : 5, 0.18, 0.1, 0.18, 0.06);
                sl.sendParticles(dust(1.0F, 0.16F, 0.28F, 1.3F), cx, cy, cz, count, 0.26, 0.16, 0.26, 0.08);
                sl.sendParticles(ParticleTypes.END_ROD, cx, cy, cz, count / 2, 0.24, 0.16, 0.24, 0.08);
            }
            case ForgeLook.UNKNOWN -> {
                sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, cx, cy, cz, count, 0.28, 0.18, 0.28, 0.09);
                sl.sendParticles(ParticleTypes.END_ROD, cx, cy, cz, count, 0.28, 0.2, 0.28, 0.12);
                sl.sendParticles(ParticleTypes.DRAGON_BREATH, cx, cy, cz, count / 2, 0.24, 0.14, 0.24, 0.05);
                sl.sendParticles(dust(1.0F, 0.88F, 0.3F, 1.35F), cx, cy, cz, count, 0.28, 0.18, 0.28, 0.1);
            }
            case ForgeLook.ROUGH -> {
                sl.sendParticles(ParticleTypes.CRIT, cx, cy, cz, count, 0.2, 0.1, 0.2, 0.14);
                sl.sendParticles(ParticleTypes.SMOKE, cx, cy, cz, 8, 0.18, 0.08, 0.18, 0.03);
            }
            case ForgeLook.FINE -> {
                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, cx, cy, cz, count / 2, 0.24, 0.14, 0.24, 0.08);
                sl.sendParticles(dust(0.3F, 1.0F, 0.4F, 1.0F), cx, cy, cz, count, 0.22, 0.12, 0.22, 0.06);
            }
            default -> {
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, cx, cy, cz, count, 0.24, 0.15, 0.24, 0.25);
                sl.sendParticles(dust(0.25F, 0.9F, 1.0F, 1.0F), cx, cy, cz, count / 2, 0.22, 0.12, 0.22, 0.05);
            }
        }
    }

    private void playAscensionEffect(ServerLevel sl) {
        clientAscensionTicks = 24;
        int look = ForgeLook.of(forgeLevel);
        sl.playSound(null, worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 1.2F, 0.95F + look * 0.06F);
        sl.playSound(null, worldPosition, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 1.0F, 1.35F);
        if (look >= ForgeLook.LEGENDARY) sl.playSound(null, worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.9F, 1.4F);
        if (look >= ForgeLook.MYTHIC) sl.playSound(null, worldPosition, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 0.65F, 1.35F);
        double cx = worldPosition.getX() + 0.5;
        double cy = worldPosition.getY() + 1.08;
        double cz = worldPosition.getZ() + 0.5;
        int ring = 24;
        for (int i = 0; i < ring; i++) {
            double a = i * Math.PI * 2.0 / ring;
            double vx = Math.cos(a) * 0.22;
            double vz = Math.sin(a) * 0.22;
            sl.sendParticles(ParticleTypes.END_ROD, cx + Math.cos(a) * 0.2, cy, cz + Math.sin(a) * 0.2, 0, vx, 0.02, vz, 1.0);
            if (look == ForgeLook.UNKNOWN) {
                sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, cx + Math.cos(a) * 0.18, cy + 0.05, cz + Math.sin(a) * 0.18, 0, vx * 1.15, 0.04, vz * 1.15, 1.0);
            } else if (look >= ForgeLook.LEGENDARY) {
                sl.sendParticles(ParticleTypes.FLAME, cx + Math.cos(a) * 0.18, cy + 0.05, cz + Math.sin(a) * 0.18, 0, vx * 1.1, 0.03, vz * 1.1, 1.0);
            }
        }
        for (int h = 0; h < 8; h++) sl.sendParticles(ParticleTypes.FIREWORK, cx, cy + h * 0.26, cz, 4, 0.12, 0.08, 0.12, 0.06);
    }

    // ------------------------------------------------------------------ state

    public void resetForgingState() {
        forgingStarted = false;
        forgeLevel = 0;
        startLevel = 0;
        enhancement = 0;
        cracks = 0;
        quenchCount = 0;
        quenchedBuffActive = false;
        totalStrikes = 0;
        finishingTicks = 0;
        finalizedResult = ItemStack.EMPTY;
        paid.clear();
        paidLevel = -1;
        refreshRecipePreview();
    }

    public void dropAllContents() {
        if (this.level == null || this.level.isClientSide) return;
        for (int i = 0; i < 9; i++) {
            ItemStack s = gridItems.get(i);
            if (s.isEmpty()) continue;
            Containers.dropItemStack(this.level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.8, worldPosition.getZ() + 0.5, s);
            gridItems.set(i, ItemStack.EMPTY);
        }
        if (!finalizedResult.isEmpty()) {
            Containers.dropItemStack(this.level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.8, worldPosition.getZ() + 0.5, finalizedResult);
            finalizedResult = ItemStack.EMPTY;
        }
    }

    public int getMaxCracksAllowed() {
        return Math.max(1, data().session().maxCracks());
    }

    public ForgeCalc.Odds getCurrentProbabilities() {
        return ForgeCalc.odds(data(), forgeLevel, enhancement, activeHammerTier, quenchedBuffActive, ForgeCalc.Stone.NONE);
    }

    public ItemStack getHammerDisplayStack() {
        Item item = switch (activeHammerTier) {
            case IRON -> GrindInit.IRON_HAMMER.get();
            case MASTERED_IRON -> GrindInit.MASTERED_IRON_HAMMER.get();
            case DIAMOND -> GrindInit.DIAMOND_HAMMER.get();
            case MASTERED_DIAMOND -> GrindInit.MASTERED_DIAMOND_HAMMER.get();
            case NETHERITE -> GrindInit.NETHERITE_HAMMER.get();
            case MASTERED_NETHERITE -> GrindInit.MASTERED_NETHERITE_HAMMER.get();
        };
        return new ItemStack(item);
    }

    public NonNullList<ItemStack> getGridItems() { return gridItems; }
    public ItemStack getTargetPreview() { return !finalizedResult.isEmpty() ? finalizedResult : targetPreview; }
    /** True when the preview is the weapon on the centre slot (the renderer then skips that slot). */
    public boolean previewIsCenter() { return !hammerRecipe && finalizedResult.isEmpty() && !targetPreview.isEmpty(); }
    public boolean isHammerRecipe() { return hammerRecipe; }
    public boolean isForgingStarted() { return forgingStarted || finishingTicks > 0; }
    public int getFinishingTicks() { return finishingTicks; }
    public int getForgeLevel() { return forgeLevel; }
    public int getStartLevel() { return startLevel; }
    public int getEnhancement() { return enhancement; }
    public int getCracks() { return cracks; }
    public int getQuenchCount() { return quenchCount; }
    public int getMaxQuenchLimit() { return maxQuenchLimit; }
    public boolean isQuenchedBuffActive() { return quenchedBuffActive; }
    public int getTotalStrikes() { return totalStrikes; }
    public List<ItemStack> getPaid() { return paid; }
    public int getPaidCount() { int n = 0; for (ItemStack s : paid) n += s.getCount(); return n; }
    public int getClientHitAnimTicks() { return clientHitAnimTicks; }
    public int getClientQuenchAnimTicks() { return clientQuenchAnimTicks; }
    public int getClientAscensionTicks() { return clientAscensionTicks; }
    public float getConvergence(float partialTick) { return Mth.lerp(partialTick, prevConvergence, clientConvergence); }

    /** Test hook: put the session bar and forgeLevel (server side, then synced). */
    public void debugSet(int newLevel, int newEnhancement) {
        forgeLevel = Mth.clamp(newLevel, 0, WeaponData.MAX_LEVEL);
        // a jump is not a level-up: the levels it skips count as paid
        if (forgingStarted) paidLevel = Math.max(paidLevel, Math.min(forgeLevel, WeaponData.MAX_LEVEL - 1));
        enhancement = Mth.clamp(newEnhancement, 0, 100);
        lastStrikeTick = -1000L;
        syncToClient();
    }

    /** Test hook: clear the cracks of the session. */
    public void debugClearCracks() {
        cracks = 0;
    }

    /** Test hook: forget the strike cooldown. */
    public void debugCooldown() {
        lastStrikeTick = -1000L;
    }

    public void syncToClient() {
        setChanged();
        if (this.level != null && !this.level.isClientSide) this.level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    // ------------------------------------------------------------------ save and sync

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.saveAdditional(tag, reg);
        ContainerHelper.saveAllItems(tag, gridItems, true, reg);
        if (!targetPreview.isEmpty()) tag.put("TargetPreview", targetPreview.save(reg));
        if (!finalizedResult.isEmpty()) tag.put("FinalizedResult", finalizedResult.save(reg));
        if (finishingPlayerUuid != null) tag.putUUID("FinishingPlayer", finishingPlayerUuid);
        ListTag paidTag = new ListTag();
        for (ItemStack s : paid) if (!s.isEmpty()) paidTag.add(s.save(reg));
        tag.put("Paid", paidTag);
        tag.putBoolean("HammerRecipe", hammerRecipe);
        tag.putBoolean("ForgingStarted", forgingStarted);
        tag.putInt("Level", forgeLevel);
        tag.putInt("StartLevel", startLevel);
        tag.putInt("PaidLevel", paidLevel);
        tag.putInt("Enhancement", enhancement);
        tag.putInt("Cracks", cracks);
        tag.putInt("QuenchCount", quenchCount);
        tag.putInt("MaxQuenchLimit", maxQuenchLimit);
        tag.putBoolean("QuenchedBuffActive", quenchedBuffActive);
        tag.putInt("TotalStrikes", totalStrikes);
        tag.putInt("ActiveHammerTier", activeHammerTier.ordinal());
        tag.putInt("ClientHitAnimTicks", clientHitAnimTicks);
        tag.putInt("ClientQuenchAnimTicks", clientQuenchAnimTicks);
        tag.putInt("ClientAscensionTicks", clientAscensionTicks);
        tag.putInt("FinishingTicks", finishingTicks);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.loadAdditional(tag, reg);
        for (int i = 0; i < 9; i++) gridItems.set(i, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, gridItems, reg);
        targetPreview = tag.contains("TargetPreview") ? ItemStack.parseOptional(reg, tag.getCompound("TargetPreview")) : ItemStack.EMPTY;
        finalizedResult = tag.contains("FinalizedResult") ? ItemStack.parseOptional(reg, tag.getCompound("FinalizedResult")) : ItemStack.EMPTY;
        finishingPlayerUuid = tag.hasUUID("FinishingPlayer") ? tag.getUUID("FinishingPlayer") : null;
        paid.clear();
        ListTag paidTag = tag.getList("Paid", Tag.TAG_COMPOUND);
        for (int i = 0; i < paidTag.size(); i++) {
            ItemStack s = ItemStack.parseOptional(reg, paidTag.getCompound(i));
            if (!s.isEmpty()) paid.add(s);
        }
        hammerRecipe = tag.getBoolean("HammerRecipe");
        forgingStarted = tag.getBoolean("ForgingStarted");
        forgeLevel = tag.getInt("Level");
        startLevel = tag.getInt("StartLevel");
        paidLevel = tag.contains("PaidLevel") ? tag.getInt("PaidLevel") : (forgingStarted ? forgeLevel : -1);
        enhancement = tag.getInt("Enhancement");
        cracks = tag.getInt("Cracks");
        quenchCount = tag.getInt("QuenchCount");
        maxQuenchLimit = tag.contains("MaxQuenchLimit") ? tag.getInt("MaxQuenchLimit") : 5;
        quenchedBuffActive = tag.getBoolean("QuenchedBuffActive");
        totalStrikes = tag.getInt("TotalStrikes");
        activeHammerTier = HammerTier.byOrdinal(tag.getInt("ActiveHammerTier"));
        clientHitAnimTicks = tag.getInt("ClientHitAnimTicks");
        clientQuenchAnimTicks = tag.getInt("ClientQuenchAnimTicks");
        clientAscensionTicks = tag.getInt("ClientAscensionTicks");
        finishingTicks = tag.getInt("FinishingTicks");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider reg) {
        return saveCustomOnly(reg);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
