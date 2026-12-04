class Step {
  final int id;
  final int recipeId;
  final int stepNumber;
  final String instruction;

  const Step({
    required this.id,
    required this.recipeId,
    required this.stepNumber,
    required this.instruction,
  });

  Step copyWith({
    int? id,
    int? recipeId,
    int? stepNumber,
    String? instruction,
  }) {
    return Step(
      id: id ?? this.id,
      recipeId: recipeId ?? this.recipeId,
      stepNumber: stepNumber ?? this.stepNumber,
      instruction: instruction ?? this.instruction,
    );
  }
}
