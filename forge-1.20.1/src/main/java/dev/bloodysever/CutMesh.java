package dev.bloodysever;

import java.util.*;

/** Clip the already cut surface, including old caps, so repeat cuts never regenerate material. */
public final class CutMesh {
    public record Face(PlanarCut.Triangle triangle,Limb region,boolean cap){}
    public static List<Face> retain(List<Face> faces,CutHistory.Operation op,yesman.epicfight.api.model.Armature arm,yesman.epicfight.api.utils.math.OpenMatrix4f[] poses,boolean caps){
        var kept=clip(faces,planes(op,arm,poses),false,caps);if(op.detachedRemainders()!=0)kept.removeIf(f->(op.detachedRemainders()&f.region.bit())!=0);return kept;
    }
    public static List<Face> clip(List<Face> input,Map<Limb,PlanarCut.Plane> planes,boolean positive,boolean caps){
        List<Face> result=new ArrayList<>();Map<Limb,List<PlanarCut.Segment>> edges=new EnumMap<>(Limb.class);
        for(var face:input){
            var plane=planes.get(face.region);if(plane==null){if(!positive)result.add(face);continue;}
            var t=face.triangle;
            for(var piece:PlanarCut.triangles(PlanarCut.clip(t.a(),t.b(),t.c(),plane,positive)))result.add(new Face(piece,face.region,face.cap));
            if(caps){var edge=PlanarCut.intersection(t.a(),t.b(),t.c(),plane);if(edge!=null)edges.computeIfAbsent(face.region,k->new ArrayList<>()).add(edge);}
        }
        if(caps)edges.forEach((region,segments)->{for(var t:PlanarCut.caps(segments,planes.get(region).normal().scale(positive?-1:1)))result.add(new Face(t,region,true));});
        return result;
    }
    public static Map<Limb,PlanarCut.Plane> planes(CutHistory.Operation op,yesman.epicfight.api.model.Armature arm,yesman.epicfight.api.utils.math.OpenMatrix4f[] poses){
        Map<Limb,PlanarCut.Plane> result=new EnumMap<>(Limb.class);op.planes().forEach((l,p)->{var plane=CutHistory.plane(p,arm,poses);if(plane!=null)result.put(l,plane);});return result;
    }
}
