package cn.quit5700.divinestaff;

/** Stable order is also the overlap rotation order and save suffix. */
public enum YarnColor {
    RED("red", "redstone", 0xFFFF2020), ORANGE("orange", "copper_ingot", 0xFFFF8B25),
    WHITE("white", "iron_ingot", 0xFFF4F4F4), YELLOW("yellow", "gold_ingot", 0xFFFFDD22),
    GREEN("green", "emerald", 0xFF35C85A), BLUE("blue", "lapis_lazuli", 0xFF356DFF),
    CYAN("cyan", "diamond", 0xFF2DE2E8);
    public final String name, ingredient;
    public final int argb;
    private static final YarnColor[] ORDER=values();
    YarnColor(String name, String ingredient, int argb) { this.name=name; this.ingredient=ingredient; this.argb=argb; }
    public String itemId() { return name+"_yarn"; }
    public static YarnColor at(int index) {
        if(index<0 || index>=ORDER.length)throw new IllegalArgumentException("Invalid yarn color");
        return ORDER[index];
    }
}
