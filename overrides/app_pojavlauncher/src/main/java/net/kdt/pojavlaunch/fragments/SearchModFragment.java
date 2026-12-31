package net.kdt.pojavlaunch.fragments;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import net.kdt.pojavlaunch.R;
import net.kdt.pojavlaunch.Tools;
import net.kdt.pojavlaunch.modloaders.modpacks.ModItemAdapter;
import net.kdt.pojavlaunch.modloaders.modpacks.api.CommonApi;
import net.kdt.pojavlaunch.modloaders.modpacks.api.ModpackApi;
import net.kdt.pojavlaunch.modloaders.modpacks.models.SearchFilters;
import net.kdt.pojavlaunch.prefs.LauncherPreferences;
import net.kdt.pojavlaunch.profiles.VersionSelectorDialog;
import net.kdt.pojavlaunch.progresskeeper.ProgressKeeper;
import net.kdt.pojavlaunch.value.launcherprofiles.LauncherProfiles;
import net.kdt.pojavlaunch.value.launcherprofiles.MinecraftProfile;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class SearchModFragment extends Fragment implements ModItemAdapter.SearchResultCallback {
    public static final String TAG = "SearchModFragment";
    private static final int REQUEST_IMPORT_MOD = 8101;
    private static final int REQUEST_IMPORT_RESOURCE = 8102;
    private static final int REQUEST_IMPORT_SHADER = 8103;

    private EditText mSearchEditText;
    private ImageButton mFilterButton;
    private RecyclerView mRecyclerview;
    private ModItemAdapter mModItemAdapter;
    private ProgressBar mSearchProgressBar;
    private TextView mStatusTextView;
    private TextView mLocalFiles;
    private Button mImportMod;
    private Button mImportResource;
    private Button mImportShader;
    private View mSearchPanel;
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

        mSearchEditText = view.findViewById(R.id.search_mod_edittext);
        mSearchProgressBar = view.findViewById(R.id.search_mod_progressbar);
        mRecyclerview = view.findViewById(R.id.search_mod_list);
        mStatusTextView = view.findViewById(R.id.search_mod_status_text);
        mFilterButton = view.findViewById(R.id.search_mod_filter);
        mLocalFiles = view.findViewById(R.id.imba_local_files);
        mImportMod = view.findViewById(R.id.imba_import_mod);
        mImportResource = view.findViewById(R.id.imba_import_resource);
        mImportShader = view.findViewById(R.id.imba_import_shader);
        mSearchPanel = view.findViewById(R.id.search_mod_overlay);

        mRecyclerview.setLayoutManager(new LinearLayoutManager(getContext()));
        mRecyclerview.setAdapter(mModItemAdapter);
        mSearchEditText.setHint("Поиск по Modrinth и CurseForge");
        mSearchEditText.setOnEditorActionListener((v, actionId, event) -> {
            searchMods(mSearchEditText.getText().toString());
            mSearchEditText.clearFocus();
            return true;
        });
        mFilterButton.setOnClickListener(v -> displayFilterDialog());

        mImportMod.setOnClickListener(v -> openImportPicker(REQUEST_IMPORT_MOD));
        mImportResource.setOnClickListener(v -> openImportPicker(REQUEST_IMPORT_RESOURCE));
        mImportShader.setOnClickListener(v -> openImportPicker(REQUEST_IMPORT_SHADER));

        view.findViewById(R.id.imba_tab_mods).setOnClickListener(v -> showOnlineCategory(false));
        view.findViewById(R.id.imba_tab_modpacks).setOnClickListener(v -> showOnlineCategory(true));
        view.findViewById(R.id.imba_tab_resources).setOnClickListener(v -> showLocalCategory("resourcepacks", mImportResource));
        view.findViewById(R.id.imba_tab_shaders).setOnClickListener(v -> showLocalCategory("shaderpacks", mImportShader));

        applyCurrentGameVersion();
        showOnlineCategory(false);
    }

    @Override public void onDestroyView() {
        super.onDestroyView();
        ProgressKeeper.removeTaskCountListener(mModItemAdapter);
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
            mStatusTextView.setTextColor(Color.WHITE);
            mStatusTextView.setText(R.string.search_modpack_no_result);
        }
    }

    private void showOnlineCategory(boolean modpacks) {
        mSearchFilters.isModpack = modpacks;
        mSearchPanel.setVisibility(View.VISIBLE);
        mSearchProgressBar.setVisibility(View.GONE);
        mRecyclerview.setVisibility(View.VISIBLE);
        mLocalFiles.setVisibility(View.GONE);
        mImportMod.setVisibility(modpacks ? View.GONE : View.VISIBLE);
        mImportResource.setVisibility(View.GONE);
        mImportShader.setVisibility(View.GONE);
        mSearchEditText.setHint(modpacks ? "Поиск сборок Modrinth / CurseForge" : "Поиск модов: Sodium, Iris, Xaero...");
        applyCurrentGameVersion();
        searchMods(mSearchEditText.getText().toString());
    }

    private void showLocalCategory(String folderName, Button importButton) {
        mSearchPanel.setVisibility(View.GONE);
        mSearchProgressBar.setVisibility(View.GONE);
        mRecyclerview.setVisibility(View.GONE);
        mStatusTextView.setVisibility(View.GONE);
        mImportMod.setVisibility(View.GONE);
        mImportResource.setVisibility(folderName.equals("resourcepacks") ? View.VISIBLE : View.GONE);
        mImportShader.setVisibility(folderName.equals("shaderpacks") ? View.VISIBLE : View.GONE);
        mLocalFiles.setVisibility(View.VISIBLE);
        refreshLocalFiles(folderName);
    }

    private void refreshLocalFiles(String folderName) {
        File dir = new File(getGameDirectory(), folderName);
        if (!dir.exists()) dir.mkdirs();
        File[] files = dir.listFiles(File::isFile);
        String title = folderName.equals("resourcepacks") ? "Установленные текстур-паки" : "Установленные шейдеры";
        StringBuilder text = new StringBuilder(title).append("\n\n");
        if (files == null || files.length == 0) {
            text.append("Пока ничего нет. Нажми кнопку импорта и выбери ZIP-файл.");
        } else {
            for (File file : files) text.append("• ").append(file.getName()).append("\n");
        }
        mLocalFiles.setText(text.toString());
    }

    private void openImportPicker(int requestCode) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/java-archive", "application/zip", "application/x-zip-compressed"});
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(intent, requestCode);
    }

    @Override public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null) return;
        String folder;
        String expected;
        if (requestCode == REQUEST_IMPORT_MOD) {
            folder = "mods";
            expected = ".jar";
        } else if (requestCode == REQUEST_IMPORT_RESOURCE) {
            folder = "resourcepacks";
            expected = ".zip";
        } else if (requestCode == REQUEST_IMPORT_SHADER) {
            folder = "shaderpacks";
            expected = ".zip";
        } else return;

        Uri uri = data.getData();
        try {
            String name = getDisplayName(uri);
            if (name == null || !name.toLowerCase(java.util.Locale.ROOT).endsWith(expected)) {
                Toast.makeText(requireContext(), "Нужен файл формата " + expected, Toast.LENGTH_LONG).show();
                return;
            }
            File targetDir = new File(getGameDirectory(), folder);
            if (!targetDir.exists() && !targetDir.mkdirs()) throw new java.io.IOException("Не удалось создать папку " + folder);
            File target = uniqueFile(targetDir, name);
            try (InputStream input = requireContext().getContentResolver().openInputStream(uri);
                 FileOutputStream output = new FileOutputStream(target)) {
                if (input == null) throw new java.io.IOException("Не удалось открыть выбранный файл");
                byte[] buffer = new byte[8192];
                int count;
                while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
            }
            Toast.makeText(requireContext(), "Импортировано: " + target.getName(), Toast.LENGTH_LONG).show();
            if (folder.equals("resourcepacks") || folder.equals("shaderpacks")) refreshLocalFiles(folder);
        } catch (Exception e) {
            Toast.makeText(requireContext(), "Ошибка импорта: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private String getDisplayName(Uri uri) {
        try (Cursor cursor = requireContext().getContentResolver().query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0) return cursor.getString(index);
            }
        }
        return null;
    }

    private File uniqueFile(File directory, String displayName) {
        String safeName = displayName.replace('/', '_').replace((char) 92, '_')
                .replace(':', '_').replace('*', '_').replace('?', '_')
                .replace('"', '_').replace('<', '_').replace('>', '_').replace('|', '_').trim();
        if (safeName.isEmpty()) safeName = "imported-file";
        File target = new File(directory, safeName);
        if (!target.exists()) return target;
        int dot = safeName.lastIndexOf('.');
        String base = dot > 0 ? safeName.substring(0, dot) : safeName;
        String ext = dot > 0 ? safeName.substring(dot) : "";
        int index = 1;
        do {
            target = new File(directory, base + " (" + index++ + ")" + ext);
        } while (target.exists());
        return target;
    }

    private File getGameDirectory() {
        String current = LauncherPreferences.DEFAULT_PREF.getString(LauncherPreferences.PREF_KEY_CURRENT_PROFILE, null);
        if (current != null) {
            LauncherProfiles.load();
            MinecraftProfile profile = LauncherProfiles.mainProfileJson.profiles.get(current);
            if (profile != null) return Tools.getGameDirPath(profile);
        }
        return new File(Tools.DIR_GAME_NEW);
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
        mStatusTextView.setVisibility(View.GONE);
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
