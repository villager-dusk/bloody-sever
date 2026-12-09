package dev.bloodysever.client;

import java.util.*;
import dev.bloodysever.*;
import net.minecraft.world.entity.LivingEntity;
import yesman.epicfight.api.client.model.*;

public final class RenderContext {
    private record Selection(int missing,Limb only){}
    private static final ThreadLocal<Deque<Selection>> MASK=ThreadLocal.withInitial(ArrayDeque::new);
    private static final ThreadLocal<Deque<Map<ModelPart<?>,Boolean>>> SAVED=ThreadLocal.withInitial(ArrayDeque::new);
    public static void begin(LivingEntity e){MASK.get().push(new Selection(Wounds.mask(e),null));}
    public static void only(Limb limb){MASK.get().push(new Selection(0,limb));}
    public static boolean active(){return !MASK.get().isEmpty() && (MASK.get().peek().only()!=null || MASK.get().peek().missing()!=0);}
    public static void end(){if(!MASK.get().isEmpty())MASK.get().pop();}
    public static void before(AnimatedMesh mesh){
        Map<ModelPart<?>,Boolean> old=new IdentityHashMap<>();SAVED.get().push(old);
        if(MASK.get().isEmpty())return;
        var selection=MASK.get().peek();
        if(selection.only()!=null){
            Set<ModelPart<?>> show=Collections.newSetFromMap(new IdentityHashMap<>());
            show.addAll(ArmorMeshParts.parts(mesh,selection.only()));
            for(var part:mesh.getAllParts()){old.put(part,part.hidden);part.hidden=!show.contains(part);}
            return;
        }
        int mask=selection.missing();
        for(Limb l:Limb.values())if((mask&l.bit())!=0)for(var part:ArmorMeshParts.parts(mesh,l)){old.put(part,part.hidden);part.hidden=true;}
    }
    public static void after(){if(!SAVED.get().isEmpty())SAVED.get().pop().forEach((part,hidden)->part.hidden=hidden);}
}

