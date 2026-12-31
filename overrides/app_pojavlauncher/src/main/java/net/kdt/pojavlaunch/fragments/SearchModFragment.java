package net.kdt.pojavlaunch.fragments;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.math.MathUtils;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import net.kdt.pojavlaunch.R;
import net.kdt.pojavlaunch.modloaders.modpacks.ModItemAdapter;
import net.kdt.pojavlaunch.modloaders.modpacks.api.CommonApi;
import net.kdt.pojavlaunch.modloaders.modpacks.api.ModpackApi;
import net.kdt.pojavlaunch.modloaders.modpacks.models.SearchFilters;
import net.kdt.pojavlaunch.profiles.VersionSelectorDialog;
import net.kdt.pojavlaunch.progresskeeper.ProgressKeeper;
import net.kdt.pojavlaunch.prefs.LauncherPreferences;
import net.kdt.pojavlaunch.value.launcherprofiles.LauncherProfiles;
import net.kdt.pojavlaunch.value.launcherprofiles.MinecraftProfile;

/** Search and install Minecraft mods from Modrinth and CurseForge. */
public class SearchModFragment extends Fragment implements ModItemAdapter.SearchResultCallback {
    public static final String TAG = "SearchModFragment";
    private View mOverlay;
    private float mOverlayTopCache;
    private final RecyclerView.OnScrollListener mOverlayPositionListener = new RecyclerView.OnScrollListener() {
        @Override public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
            mOverlay.setY(MathUtils.clamp(mOverlay.getY() - dy, -mOverlay.getHeight(), mOverlayTopCache));
        }
    };
    private EditText mSearchEditText;
    private ImageButton mFilterButton;
    private RecyclerView mRecyclerview;
    private ModItemAdapter mModItemAdapter;
    private ProgressBar mSearchProgressBar;
    private TextView mStatusTextView;
    private ColorStateList mDefaultTextColor;
    private ModpackApi modpackApi;
    private final SearchFilters mSearchFilters;

    public SearchModFragment() {
        super(R.layout.fragment_mod_search);
        mSearchFilters = new SearchFilters();
        mSearchFilters.isModpack = false;
    }

    @Override public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        modpackApi = new CommonApi(context.getString(R.string.curseforge_api_key));
    }

    @Override public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        mModItemAdapter = new ModItemAdapter(getResources(), modpackApi, this);
        ProgressKeeper.addTaskCountListener(mModItemAdapter);
        mOverlayTopCache = getResources().getDimension(R.dimen.fragment_padding_medium);
        mOverlay = view.findViewById(R.id.search_mod_overlay);
        mSearchEditText = view.findViewById(R.id.search_mod_edittext);
        mSearchProgressBar = view.findViewById(R.id.search_mod_progressbar);
        mRecyclerview = view.findViewById(R.id.search_mod_list);
        mStatusTextView = view.findViewById(R.id.search_mod_status_text);
        mFilterButton = view.findViewById(R.id.search_mod_filter);
        mDefaultTextColor = mStatusTextView.getTextColors();
        mRecyclerview.setLayoutManager(new LinearLayoutManager(getContext()));
        mRecyclerview.setAdapter(mModItemAdapter);
        mRecyclerview.addOnScrollListener(mOverlayPositionListener);
        mSearchEditText.setHint("Поиск модов: Sodium, Iris, Xaero...");
        mSearchEditText.setOnEditorActionListener((v, actionId, event) -> {
            searchMods(mSearchEditText.getText().toString());
            mSearchEditText.clearFocus();
            return false;
        });
        mOverlay.post(() -> {
            int h = mOverlay.getHeight();
            mRecyclerview.setPadding(mRecyclerview.getPaddingLeft(), mRecyclerview.getPaddingTop() + h,
                    mRecyclerview.getPaddingRight(), mRecyclerview.getPaddingBottom());
        });
        mFilterButton.setOnClickListener(v -> displayFilterDialog());
        applyCurrentGameVersion();
        searchMods(null);
    }

    @Override public void onDestroyView() {
        super.onDestroyView();
        ProgressKeeper.removeTaskCountListener(mModItemAdapter);
        mRecyclerview.removeOnScrollListener(mOverlayPositionListener);
    }
    @Override public void onSearchFinished() {
        mSearchProgressBar.setVisibility(View.GONE);
        mStatusTextView.setVisibility(View.GONE);
    }
    @Override public void onSearchError(int error) {
        mSearchProgressBar.setVisibility(View.GONE);
        mStatusTextView.setVisibility(View.VISIBLE);
        if (error == ERROR_INTERNAL) {
            mStatusTextView.setTextColor(Color.RED);
            mStatusTextView.setText(R.string.search_modpack_error);
        } else if (error == ERROR_NO_RESULTS) {
            mStatusTextView.setTextColor(mDefaultTextColor);
            mStatusTextView.setText(R.string.search_modpack_no_result);
        }
    }
    private void applyCurrentGameVersion() {
        try {
            String current = LauncherPreferences.DEFAULT_PREF.getString(LauncherPreferences.PREF_KEY_CURRENT_PROFILE, null);
            if (current == null) return;
            LauncherProfiles.load();
            MinecraftProfile profile = LauncherProfiles.mainProfileJson.profiles.get(current);
            if (profile != null && profile.lastVersionId != null
                    && !MinecraftProfile.LATEST_RELEASE.equals(profile.lastVersionId)
                    && !MinecraftProfile.LATEST_SNAPSHOT.equals(profile.lastVersionId)) {
                String selected = profile.lastVersionId;
                if (selected.startsWith("fabric-loader-") || selected.startsWith("quilt-loader-")) {
                    selected = selected.substring(selected.lastIndexOf('-') + 1);
                } else if (selected.contains("-forge-")) {
                    selected = selected.substring(0, selected.indexOf("-forge-"));
                } else if (selected.contains("-neoforge-")) {
                    selected = selected.substring(0, selected.indexOf("-neoforge-"));
                } else if (selected.contains("-optifine-")) {
                    selected = selected.substring(0, selected.indexOf("-optifine-"));
                }
                mSearchFilters.mcVersion = selected;
            }
        } catch (Exception ignored) { }
    }

    private void searchMods(String name) {
        mSearchProgressBar.setVisibility(View.VISIBLE);
        mSearchFilters.name = name == null ? "" : name;
        mModItemAdapter.performSearchQuery(mSearchFilters);
    }
    private void displayFilterDialog() {
        AlertDialog dialog = new AlertDialog.Builder(requireContext()).setView(R.layout.dialog_mod_filters).create();
        dialog.setOnShowListener(di -> {
            TextView selected = dialog.findViewById(R.id.search_mod_selected_mc_version_textview);
            Button choose = dialog.findViewById(R.id.search_mod_mc_version_button);
            Button apply = dialog.findViewById(R.id.search_mod_apply_filters);
            choose.setOnClickListener(v -> VersionSelectorDialog.open(v.getContext(), true,
                    (id, snapshot) -> selected.setText(id)));
            selected.setText(mSearchFilters.mcVersion);
            apply.setOnClickListener(v -> {
                mSearchFilters.mcVersion = selected.getText().toString();
                searchMods(mSearchEditText.getText().toString());
                dialog.dismiss();
            });
        });
        dialog.show();
    }
}