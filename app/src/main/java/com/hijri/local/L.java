package com.hijri.local;
import android.content.Context;
import android.content.res.Configuration;
import java.util.Locale;
import java.text.NumberFormat;
final class L {
 static Locale locale(Context c){return Locale.forLanguageTag(Hijri.prefs(c).getString("language","en"));}
 static boolean rtl(Context c){String s=locale(c).getLanguage();return s.equals("ar")||s.equals("ur");}
 static Context context(Context c){Configuration cfg=new Configuration(c.getResources().getConfiguration());cfg.setLocale(locale(c));cfg.setLayoutDirection(locale(c));return c.createConfigurationContext(cfg);}
 static String t(Context c,int id){return context(c).getString(id);}
 static String number(Context c,int n){NumberFormat f=NumberFormat.getIntegerInstance(locale(c));f.setGroupingUsed(false);return f.format(n);}
 static String method(Context c,String id){switch(id){case "Auto":return L.t(c,R.string.s_25);
case "Umm al-Qura":return L.t(c,R.string.s_26);
case "Astronomical":return L.t(c,R.string.s_27);
case "Civil":return L.t(c,R.string.s_28);
default:return id;}}
}
