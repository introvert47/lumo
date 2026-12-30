import com.hamza.lumo.update.Version;

public class VersionTest {
    public static void main(String[] args) {
        check(Version.isNewer("0.7.0", "0.6.1"));
        check(Version.isNewer("v0.10.0", "0.9.9"));
        check(Version.isNewer("1.0", "0.9.9"));
        check(!Version.isNewer("0.6.1", "0.6.1"));
        check(!Version.isNewer("v0.6", "0.6.0"));
        check(!Version.isNewer("0.5.1", "0.6.1"));
        check(!Version.isNewer("junk", "0.6.1"));
        System.out.println("all 7 checks passed");
    }

    private static void check(boolean ok) {
        if (!ok) throw new AssertionError();
    }
}
