package app.onday.ledger

enum class CategoryGroup {
    EXPENSE,
    INCOME,
}

data class Category(
    val key: String,
    val labelEn: String,
    val labelZh: String,
    val group: CategoryGroup,
    val sortOrder: Int,
    val custom: Boolean,
) {
    fun label(language: String): String = if (language.startsWith("zh")) labelZh else labelEn
}

object DefaultCategories {
    const val FOOD = "food"

    val all: List<Category> = listOf(
        Category(FOOD, "Food", "食物", CategoryGroup.EXPENSE, 0, false),
        Category("groceries", "Groceries", "超市", CategoryGroup.EXPENSE, 1, false),
        Category("transport", "Transport", "交通", CategoryGroup.EXPENSE, 2, false),
        Category("rent", "Rent", "房租", CategoryGroup.EXPENSE, 3, false),
        Category("phone", "Phone and internet", "话费网费", CategoryGroup.EXPENSE, 4, false),
        Category("school", "School", "学业", CategoryGroup.EXPENSE, 5, false),
        Category("daily", "Daily necessities", "日用", CategoryGroup.EXPENSE, 6, false),
        Category("social", "Social", "社交娱乐", CategoryGroup.EXPENSE, 7, false),
        Category("medical", "Medical", "医疗", CategoryGroup.EXPENSE, 8, false),
        Category("other", "Other", "其他", CategoryGroup.EXPENSE, 9, false),
        Category("allowance", "Allowance", "生活费", CategoryGroup.INCOME, 10, false),
        Category("wage", "Part-time work", "兼职", CategoryGroup.INCOME, 11, false),
        Category("other_income", "Other income", "其他收入", CategoryGroup.INCOME, 12, false),
    )
}
