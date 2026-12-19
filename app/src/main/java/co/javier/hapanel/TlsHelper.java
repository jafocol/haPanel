package co.javier.hapanel;

import android.content.Context;
import android.util.Log;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.util.Enumeration;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509TrustManager;

import okhttp3.OkHttpClient;

/**
 * Android 5 trae certificados raíz de 2015 y no reconoce los actuales (p. ej. Let's Encrypt).
 * Se agregan los certificados raíz de Mozilla (res/raw/cacerts.pem, del paquete certifi)
 * a los del sistema, para poder descargar logos y carátulas por https.
 */
public final class TlsHelper {
    private static final String TAG = "TlsHelper";
    private static SSLSocketFactory factory;
    private static X509TrustManager trustManager;

    private TlsHelper() {}

    public static synchronized void init(Context context) {
        if (factory != null) return;
        try {
            CertificateFactory cf = CertificateFactory.getInstance("X.509");
            KeyStore ks = KeyStore.getInstance(KeyStore.getDefaultType());
            ks.load(null, null);
            int n = 0;
            // Los del sistema
            try {
                KeyStore sys = KeyStore.getInstance("AndroidCAStore");
                sys.load(null, null);
                Enumeration<String> aliases = sys.aliases();
                while (aliases.hasMoreElements()) {
                    Certificate cert = sys.getCertificate(aliases.nextElement());
                    if (cert != null) ks.setCertificateEntry("sys" + (n++), cert);
                }
            } catch (Exception e) {
                Log.w(TAG, "Sin certificados del sistema", e);
            }
            // Los de Mozilla, uno por uno
            InputStream in = context.getResources().openRawResource(R.raw.cacerts);
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            byte[] tmp = new byte[8192];
            int r;
            while ((r = in.read(tmp)) > 0) buf.write(tmp, 0, r);
            in.close();
            String pem = buf.toString("US-ASCII");
            String begin = "-----BEGIN CERTIFICATE-----", end = "-----END CERTIFICATE-----";
            int i = 0;
            while ((i = pem.indexOf(begin, i)) >= 0) {
                int j = pem.indexOf(end, i);
                if (j < 0) break;
                String block = pem.substring(i, j + end.length());
                try {
                    Certificate cert = cf.generateCertificate(
                            new ByteArrayInputStream(block.getBytes("US-ASCII")));
                    ks.setCertificateEntry("moz" + (n++), cert);
                } catch (Exception ignored) { }
                i = j + end.length();
            }
            TrustManagerFactory tmf = TrustManagerFactory.getInstance(
                    TrustManagerFactory.getDefaultAlgorithm());
            tmf.init(ks);
            for (TrustManager tm : tmf.getTrustManagers()) {
                if (tm instanceof X509TrustManager) {
                    trustManager = (X509TrustManager) tm;
                    break;
                }
            }
            if (trustManager == null) return;
            SSLContext ctx = SSLContext.getInstance("TLS");
            ctx.init(null, new TrustManager[]{trustManager}, null);
            factory = ctx.getSocketFactory();
            Log.i(TAG, "Certificados raíz cargados: " + n);
        } catch (Exception e) {
            Log.w(TAG, "No se pudieron cargar los certificados extra", e);
        }
    }

    /** Aplica los certificados extra a un cliente OkHttp (si se pudieron cargar). */
    public static OkHttpClient.Builder apply(OkHttpClient.Builder b) {
        if (factory != null && trustManager != null) b.sslSocketFactory(factory, trustManager);
        return b;
    }
}
