package dev.bloodysever;

import java.util.List;
import java.nio.FloatBuffer;
import yesman.epicfight.api.utils.math.OpenMatrix4f;

public final class MatrixIO {
    public static List<Float> values(OpenMatrix4f m){return List.of(m.m00,m.m01,m.m02,m.m03,m.m10,m.m11,m.m12,m.m13,m.m20,m.m21,m.m22,m.m23,m.m30,m.m31,m.m32,m.m33);}
    public static OpenMatrix4f read(float[] values){return OpenMatrix4f.load(null,FloatBuffer.wrap(values));}
}

