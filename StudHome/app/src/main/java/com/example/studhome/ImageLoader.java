package com.example.studhome;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// Affiche une photo : depuis le serveur (http...), depuis un fichier, ou l'image par défaut
public class ImageLoader {

    private static final int TAILLE_CACHE = (int) (Runtime.getRuntime().maxMemory() / 1024 / 8);
    private static final LruCache<String, Bitmap> cache = new LruCache<String, Bitmap>(TAILLE_CACHE) {
        @Override
        protected int sizeOf(String cle, Bitmap b) {
            return b.getByteCount() / 1024;
        }
    };
    private static final ExecutorService pool = Executors.newFixedThreadPool(4);
    private static final Handler ui = new Handler(Looper.getMainLooper());

    public static void afficher(ImageView vue, String source, int defaut) {
        vue.setTag(source);

        if (source == null || source.isEmpty()) {
            vue.setImageResource(defaut);
            return;
        }
        if (!source.startsWith("http")) {
            vue.setImageURI(Uri.parse(source));
            return;
        }

        Bitmap deja = cache.get(source);
        if (deja != null) {
            vue.setImageBitmap(deja);
            return;
        }

        vue.setImageResource(defaut);
        pool.execute(() -> {
            Bitmap bmp = telecharger(source);
            if (bmp == null) return;
            cache.put(source, bmp);
            // La vue a peut-être été réutilisée pour une autre annonce : on vérifie
            ui.post(() -> {
                if (source.equals(vue.getTag())) vue.setImageBitmap(bmp);
            });
        });
    }

    private static Bitmap telecharger(String adresse) {
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(adresse).openConnection();
            c.setConnectTimeout(8000);
            c.setReadTimeout(15000);

            ByteArrayOutputStream sortie = new ByteArrayOutputStream();
            try (InputStream in = c.getInputStream()) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) sortie.write(buf, 0, n);
            }
            byte[] data = sortie.toByteArray();

            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(data, 0, data.length, o);

            int sample = 1;
            while (o.outWidth / sample > 1000 || o.outHeight / sample > 1000) {
                sample *= 2;
            }

            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = sample;
            return BitmapFactory.decodeByteArray(data, 0, data.length, o2);
        } catch (Exception e) {
            return null;
        }
    }
}