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
            if (!"https".equals(u.getProtocol()) || !(host.equals("api.github.com") || host.equals("github.com") || host.endsWith(".githubusercontent.com"))) throw new IOException(L.t(activity,R.string.s_65));
            HttpURLConnection c = (HttpURLConnection) u.openConnection();
            c.setInstanceFollowRedirects(false); c.setConnectTimeout(15000); c.setReadTimeout(30000);
            c.setRequestProperty("User-Agent", "HijriCalendar-Android");
            int status = c.getResponseCode();
            if (status >= 300 && status < 400) { String next = c.getHeaderField("Location"); c.disconnect(); if (next == null) throw new IOException(L.t(activity,R.string.s_66)); url = new URL(u, next).toString(); continue; }
            return c;
        }
        throw new IOException(L.t(activity,R.string.s_67));
    }
    private byte[] read(InputStream in, int max) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream(); byte[] b = new byte[8192]; int n;
        while ((n = in.read(b)) != -1) { if (out.size() + n > max) throw new IOException(L.t(activity,R.string.s_68)); out.write(b, 0, n); }
        return out.toByteArray();
    }
    void autoCheck() {
        long last = Hijri.prefs(activity).getLong("update_last_check", 0);
        if (System.currentTimeMillis() - last >= 86400000L) check(false);
    }
    void check(boolean manual) {
        if (busy) { if (manual) say(L.t(activity,R.string.s_40)); return; }
        busy = true;
        new Thread(() -> {
            try {
                HttpURLConnection c = connect(API); JSONObject release;
                try { if (c.getResponseCode() == 404) { ui(() -> { busy=false; if(manual) say(L.t(activity,R.string.s_41)); }); return; }
                    if (c.getResponseCode() != 200) throw new IOException("GitHub HTTP " + c.getResponseCode());
                    try (InputStream in = c.getInputStream()) { release = new JSONObject(new String(read(in, 2*1024*1024), java.nio.charset.StandardCharsets.UTF_8)); }
                } finally { c.disconnect(); }
                JSONArray assets = release.getJSONArray("assets"); long best = code(installed()); String url = null;
                for (int i=0;i<assets.length();i++) { JSONObject a=assets.getJSONObject(i); Matcher m=APK.matcher(a.getString("name")); if (!m.matches()) continue; long v=Long.parseLong(m.group(1)); if(v>best && a.optLong("size",0)>0 && a.optLong("size")<=MAX_BYTES) { best=v; url=a.getString("browser_download_url"); } }
                Hijri.prefs(activity).edit().putLong("update_last_check",System.currentTimeMillis()).apply();
                final String link=url; final long expected=best; final String tag=release.optString("tag_name", L.t(activity,R.string.s_43));
                ui(() -> { busy=false; if(link==null) { if(manual) say(L.t(activity,R.string.s_42)); return; }
                    new AlertDialog.Builder(activity).setTitle(L.t(activity,R.string.s_44)).setMessage(tag+L.t(activity,R.string.s_45)+expected+L.t(activity,R.string.s_46)).setNegativeButton(L.t(activity,R.string.s_47),null).setPositiveButton(L.t(activity,R.string.s_48),(d,w)->download(link,expected)).show(); });
            } catch(Exception e) { ui(()->{busy=false;if(manual)say(L.t(activity,R.string.s_49)+e.getMessage());}); }
        },"hijri-update-check").start();
    }
    private File apkFile() { return new File(new File(activity.getCacheDir(),"updates"),"update.apk"); }
    private void verify(File file, long expected) throws Exception {
        PackageInfo current=installed(); PackageInfo next=activity.getPackageManager().getPackageArchiveInfo(file.getAbsolutePath(), signingFlags());
        if(next==null || !current.packageName.equals(next.packageName) || code(next)<=code(current) || (expected>0 && code(next)!=expected)) throw new IOException(L.t(activity,R.string.s_69));
        Signature[] a=signatures(current), b=signatures(next);
        if(a==null || b==null || a.length==0 || !new java.util.HashSet<>(Arrays.asList(a)).equals(new java.util.HashSet<>(Arrays.asList(b)))) throw new IOException(L.t(activity,R.string.s_70));
    }
    private void download(String url,long expected) {
        if(busy)return; busy=true; say(L.t(activity,R.string.s_50));
        new Thread(()->{ File file=apkFile(); File tmp=new File(file.getParentFile(),"pending.apk");
            try { if(!file.getParentFile().isDirectory()&&!file.getParentFile().mkdirs())throw new IOException(L.t(activity,R.string.s_71));
                HttpURLConnection c=connect(url); try { if(c.getResponseCode()!=200)throw new IOException(L.t(activity,R.string.s_72));
                    try(InputStream in=c.getInputStream(); OutputStream out=new FileOutputStream(tmp)){ byte[] b=new byte[32768]; int n; long total=0; while((n=in.read(b))!=-1){total+=n;if(total>MAX_BYTES)throw new IOException(L.t(activity,R.string.s_73));out.write(b,0,n);} }
                }finally{c.disconnect();}
                verify(tmp,expected); if(file.exists()&&!file.delete())throw new IOException(L.t(activity,R.string.s_74)); if(!tmp.renameTo(file))throw new IOException(L.t(activity,R.string.s_75));
                ui(()->{busy=false;installPending();});
            }catch(Exception e){tmp.delete();ui(()->{busy=false;say(L.t(activity,R.string.s_51)+e.getMessage());});}
        },"hijri-update-download").start();
    }
    void installPending() {
        File file=apkFile(); if(!file.isFile()){say(L.t(activity,R.string.s_52));return;}
        try { verify(file,0); if(!activity.getPackageManager().canRequestPackageInstalls()) {
                new AlertDialog.Builder(activity).setTitle(L.t(activity,R.string.s_53)).setMessage(L.t(activity,R.string.s_54)).setNegativeButton(L.t(activity,R.string.s_30),null).setPositiveButton(L.t(activity,R.string.s_55),(d,w)->activity.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+activity.getPackageName())))).show();return; }
            Uri uri=Uri.parse("content://"+activity.getPackageName()+".updates/update.apk");
            Intent intent=new Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            activity.startActivity(intent);
        }catch(Exception e){say(L.t(activity,R.string.s_56)+e.getMessage());}
    }
}
