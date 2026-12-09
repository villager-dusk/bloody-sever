package dev.bloodysever.client;

import java.lang.reflect.Field;
import java.util.*;
import java.util.function.Supplier;
import dev.bloodysever.*;
import yesman.epicfight.api.client.model.*;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.OpenMatrix4f;

/** Some EF armor meshes store both legs in a single "noGroups" part. */
public final class ArmorMeshParts {
    private static final Field WEIGHTS=field(AnimatedMesh.class,"weights"),TRACER=field(ModelPart.class,"vanillaModelPart");
    private static final Field POSITIONS=field(Mesh.class,"positions"),UVS=field(Mesh.class,"uvs"),NORMALS=field(Mesh.class,"normals");
    private static final Map<AnimatedMesh,Map<List<Limb>,AnimatedMesh>> CACHE=new IdentityHashMap<>();
    private static final Map<Armature,List<Limb>> JOINTS=new WeakHashMap<>();
    private static final Map<AnimatedMesh,Map<Limb,List<ModelPart<?>>>> PARTS=new IdentityHashMap<>();
    private static Field field(Class<?> owner,String name){try{var f=owner.getDeclaredField(name);f.setAccessible(true);return f;}catch(ReflectiveOperationException ex){throw new IllegalStateException(ex);}}
    public static void clear(){CACHE.clear();JOINTS.clear();PARTS.clear();}
    public static List<ModelPart<?>> parts(AnimatedMesh mesh,Limb limb){
        var assigned=PARTS.get(mesh);if(assigned!=null)return assigned.getOrDefault(limb,List.of());
        List<ModelPart<?>> result=new ArrayList<>();for(String name:limb.parts){var part=mesh.getPart(name);if(part!=null)result.add(part);}return result;
    }
    public static AnimatedMesh get(AnimatedMesh original,Armature armature){
        if(original==null)return null;
        List<Limb> joints=JOINTS.computeIfAbsent(armature,a->{List<Limb> result=new ArrayList<>();for(int i=0;i<a.getJointNumber();i++)result.add(Limb.forJoint(a,a.searchJointById(i)));return result;});
        return CACHE.computeIfAbsent(original,k->new HashMap<>()).computeIfAbsent(joints,k->split(original,joints));
    }
    private record Part(String partName,net.minecraft.client.model.geom.ModelPart tracer,Limb limb){}
    private record Group(Limb limb,net.minecraft.client.model.geom.ModelPart tracer){}
    @SuppressWarnings("unchecked")
    private static AnimatedMesh split(AnimatedMesh original,List<Limb> joints){
        try{
            float[] weights=(float[])WEIGHTS.get(original);
            Map<Part,List<VertexIndicator.AnimatedVertexIndicator>> builders=new LinkedHashMap<>();
            Map<Group,Part> definitions=new HashMap<>();Set<String> names=new HashSet<>();
            for(var part:original.getAllParts()){
                Limb named=null;
                for(Limb limb:Limb.values())for(String name:limb.parts)if(original.getPart(name)==part)named=limb;
                var tracer=(net.minecraft.client.model.geom.ModelPart)TRACER.get(part);
                var vertices=part.getVertices();
                for(int i=0;i+2<vertices.size();i+=3){
                    Limb assigned=named;
                    if(assigned==null){
                        double[] score=new double[6];
                        for(int v=0;v<3;v++){
                            var vertex=vertices.get(i+v);
                            for(int w=0;w<vertex.joint.size();w++){
                                int joint=vertex.joint.get(w),weight=vertex.weight.get(w);
                                Limb limb=joint>=0 && joint<joints.size()?joints.get(joint):null;
                                if(weight>=0 && weight<weights.length)score[limb==null?5:limb.ordinal()]+=weights[weight];
                            }
                        }
                        int best=5;for(int l=0;l<5;l++)if(score[l]>score[best])best=l;
                        if(best<5)assigned=Limb.values()[best];
                    }
                    var group=new Group(assigned,tracer);
                    var definition=definitions.get(group);
                    if(definition==null){String base=assigned==null?"torso":assigned.parts.get(0);String name=names.add(base)?base:base+"$"+definitions.size();definition=new Part(name,tracer,assigned);definitions.put(group,definition);}
                    builders.computeIfAbsent(definition,k->new ArrayList<>()).addAll(vertices.subList(i,i+3));
                }
            }
            Map<String,float[]> arrays=Map.of("positions",(float[])POSITIONS.get(original),"uvs",(float[])UVS.get(original),"normals",(float[])NORMALS.get(original),"weights",weights);
            Map<String,ModelPart<VertexIndicator.AnimatedVertexIndicator>> modelParts=new LinkedHashMap<>();
            builders.forEach((definition,vertices)->modelParts.put(definition.partName(),new ModelPart<>(vertices,definition.tracer())));
            var result=new AnimatedMesh(arrays,null,original.getRenderProperty(),modelParts);
            Map<Limb,List<ModelPart<?>>> parts=new EnumMap<>(Limb.class);
            for(var definition:definitions.values())if(definition.limb()!=null)parts.computeIfAbsent(definition.limb(),k->new ArrayList<>()).add(result.getPart(definition.partName()));
            PARTS.put(result,parts);return result;
        }catch(IllegalAccessException ex){throw new IllegalStateException("Cannot split armor mesh",ex);}
    }
}

