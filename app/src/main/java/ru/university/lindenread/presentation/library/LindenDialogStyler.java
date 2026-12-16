package ru.university.lindenread.presentation.library;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import ru.university.lindenread.R;

public final class LindenDialogStyler {
    private LindenDialogStyler() { }
    public static void style(AlertDialog dialog, Context context) {
        if (dialog.getWindow() != null) {
            GradientDrawable background = new GradientDrawable();
            background.setColor(ContextCompat.getColor(context, R.color.linden_purple_primary));
            background.setCornerRadius(20 * context.getResources().getDisplayMetrics().density);
            dialog.getWindow().setBackgroundDrawable(background);
        }
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ContextCompat.getColor(context, R.color.linden_orange_primary));
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(ContextCompat.getColor(context, R.color.linden_orange_light));
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setTextColor(ContextCompat.getColor(context, R.color.linden_orange_light));
    }
}
