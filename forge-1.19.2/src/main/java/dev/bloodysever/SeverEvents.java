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
        if(e.isCanceled() || e.getAmount()<=0 || e.getEntity().level.isClientSide || BLEEDING.get()) return;
        // Projectiles, thorns and indirect damage must not be counted as weapon hits.
        if(!(e.getSource().getDirectEntity() instanceof Player attacker) || e.getSource().getEntity()!=attacker) return;
        LivingEntity victim=e.getEntity();
        if(!victim.isAlive() || victim==attacker || victim instanceof Player && !SeverConfig.PLAYERS.get()) return;
        if(SeverConfig.REQUIRE_WEAPON.get() && attacker.getItemInHand(Bones.attackingHand(attacker)).isEmpty()) return;
        if(!Bones.supported(victim) || victim.getRandom().nextDouble()>=SeverConfig.CHANCE.get()) return;
        var hit=Bones.selectHit(attacker,victim,Wounds.mask(victim));
        if(hit!=null && hit.limb()!=null) sever(victim,hit.limb(),attacker);
    }
    public static boolean sever(LivingEntity victim,Limb limb,LivingEntity attacker) {
        if(victim.level.isClientSide || !Bones.supported(victim) || (Wounds.mask(victim)&limb.bit())!=0) return false;
        var bodyCut=BodySupport.cut(victim,limb,1,false);
        var limbCut=BodySupport.cut(victim,limb,1,true);
        Vec3 pos=bodyCut.center(), out=bodyCut.normal();
        SeveredLimb drop=new SeveredLimb(BloodySever.LIMB.get(),victim.level);
        drop.initialize(victim,limb,limbCut.center(),limbCut.normal().scale(-1));
        Wounds.add(victim,limb);victim.refreshDimensions();
        bodyCut=BodySupport.cut(victim,limb,1,false);pos=bodyCut.center();out=bodyCut.normal();
        Vec3 force=attacker==null?out:pos.subtract(attacker.position()).normalize();
        drop.setDeltaMovement(force.scale(.22).add(0,.25,0));
        victim.level.addFreshEntity(drop);
        if(limb==Limb.RIGHT_ARM || limb==Limb.LEFT_ARM) {
            var slot=limb==Limb.RIGHT_ARM?EquipmentSlot.MAINHAND:EquipmentSlot.OFFHAND;
            var held=victim.getItemBySlot(slot);
            if(!held.isEmpty()){victim.spawnAtLocation(held.copy());victim.setItemSlot(slot,net.minecraft.world.item.ItemStack.EMPTY);}
        }
        Blood.spray((ServerLevel)victim.level,victim,pos,out,9,.55);
        Blood.spray((ServerLevel)victim.level,victim,limbCut.center(),limbCut.normal(),6,.4);
        Network.sync(victim);
        return true;
    }
    @SubscribeEvent
    public static void tick(LivingEvent.LivingTickEvent e) {
        LivingEntity v=e.getEntity();
        if(v.level.isClientSide || !v.isAlive() || Wounds.mask(v)==0 || !Bones.supported(v)) return;
        long now=v.level.getGameTime(); int active=0;
        for(Limb l:Limb.values()) if((Wounds.mask(v)&l.bit())!=0 && Wounds.until(v,l)>now) {
            active++;
            if(v.tickCount%4==0) {
                var frame=BodySupport.cut(v,l,1,false);
                Blood.spray((ServerLevel)v.level,v,frame.center(),frame.normal(),1,.22+(Math.sin(v.tickCount*.5)+1)*.08);
            }
        }
        if((Wounds.mask(v)&(Limb.LEFT_LEG.bit()|Limb.RIGHT_LEG.bit()))!=0)
            v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,30,2,false,false));
        if(active>0 && v.tickCount%SeverConfig.INTERVAL.get()==0 && SeverConfig.DAMAGE.get()>0) {
            BLEEDING.set(true);
            try {
                v.hurt(BleedingDamage.INSTANCE,(float)(active*SeverConfig.DAMAGE.get()));
            }
            finally { BLEEDING.set(false); }
        }
    }
    @SubscribeEvent public static void track(PlayerEvent.StartTracking e) {
        if(e.getTarget() instanceof LivingEntity v && e.getEntity() instanceof ServerPlayer p) Network.syncTo(v,p);
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e) { if(e.getEntity() instanceof ServerPlayer p) Network.syncTo(p,p); }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent e) { Wounds.clear(e.getEntity()); Network.sync(e.getEntity()); }
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent e) { Network.sync(e.getEntity()); }
    @SubscribeEvent public static void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("bloodysever").requires(s->s.hasPermission(2))
            .then(Commands.literal("players").executes(c->{
                c.getSource().sendSuccess(Component.literal("Player dismemberment: "+SeverConfig.PLAYERS.get()),false);return SeverConfig.PLAYERS.get()?1:0;
            }).then(Commands.argument("enabled",com.mojang.brigadier.arguments.BoolArgumentType.bool()).executes(c->{
                boolean enabled=com.mojang.brigadier.arguments.BoolArgumentType.getBool(c,"enabled");
                SeverConfig.PLAYERS.set(enabled);SeverConfig.SPEC.save();
                c.getSource().sendSuccess(Component.literal("Player dismemberment: "+enabled),true);return 1;
            })))
            .then(Commands.literal("status").then(Commands.argument("target",EntityArgument.entity()).executes(c->{
                Entity ent=EntityArgument.getEntity(c,"target");
                if(ent instanceof LivingEntity v){
                    c.getSource().sendSuccess(Component.literal("players="+SeverConfig.PLAYERS.get()+", chance="+SeverConfig.CHANCE.get()+", skeleton="+Bones.supported(v)+", missing="+Wounds.mask(v)),false);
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


