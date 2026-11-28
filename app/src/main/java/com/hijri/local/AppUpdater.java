package com.hijri.local;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.widget.Toast;
import org.json.*;
import java.io.*;
import java.net.*;
import java.util.Arrays;
import java.util.regex.*;

final class AppUpdater {
    private static final String API = "https://api.github.com/repos/Engsharaf/Hijri-calendar/releases/latest";
    private static final Pattern APK = Pattern.compile("HijriCalendar-v[0-9]+\\.[0-9]+\\.[0-9]+-vc([0-9]+)-release\\.apk");
    private static final long MAX_BYTES = 100L * 1024 * 1024;
    private final Activity activity;
    private boolean busy;
    AppUpdater(Activity activity) { this.activity = activity; }
    private long code(PackageInfo p) { return Build.VERSION.SDK_INT >= 28 ? p.getLongVersionCode() : p.versionCode; }
    private int signingFlags() { return Build.VERSION.SDK_INT >= 28 ? PackageManager.GET_SIGNING_CERTIFICATES : PackageManager.GET_SIGNATURES; }
    private Signature[] signatures(PackageInfo p) { return Build.VERSION.SDK_INT >= 28 ? p.signingInfo.getApkContentsSigners() : p.signatures; }
    private PackageInfo installed() throws Exception { return activity.getPackageManager().getPackageInfo(activity.getPackageName(), signingFlags()); }
    private void ui(Runnable r) { activity.runOnUiThread(() -> { if (!activity.isFinishing() && !activity.isDestroyed()) r.run(); }); }
    private void say(String s) { Toast.makeText(activity, s, Toast.LENGTH_LONG).show(); }
    private HttpURLConnection connect(String url) throws Exception {
        for (int i = 0; i < 6; i++) {
            URL u = new URL(url);
            String host = u.getHost();
            if (!"https".equals(u.getProtocol()) || !(host.equals("api.github.com") || host.equals("github.com") || host.endsWith(".githubusercontent.com"))) throw new IOException("Unexpected download host");
            HttpURLConnection c = (HttpURLConnection) u.openConnection();
            c.setInstanceFollowRedirects(false); c.setConnectTimeout(15000); c.setReadTimeout(30000);
            c.setRequestProperty("User-Agent", "HijriCalendar-Android");
            int status = c.getResponseCode();
            if (status >= 300 && status < 400) { String next = c.getHeaderField("Location"); c.disconnect(); if (next == null) throw new IOException("Missing redirect"); url = new URL(u, next).toString(); continue; }
            return c;
        }
        throw new IOException("Too many redirects");
    }
    private byte[] read(InputStream in, int max) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream(); byte[] b = new byte[8192]; int n;
        while ((n = in.read(b)) != -1) { if (out.size() + n > max) throw new IOException("Response too large"); out.write(b, 0, n); }
        return out.toByteArray();
    }
    void autoCheck() {
        long last = Hijri.prefs(activity).getLong("update_last_check", 0);
        if (System.currentTimeMillis() - last >= 86400000L) check(false);
    }
    void check(boolean manual) {
        if (busy) { if (manual) say("Update check already running"); return; }
        busy = true;
        new Thread(() -> {
            try {
                HttpURLConnection c = connect(API); JSONObject release;
                try { if (c.getResponseCode() == 404) { ui(() -> { busy=false; if(manual) say("No published release yet"); }); return; }
                    if (c.getResponseCode() != 200) throw new IOException("GitHub HTTP " + c.getResponseCode());
                    try (InputStream in = c.getInputStream()) { release = new JSONObject(new String(read(in, 2*1024*1024), java.nio.charset.StandardCharsets.UTF_8)); }
                } finally { c.disconnect(); }
                JSONArray assets = release.getJSONArray("assets"); long best = code(installed()); String url = null;
                for (int i=0;i<assets.length();i++) { JSONObject a=assets.getJSONObject(i); Matcher m=APK.matcher(a.getString("name")); if (!m.matches()) continue; long v=Long.parseLong(m.group(1)); if(v>best && a.optLong("size",0)>0 && a.optLong("size")<=MAX_BYTES) { best=v; url=a.getString("browser_download_url"); } }
                Hijri.prefs(activity).edit().putLong("update_last_check",System.currentTimeMillis()).apply();
                final String link=url; final long expected=best; final String tag=release.optString("tag_name", "New release");
                ui(() -> { busy=false; if(link==null) { if(manual) say("No newer signed release available"); return; }
                    new AlertDialog.Builder(activity).setTitle("Update available").setMessage(tag+" (build "+expected+")\nDownload and install the new version?").setNegativeButton("Later",null).setPositiveButton("Download",(d,w)->download(link,expected)).show(); });
            } catch(Exception e) { ui(()->{busy=false;if(manual)say("Update check failed: "+e.getMessage());}); }
        },"hijri-update-check").start();
    }
    private File apkFile() { return new File(new File(activity.getCacheDir(),"updates"),"update.apk"); }
    private void verify(File file, long expected) throws Exception {
        PackageInfo current=installed(); PackageInfo next=activity.getPackageManager().getPackageArchiveInfo(file.getAbsolutePath(), signingFlags());
        if(next==null || !current.packageName.equals(next.packageName) || code(next)<=code(current) || (expected>0 && code(next)!=expected)) throw new IOException("Invalid package or version");
        Signature[] a=signatures(current), b=signatures(next);
        if(a==null || b==null || a.length==0 || !new java.util.HashSet<>(Arrays.asList(a)).equals(new java.util.HashSet<>(Arrays.asList(b)))) throw new IOException("Signing key mismatch; reinstall may be required");
    }
    private void download(String url,long expected) {
        if(busy)return; busy=true; say("Downloading update…");
        new Thread(()->{ File file=apkFile(); File tmp=new File(file.getParentFile(),"pending.apk");
            try { if(!file.getParentFile().isDirectory()&&!file.getParentFile().mkdirs())throw new IOException("Cannot create cache directory");
                HttpURLConnection c=connect(url); try { if(c.getResponseCode()!=200)throw new IOException("Download failed");
                    try(InputStream in=c.getInputStream(); OutputStream out=new FileOutputStream(tmp)){ byte[] b=new byte[32768]; int n; long total=0; while((n=in.read(b))!=-1){total+=n;if(total>MAX_BYTES)throw new IOException("APK too large");out.write(b,0,n);} }
                }finally{c.disconnect();}
                verify(tmp,expected); if(file.exists()&&!file.delete())throw new IOException("Cannot replace cached APK"); if(!tmp.renameTo(file))throw new IOException("Cannot save APK");
                ui(()->{busy=false;installPending();});
            }catch(Exception e){tmp.delete();ui(()->{busy=false;say("Update failed: "+e.getMessage());});}
        },"hijri-update-download").start();
    }
    void installPending() {
        File file=apkFile(); if(!file.isFile()){say("No downloaded update");return;}
        try { verify(file,0); if(!activity.getPackageManager().canRequestPackageInstalls()) {
                new AlertDialog.Builder(activity).setTitle("Allow app updates").setMessage("Enable Allow from this source in Android settings, then return and tap Install downloaded update.").setNegativeButton("Cancel",null).setPositiveButton("Settings",(d,w)->activity.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+activity.getPackageName())))).show();return; }
            Uri uri=Uri.parse("content://"+activity.getPackageName()+".updates/update.apk");
            Intent intent=new Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            activity.startActivity(intent);
        }catch(Exception e){say("Cannot install update: "+e.getMessage());}
    }
}
