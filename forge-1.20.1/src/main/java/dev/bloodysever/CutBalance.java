package dev.bloodysever;
import java.util.*;
import net.minecraft.world.phys.Vec3;
/** Choose the smaller connected material side instead of trusting an animated distal joint. */
public final class CutBalance {
    public record Partition(CutHistory.Operation operation,PlanarCut.Plane plane,List<CutMesh.Face> kept,List<CutMesh.Face> removed){}
    public static Partition choose(List<CutMesh.Face> input,yesman.epicfight.api.model.Armature arm,yesman.epicfight.api.utils.math.OpenMatrix4f[] poses,Limb primary,WeaponSlice cut,boolean multi,java.util.function.Predicate<Limb> allowed){
        var a=partition(input,arm,poses,primary,cut,multi,allowed);var b=partition(input,arm,poses,primary,flip(cut),multi,allowed);
        if(!balanced(a,input,arm,poses))a=null;if(!balanced(b,input,arm,poses))b=null;
        var best=a==null?b:b==null?a:volume(b.kept)>volume(a.kept)+1E-6?b:a;
        return best;
    }
    private static boolean balanced(Partition split,List<CutMesh.Face> input,yesman.epicfight.api.model.Armature arm,yesman.epicfight.api.utils.math.OpenMatrix4f[] poses){if(split==null)return false;double retained=volume(split.kept);if(volume(split.removed)>retained+1E-6)return false;
        if(split.operation.detachedRemainders()!=0){var negative=CutMesh.clip(input,CutMesh.planes(split.operation,arm,poses),false,true);for(var region:Limb.values())if((split.operation.detachedRemainders()&region.bit())!=0 && volume(negative.stream().filter(f->f.region()==region).toList())>retained+1E-6)return false;}return true;}
    private static Partition partition(List<CutMesh.Face> input,yesman.epicfight.api.model.Armature arm,yesman.epicfight.api.utils.math.OpenMatrix4f[] poses,Limb primary,WeaponSlice cut,boolean multi,java.util.function.Predicate<Limb> allowed){
        var plane=CutHistory.plane(cut,arm,poses);if(plane==null)return null;Map<Limb,double[]> spans=new EnumMap<>(Limb.class);
        for(var f:input)for(var v:List.of(f.triangle().a(),f.triangle().b(),f.triangle().c())){var range=spans.computeIfAbsent(f.region(),l->new double[]{1E9,-1E9});double d=plane.distance(v.point());range[0]=Math.min(range[0],d);range[1]=Math.max(range[1],d);}
        var range=spans.get(primary);if(range==null || range[0]>-.008 || range[1]<.008)return null;
        Map<Limb,WeaponSlice> cuts=new EnumMap<>(Limb.class);
        for(var region:spans.keySet())if((multi || region==primary) && allowed.test(region) && spans.get(region)[1]>.008){String driver=region==primary?cut.driver():region.root;var j=arm.searchJointByName(driver);if(j==null)continue;var inverse=yesman.epicfight.api.utils.math.OpenMatrix4f.invert(poses[j.getId()],null);cuts.put(region,new WeaponSlice(driver,yesman.epicfight.api.utils.math.OpenMatrix4f.transform(inverse,plane.point()),WeaponSlice.direction(inverse,plane.normal()),cut.supportDrop()));}
        if(!cuts.containsKey(primary))return null;cuts.put(primary,cut);var operation=new CutHistory.Operation(cuts);var planes=CutMesh.planes(operation,arm,poses);var kept=CutMesh.clip(input,planes,false,true);var removed=CutMesh.clip(input,planes,true,true);int orphan=0;
        if(multi && cuts.containsKey(Limb.TORSO))for(var region:cuts.keySet())if(region!=Limb.TORSO){Vec3 anchor=switch(region){case HEAD->new Vec3(0,1.5,0);case LEFT_ARM->new Vec3(-.25,1.375,0);case RIGHT_ARM->new Vec3(.25,1.375,0);case LEFT_LEG->new Vec3(-.125,.75,0);case RIGHT_LEG->new Vec3(.125,.75,0);default->Vec3.ZERO;};var j=arm.searchJointByName(region.root);anchor=yesman.epicfight.api.utils.math.OpenMatrix4f.transform(yesman.epicfight.api.utils.math.OpenMatrix4f.mul(poses[j.getId()],j.getToOrigin(),null),anchor);if(plane.distance(anchor)>.008 && kept.stream().anyMatch(f->f.region()==region))orphan|=region.bit();}
        int detached=orphan;kept.removeIf(f->(f.region().bit()&detached)!=0);if(kept.isEmpty() || removed.isEmpty())return null;return new Partition(new CutHistory.Operation(cuts,orphan),plane,kept,removed);
    }
    public static double volume(List<CutMesh.Face> faces){
        Map<Limb,Double> sums=new EnumMap<>(Limb.class);
        for(var f:faces){var t=f.triangle();sums.merge(f.region(),t.a().point().dot(t.b().point().cross(t.c().point()))/6,Double::sum);}
        return sums.values().stream().mapToDouble(Math::abs).sum();
    }
    public static boolean reverse(List<CutMesh.Face> input,Map<Limb,PlanarCut.Plane> planes){
        double removed=volume(CutMesh.clip(input,planes,true,true)),kept=volume(CutMesh.clip(input,planes,false,true));
        return removed>kept+1E-6;
    }
    public static WeaponSlice flip(WeaponSlice s){return new WeaponSlice(s.driver(),s.point(),s.normal().scale(-1),0);}
}
