import com.hamza.lumo.theme.LumoColors;

/** Every style, contrast level and a set of user colours must build a readable scheme. */
public class ThemeTest {
    public static void main(String[] a) {
        String[] styles = {"tonal_spot", "vibrant", "expressive", "neutral", "monochrome",
                "rainbow", "fruit_salad", "fidelity", "content"};
        int[] own = {0, 0xFF000000, 0xFFFFFFFF, 0xFF808080, 0xFFFFEB3B, 0xFF102040};
        int n = 0;
        for (String s : styles)
            for (boolean dark : new boolean[]{false, true})
                for (double contrast : new double[]{0, 0.5, 1})
                    for (int bg : own)
                        for (int text : own) {
                            LumoColors c = new LumoColors(0xFF1B6EF3, dark, s, false,
                                    contrast, bg, bg, text);
                            if (LumoColors.contrastRatio(c.onSurface, c.surface) < 3) {
                                throw new AssertionError(s + " bg=" + bg + " text=" + text);
                            }
                            n++;
                        }
        System.out.println(n + " theme combinations readable");
    }
}
