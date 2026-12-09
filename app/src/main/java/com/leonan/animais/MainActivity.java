package com.leonan.animais;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.ToneGenerator;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.ScaleAnimation;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends Activity {

    static class AnimalItem {
        String name;
        String slug;
        int color;
        boolean clicking = false;

        AnimalItem(String name, String slug, int color) {
            this.name = name;
            this.slug = slug;
            this.color = color;
        }
    }

    private final int[] FRAME_COLORS = {
        0xFFE11D48, 0xFFF59E0B, 0xFF10B981, 0xFF3B82F6, 0xFF8B5CF6,
        0xFFEC4899, 0xFF06B6D4, 0xFFF97316, 0xFF84CC16, 0xFFA855F7
    };

    private final List<AnimalItem> items = new ArrayList<>();
    private final Map<String, Bitmap> bitmapCache = new HashMap<>();
    private AnimalAdapter adapter;
    private GridView gridView;
    private TextView counterText;
    private LinearLayout winBanner;

    private int foundCount = 0;
    private final int totalCount = ListaAnimais.DADOS.length;
    private MediaPlayer mediaPlayer;
    private ToneGenerator toneGen;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        try {
            toneGen = new ToneGenerator(AudioManager.STREAM_MUSIC, 70);
        } catch (Exception ignored) {}

        FrameLayout root = new FrameLayout(this);
        GradientDrawable bgGrad = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[]{0xFFA8EDEA, 0xFFFED6E3}
        );
        root.setBackground(bgGrad);

        LinearLayout mainLayout = new LinearLayout(this);
        mainLayout.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(10);
        mainLayout.setPadding(pad, pad, pad, pad);

        // Cabeçalho
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(dp(16), dp(10), dp(16), dp(10));
        GradientDrawable topBg = new GradientDrawable();
        topBg.setColor(0xD9FFFFFF);
        topBg.setCornerRadius(dp(18));
        topBar.setBackground(topBg);

        counterText = new TextView(this);
        counterText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        counterText.setTypeface(Typeface.DEFAULT_BOLD);
        counterText.setTextColor(0xFF2D3748);
        LinearLayout.LayoutParams counterParams = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        topBar.addView(counterText, counterParams);

        Button restartBtn = new Button(this);
        restartBtn.setText("Reiniciar");
        restartBtn.setTextColor(Color.WHITE);
        restartBtn.setTypeface(Typeface.DEFAULT_BOLD);
        restartBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        restartBtn.setPadding(dp(18), dp(6), dp(18), dp(6));
        GradientDrawable btnBg = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[]{0xFF6EE7B7, 0xFF10B981}
        );
        btnBg.setCornerRadius(dp(14));
        restartBtn.setBackground(btnBg);
        restartBtn.setOnClickListener(v -> resetGame());
        topBar.addView(restartBtn);

        LinearLayout.LayoutParams topMargin = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        topMargin.bottomMargin = dp(10);
        mainLayout.addView(topBar, topMargin);

        // Grade (3 colunas)
        gridView = new GridView(this);
        gridView.setNumColumns(3);
        gridView.setHorizontalSpacing(dp(14));
        gridView.setVerticalSpacing(dp(14));
        gridView.setPadding(dp(4), dp(4), dp(4), dp(24));
        gridView.setClipToPadding(false);
        gridView.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);

        adapter = new AnimalAdapter(this);
        gridView.setAdapter(adapter);
        mainLayout.addView(gridView, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        root.addView(mainLayout, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Banner de Vitória
        winBanner = new LinearLayout(this);
        winBanner.setOrientation(LinearLayout.VERTICAL);
        winBanner.setGravity(Gravity.CENTER);
        winBanner.setBackgroundColor(0xF0FFFFFF);
        winBanner.setVisibility(View.GONE);
        winBanner.setClickable(true);

        TextView winTitle = new TextView(this);
        winTitle.setText("Parabéns!");
        winTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 36);
        winTitle.setTypeface(Typeface.DEFAULT_BOLD);
        winTitle.setTextColor(0xFFE11D48);
        winBanner.addView(winTitle);

        TextView winSub = new TextView(this);
        winSub.setText("Você encontrou todos os animais!");
        winSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        winSub.setTextColor(0xFF2D3748);
        LinearLayout.LayoutParams subP = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subP.topMargin = dp(8);
        subP.bottomMargin = dp(24);
        winBanner.addView(winSub, subP);

        Button winBtn = new Button(this);
        winBtn.setText("Jogar de Novo");
        winBtn.setTextColor(Color.WHITE);
        winBtn.setTypeface(Typeface.DEFAULT_BOLD);
        winBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        winBtn.setPadding(dp(30), dp(14), dp(30), dp(14));
        winBtn.setBackground(btnBg);
        winBtn.setOnClickListener(v -> resetGame());
        winBanner.addView(winBtn);

        root.addView(winBanner, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        setContentView(root);
        resetGame();
    }

    private void resetGame() {
        handler.removeCallbacksAndMessages(null);
        stopAudio();
        items.clear();
        for (int i = 0; i < ListaAnimais.DADOS.length; i++) {
            int color = FRAME_COLORS[i % FRAME_COLORS.length];
            items.add(new AnimalItem(ListaAnimais.DADOS[i][0], ListaAnimais.DADOS[i][1], color));
        }
        Collections.shuffle(items);
        foundCount = 0;
        updateCounter();
        winBanner.setVisibility(View.GONE);
        adapter.notifyDataSetChanged();
        gridView.smoothScrollToPosition(0);
    }

    private void updateCounter() {
        counterText.setText("Encontrados: " + foundCount + " / " + totalCount);
    }

    private void playOfflineAudio(AnimalItem item) {
        if (toneGen != null) {
            try {
                toneGen.startTone(ToneGenerator.TONE_PROP_BEEP, 70);
            } catch (Exception ignored) {}
        }

        stopAudio();

        int rawId = getResources().getIdentifier(item.slug, "raw", getPackageName());
        if (rawId != 0) {
            try {
                mediaPlayer = MediaPlayer.create(this, rawId);
                if (mediaPlayer != null) {
                    mediaPlayer.setOnCompletionListener(mp -> {
                        mp.release();
                        mediaPlayer = null;
                    });
                    mediaPlayer.start();
                }
            } catch (Exception ignored) {}
        }
    }

    private void stopAudio() {
        if (mediaPlayer != null) {
            try {
                if (mediaPlayer.isPlaying()) mediaPlayer.stop();
                mediaPlayer.release();
            } catch (Exception ignored) {}
            mediaPlayer = null;
        }
    }

    private Bitmap getScaledBitmap(String slug) {
        if (bitmapCache.containsKey(slug)) return bitmapCache.get(slug);
        int resId = getResources().getIdentifier(slug, "drawable", getPackageName());
        if (resId == 0) return null;

        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inJustDecodeBounds = true;
        BitmapFactory.decodeResource(getResources(), resId, opts);

        int reqSize = 260;
        int inSampleSize = 1;
        while ((opts.outHeight / inSampleSize) > reqSize || (opts.outWidth / inSampleSize) > reqSize) {
            inSampleSize *= 2;
        }

        opts.inJustDecodeBounds = false;
        opts.inSampleSize = inSampleSize;
        opts.inPreferredConfig = Bitmap.Config.RGB_565;
        Bitmap bmp = BitmapFactory.decodeResource(getResources(), resId, opts);
        if (bmp != null) bitmapCache.put(slug, bmp);
        return bmp;
    }

    private int dp(int val) {
        return Math.round(TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, val, getResources().getDisplayMetrics()));
    }

    class AnimalAdapter extends BaseAdapter {
        private final Context ctx;

        AnimalAdapter(Context ctx) {
            this.ctx = ctx;
        }

        @Override
        public int getCount() { return items.size(); }

        @Override
        public Object getItem(int position) { return items.get(position); }

        @Override
        public long getItemId(int position) { return items.get(position).slug.hashCode(); }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            LinearLayout card;
            ImageView imgView;
            TextView nameView;

            if (convertView == null) {
                card = new LinearLayout(ctx);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setGravity(Gravity.CENTER_HORIZONTAL);
                card.setPadding(dp(8), dp(8), dp(8), dp(8));

                imgView = new ImageView(ctx);
                imgView.setScaleType(ImageView.ScaleType.FIT_CENTER);
                LinearLayout.LayoutParams imgP = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(130));
                imgP.bottomMargin = dp(6);
                card.addView(imgView, imgP);

                nameView = new TextView(ctx);
                nameView.setGravity(Gravity.CENTER);
                nameView.setSingleLine(true);
                nameView.setEllipsize(TextUtils.TruncateAt.END);
                nameView.setTypeface(Typeface.DEFAULT_BOLD);
                nameView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
                nameView.setTextColor(0xFF2D3748);
                nameView.setPadding(dp(4), dp(6), dp(4), dp(6));
                card.addView(nameView, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            } else {
                card = (LinearLayout) convertView;
                imgView = (ImageView) card.getChildAt(0);
                nameView = (TextView) card.getChildAt(1);
            }

            AnimalItem item = items.get(position);
            int frameColor = item.color;

            GradientDrawable cardBg = new GradientDrawable();
            cardBg.setColor(Color.WHITE);
            cardBg.setCornerRadius(dp(20));
            cardBg.setStroke(dp(5), frameColor);
            card.setBackground(cardBg);

            GradientDrawable imgBg = new GradientDrawable();
            imgBg.setColor(frameColor);
            imgBg.setCornerRadius(dp(12));
            imgView.setBackground(imgBg);
            imgView.setPadding(dp(4), dp(4), dp(4), dp(4));

            Bitmap bmp = getScaledBitmap(item.slug);
            if (bmp != null) {
                imgView.setImageBitmap(bmp);
            } else {
                imgView.setImageDrawable(null);
            }

            GradientDrawable tagBg = new GradientDrawable();
            tagBg.setColor((frameColor & 0x00FFFFFF) | 0x22000000);
            tagBg.setCornerRadius(dp(10));
            nameView.setBackground(tagBg);
            nameView.setText(item.name.toUpperCase());

            card.clearAnimation();
            card.setOnClickListener(v -> {
                if (item.clicking) return;
                item.clicking = true;
                playOfflineAudio(item);

                ScaleAnimation shrinkOut = new ScaleAnimation(
                    1f, 0.1f, 1f, 0.1f,
                    Animation.RELATIVE_TO_SELF, 0.5f,
                    Animation.RELATIVE_TO_SELF, 0.5f);
                shrinkOut.setDuration(420);
                shrinkOut.setFillAfter(true);
                card.startAnimation(shrinkOut);

                handler.postDelayed(() -> {
                    if (items.remove(item)) {
                        foundCount++;
                        updateCounter();
                        notifyDataSetChanged();
                        if (items.isEmpty()) {
                            winBanner.setVisibility(View.VISIBLE);
                        }
                    }
                }, 430);
            });

            return card;
        }
    }

    @Override
    protected void onDestroy() {
        stopAudio();
        if (toneGen != null) toneGen.release();
        super.onDestroy();
    }
}