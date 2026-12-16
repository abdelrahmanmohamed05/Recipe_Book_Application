import 'package:flutter/material.dart' hide Step;
import 'package:go_router/go_router.dart';
import 'package:provider/provider.dart';

import '../../data/recipe_repository.dart';
import '../../models/ingredient.dart';
import '../../models/recipe.dart';
import '../../models/recipe_with_details.dart';
import '../../models/step.dart';
import 'recipe_form_validation.dart';

class RecipeFormScreen extends StatefulWidget {
  final int? recipeId;

  const RecipeFormScreen({super.key, this.recipeId});

  @override
  State<RecipeFormScreen> createState() => _RecipeFormScreenState();
}

class _RecipeFormScreenState extends State<RecipeFormScreen> {
  final _formKey = GlobalKey<FormState>();
  final _titleController = TextEditingController();
  final _descriptionController = TextEditingController();
  final _categoryController = TextEditingController(text: 'Main');
  final _prepTimeController = TextEditingController();
  final _servingsController = TextEditingController();
  final List<_IngredientFields> _ingredients = [];
  final List<_StepFields> _steps = [];

  RecipeWithDetails? _existing;
  bool _isLoading = false;
  bool _isSaving = false;
  String? _loadError;
  String? _ingredientError;
  String? _stepError;

  @override
  void initState() {
    super.initState();
    _isLoading = widget.recipeId != null;
    if (_isLoading) {
      _loadRecipe();
    }
  }

  @override
  void dispose() {
    _titleController.dispose();
    _descriptionController.dispose();
    _categoryController.dispose();
    _prepTimeController.dispose();
    _servingsController.dispose();
    for (final fields in _ingredients) {
      fields.dispose();
    }
    for (final fields in _steps) {
      fields.dispose();
    }
    super.dispose();
  }

  Future<void> _loadRecipe() async {
    try {
      final item = await context
          .read<RecipeRepository>()
          .watchRecipe(widget.recipeId!)
          .first;
      if (!mounted) {
        return;
      }
      if (item == null) {
        setState(() {
          _loadError = 'Recipe not found';
          _isLoading = false;
        });
        return;
      }

      setState(() {
        _existing = item;
        _titleController.text = item.recipe.title;
        _descriptionController.text = item.recipe.description;
        _categoryController.text = item.recipe.category;
        _prepTimeController.text = '${item.recipe.prepTimeMinutes}';
        _servingsController.text = '${item.recipe.servings}';
        _ingredients.addAll(
          item.ingredients.map(_IngredientFields.fromIngredient),
        );
        _steps.addAll(item.steps.map(_StepFields.fromStep));
        _isLoading = false;
      });
    } catch (error) {
      if (!mounted) {
        return;
      }
      setState(() {
        _loadError = 'Unable to load recipe: $error';
        _isLoading = false;
      });
    }
  }

  void _addIngredient() {
    setState(() {
      _ingredients.add(_IngredientFields());
      _ingredientError = null;
    });
  }

  void _removeIngredient(int index) {
    setState(() {
      _ingredients.removeAt(index).dispose();
      _ingredientError = _ingredients.isEmpty
          ? 'Add at least one ingredient'
          : null;
    });
  }

  void _addStep() {
    setState(() {
      _steps.add(_StepFields());
      _stepError = null;
    });
  }

  void _removeStep(int index) {
    setState(() {
      _steps.removeAt(index).dispose();
      _stepError = _steps.isEmpty ? 'Add at least one step' : null;
    });
  }

  Future<void> _save() async {
    final isValid = _formKey.currentState?.validate() ?? false;
    setState(() {
      _ingredientError = _ingredients.isEmpty
          ? 'Add at least one ingredient'
          : null;
      _stepError = _steps.isEmpty ? 'Add at least one step' : null;
    });
    if (!isValid || _ingredientError != null || _stepError != null) {
      return;
    }

    setState(() => _isSaving = true);
    final recipe = Recipe(
      id: widget.recipeId ?? 0,
      title: _titleController.text.trim(),
      description: _descriptionController.text.trim(),
      category: _categoryController.text.trim(),
      prepTimeMinutes: int.parse(_prepTimeController.text.trim()),
      servings: int.parse(_servingsController.text.trim()),
      isFavorite: _existing?.recipe.isFavorite ?? false,
    );
    final ingredients = _ingredients
        .map(
          (fields) => Ingredient(
            id: fields.id,
            recipeId: widget.recipeId ?? 0,
            name: fields.name.text.trim(),
            quantity: fields.quantity.text.trim(),
          ),
        )
        .toList();
    final steps = _steps.indexed
        .map(
          (entry) => Step(
            id: entry.$2.id,
            recipeId: widget.recipeId ?? 0,
            stepNumber: entry.$1 + 1,
            instruction: entry.$2.instruction.text.trim(),
          ),
        )
        .toList();

    try {
      final repository = context.read<RecipeRepository>();
      if (widget.recipeId == null) {
        await repository.addRecipe(recipe, ingredients, steps);
      } else {
        await repository.updateRecipe(recipe, ingredients, steps);
      }
      if (mounted) {
        context.pop();
      }
    } catch (error) {
      if (!mounted) {
        return;
      }
      setState(() => _isSaving = false);
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text('Unable to save recipe: $error')),
      );
    }
  }

  @override
  Widget build(BuildContext context) {
    final isEditing = widget.recipeId != null;
    return Scaffold(
      appBar: AppBar(title: Text(isEditing ? 'Edit Recipe' : 'Add Recipe')),
      body: _isLoading
          ? const Center(child: CircularProgressIndicator())
          : _loadError != null
          ? Center(child: Text(_loadError!))
          : Form(
              key: _formKey,
              autovalidateMode: AutovalidateMode.onUserInteraction,
              child: ListView(
                padding: const EdgeInsets.all(16),
                children: [
                  TextFormField(
                    key: const ValueKey('recipe-title'),
                    controller: _titleController,
                    decoration: const InputDecoration(labelText: 'Title'),
                    validator: validateRequiredText,
                  ),
                  TextFormField(
                    key: const ValueKey('recipe-description'),
                    controller: _descriptionController,
                    decoration: const InputDecoration(
                      labelText: 'Description',
                    ),
                    minLines: 2,
                    maxLines: 4,
                  ),
                  TextFormField(
                    key: const ValueKey('recipe-category'),
                    controller: _categoryController,
                    decoration: const InputDecoration(labelText: 'Category'),
                    validator: validateRequiredText,
                  ),
                  Row(
                    children: [
                      Expanded(
                        child: TextFormField(
                          key: const ValueKey('recipe-prep-time'),
                          controller: _prepTimeController,
                          decoration: const InputDecoration(
                            labelText: 'Prep time (minutes)',
                          ),
                          keyboardType: TextInputType.number,
                          validator: validatePositiveInteger,
                        ),
                      ),
                      const SizedBox(width: 16),
                      Expanded(
                        child: TextFormField(
                          key: const ValueKey('recipe-servings'),
                          controller: _servingsController,
                          decoration: const InputDecoration(
                            labelText: 'Servings',
                          ),
                          keyboardType: TextInputType.number,
                          validator: validatePositiveInteger,
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 24),
                  _sectionHeader(
                    context,
                    'Ingredients',
                    'Add ingredient',
                    _addIngredient,
                  ),
                  if (_ingredientError != null)
                    Text(
                      _ingredientError!,
                      style: TextStyle(
                        color: Theme.of(context).colorScheme.error,
                      ),
                    ),
                  ..._ingredients.indexed.map(
                    (entry) => _ingredientRow(entry.$1, entry.$2),
                  ),
                  const SizedBox(height: 24),
                  _sectionHeader(context, 'Steps', 'Add step', _addStep),
                  if (_stepError != null)
                    Text(
                      _stepError!,
                      style: TextStyle(
                        color: Theme.of(context).colorScheme.error,
                      ),
                    ),
                  ..._steps.indexed.map((entry) => _stepRow(entry.$1, entry.$2)),
                  const SizedBox(height: 24),
                  FilledButton(
                    onPressed: _isSaving ? null : _save,
                    child: Text(_isSaving ? 'Saving...' : 'Save recipe'),
                  ),
                ],
              ),
            ),
    );
  }

  Widget _sectionHeader(
    BuildContext context,
    String title,
    String actionLabel,
    VoidCallback onAdd,
  ) {
    return Row(
      children: [
        Expanded(
          child: Text(title, style: Theme.of(context).textTheme.titleLarge),
        ),
        TextButton.icon(
          onPressed: onAdd,
          icon: const Icon(Icons.add),
          label: Text(actionLabel),
        ),
      ],
    );
  }

  Widget _ingredientRow(int index, _IngredientFields fields) {
    return Row(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Expanded(
          child: TextFormField(
            controller: fields.name,
            decoration: InputDecoration(labelText: 'Ingredient ${index + 1}'),
            validator: validateRequiredText,
          ),
        ),
        const SizedBox(width: 8),
        Expanded(
          child: TextFormField(
            controller: fields.quantity,
            decoration: const InputDecoration(labelText: 'Quantity'),
            validator: validateRequiredText,
          ),
        ),
        IconButton(
          tooltip: 'Remove ingredient',
          onPressed: () => _removeIngredient(index),
          icon: const Icon(Icons.remove_circle_outline),
        ),
      ],
    );
  }

  Widget _stepRow(int index, _StepFields fields) {
    return Row(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Expanded(
          child: TextFormField(
            controller: fields.instruction,
            decoration: InputDecoration(labelText: 'Step ${index + 1}'),
            minLines: 1,
            maxLines: 3,
            validator: validateRequiredText,
          ),
        ),
        IconButton(
          tooltip: 'Remove step',
          onPressed: () => _removeStep(index),
          icon: const Icon(Icons.remove_circle_outline),
        ),
      ],
    );
  }
}

class _IngredientFields {
  final int id;
  final TextEditingController name;
  final TextEditingController quantity;

  _IngredientFields({this.id = 0})
    : name = TextEditingController(),
      quantity = TextEditingController();

  factory _IngredientFields.fromIngredient(Ingredient ingredient) {
    return _IngredientFields(id: ingredient.id)
      ..name.text = ingredient.name
      ..quantity.text = ingredient.quantity;
  }

  void dispose() {
    name.dispose();
    quantity.dispose();
  }
}

class _StepFields {
  final int id;
  final TextEditingController instruction;

  _StepFields({this.id = 0}) : instruction = TextEditingController();

  factory _StepFields.fromStep(Step step) {
    return _StepFields(id: step.id)..instruction.text = step.instruction;
  }

  void dispose() {
    instruction.dispose();
  }
}
