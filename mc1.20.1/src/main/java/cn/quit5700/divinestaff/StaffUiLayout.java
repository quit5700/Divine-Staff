package cn.quit5700.divinestaff;

/** Pure layout rules shared by the screen and boundary/slot regression tests. */
public record StaffUiLayout(int left, int top, int panelHeight) {
    public static final int PANEL_WIDTH = 190;
    public static final int MODES_PER_PAGE = 5;

    public static StaffUiLayout centered(int width, int height) {
        int panelHeight = Math.min(240, Math.max(224, height));
        return new StaffUiLayout((width - PANEL_WIDTH) / 2, (height - panelHeight) / 2, panelHeight);
    }

    public int inventoryX(int cell) { checkCell(cell); return left + 10 + cell % 9 * 19; }
    public int inventoryY(int cell) { checkCell(cell); return top + 85 + cell / 9 * 19; }
    public int inventorySlot(int cell) {
        checkCell(cell);
        return cell < 27 ? cell + 9 : cell - 27;
    }
    public static StaffUiLayout confirmation(int width, int height, int messageLines, int lineHeight) {
        int desiredHeight = 86 + Math.max(1, messageLines) * lineHeight;
        int panelHeight = Math.min(Math.max(110, desiredHeight), Math.max(110, height - 16));
        return new StaffUiLayout((width - PANEL_WIDTH) / 2, (height - panelHeight) / 2, panelHeight);
    }

    public int closeY() { return top + panelHeight - 33; }
    public static int pageCount(int count) { return (count + MODES_PER_PAGE - 1) / MODES_PER_PAGE; }
    public static int pageStart(int page, int count) {
        return CompatMath.clamp(page, 0, pageCount(count) - 1) * MODES_PER_PAGE;
    }
    private static void checkCell(int cell) {
        if (cell < 0 || cell >= 36) throw new IllegalArgumentException("inventory cell out of range");
    }
}
