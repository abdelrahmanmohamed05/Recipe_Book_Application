String? validateRequiredText(String? value) {
  if ((value ?? '').trim().isEmpty) {
    return 'Required';
  }
  return null;
}

String? validatePositiveInteger(String? value) {
  final number = int.tryParse((value ?? '').trim());
  if (number == null || number <= 0) {
    return 'Enter a number greater than 0';
  }
  return null;
}
