import 'package:flutter/material.dart';

class SearchBarField extends StatefulWidget {
  final String initialQuery;
  final ValueChanged<String> onChanged;

  const SearchBarField({
    super.key,
    this.initialQuery = '',
    required this.onChanged,
  });

  @override
  State<SearchBarField> createState() => _SearchBarFieldState();
}

class _SearchBarFieldState extends State<SearchBarField> {
  late final TextEditingController _controller;

  @override
  void initState() {
    super.initState();
    _controller = TextEditingController(text: widget.initialQuery);
  }

  @override
  void didUpdateWidget(covariant SearchBarField oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.initialQuery != widget.initialQuery &&
        widget.initialQuery != _controller.text) {
      _controller.value = TextEditingValue(
        text: widget.initialQuery,
        selection: TextSelection.collapsed(offset: widget.initialQuery.length),
      );
    }
  }

  @override
  void dispose() {
    _controller.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return SearchBar(
      hintText: 'Search recipes',
      leading: const Icon(Icons.search),
      onChanged: widget.onChanged,
      controller: _controller,
    );
  }
}
