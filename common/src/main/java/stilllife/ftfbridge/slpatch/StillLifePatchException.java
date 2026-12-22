package stilllife.ftfbridge.slpatch;

/** The Still Life jar is not the version the patch was written for. */
public final class StillLifePatchException extends RuntimeException {
   StillLifePatchException(String message) {
      super(message);
   }

   static void check(boolean ok, String what) {
      if (!ok) {
         throw new StillLifePatchException(what);
      }
   }
}
