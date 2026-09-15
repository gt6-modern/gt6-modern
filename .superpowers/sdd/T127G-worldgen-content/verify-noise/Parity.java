public class Parity {
  public static void main(String[] a) {
    legacy.NoiseGenerator ln = new legacy.NoiseGenerator(987654321L);
    modern.StoneLayerNoise mn = new modern.StoneLayerNoise(987654321L);
    java.util.Random r = new java.util.Random(20260823L);
    long mism = 0; int n = 200000;
    for (int i = 0; i < n; i++) {
      float x = (r.nextInt(6001) - 3000) + r.nextFloat();
      float y = (r.nextInt(501) - 250) + r.nextFloat();
      float z = (r.nextInt(6001) - 3000) + r.nextFloat();
      float l = ln.get(x, y, z);
      float m = mn.get(x, y, z);
      if (Float.floatToIntBits(l) != Float.floatToIntBits(m)) {
        mism++;
        if (mism < 6) System.out.println("MISMATCH " + x + "," + y + "," + z + " legacy=" + l + " modern=" + m);
      }
    }
    System.out.println("points=" + n + " mismatches=" + mism);
    // also index() path with optionCount 8
    long imism = 0;
    for (int i = 0; i < n; i++) {
      int x = r.nextInt(6001) - 3000, y = r.nextInt(501) - 250, z = r.nextInt(6001) - 3000;
      if (ln.get(x, y, z, 8) != mn.index(x, y, z, 8)) imism++;
    }
    System.out.println("index mismatches=" + imism);
    // dimension-offset constructor
    legacy.NoiseGenerator ln2 = new legacy.NoiseGenerator(new net.minecraft.world.World());
    // stub seed 42, dim 0
    modern.StoneLayerNoise mn2 = new modern.StoneLayerNoise(42L, 0);
    System.out.println("ctor-offset spot: " + (Float.floatToIntBits(ln2.get(11.3f,-22.7f,303.1f)) == Float.floatToIntBits(mn2.get(11.3f,-22.7f,303.1f))));
  }
}

