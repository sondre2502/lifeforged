package stilllife.ftfbridge;

/**
 * Bedrock with regional character: which rock shows where the ground is bare (cliffs, peaks above the rock line, the
 * risers of steep slopes). Pure Java (rocks are small ints; GroundCover maps them to blocks).
 *
 * <p>Real rock faces at this scale are either layered (beds long along the face and thin across it, gently dipping and
 * undulating, uneven, pinching out, low contrast between neighbouring beds, an occasional marker bed) or massive (one rock
 * with fine grain and joints). Neither has isolated blobs of another colour. So:
 * <ul>
 *   <li><b>Suites</b> ({@link Suite}): per {@link Provinces rock province} a main rock, its fine-grain variant, the rock of
 *       ordinary beds and a marker rock, chosen by measured colour distance (CIE Lab of the average texture colour): the
 *       grain variant within ~8, ordinary beds within ~13, markers (thin, uncommon) up to ~20.</li>
 *   <li><b>Massive</b> (andesitic, granitic; and every suite with rock_strata=regional): the main rock, its grain variant
 *       mixed in at a grain of 1-3 blocks, vertical joints.</li>
 *   <li><b>Beds</b> (rock_strata=bedded; sedimentary suites clearly, grey and dark weakly in half their provinces): a
 *       gradient-noise field long along the bed plane (~170 blocks) and thin across it (5-10 blocks, swelling and
 *       thinning over the face), on a bed plane that is tilted and folded (offset), undulates a few blocks, and wanders
 *       laterally (domain warp). Where the field is high the bed rock shows (~10-15%): beds of uneven thickness that
 *       pinch out. Markers: a much thinner field (1-2 blocks), rare, only in long lenses. Granitic rock gets rare thin
 *       steep dykes instead.</li>
 *   <li><b>Province borders</b>: the provinces' suites interfinger as thick uneven tongues along the bed plane over the
 *       transition zone.</li>
 * </ul>
 * Gradient noise throughout, so nothing lines up with a lattice. Everything is a function of seed and position: the same
 * in every chunk and thread.
 */
final class Strata {
   static final int STONE = 0;
   static final int ANDESITE = 1;
   static final int TUFF = 2;
   static final int DEEPSLATE = 3;
   static final int DIORITE = 4;
   static final int CALCITE = 5;
   static final int GRANITE = 6;
   static final int DRIPSTONE = 7;
   static final int BASALT = 8;
   /** Nature's Spirit travertine (diorite without it). */
   static final int TRAVERTINE = 9;
   static final int COBBLE = 10;
   static final int MOSSY_COBBLE = 11;
   static final int COBBLED_DEEPSLATE = 12;
   // Nature's Spirit kaolins (clay rock of dry regions; only chosen when Nature's Spirit is installed)
   static final int K_LIGHT_GRAY = 13;
   static final int K_GRAY = 14;
   static final int K_PLAIN = 15;
   static final int K_ORANGE = 16;
   static final int K_BROWN = 17;
   static final int K_WHITE = 18;
   /** Nature's Spirit chert (DeepRock's stacks: rock_strata=deep and, from format 20, bedded; andesite without it). */
   static final int CHERT = 19;
   /** Nature's Spirit yellow kaolin (DeepRock's stacks; calcite without it). */
   static final int K_YELLOW = 20;
   /** Create's limestone (only chosen with Create installed; diorite without it). */
   static final int C_LIMESTONE = 21;
   // terracotta, the rock of painted country
   static final int T_PLAIN = 22;
   static final int T_ORANGE = 23;
   static final int T_RED = 24;
   static final int T_YELLOW = 25;
   static final int T_WHITE = 26;
   static final int T_BROWN = 27;
   static final int T_LIGHT_GRAY = 28;
   static final int COUNT = 29;

   // how a suite's rock is built
   /** Massive: one rock, fine grain and joints only. */
   static final int MASSIVE = 0;
   /** Weakly bedded: some provinces show soft beds (only with rock_strata=bedded). */
   static final int WEAK = 1;
   /** Sedimentary: clear but soft beds (only with rock_strata=bedded). */
   static final int BEDDED = 2;

   /**
    * A bedrock suite. Colour distances are CIE Lab delta E of the blocks' average texture colours:
    * <ul>
    *   <li>{@code main}: the rock itself;</li>
    *   <li>{@code second}: its fine-grain variant, mixed in at a grain of 1-3 blocks (delta E under 8: the same rock up
    *       close);</li>
    *   <li>{@code companion}: the rock of ordinary beds, long and thin (delta E 4-13: shades of one rock at a distance);</li>
    *   <li>{@code seam}: marker beds, 1-2 blocks thick and uncommon (delta E up to ~20).</li>
    * </ul>
    */
   enum Suite {
      /** Grey (L 52): stone; grain andesite (4); beds andesite (4); tuff markers (8). */
      GREY(STONE, ANDESITE, ANDESITE, TUFF, WEAK),
      /** Andesite (L 57): andesite; grain stone (4); beds stone (4); tuff markers (12). Massive. */
      ANDESITIC(ANDESITE, STONE, STONE, TUFF, MASSIVE),
      /** The darkest (L 46): tuff; grain stone (8); beds stone (8); deepslate markers (13). */
      DARK(TUFF, STONE, STONE, DEEPSLATE, WEAK),
      /** Pale limestone (L 76): diorite; grain calcite (13); beds calcite (13); andesite markers (20). Bedded. */
      LIMESTONE(DIORITE, CALCITE, CALCITE, ANDESITE, BEDDED),
      /** Bedded grey (L 57): andesite; grain stone (4); beds tuff (12); diorite markers (20). */
      DOLOMITE(ANDESITE, TUFF, STONE, DIORITE, BEDDED),
      /** Granitic (L 52): stone; grain andesite (4); granite only as rare thin dykes (22). Massive. */
      GRANITIC(STONE, ANDESITE, ANDESITE, GRANITE, MASSIVE),
      /** Buff clay rock (L 58): light grey kaolin; beds grey kaolin (12, darker, same hue); white kaolin markers (17). */
      KAOLIN_BUFF(K_LIGHT_GRAY, K_GRAY, K_LIGHT_GRAY, K_WHITE, BEDDED),
      /** Ochre clay rock (L 51): kaolin; grain and beds orange kaolin (7); brown kaolin markers (20). */
      KAOLIN_OCHRE(K_PLAIN, K_ORANGE, K_ORANGE, K_BROWN, BEDDED),
      // ---- DeepRock's stacks only (rock_strata=deep, and bedded from format 20; never in 6.0.0's bedded and regional),
      // except LIMESTONE_C
      /** Warm limestone (L 63, Nature's Spirit): travertine; beds light grey kaolin (7); white kaolin markers (12). */
      TRAVERTINE(Strata.TRAVERTINE, K_LIGHT_GRAY, Strata.TRAVERTINE, K_WHITE, BEDDED),
      /** Chert (L 57, Nature's Spirit): chert; grain orange kaolin (4); beds kaolin (7); yellow kaolin markers (14). */
      CHERT(Strata.CHERT, K_PLAIN, K_ORANGE, K_YELLOW, BEDDED),
      /** Slate-like dark rock (L 34): deepslate; grain smooth basalt (4). Massive (tuff beds read as zebra stripes). */
      SLATE(DEEPSLATE, TUFF, BASALT, STONE, MASSIVE),
      /** Flood basalt (L 31): smooth basalt; grain deepslate (4). Massive. */
      BASALT_FLOW(BASALT, TUFF, DEEPSLATE, TUFF, MASSIVE),
      /**
       * Limestone with Create (L 75): Create's limestone; grain diorite (7); beds calcite (15); andesite markers (20). Every
       * mode with Create installed (regional / bedded: worlds made with bridge 6.0 that saved create_limestone).
       */
      LIMESTONE_C(C_LIMESTONE, CALCITE, DIORITE, ANDESITE, BEDDED),
      /** Painted country: terracotta in continuous coloured bands (see {@link #painted}), not one main rock. */
      PAINTED(T_PLAIN, T_ORANGE, T_PLAIN, T_WHITE, MASSIVE);

      final int main;
      /** The rock of ordinary beds. */
      final int companion;
      /** The fine-grain variant. */
      final int second;
      /** Marker beds (thin, uncommon). */
      final int seam;
      final int style;

      Suite(int main, int companion, int second, int seam, int style) {
         this.main = main;
         this.companion = companion;
         this.second = second;
         this.seam = seam;
         this.style = style;
      }
   }

   /**
    * Where a province stands on the lightness ladder, 0 (darkest) to 4 (palest): the regional lithology field at its
    * centre, nudged a little by its own roll, so neighbours are usually the same or one step apart.
    */
   static int level(Provinces.Province p) {
      float l = p.lightness() + (p.roll() - 0.5F) * 0.12F;
      return l < 0.2F ? 0 : l < 0.4F ? 1 : l < 0.6F ? 2 : l < 0.8F ? 3 : 4;
   }

   /**
    * The suite of a province, from its step on the lightness ladder: DARK, GREY or GRANITIC, ANDESITIC, DOLOMITE,
    * LIMESTONE. In dry regions with Nature's Spirit, about half are clay rock (buff on the lighter steps, ochre on the
    * darker ones, so their brightness still fits their neighbours).
    */
   static Suite suite(Provinces.Province p, long seed, boolean dryKaolin) {
      int level = level(p);
      if (dryKaolin && CoverNoise.hash(seed, p.id(), 4, 739) < 0.5F) {
         return level >= 2 ? Suite.KAOLIN_BUFF : Suite.KAOLIN_OCHRE;
      }
      return switch (level) {
         case 0 -> Suite.DARK;
         case 1 -> CoverNoise.hash(seed, p.id(), 0, 731) < 0.3F ? Suite.GRANITIC : Suite.GREY;
         case 2 -> Suite.ANDESITIC;
         case 3 -> Suite.DOLOMITE;
         default -> Suite.LIMESTONE;
      };
   }

   /**
    * How bedded a province is with rock_strata=bedded: sedimentary suites 0.65-1 (clear but soft beds), weakly bedded
    * suites 0 for half of their provinces and 0.25-0.5 for the rest, massive suites 0.
    */
   static float bedded(Provinces.Province p, Suite s, long seed) {
      float h = CoverNoise.hash(seed, p.id(), 1, 733);
      return switch (s.style) {
         case BEDDED -> 0.65F + 0.35F * h;
         case WEAK -> h < 0.5F ? 0.0F : 0.25F + 0.5F * (h - 0.5F);
         default -> 0.0F;
      };
   }

   /**
    * Painted country's beds for one world, from the bottom up: which bed lies at each block of height, and each bed's
    * colour. Drawn from the seed, never repeating: thick beds of plain and orange terracotta, thinner red ones, and now and
    * then a thin pale, yellow or brown one.
    */
   record Bands(long seed, short[] bedAt, byte[] colour) {
      static Bands of(long seed) {
         Bands b = bands;
         if (b == null || b.seed != seed) {
            b = draw(seed);
            bands = b;
         }
         return b;
      }

      private static Bands draw(long seed) {
         java.util.SplittableRandom r = new java.util.SplittableRandom(seed ^ 0x7E44AC077AL);
         short[] at = new short[HEIGHT];
         byte[] colour = new byte[HEIGHT];
         int bed = 0;
         int base = T_PLAIN;
         for (int y = 0; y < HEIGHT; bed++) {
            int thick;
            double k = r.nextDouble();
            if (bed > 0 && !accent(colour[bed - 1]) && k < 0.34) {
               colour[bed] = (byte)(k < 0.13 ? T_WHITE : k < 0.22 ? T_YELLOW : k < 0.28 ? T_BROWN : T_LIGHT_GRAY);
               thick = 1 + r.nextInt(k < 0.13 ? 2 : 3);
            } else if (k > 0.86) {
               colour[bed] = T_RED;
               thick = 2 + r.nextInt(4);
            } else {
               base = base == T_PLAIN ? T_ORANGE : T_PLAIN;
               colour[bed] = (byte)base;
               thick = 3 + (int)(9.0 * r.nextDouble() * r.nextDouble()) + r.nextInt(3);
            }
            for (int i = 0; i < thick && y < HEIGHT; i++) {
               at[y++] = (short)bed;
            }
         }
         return new Bands(seed, at, colour);
      }

      private static boolean accent(int rock) {
         return rock == T_WHITE || rock == T_YELLOW || rock == T_BROWN || rock == T_LIGHT_GRAY;
      }
   }

   private static final int HEIGHT = 1600;
   private static volatile Bands bands;

   /** How far the beds of painted country sag or rise at a column (blocks): broad swells and shorter folds. */
   static float paintedOffset(long seed, int x, int z) {
      return 60.0F * (CoverNoise.noise3(seed, x / 520.0F, 0.5F, z / 520.0F, 867) - 0.5F)
         + 26.0F * (CoverNoise.noise3(seed, x / 150.0F, 0.5F, z / 150.0F, 869) - 0.5F);
   }

   /**
    * The terracotta at a block. Beds swell and thin along their length and have ragged edges; thin beds (pale, yellow,
    * brown) are lenses that pinch out, leaving the bed under them.
    */
   static int painted(Column c, float offset, int y) {
      long seed = c.seed;
      Bands b = Bands.of(seed);
      float v = y + offset + 14.0F * (CoverNoise.noise3(seed, c.x / 55.0F, y / 22.0F, c.z / 55.0F, 871) - 0.5F)
         + 3.0F * (CoverNoise.noise3(seed, c.x / 7.0F, y / 5.0F, c.z / 7.0F, 873) - 0.5F);
      int bed = b.bedAt[Math.max(0, Math.min(HEIGHT - 1, (int)Math.floor(v) + 400))];
      int rock = b.colour[bed];
      if (bed > 0 && Bands.accent(rock) && CoverNoise.noise3(seed, c.x / 80.0F, bed * 3.7F, c.z / 80.0F, 875) < 0.47F) {
         rock = b.colour[bed - 1];
      }
      return rock;
   }

   /** The weathered (broken / mossy) form of a rock, for wet joints and coarse scree. */
   static int broken(int rock, boolean mossy) {
      return switch (rock) {
         case STONE, ANDESITE -> mossy ? MOSSY_COBBLE : COBBLE;
         case DEEPSLATE, BASALT -> COBBLED_DEEPSLATE;
         default -> rock;
      };
   }

   /** What a column needs for its rocks at every height: computed once per column. */
   static final class Column {
      long seed;
      int x;
      int z;
      boolean set;
      float joint;
      int colHash;
      /** The column's unit stacks, tilt and caches (filled by DeepRock.setup). */
      final DeepRock.Col deep = new DeepRock.Col();

      boolean is(long seed, int x, int z) {
         return this.set && this.seed == seed && this.x == x && this.z == z;
      }

      void set(long seed, int x, int z) {
         this.seed = seed;
         this.x = x;
         this.z = z;
         // gradient noise in plan view, so joint streaks are not square prisms lined up with the axes
         this.joint = CoverNoise.noise3(seed, x / 2.6F, 0.37F, z / 2.6F, 711);
         this.colHash = (int)(CoverNoise.hash(seed, x, z, 713) * 0x7FFFFF);
         this.set = true;
      }
   }

   /** Subtle vertical joints: the close variant, or cobble and mossy cobble where it is wet. */
   static int joint(Column c, Suite s, int rock, int y, float wet, float joint) {
      long seed = c.seed;
      float along = value1(seed, c.colHash, y / 11.0F);
      float j = c.joint * 0.65F + along * 0.35F;
      if (j > 1.0F - joint * 0.2F) {
         boolean weather = wet > 0.0F && value1(seed, c.colHash ^ 0x5BD1E995, y / 5.0F) < wet * 0.6F;
         rock = weather ? broken(rock, wet > 0.5F) : rock == s.second ? s.main : s.second;
      }
      return rock;
   }

   /** One-dimensional value noise along t, for line key. */
   private static float value1(long seed, int key, float t) {
      int i = (int)Math.floor(t);
      float f = CoverNoise.smooth(t - i);
      float a = CoverNoise.hash(seed, key, i, 717);
      float b = CoverNoise.hash(seed, key, i + 1, 717);
      return a + (b - a) * f;
   }

   private Strata() {
   }
}
