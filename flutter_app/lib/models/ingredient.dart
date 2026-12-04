class Ingredient {
  final int id;
  final int recipeId;
  final String name;
  final String quantity;

  const Ingredient({
    required this.id,
    required this.recipeId,
    required this.name,
    required this.quantity,
  });

  Ingredient copyWith({
    int? id,
    int? recipeId,
    String? name,
    String? quantity,
  }) {
    return Ingredient(
      id: id ?? this.id,
      recipeId: recipeId ?? this.recipeId,
      name: name ?? this.name,
      quantity: quantity ?? this.quantity,
    );
  }
}
