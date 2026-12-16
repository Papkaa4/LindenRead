package ru.university.lindenread.presentation.settings;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.RadioGroup;
import android.widget.Spinner;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.fragment.app.Fragment;

import com.google.android.material.switchmaterial.SwitchMaterial;
import ru.university.lindenread.R;
import ru.university.lindenread.common.ReaderSettingsStore;
import ru.university.lindenread.reader.model.ReaderConfig;
import ru.university.lindenread.reader.model.ReaderTheme;
import ru.university.lindenread.reader.model.ReadingMode;
import ru.university.lindenread.reader.model.TextAlignment;

public class SettingsFragment extends Fragment {
    private boolean bindingChanges;
    private SwitchMaterial autoSave, restore, showProgress, showTop, showBottom;
    private Spinner sort, turnMethod;
    private ReaderConfig defaults;

    @Nullable @Override public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
        return inflater.inflate(R.layout.fragment_settings, container, false);
    }

    @Override public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        bindingChanges = true;
        RadioGroup appTheme = view.findViewById(R.id.settings_app_theme);
        switch (ReaderSettingsStore.getAppTheme(requireContext())) {
            case AppCompatDelegate.MODE_NIGHT_NO: appTheme.check(R.id.settings_theme_light); break;
            case AppCompatDelegate.MODE_NIGHT_YES: appTheme.check(R.id.settings_theme_dark); break;
            default: appTheme.check(R.id.settings_theme_system);
        }
        appTheme.setOnCheckedChangeListener((g, id) -> {
            if (id == R.id.settings_theme_light) ReaderSettingsStore.setAppTheme(requireContext(), AppCompatDelegate.MODE_NIGHT_NO);
            else if (id == R.id.settings_theme_dark) ReaderSettingsStore.setAppTheme(requireContext(), AppCompatDelegate.MODE_NIGHT_YES);
            else ReaderSettingsStore.setAppTheme(requireContext(), AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        });

        RadioGroup viewMode = view.findViewById(R.id.settings_library_view);
        viewMode.check(ReaderSettingsStore.isGridLibrary(requireContext()) ? R.id.settings_view_grid : R.id.settings_view_list);
        viewMode.setOnCheckedChangeListener((g, id) -> ReaderSettingsStore.setGridLibrary(requireContext(), id == R.id.settings_view_grid));

        sort = view.findViewById(R.id.settings_sort);
        turnMethod = view.findViewById(R.id.settings_turn_method);
        final int[] selectionCallbacks = {0};
        setSpinner(sort, new String[]{"Недавно открытые", "Название", "Автор", "Дата добавления"}, new String[]{"recent", "title", "author", "added"}, ReaderSettingsStore.getLibrarySort(requireContext()));
        sort.setOnItemSelectedListener(new StoredSelectionListener(false, selectionCallbacks, value -> ReaderSettingsStore.setLibrarySort(requireContext(), value)));
        showProgress = view.findViewById(R.id.settings_card_progress);
        showProgress.setChecked(ReaderSettingsStore.showCardProgress(requireContext()));
        showProgress.setOnCheckedChangeListener((button, checked) -> ReaderSettingsStore.setShowCardProgress(requireContext(), checked));

        autoSave = view.findViewById(R.id.settings_auto_save);
        restore = view.findViewById(R.id.settings_restore);
        autoSave.setChecked(ReaderSettingsStore.autoSaveProgress(requireContext()));
        restore.setChecked(ReaderSettingsStore.restoreLastPosition(requireContext()));
        autoSave.setOnCheckedChangeListener((button, checked) -> ReaderSettingsStore.setAutoSaveProgress(requireContext(), checked));
        restore.setOnCheckedChangeListener((button, checked) -> ReaderSettingsStore.setRestoreLastPosition(requireContext(), checked));

        defaults = ReaderSettingsStore.load(requireContext());
        ((android.widget.TextView)view.findViewById(R.id.settings_mode_description)).setText("Текущий выбор: " + (defaults.getReadingMode() == ReadingMode.PAGED ? "перелистывание" : "прокрутка"));
        RadioGroup mode = view.findViewById(R.id.settings_reader_mode);
        mode.check(defaults.getReadingMode() == ReadingMode.PAGED ? R.id.settings_mode_paged : R.id.settings_mode_scroll);
        mode.setOnCheckedChangeListener((g, id) -> { defaults.setReadingMode(id == R.id.settings_mode_paged ? ReadingMode.PAGED : ReadingMode.SCROLL); ((android.widget.TextView)view.findViewById(R.id.settings_mode_description)).setText("Текущий выбор: " + (defaults.getReadingMode() == ReadingMode.PAGED ? "перелистывание" : "прокрутка")); saveDefaults(); });
        RadioGroup pageTheme = view.findViewById(R.id.settings_page_theme);
        pageTheme.check(pageThemeId(defaults.getTheme()));
        pageTheme.setOnCheckedChangeListener((g, id) -> { defaults.setTheme(pageTheme(id)); saveDefaults(); });
        view.findViewById(R.id.settings_font_minus).setOnClickListener(v -> { defaults.setFontSizeSp(Math.max(12, defaults.getFontSizeSp() - 1)); updateValues(view); saveDefaults(); });
        view.findViewById(R.id.settings_font_plus).setOnClickListener(v -> { defaults.setFontSizeSp(Math.min(36, defaults.getFontSizeSp() + 1)); updateValues(view); saveDefaults(); });
        view.findViewById(R.id.settings_line_minus).setOnClickListener(v -> { defaults.setLineHeightRatio(Math.max(1.1f, defaults.getLineHeightRatio() - .1f)); updateValues(view); saveDefaults(); });
        view.findViewById(R.id.settings_line_plus).setOnClickListener(v -> { defaults.setLineHeightRatio(Math.min(2f, defaults.getLineHeightRatio() + .1f)); updateValues(view); saveDefaults(); });
        view.findViewById(R.id.settings_margin_minus).setOnClickListener(v -> { defaults.setMarginPaddingDp(Math.max(8, defaults.getMarginPaddingDp() - 2)); updateValues(view); saveDefaults(); });
        view.findViewById(R.id.settings_margin_plus).setOnClickListener(v -> { defaults.setMarginPaddingDp(Math.min(40, defaults.getMarginPaddingDp() + 2)); updateValues(view); saveDefaults(); });
        RadioGroup alignment = view.findViewById(R.id.settings_alignment);
        alignment.check(defaults.getTextAlignment() == TextAlignment.LEFT ? R.id.settings_alignment_left : R.id.settings_alignment_justify);
        alignment.setOnCheckedChangeListener((g, id) -> { defaults.setTextAlignment(id == R.id.settings_alignment_left ? TextAlignment.LEFT : TextAlignment.JUSTIFY); saveDefaults(); });
        setSpinner(turnMethod, new String[]{"Касание и свайп", "Только касание", "Только свайп"}, new String[]{"both", "tap", "swipe"}, ReaderSettingsStore.getTurnMethod(requireContext()));
        final int[] turnCallbacks = {0};
        turnMethod.setOnItemSelectedListener(new StoredSelectionListener(true, turnCallbacks, value -> ReaderSettingsStore.setTurnMethod(requireContext(), value)));
        showTop = view.findViewById(R.id.settings_top_panel); showBottom = view.findViewById(R.id.settings_bottom_panel);
        showTop.setChecked(ReaderSettingsStore.showTopPanel(requireContext())); showBottom.setChecked(ReaderSettingsStore.showBottomPanel(requireContext()));
        android.widget.CompoundButton.OnCheckedChangeListener panelListener = (button, checked) -> ReaderSettingsStore.setDefaultPanels(requireContext(), showTop.isChecked(), showBottom.isChecked());
        showTop.setOnCheckedChangeListener(panelListener); showBottom.setOnCheckedChangeListener(panelListener);
        updateValues(view);
        bindingChanges = false;
    }

    private void saveDefaults() { if (!bindingChanges && defaults != null) ReaderSettingsStore.saveDefaults(requireContext(), defaults); }
    private void updateValues(View view) {
        ((android.widget.TextView)view.findViewById(R.id.settings_font_value)).setText(defaults.getFontSizeSp() + " sp");
        ((android.widget.TextView)view.findViewById(R.id.settings_line_value)).setText(String.format(java.util.Locale.getDefault(), "%.1f", defaults.getLineHeightRatio()));
        ((android.widget.TextView)view.findViewById(R.id.settings_margin_value)).setText(defaults.getMarginPaddingDp() + " dp");
    }
    private static int pageThemeId(ReaderTheme theme) {
        if (theme == ReaderTheme.SEPIA) return R.id.settings_page_sepia;
        if (theme == ReaderTheme.DARK) return R.id.settings_page_dark;
        if (theme == ReaderTheme.NIGHT) return R.id.settings_page_night;
        return R.id.settings_page_light;
    }
    private static ReaderTheme pageTheme(int id) {
        if (id == R.id.settings_page_sepia) return ReaderTheme.SEPIA;
        if (id == R.id.settings_page_dark) return ReaderTheme.DARK;
        if (id == R.id.settings_page_night) return ReaderTheme.NIGHT;
        return ReaderTheme.LIGHT;
    }
    private static void setSpinner(Spinner spinner, String[] labels, String[] values, String selected) {
        spinner.setAdapter(new ArrayAdapter<>(spinner.getContext(), android.R.layout.simple_spinner_dropdown_item, labels));
        for (int i = 0; i < values.length; i++) if (values[i].equals(selected)) { spinner.setSelection(i, false); return; }
    }
    private interface ValueListener { void onSelected(String value); }
    private class StoredSelectionListener implements android.widget.AdapterView.OnItemSelectedListener {
        private final ValueListener listener;
        private final boolean turn;
        private final int[] callbacks;
        StoredSelectionListener(boolean turn, int[] callbacks, ValueListener listener) { this.turn = turn; this.callbacks = callbacks; this.listener = listener; }
        @Override public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
            if (!bindingChanges && callbacks[0]++ > 0) listener.onSelected(turn ? new String[]{"both", "tap", "swipe"}[position] : new String[]{"recent", "title", "author", "added"}[position]);
        }
        @Override public void onNothingSelected(android.widget.AdapterView<?> parent) { }
    }
}
