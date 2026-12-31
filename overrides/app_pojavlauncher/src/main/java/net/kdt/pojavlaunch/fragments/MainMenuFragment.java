package net.kdt.pojavlaunch.fragments;

import static net.kdt.pojavlaunch.Tools.openPath;
import static net.kdt.pojavlaunch.Tools.shareLog;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.kdt.mcgui.mcVersionSpinner;

import net.kdt.pojavlaunch.CustomControlsActivity;
import net.kdt.pojavlaunch.ImbaSkinPreviewView;
import net.kdt.pojavlaunch.R;
import net.kdt.pojavlaunch.Tools;
import net.kdt.pojavlaunch.extra.ExtraConstants;
import net.kdt.pojavlaunch.extra.ExtraCore;
import net.kdt.pojavlaunch.prefs.LauncherPreferences;
import net.kdt.pojavlaunch.progresskeeper.ProgressKeeper;
import net.kdt.pojavlaunch.value.launcherprofiles.LauncherProfiles;
import net.kdt.pojavlaunch.value.launcherprofiles.MinecraftProfile;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.Properties;

public class MainMenuFragment extends Fragment {
    public static final String TAG = "MainMenuFragment";
    private static final int REQUEST_SKIN = 7312;
    private mcVersionSpinner mVersionSpinner;
    private ImbaSkinPreviewView skinPreview;

    public MainMenuFragment(){ super(R.layout.fragment_launcher); }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Button news = view.findViewById(R.id.news_button);
        Button controls = view.findViewById(R.id.custom_control_button);
        Button install = view.findViewById(R.id.install_jar_button);
        Button modCatalog = view.findViewById(R.id.imba_mod_catalog_button);
        Button logs = view.findViewById(R.id.share_logs_button);
        Button files = view.findViewById(R.id.open_files_button);
        ImageButton edit = view.findViewById(R.id.edit_profile_button);
        Button play = view.findViewById(R.id.play_button);
        mVersionSpinner = view.findViewById(R.id.mc_version_spinner);
        skinPreview = view.findViewById(R.id.imba_skin_preview);

        news.setOnClickListener(v -> Tools.swapFragment(requireActivity(), SearchModFragment.class, SearchModFragment.TAG, null));
        controls.setOnClickListener(v -> startActivity(new Intent(requireContext(), CustomControlsActivity.class)));
        install.setOnClickListener(v -> runInstallerWithConfirmation(false));
        modCatalog.setOnClickListener(v -> Tools.swapFragment(requireActivity(), SearchModFragment.class, SearchModFragment.TAG, null));
        modCatalog.setVisibility(View.GONE);
        install.setOnLongClickListener(v -> { runInstallerWithConfirmation(true); return true; });
        edit.setOnClickListener(v -> mVersionSpinner.openProfileEditor(requireActivity()));
        Button builds = view.findViewById(R.id.imba_builds_button);
        builds.setOnClickListener(v -> mVersionSpinner.openProfileEditor(requireActivity()));
        Button performance = view.findViewById(R.id.imba_performance_button);
        performance.setOnClickListener(v -> applyPerformancePreset());
        play.setOnClickListener(v -> {\n            // Re-sync the game directory with the selected account immediately before launch.\n            Tools.switchDemo(Tools.isDemoProfile(v.getContext()));\n            ExtraCore.setValue(ExtraConstants.LAUNCH_GAME, true);\n        });
        logs.setOnClickListener(v -> shareLog(requireContext()));
        files.setOnClickListener(v -> {
            Tools.switchDemo(Tools.isDemoProfile(v.getContext()));
            if (Tools.isDemoProfile(v.getContext())) {
                Toast.makeText(v.getContext(), R.string.toast_not_available_demo, Toast.LENGTH_LONG).show();
                return;
            }
            openPath(v.getContext(), getCurrentProfileDirectory(), false);
        });

        Button skin = view.findViewById(R.id.imba_skin_button);
        skin.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("image/png");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
            startActivityForResult(intent, REQUEST_SKIN);
        });

        news.setOnLongClickListener(v -> {
            Tools.swapFragment(requireActivity(), GamepadMapperFragment.class, GamepadMapperFragment.TAG, null);
            return true;
        });
    }

    @Override public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_SKIN && resultCode == android.app.Activity.RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            requireContext().getSharedPreferences("imba_player", 0).edit().putString("skin_preview_uri", uri.toString()).apply();
            skinPreview.setSkinUri(uri);
        }
    }


    private void applyPerformancePreset() {
        try {
            File gameDir = getCurrentProfileDirectory();
            if (!gameDir.exists() && !gameDir.mkdirs()) throw new java.io.IOException("Cannot create game directory");
            File optionsFile = new File(gameDir, "options.txt");
            Properties options = new Properties();
            if (optionsFile.isFile()) {
                try (FileInputStream input = new FileInputStream(optionsFile)) {
                    options.load(input);
                }
            }
            // Conservative low-load preset; existing unrelated options are preserved.
            options.setProperty("renderDistance", "6");
            options.setProperty("simulationDistance", "4");
            options.setProperty("maxFps", "60");
            options.setProperty("graphicsMode", "0");
            options.setProperty("particles", "2");
            options.setProperty("entityShadows", "false");
            options.setProperty("clouds", "0");
            options.setProperty("biomeBlendRadius", "0");
            options.setProperty("mipmapLevels", "0");
            options.setProperty("enableVsync", "false");
            options.setProperty("ao", "false");
            try (FileOutputStream output = new FileOutputStream(optionsFile)) {
                options.store(output, "IMBA Launcher performance preset");
            }
            Toast.makeText(requireContext(),
                    "Оптимизация применена: дальность 6 чанков, лимит 60 FPS. Перезапусти игру.",
                    Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(requireContext(), "Не удалось применить оптимизацию: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    private File getCurrentProfileDirectory() {
        String current = LauncherPreferences.DEFAULT_PREF.getString(LauncherPreferences.PREF_KEY_CURRENT_PROFILE, null);
        if (!Tools.isValidString(current)) return new File(Tools.DIR_GAME_NEW);
        LauncherProfiles.load();
        MinecraftProfile profile = LauncherProfiles.mainProfileJson.profiles.get(current);
        return profile == null ? new File(Tools.DIR_GAME_NEW) : Tools.getGameDirPath(profile);
    }

    @Override public void onResume() {
        super.onResume();
        mVersionSpinner.reloadProfiles();
        if (skinPreview != null) skinPreview.reload();
    }

    private void runInstallerWithConfirmation(boolean custom) {
        if (Tools.isDemoProfile(requireContext())) {
            Toast.makeText(requireContext(), R.string.toast_not_available_demo, Toast.LENGTH_LONG).show();
            return;
        }
        if (ProgressKeeper.getTaskCount() == 0) Tools.installMod(requireActivity(), custom);
        else Toast.makeText(requireContext(), R.string.tasks_ongoing, Toast.LENGTH_LONG).show();
    }
}