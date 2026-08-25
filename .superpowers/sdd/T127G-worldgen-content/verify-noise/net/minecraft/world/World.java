package net.minecraft.world;
public class World {
  public net.minecraft.world.provider.WorldProvider provider = new net.minecraft.world.provider.WorldProvider();
  public long seed = 42L;
  public long getSeed() { return seed; }
}
