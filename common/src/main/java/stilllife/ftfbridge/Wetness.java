package stilllife.ftfbridge;

import etcodehome.freeterraforged.world.worldgen.cell.Cell;
import etcodehome.freeterraforged.world.worldgen.cell.rivermap.RiverZone;

/**
 * Where wetlands go in worlds from format 21 (`wetlands`): one score per column, from what brings water there.
 *
 * <p>Worlds before it used separate rules: FTF's own wetland flag, and `humid_swamps`, which turned all humid land below a
 * fixed height into swamp. On FTF 1.0.0054 that made a third of a humid region one swamp, two thirds of it on slopes, while
 * the river floodplains FTF now carves stayed dry in any other climate.
 *
 * <p>The score is the strongest of three water sources, weakened by dry air:
 * <ul>
 * <li>river floodplains and deltas ({@code Cell.alluvialWetland}, 0..1), wet in any climate</li>
 * <li>the floor of a river valley ({@code Cell.riverMask}, 1 away from rivers), wet unless the air is dry</li>
 * <li>low ground between landforms ({@code Cell.terrainProminence}: height without FTF's continental uplift, so basins on
 *     raised land count as well), wet only in humid air</li>
 * </ul>
 * The column must also be nearly level ({@link #maxRelief}), which the caller checks last because it reads other columns.
 * Still Life has a wetland biome for almost every climate, so which one grows follows from temperature and humidity.
 */
final class Wetness {
   /** Reach of the level-ground check: the ground this many blocks away in four directions. */
   static final int RELIEF_REACH = 8;
   /** Height of a landform in blocks up to which its ground is fully low, and from which it is not low at all. */
   private static final double LOW = 6.0;
   private static final double NOT_LOW = 24.0;
   private static final double VALLEY = 0.85;
   private static final double LOWLAND = 0.62;

   /** River mask of river banks and of the islands FTF builds in a delta (0.22), which count as wet up to the shore. */
   private static final float RIVERSIDE = 0.3F;

   private Wetness() {
   }

   /** The score a column needs for a `wetlands` amount (1 = 0.5; more wetlands, a lower score); 0 = none. */
   static double threshold(double amount) {
      return amount > 0.0 ? 0.64 - 0.14 * Math.min(amount, 2.0) : Double.POSITIVE_INFINITY;
   }

   /** The column's strongest water source, 0..1; `unit` is one block on FTF's height scale (Levels.unit). */
   static double source(Cell cell, float unit) {
      return Math.max(cell.alluvialWetland, Math.max(VALLEY * valley(cell), LOWLAND * low(cell, unit)));
   }

   /**
    * How wet a column with this {@link #source} is, about 0..1.
    *
    * @param humidity the humidity the biome lookup uses, -1..1
    * @param noise    patch noise, about -1..1: ragged edges and dry islands
    */
   static double score(double source, double humidity, double noise) {
      return source * (0.45 + 0.55 * smooth(-0.2, 0.8, humidity)) + 0.08 * Math.max(-1.0, Math.min(1.0, noise));
   }

   /** 1 on low ground between landforms, 0 on hills; unknown counts as not low. */
   static double low(Cell cell, float unit) {
      return cell.terrainProminence >= 0.0F ? 1.0 - smooth(LOW, NOT_LOW, cell.terrainProminence / unit) : 0.0;
   }

   /** Beside a river channel, or an island of its delta. */
   static boolean riverside(Cell cell) {
      return cell.riverMask <= RIVERSIDE;
   }

   /** How much the column belongs to a river's floodplain or the islands of its delta, 0..1. */
   static float floodplain(Cell cell) {
      boolean delta = cell.riverZone == RiverZone.None && riverside(cell);
      return delta ? 1.0F : Math.max(0.0F, Math.min(1.0F, cell.alluvialWetland));
   }

   /** Floodplains, deltas, and river banks in low country: soft ground, however steep the bank itself is. */
   static boolean softBank(Cell cell, float unit) {
      return floodplain(cell) >= 0.3F
         || (cell.riverZone == RiverZone.Riverbed || cell.riverZone == RiverZone.Banks) && low(cell, unit) > 0.5;
   }

   /** 1 beside a river, 0 outside its valley. */
   private static double valley(Cell cell) {
      return 1.0 - smooth(0.35, 0.95, cell.riverMask);
   }

   /**
    * Blocks the ground may rise or fall within RELIEF_REACH: 3 for a `wetlands` amount of 1, more for more wetlands, and 2
    * more on floodplains, which have old channels and levees.
    */
   static double maxRelief(double amount, float alluvial) {
      return 1.5 + 1.5 * Math.min(amount, 2.0) + (alluvial > 0.5F ? 2.0 : 0.0);
   }

   private static double smooth(double from, double to, double v) {
      double t = Math.max(0.0, Math.min(1.0, (v - from) / (to - from)));
      return t * t * (3.0 - 2.0 * t);
   }
}
