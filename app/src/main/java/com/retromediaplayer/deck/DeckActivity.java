package com.retromediaplayer.deck;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import androidx.media3.common.AudioAttributes;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.exoplayer.DefaultRenderersFactory;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.audio.AudioSink;
import androidx.media3.exoplayer.audio.DefaultAudioSink;
import java.util.ArrayList;
import java.util.Locale;

@UnstableApi
public final class DeckActivity extends Activity {
    private static final int PICK_AUDIO = 1;
    private final StereoTap tap = new StereoTap();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private ExoPlayer player;
    private TextView status;
    private Button play, previous, next;
    private SeekBar seek;
    private boolean scrubbing;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        var renderers = new DefaultRenderersFactory(this) {
            @Override
            protected AudioSink buildAudioSink(Context context, boolean enableFloatOutput,
                                               boolean enableAudioTrackPlaybackParams) {
                return new DefaultAudioSink.Builder(context).setAudioProcessors(
                    new StereoTap[]{tap}).build();
            }
        };
        player = new ExoPlayer.Builder(this, renderers).build();
        player.setAudioAttributes(AudioAttributes.DEFAULT, true);
        player.setHandleAudioBecomingNoisy(true);
        player.addListener(new Player.Listener() {
            @Override
            public void onEvents(Player source, Player.Events events) {
                updateControls();
            }

            @Override
            public void onPlayerError(PlaybackException error) {
                status.setText("Could not play this file (" + error.getErrorCodeName() + ")");
            }
        });

        var deck = new LinearLayout(this);
        deck.setOrientation(LinearLayout.VERTICAL);
        deck.setBackgroundColor(0xffd4d2ca);
        int pad = dp(10);
        deck.setPadding(pad, pad, pad, pad);

        var heading = new TextView(this);
        heading.setText("RETRO MEDIA PLAYER");
        heading.setTextColor(0xff242520);
        heading.setTextSize(17);
        deck.addView(heading);
        deck.addView(new MeterView(), new LinearLayout.LayoutParams(-1, 0, 1));

        status = new TextView(this);
        status.setSingleLine(true);
        status.setEllipsize(android.text.TextUtils.TruncateAt.END);
        status.setPadding(pad, dp(4), pad, dp(4));
        status.setBackgroundColor(0xff252621);
        status.setTextColor(0xfff2dfb5);
        status.setText("Choose music to play");
        deck.addView(status);

        seek = new SeekBar(this);
        seek.setContentDescription("Playback position");
        seek.setMax(1000);
        seek.setEnabled(false);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {}
            public void onStartTrackingTouch(SeekBar bar) { scrubbing = true; }
            public void onStopTrackingTouch(SeekBar bar) {
                if (player.getDuration() > 0) {
                    player.seekTo(player.getDuration() * bar.getProgress() / 1000);
                }
                scrubbing = false;
            }
        });
        deck.addView(seek);

        var transport = new LinearLayout(this);
        transport.setGravity(Gravity.CENTER);
        addButton(transport, "Open music", this::pickMusic);
        previous = addButton(transport, "Previous", () -> player.seekToPrevious());
        play = addButton(transport, "Play", () -> {
            if (player.getPlayWhenReady() && player.getPlaybackState() != Player.STATE_ENDED) {
                player.pause();
            } else {
                if (player.getPlaybackState() == Player.STATE_ENDED) player.seekToDefaultPosition();
                if (player.getPlaybackState() == Player.STATE_IDLE) player.prepare();
                player.play();
            }
        });
        next = addButton(transport, "Next", () -> player.seekToNextMediaItem());
        deck.addView(transport);
        setContentView(deck);
        updateControls();
    }

    private Button addButton(LinearLayout row, String name, Runnable action) {
        var button = new Button(this);
        button.setAllCaps(false);
        button.setMinimumWidth(0);
        button.setMinWidth(0);
        button.setPadding(dp(2), 0, dp(2), 0);
        button.setText(name);
        button.setOnClickListener(view -> action.run());
        row.addView(button, new LinearLayout.LayoutParams(0, dp(48), 1));
        return button;
    }

    private void pickMusic() {
        var intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("audio/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        startActivityForResult(intent, PICK_AUDIO);
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != PICK_AUDIO || result != RESULT_OK || data == null) return;
        var items = new ArrayList<MediaItem>();
        var picked = data.getClipData();
        if (picked != null) {
            for (int i = 0; i < picked.getItemCount(); i++) items.add(item(picked.getItemAt(i).getUri()));
        } else if (data.getData() != null) {
            items.add(item(data.getData()));
        }
        if (items.isEmpty()) return;
        player.pause();
        player.setMediaItems(items);
        player.prepare();
    }

    private MediaItem item(Uri uri) {
        String name = "Audio track";
        try (var cursor = getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME},
                                                     null, null, null)) {
            if (cursor != null && cursor.moveToFirst() && !cursor.isNull(0)) name = cursor.getString(0);
        } catch (SecurityException ignored) {
            // The player reports failures to open the selected URI.
        }
        return new MediaItem.Builder().setUri(uri)
            .setMediaMetadata(new MediaMetadata.Builder().setTitle(name).build()).build();
    }

    private void updateControls() {
        if (play == null) return;
        boolean loaded = player.getMediaItemCount() > 0;
        boolean playRequested = player.getPlayWhenReady()
            && player.getPlaybackState() != Player.STATE_ENDED && player.getPlayerError() == null;
        play.setEnabled(loaded);
        play.setText(playRequested ? "Pause" : "Play");
        previous.setEnabled(loaded && player.isCurrentMediaItemSeekable());
        next.setEnabled(player.hasNextMediaItem());
        if (player.isPlaying()) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (!loaded || player.getPlayerError() != null) return;
        long duration = player.getDuration();
        long position = player.getCurrentPosition();
        seek.setEnabled(duration > 0 && player.isCurrentMediaItemSeekable());
        if (!scrubbing) seek.setProgress(duration > 0 ? (int) (1000.0 * position / duration) : 0);
        status.setText(player.getMediaMetadata().title + "   " + clock(position) + " / " + clock(duration));
    }

    private static String clock(long millis) {
        long seconds = Math.max(0, millis) / 1000;
        return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
    }

    private final Runnable tick = new Runnable() {
        public void run() {
            updateControls();
            handler.postDelayed(this, 250);
        }
    };

    @Override protected void onStart() {
        super.onStart();
        handler.post(tick);
    }

    @Override protected void onStop() {
        handler.removeCallbacks(tick);
        player.pause();
        super.onStop();
    }

    @Override protected void onDestroy() {
        player.release();
        super.onDestroy();
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private final class MeterView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Needle left = new Needle();
        private final Needle right = new Needle();
        private final int[] ticks = {-20, -10, -5, -3, 0, 3};
        private long lastTime;
        private Shader face;

        MeterView() {
            super(DeckActivity.this);
            setContentDescription("Left and right analogue VU meters");
        }

        @Override protected void onSizeChanged(int w, int h, int oldWidth, int oldHeight) {
            face = h > 0 ? new LinearGradient(0, 0, 0, h, 0xfff4e5bf, 0xffc7a871,
                Shader.TileMode.CLAMP) : null;
        }

        @Override protected void onDraw(Canvas canvas) {
            long now = System.nanoTime();
            double dt = lastTime == 0 ? 1.0 / 60 : Math.min(0.05, (now - lastTime) / 1e9);
            lastTime = now;
            var levels = tap.levels;
            boolean active = player.isPlaying() && now - levels.time() < 300_000_000;
            left.update(active ? levels.left() : 0, dt);
            right.update(active ? levels.right() : 0, dt);
            canvas.drawColor(0xff252724);
            float width = getWidth() / 2f;
            panel(canvas, left, 0, width, "LEFT  VU");
            panel(canvas, right, width, width, "RIGHT  VU");
            if (player.isPlaying() || left.position > .001 || right.position > .001) {
                postInvalidateOnAnimation();
            } else {
                lastTime = 0;
                postInvalidateDelayed(125);
            }
        }

        private void panel(Canvas canvas, Needle needle, float x, float width, String name) {
            float edge = dp(5);
            float height = getHeight();
            if (width <= edge * 2 || height <= edge * 2) return;
            paint.setShader(face);
            canvas.drawRect(x + edge, edge, x + width - edge, height - edge, paint);
            paint.setShader(null);
            float cx = x + width / 2;
            float cy = height * .86f;
            float radius = Math.min(width * .53f, height * .68f);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(1));
            paint.setColor(0xff493a28);
            canvas.drawArc(cx-radius, cy-radius, cx+radius, cy+radius, -137.5f, 95f, false, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(Math.min(dp(12), width * .075f));
            for (int mark : ticks) {
                double angle = angle(Needle.scale(mark));
                float dx = (float) Math.cos(angle), dy = (float) Math.sin(angle);
                paint.setColor(mark >= 0 ? 0xff9c281b : 0xff35281a);
                canvas.drawLine(cx+dx*radius*.89f, cy+dy*radius*.89f, cx+dx*radius, cy+dy*radius, paint);
                canvas.drawText(mark > 0 ? "+" + mark : String.valueOf(mark),
                    cx+dx*radius*1.17f, cy+dy*radius*1.14f, paint);
            }
            paint.setColor(Color.rgb(48, 38, 27));
            canvas.drawText(name, cx, height * .55f, paint);
            paint.setStrokeWidth(dp(2));
            double angle = angle(needle.position);
            canvas.drawLine(cx, cy, cx+(float) Math.cos(angle)*radius*.99f,
                cy+(float) Math.sin(angle)*radius*.99f, paint);
            canvas.drawCircle(cx, cy, dp(3), paint);
        }

        private double angle(double fraction) { return -2.40 + fraction * 1.66; }
    }
}
