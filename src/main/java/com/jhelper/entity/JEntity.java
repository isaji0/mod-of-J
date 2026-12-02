package com.jhelper.entity;

import com.jhelper.logic.JBrain;
import com.jhelper.menu.JMenu;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.network.NetworkHooks;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

/** J — огромный помощник. */
public class JEntity extends PathfinderMob implements GeoEntity {

    private static final EntityDataAccessor<String> DATA_ANIM =
            SynchedEntityData.defineId(JEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> DATA_FACE =
            SynchedEntityData.defineId(JEntity.class, EntityDataSerializers.STRING);

    private static final java.util.Set<String> FACES = java.util.Set.of(
            "neutral", "angry", "surprised", "one_eye", "zigzag", "eye_mouth");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    private final JBrain jBrain = new JBrain();
    private final SimpleContainer inventory = new SimpleContainer(10);
    private final SimpleContainer sampleBox = new SimpleContainer(1);   // «образец» для команды «Добудь»

    private UUID masterId;
    private boolean following;
    private boolean guarding;
    private boolean sitting;
    private boolean building;
    private boolean gathering;
    private int gathered;
    private int eatTicks;
    private int faceTicks;
    private int attackCooldown;

    private final Map<Block, Boolean> dropCache = new HashMap<>();
    private net.minecraft.world.item.Item cachedSampleItem;

    public JEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 100.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 48.0)
                .add(Attributes.ATTACK_DAMAGE, 8.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new GatherGoal(this));
        this.goalSelector.addGoal(2, new FollowMasterGoal(this, 1.1, 6.0F, 3.0F));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1,
                new NearestAttackableTargetGoal<>(this, Monster.class, 10, true, false, e -> this.guarding));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_ANIM, "");
        this.entityData.define(DATA_FACE, "neutral");
    }

    // ---------- доступ для других классов ----------

    public JBrain getJBrain() { return jBrain; }
    public SimpleContainer getInventory() { return inventory; }
    public SimpleContainer getSampleBox() { return sampleBox; }
    public boolean isFollowing() { return following; }
    public boolean isGathering() { return gathering; }
    public String getAnimName() { return this.entityData.get(DATA_ANIM); }
    public String getFace() { return this.entityData.get(DATA_FACE); }

    public Player getMaster() {
        if (masterId == null) return null;
        return this.level().getPlayerByUUID(masterId);
    }

    /** Когда J чем-то занят (ест, лежит, сидит, капризничает), он не ходит. */
    public boolean isLocked() { return !computeAnim().isEmpty(); }

    private String computeAnim() {
        if (eatTicks > 0) return "eat";
        if (jBrain.hunger >= 100) return "starve";
        if (jBrain.stress >= 100) return "tantrum";
        if (sitting) return "afk";
        return "";
    }

    private void setFace(String face, int ticks) {
        if (!FACES.contains(face)) face = "neutral";
        this.entityData.set(DATA_FACE, face);
        this.faceTicks = ticks;
    }

    private void clearModes() {
        following = false;
        guarding = false;
        sitting = false;
        building = false;
        gathering = false;
        gathered = 0;
        setTarget(null);
    }

    // ---------- общение ----------

    private void say(ServerPlayer player, JBrain.Reaction r) {
        setFace(r.emotion(), 100);
        if (!r.line().isEmpty()) {
            player.sendSystemMessage(Component.literal("<J> " + r.line()));
        }
    }

    /** Сообщение игрока из чата. */
    public void hear(ServerPlayer player, String text) {
        JBrain.Reaction r = jBrain.hear(text);
        if (r == null) return;
        applyState(player, r);
    }

    /** Кнопка 1..6 в окне J. */
    public void menuCommand(ServerPlayer player, int id) {
        String key = switch (id) {
            case 1 -> "follow";
            case 2 -> "guard";
            case 3 -> "gather";
            case 4 -> "build";
            case 5 -> "kill";
            case 6 -> "sit";
            default -> null;
        };
        if (key == null) return;
        if (key.equals("gather") && sampleBox.getItem(0).isEmpty()) {
            say(player, jBrain.say("need_sample", "none", "idle"));
            return;
        }
        applyState(player, jBrain.act(key));
    }

    private void applyState(ServerPlayer player, JBrain.Reaction r) {
        switch (r.action()) {
            case "follow" -> { clearModes(); masterId = player.getUUID(); following = true; }
            case "guard" -> { clearModes(); masterId = player.getUUID(); following = true; guarding = true; }
            case "build" -> { clearModes(); masterId = player.getUUID(); following = true; building = true; }
            case "gather" -> {
                if (sampleBox.getItem(0).isEmpty()) {
                    say(player, jBrain.say("need_sample", "none", "idle"));
                    return;
                }
                clearModes();
                masterId = player.getUUID();
                gathering = true;
            }
            case "kill" -> {
                masterId = player.getUUID();
                if (!attackNearestMonster()) {
                    say(player, jBrain.say("no_mob", "none", "idle"));
                    return;
                }
            }
            case "stay" -> clearModes();
            case "sit" -> { clearModes(); sitting = true; }
            case "eat" -> { eatFromInventory(player); return; }
            default -> { }
        }
        say(player, r);
    }

    private boolean attackNearestMonster() {
        List<Monster> list = this.level().getEntitiesOfClass(Monster.class,
                this.getBoundingBox().inflate(24.0, 8.0, 24.0));
        Monster best = null;
        double bestDist = Double.MAX_VALUE;
        for (Monster m : list) {
            if (!m.isAlive()) continue;
            double d = this.distanceToSqr(m);
            if (d < bestDist) {
                bestDist = d;
                best = m;
            }
        }
        if (best == null) return false;
        this.setTarget(best);
        return true;
    }

    private void eatFromInventory(ServerPlayer player) {
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEdible()) {
                FoodProperties food = stack.getFoodProperties(this);
                int nutrition = food != null ? food.getNutrition() : 2;
                jBrain.feed(nutrition * 6);
                stack.shrink(1);
                eatTicks = 60;
                say(player, jBrain.say("ate", "eat", "eat"));
                return;
            }
        }
        say(player, jBrain.say("no_food", "none", "idle"));
    }

    // ---------- добыча ----------

    /** Выпадает ли из этого блока предмет-образец. */
    public boolean dropsSample(BlockState state, BlockPos pos) {
        ItemStack sample = sampleBox.getItem(0);
        if (sample.isEmpty() || state.isAir() || !(this.level() instanceof ServerLevel sl)) return false;
        if (sample.getItem() != cachedSampleItem) {
            dropCache.clear();
            cachedSampleItem = sample.getItem();
        }
        Block block = state.getBlock();
        Boolean match = dropCache.get(block);
        if (match == null) {
            match = false;
            for (ItemStack d : Block.getDrops(state, sl, pos, null)) {
                if (ItemStack.isSameItem(d, sample)) {
                    match = true;
                    break;
                }
            }
            dropCache.put(block, match);
        }
        return match && state.getFluidState().isEmpty() && state.getDestroySpeed(sl, pos) >= 0;
    }

    public void addGathered() {
        gathered++;
        if (gathered >= 64) finishGather();
    }

    public void finishGather() {
        if (!gathering) return;
        gathering = false;
        gathered = 0;
        Player m = getMaster();
        if (m instanceof ServerPlayer sp) say(sp, jBrain.say("gather_done", "none", "idle"));
    }

    private void collectDrops() {
        for (ItemEntity ie : this.level().getEntitiesOfClass(ItemEntity.class,
                this.getBoundingBox().inflate(4.0, 3.0, 4.0))) {
            ItemStack rest = inventory.addItem(ie.getItem().copy());
            if (rest.isEmpty()) {
                ie.discard();
            } else {
                ie.setItem(rest);
                gathering = false;   // инвентарь полон
            }
        }
    }

    // ---------- помощь со стройкой ----------

    private void supplyMaster() {
        Player p = getMaster();
        if (p == null || this.distanceToSqr(p) > 100.0) return;
        ItemStack held = p.getMainHandItem();
        if (held.isEmpty() || !(held.getItem() instanceof BlockItem) || held.getCount() >= 16) return;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack s = inventory.getItem(i);
            if (!s.isEmpty() && ItemStack.isSameItemSameTags(s, held)) {
                int n = Math.min(s.getCount(), 64 - held.getCount());
                held.grow(n);
                s.shrink(n);
                return;
            }
        }
    }

    // ---------- окно J (Shift + ПКМ) и кормление ----------

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (player.isShiftKeyDown()) {
            if (!this.level().isClientSide && player instanceof ServerPlayer sp) openMenu(sp);
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        ItemStack held = player.getItemInHand(hand);
        if (!held.isEmpty() && held.isEdible() && jBrain.hunger >= 25) {
            if (!this.level().isClientSide) {
                FoodProperties food = held.getFoodProperties(this);
                int nutrition = food != null ? food.getNutrition() : 2;
                jBrain.feed(nutrition * 6);
                if (!player.getAbilities().instabuild) held.shrink(1);
                eatTicks = 60;
                if (player instanceof ServerPlayer sp) say(sp, jBrain.say("ate", "eat", "eat"));
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    private void openMenu(ServerPlayer player) {
        NetworkHooks.openScreen(player,
                new SimpleMenuProvider((id, inv, p) -> new JMenu(id, inv, this), Component.literal("J")),
                buf -> buf.writeInt(this.getId()));
    }

    // ---------- каждый тик ----------

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) return;

        if (eatTicks > 0) eatTicks--;
        if (attackCooldown > 0) attackCooldown--;
        if (faceTicks > 0 && --faceTicks == 0) this.entityData.set(DATA_FACE, "neutral");

        if (this.tickCount % 1200 == 0) jBrain.minutePassed();

        String anim = computeAnim();
        if (!anim.equals(getAnimName())) this.entityData.set(DATA_ANIM, anim);

        if (!anim.isEmpty()) {
            this.getNavigation().stop();
            if (anim.equals("tantrum") && this.tickCount % 10 == 0) trampleCrops();
            return;
        }

        if (gathering && this.tickCount % 5 == 0) collectDrops();
        if (building && this.tickCount % 20 == 0) supplyMaster();
        fight();
    }

    /** Нападение на цель (команда «Иди убей» или режим охраны). */
    private void fight() {
        LivingEntity t = this.getTarget();
        if (t == null) return;
        if (!t.isAlive()) {
            this.setTarget(null);
            return;
        }
        double d = this.distanceToSqr(t);
        if (d > 12.0) {
            double s = 1.2 * jBrain.speedFactor();
            if (!this.getNavigation().moveTo(t, s)) {
                this.getMoveControl().setWantedPosition(t.getX(), t.getY(), t.getZ(), s);
            }
        } else if (attackCooldown <= 0) {
            this.doHurtTarget(t);
            this.swing(InteractionHand.MAIN_HAND);
            attackCooldown = 20;
        }
        this.getLookControl().setLookAt(t, 30.0F, 30.0F);
    }

    /** Стресс 100%: J топчет грядки. */
    private void trampleCrops() {
        BlockPos base = this.blockPosition();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos p = base.offset(dx, dy, dz);
                    if (this.level().getBlockState(p).is(BlockTags.CROPS)) {
                        this.level().destroyBlock(p, true);
                    }
                }
            }
        }
    }

    // ---------- сохранение ----------

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("JHunger", jBrain.hunger);
        tag.putInt("JStress", jBrain.stress);
        tag.putInt("JQuiet", jBrain.quiet);
        tag.putBoolean("JFollowing", following);
        tag.putBoolean("JGuarding", guarding);
        tag.putBoolean("JSitting", sitting);
        tag.putBoolean("JBuilding", building);
        tag.putBoolean("JGathering", gathering);
        if (masterId != null) tag.putUUID("JMaster", masterId);
        tag.put("JInventory", inventory.createTag());
        tag.put("JSample", sampleBox.createTag());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        jBrain.hunger = tag.getInt("JHunger");
        jBrain.stress = tag.getInt("JStress");
        jBrain.quiet = tag.getInt("JQuiet");
        following = tag.getBoolean("JFollowing");
        guarding = tag.getBoolean("JGuarding");
        sitting = tag.getBoolean("JSitting");
        building = tag.getBoolean("JBuilding");
        gathering = tag.getBoolean("JGathering");
        if (tag.hasUUID("JMaster")) masterId = tag.getUUID("JMaster");
        inventory.fromTag(tag.getList("JInventory", Tag.TAG_COMPOUND));
        sampleBox.fromTag(tag.getList("JSample", Tag.TAG_COMPOUND));
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty()) this.spawnAtLocation(stack);
        }
    }

    // ---------- анимации GeckoLib ----------

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 4, this::predicate));
    }

    private PlayState predicate(AnimationState<JEntity> state) {
        String a = getAnimName();
        if (a.isEmpty()) {
            if (state.isMoving()) {
                if (this.isInWaterOrBubble()) a = "swim";
                else a = this.getDeltaMovement().horizontalDistanceSqr() > 0.03 ? "run" : "walk";
            } else {
                a = "idle";
            }
        }
        return state.setAndContinue(RawAnimation.begin().thenLoop("animation.helper." + a));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
