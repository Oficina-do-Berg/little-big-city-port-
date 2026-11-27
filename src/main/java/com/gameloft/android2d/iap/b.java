package com.gameloft.android2d.iap;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class b {
    private record PackDef(String type, int index, long amount, long baseAmount, String name, String contentId) {
    }

    private static final Map<String, List<PackDef>> CATALOG = new HashMap<>();

    private static volatile int currentState = 10; // 10 = READY
    private static volatile int lastPurchasedIndex = 0;
    private static volatile String lastPurchasedType = "Cash";
    private static volatile long lastPurchasedAmount = 0L;

    static {
        CATALOG.put("cash", List.of(
                new PackDef("Cash", 0, 15L, 15L, "Little Stash of Cash", "lbc_cash_0"),
                new PackDef("Cash", 1, 40L, 40L, "Bigger Stash of Cash", "lbc_cash_1"),
                new PackDef("Cash", 2, 110L, 110L, "Big Pile of Cash", "lbc_cash_2"),
                new PackDef("Cash", 3, 250L, 250L, "Bigger Pile of Cash", "lbc_cash_3"),
                new PackDef("Cash", 4, 650L, 650L, "Small Fortune", "lbc_cash_4"),
                new PackDef("Cash", 5, 1600L, 1400L, "The Motherlode", "lbc_cash_5")
        ));
        CATALOG.put("coin", List.of(
                new PackDef("Coin", 0, 5000L, 5000L, "Coin Pouch", "lbc_coin_0"),
                new PackDef("Coin", 1, 15000L, 15000L, "Coin Bag", "lbc_coin_1"),
                new PackDef("Coin", 2, 40000L, 40000L, "Coin Sack", "lbc_coin_2"),
                new PackDef("Coin", 3, 100000L, 100000L, "Coin Chest", "lbc_coin_3"),
                new PackDef("Coin", 4, 250000L, 250000L, "Coin Vault", "lbc_coin_4"),
                new PackDef("Coin", 5, 650000L, 650000L, "City Treasury", "lbc_coin_5")
        ));
        CATALOG.put("coins", CATALOG.get("coin"));
        CATALOG.put("goods1", List.of(new PackDef("goods1", 0, 1500L, 1400L, "Goods 1", "lbc_goods1")));
        CATALOG.put("goods2", List.of(new PackDef("goods2", 0, 3000L, 1400L, "Goods 2", "lbc_goods2")));
        CATALOG.put("nec1", List.of(new PackDef("nec1", 0, 1500L, 1400L, "NEC 1", "lbc_nec1")));
        CATALOG.put("nec2", List.of(new PackDef("nec2", 0, 3000L, 1400L, "NEC 2", "lbc_nec2")));
        CATALOG.put("nec3", List.of(new PackDef("nec3", 0, 4500L, 1400L, "NEC 3", "lbc_nec3")));
        CATALOG.put("nec4", List.of(new PackDef("nec4", 0, 6000L, 1400L, "NEC 4", "lbc_nec4")));
        CATALOG.put("nec5", List.of(new PackDef("nec5", 0, 6500L, 1400L, "NEC 5", "lbc_nec5")));
        CATALOG.put("nec6", List.of(new PackDef("nec6", 0, 7000L, 1400L, "NEC 6", "lbc_nec6")));
        CATALOG.put("crop_recovery", List.of(new PackDef("crop_recovery", 0, 1L, 1L, "Crop Recovery", "lbc_crop_rec")));
        CATALOG.put("crop_protection", List.of(new PackDef("crop_protection", 0, 1L, 1L, "Watering Can", "lbc_crop_prot")));
        CATALOG.put("energy", List.of(new PackDef("energy", 0, 1L, 1L, "Energy Refill", "lbc_energy")));
    }

    private b() {
    }

    private static List<PackDef> getPacks(String type) {
        if (type == null) {
            return List.of();
        }
        return CATALOG.getOrDefault(type.toLowerCase(Locale.ROOT), List.of(
                new PackDef(type, 0, 1L, 1L, type, "lbc_" + type.toLowerCase(Locale.ROOT))
        ));
    }

    private static PackDef getPack(int index, String type) {
        List<PackDef> list = getPacks(type);
        if (list.isEmpty()) {
            return null;
        }
        int clamped = Math.max(0, Math.min(list.size() - 1, index));
        return list.get(clamped);
    }

    public static String G(int index, String type) {
        return "GRÁTIS";
    }

    public static int H(int index, String type) {
        return index;
    }

    public static long I(int index, String type) {
        PackDef p = getPack(index, type);
        return p != null ? p.baseAmount() : 0L;
    }

    public static String[] J(int index, String type) {
        return null;
    }

    public static String K(int index, String type) {
        return "";
    }

    public static float L(int index, String type) {
        return 0.0F;
    }

    public static int M(int index, String type) {
        return 0;
    }

    public static String N(int index, String type) {
        PackDef p = getPack(index, type);
        return p != null ? p.name() : "";
    }

    public static String O(int index, String type) {
        PackDef p = getPack(index, type);
        return p != null ? p.contentId() : "lbc_item_" + index;
    }

    public static String a(int index, String type, int textId) {
        return "";
    }

    public static synchronized void b(int index, String type, long extra) {
        lastPurchasedIndex = Math.max(0, index);
        lastPurchasedType = (type != null && !type.isEmpty()) ? type : "Cash";
        PackDef p = getPack(lastPurchasedIndex, lastPurchasedType);
        lastPurchasedAmount = (p != null) ? p.amount() : Math.max(1L, extra);
        // State 7 = PURCHASE SUCCEEDED in s.java -> immediately calls eS()/fV() to credit account and skips SMS/code prompt!
        currentState = 7;
    }

    public static int bD(String type) {
        return getPacks(type).size();
    }

    public static void ct(String userTag) {
    }

    public static boolean cv(String arg) {
        return true;
    }

    public static void cw(String lang) {
    }

    public static String cx(String url) {
        return url != null ? url : "0";
    }

    public static boolean eI(int arg) {
        return true;
    }

    public static boolean iS() {
        return false;
    }

    public static void iT() {
    }

    public static int iV() {
        return 0;
    }

    public static String ja() {
        return "BRL";
    }

    public static int jo() {
        return 0;
    }

    public static synchronized int lI() {
        return currentState;
    }

    public static synchronized void nQ() {
        currentState = 10;
    }

    public static int nR() {
        return lastPurchasedIndex;
    }

    public static int nS() {
        return lastPurchasedIndex;
    }

    public static long nT() {
        return lastPurchasedAmount;
    }

    public static String[] nU() {
        return null;
    }

    public static String nV() {
        return lastPurchasedType;
    }

    public static synchronized void nX() {
        currentState = 10;
    }

    public static boolean nY() {
        return false;
    }

    public static long ob() {
        return 0L;
    }

    public static String of() {
        return "BRL";
    }

    public static String og() {
        return "PC_OFFLINE";
    }

    public static float oh() {
        return 0.0F;
    }

    public static String oi() {
        return "PCTX" + System.currentTimeMillis();
    }

    public static void ol() {
    }

    public static synchronized void reset() {
        currentState = 10;
    }

    public static long w(int index, String type) {
        PackDef p = getPack(index, type);
        return p != null ? p.amount() : 0L;
    }

    public static String x(int index, String type) {
        return "";
    }

    public static String y(int index, String type) {
        return "PC_OFFLINE";
    }

    public static String z(int index, String type) {
        return "BRL";
    }
}
