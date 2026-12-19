package co.javier.hapanel;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.MediaController;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.VideoView;

import java.util.HashMap;
import java.util.Map;

/** Reproduce el clip de una detección de Frigate; si no se puede, muestra la foto. */
public class VideoActivity extends Activity {

    public static final String EXTRA_CLIP = "clip";
    public static final String EXTRA_SNAPSHOT = "snapshot";
    public static final String EXTRA_TITLE = "title";

    private VideoView video;
    private ImageView photo;
    private ProgressBar spinner;
    private TextView info;
    private CameraLoader loader;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_FULLSCREEN);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);

        video = new VideoView(this);
        root.addView(video, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER));

        photo = new ImageView(this);
        photo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        photo.setVisibility(View.GONE);
        root.addView(photo, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        spinner = new ProgressBar(this);
        root.addView(spinner, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER));

        info = new TextView(this);
        info.setTextColor(Color.WHITE);
        info.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        info.setBackgroundColor(Color.parseColor("#88000000"));
        int p = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 12,
                getResources().getDisplayMetrics());
        info.setPadding(p, p / 2, p, p / 2);
        info.setText(getIntent().getStringExtra(EXTRA_TITLE) + "   ·   toca atrás para cerrar");
        root.addView(info, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.START));

        setContentView(root);

        TlsHelper.init(getApplicationContext());
        loader = new CameraLoader(Prefs.url(this), Prefs.token(this));
        String clip = getIntent().getStringExtra(EXTRA_CLIP);
        if (clip == null) {
            showPhoto("Esta detección no tiene video");
            return;
        }
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + Prefs.token(this));
        MediaController mc = new MediaController(this);
        mc.setAnchorView(video);
        video.setMediaController(mc);
        video.setVideoURI(Uri.parse(clip), headers);
        video.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
            @Override public void onPrepared(MediaPlayer mp) {
                spinner.setVisibility(View.GONE);
                video.start();
            }
        });
        video.setOnErrorListener(new MediaPlayer.OnErrorListener() {
            @Override public boolean onError(MediaPlayer mp, int what, int extra) {
                video.setVisibility(View.GONE);
                showPhoto("La tablet no pudo reproducir este video; se muestra la foto");
                return true;
            }
        });
        video.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
            @Override public void onCompletion(MediaPlayer mp) {
                video.seekTo(0);
                video.start();
            }
        });
    }

    private void showPhoto(String why) {
        info.setText(getIntent().getStringExtra(EXTRA_TITLE) + "   ·   " + why);
        String snap = getIntent().getStringExtra(EXTRA_SNAPSHOT);
        if (snap == null) {
            spinner.setVisibility(View.GONE);
            return;
        }
        photo.setVisibility(View.VISIBLE);
        loader.loadUrl(snap, getResources().getDisplayMetrics().widthPixels,
                new CameraLoader.Target() {
                    @Override public void onImage(Bitmap bmp) {
                        spinner.setVisibility(View.GONE);
                        photo.setImageBitmap(bmp);
                    }
                });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        loader.cancelAll();
        video.stopPlayback();
    }
}
