package dev.bloodysever;

import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import com.mojang.brigadier.arguments.StringArgumentType;

public final class SeverEvents {
    private static final ThreadLocal<Boolean> BLEEDING=ThreadLocal.withInitial(()->false);
    @SubscribeEvent public static void unload(net.minecraftforge.event.level.LevelEvent.Unload e){if(e.getLevel() instanceof ServerLevel level)Blood.unload(level);}
    @SubscribeEvent public static void size(net.minecraftforge.event.entity.EntityEvent.Size e){BodySupport.resize(e);}
    @SubscribeEvent public static void joined(net.minecraftforge.event.entity.EntityJoinLevelEvent e){if(e.getEntity() instanceof LivingEntity v && Wounds.mask(v)!=0)v.refreshDimensions();}
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void damage(LivingDamageEvent e) {
        if(e.isCanceled() || e.getAmount()<=0 || e.getEntity().level().isClientSide || BLEEDING.get()) return;
        // Projectiles, thorns and indirect damage must not be counted as weapon hits.
        if(!(e.getSource().getDirectEntity() instanceof Player attacker) || e.getSource().getEntity()!=attacker) return;
        LivingEntity victim=e.getEntity();
        if(!victim.isAlive() || victim==attacker || victim instanceof Player && !SeverConfig.PLAYERS.get()) return;
        var attackerPatch=Bones.patch(attacker);var active=attackerPatch==null?null:attackerPatch.getEpicFightDamageSource();
        var epic=e.getSource() instanceof yesman.epicfight.world.damagesource.EpicFightDamageSource source?source:active;
        // PlayerPatch.attack invokes vanilla Player.attack while holding the EF source in its patch.
        var held=epic!=null && epic==active?epic.getHurtItem():attacker.getItemInHand(Bones.attackingHand(attacker));
        if(SeverConfig.REQUIRE_WEAPON.get() && held.isEmpty()) return;
        if(!Bones.supported(victim) || victim.getRandom().nextDouble()>=SeverConfig.CHANCE.get()) return;
        var hit=Bones.selectHit(attacker,victim,CutHistory.selectionMask(victim));
        var animation=epic!=null && epic.getAnimation() instanceof yesman.epicfight.api.animation.types.AttackAnimation a?a:null;
        WeaponTrajectory.damageAnimation(animation);
        try{
            if(!SeverConfig.WEAPON_CUTS.get()){if(hit!=null && hit.limb()!=null)sever(victim,hit.limb(),attacker);return;}
            if(hit!=null && hit.limb()!=null && sever(victim,hit.limb(),attacker))return;
            // A selected axis can miss while the same blade actually intersects an adjacent region.
            for(var region:Limb.values())if((hit==null || region!=hit.limb()) && CutHistory.available(victim,region) && sever(victim,region,attacker))return;
        }finally{WeaponTrajectory.damageAnimation(null);}
    }
    public static boolean sever(LivingEntity victim,Limb limb,LivingEntity attacker) {
        var slice=SeverConfig.WEAPON_CUTS.get()?WeaponTrajectory.capture(attacker,victim,limb):null;
        return sever(victim,limb,attacker,slice);
    }
    public static boolean sever(LivingEntity victim,Limb limb,LivingEntity attacker,WeaponSlice slice) {
        if(slice!=null && Bones.nativeSkeleton(victim))return slice(victim,limb,attacker,slice);
        if(SeverConfig.WEAPON_CUTS.get())return false;
        if(limb==Limb.TORSO)return false;
        if(victim.level().isClientSide || !Bones.supported(victim) || (Wounds.mask(victim)&limb.bit())!=0) return false;
        if(slice!=null)WeaponSlice.put(victim,limb,slice);
        var bodyCut=BodySupport.cut(victim,limb,1,false);
        var limbCut=BodySupport.cut(victim,limb,1,true);
        Vec3 pos=bodyCut.center(), out=bodyCut.normal();
        SeveredLimb drop=new SeveredLimb(BloodySever.LIMB.get(),victim.level());
        drop.initialize(victim,limb,limbCut.center(),limbCut.normal().scale(-1));
        if(Bones.nativeSkeleton(victim))RigidBody.configure(drop,Bones.patch(victim).getArmature());
        Wounds.add(victim,limb);victim.refreshDimensions();
        bodyCut=BodySupport.cut(victim,limb,1,false);pos=bodyCut.center();out=bodyCut.normal();
        Vec3 force=attacker==null?out:pos.subtract(attacker.position()).normalize();
        drop.setDeltaMovement(force.scale(.22).add(0,.25,0));
        victim.level().addFreshEntity(drop);
        if(limb==Limb.RIGHT_ARM || limb==Limb.LEFT_ARM) {
            var slot=limb==Limb.RIGHT_ARM?EquipmentSlot.MAINHAND:EquipmentSlot.OFFHAND;
            var held=victim.getItemBySlot(slot);
            if(!held.isEmpty()){victim.spawnAtLocation(held.copy());victim.setItemSlot(slot,net.minecraft.world.item.ItemStack.EMPTY);}
        }
        Blood.spray((ServerLevel)victim.level(),victim,pos,out,9,.55);
        Blood.spray((ServerLevel)victim.level(),victim,limbCut.center(),limbCut.normal(),6,.4);
        CutFeedback.success((ServerLevel)victim.level(),pos,attacker,victim);
        Network.sync(victim);
        return true;
    }
    private static boolean slice(LivingEntity victim,Limb limb,LivingEntity attacker,WeaponSlice slice){
        if(victim.level().isClientSide)return false;
        var result=CutVolumes.prepare(victim,limb,slice);if(result==null)return false;
        slice=result.operation().planes().get(limb);
        var previous=Wounds.data(victim).getCompound("Slices").copy();int previousMissing=Wounds.mask(victim);
        // Initialize before changing body support; every fragment keeps the exact previous material.
        var drop=new SeveredLimb(BloodySever.LIMB.get(),victim.level());
        drop.initializeFragment(victim,limb,slice,result.operation(),previous,previousMissing,result.center());
        drop.fragmentSize(result.size());
        RigidBody.configure(drop,Bones.patch(victim).getArmature());
        var remainders=new java.util.ArrayList<SeveredLimb>();
        for(var region:Limb.values())if((result.operation().detachedRemainders()&region.bit())!=0){
            var plane=result.operation().planes().get(region);var detached=new SeveredLimb(BloodySever.LIMB.get(),victim.level());
            detached.initializeFragment(victim,region,plane,new CutHistory.Operation(java.util.Map.of(region,plane)),previous,previousMissing,CutVolumes.remainderCenter(victim,region,plane));
            detached.fragmentPositive=false;detached.normal=detached.normal.scale(-1);remainders.add(detached);
            detached.fragmentSize((region==Limb.HEAD?.5:.75)*(victim.isBaby()?.5:1));
            RigidBody.configure(detached,Bones.patch(victim).getArmature());
        }
        CutHistory.append(victim,result.operation());
        var data=Wounds.data(victim);data.getCompound("Slices").putDouble("BodyDrop",result.bodyDrop());
        for(var entry:result.operation().planes().entrySet()){
            var region=entry.getKey();data.putInt("Missing",Wounds.mask(victim)|region.bit());data.putLong(region.name(),victim.level().getGameTime()+SeverConfig.BLEED_TICKS.get());
            if(region==Limb.LEFT_ARM || region==Limb.RIGHT_ARM){
                Vec3 hand=Bones.world(Bones.patch(victim),region==Limb.LEFT_ARM?"Tool_L":"Tool_R",1);var frame=entry.getValue().worldFrame(victim,region,1,false);
                if(hand.subtract(frame.center()).dot(frame.normal())>0 || (result.operation().detachedRemainders()&region.bit())!=0){var slot=region==Limb.LEFT_ARM?EquipmentSlot.OFFHAND:EquipmentSlot.MAINHAND;var held=victim.getItemBySlot(slot);if(!held.isEmpty()){victim.spawnAtLocation(held.copy());victim.setItemSlot(slot,net.minecraft.world.item.ItemStack.EMPTY);}}
            }
        }
        for(var opening:CutVolumes.openings(victim))Blood.spray((ServerLevel)victim.level(),victim,opening.center(),opening.normal(),9,.55);
        victim.refreshDimensions();
        Vec3 force=attacker==null?drop.normal.scale(-1):result.center().subtract(attacker.position()).normalize();
        drop.setDeltaMovement(force.scale(.22).add(0,.25,0));victim.level().addFreshEntity(drop);
        Blood.spray((ServerLevel)victim.level(),victim,drop.position().add(0,drop.pivotHeight,0).add(drop.cutOffset),drop.normal,6,.4);
        for(var detached:remainders){detached.setDeltaMovement(force.scale(.15).add(0,.12,0));victim.level().addFreshEntity(detached);}
        CutFeedback.success((ServerLevel)victim.level(),result.center(),attacker,victim);
        Network.sync(victim);return true;
    }
    @SubscribeEvent
    public static void tick(LivingEvent.LivingTickEvent e) {
        LivingEntity v=e.getEntity();
        BloodStains.tick(v);
        if(v.level().isClientSide || !v.isAlive() || Wounds.mask(v)==0 || !Bones.supported(v)) return;
        long now=v.level().getGameTime(); int active=0;
        for(Limb l:Limb.values()) if((Wounds.mask(v)&l.bit())!=0 && Wounds.until(v,l)>now) {
            active++;
            if(v.tickCount%4==0 && CutHistory.count(v,l)==0) {
                var frame=BodySupport.cut(v,l,1,false);
                Blood.spray((ServerLevel)v.level(),v,frame.center(),frame.normal(),1,.22+(Math.sin(v.tickCount*.5)+1)*.08);
            }
        }
        if(v.tickCount%4==0 && Bones.nativeSkeleton(v) && !CutHistory.get(v).isEmpty())for(var opening:CutVolumes.openings(v))if(Wounds.until(v,opening.region())>now)Blood.spray((ServerLevel)v.level(),v,opening.center(),opening.normal(),1,.3);
        if((Wounds.mask(v)&(Limb.LEFT_LEG.bit()|Limb.RIGHT_LEG.bit()))!=0)
            v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,30,2,false,false));
        if(active>0 && v.tickCount%SeverConfig.INTERVAL.get()==0 && SeverConfig.DAMAGE.get()>0) {
            BLEEDING.set(true);
            try {
                var key=net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DAMAGE_TYPE,new net.minecraft.resources.ResourceLocation(BloodySever.ID,"bleeding"));
                v.hurt(new net.minecraft.world.damagesource.DamageSource(v.level().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE).getHolderOrThrow(key)),(float)(active*SeverConfig.DAMAGE.get()));
            }
            finally { BLEEDING.set(false); }
        }
    }
    @SubscribeEvent public static void track(PlayerEvent.StartTracking e) {
        if(e.getTarget() instanceof LivingEntity v && e.getEntity() instanceof ServerPlayer p){Network.syncTo(v,p);Network.effect(p,new EffectPackets.Stains(v.getId(),v.getUUID(),BloodStains.data(v).copy()));}
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e) { if(e.getEntity() instanceof ServerPlayer p){Network.syncTo(p,p);BloodEffects.sync(p);BloodStains.sync(p);} }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent e) { Wounds.clear(e.getEntity()); Network.sync(e.getEntity()); }
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent e) { Network.sync(e.getEntity());if(e.getEntity() instanceof ServerPlayer p)BloodEffects.sync(p); }
    @SubscribeEvent public static void playerTick(net.minecraftforge.event.TickEvent.PlayerTickEvent event){if(event.phase==net.minecraftforge.event.TickEvent.Phase.END && event.player instanceof ServerPlayer p && p.tickCount%100==0)BloodEffects.sync(p);}
    @SubscribeEvent public static void levelTick(net.minecraftforge.event.TickEvent.LevelTickEvent event){if(event.phase==net.minecraftforge.event.TickEvent.Phase.END && event.level instanceof ServerLevel level)BloodEffects.tick(level);}
    @SubscribeEvent public static void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("bloodysever").requires(s->s.hasPermission(2))
            .then(Commands.literal("players").executes(c->{
                c.getSource().sendSuccess(()->Component.literal("Player dismemberment: "+SeverConfig.PLAYERS.get()),false);return SeverConfig.PLAYERS.get()?1:0;
            }).then(Commands.argument("enabled",com.mojang.brigadier.arguments.BoolArgumentType.bool()).executes(c->{
                boolean enabled=com.mojang.brigadier.arguments.BoolArgumentType.getBool(c,"enabled");
                SeverConfig.PLAYERS.set(enabled);SeverConfig.SPEC.save();
                c.getSource().sendSuccess(()->Component.literal("Player dismemberment: "+enabled),true);return 1;
            })))
            .then(Commands.literal("status").then(Commands.argument("target",EntityArgument.entity()).executes(c->{
                Entity ent=EntityArgument.getEntity(c,"target");
                if(ent instanceof LivingEntity v){
                    c.getSource().sendSuccess(()->Component.literal("players="+SeverConfig.PLAYERS.get()+", chance="+SeverConfig.CHANCE.get()+", skeleton="+Bones.supported(v)+", missing="+Wounds.mask(v)),false);
                    return Wounds.mask(v);
                }return 0;
            })))
            .then(Commands.literal("heal").then(Commands.argument("targets",EntityArgument.entities()).executes(c->{int n=0;for(Entity ent:EntityArgument.getEntities(c,"targets"))if(ent instanceof LivingEntity v){Wounds.clear(v);Network.sync(v);n++;}return n;})))
            .then(Commands.literal("cut").then(Commands.argument("target",EntityArgument.entity()).then(Commands.argument("limb",StringArgumentType.word()).suggests((c,b)->{for(Limb l:Limb.values())b.suggest(l.name().toLowerCase(java.util.Locale.ROOT));return b.buildFuture();}).executes(c->{
                Entity ent=EntityArgument.getEntity(c,"target");
                Limb l;try{l=Limb.valueOf(StringArgumentType.getString(c,"limb").toUpperCase(java.util.Locale.ROOT));}catch(IllegalArgumentException ex){c.getSource().sendFailure(Component.literal("Unknown limb"));return 0;}
                boolean ok=ent instanceof LivingEntity v && sever(v,l,null);
                if(!ok)c.getSource().sendFailure(Component.literal("Unsupported skeleton or limb already missing"));return ok?1:0;
            })))));
    }
}
