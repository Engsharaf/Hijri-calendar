package com.hijri.local;
import android.content.*;
import android.icu.util.IslamicCalendar;
import android.icu.util.Calendar;
import android.icu.util.TimeZone;
import java.time.*;
import java.util.Locale;
final class Hijri {
 static final String[] EN={"Muharram","Safar","Rabi' al-Awwal","Rabi' al-Thani","Jumada al-Awwal","Jumada al-Thani","Rajab","Sha'ban","Ramadan","Shawwal","Dhu al-Qi'dah","Dhu al-Hijjah"};
 static final String[] AR={"محرم","صفر","ربيع الأول","ربيع الآخر","جمادى الأولى","جمادى الآخرة","رجب","شعبان","رمضان","شوال","ذو القعدة","ذو الحجة"};
 static android.content.SharedPreferences prefs(Context c){return c.getSharedPreferences("calendar",0);}
 static String country(Context c){return prefs(c).getString("country",Locale.getDefault().getCountry());}
 static String method(Context c){String m=prefs(c).getString("method","Auto"); if(!m.equals("Auto"))return m; return country(c).equals("SA")?"Umm al-Qura":country(c).equals("EG")?"Astronomical":"Civil";}
 static IslamicCalendar calendar(Context c,LocalDate date){IslamicCalendar h=new IslamicCalendar(TimeZone.getTimeZone(ZoneId.systemDefault().getId())); String m=method(c); h.setCalculationType(m.equals("Umm al-Qura")?IslamicCalendar.CalculationType.ISLAMIC_UMALQURA:m.equals("Astronomical")?IslamicCalendar.CalculationType.ISLAMIC:IslamicCalendar.CalculationType.ISLAMIC_CIVIL); h.setTimeInMillis(date.plusDays(prefs(c).getInt("offset",0)).atTime(12,0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()); return h;}
 static final String[] UR={"محرم","صفر","ربیع الاول","ربیع الثانی","جمادی الاول","جمادی الثانی","رجب","شعبان","رمضان","شوال","ذوالقعدہ","ذوالحجہ"};
 static String month(Context c,int month){String lang=L.locale(c).getLanguage();return (lang.equals("ar")?AR:lang.equals("ur")?UR:EN)[month];}
 static String localizedLabel(Context c,LocalDate d){IslamicCalendar h=calendar(c,d);return L.number(c,h.get(Calendar.DAY_OF_MONTH))+" "+month(c,h.get(Calendar.MONTH))+" "+L.number(c,h.get(Calendar.YEAR))+(L.rtl(c)?" هـ":" AH");}
 static String label(Context c,LocalDate d,boolean ar){IslamicCalendar h=calendar(c,d);return h.get(Calendar.DAY_OF_MONTH)+" "+(ar?AR:EN)[h.get(Calendar.MONTH)]+" "+h.get(Calendar.YEAR)+(ar?" هـ":" AH");}
}
