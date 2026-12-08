package com.cookbook.model;

// Represents the type of a recipe, e.g. BREAKFAST, LUNCH, DINNER, SNACK, DESSERT, BEVERAGE
public enum RecipeType {
    BREAKFAST("Breakfast"),
    LUNCH("Lunch"),
    DINNER("Dinner"),
    SNACK("Snack"),
    DESSERT("Dessert"),
    BEVERAGE("Beverage"),
    BRUNCH("Brunch"),
    LINNER("Linner"),
    LATENIGHTMUCHIES("Late Night Munchies");

    private final String text;

    RecipeType(String text) {
        this.text = text;
    }

    public String getText() {
        return text;
    }

    // "Late Night Munchies", "LATENIGHTMUCHIES" or "dinner" -> the matching type (any upper/lower case).
    // Unknown text (or none) -> null. New types added above work here automatically.
    public static RecipeType textToType(String text) {
        if (text == null) {
            return null;
        }
        String wanted = text.trim();
        for (RecipeType type : values()) {
            if (type.text.equalsIgnoreCase(wanted) || type.name().equalsIgnoreCase(wanted)) {
                return type;
            }
        }
        return null;
    }
}
