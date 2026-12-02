// Fixtures for rb-field-lookup-in-loop.yaml. Run: semgrep --test config/semgrep
// Not compiled; excluded from spotless. Annotations apply to the next line.
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

class RbFieldLookupFixtures {
  CalcitePlanContext context;
  RelBuilder relBuilder;
  RelBuilder builder; // not matched on purpose: usually an OpenSearch query builder

  // ---- #5913 pre-fix shape (8087c66c4^, tryToRemoveNestedFields) ----
  void prefix5913(Set<String> allFields) {
    List<RexNode> dup =
        allFields.stream()
            .filter(f -> f.lastIndexOf(".") != -1)
            // ruleid: rb-field-lookup-in-loop
            .map(field -> (RexNode) context.relBuilder.field(field))
            .toList();
  }

  // ---- #5913 post-fix shape: ordinals ----
  void postfix5913(List<String> names) {
    List<RexNode> dup = new java.util.ArrayList<>();
    for (int i = 0; i < names.size(); i++) {
      // ok: rb-field-lookup-in-loop
      dup.add(context.relBuilder.field(i));
    }
  }

  // ---- #5956 F1 pre-fix (0924db1e2^, expandProjectFields wildcard) ----
  void prefix5956F1(List<String> matchingFields, List<RexNode> expandedFields) {
    // ruleid: rb-field-lookup-in-loop
    matchingFields.forEach(f -> expandedFields.add(context.relBuilder.field(f)));
  }

  // ---- #5956 F2 pre-fix (AllFields) ----
  void prefix5956F2(List<String> currentFields, List<RexNode> expandedFields) {
    currentFields.stream()
        .filter(field -> !field.startsWith("_"))
        // ruleid: rb-field-lookup-in-loop
        .forEach(field -> expandedFields.add(context.relBuilder.field(field)));
  }

  // ---- #5956 post-fix: name->ordinal map built once, then field(int) ----
  void postfix5956(List<String> matchingFields, java.util.Map<String, Integer> fieldIndex,
      List<RexNode> expandedFields) {
    for (String f : matchingFields) {
      // ok: rb-field-lookup-in-loop
      expandedFields.add(context.relBuilder.field(fieldIndex.get(f)));
    }
  }

  // ---- loop forms ----
  void forEachLoop(List<String> names) {
    for (String n : names) {
      // ruleid: rb-field-lookup-in-loop
      context.relBuilder.field(n);
    }
  }

  void whileLoop(String dotted) {
    int dot = dotted.indexOf('.');
    while (dot >= 0) {
      // ruleid: rb-field-lookup-in-loop
      relBuilder.field(dotted.substring(0, dot));
      dot = dotted.indexOf('.', dot + 1);
    }
  }

  void forWithName(List<RelDataTypeField> fieldList) {
    for (RelDataTypeField f : fieldList) {
      // ruleid: rb-field-lookup-in-loop
      RexNode ref = context.relBuilder.field(f.getName());
    }
  }

  // visitFlatten shape: lambda passed to Streams.zip
  void flattenShape(List<RelDataTypeField> fieldsToExpand, List<String> names) {
    Streams.zip(
            fieldsToExpand.stream(),
            names.stream(),
            // ruleid: rb-field-lookup-in-loop
            (f, n) -> relBuilder.alias(relBuilder.field(f.getName()), n))
        .toList();
  }

  // ---- negatives ----
  void singleLookup(String n) {
    // ok: rb-field-lookup-in-loop
    context.relBuilder.field(n);
  }

  void intIndexInLoop(List<String> names) {
    for (int i = 0; i < names.size(); i++) {
      // ok: rb-field-lookup-in-loop
      context.relBuilder.field(i);
    }
  }

  void indexGetterInLoop(List<String> names, Agg agg) {
    for (String n : names) {
      // ok: rb-field-lookup-in-loop
      context.relBuilder.field(agg.getFieldIndex());
    }
  }

  void otherReceiver(List<String> names) {
    for (String n : names) {
      // ok: rb-field-lookup-in-loop
      builder.field(n);
    }
  }

  void notAStreamLambda(List<String> names) {
    // ok: rb-field-lookup-in-loop
    Supplier<RexNode> s = () -> context.relBuilder.field("a");
  }

  // ---- suppression ----
  void suppressed(List<String> groupBy) {
    for (String n : groupBy) {
      // nosemgrep: rb-field-lookup-in-loop
      context.relBuilder.field(n);
    }
  }

  // ================= rb-list-lookup-in-loop (List.contains/indexOf) =================

  // visitRename shape: per-match List.indexOf/contains over the full name list
  void renameShape(List<String> matchingFields) {
    List<String> newNames = new java.util.ArrayList<>(originalNames);
    for (String fieldName : matchingFields) {
      // ruleid: rb-list-lookup-in-loop
      if (newNames.contains(fieldName)) {}
      // ruleid: rb-list-lookup-in-loop
      int idx = newNames.indexOf(fieldName);
    }
  }

  // visitJoin shape: contains inside a stream lambda
  void joinShape(List<String> leftColumns, List<String> rightColumns) {
    rightColumns.stream()
        // ruleid: rb-list-lookup-in-loop
        .map(col -> leftColumns.contains(col) ? "r." + col : col)
        .toList();
  }

  // pushDownAggregate shape: schema.contains in a filter lambda
  void scanShape(List<String> schema) {
    osIndex.getAllFieldTypes().entrySet().stream()
        // ruleid: rb-list-lookup-in-loop
        .filter(entry -> schema.contains(entry.getKey()))
        .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
  }

  // post-fix: probe a Set
  void setProbe(Set<String> names, List<String> cols) {
    for (String c : cols) {
      // ok: rb-list-lookup-in-loop
      names.contains(c);
    }
  }

  // not in a loop
  void listOnce(List<String> names, String c) {
    // ok: rb-list-lookup-in-loop
    names.contains(c);
  }

  // list built per iteration (small): receiver declared inside the loop
  void localList(List<String> cols) {
    for (String c : cols) {
      List<String> parts = split(c);
      // ok: rb-list-lookup-in-loop
      parts.contains("x");
    }
  }

  // loop over the same list is O(n) itself
  void suppressedList(List<String> a, List<String> b) {
    for (String c : a) {
      // nosemgrep: rb-list-lookup-in-loop
      b.contains(c);
    }
  }
}
