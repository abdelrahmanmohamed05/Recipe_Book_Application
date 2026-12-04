class Recipe {
  final int id;
  final String title;
  final String description;
  final String category;
  final int prepTimeMinutes;
  final int servings;
  final bool isFavorite;

  const Recipe({
    required this.id,
    required this.title,
    required this.description,
    required this.category,
    required this.prepTimeMinutes,
    required this.servings,
    required this.isFavorite,
  });

  Recipe copyWith({
    int? id,
    String? title,
    String? description,
    String? category,
    int? prepTimeMinutes,
    int? servings,
    bool? isFavorite,
  }) {
    return Recipe(
      id: id ?? this.id,
      title: title ?? this.title,
      description: description ?? this.description,
      category: category ?? this.category,
      prepTimeMinutes: prepTimeMinutes ?? this.prepTimeMinutes,
      servings: servings ?? this.servings,
      isFavorite: isFavorite ?? this.isFavorite,
    );
  }
}
