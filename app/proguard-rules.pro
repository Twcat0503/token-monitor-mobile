# App-specific R8 rules. Libraries ship their own consumer rules; add entries here only with a reason.

# Glance creates a widget's action callback by reflection, but its own rule keeps only the class: R8 then removes the
# constructor, and tapping refresh on a widget does nothing.
-keep class * extends androidx.glance.appwidget.action.ActionCallback { <init>(); }
