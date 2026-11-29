package com.finora.financialmanagement.fragments;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.finora.financialmanagement.R;
import com.finora.financialmanagement.activities.MainActivity;
import com.finora.financialmanagement.activities.PinLockActivity;
import com.finora.financialmanagement.database.DatabaseHelper;
import com.finora.financialmanagement.models.Category;
import com.finora.financialmanagement.models.UserProfile;
import com.finora.financialmanagement.models.Wallet;
import com.finora.financialmanagement.utils.CategoryIconHelper;
import com.finora.financialmanagement.utils.CurrencyUtils;
import com.finora.financialmanagement.utils.ThemeHelper;
import com.google.android.material.switchmaterial.SwitchMaterial;

import java.util.List;

public class ProfilFragment extends Fragment {

    private DatabaseHelper db;
    private TextView tvAvatarInitial;
    private TextView tvUserName;
    private ImageButton btnEditName;

    private TextView tvSecurityMethod;
    private TextView tvLastPinUpdate;
    private SwitchMaterial switchBiometric;
    private TextView btnChangePin;
    private TextView btnPinStatus;
    private TextView btnLockApp;

    private TextView btnThemeLight;
    private TextView btnThemeDark;
    private TextView btnThemeSystem;

    private TextView tvCategoriesTitle;
    private TextView btnAddCategory;
    private LinearLayout llCategoriesContainer;

    private TextView tvWalletsTitle;
    private TextView btnAddWallet;
    private LinearLayout llWalletsContainer;

    private LinearLayout btnExportCsv;
    private LinearLayout btnExportJson;
    private TextView btnResetDb;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profil, container, false);
        db = DatabaseHelper.getInstance(requireContext());

        tvAvatarInitial = view.findViewById(R.id.tv_avatar_initial);
        tvUserName = view.findViewById(R.id.tv_user_name);
        btnEditName = view.findViewById(R.id.btn_edit_name);

        tvSecurityMethod = view.findViewById(R.id.tv_security_method);
        tvLastPinUpdate = view.findViewById(R.id.tv_last_pin_update);
        switchBiometric = view.findViewById(R.id.switch_biometric);
        btnChangePin = view.findViewById(R.id.btn_change_pin);
        btnPinStatus = view.findViewById(R.id.btn_pin_status);
        btnLockApp = view.findViewById(R.id.btn_lock_app);

        btnThemeLight = view.findViewById(R.id.btn_theme_light);
        btnThemeDark = view.findViewById(R.id.btn_theme_dark);
        btnThemeSystem = view.findViewById(R.id.btn_theme_system);

        tvCategoriesTitle = view.findViewById(R.id.tv_categories_title);
        btnAddCategory = view.findViewById(R.id.btn_add_category);
        llCategoriesContainer = view.findViewById(R.id.ll_categories_container);

        tvWalletsTitle = view.findViewById(R.id.tv_wallets_title);
        btnAddWallet = view.findViewById(R.id.btn_add_wallet);
        llWalletsContainer = view.findViewById(R.id.ll_wallets_container);

        btnExportCsv = view.findViewById(R.id.btn_export_csv_profile);
        btnExportJson = view.findViewById(R.id.btn_export_json);
        btnResetDb = view.findViewById(R.id.btn_reset_database);

        setupListeners();
        loadData();
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadData();
    }

    private void setupListeners() {
        btnEditName.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).showEditNameDialog();
            }
        });

        btnChangePin.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).showChangePinDialog();
            }
        });

        btnPinStatus.setOnClickListener(v -> {
            Toast.makeText(requireContext(), "Status Keamanan: Terproteksi PIN 6-Digit & AES Enkripsi Perangkat", Toast.LENGTH_LONG).show();
        });

        btnLockApp.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), PinLockActivity.class);
            startActivity(intent);
            requireActivity().finish();
        });

        switchBiometric.setOnCheckedChangeListener((buttonView, isChecked) -> {
            UserProfile p = db.getProfile();
            p.setBiometricEnabled(isChecked);
            db.updateProfile(p);
            Toast.makeText(requireContext(), "Otorisasi Biometrik: " + (isChecked ? "Diaktifkan" : "Dinonaktifkan"), Toast.LENGTH_SHORT).show();
        });

        // Theme selector listeners
        btnThemeLight.setOnClickListener(v -> setTheme(ThemeHelper.THEME_LIGHT));
        btnThemeDark.setOnClickListener(v -> setTheme(ThemeHelper.THEME_DARK));
        btnThemeSystem.setOnClickListener(v -> setTheme(ThemeHelper.THEME_SYSTEM));

        // Category & Wallet Add buttons
        if (btnAddCategory != null) {
            btnAddCategory.setOnClickListener(v -> {
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).showCategoryDialog(null);
                }
            });
        }

        if (btnAddWallet != null) {
            btnAddWallet.setOnClickListener(v -> {
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).showAddWalletDialog();
                }
            });
        }

        btnExportCsv.setOnClickListener(v -> {
            String csv = db.exportTransactionsToCSV();
            Intent sendIntent = new Intent(Intent.ACTION_SEND);
            sendIntent.setType("text/csv");
            sendIntent.putExtra(Intent.EXTRA_SUBJECT, "Finora_Cadangan_Transaksi.csv");
            sendIntent.putExtra(Intent.EXTRA_TEXT, csv);
            startActivity(Intent.createChooser(sendIntent, "Ekspor CSV Finora"));
        });

        btnExportJson.setOnClickListener(v -> {
            String json = db.exportBackupJson();
            Intent sendIntent = new Intent(Intent.ACTION_SEND);
            sendIntent.setType("application/json");
            sendIntent.putExtra(Intent.EXTRA_SUBJECT, "finora_backup_database.json");
            sendIntent.putExtra(Intent.EXTRA_TEXT, json);
            startActivity(Intent.createChooser(sendIntent, "Unduh Cadangan Database"));
        });

        btnResetDb.setOnClickListener(v -> {
            new AlertDialog.Builder(requireContext())
                    .setTitle("Atur Ulang Data?")
                    .setMessage("Tindakan ini akan mengembalikan data Finora ke kondisi awal. Semua data lokal yang Anda buat akan terhapus.")
                    .setPositiveButton("Ya, Atur Ulang", (dialog, which) -> {
                        db.resetToDefault();
                        Toast.makeText(requireContext(), "Data berhasil diatur ulang ke kondisi default", Toast.LENGTH_SHORT).show();
                        if (getActivity() instanceof MainActivity) {
                            ((MainActivity) getActivity()).refreshCurrentFragment();
                        }
                    })
                    .setNegativeButton("Batal", null)
                    .show();
        });
    }

    private void setTheme(String theme) {
        ThemeHelper.saveTheme(requireContext(), theme);
        ThemeHelper.applyTheme(theme);
        UserProfile p = db.getProfile();
        p.setTheme(theme);
        db.updateProfile(p);
        updateThemeButtons();
    }

    private void updateThemeButtons() {
        if (!isAdded()) return;
        String current = ThemeHelper.getSavedTheme(requireContext());
        int activeRes = R.drawable.bg_segment_selected;
        int inactiveRes = R.drawable.bg_segment_container;

        boolean isLight = ThemeHelper.THEME_LIGHT.equalsIgnoreCase(current);
        boolean isDark = ThemeHelper.THEME_DARK.equalsIgnoreCase(current);
        boolean isSystem = ThemeHelper.THEME_SYSTEM.equalsIgnoreCase(current);

        btnThemeLight.setBackgroundResource(isLight ? activeRes : inactiveRes);
        btnThemeDark.setBackgroundResource(isDark ? activeRes : inactiveRes);
        btnThemeSystem.setBackgroundResource(isSystem ? activeRes : inactiveRes);

        int activeColor = ContextCompat.getColor(requireContext(), R.color.finora_blue);
        int inactiveColor = ContextCompat.getColor(requireContext(), R.color.text_secondary);

        btnThemeLight.setTextColor(isLight ? activeColor : inactiveColor);
        btnThemeDark.setTextColor(isDark ? activeColor : inactiveColor);
        btnThemeSystem.setTextColor(isSystem ? activeColor : inactiveColor);

        btnThemeLight.setCompoundDrawableTintList(ColorStateList.valueOf(isLight ? activeColor : inactiveColor));
        btnThemeDark.setCompoundDrawableTintList(ColorStateList.valueOf(isDark ? activeColor : inactiveColor));
        btnThemeSystem.setCompoundDrawableTintList(ColorStateList.valueOf(isSystem ? activeColor : inactiveColor));
    }

    public void loadData() {
        if (!isAdded()) return;

        UserProfile p = db.getProfile();
        tvUserName.setText(p.getName());
        if (!p.getName().isEmpty()) {
            tvAvatarInitial.setText(p.getName().substring(0, 1).toUpperCase());
        }

        tvSecurityMethod.setText(p.isPinEnabled() ? "6-Digit PIN" : "Tanpa PIN");
        if (p.getLastPinUpdate() != null) {
            tvLastPinUpdate.setText(p.getLastPinUpdate());
        }
        switchBiometric.setChecked(p.isBiometricEnabled());

        updateThemeButtons();
        populateCategories();
        populateWallets();
    }

    private void populateCategories() {
        if (llCategoriesContainer == null) return;
        llCategoriesContainer.removeAllViews();

        List<Category> categories = db.getCategories();
        if (tvCategoriesTitle != null) {
            tvCategoriesTitle.setText("Kategori Transaksi (" + categories.size() + ")");
        }

        float density = getResources().getDisplayMetrics().density;
        int pad10 = (int) (10 * density);
        int pad8 = (int) (8 * density);

        for (Category cat : categories) {
            LinearLayout row = new LinearLayout(requireContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(pad10, pad8, pad10, pad8);
            row.setBackgroundResource(R.drawable.bg_segment_container);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = (int) (6 * density);
            row.setLayoutParams(lp);

            // Icon circle
            FrameLayout iconFrame = new FrameLayout(requireContext());
            int frameSize = (int) (32 * density);
            LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(frameSize, frameSize);
            iconFrame.setLayoutParams(flp);

            GradientDrawable gd = new GradientDrawable();
            gd.setShape(GradientDrawable.OVAL);
            int catColor = Color.parseColor("#64748B");
            try {
                if (cat.getColor() != null) catColor = Color.parseColor(cat.getColor());
            } catch (Exception ignored) {}
            gd.setColor(Color.argb(40, Color.red(catColor), Color.green(catColor), Color.blue(catColor)));
            iconFrame.setBackground(gd);

            int iconRes = CategoryIconHelper.getCategoryIconRes(cat, cat.getId(), "income".equalsIgnoreCase(cat.getType()));
            if (iconRes != 0) {
                ImageView ivIcon = new ImageView(requireContext());
                ivIcon.setImageResource(iconRes);
                ivIcon.setColorFilter(catColor);
                FrameLayout.LayoutParams ivParams = new FrameLayout.LayoutParams((int) (18 * density), (int) (18 * density));
                ivParams.gravity = Gravity.CENTER;
                iconFrame.addView(ivIcon, ivParams);
            } else {
                TextView tvEmoji = new TextView(requireContext());
                tvEmoji.setText(getEmojiForIcon(cat.getIcon()));
                tvEmoji.setTextSize(14);
                tvEmoji.setGravity(Gravity.CENTER);
                iconFrame.addView(tvEmoji, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            }
            row.addView(iconFrame);

            // Category Name & Type
            LinearLayout textLayout = new LinearLayout(requireContext());
            textLayout.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            tlp.setMarginStart((int) (10 * density));
            textLayout.setLayoutParams(tlp);

            TextView tvName = new TextView(requireContext());
            tvName.setText(cat.getName());
            tvName.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
            tvName.setTextSize(13);
            tvName.setTypeface(null, android.graphics.Typeface.BOLD);
            textLayout.addView(tvName);

            TextView tvType = new TextView(requireContext());
            tvType.setText("income".equalsIgnoreCase(cat.getType()) ? "Pemasukan" : "Pengeluaran");
            tvType.setTextColor(ContextCompat.getColor(requireContext(),
                    "income".equalsIgnoreCase(cat.getType()) ? R.color.income_green : R.color.text_tertiary));
            tvType.setTextSize(11);
            textLayout.addView(tvType);

            row.addView(textLayout);

            // Badge if custom
            if (cat.isCustom()) {
                TextView badge = new TextView(requireContext());
                badge.setText("Kustom");
                badge.setTextSize(10);
                badge.setTextColor(ContextCompat.getColor(requireContext(), R.color.finora_blue));
                badge.setBackgroundResource(R.drawable.bg_income_chip);
                badge.setPadding((int) (6 * density), (int) (2 * density), (int) (6 * density), (int) (2 * density));
                row.addView(badge);
            }

            row.setClickable(true);
            row.setFocusable(true);
            row.setOnClickListener(v -> {
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).showCategoryDialog(cat);
                }
            });

            llCategoriesContainer.addView(row);
        }
    }

    private void populateWallets() {
        if (llWalletsContainer == null) return;
        llWalletsContainer.removeAllViews();

        List<Wallet> wallets = db.getWallets();
        tvWalletsTitle.setText("Daftar Dompet (" + wallets.size() + ")");

        float density = getResources().getDisplayMetrics().density;
        int pad12 = (int) (12 * density);

        for (Wallet w : wallets) {
            LinearLayout row = new LinearLayout(requireContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(pad12, pad12, pad12, pad12);
            row.setBackgroundResource(R.drawable.bg_segment_container);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = (int) (8 * density);
            row.setLayoutParams(lp);

            // Icon circle
            FrameLayout iconFrame = new FrameLayout(requireContext());
            int frameSize = (int) (36 * density);
            LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(frameSize, frameSize);
            iconFrame.setLayoutParams(flp);

            GradientDrawable gd = new GradientDrawable();
            gd.setShape(GradientDrawable.OVAL);
            int color = Color.parseColor("#2563EB");
            try {
                if (w.getColor() != null) color = Color.parseColor(w.getColor());
            } catch (Exception ignored) {}
            gd.setColor(Color.argb(40, Color.red(color), Color.green(color), Color.blue(color)));
            iconFrame.setBackground(gd);

            ImageView ivWalletIcon = new ImageView(requireContext());
            ivWalletIcon.setImageResource(CategoryIconHelper.getWalletIconRes(w.getType()));
            ivWalletIcon.setColorFilter(color);
            FrameLayout.LayoutParams ivp = new FrameLayout.LayoutParams((int) (18 * density), (int) (18 * density));
            ivp.gravity = Gravity.CENTER;
            iconFrame.addView(ivWalletIcon, ivp);
            row.addView(iconFrame);

            // Text Info
            LinearLayout textLayout = new LinearLayout(requireContext());
            textLayout.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            tlp.setMarginStart((int) (12 * density));
            textLayout.setLayoutParams(tlp);

            TextView tvName = new TextView(requireContext());
            tvName.setText(w.getName());
            tvName.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
            tvName.setTextSize(14);
            tvName.setTypeface(null, android.graphics.Typeface.BOLD);
            textLayout.addView(tvName);

            String typeLabel = "Tunai";
            if ("bank".equalsIgnoreCase(w.getType())) typeLabel = "Bank" + (w.getAccountNumber() != null && !w.getAccountNumber().isEmpty() ? " • " + w.getAccountNumber() : "");
            else if ("ewallet".equalsIgnoreCase(w.getType())) typeLabel = "E-Wallet" + (w.getAccountNumber() != null && !w.getAccountNumber().isEmpty() ? " • " + w.getAccountNumber() : "");

            TextView tvSub = new TextView(requireContext());
            tvSub.setText(typeLabel);
            tvSub.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_tertiary));
            tvSub.setTextSize(11);
            textLayout.addView(tvSub);

            row.addView(textLayout);

            // Balance
            TextView tvBalance = new TextView(requireContext());
            tvBalance.setText(CurrencyUtils.formatRupiah(w.getBalance()));
            tvBalance.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
            tvBalance.setTextSize(13);
            tvBalance.setTypeface(null, android.graphics.Typeface.BOLD);
            row.addView(tvBalance);

            llWalletsContainer.addView(row);
        }
    }

    private String getEmojiForIcon(String icon) {
        if (icon == null) return "💳";
        if (icon.length() <= 2 || Character.isSurrogate(icon.charAt(0))) return icon;
        switch (icon) {
            case "Utensils": return "🍔";
            case "Car": return "🚗";
            case "ShoppingBag": return "🛍️";
            case "Zap": return "⚡";
            case "Film": return "🎬";
            case "HeartPulse": return "💊";
            case "GraduationCap": return "🎓";
            case "Smartphone": return "📱";
            case "Home": return "🏠";
            case "Shirt": return "👕";
            case "Sparkles": return "✨";
            case "Heart": return "❤️";
            case "CreditCard": return "💳";
            case "Plane": return "✈️";
            case "Briefcase": return "💼";
            case "Laptop": return "💻";
            case "TrendingUp": return "📈";
            case "Award": return "🏆";
            case "Wallet": return "👛";
            case "Gift": return "🎁";
            case "Store": return "🏪";
            case "Tag": return "🏷️";
            case "ArrowDownCircle": return "🪙";
            case "PlusCircle": return "➕";
            case "MoreHorizontal": return "📦";
            default: return "📌";
        }
    }
}
